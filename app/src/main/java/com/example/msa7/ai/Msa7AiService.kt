package com.example.msa7.ai

import android.util.Log
import com.example.msa7.actions.ActionLibrary
import com.example.msa7.core.ActionPreset
import com.example.msa7.core.AiClipInstruction
import com.example.msa7.core.AiDialogueInstruction
import com.example.msa7.core.AiSceneDirective
import com.example.msa7.core.BackgroundAsset
import com.example.msa7.core.BodyType
import com.example.msa7.core.CharacterModel
import com.example.msa7.core.ExpressionCategory
import com.example.msa7.core.ExpressionParams
import com.example.msa7.core.FacialExpressionPreset
import com.example.msa7.core.FacialHairStyle
import com.example.msa7.core.HairStyle
import com.example.msa7.core.LightingPreset
import com.example.msa7.core.PropKind
import com.example.msa7.core.ScriptProcessMode
import com.example.msa7.core.StudioStyle
import com.example.msa7.core.VisemeShape
import com.example.msa7.core.WeatherFx
import com.example.msa7.expressions.ExpressionLibrary
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "Msa7AiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

/**
 * Firebase AI Logic integration for 2D MSA 7.
 * Generates structured, editable animation instructions, character blueprints,
 * asymmetrical facial expressions, and screenplay analyses.
 * NEVER generates video clips and NEVER substitutes mock responses on failure.
 */
class Msa7AiService {

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private fun jsonModel(modelName: String, level: ThinkingLevel, schema: Schema, maxTokens: Int = 4096): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private fun textModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private suspend fun <T> runWithFallback(
        primaryName: String = "gemini-4-hydrogen",
        schema: Schema? = null,
        maxTokens: Int = 4096,
        block: suspend (GenerativeModel) -> T
    ): T {
        val safePrimary = if (primaryName == "gemini-3.5-flash-lite") "gemini-3.5-flash-lite" else primaryName
        val primaryLevel = if (safePrimary == "gemini-3.5-flash-lite") ThinkingLevel.MINIMAL else ThinkingLevel.LOW
        val primary = if (schema != null) jsonModel(safePrimary, primaryLevel, schema, maxTokens) else textModel(safePrimary, primaryLevel)
        val fallback = if (schema != null) jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, schema, maxTokens) else textModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamJson(
        primaryName: String,
        schema: Schema,
        prompt: String,
        maxTokens: Int = 4096
    ): JSONObject {
        val raw = runWithFallback(primaryName, schema, maxTokens) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        if (raw.isBlank()) throw IllegalStateException("AI returned an empty JSON response.")
        return JSONObject(raw)
    }

    // 1. AI Director: Natural language -> Structured editable scene directive referencing REAL project assets
    suspend fun directScene(
        prompt: String,
        characters: List<CharacterModel>,
        backgrounds: List<BackgroundAsset>,
        customExpressions: List<FacialExpressionPreset>,
        customActions: List<ActionPreset>,
        durationMs: Long,
        preferredModel: String = "gemini-4-hydrogen"
    ): AiSceneDirective {
        val schema = Schema.obj(
            properties = mapOf(
                "summary" to Schema.string("Short summary of the directed scene changes"),
                "backgroundId" to Schema.string("Existing background ID from the provided list"),
                "lighting" to Schema.enumeration(LightingPreset.entries.map { it.name }),
                "weatherFx" to Schema.enumeration(WeatherFx.entries.map { it.name }),
                "cameraShotLabel" to Schema.string("Shot type such as Wide Shot, Medium Shot, Close-up"),
                "cameraZoom" to Schema.double("Zoom factor between 0.8 and 2.0"),
                "cameraPanX" to Schema.double("Pan X between -0.3 and 0.3"),
                "clips" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "characterName" to Schema.string("Exact name of character from list"),
                            "actionId" to Schema.string("Exact action ID from provided action IDs"),
                            "expressionId" to Schema.string("Exact expression ID from provided expression IDs"),
                            "startMs" to Schema.integer("Start timestamp in ms"),
                            "endMs" to Schema.integer("End timestamp in ms"),
                            "startX" to Schema.double("Normalized stage X 0.1..0.9"),
                            "endX" to Schema.double("Normalized stage X 0.1..0.9"),
                            "facingRight" to Schema.boolean(),
                            "speed" to Schema.double("Speed 0.5..2.0"),
                            "intensity" to Schema.double("Intensity 0.5..1.6")
                        )
                    )
                ),
                "dialogue" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "characterName" to Schema.string(),
                            "text" to Schema.string(),
                            "startMs" to Schema.integer(),
                            "durationMs" to Schema.integer(),
                            "emotionTag" to Schema.string()
                        )
                    )
                ),
                "props" to Schema.array(Schema.enumeration(PropKind.entries.map { it.name }))
            ),
            optionalProperties = listOf("backgroundId", "lighting", "weatherFx", "dialogue", "props")
        )

        val charNames = characters.joinToString(", ") { "${it.name} (${it.description})" }
        val bgIds = backgrounds.joinToString(", ") { "${it.id}=${it.name}" }
        val actionSample = (customActions + ActionLibrary.builtIn).joinToString(", ") { "${it.id}(${it.name})" }
        val exprSample = (customExpressions + ExpressionLibrary.builtIn).joinToString(", ") { "${it.id}(${it.name})" }

        val sysPrompt = """
            You are the AI Director inside 2D MSA 7, a 2D cartoon animation engine.
            NEVER describe video generation. Produce structured timeline instructions reusing existing assets.
            Scene duration: ${durationMs}ms.
            Existing characters: $charNames
            Existing backgrounds: $bgIds
            Available action IDs: $actionSample
            Available expression IDs: $exprSample
            User instruction: "$prompt"
            Create realistic sequential clips covering 0..${durationMs}ms with appropriate staging, walking/running X displacement, and matching expressions.
        """.trimIndent()

        val json = streamJson(preferredModel, schema, sysPrompt, maxTokens = 8192)
        val clips = mutableListOf<AiClipInstruction>()
        json.optJSONArray("clips")?.let { arr ->
            for (i in 0 until arr.length()) {
                val c = arr.getJSONObject(i)
                clips.add(AiClipInstruction(
                    characterName = c.getString("characterName"),
                    actionId = c.getString("actionId"),
                    expressionId = c.getString("expressionId"),
                    startMs = c.optLong("startMs", 0L).coerceIn(0L, durationMs),
                    endMs = c.optLong("endMs", durationMs).coerceIn(200L, durationMs),
                    startX = c.optDouble("startX", 0.3).toFloat().coerceIn(0.08f, 0.92f),
                    endX = c.optDouble("endX", 0.5).toFloat().coerceIn(0.08f, 0.92f),
                    facingRight = c.optBoolean("facingRight", true),
                    speed = c.optDouble("speed", 1.0).toFloat().coerceIn(0.4f, 2.0f),
                    intensity = c.optDouble("intensity", 1.0).toFloat().coerceIn(0.4f, 1.6f)
                ))
            }
        }
        val dlg = mutableListOf<AiDialogueInstruction>()
        json.optJSONArray("dialogue")?.let { arr ->
            for (i in 0 until arr.length()) {
                val d = arr.getJSONObject(i)
                dlg.add(AiDialogueInstruction(
                    characterName = d.getString("characterName"),
                    text = d.getString("text"),
                    startMs = d.optLong("startMs", 0L).coerceIn(0L, durationMs),
                    durationMs = d.optLong("durationMs", 2200L).coerceIn(500L, durationMs),
                    emotionTag = d.optString("emotionTag", "neutral")
                ))
            }
        }
        val props = mutableListOf<PropKind>()
        json.optJSONArray("props")?.let { arr ->
            for (i in 0 until arr.length()) {
                runCatching { PropKind.valueOf(arr.getString(i)) }.getOrNull()?.let { props.add(it) }
            }
        }
        return AiSceneDirective(
            summary = json.optString("summary", "Scene directed."),
            backgroundId = json.optString("backgroundId").takeIf { it.isNotBlank() },
            lighting = runCatching { LightingPreset.valueOf(json.optString("lighting")) }.getOrNull(),
            weatherFx = runCatching { WeatherFx.valueOf(json.optString("weatherFx")) }.getOrNull(),
            cameraShotLabel = json.optString("cameraShotLabel", "Medium Shot"),
            cameraZoom = json.optDouble("cameraZoom", 1.0).toFloat().coerceIn(0.75f, 2.2f),
            cameraPanX = json.optDouble("cameraPanX", 0.0).toFloat().coerceIn(-0.35f, 0.35f),
            newClips = clips,
            newDialogue = dlg,
            suggestedProps = props
        )
    }

    // 2. AI Character Blueprint Designer
    suspend fun designCharacter(prompt: String, preferredModel: String = "gemini-4-hydrogen"): CharacterModel {
        val schema = Schema.obj(
            properties = mapOf(
                "name" to Schema.string(),
                "description" to Schema.string(),
                "style" to Schema.enumeration(StudioStyle.entries.map { it.name }),
                "bodyType" to Schema.enumeration(BodyType.entries.map { it.name }),
                "hairStyle" to Schema.enumeration(HairStyle.entries.map { it.name }),
                "facialHair" to Schema.enumeration(FacialHairStyle.entries.map { it.name }),
                "hasGlasses" to Schema.boolean(),
                "noseScale" to Schema.double("0.7 to 1.4"),
                "eyeScale" to Schema.double("0.8 to 1.35"),
                "skinColorHex" to Schema.string("Hex like #E8B896"),
                "hairColorHex" to Schema.string("Hex like #1F1D24"),
                "shirtColorHex" to Schema.string("Hex like #2563EB"),
                "pantsColorHex" to Schema.string("Hex like #1E293B"),
                "shoesColorHex" to Schema.string("Hex like #472D20"),
                "voiceProfileName" to Schema.string()
            )
        )
        val json = streamJson(
            preferredModel, schema,
            "Design a reusable 2D cartoon character rig blueprint from this prompt: \"$prompt\""
        )
        fun parseHex(key: String, fallback: Long): Long = runCatching {
            val s = json.optString(key).removePrefix("#").trim()
            ("FF$s").toLong(16)
        }.getOrDefault(fallback)

        return CharacterModel(
            name = json.optString("name", "Hero").ifBlank { "Hero" },
            description = json.optString("description", prompt),
            style = runCatching { StudioStyle.valueOf(json.optString("style")) }.getOrDefault(StudioStyle.CARTOON_2D),
            bodyType = runCatching { BodyType.valueOf(json.optString("bodyType")) }.getOrDefault(BodyType.CLASSIC),
            hairStyle = runCatching { HairStyle.valueOf(json.optString("hairStyle")) }.getOrDefault(HairStyle.SHORT),
            facialHair = runCatching { FacialHairStyle.valueOf(json.optString("facialHair")) }.getOrDefault(FacialHairStyle.NONE),
            hasGlasses = json.optBoolean("hasGlasses", false),
            noseScale = json.optDouble("noseScale", 1.0).toFloat().coerceIn(0.7f, 1.45f),
            eyeScale = json.optDouble("eyeScale", 1.0).toFloat().coerceIn(0.75f, 1.35f),
            skinColorHex = parseHex("skinColorHex", 0xFFE8B896),
            hairColorHex = parseHex("hairColorHex", 0xFF1F1D24),
            shirtColorHex = parseHex("shirtColorHex", 0xFF2563EB),
            pantsColorHex = parseHex("pantsColorHex", 0xFF1E293B),
            shoesColorHex = parseHex("shoesColorHex", 0xFF472D20),
            voiceProfileName = json.optString("voiceProfileName", "Standard Cartoon Voice"),
            isAiGenerated = true
        )
    }

    // 3. AI Asymmetrical Facial Expression Generator
    suspend fun designExpression(prompt: String, preferredModel: String = "gemini-4-hydrogen"): FacialExpressionPreset {
        val schema = Schema.obj(
            properties = mapOf(
                "name" to Schema.string(),
                "category" to Schema.enumeration(ExpressionCategory.entries.map { it.name }),
                "leftBrowHeight" to Schema.double("-1.0 to 1.0"),
                "rightBrowHeight" to Schema.double("-1.0 to 1.0"),
                "leftBrowAngle" to Schema.double("-1.0 sad to 1.0 angry"),
                "rightBrowAngle" to Schema.double("-1.0 sad to 1.0 angry"),
                "leftEyeOpen" to Schema.double("0.0 to 1.4"),
                "rightEyeOpen" to Schema.double("0.0 to 1.4"),
                "pupilX" to Schema.double("-0.7 to 0.7"),
                "pupilY" to Schema.double("-0.6 to 0.6"),
                "pupilSize" to Schema.double("0.45 to 1.4"),
                "mouthShape" to Schema.enumeration(VisemeShape.entries.map { it.name }),
                "mouthCurve" to Schema.double("-1.0 frown to 1.0 smile"),
                "mouthOpen" to Schema.double("0.0 to 1.0"),
                "cheekBlush" to Schema.double("0.0 to 1.0"),
                "showTears" to Schema.boolean(),
                "showSweatDrop" to Schema.boolean(),
                "showAngerVein" to Schema.boolean(),
                "showSparkle" to Schema.boolean(),
                "showShadowForehead" to Schema.boolean()
            )
        )
        val json = streamJson(
            preferredModel, schema,
            "Translate this facial expression description into precise asymmetrical cartoon rig parameters: \"$prompt\""
        )
        return FacialExpressionPreset(
            id = "exp_ai_${System.currentTimeMillis() % 100000}",
            name = json.optString("name", "AI Expression"),
            category = runCatching { ExpressionCategory.valueOf(json.optString("category")) }.getOrDefault(ExpressionCategory.EXTRA),
            params = ExpressionParams(
                leftBrowHeight = json.optDouble("leftBrowHeight", 0.0).toFloat(),
                rightBrowHeight = json.optDouble("rightBrowHeight", 0.0).toFloat(),
                leftBrowAngle = json.optDouble("leftBrowAngle", 0.0).toFloat(),
                rightBrowAngle = json.optDouble("rightBrowAngle", 0.0).toFloat(),
                leftEyeOpen = json.optDouble("leftEyeOpen", 1.0).toFloat().coerceIn(0f, 1.4f),
                rightEyeOpen = json.optDouble("rightEyeOpen", 1.0).toFloat().coerceIn(0f, 1.4f),
                pupilX = json.optDouble("pupilX", 0.0).toFloat().coerceIn(-0.8f, 0.8f),
                pupilY = json.optDouble("pupilY", 0.0).toFloat().coerceIn(-0.6f, 0.6f),
                pupilSize = json.optDouble("pupilSize", 1.0).toFloat().coerceIn(0.4f, 1.45f),
                mouthShape = runCatching { VisemeShape.valueOf(json.optString("mouthShape")) }.getOrDefault(VisemeShape.SMILING),
                mouthCurve = json.optDouble("mouthCurve", 0.0).toFloat().coerceIn(-1f, 1f),
                mouthOpen = json.optDouble("mouthOpen", 0.0).toFloat().coerceIn(0f, 1f),
                cheekBlush = json.optDouble("cheekBlush", 0.0).toFloat().coerceIn(0f, 1f),
                showTears = json.optBoolean("showTears", false),
                showSweatDrop = json.optBoolean("showSweatDrop", false),
                showAngerVein = json.optBoolean("showAngerVein", false),
                showSparkle = json.optBoolean("showSparkle", false),
                showShadowForehead = json.optBoolean("showShadowForehead", false)
            ),
            tags = listOf("ai", "custom"),
            isCustom = true
        )
    }

    // 4. AI Script Analyzer (Modes A: Preserve, B: Improve, C: Adapt)
    suspend fun analyzeScript(
        rawScript: String,
        mode: ScriptProcessMode,
        preferredModel: String = "gemini-4-hydrogen"
    ): String {
        val instruction = when (mode) {
            ScriptProcessMode.PRESERVE -> "Preserve the user's exact words and dialogue verbatim. Only organize them clearly into SCENE headings, character cues, and action notes without changing any wording."
            ScriptProcessMode.IMPROVE -> "Polish pacing, clarity, and animation staging cues while keeping the exact meaning, characters, and tone of the original script."
            ScriptProcessMode.ADAPT -> "Adapt this prose/story into a clean, animation-ready 2D cartoon screenplay with INT/EXT scene headings, character names, facial emotion tags, and dialogue lines."
        }
        val text = runWithFallback(preferredModel, schema = null) { model ->
            val sb = StringBuilder()
            model.generateContentStream("$instruction\n\nSOURCE SCRIPT:\n$rawScript").collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }
        if (text.isBlank()) throw IllegalStateException("AI returned an empty screenplay.")
        return text
    }

    // 5. Real AI Connectivity Diagnostic Test
    suspend fun testConnectivity(preferredModel: String = "gemini-4-hydrogen"): Result<String> = runCatching {
        val model = textModel(preferredModel, ThinkingLevel.MINIMAL)
        val resp = withTimeout(12_000L) {
            model.generateContent("Reply with exactly: CONNECTED")
        }
        val txt = resp.text?.trim().orEmpty()
        if (txt.isEmpty()) error("Empty response from Firebase AI Logic.")
        "Connected to $preferredModel ($txt)"
    }
}
