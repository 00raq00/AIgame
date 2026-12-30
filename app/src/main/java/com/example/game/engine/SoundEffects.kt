package com.example.game.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Lightweight procedural PCM audio synthesizer for crisp tactical SFX
 * (trap clicks, paint can clangs, alerts, hiding creaks, victory chimes)
 * with zero external audio assets and safe fallback on headless/test runtimes.
 */
class SoundEffects(private val scope: CoroutineScope) {

    @Volatile
    var enabled: Boolean = true

    fun playTrapPlaced() = playTone(freqStart = 520.0, freqEnd = 780.0, durationMs = 70, volume = 0.25)

    fun playTrapTrigger() = playTone(freqStart = 320.0, freqEnd = 110.0, durationMs = 170, volume = 0.35)

    fun playPaintCanClang() = playTone(freqStart = 640.0, freqEnd = 180.0, durationMs = 230, volume = 0.4)

    fun playHideToggle(hiding: Boolean) = playTone(
        freqStart = if (hiding) 420.0 else 280.0,
        freqEnd = if (hiding) 260.0 else 440.0,
        durationMs = 90,
        volume = 0.22,
    )

    fun playAlertSpotted() = playTone(freqStart = 440.0, freqEnd = 880.0, durationMs = 150, volume = 0.32)

    fun playLureBroadcast() = playTone(freqStart = 760.0, freqEnd = 520.0, durationMs = 180, volume = 0.28)

    fun playCratePickup() = playTone(freqStart = 587.0, freqEnd = 880.0, durationMs = 110, volume = 0.25)

    fun playVictory() = playTone(freqStart = 523.0, freqEnd = 1046.0, durationMs = 320, volume = 0.32)

    private fun playTone(
        freqStart: Double,
        freqEnd: Double,
        durationMs: Int,
        volume: Double,
    ) {
        if (!enabled) return
        scope.launch(Dispatchers.Default) {
            runCatching {
                val sampleRate = 22050
                val count = (sampleRate * durationMs) / 1000
                val buffer = ShortArray(count)
                var phase = 0.0
                for (i in 0 until count) {
                    val progress = i.toDouble() / count.toDouble()
                    val freq = freqStart + (freqEnd - freqStart) * progress
                    val envelope = (1.0 - progress) * volume
                    phase += 2.0 * PI * freq / sampleRate
                    buffer[i] = (sin(phase) * envelope * Short.MAX_VALUE).toInt().toShort()
                }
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
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(buffer, 0, buffer.size)
                track.play()
                kotlinx.coroutines.delay(durationMs.toLong() + 40L)
                track.stop()
                track.release()
            }
        }
    }
}
