package com.noescape.nekodeck.ui.component.share

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Extracts normalized RMS amplitude peaks across a clipped stretch of an audio stream
 * using Android's MediaExtractor + MediaCodec. Falls back gracefully to null if the
 * stream cannot be decoded within the budget.
 */
object AudioWaveformExtractor {
    suspend fun extractPeaks(
        url: String,
        startMs: Long,
        endMs: Long,
        barCount: Int = 48,
        userAgent: String = "Mozilla/5.0",
    ): FloatArray? =
        withContext(Dispatchers.IO) {
            if (url.isBlank() || endMs <= startMs || barCount <= 0) return@withContext null
            val extractor = MediaExtractor()
            var codec: MediaCodec? = null
            try {
                extractor.setDataSource(url, mapOf("User-Agent" to userAgent))
                var audioTrack = -1
                var format: MediaFormat? = null
                for (i in 0 until extractor.trackCount) {
                    val f = extractor.getTrackFormat(i)
                    val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                    if (mime.startsWith("audio/")) {
                        audioTrack = i
                        format = f
                        break
                    }
                }
                if (audioTrack < 0 || format == null) return@withContext null
                val mime = format.getString(MediaFormat.KEY_MIME) ?: return@withContext null
                extractor.selectTrack(audioTrack)
                extractor.seekTo(startMs * 1000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

                codec = MediaCodec.createDecoderByType(mime)
                codec.configure(format, null, null, 0)
                codec.start()

                val durationUs = ((endMs - startMs).coerceAtLeast(1000L)) * 1000L
                val startUs = startMs * 1000L
                val endUs = endMs * 1000L

                val bucketSquares = DoubleArray(barCount)
                val bucketCounts = IntArray(barCount)
                val info = MediaCodec.BufferInfo()
                var sawInputEos = false
                var sawOutputEos = false
                val deadlineMs = System.currentTimeMillis() + 4500L

                while (!sawOutputEos && System.currentTimeMillis() < deadlineMs) {
                    if (!sawInputEos) {
                        val inIdx = codec.dequeueInputBuffer(8_000L)
                        if (inIdx >= 0) {
                            val buf = codec.getInputBuffer(inIdx) ?: continue
                            val sampleSize = extractor.readSampleData(buf, 0)
                            val sampleTimeUs = extractor.sampleTime
                            if (sampleSize < 0 || sampleTimeUs > endUs) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                sawInputEos = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sampleSize, sampleTimeUs, 0)
                                extractor.advance()
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(info, 8_000L)
                    if (outIdx >= 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0 && info.presentationTimeUs in startUs..endUs) {
                            val frac = ((info.presentationTimeUs - startUs).toFloat() / durationUs.toFloat()).coerceIn(0f, 0.9999f)
                            val bucket = (frac * barCount).toInt().coerceIn(0, barCount - 1)
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            val shorts = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            var sumSq = 0.0
                            var n = 0
                            val step = (shorts.remaining() / 64).coerceAtLeast(1)
                            var i = 0
                            while (i < shorts.remaining()) {
                                val s = shorts.get(i) / 32768.0
                                sumSq += s * s
                                n++
                                i += step
                            }
                            if (n > 0) {
                                bucketSquares[bucket] += sumSq
                                bucketCounts[bucket] += n
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            sawOutputEos = true
                        }
                    }
                }

                val rms = FloatArray(barCount) { idx ->
                    if (bucketCounts[idx] > 0) sqrt(bucketSquares[idx] / bucketCounts[idx]).toFloat() else 0f
                }
                val maxRms = rms.maxOrNull() ?: 0f
                if (maxRms <= 0.005f) return@withContext null

                // Smooth and normalize into pleasing dynamic visual heights (0.18..0.96)
                FloatArray(barCount) { idx ->
                    val prev = rms.getOrElse(idx - 1) { rms[idx] }
                    val next = rms.getOrElse(idx + 1) { rms[idx] }
                    val smoothed = (prev * 0.22f + rms[idx] * 0.56f + next * 0.22f) / maxRms
                    (0.18f + smoothed.coerceIn(0f, 1f) * 0.78f)
                }
            } catch (t: Throwable) {
                Log.w("AudioWaveformExtractor", "Peak extraction skipped: ${t.message}")
                null
            } finally {
                runCatching { codec?.stop() }
                runCatching { codec?.release() }
                runCatching { extractor.release() }
            }
        }
}
