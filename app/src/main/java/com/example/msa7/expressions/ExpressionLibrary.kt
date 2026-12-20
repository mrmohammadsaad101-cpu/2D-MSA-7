package com.example.msa7.expressions

import com.example.msa7.core.ExpressionCategory
import com.example.msa7.core.ExpressionParams
import com.example.msa7.core.FacialExpressionPreset
import com.example.msa7.core.VisemeShape

/**
 * Built-in library of 129 distinct, fully parameterized facial expression presets
 * spanning all 10 required emotional categories.
 */
object ExpressionLibrary {

    private fun e(
        id: String,
        name: String,
        cat: ExpressionCategory,
        lbh: Float = 0f,
        rbh: Float = lbh,
        lba: Float = 0f,
        rba: Float = lba,
        leo: Float = 1f,
        reo: Float = leo,
        px: Float = 0f,
        py: Float = 0f,
        ps: Float = 1f,
        mouth: VisemeShape = VisemeShape.CLOSED,
        mc: Float = 0f,
        mo: Float = 0f,
        jd: Float = 0f,
        blush: Float = 0f,
        tears: Boolean = false,
        heavyTears: Boolean = false,
        sweat: Boolean = false,
        vein: Boolean = false,
        sparkle: Boolean = false,
        shadow: Boolean = false,
        dizzy: Boolean = false,
        tags: List<String> = emptyList()
    ) = FacialExpressionPreset(
        id = id,
        name = name,
        category = cat,
        params = ExpressionParams(
            leftBrowHeight = lbh, rightBrowHeight = rbh,
            leftBrowAngle = lba, rightBrowAngle = rba,
            leftEyeOpen = leo, rightEyeOpen = reo,
            pupilX = px, pupilY = py, pupilSize = ps,
            mouthShape = mouth, mouthCurve = mc, mouthOpen = mo, jawDrop = jd,
            cheekBlush = blush, showTears = tears, heavyTears = heavyTears,
            showSweatDrop = sweat, showAngerVein = vein, showSparkle = sparkle,
            showShadowForehead = shadow, showDizzySpirals = dizzy
        ),
        tags = tags
    )

    val builtIn: List<FacialExpressionPreset> = listOf(
        // 1. HAPPINESS (20)
        e("exp_happy", "Happy", ExpressionCategory.HAPPINESS, lbh = 0.25f, leo = 1.0f, mouth = VisemeShape.SMILING, mc = 0.72f, blush = 0.15f, tags = listOf("joy", "positive")),
        e("exp_very_happy", "Very Happy", ExpressionCategory.HAPPINESS, lbh = 0.45f, leo = 0.85f, mouth = VisemeShape.TEETH_VISIBLE, mc = 0.95f, mo = 0.35f, blush = 0.3f, sparkle = true),
        e("exp_smiling", "Smiling", ExpressionCategory.HAPPINESS, lbh = 0.15f, leo = 0.95f, mouth = VisemeShape.SMILING, mc = 0.6f),
        e("exp_big_smile", "Big Smile", ExpressionCategory.HAPPINESS, lbh = 0.35f, leo = 0.9f, mouth = VisemeShape.TEETH_VISIBLE, mc = 1.0f, mo = 0.32f, blush = 0.2f),
        e("exp_gentle_smile", "Gentle Smile", ExpressionCategory.HAPPINESS, lbh = 0.08f, lba = -0.1f, leo = 0.78f, mouth = VisemeShape.SMILING, mc = 0.45f, blush = 0.18f),
        e("exp_laughing", "Laughing", ExpressionCategory.HAPPINESS, lbh = 0.4f, leo = 0.2f, mouth = VisemeShape.LAUGHING, mc = 1.0f, mo = 0.78f, jd = 0.55f, blush = 0.35f),
        e("exp_laughing_hard", "Laughing Hard", ExpressionCategory.HAPPINESS, lbh = 0.55f, lba = -0.15f, leo = 0.08f, mouth = VisemeShape.LAUGHING, mc = 1.0f, mo = 0.98f, jd = 0.8f, tears = true, blush = 0.45f),
        e("exp_chuckling", "Chuckling", ExpressionCategory.HAPPINESS, lbh = 0.2f, leo = 0.55f, mouth = VisemeShape.SMILING, mc = 0.75f, mo = 0.25f),
        e("exp_grinning", "Grinning", ExpressionCategory.HAPPINESS, lbh = 0.25f, lba = 0.2f, leo = 0.92f, mouth = VisemeShape.TEETH_VISIBLE, mc = 0.92f, mo = 0.24f),
        e("exp_excited", "Excited", ExpressionCategory.HAPPINESS, lbh = 0.7f, leo = 1.32f, ps = 1.3f, mouth = VisemeShape.WIDE_OPEN, mc = 0.9f, mo = 0.72f, jd = 0.5f, sparkle = true, blush = 0.28f),
        e("exp_delighted", "Delighted", ExpressionCategory.HAPPINESS, lbh = 0.5f, leo = 1.1f, ps = 1.2f, mouth = VisemeShape.SMILING, mc = 0.95f, mo = 0.4f, blush = 0.35f, sparkle = true),
        e("exp_cheerful", "Cheerful", ExpressionCategory.HAPPINESS, lbh = 0.32f, leo = 1.05f, mouth = VisemeShape.TEETH_VISIBLE, mc = 0.8f, mo = 0.25f, blush = 0.2f),
        e("exp_amused", "Amused", ExpressionCategory.HAPPINESS, lbh = 0.38f, rbh = 0.05f, lba = -0.1f, rba = 0.15f, leo = 0.82f, reo = 0.68f, mouth = VisemeShape.SMILING, mc = 0.68f),
        e("exp_proud", "Proud", ExpressionCategory.HAPPINESS, lbh = 0.3f, lba = 0.18f, leo = 0.6f, py = -0.2f, mouth = VisemeShape.SMILING, mc = 0.65f, sparkle = true),
        e("exp_satisfied", "Satisfied", ExpressionCategory.HAPPINESS, lbh = 0.12f, leo = 0.35f, mouth = VisemeShape.SMILING, mc = 0.55f),
        e("exp_relieved", "Relieved", ExpressionCategory.HAPPINESS, lbh = 0.2f, lba = -0.3f, leo = 0.42f, mouth = VisemeShape.SLIGHTLY_OPEN, mc = 0.42f, mo = 0.22f, sweat = true),
        e("exp_playful", "Playful", ExpressionCategory.HAPPINESS, lbh = 0.4f, rbh = 0.15f, leo = 1.05f, reo = 0.1f, px = 0.35f, mouth = VisemeShape.TONGUE_VISIBLE, mc = 0.8f, mo = 0.35f),
        e("exp_mischievous", "Mischievous", ExpressionCategory.HAPPINESS, lbh = 0.1f, lba = 0.55f, leo = 0.72f, px = 0.4f, ps = 0.82f, mouth = VisemeShape.TEETH_VISIBLE, mc = 0.88f, mo = 0.18f),
        e("exp_nervous_smile", "Nervous Smile", ExpressionCategory.HAPPINESS, lbh = 0.38f, lba = -0.45f, leo = 0.95f, px = 0.35f, ps = 0.8f, mouth = VisemeShape.TEETH_VISIBLE, mc = 0.45f, mo = 0.18f, sweat = true),
        e("exp_sarcastic_smile", "Sarcastic Smile", ExpressionCategory.HAPPINESS, lbh = 0.45f, rbh = -0.15f, lba = 0.15f, rba = 0.3f, leo = 0.55f, reo = 0.75f, px = 0.2f, mouth = VisemeShape.SMILING, mc = 0.48f),

        // 2. SADNESS (14)
        e("exp_sad", "Sad", ExpressionCategory.SADNESS, lbh = -0.1f, lba = -0.65f, leo = 0.72f, py = 0.28f, mouth = VisemeShape.FROWNING, mc = -0.7f),
        e("exp_very_sad", "Very Sad", ExpressionCategory.SADNESS, lbh = -0.18f, lba = -0.88f, leo = 0.6f, py = 0.38f, mouth = VisemeShape.FROWNING, mc = -0.92f, mo = 0.15f, tears = true),
        e("exp_crying", "Crying", ExpressionCategory.SADNESS, lbh = -0.05f, lba = -0.9f, leo = 0.45f, mouth = VisemeShape.CRYING, mc = -0.95f, mo = 0.68f, jd = 0.5f, tears = true, blush = 0.35f),
        e("exp_heavy_crying", "Heavy Crying", ExpressionCategory.SADNESS, lbh = 0.1f, lba = -1.0f, leo = 0.12f, mouth = VisemeShape.CRYING, mc = -1.0f, mo = 0.95f, jd = 0.8f, tears = true, heavyTears = true, blush = 0.55f),
        e("exp_tears_eyes", "Tears in Eyes", ExpressionCategory.SADNESS, lbh = 0.05f, lba = -0.68f, leo = 1.05f, ps = 1.25f, mouth = VisemeShape.LOWER_LIP, mc = -0.58f, tears = true),
        e("exp_disappointed", "Disappointed", ExpressionCategory.SADNESS, lbh = -0.25f, lba = -0.4f, leo = 0.58f, py = 0.35f, mouth = VisemeShape.FROWNING, mc = -0.6f),
        e("exp_heartbroken", "Heartbroken", ExpressionCategory.SADNESS, lbh = 0.0f, lba = -0.95f, leo = 0.82f, ps = 0.72f, mouth = VisemeShape.FROWNING, mc = -0.98f, mo = 0.3f, tears = true, shadow = true),
        e("exp_depressed", "Depressed", ExpressionCategory.SADNESS, lbh = -0.42f, lba = -0.32f, leo = 0.42f, py = 0.45f, ps = 0.75f, mouth = VisemeShape.FROWNING, mc = -0.55f, shadow = true),
        e("exp_lonely", "Lonely", ExpressionCategory.SADNESS, lbh = -0.15f, lba = -0.55f, leo = 0.68f, px = -0.35f, py = 0.25f, mouth = VisemeShape.FROWNING, mc = -0.42f),
        e("exp_sad_worried", "Worried Sad", ExpressionCategory.SADNESS, lbh = 0.18f, lba = -0.78f, leo = 0.95f, py = 0.15f, mouth = VisemeShape.FROWNING, mc = -0.62f, sweat = true),
        e("exp_melancholic", "Melancholic", ExpressionCategory.SADNESS, lbh = -0.12f, lba = -0.48f, leo = 0.62f, px = 0.28f, py = 0.25f, mouth = VisemeShape.CLOSED, mc = -0.35f),
        e("exp_pouting", "Pouting", ExpressionCategory.SADNESS, lbh = -0.2f, lba = 0.25f, leo = 0.85f, px = -0.3f, mouth = VisemeShape.ROUNDED, mc = -0.65f, blush = 0.25f),
        e("exp_holding_tears", "Holding Back Tears", ExpressionCategory.SADNESS, lbh = 0.12f, lba = -0.82f, leo = 0.92f, ps = 1.15f, mouth = VisemeShape.LOWER_LIP, mc = -0.35f, tears = true, blush = 0.3f),
        e("exp_emo_exhausted", "Emotionally Exhausted", ExpressionCategory.SADNESS, lbh = -0.35f, lba = -0.65f, leo = 0.3f, mouth = VisemeShape.SLIGHTLY_OPEN, mc = -0.68f, mo = 0.28f, shadow = true),

        // 3. ANGER (14)
        e("exp_angry", "Angry", ExpressionCategory.ANGER, lbh = -0.45f, lba = 0.78f, leo = 0.9f, ps = 0.85f, mouth = VisemeShape.FROWNING, mc = -0.82f, tags = listOf("mad", "upset")),
        e("exp_furious", "Furious", ExpressionCategory.ANGER, lbh = -0.65f, lba = 0.95f, leo = 1.12f, ps = 0.68f, mouth = VisemeShape.SHOUTING, mc = -0.95f, mo = 0.78f, jd = 0.6f, vein = true, blush = 0.35f),
        e("exp_extremely_furious", "Extremely Furious", ExpressionCategory.ANGER, lbh = -0.8f, lba = 1.0f, leo = 1.25f, ps = 0.52f, mouth = VisemeShape.SHOUTING, mc = -1.0f, mo = 1.0f, jd = 0.88f, vein = true, shadow = true, blush = 0.5f),
        e("exp_annoyed", "Annoyed", ExpressionCategory.ANGER, lbh = -0.25f, lba = 0.42f, leo = 0.62f, px = 0.22f, mouth = VisemeShape.CLOSED, mc = -0.42f),
        e("exp_irritated", "Irritated", ExpressionCategory.ANGER, lbh = -0.35f, lba = 0.55f, leo = 0.7f, mouth = VisemeShape.TEETH_VISIBLE, mc = -0.58f, mo = 0.2f, vein = true),
        e("exp_frustrated", "Frustrated", ExpressionCategory.ANGER, lbh = -0.3f, lba = 0.68f, leo = 0.38f, mouth = VisemeShape.TEETH_VISIBLE, mc = -0.78f, mo = 0.35f, sweat = true),
        e("exp_enraged", "Enraged", ExpressionCategory.ANGER, lbh = -0.72f, lba = 0.98f, leo = 1.2f, ps = 0.48f, mouth = VisemeShape.SHOUTING, mc = -1.0f, mo = 0.92f, jd = 0.75f, vein = true, shadow = true),
        e("exp_aggressive", "Aggressive", ExpressionCategory.ANGER, lbh = -0.58f, lba = 0.88f, leo = 0.95f, py = 0.1f, ps = 0.72f, mouth = VisemeShape.TEETH_VISIBLE, mc = -0.85f, mo = 0.42f),
        e("exp_scowling", "Scowling", ExpressionCategory.ANGER, lbh = -0.55f, lba = 0.72f, leo = 0.55f, mouth = VisemeShape.FROWNING, mc = -0.85f, shadow = true),
        e("exp_glaring", "Glaring", ExpressionCategory.ANGER, lbh = -0.5f, lba = 0.8f, leo = 0.78f, ps = 0.62f, px = 0.35f, mouth = VisemeShape.CLOSED, mc = -0.58f, shadow = true),
        e("exp_grinding_teeth", "Grinding Teeth", ExpressionCategory.ANGER, lbh = -0.48f, lba = 0.82f, leo = 0.45f, mouth = VisemeShape.TEETH_VISIBLE, mc = -0.65f, mo = 0.28f, vein = true),
        e("exp_suppressed_anger", "Suppressed Anger", ExpressionCategory.ANGER, lbh = -0.25f, lba = 0.62f, leo = 0.85f, mouth = VisemeShape.SMILING, mc = 0.32f, vein = true, sweat = true),
        e("exp_angry_smile", "Angry Smile", ExpressionCategory.ANGER, lbh = -0.45f, lba = 0.85f, leo = 0.72f, mouth = VisemeShape.TEETH_VISIBLE, mc = 0.78f, mo = 0.25f, vein = true),
        e("exp_disgusted_anger", "Disgusted Anger", ExpressionCategory.ANGER, lbh = -0.42f, rbh = -0.15f, lba = 0.82f, rba = 0.45f, leo = 0.52f, reo = 0.78f, mouth = VisemeShape.UPPER_TEETH, mc = -0.85f, mo = 0.32f),

        // 4. SURPRISE (10)
        e("exp_surprised", "Surprised", ExpressionCategory.SURPRISE, lbh = 0.82f, leo = 1.32f, ps = 0.72f, mouth = VisemeShape.ROUNDED, mo = 0.52f, jd = 0.35f),
        e("exp_extremely_surprised", "Extremely Surprised", ExpressionCategory.SURPRISE, lbh = 1.0f, leo = 1.4f, ps = 0.55f, mouth = VisemeShape.WIDE_OPEN, mo = 0.92f, jd = 0.75f),
        e("exp_shocked", "Shocked", ExpressionCategory.SURPRISE, lbh = 0.95f, leo = 1.38f, ps = 0.42f, mouth = VisemeShape.WIDE_OPEN, mo = 0.85f, jd = 0.7f, sweat = true, shadow = true),
        e("exp_astonished", "Astonished", ExpressionCategory.SURPRISE, lbh = 0.88f, leo = 1.35f, ps = 0.9f, mouth = VisemeShape.ROUNDED, mo = 0.65f, jd = 0.45f, sparkle = true),
        e("exp_stunned", "Stunned", ExpressionCategory.SURPRISE, lbh = 0.62f, leo = 1.28f, ps = 0.5f, mouth = VisemeShape.SLIGHTLY_OPEN, mo = 0.3f, jd = 0.25f),
        e("exp_confused_surprise", "Confused Surprise", ExpressionCategory.SURPRISE, lbh = 0.85f, rbh = 0.1f, lba = -0.25f, rba = 0.3f, leo = 1.3f, reo = 0.85f, mouth = VisemeShape.ROUNDED, mo = 0.42f),
        e("exp_realization", "Unexpected Realization", ExpressionCategory.SURPRISE, lbh = 0.75f, leo = 1.25f, py = -0.15f, mouth = VisemeShape.SLIGHTLY_OPEN, mo = 0.38f, sparkle = true),
        e("exp_jaw_dropped", "Jaw Dropped", ExpressionCategory.SURPRISE, lbh = 0.92f, leo = 1.36f, ps = 0.58f, mouth = VisemeShape.WIDE_OPEN, mo = 1.0f, jd = 1.0f),
        e("exp_eyes_widened", "Eyes Widened", ExpressionCategory.SURPRISE, lbh = 0.85f, leo = 1.4f, ps = 0.65f, mouth = VisemeShape.CLOSED, mc = -0.1f),
        e("exp_startled", "Startled", ExpressionCategory.SURPRISE, lbh = 0.78f, lba = -0.35f, leo = 1.32f, ps = 0.52f, mouth = VisemeShape.SHOUTING, mo = 0.62f, jd = 0.42f, sweat = true),

        // 5. FEAR (10)
        e("exp_scared", "Scared", ExpressionCategory.FEAR, lbh = 0.55f, lba = -0.78f, leo = 1.25f, ps = 0.55f, mouth = VisemeShape.ROUNDED, mc = -0.68f, mo = 0.48f, sweat = true),
        e("exp_terrified", "Terrified", ExpressionCategory.FEAR, lbh = 0.75f, lba = -0.95f, leo = 1.38f, ps = 0.38f, mouth = VisemeShape.SHOUTING, mc = -0.92f, mo = 0.9f, jd = 0.75f, sweat = true, shadow = true),
        e("exp_panicking", "Panicking", ExpressionCategory.FEAR, lbh = 0.8f, lba = -0.88f, leo = 1.34f, px = 0.3f, ps = 0.45f, mouth = VisemeShape.CRYING, mc = -0.85f, mo = 0.82f, sweat = true),
        e("exp_nervous", "Nervous", ExpressionCategory.FEAR, lbh = 0.38f, lba = -0.58f, leo = 0.95f, px = 0.42f, ps = 0.78f, mouth = VisemeShape.LOWER_LIP, mc = -0.35f, sweat = true),
        e("exp_anxious", "Anxious", ExpressionCategory.FEAR, lbh = 0.42f, lba = -0.72f, leo = 1.1f, ps = 0.7f, mouth = VisemeShape.FROWNING, mc = -0.55f, mo = 0.22f, sweat = true),
        e("exp_worried", "Worried", ExpressionCategory.FEAR, lbh = 0.28f, lba = -0.68f, leo = 0.98f, py = 0.1f, mouth = VisemeShape.FROWNING, mc = -0.52f),
        e("exp_fear_suspicious", "Suspicious Fear", ExpressionCategory.FEAR, lbh = -0.15f, rbh = 0.25f, lba = 0.35f, rba = -0.25f, leo = 0.65f, px = -0.55f, mouth = VisemeShape.LOWER_LIP, mc = -0.32f, shadow = true),
        e("exp_paranoid", "Paranoid", ExpressionCategory.FEAR, lbh = 0.48f, rbh = -0.12f, lba = -0.6f, rba = 0.45f, leo = 1.25f, reo = 0.92f, px = -0.6f, ps = 0.45f, mouth = VisemeShape.TEETH_VISIBLE, mc = -0.45f, sweat = true, shadow = true),
        e("exp_uncomfortable", "Uncomfortable", ExpressionCategory.FEAR, lbh = 0.15f, lba = -0.38f, leo = 0.72f, px = 0.45f, py = 0.18f, mouth = VisemeShape.LOWER_LIP, mc = -0.3f, sweat = true),
        e("exp_shivering_fear", "Shivering Fear", ExpressionCategory.FEAR, lbh = 0.62f, lba = -0.9f, leo = 1.18f, ps = 0.42f, mouth = VisemeShape.TEETH_VISIBLE, mc = -0.82f, mo = 0.32f, sweat = true, shadow = true),

        // 6. DISGUST (6)
        e("exp_disgusted", "Disgusted", ExpressionCategory.DISGUST, lbh = -0.25f, rbh = 0.15f, lba = 0.52f, rba = 0.22f, leo = 0.6f, reo = 0.48f, mouth = VisemeShape.UPPER_TEETH, mc = -0.78f, mo = 0.25f),
        e("exp_ext_disgusted", "Extremely Disgusted", ExpressionCategory.DISGUST, lbh = -0.42f, lba = 0.72f, leo = 0.38f, mouth = VisemeShape.TONGUE_VISIBLE, mc = -0.95f, mo = 0.55f, shadow = true),
        e("exp_repulsed", "Repulsed", ExpressionCategory.DISGUST, lbh = -0.35f, lba = 0.65f, leo = 0.55f, px = -0.38f, mouth = VisemeShape.FROWNING, mc = -0.92f, mo = 0.32f),
        e("exp_unimpressed", "Unimpressed", ExpressionCategory.DISGUST, lbh = -0.1f, lba = 0.08f, leo = 0.46f, px = 0.0f, mouth = VisemeShape.CLOSED, mc = -0.28f),
        e("exp_unpleasant", "Annoyed Disgust", ExpressionCategory.DISGUST, lbh = -0.28f, rbh = 0.08f, lba = 0.45f, leo = 0.52f, reo = 0.68f, mouth = VisemeShape.LOWER_LIP, mc = -0.55f),
        e("exp_grossed_out", "Grossed Out", ExpressionCategory.DISGUST, lbh = -0.18f, lba = -0.42f, leo = 0.22f, mouth = VisemeShape.CRYING, mc = -0.88f, mo = 0.48f, sweat = true),

        // 7. THINKING & INTELLIGENCE (14)
        e("exp_thinking", "Thinking", ExpressionCategory.THINKING, lbh = 0.35f, rbh = -0.15f, lba = -0.12f, rba = 0.35f, leo = 0.85f, reo = 0.78f, px = 0.38f, py = -0.42f, mouth = VisemeShape.CLOSED, mc = -0.1f),
        e("exp_deep_thinking", "Deeply Thinking", ExpressionCategory.THINKING, lbh = -0.2f, lba = 0.4f, leo = 0.55f, py = -0.28f, mouth = VisemeShape.LOWER_LIP, mc = -0.22f, shadow = true),
        e("exp_concentrating", "Concentrating", ExpressionCategory.THINKING, lbh = -0.32f, lba = 0.5f, leo = 0.75f, ps = 0.88f, mouth = VisemeShape.CLOSED, mc = -0.12f),
        e("exp_calculating", "Calculating", ExpressionCategory.THINKING, lbh = 0.1f, rbh = -0.22f, lba = 0.18f, rba = 0.48f, leo = 0.68f, px = -0.42f, py = -0.35f, mouth = VisemeShape.SLIGHTLY_OPEN, mc = 0.05f),
        e("exp_remembering", "Remembering", ExpressionCategory.THINKING, lbh = 0.45f, lba = -0.18f, leo = 0.92f, px = 0.45f, py = -0.48f, mouth = VisemeShape.SLIGHTLY_OPEN, mc = 0.2f),
        e("exp_curious", "Curious", ExpressionCategory.THINKING, lbh = 0.62f, rbh = 0.18f, lba = -0.12f, rba = 0.05f, leo = 1.18f, ps = 1.18f, mouth = VisemeShape.ROUNDED, mo = 0.22f),
        e("exp_doubtful", "Doubtful", ExpressionCategory.THINKING, lbh = 0.55f, rbh = -0.25f, lba = 0.05f, rba = 0.42f, leo = 0.78f, reo = 0.58f, px = 0.35f, mouth = VisemeShape.CLOSED, mc = -0.3f),
        e("exp_questioning", "Questioning", ExpressionCategory.THINKING, lbh = 0.68f, rbh = -0.1f, lba = -0.15f, rba = 0.22f, leo = 1.05f, reo = 0.85f, mouth = VisemeShape.ROUNDED, mo = 0.28f),
        e("exp_realizing", "Realizing Something", ExpressionCategory.THINKING, lbh = 0.7f, leo = 1.22f, ps = 1.1f, mouth = VisemeShape.SLIGHTLY_OPEN, mc = 0.28f, mo = 0.3f, sparkle = true),
        e("exp_having_idea", "Having an Idea", ExpressionCategory.THINKING, lbh = 0.62f, leo = 1.18f, py = -0.25f, mouth = VisemeShape.SMILING, mc = 0.75f, mo = 0.2f, sparkle = true),
        e("exp_understanding", "Understanding", ExpressionCategory.THINKING, lbh = 0.28f, leo = 0.88f, mouth = VisemeShape.SMILING, mc = 0.42f),
        e("exp_confused", "Confused", ExpressionCategory.THINKING, lbh = 0.48f, rbh = -0.22f, lba = -0.35f, rba = 0.38f, leo = 1.1f, reo = 0.76f, px = -0.22f, mouth = VisemeShape.ROUNDED, mc = -0.25f, mo = 0.28f),
        e("exp_puzzled", "Puzzled", ExpressionCategory.THINKING, lbh = 0.4f, rbh = -0.3f, lba = -0.22f, rba = 0.45f, leo = 0.82f, reo = 0.98f, mouth = VisemeShape.LOWER_LIP, mc = -0.28f),
        e("exp_suspicious", "Suspicious", ExpressionCategory.THINKING, lbh = 0.42f, rbh = -0.32f, lba = 0.12f, rba = 0.62f, leo = 0.48f, reo = 0.6f, px = 0.55f, ps = 0.72f, mouth = VisemeShape.CLOSED, mc = -0.22f),

        // 8. SOCIAL EXPRESSIONS (16)
        e("exp_polite_smile", "Polite Smile", ExpressionCategory.SOCIAL, lbh = 0.1f, leo = 0.9f, mouth = VisemeShape.SMILING, mc = 0.38f),
        e("exp_fake_smile", "Fake Smile", ExpressionCategory.SOCIAL, lbh = 0.05f, lba = -0.2f, leo = 0.78f, ps = 0.85f, mouth = VisemeShape.TEETH_VISIBLE, mc = 0.62f, mo = 0.15f, sweat = true),
        e("exp_social_sarcastic", "Dry Sarcasm", ExpressionCategory.SOCIAL, lbh = -0.15f, rbh = 0.48f, lba = 0.22f, rba = -0.12f, leo = 0.52f, reo = 0.78f, mouth = VisemeShape.SMILING, mc = 0.42f),
        e("exp_embarrassed", "Embarrassed", ExpressionCategory.SOCIAL, lbh = 0.25f, lba = -0.45f, leo = 0.72f, px = -0.38f, py = 0.22f, mouth = VisemeShape.SMILING, mc = 0.3f, blush = 0.85f, sweat = true),
        e("exp_shy", "Shy", ExpressionCategory.SOCIAL, lbh = 0.18f, lba = -0.32f, leo = 0.68f, px = -0.25f, py = 0.32f, mouth = VisemeShape.SMILING, mc = 0.35f, blush = 0.72f),
        e("exp_flirting", "Flirting", ExpressionCategory.SOCIAL, lbh = 0.38f, rbh = 0.15f, leo = 0.8f, reo = 0.1f, px = 0.25f, mouth = VisemeShape.SMILING, mc = 0.7f, blush = 0.45f, sparkle = true),
        e("exp_friendly", "Friendly", ExpressionCategory.SOCIAL, lbh = 0.25f, leo = 1.02f, mouth = VisemeShape.SMILING, mc = 0.68f, mo = 0.15f, blush = 0.15f),
        e("exp_disrespectful", "Disrespectful", ExpressionCategory.SOCIAL, lbh = -0.22f, lba = 0.38f, leo = 0.48f, py = -0.28f, mouth = VisemeShape.SMILING, mc = -0.35f),
        e("exp_condescending", "Condescending", ExpressionCategory.SOCIAL, lbh = 0.35f, rbh = -0.08f, leo = 0.45f, py = 0.25f, mouth = VisemeShape.SMILING, mc = 0.45f),
        e("exp_smug", "Smug", ExpressionCategory.SOCIAL, lbh = 0.42f, rbh = -0.15f, lba = 0.12f, rba = 0.32f, leo = 0.56f, reo = 0.68f, px = 0.25f, mouth = VisemeShape.SMILING, mc = 0.72f),
        e("exp_arrogant", "Arrogant", ExpressionCategory.SOCIAL, lbh = 0.28f, lba = 0.28f, leo = 0.42f, py = 0.25f, mouth = VisemeShape.CLOSED, mc = 0.52f),
        e("exp_innocent", "Innocent", ExpressionCategory.SOCIAL, lbh = 0.32f, lba = -0.35f, leo = 1.24f, ps = 1.32f, mouth = VisemeShape.SLIGHTLY_OPEN, mc = 0.35f, sparkle = true, blush = 0.22f),
        e("exp_guilty", "Guilty", ExpressionCategory.SOCIAL, lbh = 0.2f, lba = -0.58f, leo = 0.7f, px = 0.52f, py = 0.2f, mouth = VisemeShape.LOWER_LIP, mc = -0.28f, sweat = true),
        e("exp_lying", "Lying", ExpressionCategory.SOCIAL, lbh = 0.35f, rbh = 0.08f, leo = 0.85f, reo = 0.58f, px = 0.65f, mouth = VisemeShape.SMILING, mc = 0.45f, sweat = true),
        e("exp_pretending", "Pretending Happy", ExpressionCategory.SOCIAL, lbh = -0.12f, lba = 0.42f, leo = 0.68f, px = 0.4f, ps = 0.8f, mouth = VisemeShape.TEETH_VISIBLE, mc = 0.82f, mo = 0.18f, sweat = true),
        e("exp_awkward_smile", "Awkward Smile", ExpressionCategory.SOCIAL, lbh = 0.22f, lba = -0.35f, leo = 0.82f, px = -0.32f, mouth = VisemeShape.TEETH_VISIBLE, mc = 0.35f, mo = 0.22f, sweat = true, blush = 0.25f),

        // 9. PHYSICAL STATES (11)
        e("exp_sleepy", "Sleepy", ExpressionCategory.PHYSICAL, lbh = -0.15f, lba = -0.22f, leo = 0.28f, py = 0.3f, mouth = VisemeShape.ROUNDED, mo = 0.35f),
        e("exp_exhausted", "Exhausted", ExpressionCategory.PHYSICAL, lbh = -0.25f, lba = -0.55f, leo = 0.32f, mouth = VisemeShape.WIDE_OPEN, mc = -0.42f, mo = 0.6f, sweat = true, shadow = true),
        e("exp_bored", "Bored", ExpressionCategory.PHYSICAL, lbh = -0.12f, leo = 0.4f, px = -0.25f, py = 0.2f, mouth = VisemeShape.CLOSED, mc = -0.25f),
        e("exp_sick", "Sick / Nauseous", ExpressionCategory.PHYSICAL, lbh = -0.2f, lba = -0.55f, leo = 0.42f, mouth = VisemeShape.FROWNING, mc = -0.68f, mo = 0.2f, sweat = true, shadow = true),
        e("exp_dizzy", "Dizzy", ExpressionCategory.PHYSICAL, lbh = 0.3f, rbh = -0.22f, leo = 1.0f, mouth = VisemeShape.ROUNDED, mo = 0.4f, dizzy = true),
        e("exp_in_pain", "In Pain", ExpressionCategory.PHYSICAL, lbh = -0.4f, lba = -0.75f, leo = 0.1f, mouth = VisemeShape.TEETH_VISIBLE, mc = -0.85f, mo = 0.48f, sweat = true),
        e("exp_unconscious", "Unconscious", ExpressionCategory.PHYSICAL, lbh = -0.1f, leo = 0.0f, mouth = VisemeShape.SLIGHTLY_OPEN, mc = -0.2f, mo = 0.28f),
        e("exp_relaxed", "Relaxed", ExpressionCategory.PHYSICAL, lbh = 0.05f, leo = 0.35f, mouth = VisemeShape.SMILING, mc = 0.38f),
        e("exp_calm", "Calm", ExpressionCategory.PHYSICAL, lbh = 0.0f, leo = 0.85f, mouth = VisemeShape.SMILING, mc = 0.22f),
        e("exp_determined", "Determined", ExpressionCategory.PHYSICAL, lbh = -0.35f, lba = 0.58f, leo = 0.88f, ps = 0.92f, mouth = VisemeShape.CLOSED, mc = 0.18f, sparkle = true),
        e("exp_focused", "Focused", ExpressionCategory.PHYSICAL, lbh = -0.25f, lba = 0.42f, leo = 0.82f, ps = 0.86f, mouth = VisemeShape.CLOSED, mc = 0.0f),

        // 10. ADDITIONAL & MIXED EMOTIONS (14)
        e("exp_jealous", "Jealous", ExpressionCategory.EXTRA, lbh = -0.28f, rbh = 0.15f, lba = 0.6f, leo = 0.58f, px = 0.6f, mouth = VisemeShape.LOWER_LIP, mc = -0.58f, shadow = true),
        e("exp_envy", "Envious", ExpressionCategory.EXTRA, lbh = -0.18f, lba = 0.48f, leo = 0.72f, px = 0.55f, mouth = VisemeShape.FROWNING, mc = -0.45f),
        e("exp_admiration", "Admiration", ExpressionCategory.EXTRA, lbh = 0.48f, leo = 1.2f, ps = 1.35f, mouth = VisemeShape.SLIGHTLY_OPEN, mc = 0.68f, mo = 0.22f, blush = 0.35f, sparkle = true),
        e("exp_gratitude", "Gratitude", ExpressionCategory.EXTRA, lbh = 0.28f, lba = -0.38f, leo = 0.48f, mouth = VisemeShape.SMILING, mc = 0.78f, blush = 0.3f, tears = true),
        e("exp_disbelief", "Disbelief", ExpressionCategory.EXTRA, lbh = 0.78f, rbh = -0.18f, lba = -0.1f, rba = 0.35f, leo = 1.25f, reo = 0.68f, mouth = VisemeShape.ROUNDED, mc = -0.35f, mo = 0.38f),
        e("exp_hesitation", "Hesitation", ExpressionCategory.EXTRA, lbh = 0.18f, lba = -0.48f, leo = 0.88f, px = -0.4f, mouth = VisemeShape.LOWER_LIP, mc = -0.28f, sweat = true),
        e("exp_triumph", "Triumph", ExpressionCategory.EXTRA, lbh = 0.52f, lba = 0.25f, leo = 1.05f, mouth = VisemeShape.LAUGHING, mc = 1.0f, mo = 0.62f, sparkle = true),
        e("exp_hope", "Hopeful", ExpressionCategory.EXTRA, lbh = 0.45f, lba = -0.25f, leo = 1.18f, py = -0.25f, ps = 1.25f, mouth = VisemeShape.SMILING, mc = 0.58f, sparkle = true),
        e("exp_awe", "In Awe", ExpressionCategory.EXTRA, lbh = 0.75f, leo = 1.32f, ps = 1.3f, mouth = VisemeShape.ROUNDED, mo = 0.48f, sparkle = true),
        e("exp_nostalgic", "Nostalgic", ExpressionCategory.EXTRA, lbh = 0.15f, lba = -0.35f, leo = 0.62f, px = 0.25f, py = -0.2f, mouth = VisemeShape.SMILING, mc = 0.35f, blush = 0.18f),
        e("exp_misunderstood", "Misunderstood", ExpressionCategory.EXTRA, lbh = 0.08f, lba = -0.62f, leo = 0.76f, px = -0.35f, mouth = VisemeShape.FROWNING, mc = -0.58f),
        e("exp_suspicious_happy", "Suspicious + Happy", ExpressionCategory.EXTRA, lbh = 0.32f, rbh = -0.28f, lba = -0.05f, rba = 0.55f, leo = 0.52f, reo = 0.7f, px = 0.45f, mouth = VisemeShape.SMILING, mc = 0.72f),
        e("exp_shocked_laugh", "Shocked Laugh", ExpressionCategory.EXTRA, lbh = 0.82f, leo = 1.28f, ps = 0.75f, mouth = VisemeShape.LAUGHING, mc = 0.9f, mo = 0.82f, jd = 0.6f, sweat = true),
        e("exp_bittersweet", "Bittersweet", ExpressionCategory.EXTRA, lbh = 0.12f, lba = -0.58f, leo = 0.68f, mouth = VisemeShape.SMILING, mc = 0.4f, tears = true)
    )

    fun findById(id: String, custom: List<FacialExpressionPreset> = emptyList()): FacialExpressionPreset =
        custom.firstOrNull { it.id == id }
            ?: builtIn.firstOrNull { it.id == id }
            ?: builtIn.first()
}
