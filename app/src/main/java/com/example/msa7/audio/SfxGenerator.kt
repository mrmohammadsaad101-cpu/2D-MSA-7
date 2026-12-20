package com.example.msa7.audio

import android.content.Context
import com.example.msa7.core.AudioClip
import com.example.msa7.core.AudioTrackKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class BuiltInSfx(val label: String, val kind: AudioTrackKind, val durationMs: Long) {
    POP("Pop", AudioTrackKind.SFX, 220L),
    WHOOSH("Whoosh", AudioTrackKind.SFX, 520L),
    BOING("Boing", AudioTrackKind.SFX, 620L),
    DING("Bell Ding", AudioTrackKind.SFX, 760L),
    CLAP("Clap", AudioTrackKind.SFX, 320L),
    IMPACT("Hit / Thud", AudioTrackKind.SFX, 420L),
    FOOTSTEP("Footstep", AudioTrackKind.SFX, 180L),
    SPARKLE("Magic Chime", AudioTrackKind.SFX, 900L),
    MUSIC_UPBEAT("Upbeat Loop", AudioTrackKind.MUSIC, 6000L),
    MUSIC_MYSTERY("Mystery Pad", AudioTrackKind.MUSIC, 6000L)
}

/**
 * Pure local 44.1 kHz PCM WAV synthesizer for cartoon SFX and background music beds.
 * Zero internet, zero bundled MP3 bloat — generates real WAV files directly into filesDir
 * so they play cleanly in live preview AND mix deterministically into MP4 exports.
 */
object SfxGenerator {

    suspend fun generateClip(
        context: Context,
        sfx: BuiltInSfx,
        startMs: Long
    ): AudioClip = withContext(Dispatchers.IO) {
        val sr = AudioMixerEngine.TARGET_SAMPLE_RATE
        val n = ((sfx.durationMs * sr) / 1000L).toInt().coerceAtLeast(1024)
        val rng = Random(sfx.ordinal * 7919 + 42)
        val pcm = ShortArray(n) { i ->
            val t = i.toDouble() / sr.toDouble()
            val u = i.toDouble() / n.toDouble()
            val sample: Double = when (sfx) {
                BuiltInSfx.POP -> {
                    val f = 220.0 + 980.0 * exp(-t * 28.0)
                    sin(2.0 * PI * f * t) * exp(-t * 24.0) * 0.85
                }
                BuiltInSfx.WHOOSH -> {
                    val env = sin(u * PI)
                    val noise = (rng.nextDouble() * 2.0 - 1.0)
                    val sweep = sin(2.0 * PI * (180.0 + 620.0 * env) * t)
                    (noise * 0.55 + sweep * 0.25) * env * 0.72
                }
                BuiltInSfx.BOING -> {
                    val vib = 1.0 + 0.14 * sin(2.0 * PI * 18.0 * t)
                    val f = (160.0 + 260.0 * (1.0 - exp(-t * 9.0))) * vib
                    sin(2.0 * PI * f * t) * exp(-t * 3.8) * 0.78
                }
                BuiltInSfx.DING -> {
                    val env = exp(-t * 4.5)
                    (sin(2.0 * PI * 1046.5 * t) * 0.65 + sin(2.0 * PI * 2093.0 * t) * 0.35) * env * 0.78
                }
                BuiltInSfx.CLAP -> {
                    val env = exp(-t * 32.0) + 0.6 * exp(-abs(t - 0.045) * 40.0)
                    val noise = (rng.nextDouble() * 2.0 - 1.0)
                    (noise * env).coerceIn(-1.0, 1.0) * 0.72
                }
                BuiltInSfx.IMPACT -> {
                    val f = 140.0 * exp(-t * 14.0) + 42.0
                    val boom = sin(2.0 * PI * f * t) * exp(-t * 10.0)
                    val crack = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 35.0) * 0.45
                    (boom + crack).coerceIn(-1.0, 1.0) * 0.88
                }
                BuiltInSfx.FOOTSTEP -> {
                    val f = 95.0 * exp(-t * 25.0) + 38.0
                    val thump = sin(2.0 * PI * f * t) * exp(-t * 30.0)
                    val grit = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 42.0) * 0.25
                    (thump + grit) * 0.75
                }
                BuiltInSfx.SPARKLE -> {
                    val freqs = doubleArrayOf(587.33, 880.0, 1174.66, 1567.98)
                    val idx = ((t / 0.14).toInt()).coerceIn(0, freqs.lastIndex)
                    val localT = t - idx * 0.14
                    val env = exp(-localT * 5.2) * (1.0 - u * 0.35)
                    sin(2.0 * PI * freqs[idx] * t) * env * 0.68
                }
                BuiltInSfx.MUSIC_UPBEAT -> {
                    val chords = arrayOf(
                        doubleArrayOf(261.63, 329.63, 392.00), // C
                        doubleArrayOf(220.00, 261.63, 329.63), // Am
                        doubleArrayOf(174.61, 220.00, 261.63), // F
                        doubleArrayOf(196.00, 246.94, 293.66)  // G
                    )
                    val step = (t / 0.75).toInt() % chords.size
                    val ch = chords[step]
                    val beat = (t % 0.375) / 0.375
                    val pluckEnv = exp(-beat * 3.8)
                    val arpFreq = ch[(t / 0.1875).toInt() % ch.size] * 2.0
                    val pad = (sin(2.0 * PI * ch[0] * t) + sin(2.0 * PI * ch[1] * t) + sin(2.0 * PI * ch[2] * t)) / 3.0
                    val arp = sin(2.0 * PI * arpFreq * t) * exp(-((t % 0.1875) / 0.1875) * 4.5)
                    val fade = minOf(1.0, minOf(t / 0.25, (sfx.durationMs / 1000.0 - t) / 0.35)).coerceAtLeast(0.0)
                    (pad * 0.24 + arp * 0.22 * pluckEnv) * fade
                }
                BuiltInSfx.MUSIC_MYSTERY -> {
                    val pad = sin(2.0 * PI * 146.83 * t) * 0.32 +
                        sin(2.0 * PI * 220.0 * t + sin(t * 1.1) * 0.5) * 0.24 +
                        sin(2.0 * PI * 261.63 * t) * 0.18
                    val pulse = 0.65 + 0.35 * sin(2.0 * PI * 0.5 * t)
                    val fade = minOf(1.0, minOf(t / 0.4, (sfx.durationMs / 1000.0 - t) / 0.5)).coerceAtLeast(0.0)
                    pad * pulse * fade * 0.45
                }
            }
            (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

        val dir = File(context.filesDir, "audio_clips").apply { mkdirs() }
        val file = File(dir, "sfx_${sfx.name.lowercase()}_${System.currentTimeMillis()}.wav")
        AudioMixerEngine.writeWavFile(file, pcm, sr)

        val bars = 32
        val bucket = (pcm.size / bars).coerceAtLeast(1)
        val wf = List(bars) { b ->
            var peak = 0
            val s0 = b * bucket
            val s1 = minOf(pcm.size, s0 + bucket)
            for (k in s0 until s1) {
                val v = abs(pcm[k].toInt())
                if (v > peak) peak = v
            }
            (peak / 32768f).coerceIn(0f, 1f)
        }

        AudioClip(
            label = if (sfx.kind == AudioTrackKind.MUSIC) "♪ ${sfx.label}" else sfx.label,
            filePath = file.absolutePath,
            characterId = null,
            startMs = startMs.coerceAtLeast(0L),
            durationMs = sfx.durationMs,
            volume = if (sfx.kind == AudioTrackKind.MUSIC) 0.55f else 0.85f,
            kind = sfx.kind,
            waveform = wf
        )
    }
}
