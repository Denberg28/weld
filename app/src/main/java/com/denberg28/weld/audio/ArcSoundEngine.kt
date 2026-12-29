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
import com.denberg28.weld.model.WeldProcess
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

// Audio — Real-time procedural SMAW (Stick) & MIG welding arc sound synthesizer
// Uses native 44.1 kHz USAGE_MEDIA stream so weld audio plays clearly even when ringer is silent.
class ArcSoundEngine {

    private val sampleRateHz = 44100
    private val activeToken = AtomicInteger(0)

    @Volatile private var enabled: Boolean = true
    @Volatile private var arcActive: Boolean = false
    @Volatile private var process: WeldProcess = WeldProcess.MIG
    @Volatile private var arcStability: Float = 1f
    @Volatile private var voltageMismatch: Float = 0f
    @Volatile private var arcTooLong: Boolean = false
    @Volatile private var strikeTrigger: Boolean = false

    private var workerThread: Thread? = null

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
    }

    fun updateTelemetry(telemetry: LiveArcTelemetry) {
        val wasActive = arcActive
        arcActive = telemetry.isArcActive
        process = telemetry.process
        arcStability = telemetry.arcStability
        voltageMismatch = telemetry.voltageMismatch
        arcTooLong = telemetry.arcTooLong
        if (!wasActive && telemetry.isArcActive) {
            strikeTrigger = true
        }
        if (enabled && telemetry.isArcActive) {
            ensureStarted()
        }
    }

    @Synchronized
    fun start() {
        ensureStarted()
    }

    @Synchronized
    private fun ensureStarted() {
        val current = workerThread
        if (current != null && current.isAlive && activeToken.get() != 0) return
        val token = activeToken.incrementAndGet()
        workerThread = Thread({ runAudioLoop(token) }, "WeldArcAudio-$token").apply {
            isDaemon = true
            start()
        }
    }

    @Synchronized
    fun stop() {
        activeToken.incrementAndGet()
        arcActive = false
        workerThread = null
    }

    private fun runAudioLoop(myToken: Int) {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRateHz,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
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
            return
        }

        val chunkSamples = 1024
        val pcm = ShortArray(chunkSamples)
        var phase60 = 0.0
        var phase120 = 0.0
        var envelope = 0f
        var popDecay = 0f
        var strikeDecay = 0f
        var samplesUntilPop = 0
        var lpFilter = 0f
        val rng = Random(System.nanoTime())

        try {
            track.play()
            while (activeToken.get() == myToken && !Thread.currentThread().isInterrupted) {
                val isPlayingArc = enabled && arcActive
                val targetEnv = if (isPlayingArc) 1.0f else 0.0f
                val isSmaw = process == WeldProcess.SMAW
                val stability = arcStability
                val mismatch = voltageMismatch
                val longArc = arcTooLong

                if (strikeTrigger && isPlayingArc) {
                    strikeTrigger = false
                    strikeDecay = 1.0f
                }

                // Pop/crackle rate: crisp high-rate "frying bacon" for MIG, deeper sizzle for SMAW.
                val meanPopHz = when {
                    mismatch < -1.5f -> 22f // Cold stubbing / rod sticking
                    longArc || mismatch > 1.8f -> 44f // Harsh erratic spatter
                    isSmaw -> 64f + stability * 18f // SMAW stick steady sizzle
                    else -> 92f + stability * 28f // MIG crisp short-circuit fry
                }
                val meanPopInterval = (sampleRateHz / meanPopHz).toInt().coerceAtLeast(180)

                for (i in 0 until chunkSamples) {
                    val attackRate = if (targetEnv > envelope) 0.03f else 0.008f
                    envelope += (targetEnv - envelope) * attackRate
                    if (envelope < 0.0015f) {
                        pcm[i] = 0
                        continue
                    }

                    // Transformer buzz (60 Hz + 120 Hz harmonic — deeper on SMAW stick)
                    phase60 += (2.0 * PI * 60.0) / sampleRateHz
                    phase120 += (2.0 * PI * 120.0) / sampleRateHz
                    if (phase60 > 2.0 * PI) phase60 -= 2.0 * PI
                    if (phase120 > 2.0 * PI) phase120 -= 2.0 * PI
                    val hum = if (isSmaw) {
                        sin(phase60).toFloat() * 0.22f + sin(phase120).toFloat() * 0.20f
                    } else {
                        sin(phase120).toFloat() * 0.16f
                    }

                    // Filtered broadband plasma hiss
                    val white = rng.nextFloat() * 2f - 1f
                    lpFilter += (white - lpFilter) * (if (isSmaw) 0.35f else 0.55f)
                    val hissGain = if (longArc || mismatch > 1.6f) 0.42f else 0.28f
                    val hiss = (white * 0.55f + lpFilter * 0.45f) * hissGain

                    // Welding crackle / frying bacon impulses
                    samplesUntilPop--
                    if (samplesUntilPop <= 0) {
                        val jitter = if (stability > 0.7f) 0.38f else 0.80f
                        val scale = (1f - jitter * 0.5f) + rng.nextFloat() * jitter
                        samplesUntilPop = (meanPopInterval * scale).toInt().coerceAtLeast(120)
                        popDecay = if (longArc) 1.0f else (0.68f + (1f - stability) * 0.32f)
                    }
                    val crackle = (rng.nextFloat() * 2f - 1f) * popDecay * 0.78f
                    popDecay *= if (mismatch < -1.5f) 0.992f else 0.968f

                    // Initial electric arc-strike pop on touchdown
                    val strike = if (strikeDecay > 0.01f) {
                        strikeDecay *= 0.9982f
                        (rng.nextFloat() * 2f - 1f) * strikeDecay * 0.90f
                    } else {
                        0f
                    }

                    val raw = (hum + hiss + crackle + strike) * envelope * 0.92f
                    // Soft-clipping limiter keeps phone speaker output loud and punchy without harsh clipping.
                    val shaped = (raw / (1f + kotlin.math.abs(raw) * 0.35f)).coerceIn(-0.98f, 0.98f)
                    pcm[i] = (shaped * Short.MAX_VALUE).toInt().toShort()
                }
                track.write(pcm, 0, chunkSamples, AudioTrack.WRITE_BLOCKING)
            }
        } catch (_: Throwable) {
            // Audio hardware interrupted or detached; exit cleanly.
        } finally {
            try {
                track.pause()
                track.flush()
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
