package com.example.msa7.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.msa7.core.AudioClip
import com.example.msa7.core.VisemeShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.min

private const val TAG = "AudioStudioEngine"

/**
 * Complete local Audio & Voice Engine:
 * - Real microphone recording (M4A/AAC) with live amplitude sampling
 * - Real SAF voice file import (MP3/M4A/WAV/OGG/AAC) with PCM waveform extraction
 * - Multi-clip concurrent preview playback synchronized to timeline playhead
 * - Real Android Text-To-Speech (EN / AR) live preview + WAV file synthesis for MP4 mixing
 */
class AudioStudioEngine(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var activePreviewPlayers = mutableMapOf<String, MediaPlayer>()
    private var soloPlayer: MediaPlayer? = null
    private var currentFile: File? = null
    private var startTimeMs: Long = 0L
    private val waveformSamples = mutableListOf<Float>()

    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsReady: Boolean = false
    private val ttsCallbacks = mutableMapOf<String, () -> Unit>()

    val isRecording: Boolean get() = recorder != null
    val isTtsAvailable: Boolean get() = ttsReady

    init {
        initTts()
    }

    private fun initTts() {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                ttsReady = (status == TextToSpeech.SUCCESS)
                if (ttsReady) {
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) {
                            if (utteranceId != null) ttsCallbacks.remove(utteranceId)?.invoke()
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            if (utteranceId != null) ttsCallbacks.remove(utteranceId)?.invoke()
                        }
                        override fun onError(utteranceId: String?, errorCode: Int) {
                            if (utteranceId != null) ttsCallbacks.remove(utteranceId)?.invoke()
                        }
                    })
                    Log.d(TAG, "TTS initialized successfully")
                } else {
                    Log.w(TAG, "TTS init failed with status=$status")
                }
            }
        }.onFailure { Log.w(TAG, "Could not create TextToSpeech", it) }
    }

    /**
     * Auto-selects Arabic or English locale for a dialogue line based on script characters.
     */
    private fun pickLocaleForText(text: String, voiceProfileHint: String = ""): Locale {
        val hasArabic = text.any { it in '\u0600'..'\u06FF' || it in '\u0750'..'\u077F' }
        val wantsEgypt = voiceProfileHint.contains("egypt", ignoreCase = true) ||
            voiceProfileHint.contains("ar-eg", ignoreCase = true)
        return when {
            hasArabic && wantsEgypt -> Locale("ar", "EG")
            hasArabic -> Locale("ar")
            else -> Locale.US
        }
    }

    private fun applyTtsVoice(engine: TextToSpeech, text: String, pitch: Float, speed: Float, profileHint: String) {
        val desired = pickLocaleForText(text, profileHint)
        val res = engine.setLanguage(desired)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            if (desired.language == "ar") {
                engine.setLanguage(Locale("ar"))
            } else {
                engine.setLanguage(Locale.getDefault())
            }
        }
        engine.setPitch(pitch.coerceIn(0.5f, 2.0f))
        engine.setSpeechRate(speed.coerceIn(0.5f, 2.0f))
    }

    /**
     * Speak a dialogue line live during preview or voice testing.
     */
    fun speakDialogue(
        text: String,
        pitch: Float = 1.0f,
        speed: Float = 1.0f,
        profileHint: String = "",
        queueMode: Int = TextToSpeech.QUEUE_FLUSH
    ) {
        val engine = tts ?: return
        if (!ttsReady || text.isBlank()) return
        runCatching {
            applyTtsVoice(engine, text, pitch, speed, profileHint)
            val id = "tts_live_${UUID.randomUUID()}"
            engine.speak(text, queueMode, Bundle(), id)
        }.onFailure { Log.w(TAG, "TTS speak failed", it) }
    }

    fun stopTts() {
        runCatching { tts?.stop() }
    }

    /**
     * Synthesize a dialogue line directly into a local WAV file so it can be:
     * 1) Attached as a real editable AudioClip with real PCM waveform
     * 2) Mixed deterministically into exported H.264 + AAC MP4 videos!
     */
    suspend fun synthesizeToWavFile(
        text: String,
        pitch: Float = 1.0f,
        speed: Float = 1.0f,
        profileHint: String = ""
    ): File? = withContext(Dispatchers.IO) {
        if (!ttsReady || text.isBlank()) return@withContext null
        val engine = tts ?: return@withContext null
        val dir = File(context.filesDir, "audio_clips").apply { mkdirs() }
        val outFile = File(dir, "tts_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}.wav")

        val done = withTimeoutOrNull(12_000L) {
            suspendCancellableCoroutine<Boolean> { cont ->
                val uttId = "syn_${UUID.randomUUID()}"
                ttsCallbacks[uttId] = {
                    if (cont.isActive) cont.resume(outFile.exists() && outFile.length() > 44L)
                }
                cont.invokeOnCancellation { ttsCallbacks.remove(uttId) }
                runCatching {
                    applyTtsVoice(engine, text, pitch, speed, profileHint)
                    val params = Bundle()
                    val code = engine.synthesizeToFile(text, params, outFile, uttId)
                    if (code != TextToSpeech.SUCCESS) {
                        ttsCallbacks.remove(uttId)
                        if (cont.isActive) cont.resume(false)
                    }
                }.onFailure {
                    ttsCallbacks.remove(uttId)
                    if (cont.isActive) cont.resume(false)
                }
            }
        } ?: false

        if (done && outFile.exists() && outFile.length() > 44L) outFile else {
            runCatching { outFile.delete() }
            null
        }
    }

    /**
     * Create a real editable AudioClip from a synthesized TTS dialogue line.
     */
    suspend fun bakeTtsToClip(
        text: String,
        characterId: String?,
        label: String,
        startMs: Long,
        pitch: Float,
        speed: Float,
        profileHint: String
    ): AudioClip? = withContext(Dispatchers.IO) {
        val file = synthesizeToWavFile(text, pitch, speed, profileHint) ?: return@withContext null
        val dur = probeDurationMs(file.absolutePath).coerceAtLeast(400L)
        val wf = extractWaveform(file.absolutePath, targetBars = 64)
        AudioClip(
            label = label,
            filePath = file.absolutePath,
            characterId = characterId,
            startMs = startMs,
            durationMs = dur,
            waveform = wf,
            visemeTimeline = wf.mapIndexed { idx, amp ->
                ((idx.toLong() * dur) / wf.size.coerceAtLeast(1)) to ampToViseme(amp)
            }
        )
    }

    // --- Voice Recording ---
    fun startRecording(label: String): File {
        stopRecording()
        val dir = File(context.filesDir, "audio_clips").apply { mkdirs() }
        val file = File(dir, "voice_${System.currentTimeMillis()}.m4a")
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mr.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(44100)
            setAudioEncodingBitRate(128000)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        recorder = mr
        currentFile = file
        startTimeMs = System.currentTimeMillis()
        waveformSamples.clear()
        return file
    }

    suspend fun sampleLoop(onLevel: (Float) -> Unit) {
        while (recorder != null) {
            val amp = runCatching { (recorder?.maxAmplitude ?: 0) / 32767f }.getOrDefault(0f)
                .coerceIn(0f, 1f)
            waveformSamples.add(amp)
            onLevel(amp)
            delay(80L)
        }
    }

    fun stopRecording(characterId: String? = null, label: String = "Voice Take"): AudioClip? {
        val mr = recorder ?: return null
        val file = currentFile ?: return null
        runCatching { mr.stop() }
        runCatching { mr.release() }
        recorder = null
        val dur = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(300L)
        val wf = waveformSamples.ifEmpty { listOf(0.1f, 0.4f, 0.6f, 0.25f) }
        val visemes = wf.mapIndexed { idx, amp ->
            val t = (idx.toLong() * dur) / wf.size.coerceAtLeast(1)
            t to ampToViseme(amp)
        }
        return AudioClip(
            label = label,
            filePath = file.absolutePath,
            characterId = characterId,
            startMs = 0L,
            durationMs = dur,
            waveform = wf,
            visemeTimeline = visemes
        )
    }

    // --- Real SAF Voice Import ---
    suspend fun importAudioFromUri(
        uri: Uri,
        characterId: String?,
        startMs: Long
    ): AudioClip? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "audio_clips").apply { mkdirs() }
            val displayName = resolveDisplayName(uri) ?: "Imported Voice"
            val ext = displayName.substringAfterLast('.', "m4a").lowercase().take(4).ifBlank { "m4a" }
            val dest = File(dir, "imp_${System.currentTimeMillis()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            } ?: return@withContext null

            val dur = probeDurationMs(dest.absolutePath).coerceAtLeast(300L)
            val wf = extractWaveform(dest.absolutePath, targetBars = 64)
            AudioClip(
                label = displayName.substringBeforeLast('.').take(28),
                filePath = dest.absolutePath,
                characterId = characterId,
                startMs = startMs.coerceAtLeast(0L),
                durationMs = dur,
                waveform = wf,
                visemeTimeline = wf.mapIndexed { idx, amp ->
                    ((idx.toLong() * dur) / wf.size.coerceAtLeast(1)) to ampToViseme(amp)
                }
            )
        }.onFailure {
            Log.e(TAG, "Failed to import audio from $uri", it)
        }.getOrNull()
    }

    private fun resolveDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    fun probeDurationMs(filePath: String): Long = runCatching {
        val mmr = MediaMetadataRetriever()
        try {
            mmr.setDataSource(filePath)
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 1500L
        } finally {
            runCatching { mmr.release() }
        }
    }.getOrDefault(1500L)

    /**
     * Extracts real normalized amplitude waveform bars from WAV/M4A/MP3/OGG for lip-sync.
     */
    fun extractWaveform(filePath: String, targetBars: Int = 64): List<Float> {
        val file = File(filePath)
        if (!file.exists()) return emptyList()
        val pcm = runCatching { AudioMixerEngine.decodeToMonoPcm16(filePath, 16000) }.getOrNull()
        if (pcm == null || pcm.isEmpty()) {
            // Smooth fallback envelope so imported clips still animate mouth cleanly
            return List(targetBars) { i -> 0.25f + 0.5f * abs(kotlin.math.sin(i * 0.48f)) }
        }
        val bucket = (pcm.size / targetBars.coerceAtLeast(1)).coerceAtLeast(1)
        val raw = List(targetBars) { bar ->
            val start = bar * bucket
            val end = min(pcm.size, start + bucket)
            if (start >= end) 0f else {
                var peak = 0
                for (i in start until end) {
                    val v = abs(pcm[i].toInt())
                    if (v > peak) peak = v
                }
                peak / 32768f
            }
        }
        val maxVal = (raw.maxOrNull() ?: 1f).coerceAtLeast(0.05f)
        return raw.map { (it / maxVal).coerceIn(0f, 1f) }
    }

    // --- Playback (Solo + Concurrent Timeline Preview) ---
    fun playClip(filePath: String, volume: Float = 1.0f, onDone: () -> Unit = {}) {
        stopSoloPlayback()
        runCatching {
            val f = File(filePath)
            if (!f.exists()) return
            soloPlayer = MediaPlayer().apply {
                setDataSource(filePath)
                setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                setOnCompletionListener {
                    stopSoloPlayback()
                    onDone()
                }
                prepare()
                start()
            }
        }.onFailure { Log.w(TAG, "Failed to play clip $filePath", it) }
    }

    /**
     * Start a voice clip synchronized to timeline playback at [seekOffsetMs].
     */
    fun playPreviewClip(clipId: String, filePath: String, seekOffsetMs: Long = 0L, volume: Float = 1.0f) {
        stopPreviewClip(clipId)
        runCatching {
            val f = File(filePath)
            if (!f.exists()) return
            val mp = MediaPlayer().apply {
                setDataSource(filePath)
                setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                setOnCompletionListener { stopPreviewClip(clipId) }
                prepare()
                if (seekOffsetMs > 80L && seekOffsetMs < duration - 80) {
                    seekTo(seekOffsetMs.toInt())
                }
                start()
            }
            activePreviewPlayers[clipId] = mp
        }.onFailure { Log.w(TAG, "Preview clip failed for $clipId", it) }
    }

    fun setPreviewClipVolume(clipId: String, volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        activePreviewPlayers[clipId]?.let { mp ->
            runCatching { mp.setVolume(v, v) }
        }
    }

    private fun stopPreviewClip(clipId: String) {
        activePreviewPlayers.remove(clipId)?.let { mp ->
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
    }

    fun stopAllPreviewAudio() {
        val ids = activePreviewPlayers.keys.toList()
        ids.forEach { stopPreviewClip(it) }
        stopTts()
    }

    fun stopSoloPlayback() {
        soloPlayer?.let {
            runCatching { if (it.isPlaying) it.stop() }
            runCatching { it.release() }
        }
        soloPlayer = null
    }

    fun stopPlayback() {
        stopSoloPlayback()
        stopAllPreviewAudio()
    }

    fun release() {
        stopRecording()
        stopPlayback()
        runCatching { tts?.shutdown() }
        tts = null
        ttsReady = false
    }

    companion object {
        fun ampToViseme(amp: Float): VisemeShape {
            val a = abs(amp)
            return when {
                a < 0.12f -> VisemeShape.CLOSED
                a < 0.30f -> VisemeShape.SLIGHTLY_OPEN
                a < 0.55f -> VisemeShape.TALKING
                a < 0.78f -> VisemeShape.ROUNDED
                else -> VisemeShape.WIDE_OPEN
            }
        }
    }
}
