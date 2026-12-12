package com.example.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.CombinedVibration
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Real-time procedural audio engine and haptics for Soulslike combat.
 * Generates custom synthesized waveforms for all combat actions, impacts,
 * parries, spells, and ambient dungeon drone.
 */
class GameAudioEngine(private val context: Context) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val sampleRate = 22050
    var isSoundEnabled: Boolean = true
    var isHapticsEnabled: Boolean = true

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private fun playPcm(buffer: ShortArray) {
        if (!isSoundEnabled) return
        scope.launch {
            try {
                val minBufferSize = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val trackSize = maxOf(minBufferSize, buffer.size * 2)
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
                    .setBufferSizeInBytes(trackSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(buffer, 0, buffer.size)
                track.play()
                val durationMs = (buffer.size * 1000L) / sampleRate
                delay(durationMs + 50)
                track.release()
            } catch (_: Exception) {}
        }
    }

    private fun vibrate(durationMs: Long, amplitude: Int = VibrationEffect.DEFAULT_AMPLITUDE) {
        if (!isHapticsEnabled || vibrator == null || !vibrator.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val safeAmp = amplitude.coerceIn(1, 255)
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, safeAmp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (_: Exception) {}
    }

    // --- Sound Effects ---

    fun playLightAttack() {
        vibrate(25, 80)
        val length = (sampleRate * 0.14).toInt()
        val buffer = ShortArray(length)
        for (i in 0 until length) {
            val t = i.toFloat() / length
            val freq = 420.0 - 260.0 * t
            val tone = sin(2.0 * PI * freq * i / sampleRate)
            val noise = (Random.nextFloat() * 2f - 1f) * 0.45f
            val env = (1.0 - t) * (1.0 - exp(-t * 20.0))
            val sample = ((tone * 0.55f + noise) * env * 24000).toInt().coerceIn(-32767, 32767)
            buffer[i] = sample.toShort()
        }
        playPcm(buffer)
    }

    fun playHeavyAttack() {
        vibrate(50, 160)
        val length = (sampleRate * 0.28).toInt()
        val buffer = ShortArray(length)
        for (i in 0 until length) {
            val t = i.toFloat() / length
            val freq = 220.0 - 140.0 * t
            val tone = sin(2.0 * PI * freq * i / sampleRate)
            val noise = (Random.nextFloat() * 2f - 1f) * 0.6f
            val env = (1.0 - t * t) * (1.0 - exp(-t * 15.0))
            val sample = ((tone * 0.5f + noise * 0.5f) * env * 28000).toInt().coerceIn(-32767, 32767)
            buffer[i] = sample.toShort()
        }
        playPcm(buffer)
    }

    fun playHitImpact() {
        vibrate(60, 220)
        val length = (sampleRate * 0.22).toInt()
        val buffer = ShortArray(length)
        for (i in 0 until length) {
            val t = i.toFloat() / length
            val bass = sin(2.0 * PI * (90.0 - 45.0 * t) * i / sampleRate)
            val crunch = (Random.nextFloat() * 2f - 1f) * exp(-t * 12.0)
            val env = exp(-t * 8.0)
            val sample = ((bass * 0.7 + crunch * 0.8) * env * 30000).toInt().coerceIn(-32767, 32767)
            buffer[i] = sample.toShort()
        }
        playPcm(buffer)
    }

    fun playBlock() {
        vibrate(40, 140)
        val length = (sampleRate * 0.25).toInt()
        val buffer = ShortArray(length)
        for (i in 0 until length) {
            val t = i.toFloat() / length
            val metal = sin(2.0 * PI * 650.0 * i / sampleRate) * 0.6 +
                        sin(2.0 * PI * 1300.0 * i / sampleRate) * 0.4
            val env = exp(-t * 16.0)
            val sample = (metal * env * 26000).toInt().coerceIn(-32767, 32767)
            buffer[i] = sample.toShort()
        }
        playPcm(buffer)
    }

    fun playParrySuccess() {
        vibrate(100, 255)
        val length = (sampleRate * 0.55).toInt()
        val buffer = ShortArray(length)
        for (i in 0 until length) {
            val t = i.toFloat() / length
            val ring1 = sin(2.0 * PI * 980.0 * i / sampleRate)
            val ring2 = sin(2.0 * PI * 1960.0 * i / sampleRate) * 0.5
            val ring3 = sin(2.0 * PI * 2940.0 * i / sampleRate) * 0.25
            val env = exp(-t * 5.0)
            val sample = ((ring1 + ring2 + ring3) * env * 22000).toInt().coerceIn(-32767, 32767)
            buffer[i] = sample.toShort()
        }
        playPcm(buffer)
    }

    fun playDodge() {
        vibrate(15, 60)
        val length = (sampleRate * 0.16).toInt()
        val buffer = ShortArray(length)
        for (i in 0 until length) {
            val t = i.toFloat() / length
            val noise = (Random.nextFloat() * 2f - 1f)
            val env = sin(PI * t)
            val sample = (noise * env * 14000).toInt().coerceIn(-32767, 32767)
            buffer[i] = sample.toShort()
        }
        playPcm(buffer)
    }

    fun playFlaskDrink() {
        val length = (sampleRate * 0.45).toInt()
        val buffer = ShortArray(length)
        for (i in 0 until length) {
            val t = i.toFloat() / length
            val sparkle = sin(2.0 * PI * (520.0 + 340.0 * sin(t * 18.0)) * i / sampleRate)
            val env = exp(-t * 3.5)
            val sample = (sparkle * env * 20000).toInt().coerceIn(-32767, 32767)
            buffer[i] = sample.toShort()
        }
        playPcm(buffer)
    }

    fun playBonfireLit() {
        vibrate(120, 200)
        val length = (sampleRate * 0.8).toInt()
        val buffer = ShortArray(length)
        for (i in 0 until length) {
            val t = i.toFloat() / length
            val c1 = sin(2.0 * PI * 220.0 * i / sampleRate) * 0.4
            val c2 = sin(2.0 * PI * 277.18 * i / sampleRate) * 0.3
            val c3 = sin(2.0 * PI * 329.63 * i / sampleRate) * 0.3
            val crackle = (Random.nextFloat() * 2f - 1f) * 0.2f
            val env = (1.0 - exp(-t * 10.0)) * exp(-t * 2.5)
            val sample = ((c1 + c2 + c3 + crackle) * env * 24000).toInt().coerceIn(-32767, 32767)
            buffer[i] = sample.toShort()
        }
        playPcm(buffer)
    }

    fun playBossRoar() {
        vibrate(200, 255)
        val length = (sampleRate * 0.9).toInt()
        val buffer = ShortArray(length)
        for (i in 0 until length) {
            val t = i.toFloat() / length
            val bass = sin(2.0 * PI * (65.0 + 25.0 * sin(t * 12.0)) * i / sampleRate)
            val growl = (Random.nextFloat() * 2f - 1f) * 0.7f
            val env = sin(PI * t.coerceIn(0f, 1f))
            val sample = ((bass * 0.6 + growl * 0.5) * env * 30000).toInt().coerceIn(-32767, 32767)
            buffer[i] = sample.toShort()
        }
        playPcm(buffer)
    }

    fun playVictory() {
        val length = (sampleRate * 1.4).toInt()
        val buffer = ShortArray(length)
        for (i in 0 until length) {
            val t = i.toFloat() / length
            val chord = sin(2.0 * PI * 196.0 * i / sampleRate) * 0.3 +
                        sin(2.0 * PI * 246.94 * i / sampleRate) * 0.25 +
                        sin(2.0 * PI * 293.66 * i / sampleRate) * 0.25 +
                        sin(2.0 * PI * 392.0 * i / sampleRate) * 0.2
            val env = (1.0 - exp(-t * 6.0)) * exp(-t * 1.5)
            val sample = (chord * env * 26000).toInt().coerceIn(-32767, 32767)
            buffer[i] = sample.toShort()
        }
        playPcm(buffer)
    }

    fun playDeath() {
        vibrate(180, 200)
        val length = (sampleRate * 1.2).toInt()
        val buffer = ShortArray(length)
        for (i in 0 until length) {
            val t = i.toFloat() / length
            val pitch = 140.0 - 70.0 * t
            val tone = sin(2.0 * PI * pitch * i / sampleRate)
            val env = exp(-t * 2.2)
            val sample = (tone * env * 24000).toInt().coerceIn(-32767, 32767)
            buffer[i] = sample.toShort()
        }
        playPcm(buffer)
    }

    fun playLevelUp() {
        val length = (sampleRate * 0.75).toInt()
        val buffer = ShortArray(length)
        for (i in 0 until length) {
            val t = i.toFloat() / length
            val note = when {
                t < 0.2f -> 329.63 // E4
                t < 0.4f -> 392.00 // G4
                t < 0.6f -> 493.88 // B4
                else -> 587.33     // D5
            }
            val tone = sin(2.0 * PI * note * i / sampleRate)
            val env = exp(-((i % (sampleRate * 0.2).toInt()) / (sampleRate * 0.2f)) * 3.0)
            val sample = (tone * env * 22000).toInt().coerceIn(-32767, 32767)
            buffer[i] = sample.toShort()
        }
        playPcm(buffer)
    }
}
