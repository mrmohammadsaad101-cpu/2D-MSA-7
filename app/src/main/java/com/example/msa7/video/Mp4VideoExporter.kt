package com.example.msa7.video

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.example.msa7.animation.AnimationRenderer
import com.example.msa7.animation.ContinuityChecker
import com.example.msa7.animation.ContinuityIssue
import com.example.msa7.core.ActionPreset
import com.example.msa7.core.AspectRatioOption
import com.example.msa7.core.BackgroundAsset
import com.example.msa7.core.CharacterModel
import com.example.msa7.core.ExportRecord
import com.example.msa7.core.ExportResolution
import com.example.msa7.core.FacialExpressionPreset
import com.example.msa7.core.SceneModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "Mp4VideoExporter"

/**
 * Genuine H.264 MP4 video exporter using Android MediaCodec + MediaMuxer.
 * Renders every frame of the 2D MSA 7 AnimationRenderer directly to an encoder Surface.
 * Zero AI video generation — 100% deterministic local animation rendering.
 */
object Mp4VideoExporter {

    data class ExportPreflight(
        val width: Int,
        val height: Int,
        val totalDurationMs: Long,
        val totalFrames: Int,
        val estimatedSizeKb: Long,
        val issues: List<Pair<String, ContinuityIssue>>
    )

    fun validateExport(
        scenes: List<SceneModel>,
        resolution: ExportResolution,
        aspect: AspectRatioOption,
        fps: Int
    ): ExportPreflight {
        val (w, h) = computeDimensions(resolution, aspect)
        val dur = scenes.sumOf { it.durationMs.coerceAtLeast(1000L) }
        val frames = ((dur * fps.coerceAtLeast(12)) / 1000L).toInt().coerceAtLeast(0)
        val bitrateBps = w * h * 4L
        val estKb = ((bitrateBps * (dur / 1000.0)) / 8.0 / 1024.0).toLong().coerceAtLeast(1L)
        val allIssues = scenes.flatMap { s ->
            ContinuityChecker.analyze(s).map { s.title to it }
        }
        return ExportPreflight(w, h, dur, frames, estKb, allIssues)
    }

    suspend fun exportScenesToMp4(
        context: Context,
        projectId: String,
        title: String,
        scenes: List<SceneModel>,
        allCharacters: List<CharacterModel>,
        backgrounds: List<BackgroundAsset>,
        bgBitmaps: Map<String, Bitmap>,
        customExpressions: List<FacialExpressionPreset>,
        customActions: List<ActionPreset>,
        characterBitmaps: Map<String, Bitmap>,
        resolution: ExportResolution,
        aspect: AspectRatioOption,
        fps: Int,
        includeSubtitles: Boolean,
        includeTitleCard: Boolean,
        includeOutroCard: Boolean = false,
        onProgress: (Float, String) -> Unit
    ): ExportRecord = withContext(Dispatchers.Default) {
        val (width, height) = computeDimensions(resolution, aspect)
        val outDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "2D_MSA_7").apply { mkdirs() }
        val safeName = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "msa7_export" }
        val outFile = File(outDir, "${safeName}_${System.currentTimeMillis()}.mp4")

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, width * height * 4)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val inputSurface = codec.createInputSurface()
        codec.start()

        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val bufferInfo = MediaCodec.BufferInfo()
        var trackIndex = -1
        var muxerStarted = false

        val totalDurationMs = scenes.sumOf { it.durationMs.coerceAtLeast(1000L) }.coerceAtLeast(1000L)
        val frameDurationUs = 1_000_000L / fps.coerceAtLeast(12)
        var frameGlobalIndex = 0L
        val totalFrames = ((totalDurationMs * fps) / 1000L).toInt().coerceAtLeast(1)

        var encodedFrameCount = 0L
        var lastPtsUs = -1L

        try {
            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) codec.signalEndOfInputStream()
                while (true) {
                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!endOfStream) break
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            check(!muxerStarted) { "Format changed twice" }
                            trackIndex = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                        outIdx >= 0 -> {
                            val data = codec.getOutputBuffer(outIdx) ?: continue
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                bufferInfo.size = 0
                            }
                            if (bufferInfo.size != 0 && muxerStarted) {
                                val nextPts = maxOf(lastPtsUs + 1L, encodedFrameCount * frameDurationUs)
                                bufferInfo.presentationTimeUs = nextPts
                                lastPtsUs = nextPts
                                encodedFrameCount++
                                data.position(bufferInfo.offset)
                                data.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(trackIndex, data, bufferInfo)
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            scenes.forEachIndexed { sceneIdx, scene ->
                val bg = backgrounds.firstOrNull { it.id == scene.backgroundId }
                val bgBmp = bgBitmaps[scene.backgroundId]
                val sceneFrames = ((scene.durationMs.coerceAtLeast(1000L) * fps) / 1000L).toInt().coerceAtLeast(1)

                for (f in 0 until sceneFrames) {
                    drainEncoder(false)
                    val timeMs = (f * 1000L) / fps
                    val transWindowMs = 450L
                    val inProg = if (sceneIdx > 0 && timeMs < transWindowMs) {
                        (timeMs.toFloat() / transWindowMs).coerceIn(0f, 1f)
                    } else null
                    val outProg = if (sceneIdx < scenes.lastIndex && timeMs > scene.durationMs - transWindowMs) {
                        ((timeMs - (scene.durationMs - transWindowMs)).toFloat() / transWindowMs).coerceIn(0f, 1f)
                    } else null
                    val canvas: Canvas = inputSurface.lockHardwareCanvas()
                    try {
                        AnimationRenderer.renderScene(
                            canvas = canvas,
                            width = width,
                            height = height,
                            scene = scene,
                            timeMs = timeMs,
                            allCharacters = allCharacters,
                            background = bg,
                            backgroundBitmap = bgBmp,
                            customExpressions = customExpressions,
                            customActions = customActions,
                            characterBitmaps = characterBitmaps,
                            showRigOverlay = false,
                            selectedCharacterId = null,
                            showOnionSkin = false,
                            showSubtitle = includeSubtitles,
                            renderTitleCard = if (includeTitleCard && sceneIdx == 0) title else null,
                            renderOutroCard = if (includeOutroCard && sceneIdx == scenes.lastIndex) "The End" else null,
                            sceneTransitionInProgress = inProg,
                            sceneTransitionOutProgress = outProg
                        )
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }
                    frameGlobalIndex++
                    if (frameGlobalIndex % 4 == 0L || frameGlobalIndex == totalFrames.toLong()) {
                        onProgress(
                            (frameGlobalIndex.toFloat() / totalFrames).coerceIn(0f, 0.98f),
                            "Rendering scene ${sceneIdx + 1}/${scenes.size} • frame $frameGlobalIndex/$totalFrames"
                        )
                    }
                }
            }
            drainEncoder(true)
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            runCatching { inputSurface.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }

        // Copy to MediaStore Movies/2D_MSA_7 so users can view in Gallery / Files app
        var publicUri: Uri? = null
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, outFile.name)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/2D_MSA_7")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        outFile.inputStream().use { inp -> inp.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    publicUri = uri
                }
            }
        }.onFailure { Log.w(TAG, "Could not publish to MediaStore; saved locally at ${outFile.absolutePath}", it) }

        onProgress(1.0f, "Export complete!")
        ExportRecord(
            projectId = projectId,
            sceneTitle = title,
            filePath = outFile.absolutePath,
            contentUri = publicUri?.toString(),
            resolution = resolution.label,
            fps = fps,
            aspectRatio = aspect.label,
            durationMs = totalDurationMs,
            sizeBytes = outFile.length()
        )
    }

    private fun computeDimensions(res: ExportResolution, aspect: AspectRatioOption): Pair<Int, Int> {
        val base = res.shortSide
        val (w, h) = when (aspect) {
            AspectRatioOption.LANDSCAPE_16_9 -> (base * 16 / 9) to base
            AspectRatioOption.PORTRAIT_9_16 -> base to (base * 16 / 9)
            AspectRatioOption.SQUARE_1_1 -> base to base
            AspectRatioOption.SOCIAL_4_5 -> base to (base * 5 / 4)
        }
        // AVC encoders require even dimensions (multiple of 16 safest)
        return ((w + 15) / 16 * 16) to ((h + 15) / 16 * 16)
    }
}
