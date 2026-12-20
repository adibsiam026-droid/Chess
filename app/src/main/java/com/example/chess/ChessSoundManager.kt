package com.example.chess

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight zero-asset procedural sound synthesizer for crisp wooden chess piece clicks.
 */
object ChessSoundManager {

    private const val SAMPLE_RATE = 22_050

    suspend fun playMoveSound(
        enabled: Boolean,
        isCapture: Boolean = false,
        isCastle: Boolean = false,
        isCheck: Boolean = false,
        isGameOver: Boolean = false,
    ) {
        if (!enabled) return
        withContext(Dispatchers.Default) {
            runCatching {
                when {
                    isGameOver -> playTone(durationMs = 280, freqStart = 523.0, freqEnd = 392.0, volume = 0.28, harmonic = true)
                    isCheck -> playTone(durationMs = 150, freqStart = 660.0, freqEnd = 440.0, volume = 0.25, harmonic = true)
                    isCapture -> {
                        playWoodKnock(freq = 210.0, durationMs = 55, volume = 0.42)
                        Thread.sleep(35)
                        playWoodKnock(freq = 320.0, durationMs = 45, volume = 0.30)
                    }
                    isCastle -> {
                        playWoodKnock(freq = 250.0, durationMs = 45, volume = 0.34)
                        Thread.sleep(70)
                        playWoodKnock(freq = 290.0, durationMs = 45, volume = 0.34)
                    }
                    else -> playWoodKnock(freq = 280.0, durationMs = 48, volume = 0.32)
                }
            }
        }
    }

    private fun playWoodKnock(freq: Double, durationMs: Int, volume: Double) {
        val sampleCount = (SAMPLE_RATE * durationMs) / 1000
        val pcm = ShortArray(sampleCount)
        for (i in 0 until sampleCount) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 95.0)
            val pitchDrop = freq * (0.65 + 0.35 * exp(-t * 140.0))
            val body = sin(2.0 * PI * pitchDrop * t) + 0.45 * sin(2.0 * PI * pitchDrop * 2.15 * t)
            val sample = (body * env * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcm[i] = sample.toShort()
        }
        writePcm(pcm)
    }

    private fun playTone(
        durationMs: Int,
        freqStart: Double,
        freqEnd: Double,
        volume: Double,
        harmonic: Boolean,
    ) {
        val sampleCount = (SAMPLE_RATE * durationMs) / 1000
        val pcm = ShortArray(sampleCount)
        for (i in 0 until sampleCount) {
            val progress = i.toDouble() / sampleCount
            val t = i.toDouble() / SAMPLE_RATE
            val freq = freqStart + (freqEnd - freqStart) * progress
            val env = exp(-t * 11.0) * (1.0 - exp(-t * 320.0))
            var wave = sin(2.0 * PI * freq * t)
            if (harmonic) wave += 0.3 * sin(2.0 * PI * freq * 1.5 * t)
            val sample = (wave * env * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcm[i] = sample.toShort()
        }
        writePcm(pcm)
    }

    private fun writePcm(pcm: ShortArray) {
        val byteSize = pcm.size * 2
        val track = AudioTrack.Builder()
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
        track.write(pcm, 0, pcm.size)
        track.play()
        val sleepMs = (pcm.size * 1000L / SAMPLE_RATE) + 25L
        Thread.sleep(sleepMs)
        track.stop()
        track.release()
    }
}
