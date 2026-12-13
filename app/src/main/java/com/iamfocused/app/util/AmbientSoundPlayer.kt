package com.iamfocused.app.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class AmbientSoundType(val labelEn: String, val labelBn: String) {
    OFF("Sound", "সাউন্ড"),
    RAIN("Rain", "বৃষ্টি"),
    BROWN_NOISE("Brown Noise", "ব্রাউন নয়েজ"),
    SOFT_FAN("Soft Fan", "সফট ফ্যান"),
    WHITE_NOISE("White Noise", "হোয়াইট নয়েজ")
}

/**
 * Generates gentle offline ambient noise (Rain, Brown Noise, Soft Fan, White Noise)
 * using AudioTrack. Zero network usage, zero bundled audio files.
 */
class AmbientSoundPlayer {
    private var playJob: Job? = null
    private var audioTrack: AudioTrack? = null

    var currentType: AmbientSoundType = AmbientSoundType.OFF
        private set

    val isPlaying: Boolean
        get() = playJob?.isActive == true && currentType != AmbientSoundType.OFF

    fun select(scope: CoroutineScope, type: AmbientSoundType): AmbientSoundType {
        if (type == AmbientSoundType.OFF) {
            stop()
            return AmbientSoundType.OFF
        }
        if (isPlaying && currentType == type) {
            return currentType
        }
        stop()
        start(scope, type)
        return type
    }

    fun start(scope: CoroutineScope, type: AmbientSoundType = AmbientSoundType.RAIN) {
        if (type == AmbientSoundType.OFF) {
            stop()
            return
        }
        if (isPlaying && currentType == type) return
        stop()

        val sampleRate = 22050
        val bufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack = track
        currentType = type
        track.play()

        playJob = scope.launch(Dispatchers.IO) {
            val samples = ShortArray(1024)
            val rng = Random.Default
            var lastOut = 0.0
            var b0 = 0.0
            var b1 = 0.0
            var b2 = 0.0
            var phase = 0.0
            val humStep = (2.0 * PI * 92.0) / sampleRate

            while (isActive) {
                when (type) {
                    AmbientSoundType.RAIN -> {
                        for (i in samples.indices) {
                            val white = rng.nextDouble() * 2.0 - 1.0
                            lastOut = (lastOut + 0.025 * white) / 1.025
                            val scaled = (lastOut * 3.2 * 4200.0).coerceIn(-16000.0, 16000.0)
                            samples[i] = scaled.toInt().toShort()
                        }
                    }

                    AmbientSoundType.BROWN_NOISE -> {
                        for (i in samples.indices) {
                            val white = rng.nextDouble() * 2.0 - 1.0
                            lastOut = (lastOut + 0.016 * white) / 1.016
                            val scaled = (lastOut * 3.6 * 4200.0).coerceIn(-15000.0, 15000.0)
                            samples[i] = scaled.toInt().toShort()
                        }
                    }

                    AmbientSoundType.SOFT_FAN -> {
                        for (i in samples.indices) {
                            val white = rng.nextDouble() * 2.0 - 1.0
                            b0 = 0.997 * b0 + white * 0.029
                            b1 = 0.985 * b1 + white * 0.032
                            b2 = 0.950 * b2 + white * 0.048
                            val pink = b0 + b1 + b2 + white * 0.05
                            val hum = sin(phase) * 0.04
                            phase += humStep
                            if (phase > 2.0 * PI) phase -= 2.0 * PI
                            val scaled = ((pink * 0.8 + hum) * 4200.0).coerceIn(-14000.0, 14000.0)
                            samples[i] = scaled.toInt().toShort()
                        }
                    }

                    AmbientSoundType.WHITE_NOISE -> {
                        for (i in samples.indices) {
                            val white = rng.nextDouble() * 2.0 - 1.0
                            // Gentle volume-capped static with slight smoothing to avoid harsh hiss
                            lastOut = lastOut * 0.35 + white * 0.65
                            val scaled = (lastOut * 2600.0).coerceIn(-9000.0, 9000.0)
                            samples[i] = scaled.toInt().toShort()
                        }
                    }

                    AmbientSoundType.OFF -> break
                }
                track.write(samples, 0, samples.size)
            }
        }
    }

    fun stop() {
        currentType = AmbientSoundType.OFF
        playJob?.cancel()
        playJob = null
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        }
        audioTrack = null
    }
}
