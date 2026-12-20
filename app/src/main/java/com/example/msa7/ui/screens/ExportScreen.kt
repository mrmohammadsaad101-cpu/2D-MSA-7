package com.example.msa7.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.WarningAmber
import com.example.msa7.core.AspectRatioOption
import com.example.msa7.core.ExportRecord
import com.example.msa7.core.ExportResolution
import com.example.msa7.core.ProjectModel
import com.example.msa7.core.SceneModel
import com.example.msa7.core.SceneTransition
import com.example.msa7.ui.ExportTaskState
import com.example.msa7.video.Mp4VideoExporter

@Composable
fun ExportScreen(
    project: ProjectModel?,
    scenes: List<SceneModel>,
    activeScene: SceneModel?,
    exports: List<ExportRecord>,
    exportState: ExportTaskState,
    onStartExport: (
        title: String,
        scenesToRender: List<SceneModel>,
        res: ExportResolution,
        aspect: AspectRatioOption,
        fps: Int,
        subtitles: Boolean,
        titleCard: Boolean,
        outroCard: Boolean,
        includeAudio: Boolean,
        includeTtsVoices: Boolean
    ) -> Unit,
    onStartWavExport: (title: String, scenesToRender: List<SceneModel>, includeAudio: Boolean, includeTtsVoices: Boolean) -> Unit = { _, _, _, _ -> },
    onStartPngSequenceExport: (title: String, scene: SceneModel, res: ExportResolution, aspect: AspectRatioOption, fps: Int, transparentKey: Boolean, keyColorHex: Long, includeSubtitles: Boolean) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onSetSceneTransition: (String, SceneTransition) -> Unit = { _, _ -> },
    onMoveSceneOrder: (String, String, Boolean) -> Unit = { _, _, _ -> },
    onDismissState: () -> Unit
) {
    val context = LocalContext.current
    var renderTitle by remember(project?.id, activeScene?.id) {
        mutableStateOf(project?.title ?: activeScene?.title ?: "MSA7 Cartoon")
    }
    var renderFullEpisode by remember { mutableStateOf(true) }
    var resolution by remember { mutableStateOf(ExportResolution.P720) }
    var aspect by remember { mutableStateOf(AspectRatioOption.LANDSCAPE_16_9) }
    var fps by remember { mutableIntStateOf(24) }
    var subtitles by remember { mutableStateOf(true) }
    var titleCard by remember { mutableStateOf(true) }
    var outroCard by remember { mutableStateOf(true) }
    var includeAudio by remember { mutableStateOf(true) }
    var includeTtsVoices by remember { mutableStateOf(true) }
    var pngAlphaKey by remember { mutableStateOf(true) }
    var pngKeyColorHex by remember { mutableStateOf(0xFF00B140L) }

    val projectScenes = remember(scenes, project?.id) {
        val list = if (project != null) scenes.filter { it.projectId == project.id } else scenes
        list.sortedBy { it.sceneNumber }
    }
    val scenesToRender = if (renderFullEpisode) projectScenes else listOfNotNull(activeScene)
    val preflight = remember(scenesToRender, resolution, aspect, fps) {
        Mp4VideoExporter.validateExport(scenesToRender, resolution, aspect, fps)
    }
    val totalSec = preflight.totalDurationMs / 1000f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Production & Video Export", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Renders genuine H.264 MP4 video directly from the 2D MSA 7 animation engine via MediaCodec + MediaMuxer.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Render Configuration Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = renderTitle,
                        onValueChange = { renderTitle = it },
                        label = { Text("Export Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = renderFullEpisode,
                            onClick = { renderFullEpisode = true },
                            label = { Text("Full Episode (${projectScenes.size} scenes)") }
                        )
                        FilterChip(
                            selected = !renderFullEpisode,
                            onClick = { renderFullEpisode = false },
                            label = { Text("Current Scene") }
                        )
                    }

                    Text("Resolution", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ExportResolution.entries) { r ->
                            FilterChip(selected = resolution == r, onClick = { resolution = r }, label = { Text(r.label) })
                        }
                    }

                    Text("Aspect Ratio", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AspectRatioOption.entries) { ar ->
                            FilterChip(selected = aspect == ar, onClick = { aspect = ar }, label = { Text(ar.label) })
                        }
                    }

                    Text("Frame Rate", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(12, 24, 25, 30, 60)) { f ->
                            FilterChip(selected = fps == f, onClick = { fps = f }, label = { Text("$f FPS") })
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Burn-in Subtitles")
                        Switch(checked = subtitles, onCheckedChange = { subtitles = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Opening Title Card")
                        Switch(checked = titleCard, onCheckedChange = { titleCard = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Ending Credits Card")
                        Switch(checked = outroCard, onCheckedChange = { outroCard = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Include Recorded & Imported Voices")
                        Switch(checked = includeAudio, onCheckedChange = { includeAudio = it }, modifier = Modifier.testTag("export_include_audio_switch"))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Include Auto TTS Dialogue Voices")
                        Switch(checked = includeTtsVoices, onCheckedChange = { includeTtsVoices = it }, modifier = Modifier.testTag("export_include_tts_switch"))
                    }

                    // Pre-Flight Validation Summary
                    Surface(
                        color = if (preflight.issues.isEmpty()) Color(0xFF0E3A2B) else Color(0xFF3B280D),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (preflight.issues.isEmpty()) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = if (preflight.issues.isEmpty()) Color(0xFF34D399) else Color(0xFFFBBF24),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Pre-Flight: ${preflight.width}×${preflight.height} • ${preflight.totalFrames} frames • ~${preflight.estimatedSizeKb} KB",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                            if (preflight.issues.isNotEmpty()) {
                                Text(
                                    "${preflight.issues.size} continuity warning(s): ${preflight.issues.first().first} — ${preflight.issues.first().second.message}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFDE68A)
                                )
                            } else {
                                Text("All scenes passed QA continuity checks.", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA7F3D0))
                            }
                        }
                    }

                    Text(
                        "Total duration: ${"%.1f".format(totalSec)}s • H.264 AVC + AAC Audio",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    Button(
                        enabled = scenesToRender.isNotEmpty() && exportState !is ExportTaskState.Rendering,
                        onClick = {
                            onStartExport(renderTitle, scenesToRender, resolution, aspect, fps, subtitles, titleCard, outroCard, includeAudio, includeTtsVoices)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("export_mp4_button")
                    ) {
                        Icon(Icons.Rounded.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Render MP4 Video (With Voices)")
                    }
                    OutlinedButton(
                        enabled = scenesToRender.isNotEmpty() && exportState !is ExportTaskState.Rendering,
                        onClick = {
                            onStartWavExport(renderTitle, scenesToRender, includeAudio, includeTtsVoices)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("export_wav_button")
                    ) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export Audio Only (WAV)")
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("PNG Sequence Alpha Chroma Key")
                        Switch(checked = pngAlphaKey, onCheckedChange = { pngAlphaKey = it })
                    }
                    if (pngAlphaKey) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("Green" to 0xFF00B140L, "Blue" to 0xFF0047ABL, "Black" to 0xFF000000L, "White" to 0xFFFFFFFFL)) { (lbl, col) ->
                                FilterChip(selected = pngKeyColorHex == col, onClick = { pngKeyColorHex = col }, label = { Text(lbl) })
                            }
                        }
                    }
                    OutlinedButton(
                        enabled = activeScene != null && exportState !is ExportTaskState.Rendering,
                        onClick = {
                            activeScene?.let { sc ->
                                onStartPngSequenceExport(renderTitle, sc, resolution, aspect, fps, pngAlphaKey, pngKeyColorHex, subtitles)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("export_png_sequence_button")
                    ) {
                        Text(if (pngAlphaKey) "Export Transparent PNG Sequence" else "Export PNG Image Sequence")
                    }
                }
            }
        }

        // Episode Scene Sequence & Transitions Editor
        if (renderFullEpisode && projectScenes.isNotEmpty()) {
            item { Text("Episode Sequence & Transitions", style = MaterialTheme.typography.titleLarge) }
            items(projectScenes, key = { "seq_${it.id}" }) { sc ->
                val idx = projectScenes.indexOf(sc)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("#${sc.sceneNumber} ${sc.title}", style = MaterialTheme.typography.titleMedium)
                                Text("${"%.1f".format(sc.durationMs / 1000f)}s • ${sc.clips.size} clips • ${sc.dialogue.size} lines", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row {
                                androidx.compose.material3.IconButton(
                                    enabled = idx > 0,
                                    onClick = { onMoveSceneOrder(sc.projectId, sc.id, true) }
                                ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Scene Up") }
                                androidx.compose.material3.IconButton(
                                    enabled = idx < projectScenes.lastIndex,
                                    onClick = { onMoveSceneOrder(sc.projectId, sc.id, false) }
                                ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Scene Down") }
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(SceneTransition.entries) { tr ->
                                FilterChip(
                                    selected = sc.transition == tr,
                                    onClick = { onSetSceneTransition(sc.id, tr) },
                                    label = { Text(tr.label) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Export Progress / Result Banner
        when (exportState) {
            is ExportTaskState.Rendering -> item {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Rendering H.264 MP4… ${(exportState.progress * 100).toInt()}%", style = MaterialTheme.typography.titleMedium)
                        LinearProgressIndicator(progress = { exportState.progress }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)))
                        Text(exportState.status, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            is ExportTaskState.Done -> item {
                Surface(color = Color(0xFF0E3A2B), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF34D399))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Export Complete: ${exportState.record.sceneTitle}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text("${exportState.record.resolution} • ${exportState.record.fps} FPS • ${exportState.record.sizeBytes / 1024} KB", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA7F3D0))
                        }
                        OutlinedButton(onClick = onDismissState) { Text("OK") }
                    }
                }
            }
            is ExportTaskState.Error -> item {
                Surface(color = MaterialTheme.colorScheme.error.copy(alpha = 0.2f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(10.dp))
                        Text(exportState.message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = onDismissState) { Text("Dismiss") }
                    }
                }
            }
            ExportTaskState.Idle -> {}
        }

        // Exported Videos History
        item {
            Text("Exported Videos (${exports.size})", style = MaterialTheme.typography.titleLarge)
        }
        if (exports.isEmpty()) {
            item {
                Text("No exported MP4 videos yet. Tap Render MP4 Video above to produce your first episode.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(exports, key = { it.id }) { rec ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VideoFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.sceneTitle, style = MaterialTheme.typography.titleMedium)
                            Text("${rec.resolution} • ${rec.aspectRatio} • ${rec.fps} FPS • ${rec.sizeBytes / 1024} KB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (rec.contentUri != null) {
                            OutlinedButton(onClick = {
                                runCatching {
                                    val i = Intent(Intent.ACTION_VIEW).apply {
                                        val mime = if (rec.filePath.endsWith(".wav", ignoreCase = true)) "audio/wav" else "video/mp4"
                                        setDataAndType(Uri.parse(rec.contentUri), mime)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(i)
                                }
                            }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Play")
                            }
                        }
                    }
                }
            }
        }
    }
}
