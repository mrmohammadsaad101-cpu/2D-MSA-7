package com.example.msa7.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.msa7.actions.ActionLibrary
import com.example.msa7.animation.AnimationMath
import com.example.msa7.animation.ContinuityIssue
import com.example.msa7.audio.BuiltInSfx
import com.example.msa7.core.ActionPreset
import com.example.msa7.core.AiDirectorMode
import com.example.msa7.core.AiSceneDirective
import com.example.msa7.core.AudioClip
import com.example.msa7.core.AudioTrackKind
import com.example.msa7.core.BackgroundAsset
import com.example.msa7.core.BonePose
import com.example.msa7.core.CaptionPosition
import com.example.msa7.core.CaptionStyle
import com.example.msa7.core.CharacterModel
import com.example.msa7.core.CharacterTimelineClip
import com.example.msa7.core.DialogueLine
import com.example.msa7.core.DrawingStroke
import com.example.msa7.core.DrawingTool
import com.example.msa7.core.EasingCurve
import com.example.msa7.core.FacialExpressionPreset
import com.example.msa7.core.LightingPreset
import com.example.msa7.core.PropKind
import com.example.msa7.core.SafeZoneGuide
import com.example.msa7.core.SceneModel
import com.example.msa7.core.SceneProp
import com.example.msa7.core.StrokePoint
import com.example.msa7.core.WeatherFx
import com.example.msa7.expressions.ExpressionLibrary
import com.example.msa7.rigging.SkeletalRigEngine
import com.example.msa7.storage.MultiFormatAssetImporter
import com.example.msa7.ui.AiTaskState
import com.example.msa7.ui.components.AiStatusBanner
import com.example.msa7.ui.components.AudioClipInspectorCard
import com.example.msa7.ui.components.CameraKeyInspectorCard
import com.example.msa7.ui.components.CelFrameInspectorCard
import com.example.msa7.ui.components.ClipInspectorCard
import com.example.msa7.ui.components.ContinuityQaDialog
import com.example.msa7.ui.components.DialogueInspectorCard
import com.example.msa7.ui.components.LabeledSlider
import com.example.msa7.ui.components.ProNleTimeline
import com.example.msa7.ui.components.SceneStageSurface
import com.example.msa7.ui.components.StudioActPanel
import com.example.msa7.ui.components.TimelineSelection
import kotlin.math.hypot

private enum class StudioToolTab(val label: String) {
    STAGE("Stage"),
    ACT("Act"),
    RIG("Rig IK"),
    DRAW("Cel Draw"),
    AI("AI / Script"),
    AUDIO("Audio / Dlg")
}

private enum class IkEffector { HAND_L, HAND_R, FOOT_L, FOOT_R }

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
    selectedClipId: String?,
    continuityIssues: List<ContinuityIssue>,
    isPlaying: Boolean,
    playheadMs: Long,
    canUndo: Boolean,
    canRedo: Boolean,
    undoLabel: String?,
    redoLabel: String?,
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
    onSelectClip: (String?) -> Unit,
    onMutateScene: (pushUndo: Boolean, label: String, (SceneModel) -> SceneModel) -> Unit,
    onAddCharacterToStage: (String) -> Unit,
    onAddProp: (PropKind, String?) -> Unit,
    onUpdateProp: (String, (SceneProp) -> SceneProp) -> Unit,
    onDeleteProp: (String) -> Unit,
    onAttachProp: (String, String?, String?) -> Unit,
    onAddKeyframeClip: (String, String) -> Unit,
    onUpdateClip: (String, (CharacterTimelineClip) -> CharacterTimelineClip) -> Unit,
    onShiftClip: (String, Long) -> Unit,
    onSplitClip: (String) -> Unit,
    onDuplicateClip: (String) -> Unit,
    onDeleteClip: (String) -> Unit,
    onAddCameraKey: (String, Float, Float, Float, Float, EasingCurve) -> Unit,
    onDeleteCameraKey: (String) -> Unit,
    onAddDialogue: (String, String, String) -> Unit,
    onDeleteDialogue: (String) -> Unit,
    onCapturePoseAsAction: (String) -> Unit,
    onApplyQaFix: (ContinuityIssue) -> Unit,
    onFixAllQa: () -> Unit,
    onAssembleScriptOffline: (String) -> Unit,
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
    onPlayAudioClip: (String) -> Unit,
    previewTtsEnabled: Boolean = true,
    onTogglePreviewTts: (Boolean) -> Unit = {},
    onImportVoice: (Uri, String?) -> Unit = { _, _ -> },
    onPreviewDialogueTts: (DialogueLine) -> Unit = {},
    onBakeDialogueTts: (DialogueLine) -> Unit = {},
    onDeleteAudioClip: (String) -> Unit = {},
    onUpdateAudioClip: (String, (AudioClip) -> AudioClip) -> Unit = { _, _ -> },
    onAddBackground: (BackgroundAsset, Uri?) -> Unit = { _, _ -> },
    onRemoveCharFromStage: (String) -> Unit = {},
    onReorderCharZ: (String, Int) -> Unit = { _, _ -> },
    onUpdateCelExposure: (Int) -> Unit = {},
    onUpdateCelLayerOpacity: (Int, Float) -> Unit = { _, _ -> },
    onDeleteCelLayer: (Int) -> Unit = {},
    onAutoCutCamera: () -> Unit = {},
    onAddProceduralSfx: (BuiltInSfx) -> Unit = {},
    favoriteActionIds: Set<String> = emptySet(),
    favoriteExpressionIds: Set<String> = emptySet(),
    onToggleActionFav: (String) -> Unit = {},
    onToggleExpressionFav: (String) -> Unit = {},
    onToggleTrackMute: (String) -> Unit = {},
    onToggleTrackLock: (String) -> Unit = {},
    onToggleTrackHidden: (String) -> Unit = {},
    onUpdateCameraKey: (String, (com.example.msa7.core.CameraKeyframe) -> com.example.msa7.core.CameraKeyframe) -> Unit = { _, _ -> },
    onDuplicateCameraKey: (String) -> Unit = {},
    onUpdateDialogueTransform: (String, (DialogueLine) -> DialogueLine) -> Unit = { _, _ -> },
    onDuplicateDialogue: (String) -> Unit = {},
    onDuplicateAudioClip: (String) -> Unit = {},
    onDuplicateCelAt: (Int) -> Unit = {},
    onDeleteCelAt: (Int) -> Unit = {},
    onUpdateCelExposureAt: (Int, Int) -> Unit = { _, _ -> },
    onImportMultiFormat: (Uri, Boolean) -> Unit = { _, _ -> }
) {
    if (scene == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Create or select a scene from Home to open the Animation Studio.")
        }
        return
    }

    var activeTool by remember { mutableStateOf(StudioToolTab.STAGE) }
    var showRigOverlay by remember { mutableStateOf(false) }
    var showQaDialog by remember { mutableStateOf(false) }
    var onionSkin by remember { mutableStateOf(true) }
    var activeDrawTool by remember { mutableStateOf(DrawingTool.PEN) }
    var activeDrawColor by remember { mutableStateOf(0xFF0E1117L) }
    var brushSize by remember { mutableFloatStateOf(5f) }
    var activeLayerIdx by remember { mutableIntStateOf(0) }
    var symmetry by remember { mutableStateOf(false) }
    var aiMode by remember { mutableStateOf(AiDirectorMode.ASSISTED) }
    var aiPrompt by remember { mutableStateOf("") }
    var newDialogueText by remember { mutableStateOf("") }
    var newPoseName by remember { mutableStateOf("") }
    var draggedPropId by remember { mutableStateOf<String?>(null) }
    var draggedCharId by remember { mutableStateOf<String?>(null) }
    var activeIkEffector by remember { mutableStateOf<IkEffector?>(null) }
    var timelineSelection by remember { mutableStateOf<TimelineSelection?>(null) }
    val liveDraftPoints = remember { mutableStateListOf<StrokePoint>() }

    // Keep external selectedClipId synchronized into unified timelineSelection
    val effectiveSelection: TimelineSelection? = timelineSelection ?: selectedClipId?.let { TimelineSelection.CharacterClip(it) }

    val context = LocalContext.current
    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartRecord()
    }
    val voiceImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportVoice(uri, scene.characters.firstOrNull { it.characterId == selectedCharId }?.characterId ?: scene.characters.firstOrNull()?.characterId)
        }
    }
    val bgImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val id = "bg_imp_${System.currentTimeMillis() % 100000}"
            onAddBackground(BackgroundAsset(id = id, name = "Custom BG", importedUri = uri.toString(), category = "Imported"), uri)
            onMutateScene(true, "Background") { s -> s.copy(backgroundId = id) }
        }
    }
    val anyFormatImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportMultiFormat(uri, true)
    }

    val activeBg = backgrounds.firstOrNull { it.id == scene.backgroundId }
    val bgBmp = bgBitmaps[scene.backgroundId]
    val selectedInst = scene.characters.firstOrNull { it.characterId == selectedCharId } ?: scene.characters.firstOrNull()
    val selectedClip = scene.clips.firstOrNull { it.id == selectedClipId }
    val allExprList = remember(customExpressions) { customExpressions + ExpressionLibrary.builtIn }
    val allActList = remember(customActions) { customActions + ActionLibrary.builtIn }
    val evalCam = remember(scene.camera, scene.cameraKeyframes, playheadMs) {
        AnimationMath.evaluateCamera(scene.camera, scene.cameraKeyframes, playheadMs)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Studio Transport Strip with Descriptive Undo/Redo + QA Continuity Badge
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                    Text(scene.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                    if (undoLabel != null) {
                        Text("Last: $undoLabel", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Live QA Continuity Diagnostic Badge
                    FilterChip(
                        selected = false,
                        onClick = { showQaDialog = true },
                        label = { Text(if (continuityIssues.isEmpty()) "QA OK" else "QA ${continuityIssues.size}") },
                        leadingIcon = {
                            Icon(
                                if (continuityIssues.isEmpty()) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                contentDescription = "Scene QA Checker",
                                tint = if (continuityIssues.isEmpty()) Color(0xFF34D399) else Color(0xFFF59E0B),
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        modifier = Modifier.testTag("qa_checker_button")
                    )
                    IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.testTag("undo_button")) {
                        Icon(Icons.Rounded.Undo, contentDescription = undoLabel?.let { "Undo $it" } ?: "Undo")
                    }
                    IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.testTag("redo_button")) {
                        Icon(Icons.Rounded.Redo, contentDescription = redoLabel?.let { "Redo $it" } ?: "Redo")
                    }
                    IconButton(onClick = onSaveNow, modifier = Modifier.testTag("save_scene_button")) {
                        Icon(Icons.Rounded.Save, contentDescription = "Save Scene", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // Dedicated 2D Animation Stage Surface with Hit-Tested Char/Prop Drag + Live 2-Bone IK Handle Dragging!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color(0xFF0A0D14))
                .pointerInput(scene, activeTool, selectedInst?.characterId, activeDrawTool, activeDrawColor, brushSize, activeLayerIdx, symmetry) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            val nx = offset.x / w
                            val ny = offset.y / h

                            when (activeTool) {
                                StudioToolTab.DRAW -> {
                                    liveDraftPoints.clear()
                                    liveDraftPoints.add(StrokePoint(nx, ny))
                                }
                                StudioToolTab.STAGE -> {
                                    // Hit-test unattached props first, then all characters
                                    val hitProp = scene.props
                                        .filter { it.attachedCharacterId == null }
                                        .minByOrNull { hypot(it.x - nx, it.y - ny) }
                                        ?.takeIf { hypot(it.x - nx, it.y - ny) < 0.085f }
                                    if (hitProp != null) {
                                        draggedPropId = hitProp.id
                                        draggedCharId = null
                                        onMutateScene(true, "Drag Prop") { it }
                                    } else {
                                        val hitChar = scene.characters
                                            .minByOrNull { hypot(it.x - nx, (it.y - 0.22f) - ny) }
                                            ?.takeIf { hypot(it.x - nx, (it.y - 0.22f) - ny) < 0.16f }
                                        draggedPropId = null
                                        draggedCharId = hitChar?.characterId ?: selectedInst?.characterId
                                        if (hitChar != null) onSelectChar(hitChar.characterId)
                                        onMutateScene(true, "Move Character") { it }
                                    }
                                }
                                StudioToolTab.RIG -> {
                                    val inst = selectedInst ?: return@detectDragGestures
                                    val charModel = allCharacters.firstOrNull { it.id == inst.characterId } ?: return@detectDragGestures
                                    val pose = inst.manualPoseOverride ?: BonePose()
                                    val scale = (minOf(w, h) / 400f).coerceAtLeast(0.45f) * inst.scale
                                    val joints = SkeletalRigEngine.solveForwardKinematics(
                                        anchorX = inst.x * w,
                                        anchorY = inst.y * h,
                                        scale = scale,
                                        facingRight = inst.facingRight,
                                        bodyType = charModel.bodyType,
                                        pose = pose
                                    )
                                    val candidates = listOf(
                                        IkEffector.HAND_L to joints.handL,
                                        IkEffector.HAND_R to joints.handR,
                                        IkEffector.FOOT_L to joints.footL,
                                        IkEffector.FOOT_R to joints.footR
                                    )
                                    activeIkEffector = candidates
                                        .minByOrNull { (_, pt) -> hypot(pt.x - offset.x, pt.y - offset.y) }
                                        ?.takeIf { (_, pt) -> hypot(pt.x - offset.x, pt.y - offset.y) < 42f }
                                        ?.first
                                    if (activeIkEffector != null) {
                                        onMutateScene(true, "IK Pose") { it }
                                    }
                                }
                                else -> {}
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            when (activeTool) {
                                StudioToolTab.DRAW -> {
                                    liveDraftPoints.add(StrokePoint(change.position.x / w, change.position.y / h))
                                }
                                StudioToolTab.STAGE -> {
                                    val dx = dragAmount.x / w
                                    val dy = dragAmount.y / h
                                    val pId = draggedPropId
                                    val cId = draggedCharId ?: selectedInst?.characterId
                                    if (pId != null) {
                                        onMutateScene(false, "Drag Prop") { s ->
                                            s.copy(props = s.props.map { p ->
                                                if (p.id == pId) p.copy(x = (p.x + dx).coerceIn(0.05f, 0.95f), y = (p.y + dy).coerceIn(0.1f, 0.96f)) else p
                                            })
                                        }
                                    } else if (cId != null) {
                                        onMutateScene(false, "Move Character") { s ->
                                            val snap = s.gridSnap
                                            s.copy(characters = s.characters.map { ch ->
                                                if (ch.characterId == cId && !ch.isLocked) {
                                                    val rawX = (ch.x + dx).coerceIn(0.08f, 0.92f)
                                                    val rawY = (ch.y + dy).coerceIn(0.45f, 0.95f)
                                                    val nx = if (snap) (kotlin.math.round(rawX * 20f) / 20f) else rawX
                                                    val ny = if (snap) (kotlin.math.round(rawY * 20f) / 20f) else rawY
                                                    ch.copy(
                                                        x = nx,
                                                        y = ny,
                                                        facingRight = if (kotlin.math.abs(dx) > 0.002f) dx > 0f else ch.facingRight
                                                    )
                                                } else ch
                                            })
                                        }
                                    }
                                }
                                StudioToolTab.RIG -> {
                                    val eff = activeIkEffector ?: return@detectDragGestures
                                    val inst = selectedInst ?: return@detectDragGestures
                                    val charModel = allCharacters.firstOrNull { it.id == inst.characterId } ?: return@detectDragGestures
                                    val pose = inst.manualPoseOverride ?: BonePose()
                                    val scale = (minOf(w, h) / 400f).coerceAtLeast(0.45f) * inst.scale
                                    val dir = if (inst.facingRight) 1f else -1f
                                    val joints = SkeletalRigEngine.solveForwardKinematics(
                                        inst.x * w, inst.y * h, scale, inst.facingRight, charModel.bodyType, pose
                                    )
                                    val sLimb = scale * charModel.bodyType.limbLength
                                    val tx = change.position.x
                                    val ty = change.position.y
                                    val nextPose = when (eff) {
                                        IkEffector.HAND_L -> {
                                            val (ua, fa) = SkeletalRigEngine.solveTwoBoneIk(joints.shoulderL.x, joints.shoulderL.y, tx, ty, 36f * sLimb, 34f * sLimb, bendPositive = inst.facingRight)
                                            pose.copy(upperArmL = (ua - (pose.hipAngle + pose.spineAngle) * dir) * dir, forearmL = fa * dir)
                                        }
                                        IkEffector.HAND_R -> {
                                            val (ua, fa) = SkeletalRigEngine.solveTwoBoneIk(joints.shoulderR.x, joints.shoulderR.y, tx, ty, 36f * sLimb, 34f * sLimb, bendPositive = !inst.facingRight)
                                            pose.copy(upperArmR = (ua - (pose.hipAngle + pose.spineAngle) * dir) * dir, forearmR = fa * dir)
                                        }
                                        IkEffector.FOOT_L -> {
                                            val (th, cf) = SkeletalRigEngine.solveTwoBoneIk(joints.hipL.x, joints.hipL.y, tx, ty, 40f * sLimb, 38f * sLimb, bendPositive = !inst.facingRight)
                                            pose.copy(thighL = (th - pose.hipAngle * dir) * dir, calfL = cf * dir)
                                        }
                                        IkEffector.FOOT_R -> {
                                            val (th, cf) = SkeletalRigEngine.solveTwoBoneIk(joints.hipR.x, joints.hipR.y, tx, ty, 40f * sLimb, 38f * sLimb, bendPositive = !inst.facingRight)
                                            pose.copy(thighR = (th - pose.hipAngle * dir) * dir, calfR = cf * dir)
                                        }
                                    }
                                    onMutateScene(false, "IK Pose") { s ->
                                        s.copy(characters = s.characters.map {
                                            if (it.characterId == inst.characterId) it.copy(manualPoseOverride = nextPose) else it
                                        })
                                    }
                                }
                                else -> {}
                            }
                        },
                        onDragEnd = {
                            draggedPropId = null
                            draggedCharId = null
                            activeIkEffector = null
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
                showSafeZoneGuide = true,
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

            // Live Evaluated Camera & Frame Timecode HUD Overlay
            Surface(
                color = Color(0xB80E1117),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
            ) {
                val frameNum = ((playheadMs * scene.fps) / 1000L).toInt()
                val shakeTag = if (evalCam.shakeIntensity > 0.05f) " • SHAKE" else ""
                Text(
                    text = "${evalCam.shotLabel} • F$frameNum • ${"%.1f".format(playheadMs / 1000f)}s/${"%.1f".format(scene.durationMs / 1000f)}s$shakeTag",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            if (activeTool == StudioToolTab.RIG) {
                Surface(
                    color = Color(0xCC0E1117),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                ) {
                    Text("Drag cyan hand/foot rings for live IK", style = MaterialTheme.typography.labelSmall, color = Color(0xFF22D3EE), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
        }

        // Pro Multi-Track Zoomable NLE Timeline (every item controllable!)
        ProNleTimeline(
            scene = scene,
            allCharacters = allCharacters,
            playheadMs = playheadMs,
            isPlaying = isPlaying,
            selection = effectiveSelection,
            onTogglePlay = onTogglePlay,
            onSeek = onSeek,
            onSelect = { sel ->
                timelineSelection = sel
                if (sel is TimelineSelection.CharacterClip) {
                    onSelectClip(sel.id)
                } else {
                    onSelectClip(null)
                    if (sel is TimelineSelection.CelItem) onSetActiveCel(sel.index)
                }
            },
            onAddCameraKey = {
                onAddCameraKey(scene.camera.shotLabel, scene.camera.zoom, scene.camera.panX, scene.camera.panY, scene.camera.shakeIntensity, EasingCurve.EASE_IN_OUT)
            },
            onToggleMute = onToggleTrackMute,
            onToggleLock = onToggleTrackLock,
            onToggleHidden = onToggleTrackHidden,
            onAdjustDuration = { delta ->
                onMutateScene(true, "Scene Duration") { s ->
                    val next = (s.durationMs + delta).coerceIn(2000L, 120000L)
                    s.copy(durationMs = next)
                }
            }
        )

        // Tool Mode Switcher Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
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
            // Unified NLE Inspector for EVERY timeline track type
            when (val sel = effectiveSelection) {
                is TimelineSelection.CharacterClip -> {
                    val clip = scene.clips.firstOrNull { it.id == sel.id }
                    if (clip != null) {
                        item(key = "inspector_clip_${clip.id}") {
                            val chName = allCharacters.firstOrNull { it.id == clip.characterId }?.name ?: "Character"
                            ClipInspectorCard(
                                clip = clip,
                                sceneDurationMs = scene.durationMs,
                                characterName = chName,
                                actions = allActList,
                                expressions = allExprList,
                                isLocked = "CHAR:${clip.characterId}" in scene.lockedTracks,
                                onUpdate = { fn -> onUpdateClip(clip.id, fn) },
                                onShift = { delta -> onShiftClip(clip.id, delta) },
                                onSplit = { onSplitClip(clip.id) },
                                onDuplicate = { onDuplicateClip(clip.id) },
                                onDelete = {
                                    onDeleteClip(clip.id)
                                    timelineSelection = null
                                },
                                onClose = {
                                    timelineSelection = null
                                    onSelectClip(null)
                                }
                            )
                        }
                    }
                }
                is TimelineSelection.CameraKey -> {
                    val kf = scene.cameraKeyframes.firstOrNull { it.id == sel.id }
                    if (kf != null) {
                        item(key = "inspector_cam_${kf.id}") {
                            CameraKeyInspectorCard(
                                kf = kf,
                                sceneDurationMs = scene.durationMs,
                                isLocked = "CAM" in scene.lockedTracks,
                                onUpdate = { fn -> onUpdateCameraKey(kf.id, fn) },
                                onDuplicate = { onDuplicateCameraKey(kf.id) },
                                onDelete = {
                                    onDeleteCameraKey(kf.id)
                                    timelineSelection = null
                                },
                                onClose = { timelineSelection = null }
                            )
                        }
                    }
                }
                is TimelineSelection.DialogueItem -> {
                    val dl = scene.dialogue.firstOrNull { it.id == sel.id }
                    if (dl != null) {
                        item(key = "inspector_dlg_${dl.id}") {
                            DialogueInspectorCard(
                                line = dl,
                                sceneDurationMs = scene.durationMs,
                                allCharacters = allCharacters,
                                isLocked = "DLG" in scene.lockedTracks,
                                onUpdate = { fn -> onUpdateDialogueTransform(dl.id, fn) },
                                onPreviewTts = { onPreviewDialogueTts(dl) },
                                onBakeTts = { onBakeDialogueTts(dl) },
                                onDuplicate = { onDuplicateDialogue(dl.id) },
                                onDelete = {
                                    onDeleteDialogue(dl.id)
                                    timelineSelection = null
                                },
                                onClose = { timelineSelection = null }
                            )
                        }
                    }
                }
                is TimelineSelection.AudioItem -> {
                    val ac = scene.audioClips.firstOrNull { it.id == sel.id }
                    if (ac != null) {
                        val tKey = when (ac.kind) {
                            AudioTrackKind.VOICE -> "VO"
                            AudioTrackKind.SFX -> "SFX"
                            AudioTrackKind.MUSIC -> "MUS"
                        }
                        item(key = "inspector_aud_${ac.id}") {
                            AudioClipInspectorCard(
                                clip = ac,
                                sceneDurationMs = scene.durationMs,
                                allCharacters = allCharacters,
                                isLocked = tKey in scene.lockedTracks,
                                onUpdate = { fn -> onUpdateAudioClip(ac.id, fn) },
                                onPlay = { onPlayAudioClip(ac.filePath) },
                                onDuplicate = { onDuplicateAudioClip(ac.id) },
                                onDelete = {
                                    onDeleteAudioClip(ac.id)
                                    timelineSelection = null
                                },
                                onClose = { timelineSelection = null }
                            )
                        }
                    }
                }
                is TimelineSelection.CelItem -> {
                    val frame = scene.celFrames.getOrNull(sel.index)
                    if (frame != null) {
                        item(key = "inspector_cel_${sel.index}") {
                            CelFrameInspectorCard(
                                frame = frame,
                                frameIndex = sel.index,
                                canDelete = scene.celFrames.size > 1,
                                isLocked = "CEL" in scene.lockedTracks,
                                onExposureDelta = { delta -> onUpdateCelExposureAt(sel.index, delta) },
                                onDuplicate = { onDuplicateCelAt(sel.index) },
                                onClearLayer = {
                                    onSetActiveCel(sel.index)
                                    onClearLayer(activeLayerIdx)
                                },
                                onJumpToDraw = {
                                    onSetActiveCel(sel.index)
                                    activeTool = StudioToolTab.DRAW
                                },
                                onDelete = {
                                    onDeleteCelAt(sel.index)
                                    timelineSelection = null
                                },
                                onClose = { timelineSelection = null }
                            )
                        }
                    }
                }
                null -> {}
            }

            when (activeTool) {
                StudioToolTab.ACT -> {
                    item(key = "studio_act_panel") {
                        StudioActPanel(
                            scene = scene,
                            allCharacters = allCharacters,
                            selectedInst = selectedInst,
                            allActions = allActList,
                            allExpressions = allExprList,
                            favoriteActionIds = favoriteActionIds,
                            favoriteExpressionIds = favoriteExpressionIds,
                            onSelectChar = { cid -> onSelectChar(cid) },
                            onApplyNow = { cid, actId, expId ->
                                onMutateScene(true, "Act Performance") { s ->
                                    s.copy(characters = s.characters.map { ch ->
                                        if (ch.characterId == cid) ch.copy(activeActionId = actId, activeExpressionId = expId, manualPoseOverride = null) else ch
                                    })
                                }
                            },
                            onInsertClip = { cid, actId, expId, durMs, speed ->
                                onMutateScene(true, "Insert Action Clip") { s ->
                                    val start = playheadMs.coerceIn(0L, (s.durationMs - 400L).coerceAtLeast(0L))
                                    val end = (start + durMs).coerceAtMost(s.durationMs + durMs)
                                    val inst = s.characters.firstOrNull { it.characterId == cid }
                                    val act = ActionLibrary.findById(actId, customActions)
                                    val startX = inst?.x ?: 0.5f
                                    val dir = if (inst?.facingRight == false) -1f else 1f
                                    val endX = (startX + act.travelSpeedX * (durMs / 1000f) * dir).coerceIn(0.12f, 0.88f)
                                    val newClip = CharacterTimelineClip(
                                        characterId = cid,
                                        actionId = actId,
                                        expressionId = expId,
                                        startMs = start,
                                        endMs = end,
                                        startX = startX,
                                        endX = endX,
                                        speed = speed,
                                        facingRight = inst?.facingRight ?: true
                                    )
                                    timelineSelection = TimelineSelection.CharacterClip(newClip.id)
                                    onSelectClip(newClip.id)
                                    s.copy(
                                        durationMs = maxOf(s.durationMs, end),
                                        clips = (s.clips + newClip).sortedBy { it.startMs }
                                    )
                                }
                            },
                            onToggleActionFav = onToggleActionFav,
                            onToggleExpressionFav = onToggleExpressionFav
                        )
                    }
                }
                StudioToolTab.STAGE -> {
                    item {
                        Text("Active Cast (Tap or drag ANY character/prop on stage)", style = MaterialTheme.typography.labelMedium)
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
                                OutlinedButton(onClick = { onAddCharacterToStage(avail.id) }) { Text("+ ${avail.name}") }
                            }
                        }
                        selectedInst?.let { inst ->
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    LabeledSlider(
                                        "Character Scale",
                                        inst.scale,
                                        0.45f..1.8f,
                                        { sc ->
                                            onMutateScene(false, "Scale") { s ->
                                                s.copy(characters = s.characters.map { if (it.characterId == inst.characterId) it.copy(scale = sc) else it })
                                            }
                                        },
                                        "${(inst.scale * 100).toInt()}%"
                                    )
                                    LabeledSlider(
                                        "Stage X Position",
                                        inst.x,
                                        0.08f..0.92f,
                                        { nx ->
                                            if (!inst.isLocked) {
                                                onMutateScene(false, "Position X") { s ->
                                                    val valX = if (s.gridSnap) (kotlin.math.round(nx * 20f) / 20f) else nx
                                                    s.copy(characters = s.characters.map { if (it.characterId == inst.characterId) it.copy(x = valX) else it })
                                                }
                                            }
                                        },
                                        "${(inst.x * 100).toInt()}%"
                                    )
                                    LabeledSlider(
                                        "Stage Y Position",
                                        inst.y,
                                        0.45f..0.95f,
                                        { ny ->
                                            if (!inst.isLocked) {
                                                onMutateScene(false, "Position Y") { s ->
                                                    val valY = if (s.gridSnap) (kotlin.math.round(ny * 20f) / 20f) else ny
                                                    s.copy(characters = s.characters.map { if (it.characterId == inst.characterId) it.copy(y = valY) else it })
                                                }
                                            }
                                        },
                                        "${(inst.y * 100).toInt()}%"
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        item {
                                            FilterChip(
                                                selected = inst.isLocked,
                                                onClick = {
                                                    onMutateScene(true, "Lock Position") { s ->
                                                        s.copy(characters = s.characters.map { if (it.characterId == inst.characterId) it.copy(isLocked = !it.isLocked) else it })
                                                    }
                                                },
                                                label = { Text(if (inst.isLocked) "Locked" else "Lock Pos") }
                                            )
                                        }
                                        item {
                                            FilterChip(
                                                selected = inst.flipVertical,
                                                onClick = {
                                                    onMutateScene(true, "Flip Vertical") { s ->
                                                        s.copy(characters = s.characters.map { if (it.characterId == inst.characterId) it.copy(flipVertical = !it.flipVertical) else it })
                                                    }
                                                },
                                                label = { Text("Flip V") }
                                            )
                                        }
                                        item {
                                            FilterChip(
                                                selected = scene.showGrid,
                                                onClick = { onMutateScene(false, "Grid") { s -> s.copy(showGrid = !s.showGrid) } },
                                                label = { Text("Grid") }
                                            )
                                        }
                                        item {
                                            FilterChip(
                                                selected = scene.gridSnap,
                                                onClick = { onMutateScene(false, "Snap") { s -> s.copy(gridSnap = !s.gridSnap) } },
                                                label = { Text("Snap") }
                                            )
                                        }
                                        item {
                                            FilterChip(
                                                selected = false,
                                                onClick = {
                                                    onMutateScene(true, "Reset Transform") { s ->
                                                        s.copy(characters = s.characters.map {
                                                            if (it.characterId == inst.characterId) it.copy(x = 0.5f, y = 0.84f, scale = 0.95f, facingRight = true, flipVertical = false, isLocked = false) else it
                                                        })
                                                    }
                                                },
                                                label = { Text("Reset") }
                                            )
                                        }
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedButton(onClick = {
                                            onMutateScene(true, "Flip Facing") { s ->
                                                s.copy(characters = s.characters.map { if (it.characterId == inst.characterId) it.copy(facingRight = !it.facingRight) else it })
                                            }
                                        }) {
                                            Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (inst.facingRight) "Right" else "Left")
                                        }
                                        IconButton(onClick = { onReorderCharZ(inst.characterId, 1) }) {
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Bring Forward")
                                        }
                                        IconButton(onClick = { onReorderCharZ(inst.characterId, -1) }) {
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Send Backward")
                                        }
                                        Spacer(Modifier.weight(1f))
                                        IconButton(onClick = { onRemoveCharFromStage(inst.characterId) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove from Stage", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    // Prominent In-Studio Background Picker (Green Screen, Blue Screen, Presets, Import!)
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Background & Chroma Key", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { anyFormatImportLauncher.launch(MultiFormatAssetImporter.SUPPORTED_MIME_TYPES) },
                                    modifier = Modifier.testTag("studio_import_any_button")
                                ) {
                                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Any")
                                }
                                OutlinedButton(
                                    onClick = { bgImportLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    modifier = Modifier.testTag("studio_import_bg_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("BG")
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(backgrounds, key = { it.id }) { bg ->
                                val isSel = scene.backgroundId == bg.id
                                val isChroma = bg.category.equals("Chroma", ignoreCase = true)
                                val bmp = bgBitmaps[bg.id]
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .width(108.dp)
                                        .height(66.dp)
                                        .border(
                                            width = if (isSel) 2.5.dp else 1.dp,
                                            color = if (isSel) MaterialTheme.colorScheme.primary else if (isChroma) Color(0xFF00E676) else MaterialTheme.colorScheme.outline,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            onMutateScene(true, "Background") { s -> s.copy(backgroundId = bg.id) }
                                        }
                                        .testTag("bg_pick_${bg.id}")
                                ) {
                                    Box(Modifier.fillMaxSize()) {
                                        if (bmp != null) {
                                            Image(bitmap = bmp.asImageBitmap(), contentDescription = bg.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        } else {
                                            Box(
                                                Modifier.fillMaxSize().background(
                                                    androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(bg.topColorHex), Color(bg.bottomColorHex)))
                                                )
                                            )
                                        }
                                        if (isChroma) {
                                            Surface(
                                                color = Color(0xCC000000),
                                                shape = RoundedCornerShape(4.dp),
                                                modifier = Modifier.align(Alignment.TopStart).padding(3.dp)
                                            ) {
                                                Text("CHROMA", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4ADE80), modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                            }
                                        }
                                        Box(
                                            Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Color(0xAA000000)).padding(horizontal = 5.dp, vertical = 2.dp)
                                        ) {
                                            Text(bg.name, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        LabeledSlider(
                            label = "Multiplane Parallax Depth",
                            value = scene.parallaxDepth,
                            valueRange = 0f..1f,
                            onValueChange = { d -> onMutateScene(false, "Parallax") { s -> s.copy(parallaxDepth = d) } },
                            displayText = if (activeBg?.category?.equals("Chroma", true) == true) "Off (Chroma)" else "${(scene.parallaxDepth * 100).toInt()}%"
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Chroma Key Removal Settings", style = MaterialTheme.typography.labelMedium)
                            Switch(
                                checked = scene.chromaKeyEnabled,
                                onCheckedChange = { en -> onMutateScene(false, "Chroma Key") { s -> s.copy(chromaKeyEnabled = en) } }
                            )
                        }
                        if (scene.chromaKeyEnabled) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("Green" to 0xFF00B140L, "Blue" to 0xFF0047ABL, "Black" to 0xFF000000L, "White" to 0xFFFFFFFFL)) { (lbl, col) ->
                                    FilterChip(
                                        selected = scene.chromaKeyColorHex == col,
                                        onClick = { onMutateScene(false, "Key Color") { s -> s.copy(chromaKeyColorHex = col) } },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                            LabeledSlider("Tolerance", scene.chromaKeyTolerance, 0.05f..0.75f, { v -> onMutateScene(false, "Key Tol") { s -> s.copy(chromaKeyTolerance = v) } })
                            LabeledSlider("Edge Softness", scene.chromaKeySoftness, 0.01f..0.35f, { v -> onMutateScene(false, "Key Soft") { s -> s.copy(chromaKeySoftness = v) } })
                            LabeledSlider("Spill Suppression", scene.chromaKeySpill, 0f..1f, { v -> onMutateScene(false, "Key Spill") { s -> s.copy(chromaKeySpill = v) } })
                        }
                    }
                    // Scene Duration & FPS Controls
                    item {
                        Text("Scene Timing", style = MaterialTheme.typography.labelMedium)
                        LabeledSlider(
                            "Duration",
                            (scene.durationMs / 1000f),
                            4f..60f,
                            { sec -> onMutateScene(false, "Duration") { s -> s.copy(durationMs = (sec * 1000L).toLong()) } },
                            "${"%.0f".format(scene.durationMs / 1000f)}s"
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(12, 24, 25, 30, 60)) { f ->
                                FilterChip(
                                    selected = scene.fps == f,
                                    onClick = { onMutateScene(true, "FPS") { s -> s.copy(fps = f) } },
                                    label = { Text("$f FPS") }
                                )
                            }
                        }
                    }
                    item {
                        Text("Quick Interactions (2-Character Engine)", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item { FilterChip(false, { onInteraction("Handshake", "act_int_handshake", "act_int_handshake", "exp_friendly") }, { Text("Handshake") }) }
                            item { FilterChip(false, { onInteraction("High Five", "act_int_highfive", "act_int_highfive", "exp_excited") }, { Text("High Five") }) }
                            item { FilterChip(false, { onInteraction("Hug", "act_int_hug", "act_int_hug", "exp_gratitude") }, { Text("Hug") }) }
                            item { FilterChip(false, { onInteraction("Argue", "act_emo_shout", "act_int_point_char", "exp_angry") }, { Text("Argue") }) }
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Camera Rig (${scene.cameraKeyframes.size})", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = onAutoCutCamera,
                                    modifier = Modifier.testTag("auto_cut_camera_button")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Auto-Cut")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onAddCameraKey(scene.camera.shotLabel, scene.camera.zoom, scene.camera.panX, scene.camera.panY, scene.camera.shakeIntensity, EasingCurve.EASE_IN_OUT)
                                    },
                                    modifier = Modifier.testTag("add_camera_key_button")
                                ) {
                                    Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("+ Key")
                                }
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                Triple("Wide Shot", 1.0f, 0f),
                                Triple("Medium Shot", 1.32f, 0f),
                                Triple("Close-Up", 1.75f, -0.05f),
                                Triple("Dramatic Zoom", 2.05f, 0.04f)
                            ).forEach { (shot, zoom, pan) ->
                                item {
                                    FilterChip(
                                        selected = scene.camera.shotLabel == shot,
                                        onClick = { onMutateScene(true, "Camera Shot") { s -> s.copy(camera = s.camera.copy(shotLabel = shot, zoom = zoom, panX = pan)) } },
                                        label = { Text(shot) }
                                    )
                                }
                            }
                        }
                        if (scene.cameraKeyframes.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(scene.cameraKeyframes, key = { it.id }) { kf ->
                                    FilterChip(
                                        selected = kotlin.math.abs(playheadMs - kf.timeMs) < 180L,
                                        onClick = { onSeek(kf.timeMs) },
                                        label = { Text("${"%.1f".format(kf.timeMs / 1000f)}s ${kf.state.shotLabel}") },
                                        trailingIcon = {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Camera Keyframe", modifier = Modifier.size(16.dp).clickable { onDeleteCameraKey(kf.id) })
                                        }
                                    )
                                }
                            }
                        }
                        LabeledSlider("Camera Zoom", scene.camera.zoom, 0.75f..2.3f, { z ->
                            onMutateScene(false, "Zoom") { s -> s.copy(camera = s.camera.copy(zoom = z)) }
                        })
                        LabeledSlider("Camera Pan X", scene.camera.panX, -0.4f..0.4f, { px ->
                            onMutateScene(false, "Pan") { s -> s.copy(camera = s.camera.copy(panX = px)) }
                        })
                        LabeledSlider("Camera Shake", scene.camera.shakeIntensity, 0f..1.0f, { sh ->
                            onMutateScene(false, "Shake") { s -> s.copy(camera = s.camera.copy(shakeIntensity = sh)) }
                        }, "${(scene.camera.shakeIntensity * 100).toInt()}%")
                    }
                    item {
                        Text("Lighting Atmosphere", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(LightingPreset.entries) { lp ->
                                FilterChip(
                                    selected = scene.lighting == lp,
                                    onClick = { onMutateScene(true, "Lighting") { s -> s.copy(lighting = lp) } },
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
                                    onClick = { onMutateScene(true, "Weather FX") { s -> s.copy(weatherFx = fx) } },
                                    label = { Text(fx.label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        // Auto-Caption Styles & Safe-Zone Framing Guides
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Auto-Caption Style & Position", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(CaptionStyle.entries) { st ->
                                        FilterChip(
                                            selected = scene.captionConfig.style == st,
                                            onClick = { onMutateScene(true, "Caption Style") { s -> s.copy(captionConfig = s.captionConfig.copy(style = st)) } },
                                            label = { Text(st.label) }
                                        )
                                    }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(CaptionPosition.entries) { pos ->
                                        FilterChip(
                                            selected = scene.captionConfig.position == pos,
                                            onClick = { onMutateScene(true, "Caption Pos") { s -> s.copy(captionConfig = s.captionConfig.copy(position = pos)) } },
                                            label = { Text(pos.label) }
                                        )
                                    }
                                }
                                LabeledSlider(
                                    "Caption Scale",
                                    scene.captionConfig.fontScale,
                                    0.75f..1.5f,
                                    { sc -> onMutateScene(false, "Caption Scale") { s -> s.copy(captionConfig = s.captionConfig.copy(fontScale = sc)) } },
                                    "${(scene.captionConfig.fontScale * 100).toInt()}%"
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("Accent", style = MaterialTheme.typography.labelSmall)
                                    listOf(0xFFFACC15L, 0xFF22D3EEL, 0xFFFF9F43L, 0xFF34D399L, 0xFFF43F5EL, 0xFFFFFFFFL).forEach { col ->
                                        val isSel = scene.captionConfig.accentColorHex == col
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color(col))
                                                .border(if (isSel) 2.5.dp else 1.dp, if (isSel) Color.White else Color.Gray, CircleShape)
                                                .clickable { onMutateScene(true, "Caption Color") { s -> s.copy(captionConfig = s.captionConfig.copy(accentColorHex = col)) } }
                                        )
                                    }
                                }
                                Text("Preview Safe-Zone Guide (Never Exported)", style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(SafeZoneGuide.entries) { gz ->
                                        FilterChip(
                                            selected = scene.safeZoneGuide == gz,
                                            onClick = { onMutateScene(false, "Safe Zone") { s -> s.copy(safeZoneGuide = gz) } },
                                            label = { Text(gz.label) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Text("Props Manager (${scene.props.size})", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf(PropKind.PHONE, PropKind.COFFEE_CUP, PropKind.BAG, PropKind.BOOK, PropKind.GUITAR, PropKind.LAPTOP, PropKind.CHAIR)) { pk ->
                                OutlinedButton(onClick = { onAddProp(pk, selectedInst?.characterId) }) { Text("+ ${pk.label}") }
                            }
                        }
                        scene.props.forEach { p ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${p.label} ${if (p.attachedCharacterId != null) "(Hand ${p.attachedHand ?: "R"})" else "(Stage)"}", style = MaterialTheme.typography.titleSmall)
                                        Row {
                                            FilterChip(
                                                selected = p.attachedCharacterId == null,
                                                onClick = {
                                                    if (p.attachedCharacterId != null) onAttachProp(p.id, null, null)
                                                    else onAttachProp(p.id, selectedInst?.characterId, "R")
                                                },
                                                label = { Text(if (p.attachedCharacterId != null) "Detach" else "Attach") }
                                            )
                                            IconButton(onClick = { onDeleteProp(p.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Prop", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                    LabeledSlider("Scale", p.scale, 0.4f..2.2f, { sc -> onUpdateProp(p.id) { it.copy(scale = sc) } })
                                    LabeledSlider("Rotate", p.rotation, -180f..180f, { rot -> onUpdateProp(p.id) { it.copy(rotation = rot) } }, "${p.rotation.toInt()}°")
                                }
                            }
                        }
                    }
                }

                StudioToolTab.RIG -> {
                    item {
                        val pose = selectedInst?.manualPoseOverride ?: BonePose()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Skeletal FK / Live 2-Bone IK", style = MaterialTheme.typography.titleMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Bones", style = MaterialTheme.typography.labelSmall)
                                Switch(checked = showRigOverlay, onCheckedChange = { showRigOverlay = it })
                            }
                        }
                        Text("Tip: Drag the glowing cyan hand/foot circles directly on the stage to solve 2-bone IK live.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newPoseName,
                                onValueChange = { newPoseName = it },
                                placeholder = { Text("Pose name…") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                enabled = selectedInst?.manualPoseOverride != null,
                                onClick = {
                                    onCapturePoseAsAction(newPoseName)
                                    newPoseName = ""
                                },
                                modifier = Modifier.testTag("save_pose_action_button")
                            ) { Text("Save Action") }
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                val cid = selectedInst?.characterId ?: return@OutlinedButton
                                onMutateScene(true, "Reset Pose") { s ->
                                    s.copy(characters = s.characters.map { if (it.characterId == cid) it.copy(manualPoseOverride = null) else it })
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Reset Manual Pose to Action Keyframes") }

                        fun updatePose(block: (BonePose) -> BonePose) {
                            val cid = selectedInst?.characterId ?: return
                            onMutateScene(false, "Bone Pose") { s ->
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
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = { onUpdateCelExposure(-1) }) { Text("Hold -") }
                            OutlinedButton(onClick = { onUpdateCelExposure(1) }) { Text("Hold +") }
                            OutlinedButton(onClick = { onPopStroke(activeLayerIdx) }) { Text("Undo") }
                            OutlinedButton(onClick = { onClearLayer(activeLayerIdx) }) { Text("Clear") }
                        }
                        OutlinedButton(onClick = { onAddLayer("FX Layer") }) {
                            Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("+ Layer")
                        }
                        val curFrame = scene.celFrames.getOrNull(activeCelIndex)
                        curFrame?.layers?.forEachIndexed { idx, l ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        FilterChip(selected = idx == activeLayerIdx, onClick = { activeLayerIdx = idx }, label = { Text("${l.name} (${l.strokes.size})") })
                                        Row {
                                            IconButton(onClick = { onToggleLayerVis(idx) }) {
                                                Icon(if (l.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = "Toggle Layer")
                                            }
                                            if (curFrame.layers.size > 1) {
                                                IconButton(onClick = { onDeleteCelLayer(idx) }) {
                                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Layer", tint = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                        }
                                    }
                                    LabeledSlider("Opacity", l.opacity, 0.05f..1.0f, { op -> onUpdateCelLayerOpacity(idx, op) }, "${(l.opacity * 100).toInt()}%")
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
                            label = { Text("Script or scene direction (EN / AR)") },
                            placeholder = { Text("e.g., Ahmed (happy): Good morning! / Layla: Let's animate today!") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("ai_director_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                enabled = aiPrompt.isNotBlank(),
                                onClick = { onRunAiDirector(aiPrompt, aiMode == AiDirectorMode.AUTOMATIC) },
                                modifier = Modifier.weight(1f).testTag("ai_director_run_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("AI Director")
                            }
                            OutlinedButton(
                                enabled = aiPrompt.isNotBlank(),
                                onClick = { onAssembleScriptOffline(aiPrompt) },
                                modifier = Modifier.weight(1f).testTag("offline_script_assemble_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Assemble Offline")
                            }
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
                        // Dialogue CRUD + Auto TTS Live Preview & Bake-to-Clip
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Bilingual Dialogue & Lip-Sync", style = MaterialTheme.typography.titleMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("TTS", style = MaterialTheme.typography.labelSmall)
                                Switch(
                                    checked = previewTtsEnabled,
                                    onCheckedChange = onTogglePreviewTts,
                                    modifier = Modifier.testTag("preview_tts_switch")
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newDialogueText,
                                onValueChange = { newDialogueText = it },
                                placeholder = { Text("Type EN/AR line for ${allCharacters.firstOrNull { it.id == selectedInst?.characterId }?.name ?: "lead"}…") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("dialogue_input")
                            )
                            Button(
                                enabled = newDialogueText.isNotBlank() && selectedInst != null,
                                onClick = {
                                    onAddDialogue(selectedInst!!.characterId, newDialogueText, "neutral")
                                    newDialogueText = ""
                                },
                                modifier = Modifier.testTag("add_dialogue_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add Dialogue")
                            }
                        }
                        scene.dialogue.forEach { dl ->
                            val spk = allCharacters.firstOrNull { it.id == dl.characterId }?.name ?: "Speaker"
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable { onSeek(dl.startMs) }
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("$spk • ${"%.1f".format(dl.startMs / 1000f)}s (${"%.1f".format(dl.durationMs / 1000f)}s)", style = MaterialTheme.typography.labelSmall, color = Color(0xFF22D3EE))
                                            Text(dl.text, style = MaterialTheme.typography.bodyMedium)
                                        }
                                        IconButton(onClick = { onPreviewDialogueTts(dl) }) {
                                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = "Speak Dialogue (TTS)", tint = MaterialTheme.colorScheme.secondary)
                                        }
                                        IconButton(onClick = { onDeleteDialogue(dl.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Dialogue", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    OutlinedButton(onClick = { onBakeDialogueTts(dl) }) {
                                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Bake TTS to Voice Track")
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        // Auto-Duck Music + Built-in Procedural Cartoon SFX & Music Bed Synthesizer
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Cartoon SFX & Music Beds", style = MaterialTheme.typography.titleMedium)
                                Text("Auto-duck music under dialogue in preview & MP4", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = scene.autoDuckMusic,
                                onCheckedChange = { duck -> onMutateScene(true, "Auto-Duck") { s -> s.copy(autoDuckMusic = duck) } },
                                modifier = Modifier.testTag("auto_duck_music_switch")
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(BuiltInSfx.entries) { sfx ->
                                val isMusic = sfx.kind == AudioTrackKind.MUSIC
                                FilterChip(
                                    selected = false,
                                    onClick = { onAddProceduralSfx(sfx) },
                                    label = { Text(if (isMusic) "♪ ${sfx.label}" else sfx.label) },
                                    leadingIcon = {
                                        Icon(
                                            if (isMusic) Icons.Rounded.GraphicEq else Icons.Rounded.VolumeUp,
                                            contentDescription = null,
                                            tint = if (isMusic) Color(0xFFA78BFA) else Color(0xFFFBBF24),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("sfx_add_${sfx.name.lowercase()}")
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text("Voice Recorder & Import", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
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
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                        if (ok) onStartRecord() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    },
                                    modifier = Modifier.weight(1f).testTag("record_voice_button")
                                ) {
                                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Record")
                                }
                                OutlinedButton(
                                    onClick = { voiceImportLauncher.launch(arrayOf("audio/*")) },
                                    modifier = Modifier.weight(1f).testTag("import_voice_button")
                                ) {
                                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Import Voice")
                                }
                            }
                        }
                        scene.audioClips.forEach { clip ->
                            val badgeColor = when (clip.kind) {
                                AudioTrackKind.VOICE -> Color(0xFF34D399)
                                AudioTrackKind.SFX -> Color(0xFFFBBF24)
                                AudioTrackKind.MUSIC -> Color(0xFFA78BFA)
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = badgeColor)
                                            Spacer(Modifier.width(8.dp))
                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(clip.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Surface(color = badgeColor.copy(alpha = 0.2f), shape = RoundedCornerShape(5.dp)) {
                                                        Text(clip.kind.label, style = MaterialTheme.typography.labelSmall, color = badgeColor, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                                                    }
                                                }
                                                Text("${"%.1f".format(clip.startMs / 1000f)}s • ${"%.1f".format(clip.durationMs / 1000f)}s • ${clip.waveform.size} bars", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        Row {
                                            OutlinedButton(onClick = { onPlayAudioClip(clip.filePath) }) { Text("Play") }
                                            IconButton(onClick = { onDeleteAudioClip(clip.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Audio Clip", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                    LabeledSlider(
                                        "Volume",
                                        clip.volume,
                                        0f..1.5f,
                                        { v -> onUpdateAudioClip(clip.id) { it.copy(volume = v) } },
                                        "${(clip.volume * 100).toInt()}%"
                                    )
                                    LabeledSlider(
                                        "Start Offset",
                                        clip.startMs / 1000f,
                                        0f..(scene.durationMs / 1000f).coerceAtLeast(1f),
                                        { sec -> onUpdateAudioClip(clip.id) { it.copy(startMs = (sec * 1000L).toLong()) } },
                                        "${"%.1f".format(clip.startMs / 1000f)}s"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQaDialog) {
        ContinuityQaDialog(
            issues = continuityIssues,
            onApplyFix = onApplyQaFix,
            onFixAll = onFixAllQa,
            onDismiss = { showQaDialog = false }
        )
    }
}
