package com.example.msa7.animation

import com.example.msa7.core.AudioTrackKind
import com.example.msa7.core.CameraKeyframe
import com.example.msa7.core.CameraState
import com.example.msa7.core.EasingCurve
import com.example.msa7.core.SceneModel

/**
 * Smart Audio / Dialogue-Driven Auto-Cut Camera Engine.
 * Inspects dialogue lines, recorded voice clips, and character stage positions
 * to deterministically place cinematic shot keyframes (Wide -> Speaker MCU -> Reaction -> Wide).
 */
object AutoCameraEngine {

    private data class SpeakerCue(val characterId: String, val startMs: Long, val endMs: Long, val intense: Boolean)

    fun generateSmartCameraKeyframes(scene: SceneModel): List<CameraKeyframe> {
        val cues = mutableListOf<SpeakerCue>()

        scene.dialogue.forEach { dl ->
            val intense = dl.text.contains("!") || dl.emotionTag in setOf("angry", "excited", "surprised", "shout")
            cues.add(SpeakerCue(dl.characterId, dl.startMs, dl.startMs + dl.durationMs, intense))
        }
        scene.audioClips
            .filter { it.kind == AudioTrackKind.VOICE && it.characterId != null }
            .forEach { ac ->
                val dup = cues.any { it.characterId == ac.characterId && kotlin.math.abs(it.startMs - ac.startMs) < 500L }
                if (!dup) {
                    cues.add(SpeakerCue(ac.characterId!!, ac.startMs, ac.startMs + ac.durationMs, false))
                }
            }

        val sortedCues = cues.sortedBy { it.startMs }
        val keys = mutableListOf<CameraKeyframe>()

        // Always open with a clean wide establishing shot
        keys.add(
            CameraKeyframe(
                timeMs = 0L,
                state = CameraState(zoom = 1.0f, panX = 0f, panY = 0f, shotLabel = "Wide Establish"),
                easing = EasingCurve.EASE_OUT
            )
        )

        if (sortedCues.isEmpty()) {
            // Fallback cinematic push-in across silent scenes
            val mid = (scene.durationMs / 2L).coerceAtLeast(500L)
            val lead = scene.characters.firstOrNull()
            val panX = ((lead?.x ?: 0.5f) - 0.5f) * 0.55f
            keys.add(
                CameraKeyframe(
                    timeMs = mid,
                    state = CameraState(zoom = 1.28f, panX = panX, panY = -0.04f, shotLabel = "Slow Push-In"),
                    easing = EasingCurve.EASE_IN_OUT
                )
            )
            keys.add(
                CameraKeyframe(
                    timeMs = scene.durationMs.coerceAtLeast(1000L),
                    state = CameraState(zoom = 1.0f, panX = 0f, panY = 0f, shotLabel = "Wide Outro"),
                    easing = EasingCurve.EASE_IN_OUT
                )
            )
            return keys
        }

        fun speakerXAt(charId: String, timeMs: Long): Float {
            val ac = scene.clips
                .filter { it.characterId == charId && timeMs in it.startMs..it.endMs }
                .maxByOrNull { it.startMs }
            if (ac != null) {
                val frac = ((timeMs - ac.startMs).toFloat() / (ac.endMs - ac.startMs).coerceAtLeast(1L)).coerceIn(0f, 1f)
                return ac.startX + (ac.endX - ac.startX) * frac
            }
            return scene.characters.firstOrNull { it.characterId == charId }?.x ?: 0.5f
        }

        sortedCues.forEachIndexed { idx, cue ->
            val sx = speakerXAt(cue.characterId, cue.startMs)
            val panX = ((sx - 0.5f) * 0.65f).coerceIn(-0.34f, 0.34f)
            val zoom = if (cue.intense) 1.62f else if (idx % 2 == 0) 1.38f else 1.48f
            val label = if (cue.intense) "Dramatic CU" else "Speaker MCU"
            val cutTime = cue.startMs.coerceIn(180L, (scene.durationMs - 200L).coerceAtLeast(180L))

            keys.add(
                CameraKeyframe(
                    timeMs = cutTime,
                    state = CameraState(
                        zoom = zoom,
                        panX = panX,
                        panY = -0.05f,
                        shotLabel = label,
                        shakeIntensity = if (cue.intense) 0.18f else 0f
                    ),
                    easing = if (cue.intense) EasingCurve.OVERSHOOT else EasingCurve.EASE_IN_OUT
                )
            )
        }

        // Closing pullback to wide shot
        val endPull = (scene.durationMs - 300L).coerceAtLeast(sortedCues.last().startMs + 400L).coerceAtMost(scene.durationMs)
        keys.add(
            CameraKeyframe(
                timeMs = endPull,
                state = CameraState(zoom = 1.0f, panX = 0f, panY = 0f, shotLabel = "Wide Outro"),
                easing = EasingCurve.EASE_OUT
            )
        )

        return keys.distinctBy { it.timeMs / 120L }.sortedBy { it.timeMs }
    }
}
