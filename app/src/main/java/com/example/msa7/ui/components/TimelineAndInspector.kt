package com.example.msa7.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.msa7.animation.AnimationMath
import com.example.msa7.animation.ContinuityIssue
import com.example.msa7.animation.IssueSeverity
import com.example.msa7.core.ActionPreset
import com.example.msa7.core.AudioTrackKind
import com.example.msa7.core.CharacterModel
import com.example.msa7.core.CharacterTimelineClip
import com.example.msa7.core.EasingCurve
import com.example.msa7.core.FacialExpressionPreset
import com.example.msa7.core.SceneModel

/**
 * Interactive zoomable multi-track NLE timeline strip:
 * Tracks: CAM keyframes, per-character Action clips, Dialogue lip-sync lines, Voiceover clips, Cel frames.
 */
@Composable
fun ProNleTimeline(
    scene: SceneModel,
    allCharacters: List<CharacterModel>,
    playheadMs: Long,
    isPlaying: Boolean,
    selectedClipId: String?,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectClip: (String?) -> Unit,
    onAddCameraKey: () -> Unit
) {
    var zoomFactor by remember { mutableFloatStateOf(1.0f) }
    val scrollState = rememberScrollState()
    val durSec = (scene.durationMs.coerceAtLeast(1000L) / 1000f)
    val pxPerSec = 58f * zoomFactor
    val trackContentW: Dp = (durSec * pxPerSec).coerceAtLeast(300f).dp
    val labelColW = 54.dp

    Surface(color = MaterialTheme.colorScheme.surfaceVariant, tonalElevation = 2.dp) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
            // Transport + Zoom Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onTogglePlay, modifier = Modifier.testTag("play_pause_button")) {
                    Icon(
                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play or Pause",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = { onSeek(0L) }) {
                    Icon(Icons.Rounded.Stop, contentDescription = "Stop")
                }
                Slider(
                    value = playheadMs.toFloat(),
                    onValueChange = { onSeek(it.toLong()) },
                    valueRange = 0f..scene.durationMs.coerceAtLeast(1000L).toFloat(),
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Rounded.ZoomIn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                FilterChip(
                    selected = false,
                    onClick = {
                        zoomFactor = when {
                            zoomFactor < 1.2f -> 2.0f
                            zoomFactor < 2.5f -> 3.2f
                            else -> 1.0f
                        }
                    },
                    label = { Text("${"%.0f".format(zoomFactor)}x", fontSize = 11.sp) },
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            // Multi-Track Ruler & Lanes
            Row(modifier = Modifier.fillMaxWidth()) {
                // Fixed Track Header Labels
                Column(modifier = Modifier.width(labelColW), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.height(22.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Videocam,
                            contentDescription = "Add camera keyframe",
                            tint = Color(0xFFFACC15),
                            modifier = Modifier.size(14.dp).clickable { onAddCameraKey() }
                        )
                        Spacer(Modifier.width(3.dp))
                        Text("CAM", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFFFACC15))
                    }
                    scene.characters.forEach { inst ->
                        val name = allCharacters.firstOrNull { it.id == inst.characterId }?.name?.take(6) ?: "Char"
                        Box(modifier = Modifier.height(24.dp).fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (scene.dialogue.isNotEmpty()) {
                        Box(modifier = Modifier.height(20.dp).fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            Text("DLG", style = MaterialTheme.typography.labelSmall, color = Color(0xFF22D3EE))
                        }
                    }
                    val voiceClips = scene.audioClips.filter { it.kind == AudioTrackKind.VOICE }
                    val sfxClips = scene.audioClips.filter { it.kind == AudioTrackKind.SFX }
                    val musicClips = scene.audioClips.filter { it.kind == AudioTrackKind.MUSIC }
                    if (voiceClips.isNotEmpty()) {
                        Box(modifier = Modifier.height(20.dp).fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            Text("VO", style = MaterialTheme.typography.labelSmall, color = Color(0xFF34D399))
                        }
                    }
                    if (sfxClips.isNotEmpty()) {
                        Box(modifier = Modifier.height(20.dp).fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            Text("SFX", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFBBF24))
                        }
                    }
                    if (musicClips.isNotEmpty()) {
                        Box(modifier = Modifier.height(20.dp).fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            Text("MUS", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA78BFA))
                        }
                    }
                }

                // Horizontally Scrollable Track Lanes
                Box(modifier = Modifier.weight(1f).horizontalScroll(scrollState)) {
                    Column(modifier = Modifier.width(trackContentW), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        // CAM Keyframe Track
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF1A1F2C))
                        ) {
                            // Second ticks
                            val totalS = durSec.toInt()
                            for (sec in 0..totalS) {
                                val xDp = (sec * pxPerSec).dp
                                Box(
                                    modifier = Modifier
                                        .offset(x = xDp)
                                        .width(1.dp)
                                        .height(6.dp)
                                        .align(Alignment.BottomStart)
                                        .background(Color.White.copy(alpha = 0.25f))
                                )
                                Text(
                                    "${sec}s",
                                    fontSize = 8.sp,
                                    color = Color.White.copy(alpha = 0.5f),
                                    modifier = Modifier.offset(x = xDp + 2.dp, y = 1.dp)
                                )
                            }
                            scene.cameraKeyframes.forEach { kf ->
                                val xDp = ((kf.timeMs / 1000f) * pxPerSec).dp
                                Box(
                                    modifier = Modifier
                                        .offset(x = xDp - 5.dp, y = 5.dp)
                                        .size(12.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFFFACC15))
                                        .border(1.dp, Color.Black, RoundedCornerShape(3.dp))
                                        .clickable { onSeek(kf.timeMs) }
                                )
                            }
                        }

                        // Character Clip Tracks
                        scene.characters.forEach { inst ->
                            val charClips = scene.clips.filter { it.characterId == inst.characterId }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(24.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF151924))
                            ) {
                                charClips.forEach { clip ->
                                    val xDp = ((clip.startMs / 1000f) * pxPerSec).dp
                                    val wDp = (((clip.endMs - clip.startMs).coerceAtLeast(250L) / 1000f) * pxPerSec).dp.coerceAtLeast(28.dp)
                                    val isSelected = clip.id == selectedClipId
                                    val isCurrent = playheadMs in clip.startMs..clip.endMs
                                    Box(
                                        modifier = Modifier
                                            .offset(x = xDp)
                                            .width(wDp)
                                            .height(24.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    isCurrent -> MaterialTheme.colorScheme.primaryContainer
                                                    else -> Color(0xFF283248)
                                                }
                                            )
                                            .border(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.outline,
                                                shape = RoundedCornerShape(5.dp)
                                            )
                                            .clickable {
                                                onSelectClip(if (isSelected) null else clip.id)
                                                onSeek(clip.startMs)
                                            }
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(
                                            text = clip.actionId.removePrefix("act_"),
                                            fontSize = 9.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = if (isSelected) Color.Black else Color.White,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }

                        // Dialogue Lip-Sync Track
                        if (scene.dialogue.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(20.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF102029))
                            ) {
                                scene.dialogue.forEach { dl ->
                                    val xDp = ((dl.startMs / 1000f) * pxPerSec).dp
                                    val wDp = ((dl.durationMs.coerceAtLeast(300L) / 1000f) * pxPerSec).dp.coerceAtLeast(24.dp)
                                    Box(
                                        modifier = Modifier
                                            .offset(x = xDp)
                                            .width(wDp)
                                            .height(20.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFF0E7490))
                                            .clickable { onSeek(dl.startMs) }
                                            .padding(horizontal = 3.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(dl.text, fontSize = 8.sp, maxLines = 1, color = Color.White, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }

                        // Separate VO, SFX, and MUSIC Waveform Tracks
                        val voiceClipsLane = scene.audioClips.filter { it.kind == AudioTrackKind.VOICE }
                        val sfxClipsLane = scene.audioClips.filter { it.kind == AudioTrackKind.SFX }
                        val musicClipsLane = scene.audioClips.filter { it.kind == AudioTrackKind.MUSIC }
                        if (voiceClipsLane.isNotEmpty()) {
                            AudioLaneRow(voiceClipsLane, pxPerSec, Color(0xFF0F261F), Color(0xFF047857), onSeek)
                        }
                        if (sfxClipsLane.isNotEmpty()) {
                            AudioLaneRow(sfxClipsLane, pxPerSec, Color(0xFF281E0B), Color(0xFFB45309), onSeek)
                        }
                        if (musicClipsLane.isNotEmpty()) {
                            AudioLaneRow(musicClipsLane, pxPerSec, Color(0xFF1F1634), Color(0xFF6D28D9), onSeek)
                        }
                    }

                    // Live Playhead Hairline
                    val phX = ((playheadMs / 1000f) * pxPerSec).dp
                    val audioLaneCount = listOf(
                        scene.audioClips.any { it.kind == AudioTrackKind.VOICE },
                        scene.audioClips.any { it.kind == AudioTrackKind.SFX },
                        scene.audioClips.any { it.kind == AudioTrackKind.MUSIC }
                    ).count { it }
                    val totalH = (24 + scene.characters.size * 27 + (if (scene.dialogue.isNotEmpty()) 23 else 0) + audioLaneCount * 23).dp
                    Box(
                        modifier = Modifier
                            .offset(x = phX)
                            .width(2.dp)
                            .height(totalH)
                            .background(Color(0xFFF43F5E))
                    )
                }
            }
        }
    }
}

/**
 * Full NLE Clip Inspector Panel for editing easing, speed, intensity, blend-in, trim, split, duplicate, and swap.
 */
@Composable
fun ClipInspectorCard(
    clip: CharacterTimelineClip,
    sceneDurationMs: Long,
    characterName: String,
    actions: List<ActionPreset>,
    expressions: List<FacialExpressionPreset>,
    onUpdate: ((CharacterTimelineClip) -> CharacterTimelineClip) -> Unit,
    onShift: (Long) -> Unit,
    onSplit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Clip Inspector • $characterName", style = MaterialTheme.typography.titleMedium)
                    Text("${"%.1f".format(clip.startMs / 1000f)}s → ${"%.1f".format(clip.endMs / 1000f)}s (${clip.easing.label})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Close Inspector") }
            }

            // Quick NLE Actions Row
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    OutlinedButton(onClick = { onShift(-500L) }) {
                        Icon(Icons.Rounded.FastRewind, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("-0.5s")
                    }
                }
                item {
                    OutlinedButton(onClick = { onShift(500L) }) {
                        Icon(Icons.Rounded.FastForward, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("+0.5s")
                    }
                }
                item {
                    OutlinedButton(onClick = onSplit, modifier = Modifier.testTag("split_clip_button")) {
                        Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Split")
                    }
                }
                item {
                    OutlinedButton(onClick = onDuplicate, modifier = Modifier.testTag("duplicate_clip_button")) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Duplicate")
                    }
                }
                item {
                    Button(
                        onClick = onDelete,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("delete_clip_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Delete")
                    }
                }
            }

            // Easing Curve Visual Graph Editor + Presets
            Text("Curve Editor & Motion Principles", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EasingCurveGraph(
                    curve = clip.easing,
                    modifier = Modifier
                        .size(width = 120.dp, height = 74.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0F1420))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(clip.easing.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        when (clip.easing) {
                            EasingCurve.OVERSHOOT -> "Snaps past target & settles back cleanly"
                            EasingCurve.ANTICIPATION -> "Pulls back before launching forward"
                            EasingCurve.BOUNCE -> "Playful cartoon rebound landing"
                            EasingCurve.ELASTIC -> "Springy rubber-hose wobble"
                            EasingCurve.STEPPED -> "Classic hand-drawn 'on 2s' timing"
                            EasingCurve.EASE_IN -> "Slow start, snappy finish"
                            EasingCurve.EASE_OUT -> "Fast launch, soft settle"
                            EasingCurve.EASE_IN_OUT -> "Smooth cinematic S-curve"
                            EasingCurve.LINEAR -> "Constant mechanical speed"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(EasingCurve.entries) { curve ->
                    FilterChip(
                        selected = clip.easing == curve,
                        onClick = { onUpdate { it.copy(easing = curve) } },
                        label = { Text(curve.label) }
                    )
                }
            }

            // Cartoon Motion Modifiers (Anticipation / Overshoot / Squash & Stretch)
            LabeledSlider(
                "Anticipation Recoil",
                clip.anticipation,
                0f..1f,
                { v -> onUpdate { c -> c.copy(anticipation = v) } },
                "${(clip.anticipation * 100).toInt()}%"
            )
            LabeledSlider(
                "Overshoot Settle",
                clip.overshoot,
                0f..1f,
                { v -> onUpdate { c -> c.copy(overshoot = v) } },
                "${(clip.overshoot * 100).toInt()}%"
            )
            LabeledSlider(
                "Squash & Stretch",
                clip.squashStretch,
                0f..1f,
                { v -> onUpdate { c -> c.copy(squashStretch = v) } },
                "${(clip.squashStretch * 100).toInt()}%"
            )

            // Trim & Motion Sliders
            LabeledSlider("Start Time", clip.startMs.toFloat(), 0f..(clip.endMs - 250L).coerceAtLeast(0L).toFloat(), {
                onUpdate { c -> c.copy(startMs = it.toLong()) }
            }, "${"%.1f".format(clip.startMs / 1000f)}s")
            LabeledSlider("End Time", clip.endMs.toFloat(), (clip.startMs + 250L).toFloat()..sceneDurationMs.coerceAtLeast(1000L).toFloat(), {
                onUpdate { c -> c.copy(endMs = it.toLong()) }
            }, "${"%.1f".format(clip.endMs / 1000f)}s")
            LabeledSlider("Speed", clip.speed, 0.25f..2.5f, { onUpdate { c -> c.copy(speed = it) } }, "${"%.2f".format(clip.speed)}x")
            LabeledSlider("Intensity", clip.intensity, 0.2f..2.0f, { onUpdate { c -> c.copy(intensity = it) } }, "${"%.2f".format(clip.intensity)}x")
            LabeledSlider("Cross-Blend In", clip.blendInMs.toFloat(), 0f..700f, { onUpdate { c -> c.copy(blendInMs = it.toLong()) } }, "${clip.blendInMs}ms")

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Reverse", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.width(6.dp))
                    Switch(checked = clip.reversed, onCheckedChange = { r -> onUpdate { it.copy(reversed = r) } })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Face Right", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.width(6.dp))
                    Switch(checked = clip.facingRight, onCheckedChange = { fr -> onUpdate { it.copy(facingRight = fr) } })
                }
            }

            // Quick Action Swap
            Text("Swap Action", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(actions.take(20), key = { it.id }) { a ->
                    FilterChip(
                        selected = clip.actionId == a.id,
                        onClick = { onUpdate { it.copy(actionId = a.id) } },
                        label = { Text(a.name, maxLines = 1) }
                    )
                }
            }

            // Quick Expression Swap
            Text("Swap Expression", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(expressions.take(20), key = { it.id }) { e ->
                    FilterChip(
                        selected = clip.expressionId == e.id,
                        onClick = { onUpdate { it.copy(expressionId = e.id) } },
                        label = { Text(e.name, maxLines = 1) }
                    )
                }
            }
        }
    }
}

/**
 * Automated Continuity & QA Diagnostics Modal with 1-tap deterministic auto-fixes.
 */
@Composable
fun ContinuityQaDialog(
    issues: List<ContinuityIssue>,
    onApplyFix: (ContinuityIssue) -> Unit,
    onFixAll: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    if (issues.isEmpty()) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = if (issues.isEmpty()) Color(0xFF34D399) else Color(0xFFF59E0B)
                )
                Text(if (issues.isEmpty()) "Scene QA: All Clear" else "Scene QA (${issues.size} issues)")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (issues.isEmpty()) {
                    Text("No overlapping clips, off-screen staging, orphaned dialogue, or extreme camera framing detected. Ready to export!")
                } else {
                    issues.forEach { issue ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (issue.severity == IssueSeverity.ERROR) Icons.Rounded.ErrorOutline else Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = if (issue.severity == IssueSeverity.ERROR) MaterialTheme.colorScheme.error else Color(0xFFF59E0B),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(issue.message, style = MaterialTheme.typography.bodySmall)
                                }
                                OutlinedButton(onClick = { onApplyFix(issue) }) {
                                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(issue.autoFixLabel)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (issues.isNotEmpty()) {
                Button(onClick = { onFixAll(); onDismiss() }) { Text("Fix All") }
            } else {
                Button(onClick = onDismiss) { Text("OK") }
            }
        },
        dismissButton = {
            if (issues.isNotEmpty()) {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

@Composable
private fun AudioLaneRow(
    clips: List<com.example.msa7.core.AudioClip>,
    pxPerSec: Float,
    bgColor: Color,
    barColor: Color,
    onSeek: (Long) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(20.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
    ) {
        clips.forEach { ac ->
            val xDp = ((ac.startMs / 1000f) * pxPerSec).dp
            val wDp = ((ac.durationMs.coerceAtLeast(300L) / 1000f) * pxPerSec).dp.coerceAtLeast(24.dp)
            Box(
                modifier = Modifier
                    .offset(x = xDp)
                    .width(wDp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor)
                    .clickable { onSeek(ac.startMs) }
                    .padding(horizontal = 3.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(ac.label, fontSize = 8.sp, maxLines = 1, color = Color.White, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun EasingCurveGraph(
    curve: EasingCurve,
    modifier: Modifier = Modifier
) {
    val pts = remember(curve) { AnimationMath.sampleCurvePoints(curve, 40) }
    val primary = MaterialTheme.colorScheme.primary
    val accent = MaterialTheme.colorScheme.secondary
    Canvas(modifier = modifier.padding(8.dp)) {
        val pad = 4f
        val gw = (size.width - pad * 2f).coerceAtLeast(1f)
        val gh = (size.height - pad * 2f).coerceAtLeast(1f)

        // Subtle baseline grid
        drawLine(Color.White.copy(alpha = 0.14f), Offset(pad, pad), Offset(pad + gw, pad), strokeWidth = 1f)
        drawLine(Color.White.copy(alpha = 0.14f), Offset(pad, pad + gh), Offset(pad + gw, pad + gh), strokeWidth = 1f)
        drawLine(Color.White.copy(alpha = 0.10f), Offset(pad, pad + gh), Offset(pad + gw, pad), strokeWidth = 1f)

        // Plot curve mapped with overshoot/anticipation headroom (-0.25..1.25)
        fun mapY(v: Float): Float {
            val norm = (v + 0.2f) / 1.4f
            return pad + gh * (1f - norm.coerceIn(-0.08f, 1.08f))
        }

        val path = Path().apply {
            pts.forEachIndexed { idx, (x, y) ->
                val px = pad + x * gw
                val py = mapY(y)
                if (idx == 0) moveTo(px, py) else lineTo(px, py)
            }
        }
        drawPath(
            path = path,
            color = primary,
            style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(accent, radius = 4f, center = Offset(pad, mapY(pts.first().second)))
        drawCircle(accent, radius = 4f, center = Offset(pad + gw, mapY(pts.last().second)))
    }
}
