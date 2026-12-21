package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.GameMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SfxType {
    CLICK,
    PICKUP,
    MOVE,
    PLACE,
    INVALID,
    CLEAR_1,
    CLEAR_2,
    CLEAR_3,
    CLEAR_MEGA,
    COMBO,
    COMBO_UP,
    POWER_UP,
    STAR_COLLECT,
    GEM_COLLECT,
    LEVEL_COMPLETE,
    NEW_HIGH_SCORE,
    GAME_OVER,
    ACHIEVEMENT,
    DAILY_REWARD,
    VICTORY
}

/**
 * Zero-asset procedural PCM synthesizer using Android AudioTrack.
 * Generates crisp modern arcade chimes, ASMR wooden/pop placements,
 * combo sweeps, and gentle ambient synth music loops per game mode.
 */
class SoundEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null
    private val activeVoices = AtomicInteger(0)
    private val maxVoices = 5

    @Volatile var sfxVolume: Float = 0.8f
    @Volatile var musicVolume: Float = 0.45f
    @Volatile var isMuted: Boolean = false
    @Volatile var currentMode: GameMode = GameMode.CLASSIC
    @Volatile private var lastMoveSoundMs: Long = 0L

    fun updateSettings(sfx: Float, music: Float, muted: Boolean) {
        sfxVolume = sfx.coerceIn(0f, 1f)
        musicVolume = music.coerceIn(0f, 1f)
        isMuted = muted
    }

    fun startMusicLoop(mode: GameMode) {
        currentMode = mode
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            var step = 0
            while (isActive) {
                val vol = if (isMuted) 0f else musicVolume * 0.22f
                val tempoMs = when (currentMode) {
                    GameMode.TIME_ATTACK -> 300L
                    GameMode.ZEN -> 720L
                    GameMode.ADVENTURE -> 460L
                    else -> 520L
                }
                if (vol > 0.01f) {
                    val notes = when (currentMode) {
                        GameMode.ZEN -> floatArrayOf(261.63f, 293.66f, 329.63f, 392.00f, 440.00f, 392.00f, 329.63f, 293.66f)
                        GameMode.TIME_ATTACK -> floatArrayOf(293.66f, 349.23f, 440.00f, 523.25f, 440.00f, 349.23f, 392.00f, 587.33f)
                        GameMode.ADVENTURE -> floatArrayOf(261.63f, 329.63f, 392.00f, 493.88f, 523.25f, 493.88f, 392.00f, 329.63f)
                        else -> floatArrayOf(220.00f, 261.63f, 329.63f, 392.00f, 329.63f, 293.66f, 261.63f, 329.63f)
                    }
                    val freq = notes[step % notes.size]
                    val bass = notes[(step / 4) % notes.size] * 0.5f
                    val dur = if (currentMode == GameMode.ZEN) 0.65f else 0.34f
                    val pcm = synthesizePadNote(freq, bass, dur, vol)
                    playPcm(pcm, isMusic = true)
                    step++
                }
                delay(tempoMs)
            }
        }
    }

    fun stopMusicLoop() {
        musicJob?.cancel()
        musicJob = null
    }

    fun play(type: SfxType) {
        if (isMuted || sfxVolume <= 0.01f) return
        if (type == SfxType.MOVE) {
            val now = System.currentTimeMillis()
            if (now - lastMoveSoundMs < 90L) return
            lastMoveSoundMs = now
        }
        val vol = sfxVolume * 0.65f
        scope.launch {
            val pcm = when (type) {
                SfxType.CLICK -> synthesizeTone(660f, 880f, 0.055f, vol * 0.55f, softDecay = true)
                SfxType.PICKUP -> synthesizeTone(320f, 520f, 0.075f, vol * 0.5f, softDecay = true)
                SfxType.MOVE -> synthesizeTone(420f, 460f, 0.032f, vol * 0.22f, softDecay = true)
                SfxType.PLACE -> synthesizePopPlace(vol)
                SfxType.INVALID -> synthesizeTone(180f, 120f, 0.14f, vol * 0.55f, softDecay = false, addSquare = true)
                SfxType.CLEAR_1 -> synthesizeArpeggio(floatArrayOf(523.25f, 659.25f, 783.99f), 0.06f, 0.22f, vol * 0.8f)
                SfxType.CLEAR_2 -> synthesizeArpeggio(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f), 0.055f, 0.24f, vol * 0.9f)
                SfxType.CLEAR_3 -> synthesizeArpeggio(floatArrayOf(587.33f, 739.99f, 880f, 1174.66f, 1479.98f), 0.05f, 0.28f, vol)
                SfxType.CLEAR_MEGA -> synthesizeMegaExplosion(vol)
                SfxType.COMBO -> synthesizeTone(440f, 880f, 0.18f, vol * 0.7f, softDecay = true)
                SfxType.COMBO_UP -> synthesizeArpeggio(floatArrayOf(659.25f, 880f, 1174.66f), 0.045f, 0.2f, vol * 0.85f)
                SfxType.POWER_UP -> synthesizeTone(240f, 960f, 0.26f, vol * 0.85f, softDecay = true)
                SfxType.STAR_COLLECT -> synthesizeArpeggio(floatArrayOf(880f, 1318.5f), 0.05f, 0.18f, vol * 0.75f)
                SfxType.GEM_COLLECT -> synthesizeArpeggio(floatArrayOf(1046.5f, 1567.98f), 0.045f, 0.2f, vol * 0.75f)
                SfxType.LEVEL_COMPLETE -> synthesizeArpeggio(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f, 1318.5f), 0.09f, 0.34f, vol)
                SfxType.NEW_HIGH_SCORE -> synthesizeArpeggio(floatArrayOf(659.25f, 783.99f, 987.77f, 1318.5f, 1567.98f), 0.08f, 0.36f, vol)
                SfxType.GAME_OVER -> synthesizeArpeggio(floatArrayOf(392f, 349.23f, 293.66f, 220f), 0.11f, 0.32f, vol * 0.8f)
                SfxType.ACHIEVEMENT -> synthesizeArpeggio(floatArrayOf(587.33f, 880f, 1174.66f, 1567.98f), 0.07f, 0.28f, vol * 0.9f)
                SfxType.DAILY_REWARD -> synthesizeArpeggio(floatArrayOf(523.25f, 783.99f, 1046.5f, 1318.5f), 0.065f, 0.26f, vol * 0.85f)
                SfxType.VICTORY -> synthesizeArpeggio(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f, 987.77f, 1046.5f), 0.085f, 0.32f, vol)
            }
            playPcm(pcm, isMusic = false)
        }
    }

    private fun synthesizePopPlace(volume: Float): ShortArray {
        val dur = 0.095f
        val count = (sampleRate * dur).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 42f)
            val freq = 260.0 * exp(-t * 9.0) + 120.0
            phase += 2.0 * PI * freq / sampleRate
            val thump = sin(phase)
            val snap = if (t < 0.012f) (Random.nextFloat() * 2f - 1f) * 0.25f * (1f - t / 0.012f) else 0f
            val sample = ((thump * 0.85 + snap) * env * volume).coerceIn(-1.0, 1.0)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeTone(
        startFreq: Float,
        endFreq: Float,
        durationSec: Float,
        volume: Float,
        softDecay: Boolean,
        addSquare: Boolean = false
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val progress = i.toFloat() / count
            val t = i.toFloat() / sampleRate
            val freq = startFreq + (endFreq - startFreq) * progress
            phase += 2.0 * PI * freq / sampleRate
            val wave = if (addSquare) {
                (sin(phase) * 0.65 + (if (sin(phase) >= 0) 0.25 else -0.25))
            } else {
                sin(phase) + 0.18 * sin(phase * 2.0)
            }
            val env = if (softDecay) {
                val attack = (i / (sampleRate * 0.008f)).coerceAtMost(1f)
                attack * exp(-progress * 3.8f)
            } else {
                (1f - progress) * 0.9f
            }
            val s = (wave * env * volume).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeArpeggio(
        freqs: FloatArray,
        stepSec: Float,
        tailSec: Float,
        volume: Float
    ): ShortArray {
        val totalSec = stepSec * (freqs.size - 1) + tailSec
        val count = (sampleRate * totalSec).toInt()
        val out = ShortArray(count)
        for ((idx, freq) in freqs.withIndex()) {
            val start = (idx * stepSec * sampleRate).toInt()
            val len = (tailSec * sampleRate).toInt()
            var phase = 0.0
            for (j in 0 until len) {
                val pos = start + j
                if (pos >= count) break
                val t = j.toFloat() / sampleRate
                val attack = (t / 0.006f).coerceAtMost(1f)
                val env = attack * exp(-t * 9.5f)
                phase += 2.0 * PI * freq / sampleRate
                val wave = sin(phase) * 0.78 + sin(phase * 2.0) * 0.16
                val mixed = out[pos] / 32767.0 + wave * env * volume * 0.7
                out[pos] = (mixed.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return out
    }

    private fun synthesizeMegaExplosion(volume: Float): ShortArray {
        val dur = 0.42f
        val count = (sampleRate * dur).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 6.5f)
            val subFreq = 180.0 * exp(-t * 5.0) + 55.0
            phase += 2.0 * PI * subFreq / sampleRate
            val boom = sin(phase) * 0.65
            val shimmer = sin(2.0 * PI * (660.0 + t * 900.0) * t) * 0.25 * exp(-t * 5f)
            val noise = (Random.nextFloat() * 2f - 1f) * 0.18f * exp(-t * 14f)
            val s = ((boom + shimmer + noise) * env * volume).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizePadNote(freq: Float, bassFreq: Float, durationSec: Float, volume: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var p1 = 0.0
        var p2 = 0.0
        for (i in 0 until count) {
            val progress = i.toFloat() / count
            val attack = (progress / 0.08f).coerceAtMost(1f)
            val release = ((1f - progress) / 0.35f).coerceAtMost(1f)
            val env = attack * release
            p1 += 2.0 * PI * freq / sampleRate
            p2 += 2.0 * PI * bassFreq / sampleRate
            val s = ((sin(p1) * 0.55 + sin(p2) * 0.45) * env * volume).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun playPcm(pcm: ShortArray, isMusic: Boolean) {
        if (!isMusic && activeVoices.get() >= maxVoices) return
        if (!isMusic) activeVoices.incrementAndGet()
        var track: AudioTrack? = null
        try {
            val byteSize = pcm.size * 2
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(if (isMusic) AudioAttributes.CONTENT_TYPE_MUSIC else AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteSize.coerceAtLeast(1024))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            val sleepMs = (pcm.size * 1000L / sampleRate) + 30L
            Thread.sleep(sleepMs)
        } catch (_: Throwable) {
            // Gracefully ignore audio hardware limits in headless/test environments
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
            if (!isMusic) activeVoices.decrementAndGet()
        }
    }

    fun release() {
        stopMusicLoop()
    }
}
