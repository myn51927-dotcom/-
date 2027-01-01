package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural audio synthesizer generating realistic pigeon coos, wing flaps,
 * coin chimes, egg hatch chirps, capture tones, and fanfare with zero external files.
 */
class SoundManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050
    @Volatile
    var enabled: Boolean = true

    fun playPigeonCoo() {
        if (!enabled) return
        playSamples {
            val dur = 0.55
            val n = (sampleRate * dur).toInt()
            ShortArray(n) { i ->
                val t = i.toDouble() / sampleRate
                // Soft warbling pigeon "coo-roo-oo" envelope
                val env1 = exp(-((t - 0.14) * 14.0).let { it * it })
                val env2 = exp(-((t - 0.36) * 9.0).let { it * it })
                val vibrato = 1.0 + 0.03 * sin(2 * PI * 18.0 * t)
                val freq = (320.0 - t * 65.0) * vibrato
                val wave = sin(2 * PI * freq * t) + 0.25 * sin(4 * PI * freq * t)
                ((wave * (env1 * 0.65 + env2 * 0.85)) * 6500).toInt().toShort()
            }
        }
    }

    fun playWingFlap() {
        if (!enabled) return
        playSamples {
            val dur = 0.26
            val n = (sampleRate * dur).toInt()
            val rng = Random.Default
            ShortArray(n) { i ->
                val t = i.toDouble() / sampleRate
                val pulse = sin(PI * (t / dur)).let { it * it }
                val flutter = (0.5 + 0.5 * sin(2 * PI * 14.0 * t))
                val noise = (rng.nextDouble() * 2.0 - 1.0)
                ((noise * pulse * flutter) * 4200).toInt().toShort()
            }
        }
    }

    fun playCoin() {
        if (!enabled) return
        playSamples {
            val dur = 0.28
            val n = (sampleRate * dur).toInt()
            ShortArray(n) { i ->
                val t = i.toDouble() / sampleRate
                val env = exp(-t * 9.0)
                val f = if (t < 0.09) 988.0 else 1318.5
                ((sin(2 * PI * f * t) + 0.2 * sin(4 * PI * f * t)) * env * 5800).toInt().toShort()
            }
        }
    }

    fun playHatchChirp() {
        if (!enabled) return
        playSamples {
            val dur = 0.36
            val n = (sampleRate * dur).toInt()
            ShortArray(n) { i ->
                val t = i.toDouble() / sampleRate
                val b1 = exp(-((t - 0.08) * 26.0).let { it * it })
                val b2 = exp(-((t - 0.23) * 22.0).let { it * it })
                val f = 1480.0 + sin(2 * PI * 9.0 * t) * 280.0
                (sin(2 * PI * f * t) * (b1 + b2) * 5200).toInt().toShort()
            }
        }
    }

    fun playSuccessFanfare() {
        if (!enabled) return
        playSamples {
            val notes = listOf(523.25, 659.25, 783.99, 1046.5)
            val noteLen = (sampleRate * 0.12).toInt()
            val total = noteLen * notes.size + (sampleRate * 0.25).toInt()
            ShortArray(total) { i ->
                val idx = (i / noteLen).coerceAtMost(notes.lastIndex)
                val localT = (i - idx * noteLen).toDouble() / sampleRate
                val f = notes[idx]
                val env = exp(-localT * 5.2)
                (sin(2 * PI * f * localT) * env * 6000).toInt().toShort()
            }
        }
    }

    fun playTap() {
        if (!enabled) return
        playSamples {
            val dur = 0.055
            val n = (sampleRate * dur).toInt()
            ShortArray(n) { i ->
                val t = i.toDouble() / sampleRate
                val env = exp(-t * 42.0)
                (sin(2 * PI * 520.0 * t) * env * 3200).toInt().toShort()
            }
        }
    }

    private fun playSamples(builder: () -> ShortArray) {
        scope.launch {
            runCatching {
                val pcm = builder()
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
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val waitMs = ((pcm.size.toDouble() / sampleRate) * 1000).toLong() + 80L
                kotlinx.coroutines.delay(waitMs)
                track.release()
            }
        }
    }
}
