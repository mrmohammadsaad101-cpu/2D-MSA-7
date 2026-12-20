package com.example.msa7.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.msa7.core.AudioClip
import com.example.msa7.core.AudioTrackKind
import com.example.msa7.core.CameraKeyframe
import com.example.msa7.core.CelFrame
import com.example.msa7.core.CharacterModel
import com.example.msa7.core.DialogueLine
import com.example.msa7.core.EasingCurve

sealed interface TimelineSelection {
    data class CharacterClip(val id: String) : TimelineSelection
    data class CameraKey(val id: String) : TimelineSelection
    data class DialogueItem(val id: String) : TimelineSelection
    data class AudioItem(val id: String) : TimelineSelection
    data class CelItem(val index: Int) : TimelineSelection
}

@Composable
fun CameraKeyInspectorCard(
    kf: CameraKeyframe,
    sceneDurationMs: Long,
    isLocked: Boolean,
    onUpdate: ((CameraKeyframe) -> CameraKeyframe) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFFACC15), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Camera Keyframe Inspector", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${"%.2f".format(kf.timeMs / 1000f)}s • ${kf.state.shotLabel}${if (isLocked) " • LOCKED" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFACC15)
                    )
                }
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Close Camera Inspector") }
            }

            if (!isLocked) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        OutlinedButton(onClick = { onUpdate { it.copy(timeMs = (it.timeMs - 100L).coerceAtLeast(0L)) } }) {
                            Icon(Icons.Rounded.FastRewind, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text("-0.1s")
                        }
                    }
                    item {
                        OutlinedButton(onClick = { onUpdate { it.copy(timeMs = (it.timeMs + 100L).coerceAtMost(sceneDurationMs)) } }) {
                            Icon(Icons.Rounded.FastForward, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text("+0.1s")
                        }
                    }
                    item {
                        OutlinedButton(onClick = onDuplicate, modifier = Modifier.testTag("duplicate_cam_key_button")) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Duplicate")
                        }
                    }
                    item {
                        Button(
                            onClick = onDelete,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.testTag("delete_cam_key_button")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delete")
                        }
                    }
                }

                // Shot Presets
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        Triple("Wide", 1.0f, 0f),
                        Triple("Medium", 1.35f, 0f),
                        Triple("Close-Up", 1.75f, -0.05f),
                        Triple("Dramatic", 2.1f, 0.04f)
                    ).forEach { (label, z, px) ->
                        item {
                            FilterChip(
                                selected = kf.state.shotLabel == label,
                                onClick = { onUpdate { it.copy(state = it.state.copy(shotLabel = label, zoom = z, panX = px)) } },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                LabeledSlider("Time", kf.timeMs / 1000f, 0f..(sceneDurationMs / 1000f).coerceAtLeast(1f), { s ->
                    onUpdate { it.copy(timeMs = (s * 1000L).toLong()) }
                }, "${"%.2f".format(kf.timeMs / 1000f)}s")
                LabeledSlider("Zoom", kf.state.zoom, 0.7f..2.5f, { z ->
                    onUpdate { it.copy(state = it.state.copy(zoom = z)) }
                }, "${"%.2f".format(kf.state.zoom)}x")
                LabeledSlider("Pan X", kf.state.panX, -0.45f..0.45f, { px ->
                    onUpdate { it.copy(state = it.state.copy(panX = px)) }
                })
                LabeledSlider("Pan Y", kf.state.panY, -0.35f..0.35f, { py ->
                    onUpdate { it.copy(state = it.state.copy(panY = py)) }
                })
                LabeledSlider("Shake", kf.state.shakeIntensity, 0f..1f, { sh ->
                    onUpdate { it.copy(state = it.state.copy(shakeIntensity = sh)) }
                }, "${(kf.state.shakeIntensity * 100).toInt()}%")
                Text("Easing", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EasingCurve.entries) { curve ->
                        FilterChip(
                            selected = kf.easing == curve,
                            onClick = { onUpdate { it.copy(easing = curve) } },
                            label = { Text(curve.label) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DialogueInspectorCard(
    line: DialogueLine,
    sceneDurationMs: Long,
    allCharacters: List<CharacterModel>,
    isLocked: Boolean,
    onUpdate: ((DialogueLine) -> DialogueLine) -> Unit,
    onPreviewTts: () -> Unit,
    onBakeTts: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF22D3EE), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Dialogue Line Inspector", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${"%.2f".format(line.startMs / 1000f)}s • ${"%.1f".format(line.durationMs / 1000f)}s${if (isLocked) " • LOCKED" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF22D3EE)
                    )
                }
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Close Dialogue Inspector") }
            }

            if (!isLocked) {
                OutlinedTextField(
                    value = line.text,
                    onValueChange = { txt -> onUpdate { it.copy(text = txt) } },
                    label = { Text("Spoken Text (EN / AR)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Speaker", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(allCharacters, key = { it.id }) { ch ->
                        FilterChip(
                            selected = line.characterId == ch.id,
                            onClick = { onUpdate { it.copy(characterId = ch.id) } },
                            label = { Text(ch.name) }
                        )
                    }
                }
                Text("Emotion Tag", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("neutral", "happy", "angry", "sad", "excited", "whisper", "shocked")) { emo ->
                        FilterChip(
                            selected = line.emotionTag.equals(emo, true),
                            onClick = { onUpdate { it.copy(emotionTag = emo) } },
                            label = { Text(emo.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                LabeledSlider("Start Time", line.startMs / 1000f, 0f..(sceneDurationMs / 1000f).coerceAtLeast(1f), { s ->
                    onUpdate { it.copy(startMs = (s * 1000L).toLong()) }
                }, "${"%.2f".format(line.startMs / 1000f)}s")
                LabeledSlider("Duration", line.durationMs / 1000f, 0.3f..12f, { d ->
                    onUpdate { it.copy(durationMs = (d * 1000L).toLong()) }
                }, "${"%.1f".format(line.durationMs / 1000f)}s")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        OutlinedButton(onClick = { onUpdate { it.copy(startMs = (it.startMs - 100L).coerceAtLeast(0L)) } }) { Text("-0.1s") }
                    }
                    item {
                        OutlinedButton(onClick = { onUpdate { it.copy(startMs = (it.startMs + 100L).coerceAtMost(sceneDurationMs)) } }) { Text("+0.1s") }
                    }
                    item {
                        OutlinedButton(onClick = onPreviewTts) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Speak")
                        }
                    }
                    item {
                        OutlinedButton(onClick = onBakeTts) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Bake Audio")
                        }
                    }
                    item {
                        OutlinedButton(onClick = onDuplicate) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Duplicate")
                        }
                    }
                    item {
                        Button(onClick = onDelete, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AudioClipInspectorCard(
    clip: AudioClip,
    sceneDurationMs: Long,
    allCharacters: List<CharacterModel>,
    isLocked: Boolean,
    onUpdate: ((AudioClip) -> AudioClip) -> Unit,
    onPlay: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    val accent = when (clip.kind) {
        AudioTrackKind.VOICE -> Color(0xFF34D399)
        AudioTrackKind.SFX -> Color(0xFFFBBF24)
        AudioTrackKind.MUSIC -> Color(0xFFA78BFA)
    }
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("${clip.kind.label} Clip Inspector", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${"%.2f".format(clip.startMs / 1000f)}s • ${"%.1f".format(clip.durationMs / 1000f)}s${if (isLocked) " • LOCKED" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Close Audio Inspector") }
            }

            if (!isLocked) {
                OutlinedTextField(
                    value = clip.label,
                    onValueChange = { lbl -> onUpdate { it.copy(label = lbl) } },
                    label = { Text("Clip Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AudioTrackKind.entries) { kind ->
                        FilterChip(
                            selected = clip.kind == kind,
                            onClick = { onUpdate { it.copy(kind = kind) } },
                            label = { Text(kind.label) }
                        )
                    }
                }
                Text("Linked Character (for lip-sync & mute)", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = clip.characterId == null,
                            onClick = { onUpdate { it.copy(characterId = null) } },
                            label = { Text("None") }
                        )
                    }
                    items(allCharacters, key = { it.id }) { ch ->
                        FilterChip(
                            selected = clip.characterId == ch.id,
                            onClick = { onUpdate { it.copy(characterId = ch.id) } },
                            label = { Text(ch.name) }
                        )
                    }
                }
                LabeledSlider("Start Time", clip.startMs / 1000f, 0f..(sceneDurationMs / 1000f).coerceAtLeast(1f), { s ->
                    onUpdate { it.copy(startMs = (s * 1000L).toLong()) }
                }, "${"%.2f".format(clip.startMs / 1000f)}s")
                LabeledSlider("Trim Duration", clip.durationMs / 1000f, 0.25f..30f, { d ->
                    onUpdate { it.copy(durationMs = (d * 1000L).toLong()) }
                }, "${"%.1f".format(clip.durationMs / 1000f)}s")
                LabeledSlider("Volume", clip.volume, 0f..1.5f, { v ->
                    onUpdate { it.copy(volume = v) }
                }, "${(clip.volume * 100).toInt()}%")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { OutlinedButton(onClick = { onUpdate { it.copy(startMs = (it.startMs - 500L).coerceAtLeast(0L)) } }) { Text("-0.5s") } }
                    item { OutlinedButton(onClick = { onUpdate { it.copy(startMs = (it.startMs - 100L).coerceAtLeast(0L)) } }) { Text("-0.1s") } }
                    item { OutlinedButton(onClick = { onUpdate { it.copy(startMs = (it.startMs + 100L).coerceAtMost(sceneDurationMs)) } }) { Text("+0.1s") } }
                    item { OutlinedButton(onClick = { onUpdate { it.copy(startMs = (it.startMs + 500L).coerceAtMost(sceneDurationMs)) } }) { Text("+0.5s") } }
                    item {
                        OutlinedButton(onClick = onPlay) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text("Play")
                        }
                    }
                    item {
                        OutlinedButton(onClick = onDuplicate) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Dup")
                        }
                    }
                    item {
                        Button(onClick = onDelete, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text("Del")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CelFrameInspectorCard(
    frame: CelFrame,
    frameIndex: Int,
    canDelete: Boolean,
    isLocked: Boolean,
    onExposureDelta: (Int) -> Unit,
    onDuplicate: () -> Unit,
    onClearLayer: () -> Unit,
    onJumpToDraw: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    val totalStrokes = frame.layers.sumOf { it.strokes.size }
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFFB7185), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Cel Frame F${frameIndex + 1} Inspector", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Hold: ${frame.exposure}f • $totalStrokes strokes • ${frame.layers.size} layers${if (isLocked) " • LOCKED" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFB7185)
                    )
                }
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Close Cel Inspector") }
            }

            if (!isLocked) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { OutlinedButton(onClick = { onExposureDelta(-1) }) { Text("Hold -1f") } }
                    item { OutlinedButton(onClick = { onExposureDelta(1) }) { Text("Hold +1f") } }
                    item {
                        Button(onClick = onJumpToDraw) {
                            Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Draw")
                        }
                    }
                    item {
                        OutlinedButton(onClick = onDuplicate) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Dup")
                        }
                    }
                    item { OutlinedButton(onClick = onClearLayer) { Text("Clear") } }
                    if (canDelete) {
                        item {
                            Button(onClick = onDelete, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                                Text("Del")
                            }
                        }
                    }
                }
            }
        }
    }
}
