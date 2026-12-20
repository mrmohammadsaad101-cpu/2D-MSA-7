package com.example.msa7.video

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Environment
import com.example.msa7.animation.AnimationRenderer
import com.example.msa7.core.ActionPreset
import com.example.msa7.core.AspectRatioOption
import com.example.msa7.core.BackgroundAsset
import com.example.msa7.core.CharacterModel
import com.example.msa7.core.ExportRecord
import com.example.msa7.core.ExportResolution
import com.example.msa7.core.FacialExpressionPreset
import com.example.msa7.core.SceneModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.coroutineContext

/**
 * Exports genuine frame-by-frame PNG image sequences from the 2D MSA 7 renderer,
 * with optional ARGB_8888 chroma-key alpha transparency removal (Green/Blue/Custom).
 */
object PngSequenceExporter {

    suspend fun exportSceneToPngSequence(
        context: Context,
        projectId: String,
        title: String,
        scene: SceneModel,
        allCharacters: List<CharacterModel>,
        backgrounds: List<BackgroundAsset>,
        bgBitmaps: Map<String, Bitmap>,
        customExpressions: List<FacialExpressionPreset>,
        customActions: List<ActionPreset>,
        characterBitmaps: Map<String, Bitmap>,
        resolution: ExportResolution,
        aspect: AspectRatioOption,
        fps: Int,
        transparentChromaKey: Boolean,
        chromaKeyColorHex: Long = 0xFF00B140,
        tolerance: Float = 0.28f,
        softness: Float = 0.10f,
        spillSuppression: Float = 0.35f,
        includeSubtitles: Boolean = false,
        onProgress: (Float, String) -> Unit
    ): ExportRecord = withContext(Dispatchers.IO) {
        val (w, h) = Mp4VideoExporter.computeDimensions(resolution, aspect)
        val safeFps = fps.coerceIn(6, 30)
        // Limit single-sequence frame count nicely so mobile storage stays healthy
        val totalFrames = ((scene.durationMs * safeFps) / 1000L).toInt().coerceIn(1, 360)
        val safeName = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "msa7_seq" }
        val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
        val outDir = File(baseDir, "2D_MSA_7/${safeName}_${System.currentTimeMillis() % 100000}").apply { mkdirs() }

        val bgAsset = backgrounds.firstOrNull { it.id == scene.backgroundId }
        val bgBmp = bgBitmaps[scene.backgroundId]
        val keyColor = if (bgAsset?.category?.equals("Chroma", ignoreCase = true) == true) {
            bgAsset.topColorHex.toInt()
        } else {
            chromaKeyColorHex.toInt()
        }

        val frameBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(frameBitmap)
        var totalBytes = 0L

        for (i in 0 until totalFrames) {
            coroutineContext.ensureActive()
            val timeMs = (i * 1000L) / safeFps
            frameBitmap.eraseColor(Color.TRANSPARENT)

            if (transparentChromaKey && bgAsset == null) {
                // Direct pure-alpha render when no background is selected
                AnimationRenderer.renderScene(
                    canvas = canvas,
                    width = w,
                    height = h,
                    scene = scene,
                    timeMs = timeMs,
                    allCharacters = allCharacters,
                    background = BackgroundAsset("tmp_ck", "Key", topColorHex = chromaKeyColorHex, bottomColorHex = chromaKeyColorHex, category = "Chroma"),
                    backgroundBitmap = null,
                    customExpressions = customExpressions,
                    customActions = customActions,
                    characterBitmaps = characterBitmaps,
                    showSubtitle = includeSubtitles
                )
            } else {
                AnimationRenderer.renderScene(
                    canvas = canvas,
                    width = w,
                    height = h,
                    scene = scene,
                    timeMs = timeMs,
                    allCharacters = allCharacters,
                    background = bgAsset,
                    backgroundBitmap = bgBmp,
                    customExpressions = customExpressions,
                    customActions = customActions,
                    characterBitmaps = characterBitmaps,
                    showSubtitle = includeSubtitles
                )
            }

            val outputBmp = if (transparentChromaKey) {
                AnimationRenderer.applyChromaKey(
                    source = frameBitmap,
                    keyColor = keyColor,
                    tolerance = tolerance,
                    softness = softness,
                    spillSuppression = spillSuppression
                )
            } else {
                frameBitmap
            }

            val file = File(outDir, "frame_${"%04d".format(i + 1)}.png")
            FileOutputStream(file).use { out ->
                outputBmp.compress(Bitmap.CompressFormat.PNG, 92, out)
            }
            totalBytes += file.length()
            if (outputBmp !== frameBitmap) outputBmp.recycle()

            val prog = (i + 1).toFloat() / totalFrames
            onProgress(prog, "PNG frame ${i + 1}/$totalFrames${if (transparentChromaKey) " (alpha keyed)" else ""}")
        }
        frameBitmap.recycle()

        ExportRecord(
            projectId = projectId,
            sceneTitle = "$title ($totalFrames PNG${if (transparentChromaKey) " Alpha" else ""})",
            filePath = outDir.absolutePath,
            contentUri = null,
            resolution = "${w}x${h}",
            fps = safeFps,
            aspectRatio = aspect.label,
            durationMs = scene.durationMs,
            sizeBytes = totalBytes
        )
    }
}
