package com.example.msa7.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.core.content.ContextCompat
import com.example.msa7.audio.BuiltInSfx
import com.example.msa7.core.AudioClip
import com.example.msa7.core.AudioTrackKind
import com.example.msa7.core.CharacterModel
import com.example.msa7.core.DialogueLine
import com.example.msa7.core.SceneModel

@Composable
fun AudioStudioScreen(
    scene: SceneModel?,
    allCharacters: List<CharacterModel>,
    isRecording: Boolean,
    recordingLevel: Float,
    previewTtsEnabled: Boolean,
    onTogglePreviewTts: (Boolean) -> Unit,
    onStartRecord: () -> Unit,
    onStopRecord: (String?) -> Unit,
    onImportVoice: (Uri, String?) -> Unit,
    onPlayClip: (String) -> Unit,
    onStopPlayback: () -> Unit,
    onUpdateClip: (String, (AudioClip) -> AudioClip) -> Unit,
    onDeleteClip: (String) -> Unit,
    onAddProceduralSfx: (BuiltInSfx) -> Unit,
    onAddDialogue: (String, String, String) -> Unit,
    onPreviewDialogueTts: (DialogueLine) -> Unit,
    onBakeDialogueTts: (DialogueLine) -> Unit,
    onDeleteDialogue: (String) -> Unit,
    onToggleAutoDuck: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var selectedCharId by remember(scene?.id, allCharacters) {
        mutableStateOf(scene?.characters?.firstOrNull()?.characterId ?: allCharacters.firstOrNull()?.id)
    }
    var newDialogueText by remember { mutableStateOf("") }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartRecord()
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportVoice(uri, selectedCharId)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Audio Studio", style = MaterialTheme.typography.headlineMedium)
                Text(
                    if (scene != null) "Active scene: ${scene.title} (${"%.1f".format(scene.durationMs / 1000f)}s)"
                    else "Open a scene in Studio to mix voices, SFX, and music.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (scene == null) {
            item {
                Text("No active scene selected.", color = MaterialTheme.colorScheme.error)
            }
            return@LazyColumn
        }

        // Recording & Import Control Panel
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Voice Capture & Import", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(allCharacters, key = { it.id }) { ch ->
                            FilterChip(
                                selected = selectedCharId == ch.id,
                                onClick = { selectedCharId = ch.id },
                                label = { Text(ch.name) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (isRecording) {
                                    onStopRecord(selectedCharId)
                                } else {
                                    val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (ok) onStartRecord() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("audio_record_button")
                        ) {
                            Icon(if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isRecording) "Stop & Save" else "Record Mic")
                        }
                        OutlinedButton(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            modifier = Modifier.weight(1f).testTag("audio_import_button")
                        ) {
                            Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import Audio")
                        }
                    }
                    if (isRecording) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Recording live microphone level…", style = MaterialTheme.typography.labelSmall, color = Color(0xFFF43F5E))
                            LinearProgressIndicator(
                                progress = { recordingLevel.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Live Preview TTS Voices")
                        Switch(checked = previewTtsEnabled, onCheckedChange = onTogglePreviewTts)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Auto-Duck Music Under Voice")
                        Switch(checked = scene.autoDuckMusic, onCheckedChange = onToggleAutoDuck)
                    }
                }
            }
        }

        // Procedural SFX & Music Synthesizer
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(6.dp))
                        Text("Procedural SFX & Music Synthesizer", style = MaterialTheme.typography.titleMedium)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(BuiltInSfx.entries) { sfx ->
                            FilterChip(
                                selected = false,
                                onClick = { onAddProceduralSfx(sfx) },
                                label = { Text("${sfx.label} (${sfx.kind.label})") },
                                leadingIcon = {
                                    Icon(
                                        if (sfx.kind == AudioTrackKind.MUSIC) Icons.Rounded.MusicNote else Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // Audio Track Clips
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Scene Audio Tracks (${scene.audioClips.size})", style = MaterialTheme.typography.titleLarge)
                OutlinedButton(onClick = onStopPlayback) {
                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Stop All")
                }
            }
        }
        if (scene.audioClips.isEmpty()) {
            item {
                Text("No recorded, imported, or synthesized audio clips yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(scene.audioClips, key = { it.id }) { clip ->
                val badgeColor = when (clip.kind) {
                    AudioTrackKind.VOICE -> Color(0xFF22D3EE)
                    AudioTrackKind.SFX -> Color(0xFFFF9F43)
                    AudioTrackKind.MUSIC -> Color(0xFFA855F7)
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, badgeColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(clip.label, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${clip.kind.label} • Start ${"%.1f".format(clip.startMs / 1000f)}s • Dur ${"%.1f".format(clip.durationMs / 1000f)}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeColor
                                )
                            }
                            IconButton(onClick = { onPlayClip(clip.filePath) }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Clip")
                            }
                            IconButton(onClick = { onDeleteClip(clip.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Clip", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        Text("Volume: ${(clip.volume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = clip.volume,
                            onValueChange = { v -> onUpdateClip(clip.id) { it.copy(volume = v) } },
                            valueRange = 0f..1f
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onUpdateClip(clip.id) { it.copy(startMs = (it.startMs - 500L).coerceAtLeast(0L)) } }) {
                                Text("-0.5s")
                            }
                            OutlinedButton(onClick = { onUpdateClip(clip.id) { it.copy(startMs = it.startMs + 500L) } }) {
                                Text("+0.5s")
                            }
                        }
                    }
                }
            }
        }

        // Bilingual Dialogue & TTS Baker
        item {
            Text("Dialogue & TTS Voice Lines (${scene.dialogue.size})", style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newDialogueText,
                    onValueChange = { newDialogueText = it },
                    placeholder = { Text("Enter English or Arabic dialogue…") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    enabled = newDialogueText.isNotBlank() && selectedCharId != null,
                    onClick = {
                        selectedCharId?.let { onAddDialogue(it, newDialogueText, "neutral") }
                        newDialogueText = ""
                    }
                ) { Text("Add") }
            }
        }
        items(scene.dialogue, key = { it.id }) { line ->
            val speaker = allCharacters.firstOrNull { it.id == line.characterId }?.name ?: "Speaker"
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("$speaker • ${"%.1f".format(line.startMs / 1000f)}s", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                            Text(line.text, style = MaterialTheme.typography.bodyMedium)
                        }
                        IconButton(onClick = { onPreviewDialogueTts(line) }) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = "Speak TTS")
                        }
                        IconButton(onClick = { onDeleteDialogue(line.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Dialogue", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    OutlinedButton(onClick = { onBakeDialogueTts(line) }) {
                        Text("Bake TTS to Editable Audio Track")
                    }
                }
            }
        }
    }
}
