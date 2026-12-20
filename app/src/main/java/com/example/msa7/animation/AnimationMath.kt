package com.example.msa7.animation

import com.example.msa7.core.CameraKeyframe
import com.example.msa7.core.CameraState
import com.example.msa7.core.EasingCurve
import com.example.msa7.core.ExpressionParams
import com.example.msa7.core.VisemeShape
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin

/**
 * Production-grade animation math engine:
 * - Full Disney-style easing curve evaluation (overshoot, anticipation, bounce, elastic, stepped on 2s)
 * - Smooth facial expression interpolation (zero abrupt popping!)
 * - Organic auto-blink procedural cycle
 * - Multi-keyframe camera rig interpolation + screen shake impulse
 */
object AnimationMath {

    fun applyEasing(tRaw: Float, curve: EasingCurve): Float {
        val t = tRaw.coerceIn(0f, 1f)
        return when (curve) {
            EasingCurve.LINEAR -> t
            EasingCurve.EASE_IN -> t * t * t
            EasingCurve.EASE_OUT -> 1f - (1f - t).pow(3)
            EasingCurve.EASE_IN_OUT -> if (t < 0.5f) 4f * t * t * t else 1f - (-2f * t + 2f).pow(3) / 2f
            EasingCurve.OVERSHOOT -> {
                val c1 = 1.70158f
                val c3 = c1 + 1f
                1f + c3 * (t - 1f).pow(3) + c1 * (t - 1f).pow(2)
            }
            EasingCurve.ANTICIPATION -> {
                val c1 = 1.70158f
                val c3 = c1 + 1f
                c3 * t * t * t - c1 * t * t
            }
            EasingCurve.BOUNCE -> easeOutBounce(t)
            EasingCurve.ELASTIC -> when {
                t == 0f -> 0f
                t == 1f -> 1f
                else -> 2f.pow(-10f * t) * sin((t * 10f - 0.75f) * (2f * PI.toFloat() / 3f)) + 1f
            }
            EasingCurve.STEPPED -> (floor(t * 12f) / 12f).coerceIn(0f, 1f)
        }
    }

    private fun easeOutBounce(x: Float): Float {
        val n1 = 7.5625f
        val d1 = 2.75f
        return when {
            x < 1f / d1 -> n1 * x * x
            x < 2f / d1 -> { val t = x - 1.5f / d1; n1 * t * t + 0.75f }
            x < 2.5f / d1 -> { val t = x - 2.25f / d1; n1 * t * t + 0.9375f }
            else -> { val t = x - 2.625f / d1; n1 * t * t + 0.984375f }
        }
    }

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    /**
     * Smoothly blends every continuous facial rig parameter between two expressions.
     * Switches boolean VFX flags at midpoint to preserve crisp cartoon readability.
     */
    fun lerpExpression(a: ExpressionParams, b: ExpressionParams, tRaw: Float): ExpressionParams {
        val t = tRaw.coerceIn(0f, 1f)
        return ExpressionParams(
            leftBrowHeight = lerp(a.leftBrowHeight, b.leftBrowHeight, t),
            rightBrowHeight = lerp(a.rightBrowHeight, b.rightBrowHeight, t),
            leftBrowAngle = lerp(a.leftBrowAngle, b.leftBrowAngle, t),
            rightBrowAngle = lerp(a.rightBrowAngle, b.rightBrowAngle, t),
            leftEyeOpen = lerp(a.leftEyeOpen, b.leftEyeOpen, t),
            rightEyeOpen = lerp(a.rightEyeOpen, b.rightEyeOpen, t),
            pupilX = lerp(a.pupilX, b.pupilX, t),
            pupilY = lerp(a.pupilY, b.pupilY, t),
            pupilSize = lerp(a.pupilSize, b.pupilSize, t),
            mouthShape = if (t < 0.5f) a.mouthShape else b.mouthShape,
            mouthCurve = lerp(a.mouthCurve, b.mouthCurve, t),
            mouthOpen = lerp(a.mouthOpen, b.mouthOpen, t),
            jawDrop = lerp(a.jawDrop, b.jawDrop, t),
            cheekBlush = lerp(a.cheekBlush, b.cheekBlush, t),
            showTears = if (t < 0.5f) a.showTears else b.showTears,
            heavyTears = if (t < 0.5f) a.heavyTears else b.heavyTears,
            showSweatDrop = if (t < 0.5f) a.showSweatDrop else b.showSweatDrop,
            showAngerVein = if (t < 0.5f) a.showAngerVein else b.showAngerVein,
            showSparkle = if (t < 0.5f) a.showSparkle else b.showSparkle,
            showShadowForehead = if (t < 0.5f) a.showShadowForehead else b.showShadowForehead,
            showDizzySpirals = if (t < 0.5f) a.showDizzySpirals else b.showDizzySpirals
        )
    }

    /**
     * Organic per-character blinking multiplier (0f = blink shut, 1f = open).
     * Seeded by character ID hash so multiple characters NEVER blink in robotic unison.
     */
    fun autoBlinkFactor(characterSeed: Int, timeMs: Long): Float {
        val period = 3400L + (abs(characterSeed) % 1400)
        val offset = (abs(characterSeed * 73) % 2100)
        val local = (timeMs + offset) % period
        val blinkDur = 140L
        return if (local < blinkDur) {
            val phase = local.toFloat() / blinkDur
            abs(cos(phase * PI.toFloat()))
        } else 1f
    }

    /**
     * Smoothly interpolates multi-keyframe camera states at [timeMs].
     */
    fun evaluateCamera(
        fallback: CameraState,
        keyframes: List<CameraKeyframe>,
        timeMs: Long
    ): CameraState {
        if (keyframes.isEmpty()) return applyShake(fallback, timeMs)
        val sorted = keyframes.sortedBy { it.timeMs }
        if (timeMs <= sorted.first().timeMs) return applyShake(sorted.first().state, timeMs)
        if (timeMs >= sorted.last().timeMs) return applyShake(sorted.last().state, timeMs)

        var prev = sorted.first()
        var next = sorted.last()
        for (i in 0 until sorted.lastIndex) {
            if (timeMs in sorted[i].timeMs..sorted[i + 1].timeMs) {
                prev = sorted[i]
                next = sorted[i + 1]
                break
            }
        }
        val span = (next.timeMs - prev.timeMs).coerceAtLeast(1L).toFloat()
        val rawT = ((timeMs - prev.timeMs).toFloat() / span).coerceIn(0f, 1f)
        val t = applyEasing(rawT, next.easing)

        val blended = CameraState(
            zoom = lerp(prev.state.zoom, next.state.zoom, t),
            panX = lerp(prev.state.panX, next.state.panX, t),
            panY = lerp(prev.state.panY, next.state.panY, t),
            rotation = lerp(prev.state.rotation, next.state.rotation, t),
            shotLabel = if (rawT < 0.5f) prev.state.shotLabel else next.state.shotLabel,
            shakeIntensity = lerp(prev.state.shakeIntensity, next.state.shakeIntensity, t)
        )
        return applyShake(blended, timeMs)
    }

    private fun applyShake(state: CameraState, timeMs: Long): CameraState {
        if (state.shakeIntensity <= 0.01f) return state
        val k = state.shakeIntensity * 0.018f
        val ox = sin(timeMs * 0.085f) * k
        val oy = cos(timeMs * 0.112f) * k
        return state.copy(panX = state.panX + ox, panY = state.panY + oy)
    }

    /**
     * Smoothly snaps a value to a grid step (e.g. 100ms or frame boundary).
     */
    fun snapTimeMs(timeMs: Long, gridMs: Long = 100L): Long =
        ((timeMs + gridMs / 2L) / gridMs) * gridMs
}
