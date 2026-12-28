package com.denberg28.weld.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.denberg28.weld.model.LiveArcTelemetry
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

// Audio — Real-time procedural MIG welding arc sound synthesizer
// Edit sampleRateHz, humHz, or crackle rates here to tune the "frying bacon" audio signature.
class ArcSoundEngine {

    private val sampleRateHz = 22050
    private val running = AtomicBoolean(false)
    @Volatile private var enabled: Boolean = true
    @Volatile private var arcActive: Boolean = false
    @Volatile private var arcStability: Float = 1f
    @Volatile private var voltageMismatch: Float = 0f
    @Volatile private var gasStarved: Boolean = false

    private var workerThread: Thread? = null

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
    }

    fun updateTelemetry(telemetry: LiveArcTelemetry) {
        arcActive = telemetry.isArcActive
        arcStability = telemetry.arcStability
        voltageMismatch = telemetry.voltageMismatch
        gasStarved = telemetry.gasStarved
    }

    fun start() {
        if (!running.compareAndSet(false, true)) return
        workerThread = Thread({ runAudioLoop() }, "WeldArcAudio").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running.set(false)
        arcActive = false
        workerThread?.interrupt()
        workerThread = null
    }

    private fun runAudioLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRateHz,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(1024)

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
                        .setSampleRate(sampleRateHz)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            running.set(false)
            return
        }

        val chunkSamples = 512
        val pcm = ShortArray(chunkSamples)
        var phaseHum = 0.0
        var envelope = 0f
        var popDecay = 0f
        var samplesUntilPop = 0
        val rng = Random(42)

        try {
            track.play()
            while (running.get() && !Thread.currentThread().isInterrupted) {
                val targetEnv = if (enabled && arcActive) 1.0f else 0.0f
                val stability = arcStability
                val mismatch = voltageMismatch
                val lowGas = gasStarved

                // Short-circuit pop cadence: crisp 85–110 Hz in sweet spot, slow 22 Hz when stubbing cold.
                val meanPopIntervalSamples = when {
                    mismatch < -1.5f -> (sampleRateHz / 24f).toInt()
                    lowGas || mismatch > 1.8f -> (sampleRateHz / 48f).toInt()
                    else -> (sampleRateHz / (88f + stability * 22f)).toInt()
                }.coerceAtLeast(120)

                for (i in 0 until chunkSamples) {
                    envelope += (targetEnv - envelope) * 0.015f
                    if (envelope < 0.002f) {
                        pcm[i] = 0
                        continue
                    }

                    // 120 Hz transformer hum
                    phaseHum += (2.0 * PI * 120.0) / sampleRateHz
                    if (phaseHum > 2.0 * PI) phaseHum -= 2.0 * PI
                    val hum = sin(phaseHum).toFloat() * 0.12f

                    // Broadband arc plasma hiss
                    val hissGain = if (lowGas || mismatch > 1.6f) 0.34f else 0.22f
                    val hiss = (rng.nextFloat() * 2f - 1f) * hissGain

                    // Short-circuit "frying bacon" crackle impulse
                    samplesUntilPop--
                    if (samplesUntilPop <= 0) {
                        val jitter = if (stability > 0.7f) 0.35f else 0.75f
                        val scale = (1f - jitter * 0.5f) + rng.nextFloat() * jitter
                        samplesUntilPop = (meanPopIntervalSamples * scale).toInt().coerceAtLeast(80)
                        popDecay = if (lowGas) 0.95f else (0.55f + (1f - stability) * 0.35f)
                    }
                    val crackle = (rng.nextFloat() * 2f - 1f) * popDecay * 0.65f
                    popDecay *= if (mismatch < -1.5f) 0.985f else 0.945f

                    val mixed = ((hum + hiss + crackle) * envelope * 0.68f).coerceIn(-0.98f, 0.98f)
                    pcm[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
                }
                track.write(pcm, 0, chunkSamples)
            }
        } catch (_: Throwable) {
            // Audio hardware interrupted or detached; exit cleanly.
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Ignore cleanup failure on detached audio track.
            }
        }
    }
}

// Haptics — Subtle tactile feedback for arc strike and spatter events
class HapticArcFeedback(context: Context) {

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Throwable) {
        null
    }

    private var lastPulseMs: Long = 0L

    fun onArcStrike(enabled: Boolean) {
        if (!enabled) return
        vibrateOnce(durationMs = 24L, amplitude = 110)
    }

    fun onSpatterOrInstability(enabled: Boolean, stability: Float, nowMs: Long) {
        if (!enabled || stability > 0.65f) return
        if (nowMs - lastPulseMs < 140L) return
        lastPulseMs = nowMs
        val amp = (60 + (1f - stability) * 140f).toInt().coerceIn(40, 200)
        vibrateOnce(durationMs = 14L, amplitude = amp)
    }

    fun onWeldPassed(enabled: Boolean) {
        if (!enabled) return
        vibrateOnce(durationMs = 42L, amplitude = 150)
    }

    private fun vibrateOnce(durationMs: Long, amplitude: Int) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        } catch (_: Throwable) {
            // Non-fatal: device may block haptics in Do Not Disturb or emulator mode.
        }
    }
}
