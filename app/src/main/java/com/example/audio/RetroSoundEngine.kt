package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class SoundEffect {
    JUMP,
    DEATH,
    TRAP_SPRING,
    COIN,
    BOUNCE,
    PORTAL,
    GRAVITY,
    DOOR_WIN,
    DOOR_TROLL,
}

/**
 * Lightweight 8-bit PCM synthesizer using static AudioTrack buffers so sound effects
 * play instantaneously with zero external media assets.
 */
class RetroSoundEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val buffers: Map<SoundEffect, ShortArray> by lazy { buildBuffers() }

    @Volatile
    var enabled: Boolean = true

    fun play(effect: SoundEffect) {
        if (!enabled) return
        scope.launch {
            playBuffer(buffers[effect] ?: return@launch)
        }
    }

    private fun playBuffer(pcm: ShortArray) {
        var track: AudioTrack? = null
        try {
            val byteSize = pcm.size * 2
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(byteSize)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((pcm.size * 1000L) / sampleRate + 25L)
        } catch (e: Throwable) {
            Log.d("RetroSoundEngine", "Audio playback skipped: ${e.message}")
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun buildBuffers(): Map<SoundEffect, ShortArray> = mapOf(
        SoundEffect.JUMP to synthSweep(durationMs = 110, startHz = 280f, endHz = 620f, square = true, volume = 0.25f),
        SoundEffect.DEATH to synthCrash(durationMs = 220, volume = 0.35f),
        SoundEffect.TRAP_SPRING to synthSweep(durationMs = 95, startHz = 180f, endHz = 420f, square = true, volume = 0.22f),
        SoundEffect.COIN to synthSweep(durationMs = 120, startHz = 880f, endHz = 1320f, square = false, volume = 0.25f),
        SoundEffect.BOUNCE to synthSweep(durationMs = 170, startHz = 220f, endHz = 920f, square = true, volume = 0.28f),
        SoundEffect.PORTAL to synthSweep(durationMs = 160, startHz = 980f, endHz = 340f, square = false, volume = 0.25f),
        SoundEffect.GRAVITY to synthSweep(durationMs = 150, startHz = 320f, endHz = 760f, square = false, volume = 0.22f),
        SoundEffect.DOOR_WIN to synthArpeggio(listOf(523.25f, 659.25f, 783.99f, 1046.5f), stepMs = 70, volume = 0.26f),
        SoundEffect.DOOR_TROLL to synthArpeggio(listOf(392.0f, 349.23f, 261.63f), stepMs = 80, volume = 0.24f),
    )

    private fun synthSweep(
        durationMs: Int,
        startHz: Float,
        endHz: Float,
        square: Boolean,
        volume: Float,
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val raw = if (square) {
                if (sin(phase) >= 0.0) 1.0 else -1.0
            } else {
                sin(phase)
            }
            val env = 1.0f - t
            out[i] = (raw * env * volume * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthCrash(durationMs: Int, volume: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        val rng = Random(42)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = 160f - 105f * t
            phase += 2.0 * PI * freq / sampleRate
            val tone = if (sin(phase) >= 0.0) 0.5 else -0.5
            val noise = rng.nextDouble(-0.5, 0.5)
            val env = (1.0f - t) * (1.0f - t)
            out[i] = ((tone + noise) * env * volume * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthArpeggio(notes: List<Float>, stepMs: Int, volume: Float): ShortArray {
        val stepSamples = (sampleRate * stepMs) / 1000
        val out = ShortArray(stepSamples * notes.size)
        var phase = 0.0
        notes.forEachIndexed { idx, freq ->
            val offset = idx * stepSamples
            for (i in 0 until stepSamples) {
                val t = i.toFloat() / stepSamples
                phase += 2.0 * PI * freq / sampleRate
                val raw = if (sin(phase) >= 0.0) 1.0 else -1.0
                val env = (1.0f - 0.5f * t)
                out[offset + i] = (raw * env * volume * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return out
    }
}
