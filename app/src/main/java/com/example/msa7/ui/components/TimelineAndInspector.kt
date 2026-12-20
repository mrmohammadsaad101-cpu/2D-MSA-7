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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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

private fun formatTimecode(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val mins = (safe / 60000L)
    val secs = (safe % 60000L) / 1000L
    val tenths = (safe % 1000L) / 100L
    return "%02d:%02d.%d".format(mins, secs, tenths)
}

/**
 * Interactive zoomable multi-track NLE timeline strip:
 * Tracks: CAM keyframes, per-character Action clips, Dialogue lip-sync lines, VO, SFX, MUSIC, and CEL frames.
 * Every track supports Mute (M), Lock (L), Hide (V) controls, and every item is selectable and editable.
 */
@Composable
fun ProNleTimeline(
    scene: SceneModel,
    allCharacters: List<CharacterModel>,
    playheadMs: Long,
    isPlaying: Boolean,
    selection: TimelineSelection?,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelect: (TimelineSelection?) -> Unit,
    onAddCameraKey: () -> Unit,
    onToggleMute: (String) -> Unit = {},
    onToggleLock: (String) -> Unit = {},
    onToggleHidden: (String) -> Unit = {},
    onAdjustDuration: (Long) -> Unit = {}
) {
    var zoomFactor by remember { mutableFloatStateOf(1.0f) }
    val scrollState = rememberScrollState()
    val durSec = (scene.durationMs.coerceAtLeast(1000L) / 1000f)
    val pxPerSec = 60f * zoomFactor
    val trackContentW: Dp = (durSec * pxPerSec).coerceAtLeast(280f).dp
    val labelColW = 108.dp
    val frameStepMs = (1000L / scene.fps.coerceAtLeast(12))

    // Collect all notable timeline jump timestamps for Prev/Next navigation
    val keyTimes = remember(scene.cameraKeyframes, scene.clips, scene.dialogue, scene.audioClips) {
        (listOf(0L, scene.durationMs) +
            scene.cameraKeyframes.map { it.timeMs } +
            scene.clips.map { it.startMs } +
            scene.dialogue.map { it.startMs } +
            scene.audioClips.map { it.startMs }
            ).distinct().sorted()
    }

    val voiceClips = scene.audioClips.filter { it.kind == AudioTrackKind.VOICE }
    val sfxClips = scene.audioClips.filter { it.kind == AudioTrackKind.SFX }
    val musicClips = scene.audioClips.filter { it.kind == AudioTrackKind.MUSIC }

    val laneHeight = 26.dp
    val laneSpacing = 3.dp

    Surface(color = MaterialTheme.colorScheme.surfaceVariant, tonalElevation = 2.dp) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
            // Row 1: Primary Transport + Scrubber + Timecode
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
                Text(
                    "${formatTimecode(playheadMs)} / ${formatTimecode(scene.durationMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }

            // Row 2: Precision Nudge (-1f/+1f, -0.1s/+0.1s, Prev/Next Key, Zoom, Scene Duration)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
            ) {
                item {
                    FilterChip(
                        selected = false,
                        onClick = {
                            val prev = keyTimes.lastOrNull { it < playheadMs - 40L } ?: 0L
                            onSeek(prev)
                        },
                        label = { Text("Prev", fontSize = 10.sp) },
                        leadingIcon = { Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous Keyframe", modifier = Modifier.size(14.dp)) }
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onSeek((playheadMs - frameStepMs).coerceAtLeast(0L)) },
                        label = { Text("-1f", fontSize = 10.sp) }
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onSeek((playheadMs + frameStepMs).coerceAtMost(scene.durationMs)) },
                        label = { Text("+1f", fontSize = 10.sp) }
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onSeek((playheadMs - 100L).coerceAtLeast(0L)) },
                        label = { Text("-0.1s", fontSize = 10.sp) }
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onSeek((playheadMs + 100L).coerceAtMost(scene.durationMs)) },
                        label = { Text("+0.1s", fontSize = 10.sp) }
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = {
                            val next = keyTimes.firstOrNull { it > playheadMs + 40L } ?: scene.durationMs
                            onSeek(next)
                        },
                        label = { Text("Next", fontSize = 10.sp) },
                        trailingIcon = { Icon(Icons.Rounded.SkipNext, contentDescription = "Next Keyframe", modifier = Modifier.size(14.dp)) }
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onAdjustDuration(-2000L) },
                        label = { Text("-2s Len", fontSize = 10.sp) }
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onAdjustDuration(2000L) },
                        label = { Text("+2s Len", fontSize = 10.sp) }
                    )
                }
                item {
                    FilterChip(
                        selected = zoomFactor > 1.2f,
                        onClick = {
                            zoomFactor = when {
                                zoomFactor < 1.2f -> 2.0f
                                zoomFactor < 2.5f -> 3.6f
                                else -> 1.0f
                            }
                        },
                        label = { Text("${"%.0f".format(zoomFactor)}x", fontSize = 10.sp) },
                        leadingIcon = { Icon(Icons.Rounded.ZoomIn, contentDescription = "Cycle Zoom", modifier = Modifier.size(14.dp)) }
                    )
                }
            }

            // Multi-Track Ruler & Lanes
            Row(modifier = Modifier.fillMaxWidth()) {
                // Fixed Track Header Column with M / L / V Toggles
                Column(modifier = Modifier.width(labelColW), verticalArrangement = Arrangement.spacedBy(laneSpacing)) {
                    TrackHeaderRow(
                        label = "CAM",
                        color = Color(0xFFFACC15),
                        trackKey = "CAM",
                        height = laneHeight,
                        muted = false,
                        locked = "CAM" in scene.lockedTracks,
                        hidden = "CAM" in scene.hiddenTracks,
                        showMute = false,
                        showHide = false,
                        onLabelClick = onAddCameraKey,
                        onToggleMute = { onToggleMute("CAM") },
                        onToggleLock = { onToggleLock("CAM") },
                        onToggleHidden = { onToggleHidden("CAM") }
                    )
                    scene.characters.forEach { inst ->
                        val tKey = "CHAR:${inst.characterId}"
                        val name = allCharacters.firstOrNull { it.id == inst.characterId }?.name?.take(6) ?: "Char"
                        TrackHeaderRow(
                            label = name,
                            color = MaterialTheme.colorScheme.onSurface,
                            trackKey = tKey,
                            height = laneHeight,
                            muted = tKey in scene.mutedTracks,
                            locked = tKey in scene.lockedTracks,
                            hidden = tKey in scene.hiddenTracks,
                            onToggleMute = { onToggleMute(tKey) },
                            onToggleLock = { onToggleLock(tKey) },
                            onToggleHidden = { onToggleHidden(tKey) }
                        )
                    }
                    if (scene.dialogue.isNotEmpty()) {
                        TrackHeaderRow(
                            label = "DLG",
                            color = Color(0xFF22D3EE),
                            trackKey = "DLG",
                            height = laneHeight,
                            muted = "DLG" in scene.mutedTracks,
                            locked = "DLG" in scene.lockedTracks,
                            hidden = "DLG" in scene.hiddenTracks,
                            onToggleMute = { onToggleMute("DLG") },
                            onToggleLock = { onToggleLock("DLG") },
                            onToggleHidden = { onToggleHidden("DLG") }
                        )
                    }
                    if (voiceClips.isNotEmpty()) {
                        TrackHeaderRow(
                            label = "VO",
                            color = Color(0xFF34D399),
                            trackKey = "VO",
                            height = laneHeight,
                            muted = "VO" in scene.mutedTracks,
                            locked = "VO" in scene.lockedTracks,
                            hidden = false,
                            showHide = false,
                            onToggleMute = { onToggleMute("VO") },
                            onToggleLock = { onToggleLock("VO") },
                            onToggleHidden = {}
                        )
                    }
                    if (sfxClips.isNotEmpty()) {
                        TrackHeaderRow(
                            label = "SFX",
                            color = Color(0xFFFBBF24),
                            trackKey = "SFX",
                            height = laneHeight,
                            muted = "SFX" in scene.mutedTracks,
                            locked = "SFX" in scene.lockedTracks,
                            hidden = false,
                            showHide = false,
                            onToggleMute = { onToggleMute("SFX") },
                            onToggleLock = { onToggleLock("SFX") },
                            onToggleHidden = {}
                        )
                    }
                    if (musicClips.isNotEmpty()) {
                        TrackHeaderRow(
                            label = "MUS",
                            color = Color(0xFFA78BFA),
                            trackKey = "MUS",
                            height = laneHeight,
                            muted = "MUS" in scene.mutedTracks,
                            locked = "MUS" in scene.lockedTracks,
                            hidden = false,
                            showHide = false,
                            onToggleMute = { onToggleMute("MUS") },
                            onToggleLock = { onToggleLock("MUS") },
                            onToggleHidden = {}
                        )
                    }
                    if (scene.celFrames.isNotEmpty()) {
                        TrackHeaderRow(
                            label = "CEL",
                            color = Color(0xFFFB7185),
                            trackKey = "CEL",
                            height = laneHeight,
                            muted = false,
                            locked = "CEL" in scene.lockedTracks,
                            hidden = "CEL" in scene.hiddenTracks,
                            showMute = false,
                            onToggleMute = {},
                            onToggleLock = { onToggleLock("CEL") },
                            onToggleHidden = { onToggleHidden("CEL") }
                        )
                    }
                }

                // Horizontally Scrollable Track Lanes
                Box(modifier = Modifier.weight(1f).horizontalScroll(scrollState)) {
                    Column(modifier = Modifier.width(trackContentW), verticalArrangement = Arrangement.spacedBy(laneSpacing)) {
                        // CAM Keyframe Track
                        val camLocked = "CAM" in scene.lockedTracks
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(laneHeight)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (camLocked) Color(0xFF201E17) else Color(0xFF1A1F2C))
                        ) {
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
                                    color = Color.White.copy(alpha = 0.55f),
                                    modifier = Modifier.offset(x = xDp + 2.dp, y = 1.dp)
                                )
                            }
                            scene.cameraKeyframes.forEach { kf ->
                                val xDp = ((kf.timeMs / 1000f) * pxPerSec).dp
                                val isSel = selection is TimelineSelection.CameraKey && selection.id == kf.id
                                Box(
                                    modifier = Modifier
                                        .offset(x = xDp - 6.dp, y = 5.dp)
                                        .size(15.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (isSel) Color.White else Color(0xFFFACC15))
                                        .border(if (isSel) 2.dp else 1.dp, if (isSel) Color(0xFFFACC15) else Color.Black, RoundedCornerShape(3.dp))
                                        .clickable {
                                            onSelect(if (isSel) null else TimelineSelection.CameraKey(kf.id))
                                            onSeek(kf.timeMs)
                                        }
                                        .semantics { contentDescription = "Camera Keyframe ${kf.state.shotLabel}" }
                                )
                            }
                        }

                        // Character Clip Tracks
                        scene.characters.forEach { inst ->
                            val tKey = "CHAR:${inst.characterId}"
                            val isHidden = tKey in scene.hiddenTracks
                            val isLocked = tKey in scene.lockedTracks
                            val charClips = scene.clips.filter { it.characterId == inst.characterId }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(laneHeight)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isHidden) Color(0xFF101218) else if (isLocked) Color(0xFF1D1C22) else Color(0xFF151924))
                            ) {
                                charClips.forEach { clip ->
                                    val xDp = ((clip.startMs / 1000f) * pxPerSec).dp
                                    val wDp = (((clip.endMs - clip.startMs).coerceAtLeast(250L) / 1000f) * pxPerSec).dp.coerceAtLeast(30.dp)
                                    val isSelected = selection is TimelineSelection.CharacterClip && selection.id == clip.id
                                    val isCurrent = playheadMs in clip.startMs..clip.endMs
                                    Box(
                                        modifier = Modifier
                                            .offset(x = xDp)
                                            .width(wDp)
                                            .height(laneHeight)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(
                                                when {
                                                    isHidden -> Color(0xFF1F2430)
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
                                                onSelect(if (isSelected) null else TimelineSelection.CharacterClip(clip.id))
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
                                            color = if (isSelected) Color.Black else if (isHidden) Color.Gray else Color.White,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }

                        // Dialogue Lip-Sync Track
                        if (scene.dialogue.isNotEmpty()) {
                            val dlgMuted = "DLG" in scene.mutedTracks
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(laneHeight)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF102029))
                            ) {
                                scene.dialogue.forEach { dl ->
                                    val xDp = ((dl.startMs / 1000f) * pxPerSec).dp
                                    val wDp = ((dl.durationMs.coerceAtLeast(300L) / 1000f) * pxPerSec).dp.coerceAtLeast(28.dp)
                                    val isSel = selection is TimelineSelection.DialogueItem && selection.id == dl.id
                                    Box(
                                        modifier = Modifier
                                            .offset(x = xDp)
                                            .width(wDp)
                                            .height(laneHeight)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (dlgMuted) Color(0xFF2B3E44) else if (isSel) Color(0xFF22D3EE) else Color(0xFF0E7490))
                                            .border(if (isSel) 2.dp else 0.dp, Color.White, RoundedCornerShape(4.dp))
                                            .clickable {
                                                onSelect(if (isSel) null else TimelineSelection.DialogueItem(dl.id))
                                                onSeek(dl.startMs)
                                            }
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Text(
                                            dl.text,
                                            fontSize = 8.sp,
                                            maxLines = 1,
                                            color = if (isSel) Color.Black else Color.White,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // VO, SFX, and MUSIC Waveform Tracks
                        if (voiceClips.isNotEmpty()) {
                            AudioLaneRow(
                                voiceClips, pxPerSec, laneHeight, Color(0xFF0F261F), Color(0xFF047857),
                                muted = "VO" in scene.mutedTracks, selection = selection,
                                onSelect = onSelect, onSeek = onSeek
                            )
                        }
                        if (sfxClips.isNotEmpty()) {
                            AudioLaneRow(
                                sfxClips, pxPerSec, laneHeight, Color(0xFF281E0B), Color(0xFFB45309),
                                muted = "SFX" in scene.mutedTracks, selection = selection,
                                onSelect = onSelect, onSeek = onSeek
                            )
                        }
                        if (musicClips.isNotEmpty()) {
                            AudioLaneRow(
                                musicClips, pxPerSec, laneHeight, Color(0xFF1F1634), Color(0xFF6D28D9),
                                muted = "MUS" in scene.mutedTracks, selection = selection,
                                onSelect = onSelect, onSeek = onSeek
                            )
                        }

                        // Dedicated CEL Frame Lane
                        if (scene.celFrames.isNotEmpty()) {
                            val celHidden = "CEL" in scene.hiddenTracks
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(laneHeight)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF23131A))
                            ) {
                                var cursorMs = 0L
                                scene.celFrames.forEachIndexed { idx, frame ->
                                    val holdMs = (frame.exposure.coerceAtLeast(1) * frameStepMs)
                                    val xDp = ((cursorMs / 1000f) * pxPerSec).dp
                                    val wDp = ((holdMs / 1000f) * pxPerSec).dp.coerceAtLeast(24.dp)
                                    val isSel = selection is TimelineSelection.CelItem && selection.index == idx
                                    val targetMs = cursorMs.coerceAtMost(scene.durationMs)
                                    Box(
                                        modifier = Modifier
                                            .offset(x = xDp)
                                            .width(wDp)
                                            .height(laneHeight)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (celHidden) Color(0xFF33292E) else if (isSel) Color(0xFFFB7185) else Color(0xFF9F1239))
                                            .border(if (isSel) 2.dp else 1.dp, if (isSel) Color.White else Color.Black.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                            .clickable {
                                                onSelect(if (isSel) null else TimelineSelection.CelItem(idx))
                                                onSeek(targetMs)
                                            }
                                            .padding(horizontal = 3.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "F${idx + 1}",
                                            fontSize = 8.sp,
                                            color = if (isSel) Color.Black else Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    cursorMs += holdMs
                                }
                            }
                        }
                    }

                    // Live Playhead Hairline
                    val phX = ((playheadMs / 1000f) * pxPerSec).dp
                    val laneCount = 1 + scene.characters.size +
                        (if (scene.dialogue.isNotEmpty()) 1 else 0) +
                        (if (voiceClips.isNotEmpty()) 1 else 0) +
                        (if (sfxClips.isNotEmpty()) 1 else 0) +
                        (if (musicClips.isNotEmpty()) 1 else 0) +
                        (if (scene.celFrames.isNotEmpty()) 1 else 0)
                    val totalH = (laneCount * 29).dp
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

@Composable
private fun TrackHeaderRow(
    label: String,
    color: Color,
    trackKey: String,
    height: Dp,
    muted: Boolean,
    locked: Boolean,
    hidden: Boolean,
    showMute: Boolean = true,
    showHide: Boolean = true,
    onLabelClick: (() -> Unit)? = null,
    onToggleMute: () -> Unit,
    onToggleLock: () -> Unit,
    onToggleHidden: () -> Unit
) {
    Row(
        modifier = Modifier.height(height).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (hidden || muted) color.copy(alpha = 0.45f) else color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .let { mod -> if (onLabelClick != null) mod.clickable { onLabelClick() } else mod }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            if (showMute) {
                MiniTrackToggle(
                    active = muted,
                    activeColor = Color(0xFFF43F5E),
                    label = "M",
                    contentDesc = "Mute $trackKey",
                    onClick = onToggleMute
                )
            }
            MiniTrackToggle(
                active = locked,
                activeColor = Color(0xFFFACC15),
                label = "L",
                contentDesc = "Lock $trackKey",
                onClick = onToggleLock
            )
            if (showHide) {
                MiniTrackToggle(
                    active = hidden,
                    activeColor = Color(0xFF94A3B8),
                    label = "H",
                    contentDesc = "Hide $trackKey",
                    onClick = onToggleHidden
                )
            }
        }
    }
}

@Composable
private fun MiniTrackToggle(
    active: Boolean,
    activeColor: Color,
    label: String,
    contentDesc: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) activeColor else Color(0xFF1F2937))
            .clickable { onClick() }
            .semantics { contentDescription = contentDesc },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) Color.Black else Color.White.copy(alpha = 0.72f)
        )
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
    onClose: () -> Unit,
    isLocked: Boolean = false
) {
    var actionQuery by remember { mutableStateOf("") }
    var exprQuery by remember { mutableStateOf("") }
    val filteredActions = remember(actions, actionQuery) {
        if (actionQuery.isBlank()) actions else actions.filter {
            it.name.contains(actionQuery, true) || it.category.label.contains(actionQuery, true)
        }
    }
    val filteredExprs = remember(expressions, exprQuery) {
        if (exprQuery.isBlank()) expressions else expressions.filter {
            it.name.contains(exprQuery, true) || it.category.label.contains(exprQuery, true)
        }
    }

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
                    Text(
                        "${"%.1f".format(clip.startMs / 1000f)}s → ${"%.1f".format(clip.endMs / 1000f)}s (${clip.easing.label})${if (isLocked) " • LOCKED" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Close Inspector") }
            }

            if (isLocked) {
                Text("Unlock this character track (L) in the timeline header to edit clips.", style = MaterialTheme.typography.bodySmall)
                return@Column
            }

            // Quick NLE Actions Row (with fine -0.1s/+0.1s nudge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { OutlinedButton(onClick = { onShift(-500L) }) { Text("-0.5s") } }
                item { OutlinedButton(onClick = { onShift(-100L) }) { Text("-0.1s") } }
                item { OutlinedButton(onClick = { onShift(100L) }) { Text("+0.1s") } }
                item { OutlinedButton(onClick = { onShift(500L) }) { Text("+0.5s") } }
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

            LabeledSlider("Travel Start X", clip.startX, 0.08f..0.92f, { x -> onUpdate { c -> c.copy(startX = x) } }, "${(clip.startX * 100).toInt()}%")
            LabeledSlider("Travel End X", clip.endX, 0.08f..0.92f, { x -> onUpdate { c -> c.copy(endX = x) } }, "${(clip.endX * 100).toInt()}%")

            // Full Searchable Action Swap (no truncation!)
            Text("Swap Action (${filteredActions.size}/${actions.size})", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = actionQuery,
                onValueChange = { actionQuery = it },
                placeholder = { Text("Filter all ${actions.size} actions…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filteredActions, key = { it.id }) { a ->
                    FilterChip(
                        selected = clip.actionId == a.id,
                        onClick = { onUpdate { it.copy(actionId = a.id) } },
                        label = { Text(a.name, maxLines = 1) }
                    )
                }
            }

            // Full Searchable Expression Swap (no truncation!)
            Text("Swap Expression (${filteredExprs.size}/${expressions.size})", style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = exprQuery,
                onValueChange = { exprQuery = it },
                placeholder = { Text("Filter all ${expressions.size} expressions…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filteredExprs, key = { it.id }) { e ->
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
    height: Dp,
    bgColor: Color,
    barColor: Color,
    muted: Boolean,
    selection: TimelineSelection?,
    onSelect: (TimelineSelection?) -> Unit,
    onSeek: (Long) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
    ) {
        clips.forEach { ac ->
            val xDp = ((ac.startMs / 1000f) * pxPerSec).dp
            val wDp = ((ac.durationMs.coerceAtLeast(300L) / 1000f) * pxPerSec).dp.coerceAtLeast(28.dp)
            val isSel = selection is TimelineSelection.AudioItem && selection.id == ac.id
            Box(
                modifier = Modifier
                    .offset(x = xDp)
                    .width(wDp)
                    .height(height)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (muted) Color(0xFF374151) else barColor)
                    .border(if (isSel) 2.dp else 0.dp, Color.White, RoundedCornerShape(4.dp))
                    .clickable {
                        onSelect(if (isSel) null else TimelineSelection.AudioItem(ac.id))
                        onSeek(ac.startMs)
                    }
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    ac.label,
                    fontSize = 8.sp,
                    maxLines = 1,
                    color = if (muted) Color.White.copy(alpha = 0.5f) else Color.White,
                    overflow = TextOverflow.Ellipsis
                )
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
