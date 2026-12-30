package com.example.audio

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
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundManager(context: Context) {

    private val appContext = context.applicationContext
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
    @Volatile var hapticsEnabled: Boolean = true

    private var musicJob: Job? = null
    private var musicTrack: AudioTrack? = null
    private var isResumed = false

    private val vibrator: Vibrator? = run {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    // Cached short PCM clips
    private val clickClip by lazy { synthTone(660.0, 820.0, 0.055, 0.22) }
    private val swapClip by lazy { synthSweep(320.0, 560.0, 0.09, 0.20) }
    private val invalidClip by lazy { synthSequence(listOf(240.0 to 0.07, 175.0 to 0.11), 0.22) }
    private val coinClip by lazy { synthSequence(listOf(987.77 to 0.06, 1318.5 to 0.14), 0.24) }
    private val stripedClip by lazy { synthSweep(420.0, 1400.0, 0.22, 0.26) }
    private val bombClip by lazy { synthBoom(0.28) }
    private val colorBombClip by lazy {
        synthSequence(
            listOf(523.25 to 0.06, 659.25 to 0.06, 783.99 to 0.06, 1046.5 to 0.08, 1318.5 to 0.14),
            0.25
        )
    }
    private val victoryClip by lazy {
        synthSequence(
            listOf(523.25 to 0.10, 659.25 to 0.10, 783.99 to 0.10, 1046.5 to 0.28),
            0.28
        )
    }
    private val gameOverClip by lazy {
        synthSequence(
            listOf(392.0 to 0.14, 349.23 to 0.14, 311.13 to 0.14, 261.63 to 0.30),
            0.24
        )
    }
    private val rewardClip by lazy {
        synthSequence(
            listOf(587.33 to 0.07, 783.99 to 0.07, 987.77 to 0.07, 1174.66 to 0.18),
            0.26
        )
    }

    // Cheerful marimba-style C-major pentatonic loop (16 beats)
    private val melodyClip by lazy { buildMusicLoop() }

    fun updateSettings(sfx: Boolean, music: Boolean, haptics: Boolean) {
        sfxEnabled = sfx
        musicEnabled = music
        hapticsEnabled = haptics
        if (musicEnabled && isResumed) {
            startMusicIfNeeded()
        } else {
            stopMusic()
        }
    }

    fun onResume() {
        isResumed = true
        if (musicEnabled) startMusicIfNeeded()
    }

    fun onPause() {
        isResumed = false
        stopMusic()
    }

    fun playClick() {
        if (sfxEnabled) playPcm(clickClip)
        vibrate(14)
    }

    fun playSwap() {
        if (sfxEnabled) playPcm(swapClip)
    }

    fun playInvalid() {
        if (sfxEnabled) playPcm(invalidClip)
        vibrate(35)
    }

    fun playPop(comboStep: Int) {
        if (sfxEnabled) {
            val scale = listOf(523.25, 587.33, 659.25, 783.99, 880.0, 1046.5, 1174.66, 1318.5)
            val freq = scale[(comboStep - 1).coerceIn(0, scale.lastIndex)]
            playPcm(synthTone(freq * 0.9, freq * 1.18, 0.11, 0.25))
        }
        vibrate((18 + comboStep * 4).coerceAtMost(45).toLong())
    }

    fun playStripedBlast() {
        if (sfxEnabled) playPcm(stripedClip)
        vibrate(40)
    }

    fun playBombBlast() {
        if (sfxEnabled) playPcm(bombClip)
        vibrate(65)
    }

    fun playColorBomb() {
        if (sfxEnabled) playPcm(colorBombClip)
        vibrate(80)
    }

    fun playCoin() {
        if (sfxEnabled) playPcm(coinClip)
        vibrate(20)
    }

    fun playReward() {
        if (sfxEnabled) playPcm(rewardClip)
        vibrate(35)
    }

    fun playVictory() {
        if (sfxEnabled) playPcm(victoryClip)
        vibrate(70)
    }

    fun playGameOver() {
        if (sfxEnabled) playPcm(gameOverClip)
        vibrate(55)
    }

    private fun vibrate(durationMs: Long) {
        if (!hapticsEnabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        } catch (_: Exception) {
            // Safe no-op on devices without vibrator support
        }
    }

    private fun startMusicIfNeeded() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            val pcm = melodyClip
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)
            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf, pcm.size * 2))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                null
            } ?: return@launch

            musicTrack = track
            try {
                track.play()
                while (isActive && musicEnabled && isResumed) {
                    val chunk = 4096
                    var offset = 0
                    while (offset < pcm.size && isActive && musicEnabled && isResumed) {
                        val toWrite = minOf(chunk, pcm.size - offset)
                        track.write(pcm, offset, toWrite)
                        offset += toWrite
                    }
                    delay(10)
                }
            } catch (_: Exception) {
                // Ignore audio track teardown exceptions
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {
                }
                if (musicTrack === track) musicTrack = null
            }
        }
    }

    private fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
        try {
            musicTrack?.pause()
            musicTrack?.flush()
            musicTrack?.stop()
            musicTrack?.release()
        } catch (_: Exception) {
        }
        musicTrack = null
    }

    private fun playPcm(data: ShortArray) {
        scope.launch {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(data.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(data, 0, data.size)
                track.play()
                delay(((data.size.toDouble() / sampleRate) * 1000).toLong() + 60L)
                track.release()
            } catch (_: Exception) {
                // Graceful fallback if audio device unavailable
            }
        }
    }

    private fun synthTone(startFreq: Double, endFreq: Double, durationSec: Double, gain: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(PI * t.coerceAtMost(0.15) / 0.15) * exp(-4.0 * t)
            val sample = (sin(phase) * 0.8 + sin(phase * 2.0) * 0.2) * env * gain
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthSweep(startFreq: Double, endFreq: Double, durationSec: Double, gain: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startFreq + (endFreq - startFreq) * t * t
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(PI * t)
            val sample = sin(phase) * env * gain
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthBoom(durationSec: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        var seed = 1337L
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = 150.0 * (1.0 - 0.72 * t)
            phase += 2.0 * PI * freq / sampleRate
            seed = (seed * 1103515245L + 12345L) and 0x7FFFFFFFL
            val noise = (seed.toDouble() / 0x3FFFFFFFL) - 1.0
            val env = exp(-5.0 * t)
            val sample = (sin(phase) * 0.7 + noise * 0.3 * exp(-9.0 * t)) * env * 0.36
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthSequence(notes: List<Pair<Double, Double>>, gain: Double): ShortArray {
        val arrays = notes.map { (freq, dur) -> synthTone(freq, freq, dur, gain) }
        val total = arrays.sumOf { it.size }
        val out = ShortArray(total)
        var pos = 0
        for (a in arrays) {
            System.arraycopy(a, 0, out, pos, a.size)
            pos += a.size
        }
        return out
    }

    private fun buildMusicLoop(): ShortArray {
        // Light sunny tropical marimba loop at ~132 BPM
        val beatSec = 0.23
        val melody = doubleArrayOf(
            523.25, 0.0, 659.25, 783.99, 659.25, 0.0, 880.0, 783.99,
            659.25, 0.0, 523.25, 587.33, 659.25, 0.0, 587.33, 0.0,
            440.0, 0.0, 523.25, 659.25, 783.99, 0.0, 659.25, 523.25,
            587.33, 0.0, 659.25, 587.33, 523.25, 0.0, 392.0, 0.0
        )
        val bass = doubleArrayOf(
            130.81, 0.0, 0.0, 0.0, 196.0, 0.0, 0.0, 0.0,
            174.61, 0.0, 0.0, 0.0, 196.0, 0.0, 0.0, 0.0,
            110.0, 0.0, 0.0, 0.0, 130.81, 0.0, 0.0, 0.0,
            146.83, 0.0, 196.0, 0.0, 130.81, 0.0, 0.0, 0.0
        )
        val beatSamples = (sampleRate * beatSec).toInt()
        val total = beatSamples * melody.size
        val out = ShortArray(total)

        for (step in melody.indices) {
            val mFreq = melody[step]
            val bFreq = bass[step]
            val start = step * beatSamples
            var mPhase = 0.0
            var bPhase = 0.0
            val dur = beatSamples * 1.9
            var i = 0
            while (i < dur.toInt() && start + i < total) {
                val t = i.toDouble() / dur
                var sample = 0.0
                if (mFreq > 0.0) {
                    mPhase += 2.0 * PI * mFreq / sampleRate
                    val mEnv = sin(PI * t.coerceAtMost(0.08) / 0.08) * exp(-5.0 * t)
                    sample += (sin(mPhase) * 0.85 + sin(mPhase * 3.0) * 0.15) * mEnv * 0.075
                }
                if (bFreq > 0.0) {
                    bPhase += 2.0 * PI * bFreq / sampleRate
                    val bEnv = sin(PI * t.coerceAtMost(0.10) / 0.10) * exp(-3.2 * t)
                    sample += sin(bPhase) * bEnv * 0.055
                }
                val idx = start + i
                val mixed = (out[idx] / 32767.0) + sample
                out[idx] = (mixed * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                i++
            }
        }
        return out
    }

    fun release() {
        stopMusic()
    }
}
