package com.msajed.tv.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val RATE = 44_100
private const val SECONDS = 2

/** Two soft bell strokes. Computed here, so there is no sound file and no licence to carry. */
internal suspend fun playChime() = withContext(Dispatchers.Default) {
    val sound = FloatArray(RATE * SECONDS)
    for ((start, pitch) in listOf(0 to 880.0, RATE * 45 / 100 to 660.0)) for (i in start until sound.size) {
        val t = (i - start) / RATE.toDouble()
        // The short rise at the beginning avoids a click.
        sound[i] += (0.35 * minOf(1.0, t * 200) * exp(-3.5 * t) * sin(2 * PI * pitch * t)).toFloat()
    }
    val samples = ShortArray(sound.size) { (sound[it] * Short.MAX_VALUE).toInt().toShort() }
    try {
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * 2)
            .build()
        try {
            track.write(samples, 0, samples.size)
            track.play()
            delay(SECONDS * 1000L + 300)
        } finally {
            track.release()
        }
    } catch (e: UnsupportedOperationException) { // no sound output; the display goes on
        Log.w("MsajedChime", "No audio output", e)
    } catch (e: IllegalStateException) {
        if (e is kotlin.coroutines.cancellation.CancellationException) throw e
        Log.w("MsajedChime", "No audio output", e)
    }
}
