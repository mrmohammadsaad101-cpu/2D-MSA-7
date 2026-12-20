package com.example.msa7.ai

import com.example.msa7.audio.LipSyncEngine
import com.example.msa7.core.BackgroundAsset
import com.example.msa7.core.CameraKeyframe
import com.example.msa7.core.CameraState
import com.example.msa7.core.CharacterModel
import com.example.msa7.core.CharacterTimelineClip
import com.example.msa7.core.DialogueLine
import com.example.msa7.core.EasingCurve
import com.example.msa7.core.LightingPreset
import com.example.msa7.core.PropKind
import com.example.msa7.core.SceneCharacterInstance
import com.example.msa7.core.SceneModel
import com.example.msa7.core.SceneProp
import com.example.msa7.core.WeatherFx

/**
 * Deterministic Offline Script-to-Timeline Assembler (works with ZERO internet!).
 * Converts structured or plain-text screenplay lines (EN or AR) into an editable scene
 * with matched characters, backgrounds, actions, expressions, dialogue, lip-sync timing,
 * and automatic cinematic camera shot cuts (Establishing Wide -> Two-Shot -> Speaker Close-Up).
 */
object ScriptToSceneEngine {

    fun assembleScene(
        scriptText: String,
        baseScene: SceneModel,
        cast: List<CharacterModel>,
        backgrounds: List<BackgroundAsset>
    ): SceneModel {
        val lines = scriptText.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.isEmpty() || cast.isEmpty()) return baseScene

        val lowerAll = scriptText.lowercase()
        val chosenBg = when {
            listOf("night", "rooftop", "moon", "ليل", "سطح").any { it in lowerAll } ->
                backgrounds.firstOrNull { it.id.contains("night") }?.id ?: baseScene.backgroundId
            listOf("street", "cafe", "outside", "ext", "شارع", "مقهى").any { it in lowerAll } ->
                backgrounds.firstOrNull { it.id.contains("street") }?.id ?: baseScene.backgroundId
            listOf("room", "living", "house", "int", "غرفة", "منزل", "بيت").any { it in lowerAll } ->
                backgrounds.firstOrNull { it.id.contains("living") }?.id ?: baseScene.backgroundId
            else -> baseScene.backgroundId
        }
        val lighting = when {
            listOf("night", "dark", "ليل", "مظلم").any { it in lowerAll } -> LightingPreset.NIGHT
            listOf("sunset", "golden", "غروب").any { it in lowerAll } -> LightingPreset.WARM_SUNSET
            listOf("dramatic", "fight", "angry", "غاضب").any { it in lowerAll } -> LightingPreset.DRAMATIC
            else -> LightingPreset.DAYLIGHT
        }
        val weather = when {
            listOf("rain", "storm", "مطر").any { it in lowerAll } -> WeatherFx.RAIN
            listOf("snow", "winter", "ثلج").any { it in lowerAll } -> WeatherFx.SNOW
            listOf("sparkle", "magic", "celebrat", "فرح", "احتفال").any { it in lowerAll } -> WeatherFx.SPARKLES
            else -> WeatherFx.NONE
        }

        val stagedChars = mutableListOf<SceneCharacterInstance>()
        val clips = mutableListOf<CharacterTimelineClip>()
        val dialogue = mutableListOf<DialogueLine>()
        val cameraKeys = mutableListOf<CameraKeyframe>()
        val props = mutableListOf<SceneProp>()

        // Establishing shot keyframe
        cameraKeys.add(
            CameraKeyframe(
                timeMs = 0L,
                state = CameraState(zoom = 1.0f, panX = 0f, panY = 0f, shotLabel = "Wide Establishing"),
                easing = EasingCurve.EASE_IN_OUT
            )
        )

        var cursorMs = 0L
        fun ensureStaged(c: CharacterModel): SceneCharacterInstance {
            stagedChars.firstOrNull { it.characterId == c.id }?.let { return it }
            val slot = stagedChars.size
            val x = when (slot) {
                0 -> 0.28f
                1 -> 0.72f
                else -> (0.20f + slot * 0.18f).coerceIn(0.16f, 0.86f)
            }
            val inst = SceneCharacterInstance(
                characterId = c.id,
                x = x,
                y = 0.84f,
                scale = 0.95f,
                facingRight = slot % 2 == 0,
                zOrder = slot + 1
            )
            stagedChars.add(inst)
            return inst
        }

        val dialogueRegex = Regex("^([A-Za-z\\u0600-\\u06FF ]{2,22})(?:\\(([^)]+)\\))?\\s*:\\s*(.+)$")

        for (line in lines) {
            if (line.startsWith("EPISODE", true) || line.startsWith("SCENE", true)) continue
            val m = dialogueRegex.matchEntire(line)
            if (m != null) {
                val speakerRaw = m.groupValues[1].trim()
                val emotionHint = m.groupValues[2].trim().lowercase()
                val spoken = m.groupValues[3].trim()
                val char = cast.firstOrNull { it.name.equals(speakerRaw, true) }
                    ?: cast.firstOrNull { speakerRaw.contains(it.name, true) }
                    ?: cast.first()
                val inst = ensureStaged(char)
                val dur = LipSyncEngine.estimateDurationMs(spoken)
                val expr = matchExpression(emotionHint.ifBlank { spoken })
                val act = matchAction(emotionHint.ifBlank { spoken }, isDialogue = true)

                dialogue.add(DialogueLine(characterId = char.id, text = spoken, startMs = cursorMs, durationMs = dur, emotionTag = emotionHint.ifBlank { "auto" }))
                clips.add(
                    CharacterTimelineClip(
                        characterId = char.id,
                        actionId = act,
                        expressionId = expr,
                        startMs = cursorMs,
                        endMs = cursorMs + dur,
                        startX = inst.x,
                        endX = inst.x,
                        facingRight = inst.facingRight,
                        easing = EasingCurve.EASE_IN_OUT
                    )
                )
                // Auto speaker close-up camera cut!
                val panToward = ((inst.x - 0.5f) * 0.55f).coerceIn(-0.28f, 0.28f)
                cameraKeys.add(
                    CameraKeyframe(
                        timeMs = cursorMs + 120L,
                        state = CameraState(zoom = 1.48f, panX = panToward, panY = -0.06f, shotLabel = "Close-Up ${char.name}"),
                        easing = EasingCurve.EASE_IN_OUT
                    )
                )
                cursorMs += dur + 200L
            } else {
                // Stage direction / action beat
                val low = line.lowercase()
                val char = cast.firstOrNull { low.contains(it.name.lowercase()) } ?: cast.first()
                val inst = ensureStaged(char)
                val act = matchAction(low, isDialogue = false)
                val expr = matchExpression(low)
                val dur = 2400L
                val isMove = act.startsWith("act_walk") || act.startsWith("act_run")
                val endX = if (isMove) {
                    if (inst.x < 0.5f) 0.44f else 0.56f
                } else inst.x
                clips.add(
                    CharacterTimelineClip(
                        characterId = char.id,
                        actionId = act,
                        expressionId = expr,
                        startMs = cursorMs,
                        endMs = cursorMs + dur,
                        startX = if (isMove) (if (inst.facingRight) 0.14f else 0.86f) else inst.x,
                        endX = endX,
                        facingRight = inst.facingRight,
                        easing = if (act.startsWith("act_jump")) EasingCurve.OVERSHOOT else EasingCurve.EASE_IN_OUT
                    )
                )
                detectProp(low)?.let { pk ->
                    if (props.none { it.kind == pk }) {
                        props.add(SceneProp(kind = pk, attachedCharacterId = char.id, attachedHand = "R"))
                    }
                }
                cursorMs += dur
            }
        }

        if (stagedChars.isEmpty()) ensureStaged(cast.first())
        val finalDuration = cursorMs.coerceIn(4000L, 60_000L)

        // Closing wide shot
        cameraKeys.add(
            CameraKeyframe(
                timeMs = (finalDuration - 400L).coerceAtLeast(0L),
                state = CameraState(zoom = 1.0f, panX = 0f, panY = 0f, shotLabel = "Closing Wide"),
                easing = EasingCurve.EASE_OUT
            )
        )

        return baseScene.copy(
            backgroundId = chosenBg,
            lighting = lighting,
            weatherFx = weather,
            durationMs = finalDuration,
            characters = stagedChars,
            clips = clips,
            dialogue = dialogue,
            cameraKeyframes = cameraKeys,
            props = if (props.isNotEmpty()) props else baseScene.props
        )
    }

    private fun matchExpression(text: String): String {
        val t = text.lowercase()
        return when {
            listOf("furious", "rage", "غضب شديد").any { it in t } -> "exp_furious"
            listOf("angry", "mad", "shout", "غاضب", "يصرخ").any { it in t } -> "exp_angry"
            listOf("cry", "sob", "tears", "يبكي", "دموع").any { it in t } -> "exp_crying"
            listOf("sad", "disappoint", "حزين").any { it in t } -> "exp_sad"
            listOf("laugh", "hilarious", "يضحك").any { it in t } -> "exp_laughing"
            listOf("shock", "gasp", "مصدوم").any { it in t } -> "exp_shocked"
            listOf("surpris", "whoa", "مفاجئ").any { it in t } -> "exp_surprised"
            listOf("scared", "fear", "afraid", "خائف").any { it in t } -> "exp_scared"
            listOf("think", "wonder", "يفكر").any { it in t } -> "exp_thinking"
            listOf("suspicious", "doubt", "مشكوك").any { it in t } -> "exp_suspicious"
            listOf("excit", "awesome", "yay", "متحمس").any { it in t } -> "exp_excited"
            listOf("smile", "happy", "glad", "morning", "سعيد", "صباح").any { it in t } -> "exp_happy"
            else -> "exp_smiling"
        }
    }

    private fun matchAction(text: String, isDialogue: Boolean): String {
        val t = text.lowercase()
        return when {
            listOf("run", "sprint", "يجري", "يركض").any { it in t } -> "act_run_normal"
            listOf("walk", "enter", "يمشي", "يدخل").any { it in t } -> "act_walk_normal"
            listOf("wave", "hello", "hi", "bye", "يلوح", "مرحبا").any { it in t } -> "act_wave"
            listOf("jump", "leap", "يقفز").any { it in t } -> "act_jump_high"
            listOf("dance", "party", "يرقص").any { it in t } -> "act_dance_happy"
            listOf("sit", "sofa", "chair", "يجلس").any { it in t } -> "act_sit_normal"
            listOf("punch", "hit", "fight", "يضرب").any { it in t } -> "act_punch"
            listOf("kick", "يركل").any { it in t } -> "act_kick"
            listOf("clap", "applaud", "يصفق").any { it in t } -> "act_clap"
            listOf("point", "يشير").any { it in t } -> "act_point"
            listOf("cry", "sob", "يبكي").any { it in t } -> "act_emo_cry"
            listOf("shout", "yell", "يصرخ").any { it in t } -> "act_emo_shout"
            listOf("shake hand", "handshake", "يصافح").any { it in t } -> "act_int_handshake"
            listOf("hug", "يعانق").any { it in t } -> "act_int_hug"
            isDialogue -> "act_idle_shift"
            else -> "act_idle_breathe"
        }
    }

    private fun detectProp(text: String): PropKind? = when {
        listOf("phone", "mobile", "هاتف").any { it in text } -> PropKind.PHONE
        listOf("coffee", "cup", "tea", "قهوة", "كوب").any { it in text } -> PropKind.COFFEE_CUP
        listOf("bag", "backpack", "حقيبة").any { it in text } -> PropKind.BAG
        listOf("book", "notebook", "كتاب").any { it in text } -> PropKind.BOOK
        listOf("laptop", "computer", "لابتوب").any { it in text } -> PropKind.LAPTOP
        listOf("guitar", "جيتار").any { it in text } -> PropKind.GUITAR
        listOf("ball", "كرة").any { it in text } -> PropKind.BALL
        else -> null
    }
}
