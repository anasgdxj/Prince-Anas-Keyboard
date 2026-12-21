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
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow

class KeyFeedback(private val context: Context) : AutoCloseable {
    // Keep at most one pending click: rapid typing must not play stale sounds later.
    private val audioExecutor = ThreadPoolExecutor(
        1,
        1,
        0L,
        TimeUnit.MILLISECONDS,
        ArrayBlockingQueue(1),
        ThreadPoolExecutor.DiscardOldestPolicy(),
    )
    private val closed = AtomicBoolean(false)

    private val clickSamples: ShortArray by lazy {
        val sampleRate = 22050
        val durationMs = 35
        val count = sampleRate * durationMs / 1000
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val progress = (t / 0.032).coerceIn(0.0, 1.0)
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

    internal val isClosedForTest: Boolean
        get() = closed.get()

    internal val pendingAudioEventsForTest: Int
        get() = audioExecutor.queue.size

    fun trigger(soundEnabled: Boolean, vibrationEnabled: Boolean, volume: Float = 0.4f) {
        if (closed.get()) return
        if (vibrationEnabled) triggerVibration()
        val safeVolume = if (volume.isFinite()) volume.coerceIn(0f, 1f) else 0.4f
        if (soundEnabled && safeVolume > 0f && !closed.get()) {
            try {
                audioExecutor.execute {
                    if (!closed.get()) playClickSound(safeVolume)
                }
            } catch (_: RejectedExecutionException) {
                // A close racing with a key press must not escape into the IME thread.
            }
        }
    }

    override fun close() {
        if (closed.compareAndSet(false, true)) {
            audioExecutor.shutdownNow()
        }
    }

    private fun triggerVibration() {
        if (closed.get()) return
        try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true && !closed.get()) {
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

    private fun playClickSound(volume: Float) {
        var track: AudioTrack? = null
        try {
            val data = clickSamples
            val created = AudioTrack.Builder()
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
            track = created
            check(created.state == AudioTrack.STATE_INITIALIZED) {
                "AudioTrack failed to initialize."
            }
            val written = created.write(data, 0, data.size)
            check(written >= 0) { "AudioTrack rejected click samples." }
            created.setVolume(volume.coerceIn(0f, 1f))
            created.play()
            Thread.sleep(45L)
            if (created.playState == AudioTrack.PLAYSTATE_PLAYING) {
                created.stop()
            }
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        } catch (_: Exception) {
            if (!closed.get()) {
                try {
                    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                    audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK, volume.coerceIn(0f, 1f))
                } catch (_: Exception) {
                    // Ignore audio limitations.
                }
            }
        } finally {
            try {
                track?.release()
            } catch (_: Exception) {
                // AudioTrack may already be released by the platform.
            }
        }
    }
}
