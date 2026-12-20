package com.example.msa7.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.msa7.actions.ActionLibrary
import com.example.msa7.ai.Msa7AiService
import com.example.msa7.ai.ScriptToSceneEngine
import com.example.msa7.animation.AutoCameraEngine
import com.example.msa7.animation.ContinuityChecker
import com.example.msa7.animation.ContinuityIssue
import com.example.msa7.audio.AudioStudioEngine
import com.example.msa7.audio.BuiltInSfx
import com.example.msa7.audio.LipSyncEngine
import com.example.msa7.audio.SfxGenerator
import com.example.msa7.core.ActionCategory
import com.example.msa7.core.ActionMotionKind
import com.example.msa7.core.ActionPreset
import com.example.msa7.core.AiSceneDirective
import com.example.msa7.core.AspectRatioOption
import com.example.msa7.core.AudioClip
import com.example.msa7.core.AudioTrackKind
import com.example.msa7.core.BackgroundAsset
import com.example.msa7.core.BonePose
import com.example.msa7.core.CameraKeyframe
import com.example.msa7.core.CameraState
import com.example.msa7.core.CastKitLibrary
import com.example.msa7.core.CelFrame
import com.example.msa7.core.CharacterKit
import com.example.msa7.core.EasingCurve
import com.example.msa7.core.SceneTransition
import com.example.msa7.core.CharacterModel
import com.example.msa7.core.CharacterTimelineClip
import com.example.msa7.core.DialogueLine
import com.example.msa7.core.DrawingLayer
import com.example.msa7.core.DrawingStroke
import com.example.msa7.core.ExportRecord
import com.example.msa7.core.ExportResolution
import com.example.msa7.core.ExpressionCategory
import com.example.msa7.core.ExpressionParams
import com.example.msa7.core.FacialExpressionPreset
import com.example.msa7.core.LightingPreset
import com.example.msa7.core.ProjectModel
import com.example.msa7.core.PropKind
import com.example.msa7.core.SceneCharacterInstance
import com.example.msa7.core.SceneModel
import com.example.msa7.core.SceneProp
import com.example.msa7.core.ScriptProcessMode
import com.example.msa7.core.StudioStyle
import com.example.msa7.core.WeatherFx
import com.example.msa7.expressions.ExpressionLibrary
import com.example.msa7.core.AiDirectorMode
import com.example.msa7.core.CharacterTraits
import com.example.msa7.storage.CharacterTraitsStore
import com.example.msa7.storage.ImportedAssetStore
import com.example.msa7.storage.MultiFormatAssetImporter
import com.example.msa7.storage.MultiFormatImportResult
import com.example.msa7.storage.Msa7Database
import com.example.msa7.storage.Msa7Repository
import com.example.msa7.storage.StudioPreferences
import com.example.msa7.storage.StudioSettings
import com.example.msa7.video.Mp4VideoExporter
import com.example.msa7.video.PngSequenceExporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import kotlin.math.abs

private const val TAG = "StudioViewModel"

enum class StudioDestination(val labelEn: String, val labelAr: String) {
    HOME("Home", "الرئيسية"),
    PROJECTS("Projects", "المشاريع"),
    CREATE("Create", "إنشاء"),
    CHARACTERS("Cast", "الشخصيات"),
    ASSETS("Library", "المكتبة"),
    STUDIO("Studio", "الاستوديو"),
    AUDIO("Audio", "الصوت"),
    EXPORT("Export", "التصدير"),
    SETTINGS("Settings", "الإعدادات")
}

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data class Loading(val label: String) : AiTaskState
    data class Success(val message: String) : AiTaskState
    data class Error(val message: String) : AiTaskState
}

sealed interface ExportTaskState {
    data object Idle : ExportTaskState
    data class Rendering(val progress: Float, val status: String) : ExportTaskState
    data class Done(val record: ExportRecord) : ExportTaskState
    data class Error(val message: String) : ExportTaskState
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val db = Msa7Database.getInstance(application)
    private val repo = Msa7Repository(db.dao())
    private val prefs = StudioPreferences(application)
    private val ai = Msa7AiService()
    val audioEngine = AudioStudioEngine(application)

    val settings: StateFlow<StudioSettings> = prefs.settings.stateIn(
        viewModelScope, SharingStarted.Eagerly, StudioSettings()
    )

    val projects: StateFlow<List<ProjectModel>> = repo.projects.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val characters: StateFlow<List<CharacterModel>> = repo.characters.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val customExpressions: StateFlow<List<FacialExpressionPreset>> = repo.customExpressions.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val customActions: StateFlow<List<ActionPreset>> = repo.customActions.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val backgrounds: StateFlow<List<BackgroundAsset>> = repo.backgrounds.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val allScenes: StateFlow<List<SceneModel>> = repo.allScenes.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val exports: StateFlow<List<ExportRecord>> = repo.exports.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val allExpressions: StateFlow<List<FacialExpressionPreset>> = customExpressions.combine(
        MutableStateFlow(ExpressionLibrary.builtIn)
    ) { custom, builtIn -> custom + builtIn }.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), ExpressionLibrary.builtIn
    )

    val allActions: StateFlow<List<ActionPreset>> = customActions.combine(
        MutableStateFlow(ActionLibrary.builtIn)
    ) { custom, builtIn -> custom + builtIn }.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), ActionLibrary.builtIn
    )

    private val _currentDest = MutableStateFlow(StudioDestination.HOME)
    val currentDest: StateFlow<StudioDestination> = _currentDest.asStateFlow()

    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    private val _activeScene = MutableStateFlow<SceneModel?>(null)
    val activeScene: StateFlow<SceneModel?> = _activeScene.asStateFlow()

    private val _selectedCharacterId = MutableStateFlow<String?>(null)
    val selectedCharacterId: StateFlow<String?> = _selectedCharacterId.asStateFlow()

    private val _selectedClipId = MutableStateFlow<String?>(null)
    val selectedClipId: StateFlow<String?> = _selectedClipId.asStateFlow()

    val continuityIssues: StateFlow<List<ContinuityIssue>> = _activeScene
        .map { s -> if (s != null) ContinuityChecker.analyze(s) else emptyList() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _aiState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val aiState: StateFlow<AiTaskState> = _aiState.asStateFlow()

    private val _pendingDirective = MutableStateFlow<AiSceneDirective?>(null)
    val pendingDirective: StateFlow<AiSceneDirective?> = _pendingDirective.asStateFlow()

    private val _exportState = MutableStateFlow<ExportTaskState>(ExportTaskState.Idle)
    val exportState: StateFlow<ExportTaskState> = _exportState.asStateFlow()

    private val _isRecordingAudio = MutableStateFlow(false)
    val isRecordingAudio: StateFlow<Boolean> = _isRecordingAudio.asStateFlow()

    private val _recordingLevel = MutableStateFlow(0f)
    val recordingLevel: StateFlow<Float> = _recordingLevel.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _activeCelIndex = MutableStateFlow(0)
    val activeCelIndex: StateFlow<Int> = _activeCelIndex.asStateFlow()

    private val _previewTtsEnabled = MutableStateFlow(true)
    val previewTtsEnabled: StateFlow<Boolean> = _previewTtsEnabled.asStateFlow()

    private val _favoriteExpressionIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteExpressionIds: StateFlow<Set<String>> = _favoriteExpressionIds.asStateFlow()

    private val _favoriteActionIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteActionIds: StateFlow<Set<String>> = _favoriteActionIds.asStateFlow()

    private val castKitPrefs = application.getSharedPreferences("msa7_cast_kits", android.content.Context.MODE_PRIVATE)
    private val _customCastKits = MutableStateFlow<List<CharacterKit>>(loadCustomCastKits())
    val castKits: StateFlow<List<CharacterKit>> = _customCastKits
        .map { custom -> CastKitLibrary.builtIn + custom }
        .stateIn(viewModelScope, SharingStarted.Eagerly, CastKitLibrary.builtIn)

    private val triggeredAudioIds = mutableSetOf<String>()
    private val triggeredDialogueIds = mutableSetOf<String>()

    private val _bgBitmaps = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    val bgBitmaps: StateFlow<Map<String, Bitmap>> = _bgBitmaps.asStateFlow()

    private val _charBitmaps = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    val charBitmaps: StateFlow<Map<String, Bitmap>> = _charBitmaps.asStateFlow()

    private val _characterTraitsMap = MutableStateFlow<Map<String, CharacterTraits>>(CharacterTraitsStore.loadAll(application))
    val characterTraitsMap: StateFlow<Map<String, CharacterTraits>> = _characterTraitsMap.asStateFlow()

    private val _aiConnectivityStatus = MutableStateFlow<String?>(null)
    val aiConnectivityStatus: StateFlow<String?> = _aiConnectivityStatus.asStateFlow()

    private val _pendingOpenRandomChar = MutableStateFlow(false)
    val pendingOpenRandomChar: StateFlow<Boolean> = _pendingOpenRandomChar.asStateFlow()

    private val _diagnosticLog = MutableStateFlow<List<String>>(emptyList())
    val diagnosticLog: StateFlow<List<String>> = _diagnosticLog.asStateFlow()

    private fun appendLog(msg: String) {
        val ts = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
        _diagnosticLog.value = (listOf("[$ts] $msg") + _diagnosticLog.value).take(40)
    }

    private fun loadCustomCastKits(): List<CharacterKit> {
        val raw = castKitPrefs.getString("kits_json", null) ?: return emptyList()
        return CastKitLibrary.kitsFromJson(raw)
    }

    private fun persistCustomCastKits(list: List<CharacterKit>) {
        castKitPrefs.edit().putString("kits_json", CastKitLibrary.kitsToJson(list)).apply()
    }

    private val undoStack = ArrayDeque<Pair<String, SceneModel>>()
    private val redoStack = ArrayDeque<Pair<String, SceneModel>>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()
    private val _undoLabel = MutableStateFlow<String?>(null)
    val undoLabel: StateFlow<String?> = _undoLabel.asStateFlow()
    private val _redoLabel = MutableStateFlow<String?>(null)
    val redoLabel: StateFlow<String?> = _redoLabel.asStateFlow()

    private var playbackJob: Job? = null
    private var recordingSampleJob: Job? = null

    init {
        viewModelScope.launch {
            repo.ensureStarterData()
            loadBundledBackgrounds()
        }
        viewModelScope.launch {
            allScenes.collect { scenes ->
                if (_activeScene.value == null && scenes.isNotEmpty()) {
                    val first = scenes.first()
                    _activeScene.value = first
                    _selectedProjectId.value = first.projectId
                    _selectedCharacterId.value = first.characters.firstOrNull()?.characterId
                }
            }
        }
    }

    private suspend fun loadBundledBackgrounds() = withContext(Dispatchers.IO) {
        val ctx = getApplication<Application>()
        val map = mutableMapOf<String, Bitmap>()
        val pairs = listOf(
            "bg_living_room" to R.drawable.img_bg_living_room_1797783827069,
            "bg_street_cafe" to R.drawable.img_bg_street_1797783830020,
            "bg_night_rooftop" to R.drawable.img_bg_studio_night_1797783827938
        )
        pairs.forEach { (id, resId) ->
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeResource(ctx.resources, resId, opts)?.let { map[id] = it }
            }
        }
        val (savedBgs, savedChars) = ImportedAssetStore.loadAll(ctx)
        _bgBitmaps.value = map + savedBgs
        _charBitmaps.value = savedChars
        appendLog("Loaded ${savedBgs.size} imported backgrounds & ${savedChars.size} characters from disk")
    }

    fun cacheImportedBitmap(key: String, uri: Uri, isBackground: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val saved = ImportedAssetStore.saveFromUri(getApplication(), key, uri, isBackground)
            if (saved != null) {
                val (path, bmp) = saved
                if (isBackground) {
                    _bgBitmaps.value = _bgBitmaps.value + (key to bmp)
                } else {
                    _charBitmaps.value = _charBitmaps.value + (key to bmp)
                }
                appendLog("Persisted imported ${if (isBackground) "background" else "character"} -> ${File(path).name}")
                _toastMessage.value = "Image imported & saved permanently"
            } else {
                appendLog("ERROR: Failed to import image for $key")
                _toastMessage.value = "Could not import selected image"
            }
        }
    }

    fun requestOpenRandomCharacter() {
        _pendingOpenRandomChar.value = true
        _currentDest.value = StudioDestination.CHARACTERS
    }

    fun consumePendingOpenRandomChar() {
        _pendingOpenRandomChar.value = false
    }

    fun updateCharacterTraits(charId: String, traits: CharacterTraits) {
        CharacterTraitsStore.put(getApplication(), charId, traits)
        _characterTraitsMap.value = _characterTraitsMap.value + (charId to traits)
    }

    fun saveCharacterWithTraits(c: CharacterModel, traits: CharacterTraits) {
        CharacterTraitsStore.put(getApplication(), c.id, traits)
        _characterTraitsMap.value = _characterTraitsMap.value + (c.id to traits)
        viewModelScope.launch {
            repo.saveCharacter(c)
            _toastMessage.value = "Saved ${c.name}"
        }
    }

    fun navigate(dest: StudioDestination) { _currentDest.value = dest }
    fun clearToast() { _toastMessage.value = null }
    fun clearAiState() { _aiState.value = AiTaskState.Idle }
    fun clearExportState() { _exportState.value = ExportTaskState.Idle }

    fun selectProject(projectId: String) {
        _selectedProjectId.value = projectId
        val firstScene = allScenes.value.firstOrNull { it.projectId == projectId }
        if (firstScene != null) {
            _activeScene.value = firstScene
            _playheadMs.value = 0L
            _selectedCharacterId.value = firstScene.characters.firstOrNull()?.characterId
            undoStack.clear(); redoStack.clear(); syncUndoFlags()
        }
    }

    fun openSceneInStudio(scene: SceneModel) {
        _selectedProjectId.value = scene.projectId
        _activeScene.value = scene
        _playheadMs.value = 0L
        _selectedCharacterId.value = scene.characters.firstOrNull()?.characterId
        undoStack.clear(); redoStack.clear(); syncUndoFlags()
        _currentDest.value = StudioDestination.STUDIO
    }

    fun createProject(title: String, description: String, style: StudioStyle, folder: String, coverBgId: String) {
        viewModelScope.launch {
            val proj = ProjectModel(
                id = Msa7Repository.newId("proj"),
                title = title.ifBlank { "Untitled Series" },
                description = description,
                style = style,
                folder = folder.ifBlank { "Series" },
                coverBgId = coverBgId,
                fps = settings.value.defaultFps
            )
            repo.saveProject(proj)
            val firstChar = characters.value.firstOrNull()
            val scene = SceneModel(
                id = Msa7Repository.newId("scene"),
                projectId = proj.id,
                title = "Scene 1 — Opening",
                backgroundId = coverBgId,
                durationMs = 8000L,
                fps = proj.fps,
                characters = if (firstChar != null) listOf(
                    SceneCharacterInstance(firstChar.id, x = 0.45f, y = 0.84f, scale = 0.95f)
                ) else emptyList()
            )
            repo.saveScene(scene)
            openSceneInStudio(scene)
            _toastMessage.value = "Created \"${proj.title}\""
        }
    }

    fun duplicateProject(project: ProjectModel) {
        viewModelScope.launch {
            val newProj = project.copy(
                id = Msa7Repository.newId("proj"),
                title = "${project.title} (Copy)",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            repo.saveProject(newProj)
            allScenes.value.filter { it.projectId == project.id }.forEach { s ->
                repo.saveScene(s.copy(id = Msa7Repository.newId("scene"), projectId = newProj.id))
            }
            _toastMessage.value = "Duplicated \"${project.title}\""
        }
    }

    fun renameProject(project: ProjectModel, newTitle: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            repo.saveProject(project.copy(title = newTitle.trim(), updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            repo.deleteProject(id)
            if (_selectedProjectId.value == id) {
                _selectedProjectId.value = null
                _activeScene.value = allScenes.value.firstOrNull { it.projectId != id }
            }
            _toastMessage.value = "Project deleted"
        }
    }

    fun addSceneToProject(projectId: String, title: String) {
        viewModelScope.launch {
            val existing = allScenes.value.filter { it.projectId == projectId }
            val firstChar = characters.value.firstOrNull()
            val scene = SceneModel(
                id = Msa7Repository.newId("scene"),
                projectId = projectId,
                episodeNumber = 1,
                sceneNumber = existing.size + 1,
                title = title.ifBlank { "Scene ${existing.size + 1}" },
                backgroundId = backgrounds.value.firstOrNull()?.id ?: "bg_living_room",
                durationMs = 8000L,
                fps = settings.value.defaultFps,
                characters = if (firstChar != null) listOf(
                    SceneCharacterInstance(firstChar.id, x = 0.48f, y = 0.84f, scale = 0.95f)
                ) else emptyList()
            )
            repo.saveScene(scene)
            openSceneInStudio(scene)
        }
    }

    fun updateProjectScreenplay(project: ProjectModel, text: String) {
        viewModelScope.launch {
            repo.saveProject(project.copy(screenplay = text, updatedAt = System.currentTimeMillis()))
            _toastMessage.value = "Screenplay saved"
        }
    }

    fun exportArchiveJson(project: ProjectModel): String {
        val projScenes = allScenes.value.filter { it.projectId == project.id }
        return repo.exportProjectArchive(project, projScenes, characters.value)
    }

    fun importProjectArchiveJson(rawJson: String) {
        viewModelScope.launch {
            runCatching {
                val root = JSONObject(rawJson)
                val pObj = root.optJSONObject("project") ?: throw IllegalArgumentException("Missing 'project' block")
                val newProjId = Msa7Repository.newId("proj")
                val proj = ProjectModel(
                    id = newProjId,
                    title = (pObj.optString("title", "Imported Project") + " (Imported)").take(64),
                    description = pObj.optString("description", ""),
                    folder = pObj.optString("folder", "Imported"),
                    style = runCatching { StudioStyle.valueOf(pObj.optString("style", "CARTOON_2D")) }.getOrDefault(StudioStyle.CARTOON_2D),
                    fps = pObj.optInt("fps", 24).coerceIn(12, 30),
                    aspectRatio = runCatching { AspectRatioOption.valueOf(pObj.optString("aspect", "LANDSCAPE_16_9")) }.getOrDefault(AspectRatioOption.LANDSCAPE_16_9),
                    screenplay = pObj.optString("screenplay", ""),
                    coverBgId = backgrounds.value.firstOrNull()?.id ?: "bg_living_room"
                )
                repo.saveProject(proj)
                val scenesArr = root.optJSONArray("scenes")
                var firstScene: SceneModel? = null
                if (scenesArr != null) {
                    for (i in 0 until scenesArr.length()) {
                        val sObj = scenesArr.getJSONObject(i)
                        val base = SceneModel(
                            id = Msa7Repository.newId("scene"),
                            projectId = newProjId,
                            episodeNumber = sObj.optInt("ep", 1),
                            sceneNumber = sObj.optInt("num", i + 1),
                            title = sObj.optString("title", "Scene ${i + 1}"),
                            backgroundId = sObj.optString("bg", "bg_living_room"),
                            durationMs = sObj.optLong("dur", 8000L).coerceAtLeast(1000L),
                            fps = sObj.optInt("fps", proj.fps),
                            lighting = runCatching { LightingPreset.valueOf(sObj.optString("light", "DAYLIGHT")) }.getOrDefault(LightingPreset.DAYLIGHT),
                            weatherFx = runCatching { WeatherFx.valueOf(sObj.optString("fx", "NONE")) }.getOrDefault(WeatherFx.NONE)
                        )
                        val payload = sObj.optString("payload", "")
                        val scene = if (payload.isNotBlank()) com.example.msa7.core.JsonCodec.applyScenePayload(base, payload) else base
                        repo.saveScene(scene)
                        if (firstScene == null) firstScene = scene
                    }
                }
                if (firstScene != null) openSceneInStudio(firstScene)
                _toastMessage.value = "Imported archive \"${proj.title}\""
            }.onFailure {
                Log.e(TAG, "Archive import failed", it)
                _toastMessage.value = "Invalid archive JSON: ${it.localizedMessage}"
            }
        }
    }

    // Characters
    fun saveCharacter(c: CharacterModel) {
        viewModelScope.launch {
            repo.saveCharacter(c)
            _toastMessage.value = "Saved ${c.name}"
        }
    }

    fun deleteCharacter(id: String) {
        CharacterTraitsStore.delete(getApplication(), id)
        _characterTraitsMap.value = _characterTraitsMap.value - id
        ImportedAssetStore.deleteAsset(getApplication(), id, isBackground = false)
        _charBitmaps.value = _charBitmaps.value - id
        viewModelScope.launch {
            repo.deleteCharacter(id)
            _toastMessage.value = "Character removed"
        }
    }

    fun duplicateCharacter(c: CharacterModel) {
        viewModelScope.launch {
            val copy = c.copy(
                id = Msa7Repository.newId("char"),
                name = "${c.name} Copy",
                createdAt = System.currentTimeMillis()
            )
            repo.saveCharacter(copy)
            _toastMessage.value = "Duplicated ${c.name}"
        }
    }

    fun testCharacterVoice(c: CharacterModel) {
        val sample = if (c.voiceProfileName.contains("AR", ignoreCase = true) && c.voiceProfileName.contains("Egypt", ignoreCase = true)) {
            "أهلاً يا صديقي! ده اختبار صوت الشخصية."
        } else if (c.voiceProfileName.startsWith("Arabic", ignoreCase = true)) {
            "مرحباً! هذا اختبار لصوت الشخصية داخل الاستوديو."
        } else {
            "Hi! I am ${c.name}, ready for action in 2D MSA 7."
        }
        if (!audioEngine.isTtsAvailable) {
            _toastMessage.value = "Text-to-Speech engine not ready on this device"
            return
        }
        audioEngine.speakDialogue(sample, c.voicePitch, c.voiceSpeed, c.voiceProfileName)
        _toastMessage.value = "Testing ${c.name}'s voice…"
    }

    // Reusable Cast Kits (State-Machine / Series Rig Templates)
    fun saveCharacterAsKit(c: CharacterModel, kitName: String) {
        val kit = CastKitLibrary.fromCharacter(c, kitName)
        val next = _customCastKits.value + kit
        _customCastKits.value = next
        persistCustomCastKits(next)
        _toastMessage.value = "Saved Cast Kit \"${kit.name}\""
    }

    fun deleteCustomKit(kitId: String) {
        val next = _customCastKits.value.filterNot { it.id == kitId }
        _customCastKits.value = next
        persistCustomCastKits(next)
        _toastMessage.value = "Cast Kit removed"
    }

    fun applyKitToCharacter(target: CharacterModel, kit: CharacterKit): CharacterModel {
        val updated = CastKitLibrary.applyKitToCharacter(target, kit)
        viewModelScope.launch { repo.saveCharacter(updated) }
        _toastMessage.value = "Applied \"${kit.name}\" kit to ${target.name}"
        return updated
    }

    fun spawnCharacterFromKit(kit: CharacterKit): CharacterModel {
        val spawned = CastKitLibrary.spawnCharacterFromKit(kit, characters.value.size)
        viewModelScope.launch { repo.saveCharacter(spawned) }
        _toastMessage.value = "Spawned \"${spawned.name}\" from kit"
        return spawned
    }

    // Expressions & Actions
    fun saveCustomExpression(preset: FacialExpressionPreset) {
        viewModelScope.launch {
            repo.saveCustomExpression(preset.copy(isCustom = true))
            _toastMessage.value = "Saved expression \"${preset.name}\""
        }
    }

    fun deleteCustomExpression(id: String) {
        viewModelScope.launch {
            repo.deleteCustomExpression(id)
            _toastMessage.value = "Deleted custom expression"
        }
    }

    fun toggleExpressionFavorite(id: String) {
        val cur = _favoriteExpressionIds.value
        _favoriteExpressionIds.value = if (id in cur) cur - id else cur + id
        customExpressions.value.firstOrNull { it.id == id }?.let { ex ->
            viewModelScope.launch { repo.saveCustomExpression(ex.copy(isFavorite = !ex.isFavorite)) }
        }
    }

    fun saveCustomAction(preset: ActionPreset) {
        viewModelScope.launch {
            repo.saveCustomAction(preset.copy(isCustom = true))
            _toastMessage.value = "Saved action \"${preset.name}\""
        }
    }

    fun deleteCustomAction(id: String) {
        viewModelScope.launch {
            repo.deleteCustomAction(id)
            _toastMessage.value = "Deleted custom action"
        }
    }

    fun toggleActionFavorite(id: String) {
        val cur = _favoriteActionIds.value
        _favoriteActionIds.value = if (id in cur) cur - id else cur + id
        customActions.value.firstOrNull { it.id == id }?.let { ac ->
            viewModelScope.launch { repo.saveCustomAction(ac.copy(isFavorite = !ac.isFavorite)) }
        }
    }

    fun addBackground(bg: BackgroundAsset) {
        viewModelScope.launch {
            repo.saveBackground(bg)
            _toastMessage.value = "Added background \"${bg.name}\""
        }
    }

    fun deleteBackground(id: String) {
        if (id == "bg_green_screen" || id == "bg_blue_screen") {
            _toastMessage.value = "Built-in chroma screens cannot be removed"
            return
        }
        viewModelScope.launch {
            repo.deleteBackground(id)
            _toastMessage.value = "Removed background"
        }
    }

    // Scene Mutation with Full Descriptive Undo / Redo + Autosave
    fun mutateScene(pushUndo: Boolean = true, label: String = "Edit", transform: (SceneModel) -> SceneModel) {
        val cur = _activeScene.value ?: return
        if (pushUndo) {
            undoStack.addLast(label to cur)
            if (undoStack.size > 40) undoStack.removeFirst()
            redoStack.clear()
        }
        val next = transform(cur).copy(updatedAt = System.currentTimeMillis())
        _activeScene.value = next
        syncUndoFlags()
        if (settings.value.autosaveEnabled) {
            viewModelScope.launch { repo.saveScene(next) }
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val cur = _activeScene.value ?: return
        val (lbl, prev) = undoStack.removeLast()
        redoStack.addLast(lbl to cur)
        _activeScene.value = prev
        syncUndoFlags()
        viewModelScope.launch { repo.saveScene(prev) }
        _toastMessage.value = "Undid: $lbl"
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val cur = _activeScene.value ?: return
        val (lbl, next) = redoStack.removeLast()
        undoStack.addLast(lbl to cur)
        _activeScene.value = next
        syncUndoFlags()
        viewModelScope.launch { repo.saveScene(next) }
        _toastMessage.value = "Redid: $lbl"
    }

    private fun syncUndoFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
        _undoLabel.value = undoStack.lastOrNull()?.first
        _redoLabel.value = redoStack.lastOrNull()?.first
    }

    // Pro NLE Clip Editing
    fun selectClip(clipId: String?) { _selectedClipId.value = clipId }

    fun updateClip(clipId: String, transform: (CharacterTimelineClip) -> CharacterTimelineClip) {
        mutateScene(label = "Edit Clip") { s ->
            s.copy(clips = s.clips.map { if (it.id == clipId) transform(it) else it }.sortedBy { it.startMs })
        }
    }

    fun trimClip(clipId: String, newStartMs: Long, newEndMs: Long) {
        mutateScene(label = "Trim Clip") { s ->
            s.copy(clips = s.clips.map { c ->
                if (c.id == clipId) {
                    val st = newStartMs.coerceIn(0L, s.durationMs - 250L)
                    val en = newEndMs.coerceIn(st + 250L, s.durationMs)
                    c.copy(startMs = st, endMs = en)
                } else c
            }.sortedBy { it.startMs })
        }
    }

    fun shiftClip(clipId: String, deltaMs: Long) {
        mutateScene(label = "Move Clip") { s ->
            s.copy(clips = s.clips.map { c ->
                if (c.id == clipId) {
                    val dur = (c.endMs - c.startMs).coerceAtLeast(250L)
                    val st = (c.startMs + deltaMs).coerceIn(0L, (s.durationMs - dur).coerceAtLeast(0L))
                    c.copy(startMs = st, endMs = st + dur)
                } else c
            }.sortedBy { it.startMs })
        }
    }

    fun splitClipAtPlayhead(clipId: String) {
        val cut = _playheadMs.value
        var didSplit = false
        mutateScene(label = "Split Clip") { s ->
            val target = s.clips.firstOrNull { it.id == clipId } ?: return@mutateScene s
            if (cut <= target.startMs + 200L || cut >= target.endMs - 200L) return@mutateScene s
            val frac = (cut - target.startMs).toFloat() / (target.endMs - target.startMs).coerceAtLeast(1L)
            val midX = target.startX + (target.endX - target.startX) * frac
            val left = target.copy(endMs = cut, endX = midX)
            val right = target.copy(id = Msa7Repository.newId("clip"), startMs = cut, startX = midX)
            didSplit = true
            _selectedClipId.value = right.id
            s.copy(clips = (s.clips.filterNot { it.id == clipId } + listOf(left, right)).sortedBy { it.startMs })
        }
        _toastMessage.value = if (didSplit) "Split clip at ${"%.1f".format(cut / 1000f)}s" else "Move playhead inside the clip to split"
    }

    fun duplicateClip(clipId: String) {
        mutateScene(label = "Duplicate Clip") { s ->
            val target = s.clips.firstOrNull { it.id == clipId } ?: return@mutateScene s
            val dur = (target.endMs - target.startMs).coerceAtLeast(400L)
            val newStart = target.endMs.coerceAtMost((s.durationMs - dur).coerceAtLeast(0L))
            val dup = target.copy(
                id = Msa7Repository.newId("clip"),
                startMs = newStart,
                endMs = (newStart + dur).coerceAtMost(s.durationMs + dur),
                startX = target.endX
            )
            val nextDur = maxOf(s.durationMs, dup.endMs)
            _selectedClipId.value = dup.id
            s.copy(durationMs = nextDur, clips = (s.clips + dup).sortedBy { it.startMs })
        }
        _toastMessage.value = "Clip duplicated"
    }

    fun deleteClip(clipId: String) {
        mutateScene(label = "Delete Clip") { s ->
            s.copy(clips = s.clips.filterNot { it.id == clipId })
        }
        if (_selectedClipId.value == clipId) _selectedClipId.value = null
        _toastMessage.value = "Clip deleted"
    }

    // Camera Keyframes
    fun addCameraKeyframeAtPlayhead(
        shotLabel: String,
        zoom: Float,
        panX: Float,
        panY: Float,
        shake: Float = 0f,
        easing: EasingCurve = EasingCurve.EASE_IN_OUT
    ) {
        val t = _playheadMs.value
        mutateScene(label = "Add Camera Key") { s ->
            val filtered = s.cameraKeyframes.filterNot { kotlin.math.abs(it.timeMs - t) < 120L }
            val kf = CameraKeyframe(
                timeMs = t,
                state = CameraState(zoom = zoom, panX = panX, panY = panY, shotLabel = shotLabel, shakeIntensity = shake),
                easing = easing
            )
            s.copy(cameraKeyframes = (filtered + kf).sortedBy { it.timeMs })
        }
        _toastMessage.value = "Camera keyframe \"$shotLabel\" at ${"%.1f".format(t / 1000f)}s"
    }

    fun deleteCameraKeyframe(id: String) {
        mutateScene(label = "Delete Camera Key") { s ->
            s.copy(cameraKeyframes = s.cameraKeyframes.filterNot { it.id == id })
        }
    }

    fun updateCameraKeyframe(id: String, transform: (CameraKeyframe) -> CameraKeyframe) {
        mutateScene(pushUndo = false, label = "Edit Camera Key") { s ->
            s.copy(cameraKeyframes = s.cameraKeyframes.map { if (it.id == id) transform(it) else it }.sortedBy { it.timeMs })
        }
    }

    fun duplicateCameraKeyframe(id: String) {
        mutateScene(label = "Duplicate Camera Key") { s ->
            val src = s.cameraKeyframes.firstOrNull { it.id == id } ?: return@mutateScene s
            val newTime = (src.timeMs + 600L).coerceAtMost(s.durationMs)
            val dup = src.copy(id = Msa7Repository.newId("cam"), timeMs = newTime)
            s.copy(cameraKeyframes = (s.cameraKeyframes + dup).sortedBy { it.timeMs })
        }
        _toastMessage.value = "Camera keyframe duplicated"
    }

    fun applyAutoCutCamera() {
        val cur = _activeScene.value ?: return
        val generated = AutoCameraEngine.generateSmartCameraKeyframes(cur)
        mutateScene(label = "Auto-Cut Camera") { s ->
            s.copy(cameraKeyframes = generated)
        }
        _toastMessage.value = "Generated ${generated.size} smart camera keyframes!"
    }

    // Track Mute / Lock / Hide Toggles
    fun toggleTrackMute(trackKey: String) {
        mutateScene(pushUndo = false, label = "Mute Track") { s ->
            val next = if (trackKey in s.mutedTracks) s.mutedTracks - trackKey else s.mutedTracks + trackKey
            s.copy(mutedTracks = next)
        }
    }

    fun toggleTrackLock(trackKey: String) {
        mutateScene(pushUndo = false, label = "Lock Track") { s ->
            val next = if (trackKey in s.lockedTracks) s.lockedTracks - trackKey else s.lockedTracks + trackKey
            s.copy(lockedTracks = next)
        }
    }

    fun toggleTrackHidden(trackKey: String) {
        mutateScene(pushUndo = false, label = "Hide Track") { s ->
            val next = if (trackKey in s.hiddenTracks) s.hiddenTracks - trackKey else s.hiddenTracks + trackKey
            s.copy(hiddenTracks = next)
        }
    }

    // Dialogue CRUD (auto-timed via LipSyncEngine)
    fun addDialogueLine(charId: String, text: String, emotionTag: String = "neutral") {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val dur = LipSyncEngine.estimateDurationMs(clean)
        val start = _playheadMs.value
        mutateScene(label = "Add Dialogue") { s ->
            val dl = DialogueLine(
                id = Msa7Repository.newId("dlg"),
                characterId = charId,
                text = clean,
                startMs = start,
                durationMs = dur,
                emotionTag = emotionTag
            )
            val nextDur = maxOf(s.durationMs, start + dur + 300L)
            s.copy(durationMs = nextDur, dialogue = (s.dialogue + dl).sortedBy { it.startMs })
        }
        _toastMessage.value = "Dialogue line added (${"%.1f".format(dur / 1000f)}s lip-sync)"
    }

    fun updateDialogueLine(id: String, newText: String, newStartMs: Long, newCharId: String) {
        val clean = newText.trim()
        val dur = LipSyncEngine.estimateDurationMs(clean)
        mutateScene(label = "Edit Dialogue") { s ->
            s.copy(dialogue = s.dialogue.map { d ->
                if (d.id == id) d.copy(characterId = newCharId, text = clean, startMs = newStartMs.coerceAtLeast(0L), durationMs = dur) else d
            }.sortedBy { it.startMs })
        }
    }

    fun updateDialogueLineTransform(id: String, transform: (DialogueLine) -> DialogueLine) {
        mutateScene(pushUndo = false, label = "Edit Dialogue") { s ->
            s.copy(dialogue = s.dialogue.map { if (it.id == id) transform(it) else it }.sortedBy { it.startMs })
        }
    }

    fun duplicateDialogueLine(id: String) {
        mutateScene(label = "Duplicate Dialogue") { s ->
            val src = s.dialogue.firstOrNull { it.id == id } ?: return@mutateScene s
            val newStart = (src.startMs + src.durationMs + 200L)
            val dup = src.copy(id = Msa7Repository.newId("dlg"), startMs = newStart)
            val nextDur = maxOf(s.durationMs, newStart + dup.durationMs + 200L)
            s.copy(durationMs = nextDur, dialogue = (s.dialogue + dup).sortedBy { it.startMs })
        }
        _toastMessage.value = "Dialogue line duplicated"
    }

    fun deleteDialogueLine(id: String) {
        mutateScene(label = "Delete Dialogue") { s ->
            s.copy(dialogue = s.dialogue.filterNot { it.id == id })
        }
    }

    // Prop CRUD
    fun updateProp(propId: String, pushUndo: Boolean = true, transform: (SceneProp) -> SceneProp) {
        mutateScene(pushUndo = pushUndo, label = "Edit Prop") { s ->
            s.copy(props = s.props.map { if (it.id == propId) transform(it) else it })
        }
    }

    fun deleteProp(propId: String) {
        mutateScene(label = "Delete Prop") { s ->
            s.copy(props = s.props.filterNot { it.id == propId })
        }
    }

    fun attachPropToChar(propId: String, charId: String?, hand: String?) {
        updateProp(propId) { it.copy(attachedCharacterId = charId, attachedHand = hand) }
    }

    // Save current manual IK/FK pose as a reusable custom ActionPreset
    fun captureManualPoseAsCustomAction(name: String) {
        val inst = _activeScene.value?.characters?.firstOrNull { it.characterId == _selectedCharacterId.value } ?: return
        val pose = inst.manualPoseOverride ?: return
        val preset = ActionPreset(
            id = Msa7Repository.newId("act_custom"),
            name = name.ifBlank { "Custom Pose ${System.currentTimeMillis() % 100}" },
            category = ActionCategory.GESTURES,
            motionKind = ActionMotionKind.CUSTOM_KEYFRAME,
            basePose = pose,
            targetPose = pose,
            looping = false,
            isCustom = true
        )
        saveCustomAction(preset)
        _toastMessage.value = "Saved pose as \"${preset.name}\""
    }

    // Automated Continuity / QA Checker Fixes
    fun applyContinuityFix(issue: ContinuityIssue) {
        mutateScene(label = issue.autoFixLabel, transform = issue.fix)
        _toastMessage.value = "Applied fix: ${issue.autoFixLabel}"
    }

    fun fixAllContinuityIssues() {
        val cur = _activeScene.value ?: return
        val issues = ContinuityChecker.analyze(cur)
        if (issues.isEmpty()) return
        mutateScene(label = "Fix All QA") { s ->
            var next = s
            ContinuityChecker.analyze(next).forEach { i -> next = i.fix(next) }
            next
        }
        _toastMessage.value = "Resolved continuity warnings"
    }

    // Offline Deterministic Script-to-Timeline Assembler (ZERO internet needed!)
    fun assembleSceneFromScript(scriptText: String) {
        if (scriptText.isBlank()) return
        mutateScene(label = "Assemble Script") { s ->
            ScriptToSceneEngine.assembleScene(scriptText, s, characters.value, backgrounds.value)
        }
        _playheadMs.value = 0L
        _toastMessage.value = "Script assembled to timeline with auto camera cuts!"
    }

    fun assembleScriptIntoProjectScene(projectId: String, title: String, scriptText: String) {
        if (scriptText.isBlank()) return
        viewModelScope.launch {
            val existing = allScenes.value.filter { it.projectId == projectId }
            val base = SceneModel(
                id = Msa7Repository.newId("scene"),
                projectId = projectId,
                episodeNumber = 1,
                sceneNumber = existing.size + 1,
                title = title.ifBlank { "Script Scene ${existing.size + 1}" },
                backgroundId = backgrounds.value.firstOrNull()?.id ?: "bg_living_room",
                fps = settings.value.defaultFps
            )
            val assembled = ScriptToSceneEngine.assembleScene(scriptText, base, characters.value, backgrounds.value)
            repo.saveScene(assembled)
            openSceneInStudio(assembled)
            _toastMessage.value = "Created & opened assembled scene!"
        }
    }

    // Multi-scene Transition & Reordering for Export
    fun setSceneTransition(sceneId: String, transition: SceneTransition) {
        viewModelScope.launch {
            val target = allScenes.value.firstOrNull { it.id == sceneId } ?: return@launch
            val updated = target.copy(transition = transition, updatedAt = System.currentTimeMillis())
            repo.saveScene(updated)
            if (_activeScene.value?.id == sceneId) _activeScene.value = updated
        }
    }

    fun moveSceneOrder(projectId: String, sceneId: String, moveUp: Boolean) {
        viewModelScope.launch {
            val ordered = allScenes.value.filter { it.projectId == projectId }.sortedBy { it.sceneNumber }.toMutableList()
            val idx = ordered.indexOfFirst { it.id == sceneId }
            val targetIdx = if (moveUp) idx - 1 else idx + 1
            if (idx !in ordered.indices || targetIdx !in ordered.indices) return@launch
            val item = ordered.removeAt(idx)
            ordered.add(targetIdx, item)
            ordered.forEachIndexed { i, sc ->
                val updated = sc.copy(sceneNumber = i + 1)
                repo.saveScene(updated)
                if (_activeScene.value?.id == updated.id) _activeScene.value = updated
            }
        }
    }

    fun saveActiveSceneNow() {
        val cur = _activeScene.value ?: return
        viewModelScope.launch {
            repo.saveScene(cur)
            _toastMessage.value = "Scene saved locally"
        }
    }

    fun selectCharacterOnStage(characterId: String?) {
        _selectedCharacterId.value = characterId
    }

    fun setActiveCelIndex(index: Int) {
        val max = (_activeScene.value?.celFrames?.lastIndex ?: 0).coerceAtLeast(0)
        _activeCelIndex.value = index.coerceIn(0, max)
    }

    fun addCelFrame(duplicateCurrent: Boolean = false) {
        mutateScene { s ->
            val frames = s.celFrames.toMutableList()
            val newIdx = frames.size
            val newFrame = if (duplicateCurrent && frames.isNotEmpty()) {
                val src = frames[_activeCelIndex.value.coerceIn(0, frames.lastIndex)]
                src.copy(index = newIdx)
            } else {
                CelFrame(index = newIdx)
            }
            frames.add(newFrame)
            _activeCelIndex.value = newIdx
            s.copy(celFrames = frames)
        }
    }

    fun deleteCurrentCelFrame() {
        mutateScene { s ->
            if (s.celFrames.size <= 1) return@mutateScene s
            val idx = _activeCelIndex.value.coerceIn(0, s.celFrames.lastIndex)
            val updated = s.celFrames.toMutableList().apply { removeAt(idx) }
                .mapIndexed { i, f -> f.copy(index = i) }
            _activeCelIndex.value = (idx - 1).coerceAtLeast(0)
            s.copy(celFrames = updated)
        }
    }

    fun duplicateCelFrameAt(index: Int) {
        mutateScene(label = "Duplicate Cel") { s ->
            if (s.celFrames.isEmpty()) return@mutateScene s
            val srcIdx = index.coerceIn(0, s.celFrames.lastIndex)
            val frames = s.celFrames.toMutableList()
            val copy = frames[srcIdx].copy(index = srcIdx + 1)
            frames.add(srcIdx + 1, copy)
            val reindexed = frames.mapIndexed { i, f -> f.copy(index = i) }
            _activeCelIndex.value = srcIdx + 1
            s.copy(celFrames = reindexed)
        }
        _toastMessage.value = "Cel frame duplicated"
    }

    fun deleteCelFrameAt(index: Int) {
        mutateScene(label = "Delete Cel") { s ->
            if (s.celFrames.size <= 1 || index !in s.celFrames.indices) return@mutateScene s
            val updated = s.celFrames.toMutableList().apply { removeAt(index) }
                .mapIndexed { i, f -> f.copy(index = i) }
            _activeCelIndex.value = (index - 1).coerceAtLeast(0)
            s.copy(celFrames = updated)
        }
    }

    fun updateCelExposureAt(index: Int, delta: Int) {
        mutateScene(label = "Cel Exposure") { s ->
            if (index !in s.celFrames.indices) return@mutateScene s
            val frame = s.celFrames[index]
            val nextExp = (frame.exposure + delta).coerceIn(1, 12)
            val newFrames = s.celFrames.toMutableList().apply { set(index, frame.copy(exposure = nextExp)) }
            s.copy(celFrames = newFrames)
        }
    }

    fun addStrokeToActiveCel(layerIdx: Int, stroke: DrawingStroke) {
        mutateScene { s ->
            val cIdx = _activeCelIndex.value.coerceIn(0, s.celFrames.lastIndex)
            val frame = s.celFrames[cIdx]
            val lIdx = layerIdx.coerceIn(0, frame.layers.lastIndex)
            val layer = frame.layers[lIdx]
            if (layer.locked) return@mutateScene s
            val updatedStrokes = if (stroke.tool == com.example.msa7.core.DrawingTool.ERASER) {
                val radius = (stroke.strokeWidth * 0.004f).coerceIn(0.02f, 0.08f)
                val rSq = radius * radius
                layer.strokes.filterNot { existing ->
                    existing.points.any { ep ->
                        stroke.points.any { p ->
                            val dx = ep.x - p.x
                            val dy = ep.y - p.y
                            dx * dx + dy * dy <= rSq
                        }
                    }
                }
            } else {
                layer.strokes + stroke
            }
            val newLayer = layer.copy(strokes = updatedStrokes)
            val newLayers = frame.layers.toMutableList().apply { set(lIdx, newLayer) }
            val newFrames = s.celFrames.toMutableList().apply { set(cIdx, frame.copy(layers = newLayers)) }
            s.copy(celFrames = newFrames)
        }
    }

    fun popLastStroke(layerIdx: Int) {
        mutateScene { s ->
            val cIdx = _activeCelIndex.value.coerceIn(0, s.celFrames.lastIndex)
            val frame = s.celFrames[cIdx]
            val lIdx = layerIdx.coerceIn(0, frame.layers.lastIndex)
            val layer = frame.layers[lIdx]
            if (layer.strokes.isEmpty()) return@mutateScene s
            val newLayer = layer.copy(strokes = layer.strokes.dropLast(1))
            val newLayers = frame.layers.toMutableList().apply { set(lIdx, newLayer) }
            val newFrames = s.celFrames.toMutableList().apply { set(cIdx, frame.copy(layers = newLayers)) }
            s.copy(celFrames = newFrames)
        }
    }

    fun clearActiveCelLayer(layerIdx: Int) {
        mutateScene { s ->
            val cIdx = _activeCelIndex.value.coerceIn(0, s.celFrames.lastIndex)
            val frame = s.celFrames[cIdx]
            val lIdx = layerIdx.coerceIn(0, frame.layers.lastIndex)
            val newLayer = frame.layers[lIdx].copy(strokes = emptyList())
            val newLayers = frame.layers.toMutableList().apply { set(lIdx, newLayer) }
            val newFrames = s.celFrames.toMutableList().apply { set(cIdx, frame.copy(layers = newLayers)) }
            s.copy(celFrames = newFrames)
        }
    }

    fun addCelLayer(name: String) {
        mutateScene { s ->
            val cIdx = _activeCelIndex.value.coerceIn(0, s.celFrames.lastIndex)
            val frame = s.celFrames[cIdx]
            val newLayers = frame.layers + DrawingLayer(name = name)
            val newFrames = s.celFrames.toMutableList().apply { set(cIdx, frame.copy(layers = newLayers)) }
            s.copy(celFrames = newFrames)
        }
    }

    fun toggleCelLayerVisibility(layerIdx: Int) {
        mutateScene { s ->
            val cIdx = _activeCelIndex.value.coerceIn(0, s.celFrames.lastIndex)
            val frame = s.celFrames[cIdx]
            if (layerIdx !in frame.layers.indices) return@mutateScene s
            val l = frame.layers[layerIdx]
            val newLayers = frame.layers.toMutableList().apply { set(layerIdx, l.copy(visible = !l.visible)) }
            val newFrames = s.celFrames.toMutableList().apply { set(cIdx, frame.copy(layers = newLayers)) }
            s.copy(celFrames = newFrames)
        }
    }

    fun updateCelExposure(delta: Int) {
        mutateScene(label = "Cel Exposure") { s ->
            val cIdx = _activeCelIndex.value.coerceIn(0, s.celFrames.lastIndex)
            val frame = s.celFrames[cIdx]
            val nextExp = (frame.exposure + delta).coerceIn(1, 12)
            val newFrames = s.celFrames.toMutableList().apply { set(cIdx, frame.copy(exposure = nextExp)) }
            s.copy(celFrames = newFrames)
        }
    }

    fun updateCelLayerOpacity(layerIdx: Int, opacity: Float) {
        mutateScene(pushUndo = false) { s ->
            val cIdx = _activeCelIndex.value.coerceIn(0, s.celFrames.lastIndex)
            val frame = s.celFrames[cIdx]
            if (layerIdx !in frame.layers.indices) return@mutateScene s
            val l = frame.layers[layerIdx]
            val newLayers = frame.layers.toMutableList().apply { set(layerIdx, l.copy(opacity = opacity.coerceIn(0.05f, 1f))) }
            val newFrames = s.celFrames.toMutableList().apply { set(cIdx, frame.copy(layers = newLayers)) }
            s.copy(celFrames = newFrames)
        }
    }

    fun deleteCelLayer(layerIdx: Int) {
        mutateScene(label = "Delete Layer") { s ->
            val cIdx = _activeCelIndex.value.coerceIn(0, s.celFrames.lastIndex)
            val frame = s.celFrames[cIdx]
            if (frame.layers.size <= 1 || layerIdx !in frame.layers.indices) return@mutateScene s
            val newLayers = frame.layers.toMutableList().apply { removeAt(layerIdx) }
            val newFrames = s.celFrames.toMutableList().apply { set(cIdx, frame.copy(layers = newLayers)) }
            s.copy(celFrames = newFrames)
        }
    }

    // Scene helpers
    fun addCharacterToStage(charId: String) {
        mutateScene { s ->
            if (s.characters.any { it.characterId == charId }) return@mutateScene s
            val xPos = (0.25f + (s.characters.size * 0.22f)).coerceIn(0.18f, 0.85f)
            val next = s.characters + SceneCharacterInstance(
                characterId = charId, x = xPos, y = 0.84f, scale = 0.95f,
                facingRight = s.characters.isEmpty(), zOrder = s.characters.size + 1
            )
            _selectedCharacterId.value = charId
            s.copy(characters = next)
        }
    }

    fun removeCharacterFromStage(charId: String) {
        mutateScene(label = "Remove Character") { s ->
            val next = s.characters.filterNot { it.characterId == charId }
            if (_selectedCharacterId.value == charId) {
                _selectedCharacterId.value = next.firstOrNull()?.characterId
            }
            s.copy(characters = next)
        }
    }

    fun reorderCharacterZ(charId: String, delta: Int) {
        mutateScene(label = "Reorder Layer") { s ->
            s.copy(characters = s.characters.map {
                if (it.characterId == charId) it.copy(zOrder = (it.zOrder + delta).coerceIn(0, 20)) else it
            })
        }
    }

    fun addPropToStage(kind: PropKind, attachToCharId: String? = null) {
        mutateScene { s ->
            val p = SceneProp(
                kind = kind,
                x = 0.5f,
                y = if (kind == PropKind.SOFA || kind == PropKind.CHAIR) 0.78f else 0.72f,
                attachedCharacterId = attachToCharId,
                attachedHand = if (attachToCharId != null) "R" else null,
                colorHex = when (kind) {
                    PropKind.SOFA -> 0xFF0F766E
                    PropKind.BAG -> 0xFF92400E
                    PropKind.BALL -> 0xFFEA580C
                    else -> 0xFF475569
                }
            )
            s.copy(props = s.props + p)
        }
    }

    fun addTimelineKeyframeClip(actionId: String, expressionId: String, durMs: Long = 2400L) {
        val charId = _selectedCharacterId.value ?: _activeScene.value?.characters?.firstOrNull()?.characterId ?: return
        mutateScene { s ->
            val start = _playheadMs.value.coerceIn(0L, (s.durationMs - 500L).coerceAtLeast(0L))
            val end = (start + durMs).coerceAtMost(s.durationMs)
            val inst = s.characters.firstOrNull { it.characterId == charId }
            val action = ActionLibrary.findById(actionId, customActions.value)
            val startX = inst?.x ?: 0.5f
            val dir = if (inst?.facingRight == false) -1f else 1f
            val endX = (startX + action.travelSpeedX * (durMs / 1000f) * dir).coerceIn(0.12f, 0.88f)
            val clip = CharacterTimelineClip(
                characterId = charId,
                actionId = actionId,
                expressionId = expressionId,
                startMs = start,
                endMs = end,
                startX = startX,
                endX = endX,
                facingRight = inst?.facingRight ?: true
            )
            s.copy(clips = s.clips + clip)
        }
        _toastMessage.value = "Keyframe clip added"
    }

    fun applyTwoCharacterInteraction(interactionLabel: String, actionA: String, actionB: String, exprId: String) {
        mutateScene { s ->
            if (s.characters.size < 2) return@mutateScene s
            val a = s.characters[0]
            val b = s.characters[1]
            val start = _playheadMs.value.coerceIn(0L, (s.durationMs - 1500L).coerceAtLeast(0L))
            val end = (start + 2200L).coerceAtMost(s.durationMs)
            val updatedChars = s.characters.mapIndexed { idx, ch ->
                when (idx) {
                    0 -> ch.copy(x = 0.36f, facingRight = true, activeActionId = actionA, activeExpressionId = exprId)
                    1 -> ch.copy(x = 0.64f, facingRight = false, activeActionId = actionB, activeExpressionId = exprId)
                    else -> ch
                }
            }
            val newClips = listOf(
                CharacterTimelineClip(characterId = a.characterId, actionId = actionA, expressionId = exprId, startMs = start, endMs = end, startX = 0.36f, endX = 0.38f, facingRight = true),
                CharacterTimelineClip(characterId = b.characterId, actionId = actionB, expressionId = exprId, startMs = start, endMs = end, startX = 0.64f, endX = 0.62f, facingRight = false)
            )
            s.copy(characters = updatedChars, clips = s.clips + newClips)
        }
        _toastMessage.value = "Interaction \"$interactionLabel\" applied"
    }

    // Playback Loop (with real synchronized AudioClips + TTS Dialogue!)
    fun togglePreviewTts(enabled: Boolean) {
        _previewTtsEnabled.value = enabled
        if (!enabled) audioEngine.stopTts()
    }

    fun togglePlayback() {
        if (_isPlaying.value) pausePlayback() else startPlayback()
    }

    fun startPlayback() {
        if (playbackJob?.isActive == true) return
        audioEngine.stopAllPreviewAudio()
        triggeredAudioIds.clear()
        triggeredDialogueIds.clear()
        _isPlaying.value = true

        val initialPos = _playheadMs.value
        val initialScene = _activeScene.value
        if (initialScene != null && initialPos > 0L) {
            triggerAudioAtPlayhead(initialScene, initialPos, allowMidClipSeek = true)
        }

        playbackJob = viewModelScope.launch {
            var last = System.currentTimeMillis()
            while (_isPlaying.value) {
                val now = System.currentTimeMillis()
                val dt = (now - last).coerceIn(1L, 80L)
                last = now
                val scene = _activeScene.value
                val dur = scene?.durationMs?.coerceAtLeast(1000L) ?: 8000L
                val next = _playheadMs.value + dt
                if (next >= dur) {
                    _playheadMs.value = 0L
                    triggeredAudioIds.clear()
                    triggeredDialogueIds.clear()
                    audioEngine.stopAllPreviewAudio()
                } else {
                    _playheadMs.value = next
                    if (scene != null) {
                        triggerAudioAtPlayhead(scene, next, allowMidClipSeek = false)
                    }
                }
                delay(16L)
            }
        }
    }

    private fun triggerAudioAtPlayhead(scene: SceneModel, posMs: Long, allowMidClipSeek: Boolean) {
        // Compute live music ducking state when auto-ducking is enabled
        val voiceActiveNow = scene.autoDuckMusic && (
            ("DLG" !in scene.mutedTracks && scene.dialogue.any { it.text.isNotBlank() && "CHAR:${it.characterId}" !in scene.mutedTracks && posMs in it.startMs..(it.startMs + it.durationMs) }) ||
                ("VO" !in scene.mutedTracks && scene.audioClips.any { it.kind == AudioTrackKind.VOICE && posMs in it.startMs..(it.startMs + it.durationMs) })
            )

        // 1) Play recorded/imported audio clips, procedural SFX, and music beds (respecting mutedTracks!)
        scene.audioClips.forEach { clip ->
            val trackKey = when (clip.kind) {
                AudioTrackKind.VOICE -> "VO"
                AudioTrackKind.SFX -> "SFX"
                AudioTrackKind.MUSIC -> "MUS"
            }
            val isMuted = trackKey in scene.mutedTracks ||
                (clip.characterId != null && "CHAR:${clip.characterId}" in scene.mutedTracks)
            val end = clip.startMs + clip.durationMs
            val inRange = posMs in clip.startMs..end
            val targetVol = when {
                isMuted -> 0f
                clip.kind == AudioTrackKind.MUSIC && voiceActiveNow -> (clip.volume * 0.26f).coerceIn(0f, 1f)
                else -> clip.volume.coerceIn(0f, 1f)
            }
            if (inRange && clip.id in triggeredAudioIds) {
                audioEngine.setPreviewClipVolume(clip.id, targetVol)
            }
            if (!isMuted && inRange && clip.id !in triggeredAudioIds) {
                val shouldStart = allowMidClipSeek || (posMs - clip.startMs) < 160L
                if (shouldStart && clip.filePath.isNotBlank() && File(clip.filePath).exists()) {
                    triggeredAudioIds.add(clip.id)
                    audioEngine.playPreviewClip(
                        clipId = clip.id,
                        filePath = clip.filePath,
                        seekOffsetMs = (posMs - clip.startMs).coerceAtLeast(0L),
                        volume = targetVol
                    )
                }
            }
        }

        // 2) Play TTS dialogue lines (if enabled, unmuted, & no recorded/imported VOICE clip covers that character here)
        if (_previewTtsEnabled.value && audioEngine.isTtsAvailable && "DLG" !in scene.mutedTracks) {
            scene.dialogue.forEach { dl ->
                if ("CHAR:${dl.characterId}" in scene.mutedTracks) return@forEach
                val end = dl.startMs + dl.durationMs
                val inRange = posMs in dl.startMs..end
                if (inRange && dl.id !in triggeredDialogueIds) {
                    val shouldSpeak = allowMidClipSeek || (posMs - dl.startMs) < 180L
                    val hasRecorded = scene.audioClips.any { c ->
                        c.kind == AudioTrackKind.VOICE &&
                            c.characterId == dl.characterId &&
                            abs(c.startMs - dl.startMs) <= 450L &&
                            File(c.filePath).exists()
                    }
                    if (shouldSpeak && !hasRecorded && dl.text.isNotBlank()) {
                        triggeredDialogueIds.add(dl.id)
                        val ch = characters.value.firstOrNull { it.id == dl.characterId }
                        audioEngine.speakDialogue(
                            text = dl.text,
                            pitch = ch?.voicePitch ?: 1.0f,
                            speed = ch?.voiceSpeed ?: 1.0f,
                            profileHint = ch?.voiceProfileName ?: ""
                        )
                    }
                }
            }
        }
    }

    fun pausePlayback() {
        _isPlaying.value = false
        playbackJob?.cancel()
        playbackJob = null
        audioEngine.stopAllPreviewAudio()
    }

    fun seekTo(ms: Long) {
        val dur = _activeScene.value?.durationMs ?: 8000L
        _playheadMs.value = ms.coerceIn(0L, dur)
        triggeredAudioIds.clear()
        triggeredDialogueIds.clear()
        if (!_isPlaying.value) {
            audioEngine.stopAllPreviewAudio()
        }
    }

    // Audio Studio
    fun startVoiceRecording() {
        audioEngine.stopAllPreviewAudio()
        runCatching {
            audioEngine.startRecording("Voice Take")
            _isRecordingAudio.value = true
            recordingSampleJob = viewModelScope.launch {
                audioEngine.sampleLoop { amp -> _recordingLevel.value = amp }
            }
        }.onFailure {
            Log.e(TAG, "Failed to start voice recording", it)
            _toastMessage.value = "Mic recording error: ${it.localizedMessage}"
        }
    }

    fun stopVoiceRecording(characterId: String?) {
        recordingSampleJob?.cancel()
        _isRecordingAudio.value = false
        _recordingLevel.value = 0f
        val clip = audioEngine.stopRecording(characterId, "Voice ${System.currentTimeMillis() % 1000}") ?: return
        mutateScene(label = "Record Voice") { s ->
            val nextDur = maxOf(s.durationMs, _playheadMs.value + clip.durationMs + 200L)
            s.copy(durationMs = nextDur, audioClips = s.audioClips + clip.copy(startMs = _playheadMs.value))
        }
        _toastMessage.value = "Voice recorded & lip-sync visemes mapped"
    }

    fun importVoiceClip(uri: Uri, characterId: String?) {
        viewModelScope.launch {
            _toastMessage.value = "Importing voice & extracting waveform…"
            val clip = audioEngine.importAudioFromUri(uri, characterId, _playheadMs.value)
            if (clip != null) {
                mutateScene(label = "Import Voice") { s ->
                    val nextDur = maxOf(s.durationMs, clip.startMs + clip.durationMs + 300L)
                    s.copy(durationMs = nextDur, audioClips = s.audioClips + clip)
                }
                _toastMessage.value = "Imported \"${clip.label}\" (${"%.1f".format(clip.durationMs / 1000f)}s)"
            } else {
                _toastMessage.value = "Could not import selected audio file"
            }
        }
    }

    fun previewDialogueTts(line: DialogueLine) {
        if (!audioEngine.isTtsAvailable) {
            _toastMessage.value = "Text-to-Speech not available on this device"
            return
        }
        val ch = characters.value.firstOrNull { it.id == line.characterId }
        audioEngine.speakDialogue(
            text = line.text,
            pitch = ch?.voicePitch ?: 1.0f,
            speed = ch?.voiceSpeed ?: 1.0f,
            profileHint = ch?.voiceProfileName ?: ""
        )
    }

    fun bakeDialogueToAudioClip(line: DialogueLine) {
        viewModelScope.launch {
            val ch = characters.value.firstOrNull { it.id == line.characterId }
            _toastMessage.value = "Baking TTS voice clip…"
            val clip = audioEngine.bakeTtsToClip(
                text = line.text,
                characterId = line.characterId,
                label = "${ch?.name ?: "Voice"}: ${line.text.take(14)}",
                startMs = line.startMs,
                pitch = ch?.voicePitch ?: 1.0f,
                speed = ch?.voiceSpeed ?: 1.0f,
                profileHint = ch?.voiceProfileName ?: ""
            )
            if (clip != null) {
                mutateScene(label = "Bake TTS Clip") { s ->
                    val nextDur = maxOf(s.durationMs, clip.startMs + clip.durationMs + 250L)
                    s.copy(durationMs = nextDur, audioClips = s.audioClips + clip)
                }
                _toastMessage.value = "TTS baked to editable audio track!"
            } else {
                _toastMessage.value = "TTS synthesis failed — check device TTS voices"
            }
        }
    }

    fun deleteAudioClip(clipId: String) {
        mutateScene(label = "Delete Audio") { s ->
            s.copy(audioClips = s.audioClips.filterNot { it.id == clipId })
        }
        _toastMessage.value = "Audio clip deleted"
    }

    fun duplicateAudioClip(clipId: String) {
        mutateScene(label = "Duplicate Audio") { s ->
            val src = s.audioClips.firstOrNull { it.id == clipId } ?: return@mutateScene s
            val newStart = src.startMs + src.durationMs + 150L
            val dup = src.copy(id = Msa7Repository.newId("aud"), startMs = newStart)
            val nextDur = maxOf(s.durationMs, newStart + dup.durationMs + 200L)
            s.copy(durationMs = nextDur, audioClips = (s.audioClips + dup).sortedBy { it.startMs })
        }
        _toastMessage.value = "Audio clip duplicated"
    }

    fun updateAudioClip(clipId: String, transform: (AudioClip) -> AudioClip) {
        mutateScene(pushUndo = false) { s ->
            s.copy(audioClips = s.audioClips.map { if (it.id == clipId) transform(it) else it })
        }
    }

    fun importMultiFormatAsset(
        uri: Uri,
        asCharacterCutout: Boolean = false,
        targetCharacterId: String? = null,
        applyBackgroundToScene: Boolean = false
    ) {
        viewModelScope.launch {
            _toastMessage.value = "Importing asset…"
            when (val res = MultiFormatAssetImporter.importFromUri(getApplication(), uri, asCharacterCutout, targetCharacterId)) {
                is MultiFormatImportResult.BackgroundImage -> {
                    repo.saveBackground(res.asset)
                    _bgBitmaps.value = _bgBitmaps.value + (res.asset.id to res.bitmap)
                    if (applyBackgroundToScene) {
                        mutateScene(label = "Background") { s -> s.copy(backgroundId = res.asset.id) }
                    }
                    _toastMessage.value = "Imported ${res.formatLabel} background: ${res.asset.name}"
                }
                is MultiFormatImportResult.CharacterImage -> {
                    _charBitmaps.value = _charBitmaps.value + (res.characterId to res.bitmap)
                    _toastMessage.value = "Imported ${res.formatLabel} cutout: ${res.name}"
                }
                is MultiFormatImportResult.AudioFile -> {
                    importVoiceClip(res.uri, targetCharacterId ?: _selectedCharacterId.value ?: characters.value.firstOrNull()?.id)
                }
                is MultiFormatImportResult.ExpressionJson -> {
                    repo.saveCustomExpression(res.preset)
                    _toastMessage.value = "Imported expression: ${res.preset.name}"
                }
                is MultiFormatImportResult.ActionJson -> {
                    repo.saveCustomAction(res.preset)
                    _toastMessage.value = "Imported action: ${res.preset.name}"
                }
                is MultiFormatImportResult.CharacterJson -> {
                    repo.saveCharacter(res.character)
                    _toastMessage.value = "Imported character: ${res.character.name}"
                }
                is MultiFormatImportResult.ProjectArchiveJson -> {
                    importProjectArchiveJson(res.rawJson)
                }
                is MultiFormatImportResult.ScriptText -> {
                    assembleSceneFromScript(res.text)
                    _toastMessage.value = "Imported script \"${res.fileName}\" onto timeline"
                }
                is MultiFormatImportResult.Unsupported -> {
                    _toastMessage.value = res.reason
                }
            }
        }
    }

    fun addProceduralSfx(sfx: BuiltInSfx) {
        viewModelScope.launch {
            _toastMessage.value = "Synthesizing ${sfx.label}…"
            val clip = SfxGenerator.generateClip(getApplication(), sfx, _playheadMs.value)
            mutateScene(label = "Add ${sfx.label}") { s ->
                val nextDur = maxOf(s.durationMs, clip.startMs + clip.durationMs + 250L)
                s.copy(durationMs = nextDur, audioClips = s.audioClips + clip)
            }
            audioEngine.playClip(clip.filePath, clip.volume)
            _toastMessage.value = "Added ${sfx.label} (${sfx.kind.label}) at ${"%.1f".format(clip.startMs / 1000f)}s"
        }
    }

    // Settings
    fun setDarkMode(v: Boolean) { viewModelScope.launch { prefs.setDarkMode(v) } }
    fun setArabicRtl(v: Boolean) { viewModelScope.launch { prefs.setArabicRtl(v) } }
    fun setDefaultFps(v: Int) { viewModelScope.launch { prefs.setDefaultFps(v) } }
    fun setAutosave(v: Boolean) { viewModelScope.launch { prefs.setAutosave(v) } }
    fun setAiModel(v: String) { viewModelScope.launch { prefs.setAiModel(v) } }

    // Firebase AI Logic Actions
    fun runAiDirector(prompt: String, autoApply: Boolean) {
        val scene = _activeScene.value ?: return
        viewModelScope.launch {
            _aiState.value = AiTaskState.Loading("AI Director analyzing scene & library…")
            try {
                val directive = ai.directScene(
                    prompt = prompt,
                    characters = characters.value,
                    backgrounds = backgrounds.value,
                    customExpressions = customExpressions.value,
                    customActions = customActions.value,
                    durationMs = scene.durationMs,
                    preferredModel = settings.value.aiModelName
                )
                if (autoApply) {
                    applyAiDirective(directive)
                    _aiState.value = AiTaskState.Success(directive.summary)
                } else {
                    _pendingDirective.value = directive
                    _aiState.value = AiTaskState.Success("Plan ready — review & apply below.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Director timed out", e)
                _aiState.value = AiTaskState.Error("AI Director timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Director failed", e)
                _aiState.value = AiTaskState.Error(e.localizedMessage ?: "AI Director request failed.")
            }
        }
    }

    fun applyAiDirective(d: AiSceneDirective) {
        mutateScene { s ->
            val allChars = characters.value
            val updatedChars = s.characters.toMutableList()
            val newClips = d.newClips.mapNotNull { ins ->
                val ch = allChars.firstOrNull { it.name.equals(ins.characterName, ignoreCase = true) }
                    ?: allChars.firstOrNull()
                    ?: return@mapNotNull null
                if (updatedChars.none { it.characterId == ch.id }) {
                    updatedChars.add(SceneCharacterInstance(ch.id, x = ins.startX, y = 0.84f, scale = 0.95f, facingRight = ins.facingRight))
                }
                CharacterTimelineClip(
                    characterId = ch.id,
                    actionId = ins.actionId,
                    expressionId = ins.expressionId,
                    startMs = ins.startMs,
                    endMs = ins.endMs,
                    startX = ins.startX,
                    endX = ins.endX,
                    speed = ins.speed,
                    intensity = ins.intensity,
                    facingRight = ins.facingRight
                )
            }
            val newDlg = d.newDialogue.mapNotNull { dl ->
                val ch = allChars.firstOrNull { it.name.equals(dl.characterName, ignoreCase = true) }
                    ?: allChars.firstOrNull() ?: return@mapNotNull null
                DialogueLine(
                    id = Msa7Repository.newId("dlg"),
                    characterId = ch.id,
                    text = dl.text,
                    startMs = dl.startMs,
                    durationMs = dl.durationMs,
                    emotionTag = dl.emotionTag
                )
            }
            val newProps = d.suggestedProps.map { k -> SceneProp(kind = k, x = 0.52f, y = 0.74f) }
            s.copy(
                backgroundId = d.backgroundId?.takeIf { id -> backgrounds.value.any { it.id == id } } ?: s.backgroundId,
                lighting = d.lighting ?: s.lighting,
                weatherFx = d.weatherFx ?: s.weatherFx,
                camera = s.camera.copy(shotLabel = d.cameraShotLabel, zoom = d.cameraZoom, panX = d.cameraPanX),
                characters = updatedChars,
                clips = if (newClips.isNotEmpty()) newClips else s.clips,
                dialogue = if (newDlg.isNotEmpty()) newDlg else s.dialogue,
                props = if (newProps.isNotEmpty()) s.props + newProps else s.props
            )
        }
        _pendingDirective.value = null
        _toastMessage.value = "AI plan applied to editable timeline (Undo available)"
    }

    fun dismissPendingDirective() { _pendingDirective.value = null }

    fun generateAiCharacter(prompt: String, onReady: (CharacterModel) -> Unit) {
        viewModelScope.launch {
            _aiState.value = AiTaskState.Loading("Designing character blueprint…")
            try {
                val c = ai.designCharacter(prompt, settings.value.aiModelName)
                repo.saveCharacter(c)
                onReady(c)
                _aiState.value = AiTaskState.Success("Created character \"${c.name}\"")
            } catch (e: TimeoutCancellationException) {
                _aiState.value = AiTaskState.Error("Character generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Character creation failed", e)
                _aiState.value = AiTaskState.Error(e.localizedMessage ?: "Character creation failed.")
            }
        }
    }

    fun generateAiExpression(prompt: String, onReady: (FacialExpressionPreset) -> Unit) {
        viewModelScope.launch {
            _aiState.value = AiTaskState.Loading("Sculpting facial expression rig…")
            try {
                val e = ai.designExpression(prompt, settings.value.aiModelName)
                repo.saveCustomExpression(e)
                onReady(e)
                _aiState.value = AiTaskState.Success("Created expression \"${e.name}\"")
            } catch (e: TimeoutCancellationException) {
                _aiState.value = AiTaskState.Error("Expression generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Expression failed", e)
                _aiState.value = AiTaskState.Error(e.localizedMessage ?: "Expression creation failed.")
            }
        }
    }

    fun runAiScriptAnalysis(raw: String, mode: ScriptProcessMode, onResult: (String) -> Unit) {
        viewModelScope.launch {
            _aiState.value = AiTaskState.Loading("Analyzing script (${mode.label})…")
            try {
                val out = ai.analyzeScript(raw, mode, settings.value.aiModelName)
                onResult(out)
                _aiState.value = AiTaskState.Success("Script processed (${mode.label}).")
            } catch (e: TimeoutCancellationException) {
                _aiState.value = AiTaskState.Error("Script analysis timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Script analysis failed", e)
                _aiState.value = AiTaskState.Error(e.localizedMessage ?: "Script analysis failed.")
            }
        }
    }

    // Real H.264 + AAC MP4 Video Export via MediaCodec + MediaMuxer
    fun startMp4Export(
        title: String,
        scenesToRender: List<SceneModel>,
        resolution: ExportResolution,
        aspect: AspectRatioOption,
        fps: Int,
        includeSubtitles: Boolean,
        includeTitleCard: Boolean,
        includeOutroCard: Boolean = false,
        includeAudio: Boolean = true,
        includeTtsVoices: Boolean = true
    ) {
        if (scenesToRender.isEmpty()) return
        pausePlayback()
        val projId = scenesToRender.first().projectId
        viewModelScope.launch {
            _exportState.value = ExportTaskState.Rendering(0f, "Initializing H.264 + AAC encoder…")
            try {
                val record = Mp4VideoExporter.exportScenesToMp4(
                    context = getApplication(),
                    projectId = projId,
                    title = title,
                    scenes = scenesToRender,
                    allCharacters = characters.value,
                    backgrounds = backgrounds.value,
                    bgBitmaps = bgBitmaps.value,
                    customExpressions = customExpressions.value,
                    customActions = customActions.value,
                    characterBitmaps = charBitmaps.value,
                    resolution = resolution,
                    aspect = aspect,
                    fps = fps,
                    includeSubtitles = includeSubtitles,
                    includeTitleCard = includeTitleCard,
                    includeOutroCard = includeOutroCard,
                    audioEngine = audioEngine,
                    includeAudio = includeAudio,
                    includeTtsVoices = includeTtsVoices,
                    onProgress = { p, msg ->
                        _exportState.value = ExportTaskState.Rendering(p, msg)
                    }
                )
                repo.saveExport(record)
                _exportState.value = ExportTaskState.Done(record)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "MP4 export failed", e)
                _exportState.value = ExportTaskState.Error(e.localizedMessage ?: "Video export failed on this device.")
            }
        }
    }

    fun startWavAudioExport(
        title: String,
        scenesToRender: List<SceneModel>,
        includeAudio: Boolean = true,
        includeTtsVoices: Boolean = true
    ) {
        if (scenesToRender.isEmpty()) return
        pausePlayback()
        val projId = scenesToRender.first().projectId
        viewModelScope.launch {
            _exportState.value = ExportTaskState.Rendering(0f, "Preparing audio soundtrack…")
            try {
                val (file, uri) = Mp4VideoExporter.exportMixedAudioToWav(
                    context = getApplication(),
                    title = title,
                    scenes = scenesToRender,
                    allCharacters = characters.value,
                    audioEngine = audioEngine,
                    includeAudio = includeAudio,
                    includeTtsVoices = includeTtsVoices,
                    onProgress = { p, msg -> _exportState.value = ExportTaskState.Rendering(p, msg) }
                )
                val dur = scenesToRender.sumOf { it.durationMs.coerceAtLeast(1000L) }
                val rec = ExportRecord(
                    projectId = projId,
                    sceneTitle = "$title (WAV)",
                    filePath = file.absolutePath,
                    contentUri = uri?.toString(),
                    resolution = "WAV 44kHz",
                    fps = 0,
                    aspectRatio = "Audio",
                    durationMs = dur,
                    sizeBytes = file.length()
                )
                repo.saveExport(rec)
                _exportState.value = ExportTaskState.Done(rec)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "WAV export failed", e)
                _exportState.value = ExportTaskState.Error(e.localizedMessage ?: "Audio export failed.")
            }
        }
    }

    fun startPngSequenceExport(
        title: String,
        scene: SceneModel,
        resolution: ExportResolution,
        aspect: AspectRatioOption,
        fps: Int,
        transparentChromaKey: Boolean,
        chromaKeyColorHex: Long = scene.chromaKeyColorHex,
        tolerance: Float = scene.chromaKeyTolerance,
        softness: Float = scene.chromaKeySoftness,
        spillSuppression: Float = scene.chromaKeySpill,
        includeSubtitles: Boolean = false
    ) {
        pausePlayback()
        viewModelScope.launch {
            _exportState.value = ExportTaskState.Rendering(0f, "Rendering PNG sequence…")
            try {
                val rec = PngSequenceExporter.exportSceneToPngSequence(
                    context = getApplication(),
                    projectId = scene.projectId,
                    title = title,
                    scene = scene,
                    allCharacters = characters.value,
                    backgrounds = backgrounds.value,
                    bgBitmaps = bgBitmaps.value,
                    customExpressions = customExpressions.value,
                    customActions = customActions.value,
                    characterBitmaps = charBitmaps.value,
                    resolution = resolution,
                    aspect = aspect,
                    fps = fps,
                    transparentChromaKey = transparentChromaKey,
                    chromaKeyColorHex = chromaKeyColorHex,
                    tolerance = tolerance,
                    softness = softness,
                    spillSuppression = spillSuppression,
                    includeSubtitles = includeSubtitles,
                    onProgress = { p, msg -> _exportState.value = ExportTaskState.Rendering(p, msg) }
                )
                repo.saveExport(rec)
                _exportState.value = ExportTaskState.Done(rec)
                appendLog("Exported PNG sequence: ${rec.sceneTitle} (${rec.sizeBytes / 1024} KB)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "PNG sequence export failed", e)
                appendLog("ERROR: PNG sequence export failed: ${e.localizedMessage}")
                _exportState.value = ExportTaskState.Error(e.localizedMessage ?: "PNG export failed.")
            }
        }
    }

    fun setAiDirectorMode(mode: AiDirectorMode) {
        viewModelScope.launch { prefs.setAiDirectorMode(mode) }
    }

    fun setLowMemoryPreview(enabled: Boolean) {
        viewModelScope.launch { prefs.setLowMemoryPreview(enabled) }
    }

    fun testAiConnectivity() {
        viewModelScope.launch {
            _aiConnectivityStatus.value = "Testing ${settings.value.aiModelName}…"
            val res = ai.testConnectivity(settings.value.aiModelName)
            res.onSuccess { msg ->
                _aiConnectivityStatus.value = "OK: $msg"
                appendLog("AI Connectivity Test OK: $msg")
            }.onFailure { err ->
                val txt = err.localizedMessage ?: "Connection failed"
                _aiConnectivityStatus.value = "Failed: $txt"
                appendLog("AI Connectivity Test FAILED: $txt")
            }
        }
    }

    fun getStorageBreakdownBytes(): Triple<Long, Long, Long> {
        val ctx = getApplication<Application>()
        val imgBytes = ImportedAssetStore.totalSizeBytes(ctx)
        val audioDir = File(ctx.filesDir, "audio_clips")
        val audioBytes = if (audioDir.exists()) audioDir.walkTopDown().filter { it.isFile }.sumOf { it.length() } else 0L
        val cacheBytes = ctx.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return Triple(imgBytes, audioBytes, cacheBytes)
    }

    fun clearTempCache() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { getApplication<Application>().cacheDir.deleteRecursively() }
            appendLog("Cleared temporary cache directory")
            _toastMessage.value = "Temporary cache cleared"
        }
    }

    override fun onCleared() {
        playbackJob?.cancel()
        recordingSampleJob?.cancel()
        audioEngine.release()
        super.onCleared()
    }
}
