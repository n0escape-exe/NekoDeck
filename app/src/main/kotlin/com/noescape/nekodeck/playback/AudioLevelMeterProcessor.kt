package com.noescape.nekodeck.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.log10
import kotlin.math.sqrt

/** Passthrough processor exposing the RMS level (dBFS) of the latest 16-bit PCM buffer. */
@OptIn(UnstableApi::class)
class AudioLevelMeterProcessor : BaseAudioProcessor() {
    @Volatile
    var measuring: Boolean = false
        set(value) {
            field = value
            if (!value) levelDb = Float.NaN
        }

    /** NaN until a buffer has been measured since the last flush. */
    @Volatile
    var levelDb: Float = Float.NaN
        private set

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat =
        if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT) inputAudioFormat else AudioFormat.NOT_SET

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        if (measuring) levelDb = measureDb(inputBuffer)
        replaceOutputBuffer(remaining).put(inputBuffer).flip()
    }

    private fun measureDb(buffer: ByteBuffer): Float {
        val order = buffer.order()
        buffer.order(ByteOrder.LITTLE_ENDIAN)
        val start = buffer.position()
        val end = start + (buffer.remaining() and 1.inv())
        var sumSquares = 0.0
        var index = start
        while (index < end) {
            val sample = buffer.getShort(index).toDouble()
            sumSquares += sample * sample
            index += 2
        }
        buffer.order(order)
        val samples = (end - start) / 2
        if (samples == 0 || sumSquares == 0.0) return Float.NEGATIVE_INFINITY
        val rms = sqrt(sumSquares / samples) / FULL_SCALE
        return (20.0 * log10(rms)).toFloat()
    }

    override fun onFlush() {
        levelDb = Float.NaN
    }

    override fun onReset() {
        levelDb = Float.NaN
    }

    private companion object {
        const val FULL_SCALE = 32_768.0
    }
}
