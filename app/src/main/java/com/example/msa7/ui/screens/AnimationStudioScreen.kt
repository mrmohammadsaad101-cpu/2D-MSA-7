package com.example.msa7.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.msa7.core.ActionPreset
import com.example.msa7.core.AiDirectorMode
import com.example.msa7.core.AiSceneDirective
import com.example.msa7.core.BackgroundAsset
import com.example.msa7.core.BonePose
import com.example.msa7.core.CharacterModel
import com.example.msa7.core.DrawingStroke
import com.example.msa7.core.DrawingTool
import com.example.msa7.core.FacialExpressionPreset
import com.example.msa7.core.LightingPreset
import com.example.msa7.core.PropKind
import com.example.msa7.core.SceneModel
import com.example.msa7.core.StrokePoint
import com.example.msa7.core.WeatherFx
import com.example.msa7.ui.AiTaskState
import com.example.msa7.ui.components.AiStatusBanner
import com.example.msa7.ui.components.LabeledSlider
import com.example.msa7.ui.components.SceneStageSurface

private enum class StudioToolTab(val label: String) {
    STAGE("Stage"),
    RIG("Rig FK/IK"),
    DRAW("Cel Draw"),
    AI("AI Director"),
    AUDIO("Audio / Lip")
}

private val DRAW_COLORS = listOf(0xFF0E1117, 0xFFFFFFFF, 0xFFFF9F43, 0xFF22D3EE, 0xFFF43F5E, 0xFF10B981, 0xFF8B5CF6, 0xFFFACC15)

@Composable
fun AnimationStudioScreen(
    scene: SceneModel?,
    allCharacters: List<CharacterModel>,
    backgrounds: List<BackgroundAsset>,
    bgBitmaps: Map<String, Bitmap>,
    charBitmaps: Map<String, Bitmap>,
    customExpressions: List<FacialExpressionPreset>,
    customActions: List<ActionPreset>,
    selectedCharId: String?,
    isPlaying: Boolean,
    playheadMs: Long,
    canUndo: Boolean,
    canRedo: Boolean,
    activeCelIndex: Int,
    aiState: AiTaskState,
    pendingDirective: AiSceneDirective?,
    isRecordingAudio: Boolean,
    recordingLevel: Float,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSaveNow: () -> Unit,
    onSelectChar: (String?) -> Unit,
    onMutateScene: ((SceneModel) -> SceneModel) -> Unit,
    onAddCharacterToStage: (String) -> Unit,
    onAddProp: (PropKind, String?) -> Unit,
    onAddKeyframeClip: (String, String) -> Unit,
    onInteraction: (String, String, String, String) -> Unit,
    onSetActiveCel: (Int) -> Unit,
    onAddCel: (Boolean) -> Unit,
    onDeleteCel: () -> Unit,
    onAddStroke: (Int, DrawingStroke) -> Unit,
    onPopStroke: (Int) -> Unit,
    onClearLayer: (Int) -> Unit,
    onAddLayer: (String) -> Unit,
    onToggleLayerVis: (Int) -> Unit,
    onRunAiDirector: (String, Boolean) -> Unit,
    onApplyDirective: (AiSceneDirective) -> Unit,
    onDismissDirective: () -> Unit,
    onDismissAi: () -> Unit,
    onStartRecord: () -> Unit,
    onStopRecord: (String?) -> Unit,
    onPlayAudioClip: (String) -> Unit
) {
    if (scene == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Create or select a scene from Home to open the Animation Studio.")
        }
        return
    }

    var activeTool by remember { mutableStateOf(StudioToolTab.STAGE) }
    var showRigOverlay by remember { mutableStateOf(false) }
    var onionSkin by remember { mutableStateOf(true) }
    var activeDrawTool by remember { mutableStateOf(DrawingTool.PEN) }
    var activeDrawColor by remember { mutableStateOf(0xFF0E1117L) }
    var brushSize by remember { mutableFloatStateOf(5f) }
    var activeLayerIdx by remember { mutableIntStateOf(0) }
    var symmetry by remember { mutableStateOf(false) }
    var aiMode by remember { mutableStateOf(AiDirectorMode.ASSISTED) }
    var aiPrompt by remember { mutableStateOf("") }
    val liveDraftPoints = remember { mutableStateListOf<StrokePoint>() }

    val context = LocalContext.current
    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartRecord()
    }

    val activeBg = backgrounds.firstOrNull { it.id == scene.backgroundId }
    val bgBmp = bgBitmaps[scene.backgroundId]
    val selectedInst = scene.characters.firstOrNull { it.characterId == selectedCharId } ?: scene.characters.firstOrNull()

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Studio Transport Strip
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = scene.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).padding(start = 6.dp),
                    maxLines = 1
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.testTag("undo_button")) {
                        Icon(Icons.Rounded.Undo, contentDescription = "Undo")
                    }
                    IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.testTag("redo_button")) {
                        Icon(Icons.Rounded.Redo, contentDescription = "Redo")
                    }
                    IconButton(onClick = onSaveNow, modifier = Modifier.testTag("save_scene_button")) {
                        Icon(Icons.Rounded.Save, contentDescription = "Save Scene", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // Dedicated 2D Animation Stage Surface (Real native Canvas Renderer + Drag/Draw gestures)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color(0xFF0A0D14))
                .pointerInput(activeTool, selectedInst?.characterId, activeDrawTool, activeDrawColor, brushSize, activeLayerIdx, symmetry) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            if (activeTool == StudioToolTab.DRAW) {
                                liveDraftPoints.clear()
                                liveDraftPoints.add(StrokePoint(offset.x / size.width, offset.y / size.height))
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (activeTool == StudioToolTab.DRAW) {
                                liveDraftPoints.add(StrokePoint(change.position.x / size.width, change.position.y / size.height))
                            } else if (activeTool == StudioToolTab.STAGE && selectedInst != null) {
                                val dx = dragAmount.x / size.width
                                onMutateScene { s ->
                                    s.copy(
                                        characters = s.characters.map { ch ->
                                            if (ch.characterId == selectedInst.characterId) {
                                                ch.copy(x = (ch.x + dx).coerceIn(0.08f, 0.92f))
                                            } else ch
                                        }
                                    )
                                }
                            }
                        },
                        onDragEnd = {
                            if (activeTool == StudioToolTab.DRAW && liveDraftPoints.size > 1) {
                                val stroke = DrawingStroke(
                                    tool = activeDrawTool,
                                    colorArgb = activeDrawColor,
                                    strokeWidth = brushSize,
                                    alpha = if (activeDrawTool == DrawingTool.MARKER) 0.55f else 1f,
                                    points = liveDraftPoints.toList()
                                )
                                onAddStroke(activeLayerIdx, stroke)
                                if (symmetry) {
                                    onAddStroke(
                                        activeLayerIdx,
                                        stroke.copy(
                                            id = "${stroke.id}_sym",
                                            points = stroke.points.map { StrokePoint(1f - it.x, it.y) }
                                        )
                                    )
                                }
                                liveDraftPoints.clear()
                            }
                        }
                    )
                }
        ) {
            SceneStageSurface(
                scene = scene,
                timeMs = playheadMs,
                allCharacters = allCharacters,
                background = activeBg,
                backgroundBitmap = bgBmp,
                customExpressions = customExpressions,
                customActions = customActions,
                characterBitmaps = charBitmaps,
                showRigOverlay = showRigOverlay || activeTool == StudioToolTab.RIG,
                selectedCharacterId = selectedInst?.characterId,
                showOnionSkin = onionSkin && activeTool == StudioToolTab.DRAW,
                activeCelIndex = activeCelIndex,
                modifier = Modifier.fillMaxSize()
            )

            // Live draft ink preview overlay during active touch stroke
            if (activeTool == StudioToolTab.DRAW && liveDraftPoints.size > 1) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val path = Path().apply {
                        moveTo(liveDraftPoints[0].x * size.width, liveDraftPoints[0].y * size.height)
                        for (i in 1 until liveDraftPoints.size) {
                            lineTo(liveDraftPoints[i].x * size.width, liveDraftPoints[i].y * size.height)
                        }
                    }
                    drawPath(
                        path = path,
                        color = Color(activeDrawColor),
                        style = Stroke(width = brushSize, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            // Camera / Frame Timecode HUD Overlay
            Surface(
                color = Color(0xB80E1117),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
            ) {
                val frameNum = ((playheadMs * scene.fps) / 1000L).toInt()
                Text(
                    text = "${scene.camera.shotLabel} • F$frameNum • ${"%.1f".format(playheadMs / 1000f)}s / ${"%.1f".format(scene.durationMs / 1000f)}s",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Collapsible Multi-Track Timeline Bar
        Surface(color = MaterialTheme.colorScheme.surfaceVariant, tonalElevation = 2.dp) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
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
                        "${scene.fps}p",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
                // Keyframe Clip Track Strip
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(scene.clips, key = { it.id }) { clip ->
                        val chName = allCharacters.firstOrNull { it.id == clip.characterId }?.name ?: "Char"
                        val isCurrent = playheadMs in clip.startMs..clip.endMs
                        Surface(
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .border(
                                    1.dp,
                                    if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { onSeek(clip.startMs) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "$chName • ${clip.actionId.removePrefix("act_")} (${clip.startMs / 1000}–${clip.endMs / 1000}s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Tool Mode Switcher Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(StudioToolTab.entries) { tab ->
                FilterChip(
                    selected = activeTool == tab,
                    onClick = { activeTool = tab },
                    label = { Text(tab.label) },
                    modifier = Modifier.testTag("studio_tab_${tab.name.lowercase()}")
                )
            }
        }

        // Contextual Creative Tool Drawer
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (activeTool) {
                StudioToolTab.STAGE -> {
                    item {
                        Text("Active Cast (Drag on canvas to position)", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(scene.characters, key = { it.characterId }) { inst ->
                                val c = allCharacters.firstOrNull { it.id == inst.characterId }
                                FilterChip(
                                    selected = selectedInst?.characterId == inst.characterId,
                                    onClick = { onSelectChar(inst.characterId) },
                                    label = { Text(c?.name ?: "Character") }
                                )
                            }
                            items(allCharacters.filter { ch -> scene.characters.none { it.characterId == ch.id } }) { avail ->
                                OutlinedButton(onClick = { onAddCharacterToStage(avail.id) }) {
                                    Text("+ ${avail.name}")
                                }
                            }
                        }
                    }
                    item {
                        Text("Quick Interactions (2-Character Engine)", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(false, { onInteraction("Handshake", "act_int_handshake", "act_int_handshake", "exp_friendly") }, { Text("Handshake") })
                            }
                            item {
                                FilterChip(false, { onInteraction("High Five", "act_int_highfive", "act_int_highfive", "exp_excited") }, { Text("High Five") })
                            }
                            item {
                                FilterChip(false, { onInteraction("Hug", "act_int_hug", "act_int_hug", "exp_gratitude") }, { Text("Hug") })
                            }
                            item {
                                FilterChip(false, { onInteraction("Argue", "act_emo_shout", "act_int_point_char", "exp_angry") }, { Text("Argue") })
                            }
                        }
                    }
                    item {
                        Text("Camera Shots & Framing", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                Triple("Wide Shot", 1.0f, 0f),
                                Triple("Medium Shot", 1.3f, 0f),
                                Triple("Close-Up", 1.75f, -0.05f),
                                Triple("Dramatic Zoom", 2.0f, 0.04f)
                            ).forEach { (shot, zoom, pan) ->
                                item {
                                    FilterChip(
                                        selected = scene.camera.shotLabel == shot,
                                        onClick = { onMutateScene { s -> s.copy(camera = s.camera.copy(shotLabel = shot, zoom = zoom, panX = pan)) } },
                                        label = { Text(shot) }
                                    )
                                }
                            }
                        }
                        LabeledSlider("Camera Zoom", scene.camera.zoom, 0.75f..2.2f, { z ->
                            onMutateScene { s -> s.copy(camera = s.camera.copy(zoom = z)) }
                        })
                        LabeledSlider("Camera Pan X", scene.camera.panX, -0.4f..0.4f, { px ->
                            onMutateScene { s -> s.copy(camera = s.camera.copy(panX = px)) }
                        })
                    }
                    item {
                        Text("Lighting Atmosphere", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(LightingPreset.entries) { lp ->
                                FilterChip(
                                    selected = scene.lighting == lp,
                                    onClick = { onMutateScene { s -> s.copy(lighting = lp) } },
                                    label = { Text(lp.label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Weather & Cartoon VFX", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(WeatherFx.entries) { fx ->
                                FilterChip(
                                    selected = scene.weatherFx == fx,
                                    onClick = { onMutateScene { s -> s.copy(weatherFx = fx) } },
                                    label = { Text(fx.label) }
                                )
                            }
                        }
                    }
                    item {
                        Text("Attach Hand Prop", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(PropKind.PHONE, PropKind.COFFEE_CUP, PropKind.BAG, PropKind.BOOK, PropKind.GUITAR)) { pk ->
                                OutlinedButton(onClick = { onAddProp(pk, selectedInst?.characterId) }) {
                                    Text("+ ${pk.label}")
                                }
                            }
                        }
                    }
                }

                StudioToolTab.RIG -> {
                    item {
                        val pose = selectedInst?.manualPoseOverride ?: BonePose()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Skeletal FK/IK Rig Control", style = MaterialTheme.typography.titleMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Bones", style = MaterialTheme.typography.labelSmall)
                                Switch(checked = showRigOverlay, onCheckedChange = { showRigOverlay = it })
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val cid = selectedInst?.characterId ?: return@OutlinedButton
                                onMutateScene { s ->
                                    s.copy(characters = s.characters.map { if (it.characterId == cid) it.copy(manualPoseOverride = null) else it })
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Reset Manual Pose to Action Keyframes") }

                        fun updatePose(block: (BonePose) -> BonePose) {
                            val cid = selectedInst?.characterId ?: return
                            onMutateScene { s ->
                                s.copy(characters = s.characters.map {
                                    if (it.characterId == cid) it.copy(manualPoseOverride = block(it.manualPoseOverride ?: BonePose())) else it
                                })
                            }
                        }

                        LabeledSlider("Head Tilt", pose.headAngle, -60f..60f, { v -> updatePose { it.copy(headAngle = v) } })
                        LabeledSlider("Spine Lean", pose.spineAngle, -55f..55f, { v -> updatePose { it.copy(spineAngle = v) } })
                        LabeledSlider("Right Upper Arm", pose.upperArmR, -165f..165f, { v -> updatePose { it.copy(upperArmR = v) } })
                        LabeledSlider("Right Forearm", pose.forearmR, -150f..150f, { v -> updatePose { it.copy(forearmR = v) } })
                        LabeledSlider("Left Upper Arm", pose.upperArmL, -165f..165f, { v -> updatePose { it.copy(upperArmL = v) } })
                        LabeledSlider("Left Forearm", pose.forearmL, -150f..150f, { v -> updatePose { it.copy(forearmL = v) } })
                        LabeledSlider("Right Thigh", pose.thighR, -110f..110f, { v -> updatePose { it.copy(thighR = v) } })
                        LabeledSlider("Left Thigh", pose.thighL, -110f..110f, { v -> updatePose { it.copy(thighL = v) } })
                    }
                }

                StudioToolTab.DRAW -> {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Hybrid Cel Drawing", style = MaterialTheme.typography.titleMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Onion", style = MaterialTheme.typography.labelSmall)
                                Switch(checked = onionSkin, onCheckedChange = { onionSkin = it })
                                Spacer(Modifier.width(6.dp))
                                Text("Sym", style = MaterialTheme.typography.labelSmall)
                                Switch(checked = symmetry, onCheckedChange = { symmetry = it })
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(DrawingTool.entries) { tool ->
                                FilterChip(selected = activeDrawTool == tool, onClick = { activeDrawTool = tool }, label = { Text(tool.label) })
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(DRAW_COLORS) { col ->
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(col))
                                        .border(if (activeDrawColor == col) 3.dp else 1.dp, if (activeDrawColor == col) MaterialTheme.colorScheme.primary else Color.White, CircleShape)
                                        .clickable { activeDrawColor = col }
                                )
                            }
                        }
                        LabeledSlider("Brush Size", brushSize, 2f..36f, { brushSize = it }, "${brushSize.toInt()}px")
                        Text("Frame-by-Frame Cel Strip (${scene.celFrames.size} frames)", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            itemsIndexed(scene.celFrames) { idx, f ->
                                FilterChip(selected = idx == activeCelIndex, onClick = { onSetActiveCel(idx) }, label = { Text("F${idx + 1} (${f.exposure}x)") })
                            }
                            item { OutlinedButton(onClick = { onAddCel(false) }) { Text("+ Frame") } }
                            item { OutlinedButton(onClick = { onAddCel(true) }) { Text("Duplicate") } }
                            item { IconButton(onClick = onDeleteCel) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Frame") } }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onPopStroke(activeLayerIdx) }) { Text("Undo Stroke") }
                            OutlinedButton(onClick = { onClearLayer(activeLayerIdx) }) { Text("Clear Layer") }
                            OutlinedButton(onClick = { onAddLayer("FX Layer") }) {
                                Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("+ Layer")
                            }
                        }
                        val curFrame = scene.celFrames.getOrNull(activeCelIndex)
                        curFrame?.layers?.forEachIndexed { idx, l ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                FilterChip(selected = idx == activeLayerIdx, onClick = { activeLayerIdx = idx }, label = { Text("${l.name} (${l.strokes.size})") })
                                IconButton(onClick = { onToggleLayerVis(idx) }) {
                                    Icon(if (l.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = "Toggle Layer")
                                }
                            }
                        }
                    }
                }

                StudioToolTab.AI -> {
                    item {
                        AiStatusBanner(state = aiState, onDismiss = onDismissAi)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AiDirectorMode.entries.forEach { m ->
                                FilterChip(selected = aiMode == m, onClick = { aiMode = m }, label = { Text(m.label) })
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = aiPrompt,
                            onValueChange = { aiPrompt = it },
                            label = { Text("Direct the scene in natural language") },
                            placeholder = { Text("e.g., Ahmed walks in angrily, looks at Layla, waves excitedly, and says hello") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("ai_director_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            enabled = aiPrompt.isNotBlank(),
                            onClick = { onRunAiDirector(aiPrompt, aiMode == AiDirectorMode.AUTOMATIC) },
                            modifier = Modifier.fillMaxWidth().testTag("ai_director_run_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Direct Editable Scene")
                        }
                        pendingDirective?.let { d ->
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Proposed Scene Plan", style = MaterialTheme.typography.titleMedium)
                                    Text(d.summary, style = MaterialTheme.typography.bodyMedium)
                                    Text("${d.newClips.size} action clips • ${d.newDialogue.size} dialogue lines • Shot: ${d.cameraShotLabel}", style = MaterialTheme.typography.labelSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { onApplyDirective(d) }, modifier = Modifier.weight(1f)) { Text("Apply to Timeline") }
                                        OutlinedButton(onClick = onDismissDirective) { Text("Discard") }
                                    }
                                }
                            }
                        }
                    }
                }

                StudioToolTab.AUDIO -> {
                    item {
                        Text("Voice Acting & Automatic Lip-Sync", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Record dialogue directly to generate amplitude waveforms mapped to character mouth visemes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        if (isRecordingAudio) {
                            LinearProgressIndicator(progress = { recordingLevel.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)))
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { onStopRecord(selectedInst?.characterId) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Stop Recording & Map Lip-Sync")
                            }
                        } else {
                            Button(
                                onClick = {
                                    val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (ok) onStartRecord() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                modifier = Modifier.fillMaxWidth().testTag("record_voice_button")
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Record Voice Take")
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        if (scene.audioClips.isEmpty()) {
                            Text("No audio clips recorded yet. Silent cartoons export cleanly too!", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            scene.audioClips.forEach { clip ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                ) {
                                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                            Spacer(Modifier.width(8.dp))
                                            Column {
                                                Text(clip.label, style = MaterialTheme.typography.titleMedium)
                                                Text("${clip.durationMs}ms • ${clip.waveform.size} waveform samples", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        OutlinedButton(onClick = { onPlayAudioClip(clip.filePath) }) { Text("Play") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
