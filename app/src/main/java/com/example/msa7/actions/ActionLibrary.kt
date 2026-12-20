package com.example.msa7.actions

import com.example.msa7.core.ActionCategory
import com.example.msa7.core.ActionMotionKind
import com.example.msa7.core.ActionPreset
import com.example.msa7.core.BonePose
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Built-in library of 160+ distinct procedural skeletal animation presets
 * across all 12 required categories, plus a real-time parametric bone pose evaluator.
 */
object ActionLibrary {

    private fun a(
        id: String,
        name: String,
        cat: ActionCategory,
        kind: ActionMotionKind,
        dur: Long = 1600L,
        speed: Float = 1.0f,
        intensity: Float = 1.0f,
        loop: Boolean = true,
        exp: String = "exp_smiling",
        travelX: Float = 0f,
        base: BonePose = BonePose(),
        target: BonePose = BonePose()
    ) = ActionPreset(
        id = id,
        name = name,
        category = cat,
        motionKind = kind,
        defaultDurationMs = dur,
        speed = speed,
        intensity = intensity,
        looping = loop,
        basePose = base,
        targetPose = target,
        suggestedExpressionId = exp,
        travelSpeedX = travelX,
        tags = listOf(cat.label.lowercase(), kind.name.lowercase())
    )

    val builtIn: List<ActionPreset> = listOf(
        // 1. IDLE & STANDING (15)
        a("act_idle_breathe", "Idle Breathing", ActionCategory.IDLE, ActionMotionKind.IDLE_BREATHE, 2400, 0.8f, 0.8f, exp = "exp_calm"),
        a("act_idle_stand", "Normal Idle", ActionCategory.IDLE, ActionMotionKind.IDLE_BREATHE, 2600, 0.6f, 0.5f, exp = "exp_smiling"),
        a("act_idle_look_around", "Looking Around", ActionCategory.IDLE, ActionMotionKind.HEAD_SHAKE, 2800, 0.6f, 0.85f, exp = "exp_curious"),
        a("act_idle_blink", "Idle Blinking", ActionCategory.IDLE, ActionMotionKind.IDLE_BREATHE, 2000, 1.0f, 0.4f, exp = "exp_calm"),
        a("act_idle_shift", "Shifting Weight", ActionCategory.IDLE, ActionMotionKind.IDLE_BREATHE, 2500, 0.9f, 1.2f, exp = "exp_bored"),
        a("act_stand_confident", "Standing Confidently", ActionCategory.IDLE, ActionMotionKind.IDLE_BREATHE, 2400, 0.6f, 0.6f, exp = "exp_proud",
            base = BonePose(upperArmL = 42f, forearmL = -82f, upperArmR = -42f, forearmR = 82f, thighL = 8f, thighR = -8f)),
        a("act_stand_nervous", "Standing Nervously", ActionCategory.IDLE, ActionMotionKind.SHIVER, 1800, 1.1f, 0.55f, exp = "exp_nervous"),
        a("act_stand_impatient", "Standing Impatiently", ActionCategory.IDLE, ActionMotionKind.IDLE_BREATHE, 1400, 1.6f, 1.1f, exp = "exp_annoyed",
            base = BonePose(upperArmL = 48f, forearmL = -95f, upperArmR = -48f, forearmR = 95f)),
        a("act_stretch", "Stretching", ActionCategory.IDLE, ActionMotionKind.CELEBRATE, 2400, 0.55f, 1.0f, exp = "exp_relieved"),
        a("act_scratch_head", "Scratching Head", ActionCategory.IDLE, ActionMotionKind.FACEPALM, 2000, 0.9f, 0.7f, exp = "exp_confused"),
        a("act_cross_arms", "Crossing Arms", ActionCategory.IDLE, ActionMotionKind.IDLE_BREATHE, 2400, 0.5f, 0.5f, exp = "exp_unimpressed",
            base = BonePose(upperArmL = 45f, forearmL = -105f, upperArmR = -45f, forearmR = 105f)),
        a("act_hands_hips", "Hands on Hips", ActionCategory.IDLE, ActionMotionKind.IDLE_BREATHE, 2400, 0.5f, 0.5f, exp = "exp_determined",
            base = BonePose(upperArmL = 52f, forearmL = -85f, upperArmR = -52f, forearmR = 85f, thighL = 7f, thighR = -7f)),
        a("act_hands_back", "Hands Behind Back", ActionCategory.IDLE, ActionMotionKind.IDLE_BREATHE, 2400, 0.5f, 0.4f, exp = "exp_thinking",
            base = BonePose(upperArmL = -24f, forearmL = -42f, upperArmR = 24f, forearmR = 42f)),
        a("act_look_down", "Looking Down", ActionCategory.IDLE, ActionMotionKind.BOW, 2200, 0.5f, 0.55f, exp = "exp_sad"),
        a("act_look_up", "Looking Up", ActionCategory.IDLE, ActionMotionKind.IDLE_BREATHE, 2200, 0.5f, 0.4f, exp = "exp_hope",
            base = BonePose(headAngle = -22f, spineAngle = -6f)),

        // 2. WALKING (15)
        a("act_walk_normal", "Normal Walk", ActionCategory.WALKING, ActionMotionKind.WALK_CYCLE, 1100, 1.0f, 1.0f, travelX = 0.14f, exp = "exp_smiling"),
        a("act_walk_slow", "Slow Walk", ActionCategory.WALKING, ActionMotionKind.WALK_CYCLE, 1700, 0.62f, 0.72f, travelX = 0.08f, exp = "exp_calm"),
        a("act_walk_fast", "Fast Walk", ActionCategory.WALKING, ActionMotionKind.WALK_CYCLE, 780, 1.48f, 1.2f, travelX = 0.22f, exp = "exp_determined"),
        a("act_walk_confident", "Confident Walk", ActionCategory.WALKING, ActionMotionKind.WALK_CYCLE, 1050, 1.05f, 1.25f, travelX = 0.15f, exp = "exp_proud"),
        a("act_walk_sad", "Sad Walk", ActionCategory.WALKING, ActionMotionKind.WALK_CYCLE, 1800, 0.55f, 0.6f, travelX = 0.07f, exp = "exp_sad",
            base = BonePose(spineAngle = 14f, headAngle = 18f)),
        a("act_walk_angry", "Angry Walk", ActionCategory.WALKING, ActionMotionKind.WALK_CYCLE, 880, 1.35f, 1.42f, travelX = 0.2f, exp = "exp_angry",
            base = BonePose(spineAngle = 12f, headAngle = -6f)),
        a("act_walk_nervous", "Nervous Walk", ActionCategory.WALKING, ActionMotionKind.WALK_CYCLE, 1000, 1.15f, 0.8f, travelX = 0.11f, exp = "exp_nervous",
            base = BonePose(spineAngle = 8f)),
        a("act_walk_talking", "Walking & Talking", ActionCategory.WALKING, ActionMotionKind.WALK_CYCLE, 1100, 1.0f, 1.05f, travelX = 0.12f, exp = "exp_friendly"),
        a("act_walk_backward", "Walking Backward", ActionCategory.WALKING, ActionMotionKind.WALK_CYCLE, 1300, -0.85f, 0.8f, travelX = -0.09f, exp = "exp_surprised"),
        a("act_walk_sideways", "Walking Sideways", ActionCategory.WALKING, ActionMotionKind.WALK_CYCLE, 1200, 0.9f, 0.65f, travelX = 0.08f, exp = "exp_suspicious"),
        a("act_walk_sneak", "Sneaking", ActionCategory.WALKING, ActionMotionKind.WALK_CYCLE, 1550, 0.72f, 0.78f, travelX = 0.07f, exp = "exp_mischievous",
            base = BonePose(spineAngle = 22f, rootY = 18f)),
        a("act_walk_limp", "Limping", ActionCategory.WALKING, ActionMotionKind.WALK_CYCLE, 1650, 0.68f, 1.3f, travelX = 0.06f, exp = "exp_in_pain",
            base = BonePose(spineAngle = 16f)),
        a("act_walk_tired", "Tired Walk", ActionCategory.WALKING, ActionMotionKind.WALK_CYCLE, 1900, 0.5f, 0.58f, travelX = 0.06f, exp = "exp_exhausted",
            base = BonePose(spineAngle = 18f, headAngle = 16f)),
        a("act_walk_carry", "Walk Carrying Object", ActionCategory.WALKING, ActionMotionKind.WALK_CYCLE, 1250, 0.88f, 0.85f, travelX = 0.11f, exp = "exp_focused",
            base = BonePose(upperArmR = -58f, forearmR = -35f)),
        a("act_walk_look", "Walk Looking Around", ActionCategory.WALKING, ActionMotionKind.WALK_CYCLE, 1250, 0.92f, 0.95f, travelX = 0.11f, exp = "exp_curious"),

        // 3. RUNNING (11)
        a("act_run_normal", "Normal Run", ActionCategory.RUNNING, ActionMotionKind.RUN_CYCLE, 680, 1.0f, 1.0f, travelX = 0.3f, exp = "exp_determined"),
        a("act_run_fast", "Fast Run", ActionCategory.RUNNING, ActionMotionKind.RUN_CYCLE, 540, 1.32f, 1.25f, travelX = 0.4f, exp = "exp_excited"),
        a("act_run_sprint", "Sprinting", ActionCategory.RUNNING, ActionMotionKind.RUN_CYCLE, 460, 1.55f, 1.42f, travelX = 0.52f, exp = "exp_focused"),
        a("act_run_nervous", "Running Nervously", ActionCategory.RUNNING, ActionMotionKind.RUN_CYCLE, 620, 1.15f, 1.1f, travelX = 0.3f, exp = "exp_scared"),
        a("act_run_away", "Running Away", ActionCategory.RUNNING, ActionMotionKind.RUN_CYCLE, 520, 1.4f, 1.38f, travelX = 0.45f, exp = "exp_panicking"),
        a("act_run_toward", "Running Toward", ActionCategory.RUNNING, ActionMotionKind.RUN_CYCLE, 600, 1.2f, 1.18f, travelX = 0.36f, exp = "exp_happy"),
        a("act_run_look_back", "Run Looking Back", ActionCategory.RUNNING, ActionMotionKind.RUN_CYCLE, 590, 1.25f, 1.15f, travelX = 0.32f, exp = "exp_terrified",
            base = BonePose(headAngle = -28f)),
        a("act_run_object", "Run With Object", ActionCategory.RUNNING, ActionMotionKind.RUN_CYCLE, 660, 1.05f, 0.95f, travelX = 0.28f, exp = "exp_determined",
            base = BonePose(upperArmR = -62f, forearmR = -35f)),
        a("act_run_exhausted", "Exhausted Run", ActionCategory.RUNNING, ActionMotionKind.RUN_CYCLE, 860, 0.78f, 0.85f, travelX = 0.19f, exp = "exp_exhausted",
            base = BonePose(spineAngle = 24f)),
        a("act_run_slow_down", "Slowing Down", ActionCategory.RUNNING, ActionMotionKind.WALK_CYCLE, 900, 0.85f, 0.9f, loop = false, travelX = 0.12f, exp = "exp_relieved"),
        a("act_run_stop", "Stopping Suddenly", ActionCategory.RUNNING, ActionMotionKind.SIT_STATIC, 800, 1.0f, 1.0f, loop = false, exp = "exp_shocked",
            base = BonePose(spineAngle = -14f, thighL = 26f, calfL = -16f, thighR = -22f, upperArmL = 65f, upperArmR = -65f)),

        // 4. SITTING & RESTING (15)
        a("act_sit_normal", "Sitting Normally", ActionCategory.SITTING, ActionMotionKind.SIT_STATIC, 2400, 0.6f, 0.5f, exp = "exp_calm"),
        a("act_sit_nervous", "Sitting Nervously", ActionCategory.SITTING, ActionMotionKind.SHIVER, 1800, 1.2f, 0.55f, exp = "exp_nervous",
            base = BonePose(rootY = 34f, thighL = -82f, calfL = 82f, thighR = -78f, calfR = 78f)),
        a("act_sit_comfortable", "Sitting Comfortably", ActionCategory.SITTING, ActionMotionKind.SIT_STATIC, 2600, 0.5f, 0.4f, exp = "exp_relaxed",
            base = BonePose(rootY = 34f, spineAngle = -10f, thighL = -86f, calfL = 72f, thighR = -82f, calfR = 68f)),
        a("act_sit_impatient", "Sitting Impatiently", ActionCategory.SITTING, ActionMotionKind.SIT_STATIC, 1400, 1.5f, 0.9f, exp = "exp_annoyed"),
        a("act_sit_chair", "Sitting on Chair", ActionCategory.SITTING, ActionMotionKind.SIT_STATIC, 2400, 0.5f, 0.4f, exp = "exp_calm"),
        a("act_sit_floor", "Sitting on Floor", ActionCategory.SITTING, ActionMotionKind.SIT_STATIC, 2400, 0.5f, 0.4f, exp = "exp_relaxed",
            base = BonePose(rootY = 60f, thighL = -90f, calfL = 20f, thighR = -85f, calfR = 16f)),
        a("act_sit_sofa", "Sitting on Sofa", ActionCategory.SITTING, ActionMotionKind.SIT_STATIC, 2600, 0.45f, 0.4f, exp = "exp_satisfied",
            base = BonePose(rootY = 38f, spineAngle = -14f, thighL = -84f, calfL = 68f, thighR = -80f, calfR = 64f)),
        a("act_sit_lean_fwd", "Leaning Forward", ActionCategory.SITTING, ActionMotionKind.SIT_STATIC, 2200, 0.5f, 0.6f, exp = "exp_curious",
            base = BonePose(rootY = 34f, spineAngle = 22f, thighL = -85f, calfL = 85f, thighR = -85f, calfR = 85f)),
        a("act_sit_lean_back", "Leaning Backward", ActionCategory.SITTING, ActionMotionKind.SIT_STATIC, 2200, 0.5f, 0.6f, exp = "exp_smug",
            base = BonePose(rootY = 34f, spineAngle = -20f, thighL = -85f, calfL = 78f, thighR = -85f, calfR = 78f)),
        a("act_sit_cross_legs", "Crossing Legs", ActionCategory.SITTING, ActionMotionKind.SIT_STATIC, 2400, 0.5f, 0.5f, exp = "exp_proud",
            base = BonePose(rootY = 34f, thighL = -88f, calfL = 85f, thighR = -102f, calfR = 65f)),
        a("act_stand_up", "Standing Up", ActionCategory.SITTING, ActionMotionKind.BOW, 1100, 1.0f, 0.8f, loop = false, exp = "exp_determined"),
        a("act_sit_down", "Sitting Down", ActionCategory.SITTING, ActionMotionKind.SIT_STATIC, 1100, 1.0f, 0.8f, loop = false, exp = "exp_calm"),
        a("act_fall_chair", "Falling Into Chair", ActionCategory.SITTING, ActionMotionKind.FALL_OVER, 950, 1.3f, 0.9f, loop = false, exp = "exp_exhausted"),
        a("act_lie_down", "Lying Down", ActionCategory.SITTING, ActionMotionKind.SIT_STATIC, 2400, 0.4f, 0.3f, exp = "exp_sleepy",
            base = BonePose(rootY = 64f, hipAngle = 88f, spineAngle = 4f, headAngle = -8f)),
        a("act_get_up", "Getting Up", ActionCategory.SITTING, ActionMotionKind.BOW, 1300, 0.9f, 0.9f, loop = false, exp = "exp_focused"),

        // 5. HAND & ARM GESTURES (20)
        a("act_wave", "Waving", ActionCategory.GESTURES, ActionMotionKind.ARM_WAVE, 1400, 1.0f, 1.0f, exp = "exp_friendly"),
        a("act_wave_big", "Excited Wave", ActionCategory.GESTURES, ActionMotionKind.ARM_WAVE, 1000, 1.45f, 1.3f, exp = "exp_excited"),
        a("act_point", "Pointing", ActionCategory.GESTURES, ActionMotionKind.ARM_POINT, 1400, 1.0f, 1.0f, exp = "exp_determined"),
        a("act_thumbs_up", "Thumbs Up", ActionCategory.GESTURES, ActionMotionKind.OBJECT_HOLD, 1600, 0.8f, 1.0f, exp = "exp_proud",
            base = BonePose(upperArmR = -78f, forearmR = -35f)),
        a("act_thumbs_down", "Thumbs Down", ActionCategory.GESTURES, ActionMotionKind.OBJECT_HOLD, 1600, 0.8f, 1.0f, exp = "exp_disappointed",
            base = BonePose(upperArmR = -52f, forearmR = 35f)),
        a("act_clap", "Clapping", ActionCategory.GESTURES, ActionMotionKind.CLAP, 1000, 1.15f, 1.0f, exp = "exp_delighted"),
        a("act_raise_hand", "Raising Hand", ActionCategory.GESTURES, ActionMotionKind.ARM_WAVE, 1800, 0.35f, 0.4f, exp = "exp_having_idea"),
        a("act_shake_finger", "Shaking Finger", ActionCategory.GESTURES, ActionMotionKind.ARM_POINT, 1100, 1.4f, 1.15f, exp = "exp_angry"),
        a("act_shrug", "Shrugging", ActionCategory.GESTURES, ActionMotionKind.SHRUG, 1500, 0.9f, 1.0f, exp = "exp_confused"),
        a("act_gesture_cross", "Cross Arms Gesture", ActionCategory.GESTURES, ActionMotionKind.IDLE_BREATHE, 1800, 0.6f, 0.5f, exp = "exp_sarcastic_smile",
            base = BonePose(upperArmL = 44f, forearmL = -102f, upperArmR = -44f, forearmR = 102f)),
        a("act_open_arms", "Open Arms", ActionCategory.GESTURES, ActionMotionKind.CELEBRATE, 1600, 0.7f, 0.9f, exp = "exp_happy"),
        a("act_hands_head", "Hands on Head", ActionCategory.GESTURES, ActionMotionKind.FACEPALM, 1800, 0.6f, 1.1f, exp = "exp_shocked"),
        a("act_facepalm", "Facepalm", ActionCategory.GESTURES, ActionMotionKind.FACEPALM, 1700, 0.85f, 1.0f, exp = "exp_embarrassed"),
        a("act_cover_face", "Covering Face", ActionCategory.GESTURES, ActionMotionKind.FACEPALM, 2000, 0.5f, 1.0f, exp = "exp_shy"),
        a("act_cover_mouth", "Covering Mouth", ActionCategory.GESTURES, ActionMotionKind.FACEPALM, 1800, 0.65f, 0.88f, exp = "exp_surprised"),
        a("act_touch_chin", "Touching Chin", ActionCategory.GESTURES, ActionMotionKind.OBJECT_HOLD, 2200, 0.5f, 0.5f, exp = "exp_thinking",
            base = BonePose(upperArmR = -62f, forearmR = -88f, headAngle = 8f)),
        a("act_scratch_head_g", "Head Scratch", ActionCategory.GESTURES, ActionMotionKind.ARM_WAVE, 1500, 1.25f, 0.5f, exp = "exp_puzzled"),
        a("act_handshake_g", "Handshake Gesture", ActionCategory.GESTURES, ActionMotionKind.INTERACT_REACH, 1400, 1.0f, 1.0f, exp = "exp_friendly"),
        a("act_give_object", "Giving Object", ActionCategory.GESTURES, ActionMotionKind.INTERACT_REACH, 1300, 1.0f, 1.1f, exp = "exp_polite_smile"),
        a("act_receive_object", "Receiving Object", ActionCategory.GESTURES, ActionMotionKind.INTERACT_REACH, 1300, 0.85f, 0.9f, exp = "exp_gratitude"),

        // 6. EMOTIONAL BODY ACTING (16)
        a("act_emo_laugh", "Laughing Body", ActionCategory.EMOTIONAL, ActionMotionKind.DANCE_GROOVE, 1100, 1.6f, 1.1f, exp = "exp_laughing"),
        a("act_emo_cry", "Crying Sob", ActionCategory.EMOTIONAL, ActionMotionKind.FACEPALM, 1400, 1.4f, 1.1f, exp = "exp_heavy_crying"),
        a("act_emo_tremble", "Trembling", ActionCategory.EMOTIONAL, ActionMotionKind.SHIVER, 900, 1.8f, 1.15f, exp = "exp_terrified"),
        a("act_emo_shiver", "Shivering Cold", ActionCategory.EMOTIONAL, ActionMotionKind.SHIVER, 1000, 1.6f, 1.0f, exp = "exp_shivering_fear"),
        a("act_emo_celebrate", "Celebrating", ActionCategory.EMOTIONAL, ActionMotionKind.CELEBRATE, 1100, 1.2f, 1.3f, exp = "exp_triumph"),
        a("act_emo_cheer", "Cheering", ActionCategory.EMOTIONAL, ActionMotionKind.CELEBRATE, 950, 1.35f, 1.25f, exp = "exp_excited"),
        a("act_emo_scream", "Screaming", ActionCategory.EMOTIONAL, ActionMotionKind.SHIVER, 1200, 1.5f, 1.3f, exp = "exp_terrified",
            base = BonePose(upperArmL = 135f, upperArmR = -135f, spineAngle = -10f)),
        a("act_emo_shout", "Shouting", ActionCategory.EMOTIONAL, ActionMotionKind.ARM_POINT, 1000, 1.35f, 1.35f, exp = "exp_furious"),
        a("act_emo_sigh", "Sighing", ActionCategory.EMOTIONAL, ActionMotionKind.BOW, 2200, 0.55f, 0.65f, exp = "exp_relieved"),
        a("act_emo_sob", "Sobbing Hard", ActionCategory.EMOTIONAL, ActionMotionKind.BOW, 1200, 1.3f, 1.1f, exp = "exp_crying"),
        a("act_emo_frustrated", "Frustrated Gesture", ActionCategory.EMOTIONAL, ActionMotionKind.FACEPALM, 1200, 1.4f, 1.3f, exp = "exp_frustrated"),
        a("act_emo_angry_g", "Angry Gesture", ActionCategory.EMOTIONAL, ActionMotionKind.PUNCH_STRIKE, 900, 1.2f, 1.2f, exp = "exp_extremely_furious"),
        a("act_emo_embarrassed", "Embarrassed Fidget", ActionCategory.EMOTIONAL, ActionMotionKind.SHIVER, 1400, 1.0f, 0.65f, exp = "exp_embarrassed"),
        a("act_emo_fidget", "Nervous Fidgeting", ActionCategory.EMOTIONAL, ActionMotionKind.IDLE_BREATHE, 1100, 1.8f, 1.3f, exp = "exp_anxious"),
        a("act_emo_jump_joy", "Jump With Excitement", ActionCategory.EMOTIONAL, ActionMotionKind.JUMP_ARC, 850, 1.25f, 1.3f, exp = "exp_very_happy"),
        a("act_emo_collapse", "Collapse Exhausted", ActionCategory.EMOTIONAL, ActionMotionKind.FALL_OVER, 1500, 0.8f, 1.0f, loop = false, exp = "exp_emo_exhausted"),

        // 7. JUMPING & FALLING (13)
        a("act_jump_small", "Small Jump", ActionCategory.JUMPING, ActionMotionKind.JUMP_ARC, 800, 1.0f, 0.72f, loop = false, exp = "exp_happy"),
        a("act_jump_high", "High Jump", ActionCategory.JUMPING, ActionMotionKind.JUMP_ARC, 950, 1.0f, 1.35f, loop = false, exp = "exp_excited"),
        a("act_jump_long", "Long Jump", ActionCategory.JUMPING, ActionMotionKind.JUMP_ARC, 1000, 1.1f, 1.2f, loop = false, travelX = 0.25f, exp = "exp_determined"),
        a("act_jump_back", "Jump Backward", ActionCategory.JUMPING, ActionMotionKind.JUMP_ARC, 900, 1.0f, 0.9f, loop = false, travelX = -0.2f, exp = "exp_startled"),
        a("act_land", "Landing", ActionCategory.JUMPING, ActionMotionKind.SIT_STATIC, 600, 1.2f, 0.8f, loop = false, exp = "exp_focused",
            base = BonePose(rootY = 24f, thighL = -42f, calfL = 62f, thighR = -38f, calfR = 58f, squashX = 1.12f, squashY = 0.88f)),
        a("act_trip", "Tripping", ActionCategory.JUMPING, ActionMotionKind.FALL_OVER, 800, 1.3f, 0.9f, loop = false, exp = "exp_startled"),
        a("act_slip", "Slipping", ActionCategory.JUMPING, ActionMotionKind.FALL_OVER, 850, 1.35f, 1.1f, loop = false, exp = "exp_shocked"),
        a("act_fall_fwd", "Falling Forward", ActionCategory.JUMPING, ActionMotionKind.FALL_OVER, 1000, 1.0f, 1.0f, loop = false, exp = "exp_panicking"),
        a("act_fall_back", "Falling Backward", ActionCategory.JUMPING, ActionMotionKind.FALL_OVER, 1000, -1.0f, 1.0f, loop = false, exp = "exp_shocked"),
        a("act_fall_side", "Falling Sideways", ActionCategory.JUMPING, ActionMotionKind.FALL_OVER, 1050, 0.9f, 0.85f, loop = false, exp = "exp_dizzy"),
        a("act_knocked_down", "Knocked Down", ActionCategory.JUMPING, ActionMotionKind.FALL_OVER, 900, 1.4f, 1.25f, loop = false, exp = "exp_in_pain"),
        a("act_get_back_up", "Getting Back Up", ActionCategory.JUMPING, ActionMotionKind.BOW, 1200, 0.9f, 1.0f, loop = false, exp = "exp_determined"),
        a("act_roll_floor", "Rolling on Floor", ActionCategory.JUMPING, ActionMotionKind.DANCE_GROOVE, 1100, 1.4f, 1.4f, exp = "exp_laughing_hard"),

        // 8. COMBAT & ACTION (16)
        a("act_punch", "Punching", ActionCategory.COMBAT, ActionMotionKind.PUNCH_STRIKE, 650, 1.2f, 1.15f, loop = false, exp = "exp_aggressive"),
        a("act_kick", "Kicking", ActionCategory.COMBAT, ActionMotionKind.KICK_STRIKE, 700, 1.2f, 1.15f, loop = false, exp = "exp_determined"),
        a("act_dodge", "Dodging", ActionCategory.COMBAT, ActionMotionKind.JUMP_ARC, 650, 1.3f, 0.7f, loop = false, travelX = -0.14f, exp = "exp_focused"),
        a("act_block", "Blocking", ActionCategory.COMBAT, ActionMotionKind.IDLE_BREATHE, 1400, 0.9f, 0.6f, exp = "exp_determined",
            base = BonePose(upperArmL = -82f, forearmL = -72f, upperArmR = -75f, forearmR = -65f, spineAngle = 10f)),
        a("act_duck", "Ducking", ActionCategory.COMBAT, ActionMotionKind.SIT_STATIC, 900, 1.1f, 0.8f, loop = false, exp = "exp_startled",
            base = BonePose(rootY = 38f, spineAngle = 28f, thighL = -65f, calfL = 75f, thighR = -60f, calfR = 72f)),
        a("act_jump_attack", "Jumping Attack", ActionCategory.COMBAT, ActionMotionKind.JUMP_ARC, 850, 1.3f, 1.3f, loop = false, travelX = 0.22f, exp = "exp_furious"),
        a("act_defensive", "Defensive Stance", ActionCategory.COMBAT, ActionMotionKind.IDLE_BREATHE, 1600, 1.0f, 0.8f, exp = "exp_focused",
            base = BonePose(thighL = 18f, thighR = -18f, upperArmL = -65f, forearmL = -75f, upperArmR = -52f, forearmR = -82f)),
        a("act_fighting", "Fighting Stance", ActionCategory.COMBAT, ActionMotionKind.IDLE_BREATHE, 1200, 1.35f, 1.0f, exp = "exp_aggressive",
            base = BonePose(thighL = 22f, thighR = -20f, upperArmL = -72f, forearmL = -92f, upperArmR = -64f, forearmR = -88f)),
        a("act_throw_punch", "Throwing Punch", ActionCategory.COMBAT, ActionMotionKind.PUNCH_STRIKE, 550, 1.45f, 1.35f, loop = false, exp = "exp_enraged"),
        a("act_receive_hit", "Receiving Impact", ActionCategory.COMBAT, ActionMotionKind.FALL_OVER, 650, 1.2f, 0.65f, loop = false, exp = "exp_in_pain"),
        a("act_stumble_back", "Stumbling Back", ActionCategory.COMBAT, ActionMotionKind.WALK_CYCLE, 900, -1.2f, 1.2f, loop = false, travelX = -0.15f, exp = "exp_stunned"),
        a("act_push", "Pushing", ActionCategory.COMBAT, ActionMotionKind.INTERACT_REACH, 900, 1.1f, 1.3f, exp = "exp_angry"),
        a("act_pull", "Pulling", ActionCategory.COMBAT, ActionMotionKind.INTERACT_REACH, 950, -1.0f, 1.25f, exp = "exp_determined"),
        a("act_grab", "Grabbing", ActionCategory.COMBAT, ActionMotionKind.INTERACT_REACH, 700, 1.3f, 1.1f, loop = false, exp = "exp_aggressive"),
        a("act_release", "Releasing", ActionCategory.COMBAT, ActionMotionKind.SHRUG, 800, 1.0f, 0.8f, loop = false, exp = "exp_calm"),
        a("act_combat_retreat", "Combat Retreat", ActionCategory.COMBAT, ActionMotionKind.RUN_CYCLE, 580, 1.35f, 1.2f, travelX = -0.32f, exp = "exp_scared"),

        // 9. DANCING & ENTERTAINMENT (10)
        a("act_dance_simple", "Simple Dance", ActionCategory.DANCING, ActionMotionKind.DANCE_GROOVE, 1100, 1.0f, 1.0f, exp = "exp_happy"),
        a("act_dance_happy", "Happy Dance", ActionCategory.DANCING, ActionMotionKind.DANCE_GROOVE, 880, 1.28f, 1.25f, exp = "exp_very_happy"),
        a("act_dance_celebrate", "Celebration Dance", ActionCategory.DANCING, ActionMotionKind.CELEBRATE, 820, 1.35f, 1.35f, exp = "exp_triumph"),
        a("act_dance_funny", "Funny Dance", ActionCategory.DANCING, ActionMotionKind.DANCE_GROOVE, 780, 1.45f, 1.48f, exp = "exp_playful"),
        a("act_head_music", "Groove Head Bob", ActionCategory.DANCING, ActionMotionKind.HEAD_NOD, 700, 1.35f, 1.1f, exp = "exp_amused"),
        a("act_clap_rhythm", "Clap to Rhythm", ActionCategory.DANCING, ActionMotionKind.CLAP, 760, 1.3f, 1.1f, exp = "exp_cheerful"),
        a("act_spin", "Spinning", ActionCategory.DANCING, ActionMotionKind.DANCE_GROOVE, 900, 1.5f, 1.2f, exp = "exp_dizzy"),
        a("act_bow", "Bowing", ActionCategory.DANCING, ActionMotionKind.BOW, 1500, 0.85f, 1.15f, loop = false, exp = "exp_polite_smile"),
        a("act_perform", "Stage Perform", ActionCategory.DANCING, ActionMotionKind.CELEBRATE, 1100, 1.1f, 1.15f, exp = "exp_delighted"),
        a("act_play_instrument", "Playing Guitar", ActionCategory.DANCING, ActionMotionKind.OBJECT_HOLD, 950, 1.35f, 1.0f, exp = "exp_cheerful",
            base = BonePose(upperArmL = 22f, forearmL = -58f, upperArmR = -28f, forearmR = -68f)),

        // 10. INTERACTIONS (14)
        a("act_int_handshake", "Shaking Hands", ActionCategory.INTERACTION, ActionMotionKind.INTERACT_REACH, 1400, 1.1f, 1.0f, exp = "exp_friendly"),
        a("act_int_hug", "Hugging", ActionCategory.INTERACTION, ActionMotionKind.INTERACT_REACH, 1800, 0.65f, 1.25f, exp = "exp_gratitude"),
        a("act_int_highfive", "High Five", ActionCategory.INTERACTION, ActionMotionKind.CELEBRATE, 800, 1.25f, 1.1f, loop = false, exp = "exp_excited"),
        a("act_int_hand_obj", "Handing Over Object", ActionCategory.INTERACTION, ActionMotionKind.INTERACT_REACH, 1300, 0.9f, 1.05f, loop = false, exp = "exp_polite_smile"),
        a("act_int_take_obj", "Taking Object", ActionCategory.INTERACTION, ActionMotionKind.INTERACT_REACH, 1200, 0.9f, 0.9f, loop = false, exp = "exp_curious"),
        a("act_int_point_char", "Point at Character", ActionCategory.INTERACTION, ActionMotionKind.ARM_POINT, 1400, 1.0f, 1.0f, exp = "exp_suspicious"),
        a("act_int_look_char", "Look at Character", ActionCategory.INTERACTION, ActionMotionKind.IDLE_BREATHE, 2000, 0.6f, 0.4f, exp = "exp_friendly"),
        a("act_int_turn_toward", "Turn Toward", ActionCategory.INTERACTION, ActionMotionKind.HEAD_NOD, 900, 1.0f, 0.6f, loop = false, exp = "exp_curious"),
        a("act_int_push", "Push Character", ActionCategory.INTERACTION, ActionMotionKind.PUNCH_STRIKE, 750, 1.1f, 1.0f, loop = false, exp = "exp_angry"),
        a("act_int_pull", "Pull Character", ActionCategory.INTERACTION, ActionMotionKind.INTERACT_REACH, 950, -0.9f, 1.0f, loop = false, exp = "exp_determined"),
        a("act_int_sit_beside", "Sit Beside Someone", ActionCategory.INTERACTION, ActionMotionKind.SIT_STATIC, 2200, 0.5f, 0.45f, exp = "exp_smiling"),
        a("act_int_help_stand", "Help Someone Stand", ActionCategory.INTERACTION, ActionMotionKind.INTERACT_REACH, 1500, 0.85f, 1.1f, loop = false, exp = "exp_friendly"),
        a("act_int_wave_bye", "Waving Goodbye", ActionCategory.INTERACTION, ActionMotionKind.ARM_WAVE, 1600, 0.95f, 1.0f, exp = "exp_gentle_smile"),
        a("act_int_greet", "Greeting", ActionCategory.INTERACTION, ActionMotionKind.ARM_WAVE, 1300, 1.1f, 0.95f, exp = "exp_happy"),

        // 11. OBJECT INTERACTION (16)
        a("act_obj_open_door", "Opening Door", ActionCategory.OBJECT_USE, ActionMotionKind.INTERACT_REACH, 1200, 1.0f, 1.0f, loop = false, exp = "exp_curious"),
        a("act_obj_close_door", "Closing Door", ActionCategory.OBJECT_USE, ActionMotionKind.INTERACT_REACH, 1100, -1.0f, 1.0f, loop = false, exp = "exp_calm"),
        a("act_obj_drawer", "Opening Drawer", ActionCategory.OBJECT_USE, ActionMotionKind.INTERACT_REACH, 1200, -0.8f, 0.8f, loop = false, exp = "exp_focused"),
        a("act_obj_pickup", "Picking Up Object", ActionCategory.OBJECT_USE, ActionMotionKind.BOW, 1200, 1.0f, 1.35f, loop = false, exp = "exp_focused"),
        a("act_obj_putdown", "Putting Down Object", ActionCategory.OBJECT_USE, ActionMotionKind.BOW, 1200, 0.9f, 1.25f, loop = false, exp = "exp_calm"),
        a("act_obj_drink", "Drinking Cup", ActionCategory.OBJECT_USE, ActionMotionKind.OBJECT_HOLD, 1800, 0.8f, 0.9f, exp = "exp_satisfied",
            base = BonePose(upperArmR = -52f, forearmR = -102f, headAngle = -10f)),
        a("act_obj_eat", "Eating", ActionCategory.OBJECT_USE, ActionMotionKind.OBJECT_HOLD, 1300, 1.2f, 1.0f, exp = "exp_delighted",
            base = BonePose(upperArmR = -48f, forearmR = -96f)),
        a("act_obj_read", "Reading Book", ActionCategory.OBJECT_USE, ActionMotionKind.OBJECT_HOLD, 2400, 0.45f, 0.35f, exp = "exp_deep_thinking",
            base = BonePose(upperArmL = 24f, forearmL = -72f, upperArmR = -24f, forearmR = 72f, headAngle = 14f)),
        a("act_obj_phone", "Using Phone", ActionCategory.OBJECT_USE, ActionMotionKind.OBJECT_HOLD, 2200, 0.55f, 0.3f, exp = "exp_amused",
            base = BonePose(upperArmR = -38f, forearmR = -95f, headAngle = 16f)),
        a("act_obj_typing", "Typing", ActionCategory.OBJECT_USE, ActionMotionKind.CLAP, 900, 1.8f, 0.45f, exp = "exp_concentrating"),
        a("act_obj_writing", "Writing", ActionCategory.OBJECT_USE, ActionMotionKind.OBJECT_HOLD, 1400, 1.1f, 0.6f, exp = "exp_focused",
            base = BonePose(upperArmR = -34f, forearmR = -78f, headAngle = 14f)),
        a("act_obj_bag", "Holding Bag", ActionCategory.OBJECT_USE, ActionMotionKind.IDLE_BREATHE, 2200, 0.6f, 0.5f, exp = "exp_calm",
            base = BonePose(upperArmR = -8f, forearmR = 6f)),
        a("act_obj_box", "Carrying Box", ActionCategory.OBJECT_USE, ActionMotionKind.WALK_CYCLE, 1400, 0.8f, 0.72f, travelX = 0.08f, exp = "exp_focused",
            base = BonePose(upperArmL = -48f, forearmL = -52f, upperArmR = -52f, forearmR = -48f)),
        a("act_obj_sit_furn", "Sitting on Furniture", ActionCategory.OBJECT_USE, ActionMotionKind.SIT_STATIC, 2400, 0.5f, 0.4f, exp = "exp_relaxed"),
        a("act_obj_handle", "Turning Handle", ActionCategory.OBJECT_USE, ActionMotionKind.INTERACT_REACH, 1100, 1.1f, 0.75f, loop = false, exp = "exp_calm"),
        a("act_obj_button", "Pressing Button", ActionCategory.OBJECT_USE, ActionMotionKind.ARM_POINT, 800, 1.2f, 0.8f, loop = false, exp = "exp_curious"),

        // 12. HEAD & EYE MOVEMENTS (13)
        a("act_head_left", "Looking Left", ActionCategory.HEAD_EYES, ActionMotionKind.IDLE_BREATHE, 1800, 0.5f, 0.3f, exp = "exp_curious",
            base = BonePose(headAngle = -14f)),
        a("act_head_right", "Looking Right", ActionCategory.HEAD_EYES, ActionMotionKind.IDLE_BREATHE, 1800, 0.5f, 0.3f, exp = "exp_curious",
            base = BonePose(headAngle = 14f)),
        a("act_head_up", "Head Up", ActionCategory.HEAD_EYES, ActionMotionKind.IDLE_BREATHE, 1800, 0.5f, 0.3f, exp = "exp_awe",
            base = BonePose(headAngle = -22f)),
        a("act_head_down", "Head Down", ActionCategory.HEAD_EYES, ActionMotionKind.IDLE_BREATHE, 1800, 0.5f, 0.3f, exp = "exp_sad",
            base = BonePose(headAngle = 22f)),
        a("act_head_behind", "Looking Behind", ActionCategory.HEAD_EYES, ActionMotionKind.HEAD_SHAKE, 1600, 0.85f, 1.35f, exp = "exp_suspicious"),
        a("act_head_turn", "Turning Head", ActionCategory.HEAD_EYES, ActionMotionKind.HEAD_SHAKE, 1400, 0.7f, 1.0f, loop = false, exp = "exp_surprised"),
        a("act_head_nod", "Nodding", ActionCategory.HEAD_EYES, ActionMotionKind.HEAD_NOD, 1100, 1.1f, 1.0f, exp = "exp_understanding"),
        a("act_head_shake", "Shaking Head No", ActionCategory.HEAD_EYES, ActionMotionKind.HEAD_SHAKE, 1100, 1.25f, 1.0f, exp = "exp_doubtful"),
        a("act_head_tilt", "Tilting Head", ActionCategory.HEAD_EYES, ActionMotionKind.IDLE_BREATHE, 1800, 0.5f, 0.4f, exp = "exp_puzzled",
            base = BonePose(headAngle = 18f)),
        a("act_head_track", "Follow Object", ActionCategory.HEAD_EYES, ActionMotionKind.HEAD_SHAKE, 1800, 0.65f, 0.9f, exp = "exp_focused"),
        a("act_head_look_char", "Eye Contact", ActionCategory.HEAD_EYES, ActionMotionKind.IDLE_BREATHE, 2000, 0.4f, 0.3f, exp = "exp_friendly"),
        a("act_head_avoid", "Avoid Eye Contact", ActionCategory.HEAD_EYES, ActionMotionKind.IDLE_BREATHE, 2000, 0.5f, 0.3f, exp = "exp_guilty",
            base = BonePose(headAngle = -16f)),
        a("act_head_roll_eyes", "Rolling Eyes", ActionCategory.HEAD_EYES, ActionMotionKind.HEAD_NOD, 1400, 0.9f, 0.8f, exp = "exp_unimpressed"),

        // 13. EXPANDED SPORTS, DAILY LIFE, CREATOR, COMEDY, DRAMA, CULTURAL & MUSIC (85)
        a("act_sp_stretch", "Warmup Stretch", ActionCategory.IDLE, ActionMotionKind.BOW, 1800, 0.7f, 0.8f, exp = "exp_relaxed",
            base = BonePose(upperArmL = 132f, forearmL = -10f, upperArmR = -132f, forearmR = 10f)),
        a("act_sp_squat", "Squat Exercise", ActionCategory.JUMPING, ActionMotionKind.JUMP_ARC, 1100, 0.95f, 0.6f, exp = "exp_determined",
            base = BonePose(upperArmL = -42f, upperArmR = -42f, thighL = 32f, thighR = -32f)),
        a("act_sp_pushup", "Pushup Bounce", ActionCategory.COMBAT, ActionMotionKind.BOW, 1000, 1.3f, 0.9f, exp = "exp_exhausted",
            base = BonePose(spineAngle = 22f, upperArmL = -30f, forearmL = -60f, upperArmR = 30f, forearmR = 60f)),
        a("act_sp_jog_spot", "Jog in Place", ActionCategory.RUNNING, ActionMotionKind.RUN_CYCLE, 900, 1.0f, 0.7f, travelX = 0f, exp = "exp_focused"),
        a("act_sp_sprint_burst", "Sprint Burst", ActionCategory.RUNNING, ActionMotionKind.RUN_CYCLE, 700, 1.85f, 1.35f, travelX = 0.28f, exp = "exp_determined"),
        a("act_sp_hurdle", "Hurdle Leap", ActionCategory.JUMPING, ActionMotionKind.JUMP_ARC, 950, 1.2f, 1.25f, exp = "exp_excited"),
        a("act_sp_soccer_kick", "Soccer Kick", ActionCategory.COMBAT, ActionMotionKind.KICK_STRIKE, 850, 1.3f, 1.15f, loop = false, exp = "exp_triumph"),
        a("act_sp_basketball", "Shoot Hoops", ActionCategory.JUMPING, ActionMotionKind.JUMP_ARC, 1000, 1.1f, 0.95f, loop = false, exp = "exp_focused",
            base = BonePose(upperArmR = -125f, forearmR = -25f, upperArmL = 95f)),
        a("act_sp_dribble", "Dribble Ball", ActionCategory.OBJECT_USE, ActionMotionKind.CLAP, 750, 1.4f, 0.65f, exp = "exp_confident",
            base = BonePose(spineAngle = 10f, upperArmR = -25f, forearmR = -40f)),
        a("act_sp_swim", "Swimming Strokes", ActionCategory.WALKING, ActionMotionKind.DANCE_GROOVE, 1100, 1.2f, 1.0f, travelX = 0.1f, exp = "exp_determined",
            base = BonePose(spineAngle = 18f, upperArmL = 110f, upperArmR = -110f)),
        a("act_sp_box_jab", "Boxing Jabs", ActionCategory.COMBAT, ActionMotionKind.PUNCH_STRIKE, 650, 1.6f, 1.1f, exp = "exp_fierce"),
        a("act_sp_tennis_swing", "Tennis Swing", ActionCategory.COMBAT, ActionMotionKind.PUNCH_STRIKE, 800, 1.35f, 1.05f, loop = false, exp = "exp_focused"),
        a("act_sp_skate", "Skate Glide", ActionCategory.WALKING, ActionMotionKind.WALK_CYCLE, 1300, 0.85f, 0.65f, travelX = 0.2f, exp = "exp_happy"),
        a("act_sp_yoga", "Yoga Balance", ActionCategory.IDLE, ActionMotionKind.IDLE_BREATHE, 2400, 0.4f, 0.35f, exp = "exp_calm",
            base = BonePose(upperArmL = 128f, upperArmR = -128f, thighR = -38f, calfR = 48f)),
        a("act_sp_flex", "Victory Flex", ActionCategory.EMOTIONAL, ActionMotionKind.CELEBRATE, 1500, 0.85f, 0.9f, exp = "exp_proud",
            base = BonePose(upperArmL = 82f, forearmL = -108f, upperArmR = -82f, forearmR = 108f)),
        a("act_dl_wake_yawn", "Wake Up & Yawn", ActionCategory.IDLE, ActionMotionKind.IDLE_BREATHE, 2000, 0.5f, 0.7f, loop = false, exp = "exp_sleepy",
            base = BonePose(upperArmL = 140f, upperArmR = -140f, headAngle = -14f)),
        a("act_dl_brush_teeth", "Brushing Teeth", ActionCategory.OBJECT_USE, ActionMotionKind.CLAP, 750, 1.8f, 0.45f, exp = "exp_focused",
            base = BonePose(upperArmR = -65f, forearmR = -108f)),
        a("act_dl_cook_stir", "Cooking & Stirring", ActionCategory.OBJECT_USE, ActionMotionKind.INTERACT_REACH, 1200, 1.1f, 0.7f, exp = "exp_happy",
            base = BonePose(upperArmR = -48f, forearmR = -65f, headAngle = 10f)),
        a("act_dl_pour_tea", "Pouring Tea", ActionCategory.OBJECT_USE, ActionMotionKind.BOW, 1500, 0.7f, 0.55f, loop = false, exp = "exp_friendly",
            base = BonePose(upperArmR = -62f, forearmR = -45f, spineAngle = 8f)),
        a("act_dl_sweep", "Sweeping Floor", ActionCategory.OBJECT_USE, ActionMotionKind.WALK_CYCLE, 1300, 0.8f, 0.55f, travelX = 0.06f, exp = "exp_calm",
            base = BonePose(upperArmL = -35f, forearmL = -50f, upperArmR = -25f, forearmR = -55f)),
        a("act_dl_drive_car", "Driving Steering", ActionCategory.SITTING, ActionMotionKind.HEAD_SHAKE, 1400, 0.6f, 0.35f, exp = "exp_focused",
            base = BonePose(upperArmL = -42f, forearmL = -48f, upperArmR = -42f, forearmR = -48f, thighL = 62f, thighR = 62f)),
        a("act_dl_open_umbrella", "Holding Umbrella", ActionCategory.OBJECT_USE, ActionMotionKind.IDLE_BREATHE, 2000, 0.5f, 0.4f, exp = "exp_calm",
            base = BonePose(upperArmR = -78f, forearmR = -92f)),
        a("act_dl_knock_door", "Knocking Door", ActionCategory.INTERACTION, ActionMotionKind.CLAP, 800, 1.6f, 0.55f, loop = false, exp = "exp_curious",
            base = BonePose(upperArmR = -72f, forearmR = -55f)),
        a("act_dl_selfie", "Taking Selfie", ActionCategory.OBJECT_USE, ActionMotionKind.IDLE_BREATHE, 1800, 0.5f, 0.4f, exp = "exp_smiling",
            base = BonePose(upperArmR = -105f, forearmR = -18f, upperArmL = 22f, headAngle = -8f)),
        a("act_dl_pet_cat", "Petting Pet", ActionCategory.INTERACTION, ActionMotionKind.BOW, 1500, 0.9f, 0.7f, exp = "exp_admiration",
            base = BonePose(spineAngle = 22f, upperArmR = -42f, forearmR = -48f)),
        a("act_dl_shop_bag", "Shopping Stroll", ActionCategory.WALKING, ActionMotionKind.WALK_CYCLE, 1200, 0.95f, 0.8f, travelX = 0.14f, exp = "exp_cheerful",
            base = BonePose(upperArmL = 24f, forearmL = -58f)),
        a("act_dl_carry_groceries", "Carry Groceries", ActionCategory.OBJECT_USE, ActionMotionKind.WALK_CYCLE, 1300, 0.78f, 0.65f, travelX = 0.08f, exp = "exp_exhausted",
            base = BonePose(upperArmL = -36f, forearmL = -72f, upperArmR = -36f, forearmR = -72f)),
        a("act_dl_check_watch", "Check Watch", ActionCategory.GESTURES, ActionMotionKind.IDLE_BREATHE, 1600, 0.6f, 0.4f, loop = false, exp = "exp_nervous",
            base = BonePose(upperArmL = -48f, forearmL = -82f, headAngle = 14f)),
        a("act_dl_pack_bag", "Pack Backpack", ActionCategory.OBJECT_USE, ActionMotionKind.INTERACT_REACH, 1200, 1.0f, 0.75f, exp = "exp_focused"),
        a("act_dl_sleep_snore", "Sleeping Cozy", ActionCategory.SITTING, ActionMotionKind.IDLE_BREATHE, 2400, 0.35f, 0.6f, exp = "exp_sleepy",
            base = BonePose(spineAngle = 18f, headAngle = 26f, upperArmL = 20f, upperArmR = -20f)),
        a("act_wk_present", "Present Board", ActionCategory.GESTURES, ActionMotionKind.ARM_POINT, 1800, 0.75f, 0.85f, exp = "exp_confident",
            base = BonePose(upperArmR = -95f, forearmR = -12f, upperArmL = 22f, forearmL = -38f)),
        a("act_wk_record_mic", "Podcast Mic Talk", ActionCategory.OBJECT_USE, ActionMotionKind.HEAD_NOD, 1400, 0.9f, 0.55f, exp = "exp_friendly",
            base = BonePose(upperArmL = -30f, forearmL = -70f, upperArmR = -32f, forearmR = -68f)),
        a("act_wk_explain_hands", "Explain Big Idea", ActionCategory.GESTURES, ActionMotionKind.SHRUG, 1400, 1.0f, 0.8f, exp = "exp_excited"),
        a("act_wk_teach_chalk", "Write on Board", ActionCategory.OBJECT_USE, ActionMotionKind.INTERACT_REACH, 1500, 1.15f, 0.75f, exp = "exp_focused",
            base = BonePose(upperArmR = -112f, forearmR = -40f)),
        a("act_wk_raise_hand", "Raise Hand", ActionCategory.GESTURES, ActionMotionKind.ARM_WAVE, 1400, 0.6f, 0.35f, loop = false, exp = "exp_hopeful",
            base = BonePose(upperArmR = -148f, forearmR = -10f)),
        a("act_wk_brainstorm", "Think Pace", ActionCategory.WALKING, ActionMotionKind.WALK_CYCLE, 1600, 0.7f, 0.5f, travelX = 0.06f, exp = "exp_deep_thinking",
            base = BonePose(upperArmR = -46f, forearmR = -112f, headAngle = 10f)),
        a("act_wk_laptop_desk", "Work on Laptop", ActionCategory.SITTING, ActionMotionKind.CLAP, 1000, 1.6f, 0.35f, exp = "exp_concentrating",
            base = BonePose(thighL = 58f, thighR = 58f, spineAngle = 8f)),
        a("act_wk_shake_hands", "Business Handshake", ActionCategory.INTERACTION, ActionMotionKind.INTERACT_REACH, 1400, 0.95f, 0.85f, exp = "exp_polite_smile"),
        a("act_wk_celebrate_deal", "High Five Reach", ActionCategory.INTERACTION, ActionMotionKind.CELEBRATE, 1100, 1.2f, 0.95f, loop = false, exp = "exp_triumph"),
        a("act_wk_camera_film", "Hold Camera Film", ActionCategory.OBJECT_USE, ActionMotionKind.IDLE_BREATHE, 2000, 0.45f, 0.3f, exp = "exp_focused",
            base = BonePose(upperArmL = -58f, forearmL = -92f, upperArmR = -58f, forearmR = -92f)),
        a("act_wk_idea_bulb", "Aha! Eureka!", ActionCategory.EMOTIONAL, ActionMotionKind.ARM_POINT, 1300, 0.9f, 1.0f, loop = false, exp = "exp_sparkle_joy",
            base = BonePose(upperArmR = -146f, forearmR = -16f, headAngle = -8f)),
        a("act_wk_stressed_hair", "Pull Hair Stress", ActionCategory.EMOTIONAL, ActionMotionKind.SHIVER, 1200, 1.4f, 0.9f, exp = "exp_panic",
            base = BonePose(upperArmL = 132f, forearmL = -118f, upperArmR = -132f, forearmR = 118f)),
        a("act_cm_banana_slip", "Banana Slip", ActionCategory.JUMPING, ActionMotionKind.FALL_OVER, 950, 1.3f, 1.3f, loop = false, exp = "exp_shocked"),
        a("act_cm_tiptoe_sneak", "Cartoon Tiptoe", ActionCategory.WALKING, ActionMotionKind.WALK_CYCLE, 1500, 0.72f, 0.85f, travelX = 0.08f, exp = "exp_mischievous",
            base = BonePose(spineAngle = 14f, upperArmL = -36f, forearmL = -68f, upperArmR = -36f, forearmR = -68f)),
        a("act_cm_double_take", "Double Take", ActionCategory.HEAD_EYES, ActionMotionKind.HEAD_SHAKE, 950, 1.5f, 1.4f, loop = false, exp = "exp_disbelief"),
        a("act_cm_jaw_drop_freeze", "Jaw Drop Freeze", ActionCategory.EMOTIONAL, ActionMotionKind.SHIVER, 1300, 0.8f, 0.35f, loop = false, exp = "exp_jaw_drop"),
        a("act_cm_rofl", "Laughing Hysterical", ActionCategory.EMOTIONAL, ActionMotionKind.DANCE_GROOVE, 1100, 1.6f, 1.1f, exp = "exp_laughing",
            base = BonePose(spineAngle = -14f, upperArmL = -25f, forearmL = -78f, upperArmR = -25f, forearmR = -78f)),
        a("act_cm_dramatic_faint", "Dramatic Faint", ActionCategory.JUMPING, ActionMotionKind.FALL_OVER, 1400, 0.8f, 1.1f, loop = false, exp = "exp_unconscious"),
        a("act_cm_jazz_hands", "Jazz Hands", ActionCategory.DANCING, ActionMotionKind.ARM_WAVE, 1000, 1.7f, 1.15f, exp = "exp_playful",
            base = BonePose(upperArmL = 82f, forearmL = -62f, upperArmR = -82f, forearmR = 62f)),
        a("act_cm_face_desk", "Head Desk Thump", ActionCategory.EMOTIONAL, ActionMotionKind.BOW, 1100, 1.5f, 1.25f, exp = "exp_disappointed"),
        a("act_cm_chicken_dance", "Chicken Dance", ActionCategory.DANCING, ActionMotionKind.DANCE_GROOVE, 950, 1.55f, 1.2f, exp = "exp_silly"),
        a("act_cm_robot_walk", "Robot Walk", ActionCategory.DANCING, ActionMotionKind.WALK_CYCLE, 1300, 0.9f, 0.95f, travelX = 0.08f, exp = "exp_focused",
            base = BonePose(upperArmL = -88f, forearmL = -88f, upperArmR = 20f, forearmR = -78f)),
        a("act_cm_scared_leap", "Scared High Jump", ActionCategory.JUMPING, ActionMotionKind.JUMP_ARC, 800, 1.6f, 1.4f, loop = false, exp = "exp_terrified"),
        a("act_cm_peek_corner", "Peek Around Corner", ActionCategory.INTERACTION, ActionMotionKind.IDLE_BREATHE, 1800, 0.6f, 0.5f, exp = "exp_suspicious",
            base = BonePose(spineAngle = 22f, headAngle = 14f, rootX = 12f)),
        a("act_cm_slow_clap", "Slow Sarcastic Clap", ActionCategory.GESTURES, ActionMotionKind.CLAP, 1500, 0.65f, 0.7f, exp = "exp_social_sarcastic"),
        a("act_cm_bonk_dizzy", "Dizzy Wobble", ActionCategory.EMOTIONAL, ActionMotionKind.SHIVER, 1400, 1.1f, 1.2f, exp = "exp_dizzy"),
        a("act_cm_oops_cover", "Cover Mouth Oops", ActionCategory.EMOTIONAL, ActionMotionKind.FACEPALM, 1300, 0.7f, 0.65f, loop = false, exp = "exp_embarrassed"),
        a("act_dr_hero_land", "Superhero Landing", ActionCategory.COMBAT, ActionMotionKind.BOW, 1200, 0.8f, 1.1f, loop = false, exp = "exp_determined",
            base = BonePose(spineAngle = 32f, thighL = 36f, calfL = -36f, upperArmR = -25f, forearmR = 12f)),
        a("act_dr_cape_swoosh", "Dramatic Cape Turn", ActionCategory.IDLE, ActionMotionKind.SHRUG, 1400, 0.75f, 0.9f, loop = false, exp = "exp_smug"),
        a("act_dr_villain_laugh", "Villain Laugh", ActionCategory.EMOTIONAL, ActionMotionKind.CELEBRATE, 1500, 0.85f, 1.0f, exp = "exp_evil_grin",
            base = BonePose(headAngle = -16f, spineAngle = -12f)),
        a("act_dr_plead_knees", "Plead & Beg", ActionCategory.EMOTIONAL, ActionMotionKind.CLAP, 1200, 1.2f, 0.6f, exp = "exp_pleading",
            base = BonePose(spineAngle = 14f, headAngle = -10f)),
        a("act_dr_heartbreak", "Heartbreak Clutch", ActionCategory.EMOTIONAL, ActionMotionKind.IDLE_BREATHE, 1800, 0.55f, 0.65f, exp = "exp_heartbroken",
            base = BonePose(spineAngle = 18f, headAngle = 20f, upperArmR = -38f, forearmR = -106f)),
        a("act_dr_gasp_back", "Gasp Step Back", ActionCategory.EMOTIONAL, ActionMotionKind.JUMP_ARC, 900, 1.1f, 0.65f, loop = false, exp = "exp_shocked",
            base = BonePose(spineAngle = -14f, rootX = -14f, upperArmL = 52f, upperArmR = -52f)),
        a("act_dr_storm_out", "Storm Out Angry", ActionCategory.WALKING, ActionMotionKind.RUN_CYCLE, 900, 1.25f, 1.1f, travelX = 0.24f, exp = "exp_furious"),
        a("act_dr_dramatic_point", "Accuse Point", ActionCategory.GESTURES, ActionMotionKind.ARM_POINT, 1200, 1.1f, 1.25f, loop = false, exp = "exp_furious"),
        a("act_dr_shield_ally", "Protect Ally", ActionCategory.INTERACTION, ActionMotionKind.INTERACT_REACH, 1400, 0.8f, 1.0f, exp = "exp_determined",
            base = BonePose(upperArmL = 62f, upperArmR = -62f, thighL = 18f, thighR = -18f)),
        a("act_dr_sad_window", "Melancholy Gaze", ActionCategory.IDLE, ActionMotionKind.IDLE_BREATHE, 2400, 0.4f, 0.3f, exp = "exp_lonely",
            base = BonePose(headAngle = 16f, spineAngle = 6f, upperArmL = 10f, upperArmR = -10f)),
        a("act_dr_triumph_sky", "Arms to the Sky", ActionCategory.EMOTIONAL, ActionMotionKind.CELEBRATE, 1800, 0.7f, 1.0f, exp = "exp_triumph",
            base = BonePose(headAngle = -18f, upperArmL = 148f, upperArmR = -148f)),
        a("act_mu_sing_heart", "Sing Passionately", ActionCategory.DANCING, ActionMotionKind.ARM_WAVE, 1400, 0.9f, 0.8f, exp = "exp_admiration",
            base = BonePose(upperArmR = -52f, forearmR = -98f, headAngle = -10f)),
        a("act_mu_guitar_jam", "Jam Guitar", ActionCategory.OBJECT_USE, ActionMotionKind.DANCE_GROOVE, 1100, 1.25f, 0.95f, exp = "exp_excited",
            base = BonePose(upperArmL = -38f, forearmL = -52f, upperArmR = -22f, forearmR = -64f)),
        a("act_mu_dj_spin", "DJ Turntable", ActionCategory.DANCING, ActionMotionKind.DANCE_GROOVE, 950, 1.4f, 1.0f, exp = "exp_cool",
            base = BonePose(upperArmL = 82f, forearmL = -92f, upperArmR = -38f, forearmR = -48f)),
        a("act_mu_moonwalk", "Moonwalk Slide", ActionCategory.DANCING, ActionMotionKind.WALK_CYCLE, 1300, 0.95f, 0.8f, travelX = -0.14f, exp = "exp_cool"),
        a("act_mu_dab", "Victory Dab", ActionCategory.DANCING, ActionMotionKind.IDLE_BREATHE, 1200, 0.6f, 0.5f, loop = false, exp = "exp_smug",
            base = BonePose(upperArmL = 128f, forearmL = -10f, upperArmR = -68f, forearmR = -112f, headAngle = 22f)),
        a("act_mu_shuffle", "Shuffle Dance", ActionCategory.DANCING, ActionMotionKind.DANCE_GROOVE, 900, 1.55f, 1.15f, exp = "exp_ecstatic"),
        a("act_cu_salam", "Warm Greeting", ActionCategory.GESTURES, ActionMotionKind.BOW, 1500, 0.7f, 0.5f, loop = false, exp = "exp_warm_welcome",
            base = BonePose(upperArmR = -36f, forearmR = -104f, headAngle = 10f)),
        a("act_cu_hand_heart", "Hand on Heart", ActionCategory.EMOTIONAL, ActionMotionKind.IDLE_BREATHE, 1900, 0.5f, 0.35f, exp = "exp_gratitude",
            base = BonePose(upperArmR = -34f, forearmR = -108f, headAngle = 8f)),
        a("act_cu_welcome_arms", "Open Arms Welcome", ActionCategory.INTERACTION, ActionMotionKind.CELEBRATE, 1500, 0.7f, 0.75f, exp = "exp_friendly",
            base = BonePose(upperArmL = 78f, upperArmR = -78f)),
        a("act_cu_dua_hands", "Raised Prayer Hands", ActionCategory.EMOTIONAL, ActionMotionKind.IDLE_BREATHE, 2200, 0.4f, 0.3f, exp = "exp_hopeful",
            base = BonePose(upperArmL = -36f, forearmL = -72f, upperArmR = -36f, forearmR = -72f, headAngle = -8f)),
        a("act_cu_storyteller", "Storyteller Gesture", ActionCategory.GESTURES, ActionMotionKind.ARM_WAVE, 1600, 0.85f, 0.7f, exp = "exp_friendly"),
        a("act_cu_polite_bow", "Respectful Bow", ActionCategory.INTERACTION, ActionMotionKind.BOW, 1600, 0.65f, 0.9f, loop = false, exp = "exp_polite_smile"),
        a("act_cu_salute", "Sharp Salute", ActionCategory.GESTURES, ActionMotionKind.IDLE_BREATHE, 1500, 0.45f, 0.25f, loop = false, exp = "exp_determined",
            base = BonePose(upperArmR = -112f, forearmR = -118f, spineAngle = -2f)),
        a("act_cu_peace_sign", "Peace & Smile", ActionCategory.GESTURES, ActionMotionKind.IDLE_BREATHE, 1600, 0.5f, 0.3f, loop = false, exp = "exp_cheerful",
            base = BonePose(upperArmR = -88f, forearmR = -56f, headAngle = -10f)),
        a("act_cu_thumbs_up", "Big Thumbs Up", ActionCategory.GESTURES, ActionMotionKind.IDLE_BREATHE, 1500, 0.5f, 0.35f, loop = false, exp = "exp_proud",
            base = BonePose(upperArmR = -72f, forearmR = -52f)),
        a("act_cu_blow_kiss", "Blow a Kiss", ActionCategory.EMOTIONAL, ActionMotionKind.INTERACT_REACH, 1200, 0.85f, 0.8f, loop = false, exp = "exp_flirting")
    )

    fun findById(id: String, custom: List<ActionPreset> = emptyList()): ActionPreset =
        custom.firstOrNull { it.id == id }
            ?: builtIn.firstOrNull { it.id == id }
            ?: builtIn.first()

    /**
     * Real-time procedural skeletal bone pose evaluator.
     * Returns exact joint angles and squash/stretch at time [timeMs].
     */
    fun evaluatePose(
        preset: ActionPreset,
        timeMs: Long,
        reversed: Boolean = false,
        speedOverride: Float = 1.0f,
        intensityOverride: Float = 1.0f
    ): BonePose {
        val dur = preset.defaultDurationMs.coerceAtLeast(250L).toFloat()
        val effectiveSpeed = preset.speed * speedOverride
        var phase = (timeMs.toFloat() / dur) * abs(effectiveSpeed)
        phase = if (preset.looping) phase % 1.0f else phase.coerceIn(0f, 1f)
        if (reversed || effectiveSpeed < 0f) phase = 1f - phase

        val rad = phase * (2f * PI.toFloat())
        val k = preset.intensity * intensityOverride
        val b = preset.basePose
        val s = sin(rad)
        val c = sin(rad + PI.toFloat() / 2f)

        return when (preset.motionKind) {
            ActionMotionKind.IDLE_BREATHE -> b.copy(
                rootY = b.rootY + s * 3.5f * k,
                spineAngle = b.spineAngle + s * 1.8f * k,
                headAngle = b.headAngle + c * 2.4f * k,
                upperArmL = b.upperArmL + s * 3.2f * k,
                upperArmR = b.upperArmR - s * 3.2f * k,
                squashY = 1f + s * 0.018f * k,
                squashX = 1f - s * 0.01f * k
            )
            ActionMotionKind.WALK_CYCLE -> {
                val stride = 28f * k
                val lift = abs(s) * 9f * k
                b.copy(
                    rootY = b.rootY - lift,
                    spineAngle = b.spineAngle + 5f * k + s * 2.5f * k,
                    headAngle = b.headAngle - s * 3f * k,
                    thighL = s * stride,
                    calfL = maxOf(0f, -c) * 28f * k,
                    thighR = -s * stride,
                    calfR = maxOf(0f, c) * 28f * k,
                    upperArmL = b.upperArmL - s * 24f * k,
                    forearmL = b.forearmL - maxOf(0f, s) * 18f * k,
                    upperArmR = b.upperArmR + s * 24f * k,
                    forearmR = b.forearmR - maxOf(0f, -s) * 18f * k
                )
            }
            ActionMotionKind.RUN_CYCLE -> {
                val stride = 46f * k
                val bounce = abs(s) * 20f * k
                b.copy(
                    rootY = b.rootY - bounce,
                    spineAngle = b.spineAngle + 16f * k + s * 3.5f * k,
                    headAngle = b.headAngle - 8f * k,
                    thighL = s * stride,
                    calfL = maxOf(0f, -c) * 58f * k,
                    thighR = -s * stride,
                    calfR = maxOf(0f, c) * 58f * k,
                    upperArmL = b.upperArmL - s * 44f * k,
                    forearmL = -68f,
                    upperArmR = b.upperArmR + s * 44f * k,
                    forearmR = -68f
                )
            }
            ActionMotionKind.SIT_STATIC -> {
                val sitY = if (b.rootY == 0f) 34f else b.rootY
                b.copy(
                    rootY = sitY + s * 2.2f * k,
                    thighL = if (b.thighL == 4f) -84f else b.thighL,
                    calfL = if (b.calfL == 0f) 84f else b.calfL,
                    thighR = if (b.thighR == -4f) -80f else b.thighR,
                    calfR = if (b.calfR == 0f) 80f else b.calfR,
                    upperArmL = if (b.upperArmL == 12f) -22f else b.upperArmL,
                    forearmL = if (b.forearmL == -10f) -38f else b.forearmL,
                    upperArmR = if (b.upperArmR == -12f) -18f else b.upperArmR,
                    forearmR = if (b.forearmR == 10f) -36f else b.forearmR,
                    headAngle = b.headAngle + c * 2.5f * k
                )
            }
            ActionMotionKind.ARM_WAVE -> b.copy(
                upperArmR = -125f - s * 14f * k,
                forearmR = -40f + s * 38f * k,
                headAngle = b.headAngle + s * 5f * k,
                spineAngle = b.spineAngle + s * 3f * k
            )
            ActionMotionKind.ARM_POINT -> b.copy(
                upperArmR = -88f + s * 6f * k,
                forearmR = -6f + s * 5f * k,
                spineAngle = 6f * k,
                headAngle = 4f
            )
            ActionMotionKind.JUMP_ARC -> {
                val arc = sin(phase * PI.toFloat()).coerceAtLeast(0f)
                val crouch = if (phase < 0.16f) (1f - phase / 0.16f) * 18f else 0f
                b.copy(
                    rootY = crouch - arc * 92f * k,
                    squashY = 1f + arc * 0.14f - crouch * 0.008f,
                    squashX = 1f - arc * 0.1f + crouch * 0.006f,
                    upperArmL = 18f + arc * 120f,
                    upperArmR = -18f - arc * 120f,
                    thighL = -arc * 24f + crouch,
                    calfL = arc * 38f,
                    thighR = arc * 18f + crouch,
                    calfR = arc * 32f
                )
            }
            ActionMotionKind.FALL_OVER -> {
                val t = (phase * 1.25f).coerceIn(0f, 1f)
                val ease = t * t
                val dir = if (preset.speed < 0f) -1f else 1f
                b.copy(
                    rootY = ease * 68f * k,
                    hipAngle = ease * 82f * dir,
                    spineAngle = ease * 18f * dir,
                    upperArmL = 20f + ease * 85f,
                    upperArmR = -20f - ease * 85f,
                    thighL = ease * -20f,
                    thighR = ease * 18f
                )
            }
            ActionMotionKind.DANCE_GROOVE -> b.copy(
                rootX = s * 14f * k,
                rootY = -abs(s) * 18f * k,
                hipAngle = s * 12f * k,
                spineAngle = -s * 14f * k,
                headAngle = s * 12f * k,
                upperArmL = 55f + s * 68f * k,
                forearmL = -48f - c * 28f * k,
                upperArmR = -55f + s * 68f * k,
                forearmR = -48f + c * 28f * k,
                thighL = s * 22f * k,
                thighR = -s * 22f * k
            )
            ActionMotionKind.PUNCH_STRIKE -> {
                val hit = sin(phase * PI.toFloat()).coerceAtLeast(0f)
                b.copy(
                    spineAngle = hit * 22f * k,
                    upperArmR = -25f - hit * 68f * k,
                    forearmR = -85f + hit * 82f * k,
                    upperArmL = 32f + hit * 28f,
                    thighL = 20f,
                    thighR = -22f
                )
            }
            ActionMotionKind.KICK_STRIKE -> {
                val hit = sin(phase * PI.toFloat()).coerceAtLeast(0f)
                b.copy(
                    spineAngle = -hit * 18f * k,
                    thighR = -hit * 94f * k,
                    calfR = hit * 18f,
                    thighL = 8f,
                    upperArmL = 42f,
                    upperArmR = -42f
                )
            }
            ActionMotionKind.HEAD_NOD -> b.copy(
                headAngle = b.headAngle + s * 18f * k,
                spineAngle = b.spineAngle + s * 4f * k
            )
            ActionMotionKind.HEAD_SHAKE -> b.copy(
                headAngle = b.headAngle + s * 20f * k,
                rootX = s * 3f * k
            )
            ActionMotionKind.SHIVER -> b.copy(
                rootX = s * 6.5f * k,
                spineAngle = s * 4f * k,
                upperArmL = 28f + s * 8f,
                forearmL = -68f,
                upperArmR = -28f - s * 8f,
                forearmR = 68f
            )
            ActionMotionKind.CELEBRATE -> b.copy(
                rootY = -abs(s) * 28f * k,
                upperArmL = 138f + s * 20f * k,
                upperArmR = -138f - s * 20f * k,
                forearmL = -18f,
                forearmR = 18f,
                headAngle = s * 8f * k
            )
            ActionMotionKind.CLAP -> b.copy(
                upperArmL = -58f + s * 10f,
                forearmL = -55f + abs(s) * 26f,
                upperArmR = -58f - s * 10f,
                forearmR = -55f - abs(s) * 26f,
                headAngle = s * 4f
            )
            ActionMotionKind.BOW -> {
                val bend = sin(phase * PI.toFloat()).coerceAtLeast(0f)
                b.copy(
                    spineAngle = bend * 38f * k,
                    headAngle = bend * 22f * k,
                    rootY = bend * 14f * k,
                    upperArmL = 18f + bend * 28f,
                    upperArmR = -18f - bend * 28f
                )
            }
            ActionMotionKind.FACEPALM -> b.copy(
                upperArmR = -108f,
                forearmR = -112f + s * 8f * k,
                headAngle = 14f + s * 5f * k,
                spineAngle = 8f
            )
            ActionMotionKind.SHRUG -> {
                val lift = sin(phase * PI.toFloat()).coerceAtLeast(0f)
                b.copy(
                    upperArmL = 32f + lift * 22f * k,
                    forearmL = -78f - lift * 28f * k,
                    upperArmR = -32f - lift * 22f * k,
                    forearmR = -78f - lift * 28f * k,
                    headAngle = lift * 10f * k,
                    rootY = -lift * 5f
                )
            }
            ActionMotionKind.INTERACT_REACH -> {
                val reach = sin(phase * PI.toFloat()).coerceAtLeast(0f)
                b.copy(
                    spineAngle = reach * 12f * k,
                    upperArmR = -48f - reach * 42f * k,
                    forearmR = -28f + reach * 22f * k,
                    rootX = reach * 12f * k
                )
            }
            ActionMotionKind.OBJECT_HOLD -> b.copy(
                rootY = b.rootY + s * 2.5f * k,
                headAngle = b.headAngle + s * 2.8f * k,
                forearmR = b.forearmR + s * 6f * k
            )
            ActionMotionKind.CUSTOM_KEYFRAME -> {
                val t = sin(phase * PI.toFloat())
                lerpPose(b, preset.targetPose, t * k.coerceIn(0f, 1.5f))
            }
        }
    }

    fun lerpPose(a: BonePose, b: BonePose, t: Float): BonePose {
        fun l(x: Float, y: Float) = x + (y - x) * t
        return BonePose(
            rootX = l(a.rootX, b.rootX),
            rootY = l(a.rootY, b.rootY),
            hipAngle = l(a.hipAngle, b.hipAngle),
            spineAngle = l(a.spineAngle, b.spineAngle),
            headAngle = l(a.headAngle, b.headAngle),
            upperArmL = l(a.upperArmL, b.upperArmL),
            forearmL = l(a.forearmL, b.forearmL),
            upperArmR = l(a.upperArmR, b.upperArmR),
            forearmR = l(a.forearmR, b.forearmR),
            thighL = l(a.thighL, b.thighL),
            calfL = l(a.calfL, b.calfL),
            thighR = l(a.thighR, b.thighR),
            calfR = l(a.calfR, b.calfR),
            squashX = l(a.squashX, b.squashX),
            squashY = l(a.squashY, b.squashY)
        )
    }
}
