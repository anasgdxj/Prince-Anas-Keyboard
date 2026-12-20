package com.anasgdxj.princekeyboard.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow

class KeyFeedback(private val context: Context) {
    private val audioExecutor = Executors.newSingleThreadExecutor()

    private val clickSamples: ShortArray by lazy {
        val sampleRate = 22050
        val durationMs = 35
        val count = sampleRate * durationMs / 1000
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val progress = (t / 0.032).coerceIn(0.0, 1.0)
            // Exponential frequency sweep 520Hz -> 180Hz matching original Web Audio feedback
            val freq = 520.0 * (180.0 / 520.0).pow(progress)
            phase += freq / sampleRate
            val frac = phase - kotlin.math.floor(phase)
            val triangle = 1.0 - 4.0 * abs(frac - 0.5)
            val env = exp(-t * 95.0)
            val amplitude = (triangle * env * 0.28 * Short.MAX_VALUE).toInt()
            samples[i] = amplitude.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        samples
    }

    fun trigger(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        if (vibrationEnabled) {
            triggerVibration()
        }
        if (soundEnabled) {
            audioExecutor.execute {
                playClickSound()
            }
        }
    }

    private fun triggerVibration() {
        try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        VibrationEffect.createOneShot(10L, VibrationEffect.DEFAULT_AMPLITUDE),
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(10L)
                }
            }
        } catch (_: Exception) {
            // Ignore vibration permission/hardware limitations.
        }
    }

    private fun playClickSound() {
        try {
            val data = clickSamples
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(22050)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(data.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(data, 0, data.size)
            track.play()
            Thread.sleep(45L)
            track.stop()
            track.release()
        } catch (_: Exception) {
            try {
                val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK)
            } catch (_: Exception) {
                // Ignore audio limitations.
            }
        }
    }
}
