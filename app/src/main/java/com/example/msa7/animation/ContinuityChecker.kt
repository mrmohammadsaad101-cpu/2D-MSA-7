package com.example.msa7.animation

import com.example.msa7.core.SceneModel

enum class IssueSeverity { WARNING, ERROR }

data class ContinuityIssue(
    val id: String,
    val severity: IssueSeverity,
    val message: String,
    val autoFixLabel: String,
    val fix: (SceneModel) -> SceneModel
)

/**
 * Automated Animation Continuity & QA Diagnostics Engine.
 * Detects timing overlaps, off-screen staging, orphaned dialogue, and invalid clips,
 * and provides deterministic 1-tap auto-fixes for every single issue.
 */
object ContinuityChecker {

    fun analyze(scene: SceneModel): List<ContinuityIssue> {
        val issues = mutableListOf<ContinuityIssue>()

        if (scene.characters.isEmpty()) {
            issues.add(
                ContinuityIssue(
                    id = "no_chars",
                    severity = IssueSeverity.WARNING,
                    message = "No characters are staged in this scene.",
                    autoFixLabel = "Keep as BG shot",
                    fix = { it }
                )
            )
        }

        // 1. Invalid or inverted clip durations
        val badClips = scene.clips.filter { it.endMs <= it.startMs || it.endMs - it.startMs < 200L }
        if (badClips.isNotEmpty()) {
            issues.add(
                ContinuityIssue(
                    id = "bad_clip_dur",
                    severity = IssueSeverity.ERROR,
                    message = "${badClips.size} clip(s) have invalid duration (< 0.2s).",
                    autoFixLabel = "Fix durations",
                    fix = { s ->
                        s.copy(clips = s.clips.map { c ->
                            if (c.endMs - c.startMs < 200L) c.copy(endMs = (c.startMs + 1200L).coerceAtMost(s.durationMs)) else c
                        })
                    }
                )
            )
        }

        // 2. Clips extending past scene duration
        val overflowClips = scene.clips.filter { it.endMs > scene.durationMs }
        if (overflowClips.isNotEmpty()) {
            issues.add(
                ContinuityIssue(
                    id = "clip_overflow",
                    severity = IssueSeverity.WARNING,
                    message = "${overflowClips.size} clip(s) extend past scene end (${scene.durationMs / 1000f}s).",
                    autoFixLabel = "Extend scene",
                    fix = { s ->
                        val maxEnd = s.clips.maxOfOrNull { it.endMs } ?: s.durationMs
                        s.copy(durationMs = maxOf(s.durationMs, maxEnd))
                    }
                )
            )
        }

        // 3. Overlapping clips for the same character
        var overlaps = 0
        scene.clips.groupBy { it.characterId }.values.forEach { list ->
            val sorted = list.sortedBy { it.startMs }
            for (i in 0 until sorted.lastIndex) {
                if (sorted[i].endMs > sorted[i + 1].startMs) overlaps++
            }
        }
        if (overlaps > 0) {
            issues.add(
                ContinuityIssue(
                    id = "clip_overlap",
                    severity = IssueSeverity.WARNING,
                    message = "$overlaps overlapping clip boundary(ies) on the same character track.",
                    autoFixLabel = "Auto-trim overlaps",
                    fix = { s ->
                        val fixed = mutableListOf<com.example.msa7.core.CharacterTimelineClip>()
                        s.clips.groupBy { it.characterId }.values.forEach { list ->
                            val sorted = list.sortedBy { it.startMs }.toMutableList()
                            for (i in 0 until sorted.lastIndex) {
                                if (sorted[i].endMs > sorted[i + 1].startMs) {
                                    sorted[i] = sorted[i].copy(endMs = maxOf(sorted[i].startMs + 250L, sorted[i + 1].startMs))
                                }
                            }
                            fixed.addAll(sorted)
                        }
                        s.copy(clips = fixed.sortedBy { it.startMs })
                    }
                )
            )
        }

        // 4. Characters staged off-screen
        val offscreen = scene.characters.filter { it.x < 0.06f || it.x > 0.94f }
        if (offscreen.isNotEmpty()) {
            issues.add(
                ContinuityIssue(
                    id = "offscreen_chars",
                    severity = IssueSeverity.WARNING,
                    message = "${offscreen.size} character(s) positioned near/outside frame edge.",
                    autoFixLabel = "Bring inside frame",
                    fix = { s ->
                        s.copy(characters = s.characters.map { c -> c.copy(x = c.x.coerceIn(0.14f, 0.86f)) })
                    }
                )
            )
        }

        // 5. Orphaned dialogue referencing missing character on stage
        val stagedIds = scene.characters.map { it.characterId }.toSet()
        val orphanDlg = scene.dialogue.filter { it.characterId !in stagedIds }
        if (orphanDlg.isNotEmpty() && scene.characters.isNotEmpty()) {
            issues.add(
                ContinuityIssue(
                    id = "orphan_dialogue",
                    severity = IssueSeverity.ERROR,
                    message = "${orphanDlg.size} dialogue line(s) belong to a speaker not on stage.",
                    autoFixLabel = "Reassign to lead",
                    fix = { s ->
                        val fallback = s.characters.first().characterId
                        s.copy(dialogue = s.dialogue.map { d ->
                            if (d.characterId !in stagedIds) d.copy(characterId = fallback) else d
                        })
                    }
                )
            )
        }

        // 6. Camera zoom extremes
        if (scene.camera.zoom < 0.7f || scene.camera.zoom > 2.6f) {
            issues.add(
                ContinuityIssue(
                    id = "bad_zoom",
                    severity = IssueSeverity.WARNING,
                    message = "Camera zoom (${"%.1f".format(scene.camera.zoom)}x) may crop the background.",
                    autoFixLabel = "Clamp camera",
                    fix = { s -> s.copy(camera = s.camera.copy(zoom = s.camera.zoom.coerceIn(1.0f, 2.0f), panX = 0f, panY = 0f)) }
                )
            )
        }

        return issues
    }
}
