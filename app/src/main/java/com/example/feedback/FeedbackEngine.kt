package com.example.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** Low-latency haptic and synthesized click feedback engine requiring zero bundled audio assets. */
class FeedbackEngine(context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private val clickSamples: ShortArray by lazy {
        val sampleRate = 22050
        val count = (sampleRate * 0.018).toInt()
        ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 220.0)
            val tone = sin(2.0 * PI * 1450.0 * t) * 0.6 + sin(2.0 * PI * 2900.0 * t) * 0.25
            (tone * env * Short.MAX_VALUE * 0.28).toInt().toShort()
        }
    }

    fun buttonDown(vibrationEnabled: Boolean, buttonVibration: Boolean, soundEnabled: Boolean) {
        if (vibrationEnabled && buttonVibration) {
            pulse(durationMs = 14L, amplitude = 90)
        }
        if (soundEnabled) {
            playClick()
        }
    }

    fun lightTick(vibrationEnabled: Boolean, soundEnabled: Boolean) {
        if (vibrationEnabled) {
            pulse(durationMs = 8L, amplitude = 55)
        }
        if (soundEnabled) {
            playClick()
        }
    }

    private fun pulse(durationMs: Long, amplitude: Int) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        }
    }

    private fun playClick() {
        scope.launch {
            runCatching {
                val samples = clickSamples
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(22050)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                Thread.sleep(24L)
                track.stop()
                track.release()
            }
        }
    }
}
