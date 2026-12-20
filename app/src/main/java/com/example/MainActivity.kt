package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.VideoSettings
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.msa7.core.configureAppCheck
import com.example.msa7.ui.StudioDestination
import com.example.msa7.ui.StudioViewModel
import com.example.msa7.ui.screens.AnimationStudioScreen
import com.example.msa7.ui.screens.AssetLibraryScreen
import com.example.msa7.ui.screens.CharactersScreen
import com.example.msa7.ui.screens.ExportScreen
import com.example.msa7.ui.screens.HomeScreen
import com.example.ui.theme.Msa7StudioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Initialize Firebase App Check with launch intent BEFORE ViewModels or Compose UI.
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge layout.
        enableEdgeToEdge()

        setContent {
            Msa7App()
        }
    }
}

private data class NavTab(
    val dest: StudioDestination,
    val iconActive: ImageVector,
    val iconInactive: ImageVector
)

private val NAV_TABS = listOf(
    NavTab(StudioDestination.HOME, Icons.Rounded.Home, Icons.Outlined.Home),
    NavTab(StudioDestination.CHARACTERS, Icons.Rounded.Group, Icons.Outlined.Group),
    NavTab(StudioDestination.ASSETS, Icons.Rounded.AutoAwesomeMosaic, Icons.Outlined.AutoAwesomeMosaic),
    NavTab(StudioDestination.STUDIO, Icons.Rounded.MovieCreation, Icons.Outlined.MovieCreation),
    NavTab(StudioDestination.EXPORT, Icons.Rounded.VideoSettings, Icons.Outlined.VideoSettings)
)

@Composable
fun Msa7App(vm: StudioViewModel = viewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val dest by vm.currentDest.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val characters by vm.characters.collectAsStateWithLifecycle()
    val allExpressions by vm.allExpressions.collectAsStateWithLifecycle()
    val customExpressions by vm.customExpressions.collectAsStateWithLifecycle()
    val allActions by vm.allActions.collectAsStateWithLifecycle()
    val customActions by vm.customActions.collectAsStateWithLifecycle()
    val backgrounds by vm.backgrounds.collectAsStateWithLifecycle()
    val allScenes by vm.allScenes.collectAsStateWithLifecycle()
    val activeScene by vm.activeScene.collectAsStateWithLifecycle()
    val selectedProjectId by vm.selectedProjectId.collectAsStateWithLifecycle()
    val selectedCharId by vm.selectedCharacterId.collectAsStateWithLifecycle()
    val selectedClipId by vm.selectedClipId.collectAsStateWithLifecycle()
    val continuityIssues by vm.continuityIssues.collectAsStateWithLifecycle()
    val isPlaying by vm.isPlaying.collectAsStateWithLifecycle()
    val playheadMs by vm.playheadMs.collectAsStateWithLifecycle()
    val canUndo by vm.canUndo.collectAsStateWithLifecycle()
    val canRedo by vm.canRedo.collectAsStateWithLifecycle()
    val undoLabel by vm.undoLabel.collectAsStateWithLifecycle()
    val redoLabel by vm.redoLabel.collectAsStateWithLifecycle()
    val activeCelIndex by vm.activeCelIndex.collectAsStateWithLifecycle()
    val aiState by vm.aiState.collectAsStateWithLifecycle()
    val pendingDirective by vm.pendingDirective.collectAsStateWithLifecycle()
    val exportState by vm.exportState.collectAsStateWithLifecycle()
    val exports by vm.exports.collectAsStateWithLifecycle()
    val isRecordingAudio by vm.isRecordingAudio.collectAsStateWithLifecycle()
    val recordingLevel by vm.recordingLevel.collectAsStateWithLifecycle()
    val toast by vm.toastMessage.collectAsStateWithLifecycle()
    val bgBitmaps by vm.bgBitmaps.collectAsStateWithLifecycle()
    val charBitmaps by vm.charBitmaps.collectAsStateWithLifecycle()
    val previewTtsEnabled by vm.previewTtsEnabled.collectAsStateWithLifecycle()
    val favExpressionIds by vm.favoriteExpressionIds.collectAsStateWithLifecycle()
    val favActionIds by vm.favoriteActionIds.collectAsStateWithLifecycle()
    val castKits by vm.castKits.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toast) {
        if (!toast.isNullOrBlank()) {
            snackbarHostState.showSnackbar(toast!!)
            vm.clearToast()
        }
    }

    if (dest != StudioDestination.HOME) {
        BackHandler { vm.navigate(StudioDestination.HOME) }
    }

    val dir = if (settings.arabicRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides dir) {
        Msa7StudioTheme(darkTheme = settings.darkMode, arabicMode = settings.arabicRtl) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                    NAV_TABS.forEach { tab ->
                                        val selected = dest == tab.dest
                                        val label = if (settings.arabicRtl) tab.dest.labelAr else tab.dest.labelEn
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { vm.navigate(tab.dest) },
                                            icon = { Icon(if (selected) tab.iconActive else tab.iconInactive, contentDescription = label) },
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("nav_${tab.dest.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            if (useRail) {
                                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                    NAV_TABS.forEach { tab ->
                                        val selected = dest == tab.dest
                                        val label = if (settings.arabicRtl) tab.dest.labelAr else tab.dest.labelEn
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { vm.navigate(tab.dest) },
                                            icon = { Icon(if (selected) tab.iconActive else tab.iconInactive, contentDescription = label) },
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("rail_${tab.dest.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                when (dest) {
                                    StudioDestination.HOME -> HomeScreen(
                                        projects = projects,
                                        scenes = allScenes,
                                        characterCount = characters.size,
                                        expressionCount = allExpressions.size,
                                        actionCount = allActions.size,
                                        backgroundCount = backgrounds.size,
                                        exportCount = exports.size,
                                        settings = settings,
                                        aiState = aiState,
                                        onDismissAi = vm::clearAiState,
                                        onCreateProject = vm::createProject,
                                        onDuplicateProject = vm::duplicateProject,
                                        onDeleteProject = vm::deleteProject,
                                        onOpenScene = vm::openSceneInStudio,
                                        onAddScene = vm::addSceneToProject,
                                        onSaveScreenplay = vm::updateProjectScreenplay,
                                        onAssembleScriptScene = vm::assembleScriptIntoProjectScene,
                                        onAiAnalyzeScript = vm::runAiScriptAnalysis,
                                        onExportArchiveJson = vm::exportArchiveJson,
                                        onRenameProject = vm::renameProject,
                                        onImportArchiveJson = vm::importProjectArchiveJson,
                                        onNavigate = vm::navigate,
                                        onToggleDarkMode = vm::setDarkMode,
                                        onToggleArabic = vm::setArabicRtl,
                                        onToggleAutosave = vm::setAutosave,
                                        onSetAiModel = vm::setAiModel,
                                        onSetDefaultFps = vm::setDefaultFps
                                    )
                                    StudioDestination.CHARACTERS -> CharactersScreen(
                                        characters = characters,
                                        aiState = aiState,
                                        onDismissAi = vm::clearAiState,
                                        onSaveCharacter = vm::saveCharacter,
                                        onDeleteCharacter = vm::deleteCharacter,
                                        onImportArtwork = { id, uri -> vm.cacheImportedBitmap(id, uri, isBackground = false) },
                                        onAiGenerateCharacter = vm::generateAiCharacter,
                                        onAddToStage = { id ->
                                            vm.addCharacterToStage(id)
                                            vm.navigate(StudioDestination.STUDIO)
                                        },
                                        onDuplicateCharacter = vm::duplicateCharacter,
                                        onTestCharacterVoice = vm::testCharacterVoice,
                                        castKits = castKits,
                                        onSaveAsKit = vm::saveCharacterAsKit,
                                        onDeleteCustomKit = vm::deleteCustomKit,
                                        onApplyKit = vm::applyKitToCharacter,
                                        onSpawnFromKit = vm::spawnCharacterFromKit
                                    )
                                    StudioDestination.ASSETS -> AssetLibraryScreen(
                                        characters = characters,
                                        expressions = allExpressions,
                                        actions = allActions,
                                        backgrounds = backgrounds,
                                        bgBitmaps = bgBitmaps,
                                        aiState = aiState,
                                        onDismissAi = vm::clearAiState,
                                        onSaveCustomExpression = vm::saveCustomExpression,
                                        onSaveCustomAction = vm::saveCustomAction,
                                        onAiGenerateExpression = vm::generateAiExpression,
                                        onApplyExpressionToScene = { exprId ->
                                            val cid = selectedCharId ?: activeScene?.characters?.firstOrNull()?.characterId
                                            if (cid != null) {
                                                vm.mutateScene { s ->
                                                    s.copy(characters = s.characters.map {
                                                        if (it.characterId == cid) it.copy(activeExpressionId = exprId) else it
                                                    })
                                                }
                                                vm.navigate(StudioDestination.STUDIO)
                                            }
                                        },
                                        onApplyActionToScene = { actId, exprId ->
                                            vm.addTimelineKeyframeClip(actId, exprId)
                                            vm.navigate(StudioDestination.STUDIO)
                                        },
                                        onSelectBackgroundForScene = { bgId ->
                                            vm.mutateScene { it.copy(backgroundId = bgId) }
                                            vm.navigate(StudioDestination.STUDIO)
                                        },
                                        onAddBackground = { bg, uri ->
                                            vm.addBackground(bg)
                                            if (uri != null) vm.cacheImportedBitmap(bg.id, uri, isBackground = true)
                                        },
                                        onAddPropToScene = { kind ->
                                            vm.addPropToStage(kind, null)
                                            vm.navigate(StudioDestination.STUDIO)
                                        },
                                        favoriteExpressionIds = favExpressionIds,
                                        favoriteActionIds = favActionIds,
                                        onToggleExpressionFav = vm::toggleExpressionFavorite,
                                        onToggleActionFav = vm::toggleActionFavorite,
                                        onDeleteCustomExpression = vm::deleteCustomExpression,
                                        onDeleteCustomAction = vm::deleteCustomAction,
                                        onDeleteBackground = vm::deleteBackground
                                    )
                                    StudioDestination.STUDIO -> AnimationStudioScreen(
                                        scene = activeScene,
                                        allCharacters = characters,
                                        backgrounds = backgrounds,
                                        bgBitmaps = bgBitmaps,
                                        charBitmaps = charBitmaps,
                                        customExpressions = customExpressions,
                                        customActions = customActions,
                                        selectedCharId = selectedCharId,
                                        selectedClipId = selectedClipId,
                                        continuityIssues = continuityIssues,
                                        isPlaying = isPlaying,
                                        playheadMs = playheadMs,
                                        canUndo = canUndo,
                                        canRedo = canRedo,
                                        undoLabel = undoLabel,
                                        redoLabel = redoLabel,
                                        activeCelIndex = activeCelIndex,
                                        aiState = aiState,
                                        pendingDirective = pendingDirective,
                                        isRecordingAudio = isRecordingAudio,
                                        recordingLevel = recordingLevel,
                                        onTogglePlay = vm::togglePlayback,
                                        onSeek = vm::seekTo,
                                        onUndo = vm::undo,
                                        onRedo = vm::redo,
                                        onSaveNow = vm::saveActiveSceneNow,
                                        onSelectChar = vm::selectCharacterOnStage,
                                        onSelectClip = vm::selectClip,
                                        onMutateScene = { pushUndo, label, fn -> vm.mutateScene(pushUndo, label, fn) },
                                        onAddCharacterToStage = vm::addCharacterToStage,
                                        onAddProp = vm::addPropToStage,
                                        onUpdateProp = { id, fn -> vm.updateProp(id, true, fn) },
                                        onDeleteProp = vm::deleteProp,
                                        onAttachProp = vm::attachPropToChar,
                                        onAddKeyframeClip = { a, e -> vm.addTimelineKeyframeClip(a, e) },
                                        onUpdateClip = vm::updateClip,
                                        onShiftClip = vm::shiftClip,
                                        onSplitClip = vm::splitClipAtPlayhead,
                                        onDuplicateClip = vm::duplicateClip,
                                        onDeleteClip = vm::deleteClip,
                                        onAddCameraKey = vm::addCameraKeyframeAtPlayhead,
                                        onDeleteCameraKey = vm::deleteCameraKeyframe,
                                        onAddDialogue = vm::addDialogueLine,
                                        onDeleteDialogue = vm::deleteDialogueLine,
                                        onCapturePoseAsAction = vm::captureManualPoseAsCustomAction,
                                        onApplyQaFix = vm::applyContinuityFix,
                                        onFixAllQa = vm::fixAllContinuityIssues,
                                        onAssembleScriptOffline = vm::assembleSceneFromScript,
                                        onInteraction = vm::applyTwoCharacterInteraction,
                                        onSetActiveCel = vm::setActiveCelIndex,
                                        onAddCel = vm::addCelFrame,
                                        onDeleteCel = vm::deleteCurrentCelFrame,
                                        onAddStroke = vm::addStrokeToActiveCel,
                                        onPopStroke = vm::popLastStroke,
                                        onClearLayer = vm::clearActiveCelLayer,
                                        onAddLayer = vm::addCelLayer,
                                        onToggleLayerVis = vm::toggleCelLayerVisibility,
                                        onRunAiDirector = vm::runAiDirector,
                                        onApplyDirective = vm::applyAiDirective,
                                        onDismissDirective = vm::dismissPendingDirective,
                                        onDismissAi = vm::clearAiState,
                                        onStartRecord = vm::startVoiceRecording,
                                        onStopRecord = vm::stopVoiceRecording,
                                        onPlayAudioClip = { path -> vm.audioEngine.playClip(path) },
                                        previewTtsEnabled = previewTtsEnabled,
                                        onTogglePreviewTts = vm::togglePreviewTts,
                                        onImportVoice = vm::importVoiceClip,
                                        onPreviewDialogueTts = vm::previewDialogueTts,
                                        onBakeDialogueTts = vm::bakeDialogueToAudioClip,
                                        onDeleteAudioClip = vm::deleteAudioClip,
                                        onUpdateAudioClip = vm::updateAudioClip,
                                        onAddBackground = { bg, uri ->
                                            vm.addBackground(bg)
                                            if (uri != null) vm.cacheImportedBitmap(bg.id, uri, isBackground = true)
                                        },
                                        onRemoveCharFromStage = vm::removeCharacterFromStage,
                                        onReorderCharZ = vm::reorderCharacterZ,
                                        onUpdateCelExposure = vm::updateCelExposure,
                                        onUpdateCelLayerOpacity = vm::updateCelLayerOpacity,
                                        onDeleteCelLayer = vm::deleteCelLayer,
                                        onAutoCutCamera = vm::applyAutoCutCamera,
                                        onAddProceduralSfx = vm::addProceduralSfx
                                    )
                                    StudioDestination.EXPORT -> ExportScreen(
                                        project = projects.firstOrNull { it.id == selectedProjectId } ?: projects.firstOrNull(),
                                        scenes = allScenes,
                                        activeScene = activeScene,
                                        exports = exports,
                                        exportState = exportState,
                                        onStartExport = vm::startMp4Export,
                                        onStartWavExport = vm::startWavAudioExport,
                                        onSetSceneTransition = vm::setSceneTransition,
                                        onMoveSceneOrder = vm::moveSceneOrder,
                                        onDismissState = vm::clearExportState
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
