package com.example.msa7.audio

import com.example.msa7.core.DialogueLine
import com.example.msa7.core.VisemeShape

/**
 * Deterministic Bilingual (English & Arabic) Phoneme-to-Viseme Lip-Sync Engine.
 * Works fully offline for typed dialogue lines AND blends seamlessly with
 * recorded microphone amplitude waveforms.
 */
object LipSyncEngine {

    /**
     * Estimate realistic natural cartoon speaking duration from text word count (~2.7 words/sec).
     */
    fun estimateDurationMs(text: String): Long {
        val words = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        return (words * 370L + 600L).coerceIn(1000L, 14_000L)
    }

    /**
     * Evaluate the exact mouth viseme shape at [timeMs] within a [DialogueLine].
     * Uses character-level English and Arabic phonetic mapping with natural closures on spaces/punctuation.
     */
    fun visemeForDialogue(line: DialogueLine, timeMs: Long): Pair<VisemeShape, Float> {
        val clean = line.text.trim()
        if (clean.isEmpty() || line.durationMs <= 0L) return VisemeShape.CLOSED to 0f
        val localMs = (timeMs - line.startMs).coerceIn(0L, line.durationMs)
        val frac = (localMs.toFloat() / line.durationMs.toFloat()).coerceIn(0f, 0.999f)
        val charIdx = (frac * clean.length).toInt().coerceIn(0, clean.lastIndex)
        val ch = clean[charIdx].lowercaseChar()

        val viseme = charToViseme(ch)
        val openness = when (viseme) {
            VisemeShape.CLOSED -> 0.05f
            VisemeShape.LOWER_LIP -> 0.16f
            VisemeShape.UPPER_TEETH -> 0.24f
            VisemeShape.SLIGHTLY_OPEN -> 0.34f
            VisemeShape.TEETH_VISIBLE -> 0.42f
            VisemeShape.TONGUE_VISIBLE -> 0.46f
            VisemeShape.TALKING -> 0.56f
            VisemeShape.ROUNDED -> 0.62f
            VisemeShape.WIDE_OPEN -> 0.92f
            VisemeShape.SHOUTING -> 1.0f
            VisemeShape.LAUGHING -> 0.85f
            VisemeShape.CRYING -> 0.78f
            VisemeShape.SMILING -> 0.18f
            VisemeShape.FROWNING -> 0.14f
        }
        return viseme to openness
    }

    fun charToViseme(ch: Char): VisemeShape = when (ch) {
        // Bilabials / closed lips (EN + AR)
        'm', 'b', 'p', 'م', 'ب', ' ', '.', ',', '!', '?', '،', '؟' -> VisemeShape.CLOSED
        // Rounded vowels / glides (EN + AR)
        'o', 'u', 'w', 'و', 'ض', 'ط', 'ظ' -> VisemeShape.ROUNDED
        // Wide open vowels (EN + AR)
        'a', 'أ', 'إ', 'آ', 'ا', 'ع', 'ح', 'ه', 'ة' -> VisemeShape.WIDE_OPEN
        // Smile / high front vowels (EN + AR)
        'e', 'i', 'y', 's', 'z', 'ي', 'ى', 'س', 'ز', 'ص', 'ش' -> VisemeShape.TEETH_VISIBLE
        // Labiodental (EN + AR)
        'f', 'v', 'ف' -> VisemeShape.UPPER_TEETH
        // Dental / tongue (EN + AR)
        'l', 'n', 't', 'd', 'r', 'ل', 'ن', 'ت', 'د', 'ر', 'ث', 'ذ' -> VisemeShape.TONGUE_VISIBLE
        // Mid consonants (EN + AR)
        else -> VisemeShape.TALKING
    }
}
