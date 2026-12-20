package com.example.msa7.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import com.example.msa7.core.AudioClip
import com.example.msa7.core.VisemeShape
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.abs

/**
 * Handles real microphone voice recording, playback, live amplitude waveform sampling,
 * and waveform-to-viseme lip synchronization generation.
 */
class AudioStudioEngine(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var currentFile: File? = null
    private var startTimeMs: Long = 0L
    private val waveformSamples = mutableListOf<Float>()

    val isRecording: Boolean get() = recorder != null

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

    fun playClip(filePath: String, onDone: () -> Unit = {}) {
        stopPlayback()
        runCatching {
            player = MediaPlayer().apply {
                setDataSource(filePath)
                setOnCompletionListener {
                    stopPlayback()
                    onDone()
                }
                prepare()
                start()
            }
        }
    }

    fun stopPlayback() {
        player?.let {
            runCatching { if (it.isPlaying) it.stop() }
            runCatching { it.release() }
        }
        player = null
    }

    fun release() {
        stopRecording()
        stopPlayback()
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
