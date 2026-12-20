package com.example.msa7.audio

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.util.Log
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.min

private const val TAG = "AudioMixerEngine"

/**
 * Pure local PCM Audio Decoder, Resampler, Mixer, and WAV writer.
 * Enables genuine voice + TTS audio tracks inside exported H.264/AAC MP4 videos
 * without any external dependencies or cloud services.
 */
object AudioMixerEngine {

    const val TARGET_SAMPLE_RATE = 44100

    data class MixTrackItem(
        val filePath: String,
        val startMs: Long,
        val volume: Float = 1.0f,
        val isMusicDuckable: Boolean = false
    )

    /**
     * Mixes any list of audio files (recorded M4A, imported MP3/WAV/OGG, synthesized TTS WAV, procedural SFX/music)
     * into one clean 16-bit mono PCM buffer at [sampleRate] of exact duration [totalDurationMs].
     * When [duckWindows] are provided, items marked [MixTrackItem.isMusicDuckable] smoothly duck to 26% gain
     * with a 180ms fade ramp during dialogue/voice activity.
     */
    fun mixTracks(
        items: List<MixTrackItem>,
        totalDurationMs: Long,
        sampleRate: Int = TARGET_SAMPLE_RATE,
        duckWindows: List<Pair<Long, Long>> = emptyList()
    ): ShortArray {
        val totalSamples = ((totalDurationMs.coerceAtLeast(1000L) * sampleRate) / 1000L).toInt()
        val acc = IntArray(totalSamples)

        // Precompute smoothed ducking envelope only when needed
        val hasDuckable = duckWindows.isNotEmpty() && items.any { it.isMusicDuckable }
        val duckGainEnv: FloatArray? = if (hasDuckable) {
            val env = FloatArray(totalSamples) { 1.0f }
            val rawActive = BooleanArray(totalSamples)
            duckWindows.forEach { (sMs, eMs) ->
                val sIdx = ((sMs.coerceAtLeast(0L) * sampleRate) / 1000L).toInt().coerceIn(0, totalSamples - 1)
                val eIdx = ((eMs.coerceAtLeast(sMs) * sampleRate) / 1000L).toInt().coerceIn(sIdx, totalSamples)
                for (i in sIdx until eIdx) rawActive[i] = true
            }
            val duckTarget = 0.26f
            val rampSamples = ((180L * sampleRate) / 1000L).coerceAtLeast(1)
            val step = (1.0f - duckTarget) / rampSamples.toFloat()
            var g = 1.0f
            for (i in 0 until totalSamples) {
                val target = if (rawActive[i]) duckTarget else 1.0f
                g = when {
                    g > target -> (g - step).coerceAtLeast(target)
                    g < target -> (g + step).coerceAtMost(target)
                    else -> target
                }
                env[i] = g
            }
            env
        } else null

        items.forEach { item ->
            val pcm = runCatching { decodeToMonoPcm16(item.filePath, sampleRate) }
                .onFailure { Log.w(TAG, "Decode failed for ${item.filePath}", it) }
                .getOrNull() ?: return@forEach

            val offset = ((item.startMs.coerceAtLeast(0L) * sampleRate) / 1000L).toInt()
            val gain = item.volume.coerceIn(0f, 1.5f)
            val maxWrite = min(totalSamples, offset + pcm.size)
            val useDuck = item.isMusicDuckable && duckGainEnv != null
            for (i in offset until maxWrite) {
                val src = i - offset
                val finalGain = if (useDuck) gain * duckGainEnv!![i] else gain
                acc[i] += (pcm[src] * finalGain).toInt()
            }
        }

        // Soft clamp limiter to prevent harsh clipping when voices overlap
        return ShortArray(totalSamples) { i ->
            acc[i].coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /**
     * Decodes WAV directly in pure Kotlin or any compressed format (M4A/MP3/OGG/AAC)
     * via Android MediaExtractor + MediaCodec, downmixing to mono and resampling cleanly.
     */
    fun decodeToMonoPcm16(filePath: String, targetSampleRate: Int = TARGET_SAMPLE_RATE): ShortArray {
        val file = File(filePath)
        if (!file.exists() || file.length() < 16L) return ShortArray(0)

        if (isWavFile(file)) {
            val wav = readWavMonoPcm16(file)
            if (wav.first.isNotEmpty()) {
                return resampleLinear(wav.first, wav.second, targetSampleRate)
            }
        }

        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(filePath)
            var audioTrack = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    format = f
                    break
                }
            }
            if (audioTrack < 0 || format == null) return ShortArray(0)

            extractor.selectTrack(audioTrack)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return ShortArray(0)
            var srcRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) format.getInteger(MediaFormat.KEY_SAMPLE_RATE) else targetSampleRate
            var srcChannels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 1

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val outSamples = ArrayList<Short>(srcRate * 4)
            val info = MediaCodec.BufferInfo()
            var inputEos = false
            var outputEos = false

            while (!outputEos) {
                if (!inputEos) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx) ?: continue
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputEos = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val of = codec.outputFormat
                        if (of.containsKey(MediaFormat.KEY_SAMPLE_RATE)) srcRate = of.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        if (of.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) srcChannels = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            outBuf.order(ByteOrder.LITTLE_ENDIAN)
                            val shortBuf = outBuf.asShortBuffer()
                            val count = shortBuf.remaining()
                            val ch = srcChannels.coerceAtLeast(1)
                            var i = 0
                            while (i + ch - 1 < count) {
                                var sum = 0
                                for (c in 0 until ch) sum += shortBuf.get(i + c).toInt()
                                outSamples.add((sum / ch).toShort())
                                i += ch
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputEos = true
                        }
                    }
                }
            }
            val mono = ShortArray(outSamples.size) { outSamples[it] }
            return resampleLinear(mono, srcRate, targetSampleRate)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun isWavFile(file: File): Boolean = runCatching {
        FileInputStream(file).use { inp ->
            val hdr = ByteArray(12)
            if (inp.read(hdr) < 12) return false
            String(hdr, 0, 4) == "RIFF" && String(hdr, 8, 4) == "WAVE"
        }
    }.getOrDefault(false)

    private fun readWavMonoPcm16(file: File): Pair<ShortArray, Int> = runCatching {
        val bytes = file.readBytes()
        if (bytes.size < 44) return ShortArray(0) to TARGET_SAMPLE_RATE
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        var pos = 12
        var channels = 1
        var sampleRate = 22050
        var bitsPerSample = 16
        var dataStart = -1
        var dataSize = 0

        while (pos + 8 <= bytes.size) {
            val chunkId = String(bytes, pos, 4)
            val chunkSize = buf.getInt(pos + 4)
            pos += 8
            if (chunkId == "fmt " && pos + 16 <= bytes.size) {
                channels = buf.getShort(pos + 2).toInt().coerceAtLeast(1)
                sampleRate = buf.getInt(pos + 4).coerceAtLeast(8000)
                bitsPerSample = buf.getShort(pos + 14).toInt()
            } else if (chunkId == "data") {
                dataStart = pos
                dataSize = min(chunkSize.coerceAtLeast(0), bytes.size - pos)
                break
            }
            pos += chunkSize + (chunkSize and 1)
        }
        if (dataStart < 0 || dataSize <= 0 || bitsPerSample != 16) {
            return ShortArray(0) to sampleRate
        }
        val totalShorts = dataSize / 2
        val frames = totalShorts / channels
        val mono = ShortArray(frames)
        for (f in 0 until frames) {
            var sum = 0
            for (c in 0 until channels) {
                val byteIdx = dataStart + (f * channels + c) * 2
                sum += buf.getShort(byteIdx).toInt()
            }
            mono[f] = (sum / channels).toShort()
        }
        mono to sampleRate
    }.getOrDefault(ShortArray(0) to TARGET_SAMPLE_RATE)

    private fun resampleLinear(input: ShortArray, srcRate: Int, dstRate: Int): ShortArray {
        if (input.isEmpty() || srcRate == dstRate || srcRate <= 0 || dstRate <= 0) return input
        val ratio = srcRate.toDouble() / dstRate.toDouble()
        val outLen = (input.size / ratio).toInt().coerceAtLeast(1)
        return ShortArray(outLen) { i ->
            val srcPos = i * ratio
            val idx0 = srcPos.toInt().coerceIn(0, input.lastIndex)
            val idx1 = (idx0 + 1).coerceIn(0, input.lastIndex)
            val frac = (srcPos - idx0).toFloat()
            (input[idx0] * (1f - frac) + input[idx1] * frac).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /**
     * Save mixed mono PCM16 buffer as a playable standard WAV file.
     */
    fun writeWavFile(outFile: File, pcm: ShortArray, sampleRate: Int = TARGET_SAMPLE_RATE) {
        val byteDataLen = pcm.size * 2
        val totalDataLen = byteDataLen + 36
        FileOutputStream(outFile).use { fos ->
            val hdr = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray())
                putInt(totalDataLen)
                put("WAVE".toByteArray())
                put("fmt ".toByteArray())
                putInt(16) // PCM chunk size
                putShort(1) // PCM format
                putShort(1) // Mono
                putInt(sampleRate)
                putInt(sampleRate * 2) // byte rate
                putShort(2) // block align
                putShort(16) // bits per sample
                put("data".toByteArray())
                putInt(byteDataLen)
            }
            fos.write(hdr.array())
            val outBuf = ByteBuffer.allocate(byteDataLen).order(ByteOrder.LITTLE_ENDIAN)
            for (s in pcm) outBuf.putShort(s)
            fos.write(outBuf.array())
        }
    }
}
