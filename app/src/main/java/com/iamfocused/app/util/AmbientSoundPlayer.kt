package com.iamfocused.app.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Generates gentle offline brown/rain ambient noise using AudioTrack.
 * Zero network usage, zero bundled audio files.
 */
class AmbientSoundPlayer {
    private var playJob: Job? = null
    private var audioTrack: AudioTrack? = null

    val isPlaying: Boolean
        get() = playJob?.isActive == true

    fun toggle(scope: CoroutineScope): Boolean {
        return if (isPlaying) {
            stop()
            false
        } else {
            start(scope)
            true
        }
    }

    fun start(scope: CoroutineScope) {
        if (isPlaying) return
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
        track.play()

        playJob = scope.launch(Dispatchers.IO) {
            val samples = ShortArray(1024)
            var lastOut = 0.0
            val rng = Random.Default
            while (isActive) {
                for (i in samples.indices) {
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lastOut = (lastOut + 0.025 * white) / 1.025
                    val scaled = (lastOut * 3.2 * 4200.0).coerceIn(-16000.0, 16000.0)
                    samples[i] = scaled.toInt().toShort()
                }
                track.write(samples, 0, samples.size)
            }
        }
    }

    fun stop() {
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

