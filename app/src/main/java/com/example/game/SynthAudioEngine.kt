package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SynthAudioEngine {
    @Volatile
    var isMuted: Boolean = false

    private val executor = Executors.newSingleThreadExecutor()

    fun playTurn() {
        if (isMuted) return
        playToneAsync(
            durationMs = 28,
            startFreq = 260.0,
            endFreq = 380.0,
            volume = 0.14,
            waveform = Waveform.SINE,
        )
    }

    fun playEat() {
        if (isMuted) return
        playToneAsync(
            durationMs = 110,
            startFreq = 523.25,
            endFreq = 880.0,
            volume = 0.28,
            waveform = Waveform.TRIANGLE,
        )
    }

    fun playBonus() {
        if (isMuted) return
        executor.execute {
            if (isMuted) return@execute
            val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
            val pcm = synthesizeArpeggio(notes, noteDurationMs = 55, volume = 0.30)
            playPcmBuffer(pcm)
        }
    }

    fun playCrash() {
        if (isMuted) return
        playToneAsync(
            durationMs = 300,
            startFreq = 220.0,
            endFreq = 52.0,
            volume = 0.32,
            waveform = Waveform.SAW,
        )
    }

    fun playUiClick() {
        if (isMuted) return
        playToneAsync(
            durationMs = 22,
            startFreq = 440.0,
            endFreq = 480.0,
            volume = 0.12,
            waveform = Waveform.SINE,
        )
    }

    fun release() {
        executor.shutdownNow()
    }

    private enum class Waveform {
        SINE,
        TRIANGLE,
        SAW,
    }

    private fun playToneAsync(
        durationMs: Int,
        startFreq: Double,
        endFreq: Double,
        volume: Double,
        waveform: Waveform,
    ) {
        executor.execute {
            if (isMuted) return@execute
            val pcm = synthesizeSweep(durationMs, startFreq, endFreq, volume, waveform)
            playPcmBuffer(pcm)
        }
    }

    private fun synthesizeSweep(
        durationMs: Int,
        startFreq: Double,
        endFreq: Double,
        volume: Double,
        waveform: Waveform,
    ): ShortArray {
        val sampleRate = SAMPLE_RATE
        val sampleCount = (sampleRate * durationMs) / 1000
        val buffer = ShortArray(sampleCount)
        var phase = 0.0

        for (i in 0 until sampleCount) {
            val t = i.toDouble() / sampleCount
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / sampleRate
            val raw = when (waveform) {
                Waveform.SINE -> sin(phase)
                Waveform.TRIANGLE -> {
                    val norm = (phase / (2.0 * PI)) % 1.0
                    4.0 * kotlin.math.abs(norm - 0.5) - 1.0
                }
                Waveform.SAW -> {
                    val norm = (phase / (2.0 * PI)) % 1.0
                    2.0 * norm - 1.0
                }
            }
            val attack = (i / (sampleRate * 0.005)).coerceAtMost(1.0)
            val decay = exp(-4.0 * t)
            val sample = (raw * attack * decay * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buffer[i] = sample.toShort()
        }
        return buffer
    }

    private fun synthesizeArpeggio(
        notes: DoubleArray,
        noteDurationMs: Int,
        volume: Double,
    ): ShortArray {
        val samplesPerNote = (SAMPLE_RATE * noteDurationMs) / 1000
        val totalSamples = samplesPerNote * notes.size
        val buffer = ShortArray(totalSamples)
        var phase = 0.0

        for (noteIndex in notes.indices) {
            val freq = notes[noteIndex]
            val offset = noteIndex * samplesPerNote
            for (i in 0 until samplesPerNote) {
                val t = i.toDouble() / samplesPerNote
                phase += 2.0 * PI * freq / SAMPLE_RATE
                val raw = 0.7 * sin(phase) + 0.3 * sin(phase * 2.0)
                val attack = (i / (SAMPLE_RATE * 0.004)).coerceAtMost(1.0)
                val decay = exp(-3.2 * t)
                val sample = (raw * attack * decay * volume * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[offset + i] = sample.toShort()
            }
        }
        return buffer
    }

    private fun playPcmBuffer(pcm: ShortArray) {
        if (pcm.isEmpty()) return
        val byteSize = pcm.size * 2
        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(byteSize)
                .build()
        } catch (_: Throwable) {
            null
        } ?: return

        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            val sleepMs = (pcm.size * 1000L / SAMPLE_RATE) + 25L
            Thread.sleep(sleepMs)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        } catch (_: Throwable) {
        } finally {
            try {
                track.stop()
            } catch (_: Throwable) {
            }
            track.release()
        }
    }

    private companion object {
        const val SAMPLE_RATE = 22050
    }
}
