package com.example.msa7.video

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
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
import com.example.msa7.audio.AudioMixerEngine
import com.example.msa7.audio.AudioStudioEngine
import com.example.msa7.core.ActionPreset
import com.example.msa7.core.AspectRatioOption
import com.example.msa7.core.AudioTrackKind
import com.example.msa7.core.BackgroundAsset
import com.example.msa7.core.CharacterModel
import com.example.msa7.core.ExportRecord
import com.example.msa7.core.ExportResolution
import com.example.msa7.core.FacialExpressionPreset
import com.example.msa7.core.SceneModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

private const val TAG = "Mp4VideoExporter"

/**
 * Genuine H.264 + AAC MP4 video exporter using Android MediaCodec + MediaMuxer.
 * Renders every frame of the 2D MSA 7 AnimationRenderer directly to an encoder Surface,
 * synthesizes missing TTS dialogue lines to WAV, mixes all recorded/imported/TTS voices,
 * encodes them to AAC, and muxes them in exact A/V sync into the final MP4.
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

    /**
     * Collects all voice tracks (recorded/imported AudioClips + synthesized TTS DialogueLines)
     * across ordered [scenes] with cumulative scene offsets.
     */
    private suspend fun collectMixItems(
        scenes: List<SceneModel>,
        allCharacters: List<CharacterModel>,
        audioEngine: AudioStudioEngine?,
        includeAudio: Boolean,
        includeTtsVoices: Boolean,
        tempFilesToClean: MutableList<File>,
        onStatus: (String) -> Unit
    ): List<AudioMixerEngine.MixTrackItem> {
        val items = mutableListOf<AudioMixerEngine.MixTrackItem>()
        var sceneOffsetMs = 0L
        val charMap = allCharacters.associateBy { it.id }

        scenes.forEachIndexed { idx, scene ->
            if (includeAudio) {
                scene.audioClips.forEach { clip ->
                    if (clip.filePath.isNotBlank() && File(clip.filePath).exists()) {
                        items.add(
                            AudioMixerEngine.MixTrackItem(
                                filePath = clip.filePath,
                                startMs = sceneOffsetMs + clip.startMs.coerceAtLeast(0L),
                                volume = clip.volume.coerceIn(0f, 1.5f),
                                isMusicDuckable = scene.autoDuckMusic && clip.kind == AudioTrackKind.MUSIC
                            )
                        )
                    }
                }
            }

            if (includeTtsVoices && audioEngine != null && audioEngine.isTtsAvailable) {
                scene.dialogue.forEach { dl ->
                    // Skip auto-TTS if a recorded/imported clip already covers this character near this line
                    val hasRecordedVoice = includeAudio && scene.audioClips.any { c ->
                        c.characterId == dl.characterId &&
                            abs(c.startMs - dl.startMs) <= 450L &&
                            File(c.filePath).exists()
                    }
                    if (!hasRecordedVoice && dl.text.isNotBlank()) {
                        val ch = charMap[dl.characterId]
                        onStatus("Synthesizing voice (scene ${idx + 1}/${scenes.size}): ${dl.text.take(22)}…")
                        val wav = audioEngine.synthesizeToWavFile(
                            text = dl.text,
                            pitch = ch?.voicePitch ?: 1.0f,
                            speed = ch?.voiceSpeed ?: 1.0f,
                            profileHint = ch?.voiceProfileName ?: ""
                        )
                        if (wav != null) {
                            tempFilesToClean.add(wav)
                            items.add(
                                AudioMixerEngine.MixTrackItem(
                                    filePath = wav.absolutePath,
                                    startMs = sceneOffsetMs + dl.startMs.coerceAtLeast(0L),
                                    volume = 1.0f
                                )
                            )
                        }
                    }
                }
            }

            sceneOffsetMs += scene.durationMs.coerceAtLeast(1000L)
        }
        return items
    }

    private fun collectDuckWindows(scenes: List<SceneModel>): List<Pair<Long, Long>> {
        val windows = mutableListOf<Pair<Long, Long>>()
        var offset = 0L
        scenes.forEach { scene ->
            if (scene.autoDuckMusic) {
                scene.dialogue.forEach { dl ->
                    if (dl.text.isNotBlank()) {
                        windows.add((offset + dl.startMs) to (offset + dl.startMs + dl.durationMs))
                    }
                }
                scene.audioClips.filter { it.kind == AudioTrackKind.VOICE }.forEach { vc ->
                    windows.add((offset + vc.startMs) to (offset + vc.startMs + vc.durationMs))
                }
            }
            offset += scene.durationMs.coerceAtLeast(1000L)
        }
        return windows
    }

    /**
     * Exports all recorded, imported, and TTS voices mixed into a standalone WAV soundtrack file.
     */
    suspend fun exportMixedAudioToWav(
        context: Context,
        title: String,
        scenes: List<SceneModel>,
        allCharacters: List<CharacterModel>,
        audioEngine: AudioStudioEngine?,
        includeAudio: Boolean = true,
        includeTtsVoices: Boolean = true,
        onProgress: (Float, String) -> Unit
    ): Pair<File, Uri?> = withContext(Dispatchers.Default) {
        val outDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "2D_MSA_7").apply { mkdirs() }
        val safeName = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "msa7_audio" }
        val outFile = File(outDir, "${safeName}_${System.currentTimeMillis()}.wav")
        val tempFiles = mutableListOf<File>()
        try {
            val totalDurationMs = scenes.sumOf { it.durationMs.coerceAtLeast(1000L) }.coerceAtLeast(1000L)
            onProgress(0.2f, "Gathering voice tracks & TTS…")
            val items = collectMixItems(
                scenes = scenes,
                allCharacters = allCharacters,
                audioEngine = audioEngine,
                includeAudio = includeAudio,
                includeTtsVoices = includeTtsVoices,
                tempFilesToClean = tempFiles,
                onStatus = { onProgress(0.45f, it) }
            )
            onProgress(0.7f, "Mixing ${items.size} audio track(s)…")
            val duckWindows = collectDuckWindows(scenes)
            val pcm = AudioMixerEngine.mixTracks(items, totalDurationMs, AudioMixerEngine.TARGET_SAMPLE_RATE, duckWindows)
            onProgress(0.88f, "Writing WAV soundtrack…")
            AudioMixerEngine.writeWavFile(outFile, pcm, AudioMixerEngine.TARGET_SAMPLE_RATE)

            var publicUri: Uri? = null
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Audio.Media.DISPLAY_NAME, outFile.name)
                        put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav")
                        put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/2D_MSA_7")
                        put(MediaStore.Audio.Media.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                    if (uri != null) {
                        resolver.openOutputStream(uri)?.use { out ->
                            outFile.inputStream().use { inp -> inp.copyTo(out) }
                        }
                        values.clear()
                        values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                        publicUri = uri
                    }
                }
            }.onFailure { Log.w(TAG, "Could not publish WAV to MediaStore", it) }

            onProgress(1.0f, "Audio WAV export complete!")
            outFile to publicUri
        } finally {
            tempFiles.forEach { runCatching { it.delete() } }
        }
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
        audioEngine: AudioStudioEngine? = null,
        includeAudio: Boolean = true,
        includeTtsVoices: Boolean = true,
        onProgress: (Float, String) -> Unit
    ): ExportRecord = withContext(Dispatchers.Default) {
        val (width, height) = computeDimensions(resolution, aspect)
        val outDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "2D_MSA_7").apply { mkdirs() }
        val safeName = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "msa7_export" }
        val stamp = System.currentTimeMillis()
        val tempVideoFile = File(outDir, "tmp_vid_${safeName}_${stamp}.mp4")
        val outFile = File(outDir, "${safeName}_${stamp}.mp4")
        val tempAudioFiles = mutableListOf<File>()

        val totalDurationMs = scenes.sumOf { it.durationMs.coerceAtLeast(1000L) }.coerceAtLeast(1000L)
        val frameDurationUs = 1_000_000L / fps.coerceAtLeast(12)
        var frameGlobalIndex = 0L
        val totalFrames = ((totalDurationMs * fps) / 1000L).toInt().coerceAtLeast(1)

        try {
            // 1) Render H.264 video-only track to tempVideoFile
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

            val videoMuxer = MediaMuxer(tempVideoFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()
            var trackIndex = -1
            var muxerStarted = false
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
                                trackIndex = videoMuxer.addTrack(codec.outputFormat)
                                videoMuxer.start()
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
                                    videoMuxer.writeSampleData(trackIndex, data, bufferInfo)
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
                                (frameGlobalIndex.toFloat() / totalFrames * 0.72f).coerceIn(0f, 0.72f),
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
                if (muxerStarted) runCatching { videoMuxer.stop() }
                runCatching { videoMuxer.release() }
            }

            // 2) Gather, mix, encode AAC audio & mux with H.264 video (if audio enabled & present)
            var muxedWithAudio = false
            if (includeAudio || includeTtsVoices) {
                onProgress(0.75f, "Preparing voices & TTS dialogue…")
                val mixItems = collectMixItems(
                    scenes = scenes,
                    allCharacters = allCharacters,
                    audioEngine = audioEngine,
                    includeAudio = includeAudio,
                    includeTtsVoices = includeTtsVoices,
                    tempFilesToClean = tempAudioFiles,
                    onStatus = { status -> onProgress(0.80f, status) }
                )

                if (mixItems.isNotEmpty()) {
                    onProgress(0.85f, "Mixing ${mixItems.size} audio track(s)…")
                    val duckWindows = collectDuckWindows(scenes)
                    val pcm = AudioMixerEngine.mixTracks(
                        items = mixItems,
                        totalDurationMs = totalDurationMs,
                        sampleRate = AudioMixerEngine.TARGET_SAMPLE_RATE,
                        duckWindows = duckWindows
                    )
                    onProgress(0.91f, "Muxing H.264 video + AAC audio…")
                    muxedWithAudio = runCatching {
                        muxVideoWithPcmAudio(
                            videoFile = tempVideoFile,
                            pcm = pcm,
                            sampleRate = AudioMixerEngine.TARGET_SAMPLE_RATE,
                            outFile = outFile
                        )
                    }.onFailure {
                        Log.w(TAG, "Audio mux failed; falling back to video-only MP4", it)
                    }.getOrDefault(false)
                }
            }

            if (!muxedWithAudio) {
                if (tempVideoFile.exists()) {
                    tempVideoFile.copyTo(outFile, overwrite = true)
                }
            }
        } finally {
            runCatching { tempVideoFile.delete() }
            tempAudioFiles.forEach { runCatching { it.delete() } }
        }

        // 3) Copy final MP4 to MediaStore Movies/2D_MSA_7 so users can view in Gallery / Files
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

    /**
     * Two-track deadlock-free muxer:
     * 1) Pre-encodes mono PCM16 into AAC (audio/mp4a-latm) frames.
     * 2) Opens [videoFile] via MediaExtractor, registers both video and audio tracks
     *    BEFORE muxer.start(), copies all H.264 samples verbatim, then writes all AAC samples.
     */
    private fun muxVideoWithPcmAudio(
        videoFile: File,
        pcm: ShortArray,
        sampleRate: Int,
        outFile: File
    ): Boolean {
        if (pcm.isEmpty() || !videoFile.exists()) return false

        // Encode PCM16 -> AAC frames in memory
        val aacFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
        }
        val aacEncoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        var actualAacFormat: MediaFormat? = null
        val aacSamples = mutableListOf<Pair<ByteArray, MediaCodec.BufferInfo>>()

        try {
            aacEncoder.configure(aacFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            aacEncoder.start()

            val info = MediaCodec.BufferInfo()
            val pcmBytes = ByteArray(pcm.size * 2)
            ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(pcm)

            var byteOffset = 0
            var inputEos = false
            var outputEos = false
            var lastAudioPtsUs = -1L

            while (!outputEos) {
                if (!inputEos) {
                    val inIdx = aacEncoder.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = aacEncoder.getInputBuffer(inIdx) ?: continue
                        inBuf.clear()
                        val remaining = pcmBytes.size - byteOffset
                        if (remaining <= 0) {
                            val eosPts = (pcm.size.toLong() * 1_000_000L) / sampleRate
                            aacEncoder.queueInputBuffer(inIdx, 0, 0, eosPts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputEos = true
                        } else {
                            val chunk = minOf(remaining, inBuf.capacity())
                            // Keep sample-aligned (even byte count)
                            val aligned = if (chunk % 2 == 1) chunk - 1 else chunk
                            inBuf.put(pcmBytes, byteOffset, aligned)
                            val sampleIndex = byteOffset / 2L
                            val ptsUs = (sampleIndex * 1_000_000L) / sampleRate
                            byteOffset += aligned
                            aacEncoder.queueInputBuffer(inIdx, 0, aligned, ptsUs, 0)
                        }
                    }
                }

                val outIdx = aacEncoder.dequeueOutputBuffer(info, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        actualAacFormat = aacEncoder.outputFormat
                    }
                    outIdx >= 0 -> {
                        val outBuf = aacEncoder.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0 && (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            val copy = ByteArray(info.size)
                            outBuf.get(copy)
                            val safePts = maxOf(lastAudioPtsUs + 1L, info.presentationTimeUs)
                            lastAudioPtsUs = safePts
                            val meta = MediaCodec.BufferInfo().apply {
                                set(0, copy.size, safePts, info.flags)
                            }
                            aacSamples.add(copy to meta)
                        }
                        aacEncoder.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputEos = true
                        }
                    }
                }
            }
        } finally {
            runCatching { aacEncoder.stop() }
            runCatching { aacEncoder.release() }
        }

        val finalAudioFormat = actualAacFormat ?: return false
        if (aacSamples.isEmpty()) return false

        val extractor = MediaExtractor()
        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxerStarted = false
        try {
            extractor.setDataSource(videoFile.absolutePath)
            var srcVideoTrack = -1
            var videoFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                if (f.getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true) {
                    srcVideoTrack = i
                    videoFormat = f
                    break
                }
            }
            if (srcVideoTrack < 0 || videoFormat == null) return false

            extractor.selectTrack(srcVideoTrack)
            val dstVideoTrack = muxer.addTrack(videoFormat)
            val dstAudioTrack = muxer.addTrack(finalAudioFormat)
            muxer.start()
            muxerStarted = true

            // Copy all H.264 video frames
            val maxBufSize = if (videoFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                videoFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(256 * 1024)
            } else 1024 * 1024
            val vBuf = ByteBuffer.allocate(maxBufSize)
            val vInfo = MediaCodec.BufferInfo()
            while (true) {
                val sz = extractor.readSampleData(vBuf, 0)
                if (sz < 0) break
                vInfo.offset = 0
                vInfo.size = sz
                vInfo.presentationTimeUs = extractor.sampleTime
                vInfo.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    MediaCodec.BUFFER_FLAG_KEY_FRAME
                } else 0
                muxer.writeSampleData(dstVideoTrack, vBuf, vInfo)
                extractor.advance()
            }

            // Write all AAC audio frames
            aacSamples.forEach { (bytes, meta) ->
                val aBuf = ByteBuffer.wrap(bytes)
                muxer.writeSampleData(dstAudioTrack, aBuf, meta)
            }
            return true
        } finally {
            runCatching { extractor.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
    }

    internal fun computeDimensions(res: ExportResolution, aspect: AspectRatioOption): Pair<Int, Int> {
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
