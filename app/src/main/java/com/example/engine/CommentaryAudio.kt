package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100% offline commentary (Android TextToSpeech) and procedural PCM audio effects
 * (referee whistle, ball kick thud, post clang, crowd roar) so zero large audio assets are required.
 */
class CommentaryAudio(context: Context) {

    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile var commentaryEnabled: Boolean = true
    @Volatile var sfxEnabled: Boolean = true

    private var lastLineTime = 0L

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.US
                    tts?.setPitch(1.06f)
                    tts?.setSpeechRate(1.12f)
                    ttsReady = true
                }
            }
        }
    }

    fun speak(line: String, force: Boolean = false) {
        if (!commentaryEnabled || !ttsReady) return
        val now = System.currentTimeMillis()
        if (!force && now - lastLineTime < 2200L) return
        lastLineTime = now
        runCatching {
            tts?.speak(line, TextToSpeech.QUEUE_FLUSH, null, "apex_${now}")
        }
    }

    fun playKick(power: Float = 0.7f) {
        if (!sfxEnabled) return
        scope.launch {
            val sampleRate = 22050
            val count = (sampleRate * 0.09).toInt()
            val pcm = ShortArray(count)
            val baseFreq = 115.0 + power * 55.0
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = exp(-t * 36.0)
                val sample = sin(2.0 * PI * (baseFreq * exp(-t * 10.0)) * t) * env * 0.7
                pcm[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(pcm, sampleRate)
        }
    }

    fun playWhistle(doubleBlast: Boolean = false) {
        if (!sfxEnabled) return
        scope.launch {
            val sampleRate = 22050
            val duration = if (doubleBlast) 0.55 else 0.28
            val count = (sampleRate * duration).toInt()
            val pcm = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val active = !doubleBlast || (t < 0.20 || t > 0.28)
                val env = if (!active) 0.0 else 0.36 * (1.0 - exp(-t * 90.0)) * exp(-((t % 0.28) * 3.0))
                val pea = 0.8 + 0.2 * sin(2.0 * PI * 36.0 * t)
                val wave = sin(2.0 * PI * 2780.0 * t) * 0.65 + sin(2.0 * PI * 2890.0 * t) * 0.35
                pcm[i] = (wave * env * pea * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(pcm, sampleRate)
        }
    }

    fun playGoalRoar() {
        if (!sfxEnabled) return
        scope.launch {
            val sampleRate = 22050
            val count = (sampleRate * 0.95).toInt()
            val pcm = ShortArray(count)
            var lp = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = sin(PI * (t / 0.95)).coerceAtLeast(0.0) * 0.42
                val noise = (Random.nextDouble() * 2.0 - 1.0)
                lp = lp * 0.82 + noise * 0.18
                pcm[i] = (lp * env * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(pcm, sampleRate)
        }
    }

    fun playPostClang() {
        if (!sfxEnabled) return
        scope.launch {
            val sampleRate = 22050
            val count = (sampleRate * 0.25).toInt()
            val pcm = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = exp(-t * 14.0) * 0.5
                val wave = sin(2.0 * PI * 640.0 * t) * 0.6 + sin(2.0 * PI * 1420.0 * t) * 0.4
                pcm[i] = (wave * env * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcm(pcm, sampleRate)
        }
    }

    private fun playPcm(pcm: ShortArray, sampleRate: Int) {
        runCatching {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((pcm.size * 1000L / sampleRate) + 40L)
            track.release()
        }
    }

    fun release() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        scope.cancel()
    }
}
