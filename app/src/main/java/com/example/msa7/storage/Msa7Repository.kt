package com.example.msa7.storage

import com.example.msa7.core.ActionCategory
import com.example.msa7.core.ActionMotionKind
import com.example.msa7.core.ActionPreset
import com.example.msa7.core.AspectRatioOption
import com.example.msa7.core.BackgroundAsset
import com.example.msa7.core.BodyType
import com.example.msa7.core.CharacterModel
import com.example.msa7.core.CharacterTimelineClip
import com.example.msa7.core.DialogueLine
import com.example.msa7.core.ExportRecord
import com.example.msa7.core.ExpressionCategory
import com.example.msa7.core.FacialExpressionPreset
import com.example.msa7.core.FacialHairStyle
import com.example.msa7.core.HairStyle
import com.example.msa7.core.JsonCodec
import com.example.msa7.core.LightingPreset
import com.example.msa7.core.ProjectModel
import com.example.msa7.core.PropKind
import com.example.msa7.core.SceneCharacterInstance
import com.example.msa7.core.SceneModel
import com.example.msa7.core.SceneProp
import com.example.msa7.core.StudioStyle
import com.example.msa7.core.WeatherFx
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class Msa7Repository(private val dao: Msa7Dao) {

    val projects: Flow<List<ProjectModel>> = dao.observeProjects().map { list -> list.map { it.toModel() } }
    val characters: Flow<List<CharacterModel>> = dao.observeCharacters().map { list -> list.map { it.toModel() } }
    val customExpressions: Flow<List<FacialExpressionPreset>> = dao.observeCustomExpressions().map { list -> list.map { it.toModel() } }
    val customActions: Flow<List<ActionPreset>> = dao.observeCustomActions().map { list -> list.map { it.toModel() } }
    val backgrounds: Flow<List<BackgroundAsset>> = dao.observeBackgrounds().map { list -> list.map { it.toModel() } }
    val allScenes: Flow<List<SceneModel>> = dao.observeAllScenes().map { list -> list.map { it.toModel() } }
    val exports: Flow<List<ExportRecord>> = dao.observeExports().map { list -> list.map { it.toModel() } }

    fun observeScenes(projectId: String): Flow<List<SceneModel>> =
        dao.observeScenesForProject(projectId).map { list -> list.map { it.toModel() } }

    suspend fun saveProject(p: ProjectModel) = dao.upsertProject(p.toEntity())
    suspend fun deleteProject(id: String) {
        dao.deleteScenesByProject(id)
        dao.deleteProject(id)
    }

    suspend fun saveCharacter(c: CharacterModel) = dao.upsertCharacter(c.toEntity())
    suspend fun deleteCharacter(id: String) = dao.deleteCharacter(id)

    suspend fun saveCustomExpression(e: FacialExpressionPreset) = dao.upsertCustomExpression(e.toEntity())
    suspend fun deleteCustomExpression(id: String) = dao.deleteCustomExpression(id)

    suspend fun saveCustomAction(a: ActionPreset) = dao.upsertCustomAction(a.toEntity())
    suspend fun deleteCustomAction(id: String) = dao.deleteCustomAction(id)

    suspend fun saveBackground(b: BackgroundAsset) = dao.upsertBackground(b.toEntity())
    suspend fun deleteBackground(id: String) = dao.deleteBackground(id)

    suspend fun saveScene(s: SceneModel) = dao.upsertScene(s.toEntity())
    suspend fun deleteScene(id: String) = dao.deleteScene(id)

    suspend fun saveExport(r: ExportRecord) = dao.upsertExport(r.toEntity())
    suspend fun deleteExport(id: String) = dao.deleteExport(id)

    /**
     * Export a project + its scenes as a portable editable JSON archive string.
     */
    fun exportProjectArchive(project: ProjectModel, scenes: List<SceneModel>, chars: List<CharacterModel>): String =
        JSONObject().apply {
            put("format", "2D_MSA_7_ARCHIVE")
            put("version", 1)
            put("project", JSONObject().apply {
                put("title", project.title)
                put("description", project.description)
                put("folder", project.folder)
                put("style", project.style.name)
                put("fps", project.fps)
                put("aspect", project.aspectRatio.name)
                put("screenplay", project.screenplay)
            })
            put("scenes", JSONArray().apply {
                scenes.forEach { s ->
                    put(JSONObject().apply {
                        put("title", s.title)
                        put("ep", s.episodeNumber)
                        put("num", s.sceneNumber)
                        put("bg", s.backgroundId)
                        put("dur", s.durationMs)
                        put("fps", s.fps)
                        put("light", s.lighting.name)
                        put("fx", s.weatherFx.name)
                        put("payload", JsonCodec.scenePayloadToJson(s))
                    })
                }
            })
            put("characterCount", chars.size)
        }.toString(2)

    /**
     * Seeds initial backgrounds, 3 original starter cartoon characters, and 1 animated starter project
     * on first launch so the studio immediately runs with real interactive animation.
     */
    suspend fun ensureStarterData() {
        val starterBackgrounds = listOf(
            BackgroundAsset("bg_living_room", "Sunny Living Room", drawableName = "img_bg_living_room", topColorHex = 0xFFFDE68A, bottomColorHex = 0xFFD97706, category = "Interior"),
            BackgroundAsset("bg_street_cafe", "Corner Street Cafe", drawableName = "img_bg_street", topColorHex = 0xFF38BDF8, bottomColorHex = 0xFFFB923C, category = "Exterior"),
            BackgroundAsset("bg_night_rooftop", "Night Rooftop", drawableName = "img_bg_studio_night", topColorHex = 0xFF0F172A, bottomColorHex = 0xFF312E81, category = "Night"),
            BackgroundAsset("bg_green_screen", "Green Screen (Chroma)", topColorHex = 0xFF00B140, bottomColorHex = 0xFF00B140, category = "Chroma"),
            BackgroundAsset("bg_blue_screen", "Blue Screen (Chroma)", topColorHex = 0xFF0047AB, bottomColorHex = 0xFF0047AB, category = "Chroma"),
            BackgroundAsset("bg_white_studio", "Pure White Studio", topColorHex = 0xFFFFFFFF, bottomColorHex = 0xFFFFFFFF, category = "Studio"),
            BackgroundAsset("bg_black_void", "Black Void Studio", topColorHex = 0xFF05070B, bottomColorHex = 0xFF05070B, category = "Studio"),
            BackgroundAsset("bg_stage_cyan", "Studio Cyclorama", topColorHex = 0xFF0E7490, bottomColorHex = 0xFF0F172A, category = "Studio"),
            BackgroundAsset("bg_sunset_park", "Golden Sunset Gradient", topColorHex = 0xFFEA580C, bottomColorHex = 0xFF1E1B4B, category = "Mood"),
            BackgroundAsset("bg_paper_white", "Clean Animation Paper", topColorHex = 0xFFF8FAFC, bottomColorHex = 0xFFE2E8F0, category = "Sketch")
        )
        if (dao.countBackgrounds() == 0) {
            starterBackgrounds.forEach { saveBackground(it) }
        } else {
            // Upgrade path: always ensure chroma-key Green Screen & Blue Screen exist
            starterBackgrounds.filter { it.category == "Chroma" || it.id == "bg_white_studio" || it.id == "bg_black_void" }
                .forEach { saveBackground(it) }
        }

        if (dao.countCharacters() == 0) {
            val ahmed = CharacterModel(
                id = "char_ahmed",
                name = "Ahmed",
                description = "Friendly middle-aged Egyptian cartoon man with short black hair, moustache, and blue shirt.",
                style = StudioStyle.CARTOON_2D,
                bodyType = BodyType.CLASSIC,
                skinColorHex = 0xFFD9A077,
                hairColorHex = 0xFF1C1B22,
                shirtColorHex = 0xFF2563EB,
                pantsColorHex = 0xFF1E293B,
                shoesColorHex = 0xFF4B2E1E,
                eyeColorHex = 0xFF3E2723,
                hairStyle = HairStyle.SHORT,
                facialHair = FacialHairStyle.MOUSTACHE,
                noseScale = 1.18f,
                eyeScale = 1.0f,
                voiceProfileName = "Warm Baritone (AR/EN)",
                tags = listOf("lead", "egyptian", "comedy")
            )
            val layla = CharacterModel(
                id = "char_layla",
                name = "Layla",
                description = "Clever young animator wearing a teal jacket and glasses.",
                style = StudioStyle.CARTOON_2D,
                bodyType = BodyType.ANIME,
                skinColorHex = 0xFFE8B896,
                hairColorHex = 0xFF2E1A16,
                shirtColorHex = 0xFF0D9488,
                pantsColorHex = 0xFF334155,
                shoesColorHex = 0xFF7C2D12,
                eyeColorHex = 0xFF155E75,
                hairStyle = HairStyle.BOB,
                facialHair = FacialHairStyle.NONE,
                hasGlasses = true,
                noseScale = 0.88f,
                eyeScale = 1.15f,
                voiceProfileName = "Bright Alto (AR/EN)",
                tags = listOf("lead", "creator")
            )
            val omar = CharacterModel(
                id = "char_omar",
                name = "Omar",
                description = "Energetic comic sidekick with spiky hair and amber hoodie.",
                style = StudioStyle.ANIME,
                bodyType = BodyType.KID,
                skinColorHex = 0xFFD49870,
                hairColorHex = 0xFF271F1D,
                shirtColorHex = 0xFFF59E0B,
                pantsColorHex = 0xFF1F2937,
                shoesColorHex = 0xFFDC2626,
                eyeColorHex = 0xFF451A03,
                hairStyle = HairStyle.SPIKY,
                facialHair = FacialHairStyle.NONE,
                noseScale = 0.95f,
                eyeScale = 1.18f,
                voiceProfileName = "Energetic Youth",
                tags = listOf("sidekick", "action")
            )
            listOf(ahmed, layla, omar).forEach { saveCharacter(it) }
        }

        if (dao.countProjects() == 0) {
            val projId = "proj_cairo_mornings"
            saveProject(
                ProjectModel(
                    id = projId,
                    title = "Cairo Mornings",
                    description = "Animated comedy series following Ahmed, Layla, and Omar.",
                    folder = "Main Series",
                    style = StudioStyle.CARTOON_2D,
                    coverBgId = "bg_living_room",
                    fps = 24,
                    screenplay = """
                        EPISODE 1 — THE MISSING SKETCHBOOK
                        SCENE 1: INT. LIVING ROOM - MORNING
                        Ahmed walks in looking energetic while holding his travel bag.
                        AHMED: Good morning! Have you seen my coffee cup?
                        Layla waves warmly from across the room.
                        LAYLA: Right next to your notebook, captain!
                    """.trimIndent()
                )
            )
            saveScene(
                SceneModel(
                    id = "scene_ep1_s1",
                    projectId = projId,
                    episodeNumber = 1,
                    sceneNumber = 1,
                    title = "The Morning Entrance",
                    description = "Ahmed enters the living room and greets Layla.",
                    backgroundId = "bg_living_room",
                    durationMs = 8000L,
                    fps = 24,
                    lighting = LightingPreset.DAYLIGHT,
                    weatherFx = WeatherFx.DUST,
                    characters = listOf(
                        SceneCharacterInstance(
                            characterId = "char_ahmed",
                            x = 0.28f,
                            y = 0.84f,
                            scale = 0.95f,
                            facingRight = true,
                            activeActionId = "act_walk_normal",
                            activeExpressionId = "exp_happy",
                            zOrder = 2
                        ),
                        SceneCharacterInstance(
                            characterId = "char_layla",
                            x = 0.72f,
                            y = 0.84f,
                            scale = 0.95f,
                            facingRight = false,
                            activeActionId = "act_wave",
                            activeExpressionId = "exp_friendly",
                            zOrder = 1
                        )
                    ),
                    clips = listOf(
                        CharacterTimelineClip(
                            id = "clip_1",
                            characterId = "char_ahmed",
                            actionId = "act_walk_confident",
                            expressionId = "exp_smiling",
                            startMs = 0L,
                            endMs = 3400L,
                            startX = 0.14f,
                            endX = 0.36f,
                            facingRight = true
                        ),
                        CharacterTimelineClip(
                            id = "clip_2",
                            characterId = "char_ahmed",
                            actionId = "act_wave",
                            expressionId = "exp_excited",
                            startMs = 3400L,
                            endMs = 6000L,
                            startX = 0.36f,
                            endX = 0.36f,
                            facingRight = true
                        ),
                        CharacterTimelineClip(
                            id = "clip_3",
                            characterId = "char_ahmed",
                            actionId = "act_idle_breathe",
                            expressionId = "exp_happy",
                            startMs = 6000L,
                            endMs = 8000L,
                            startX = 0.36f,
                            endX = 0.36f,
                            facingRight = true
                        ),
                        CharacterTimelineClip(
                            id = "clip_4",
                            characterId = "char_layla",
                            actionId = "act_idle_breathe",
                            expressionId = "exp_curious",
                            startMs = 0L,
                            endMs = 2600L,
                            startX = 0.72f,
                            endX = 0.72f,
                            facingRight = false
                        ),
                        CharacterTimelineClip(
                            id = "clip_5",
                            characterId = "char_layla",
                            actionId = "act_wave_big",
                            expressionId = "exp_very_happy",
                            startMs = 2600L,
                            endMs = 8000L,
                            startX = 0.72f,
                            endX = 0.72f,
                            facingRight = false
                        )
                    ),
                    props = listOf(
                        SceneProp(
                            id = "prop_bag_1",
                            kind = PropKind.BAG,
                            label = "Ahmed's Bag",
                            colorHex = 0xFF7C2D12,
                            attachedCharacterId = "char_ahmed",
                            attachedHand = "L"
                        )
                    ),
                    dialogue = listOf(
                        DialogueLine("dlg_1", "char_ahmed", "Good morning! Ready to animate episode one?", 1200L, 2800L, "happy"),
                        DialogueLine("dlg_2", "char_layla", "Always ready! Let's roll the camera.", 4300L, 2900L, "excited")
                    )
                )
            )
            saveScene(
                SceneModel(
                    id = "scene_ep1_s2",
                    projectId = projId,
                    episodeNumber = 1,
                    sceneNumber = 2,
                    title = "Rooftop Finale",
                    description = "Evening celebration on the rooftop terrace.",
                    backgroundId = "bg_night_rooftop",
                    durationMs = 6000L,
                    fps = 24,
                    lighting = LightingPreset.NIGHT,
                    weatherFx = WeatherFx.SPARKLES,
                    characters = listOf(
                        SceneCharacterInstance(
                            characterId = "char_omar",
                            x = 0.5f,
                            y = 0.85f,
                            scale = 0.95f,
                            facingRight = true,
                            activeActionId = "act_dance_happy",
                            activeExpressionId = "exp_triumph",
                            zOrder = 1
                        )
                    ),
                    clips = listOf(
                        CharacterTimelineClip(
                            id = "clip_r1",
                            characterId = "char_omar",
                            actionId = "act_dance_happy",
                            expressionId = "exp_triumph",
                            startMs = 0L,
                            endMs = 6000L,
                            startX = 0.45f,
                            endX = 0.55f,
                            facingRight = true
                        )
                    )
                )
            )
        }
    }

    // Mappers
    private fun ProjectEntity.toModel() = ProjectModel(
        id = id, title = title, description = description, folder = folder,
        style = runCatching { StudioStyle.valueOf(style) }.getOrDefault(StudioStyle.CARTOON_2D),
        coverBgId = coverBgId, screenplay = screenplay, fps = fps,
        aspectRatio = runCatching { AspectRatioOption.valueOf(aspectRatio) }.getOrDefault(AspectRatioOption.LANDSCAPE_16_9),
        updatedAt = updatedAt, createdAt = createdAt
    )

    private fun ProjectModel.toEntity() = ProjectEntity(
        id = id, title = title, description = description, folder = folder,
        style = style.name, coverBgId = coverBgId, screenplay = screenplay, fps = fps,
        aspectRatio = aspectRatio.name, updatedAt = updatedAt, createdAt = createdAt
    )

    private fun CharacterEntity.toModel() = CharacterModel(
        id = id, name = name, description = description,
        style = runCatching { StudioStyle.valueOf(style) }.getOrDefault(StudioStyle.CARTOON_2D),
        bodyType = runCatching { BodyType.valueOf(bodyType) }.getOrDefault(BodyType.CLASSIC),
        skinColorHex = skinColorHex, hairColorHex = hairColorHex, shirtColorHex = shirtColorHex,
        pantsColorHex = pantsColorHex, shoesColorHex = shoesColorHex, eyeColorHex = eyeColorHex,
        hairStyle = runCatching { HairStyle.valueOf(hairStyle) }.getOrDefault(HairStyle.SHORT),
        facialHair = runCatching { FacialHairStyle.valueOf(facialHair) }.getOrDefault(FacialHairStyle.NONE),
        hasGlasses = hasGlasses, noseScale = noseScale, eyeScale = eyeScale,
        importedArtworkUri = importedArtworkUri, voiceProfileName = voiceProfileName,
        voicePitch = voicePitch, voiceSpeed = voiceSpeed, isFavorite = isFavorite,
        folder = folder, tags = JsonCodec.stringListFromJson(tagsJson),
        isAiGenerated = isAiGenerated, createdAt = createdAt
    )

    private fun CharacterModel.toEntity() = CharacterEntity(
        id = id, name = name, description = description, style = style.name,
        bodyType = bodyType.name, skinColorHex = skinColorHex, hairColorHex = hairColorHex,
        shirtColorHex = shirtColorHex, pantsColorHex = pantsColorHex, shoesColorHex = shoesColorHex,
        eyeColorHex = eyeColorHex, hairStyle = hairStyle.name, facialHair = facialHair.name,
        hasGlasses = hasGlasses, noseScale = noseScale, eyeScale = eyeScale,
        importedArtworkUri = importedArtworkUri, voiceProfileName = voiceProfileName,
        voicePitch = voicePitch, voiceSpeed = voiceSpeed, isFavorite = isFavorite,
        folder = folder, tagsJson = JsonCodec.stringListToJson(tags),
        isAiGenerated = isAiGenerated, createdAt = createdAt
    )

    private fun CustomExpressionEntity.toModel() = FacialExpressionPreset(
        id = id, name = name,
        category = runCatching { ExpressionCategory.valueOf(category) }.getOrDefault(ExpressionCategory.EXTRA),
        params = JsonCodec.expressionParamsFromJson(paramsJson),
        tags = JsonCodec.stringListFromJson(tagsJson),
        isCustom = true, isFavorite = isFavorite
    )

    private fun FacialExpressionPreset.toEntity() = CustomExpressionEntity(
        id = id, name = name, category = category.name,
        paramsJson = JsonCodec.expressionParamsToJson(params),
        tagsJson = JsonCodec.stringListToJson(tags), isFavorite = isFavorite
    )

    private fun CustomActionEntity.toModel() = ActionPreset(
        id = id, name = name,
        category = runCatching { ActionCategory.valueOf(category) }.getOrDefault(ActionCategory.GESTURES),
        motionKind = runCatching { ActionMotionKind.valueOf(motionKind) }.getOrDefault(ActionMotionKind.CUSTOM_KEYFRAME),
        defaultDurationMs = defaultDurationMs, speed = speed, intensity = intensity,
        looping = looping, basePose = JsonCodec.bonePoseFromJson(basePoseJson),
        targetPose = JsonCodec.bonePoseFromJson(targetPoseJson),
        suggestedExpressionId = suggestedExpressionId, travelSpeedX = travelSpeedX,
        isCustom = true, isFavorite = isFavorite
    )

    private fun ActionPreset.toEntity() = CustomActionEntity(
        id = id, name = name, category = category.name, motionKind = motionKind.name,
        defaultDurationMs = defaultDurationMs, speed = speed, intensity = intensity,
        looping = looping, basePoseJson = JsonCodec.bonePoseToJson(basePose),
        targetPoseJson = JsonCodec.bonePoseToJson(targetPose),
        suggestedExpressionId = suggestedExpressionId, travelSpeedX = travelSpeedX, isFavorite = isFavorite
    )

    private fun BackgroundEntity.toModel() = BackgroundAsset(
        id = id, name = name, drawableName = drawableName, importedUri = importedUri,
        topColorHex = topColorHex, bottomColorHex = bottomColorHex, category = category, isFavorite = isFavorite
    )

    private fun BackgroundAsset.toEntity() = BackgroundEntity(
        id = id, name = name, drawableName = drawableName, importedUri = importedUri,
        topColorHex = topColorHex, bottomColorHex = bottomColorHex, category = category, isFavorite = isFavorite
    )

    private fun SceneEntity.toModel(): SceneModel {
        val base = SceneModel(
            id = id, projectId = projectId, episodeNumber = episodeNumber, sceneNumber = sceneNumber,
            title = title, description = description, backgroundId = backgroundId,
            durationMs = durationMs, fps = fps,
            lighting = runCatching { LightingPreset.valueOf(lighting) }.getOrDefault(LightingPreset.DAYLIGHT),
            weatherFx = runCatching { WeatherFx.valueOf(weatherFx) }.getOrDefault(WeatherFx.NONE),
            updatedAt = updatedAt
        )
        return JsonCodec.applyScenePayload(base, payloadJson)
    }

    private fun SceneModel.toEntity() = SceneEntity(
        id = id, projectId = projectId, episodeNumber = episodeNumber, sceneNumber = sceneNumber,
        title = title, description = description, backgroundId = backgroundId,
        durationMs = durationMs, fps = fps, lighting = lighting.name, weatherFx = weatherFx.name,
        payloadJson = JsonCodec.scenePayloadToJson(this), updatedAt = System.currentTimeMillis()
    )

    private fun ExportRecordEntity.toModel() = ExportRecord(
        id = id, projectId = projectId, sceneTitle = sceneTitle, filePath = filePath,
        contentUri = contentUri, resolution = resolution, fps = fps, aspectRatio = aspectRatio,
        durationMs = durationMs, sizeBytes = sizeBytes, createdAt = createdAt
    )

    private fun ExportRecord.toEntity() = ExportRecordEntity(
        id = id, projectId = projectId, sceneTitle = sceneTitle, filePath = filePath,
        contentUri = contentUri, resolution = resolution, fps = fps, aspectRatio = aspectRatio,
        durationMs = durationMs, sizeBytes = sizeBytes, createdAt = createdAt
    )

    companion object {
        fun newId(prefix: String = "id"): String = "${prefix}_${UUID.randomUUID().toString().take(8)}"
    }
}
