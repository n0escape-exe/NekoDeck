package com.noescape.nekodeck.playback

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OutroSilenceDetectorTest {
    private val duration = 200_000L

    private fun OutroSilenceDetector.feedQuiet(
        levelDb: Float,
        startPositionMs: Long,
        spanMs: Long,
        stepMs: Long = 100L,
    ): Boolean {
        var fired = false
        var elapsed = 0L
        while (elapsed <= spanMs) {
            fired = feed(levelDb, startPositionMs + elapsed, duration, nowMs = 1_000L + startPositionMs + elapsed)
            elapsed += stepMs
        }
        return fired
    }

    @Test
    fun fires_afterSustainedQuietInsideWindow() {
        val detector = OutroSilenceDetector()
        assertFalse(detector.feedQuiet(-60f, startPositionMs = 185_000L, spanMs = 1_100L))
        assertTrue(detector.feed(-60f, 186_200L, duration, nowMs = 187_200L))
    }

    @Test
    fun levelAtOrAboveThreshold_isNotQuiet() {
        val detector = OutroSilenceDetector()
        assertFalse(detector.feedQuiet(-44f, startPositionMs = 185_000L, spanMs = 3_000L))
        assertTrue(OutroSilenceDetector().feedQuiet(-45f, startPositionMs = 185_000L, spanMs = 1_200L))
    }

    @Test
    fun quietBeforeWindow_neverFires_andDoesNotCountTowardSustain() {
        val detector = OutroSilenceDetector()
        assertFalse(detector.feedQuiet(-80f, startPositionMs = 170_000L, spanMs = 4_900L))
        assertFalse(detector.feed(-80f, 175_000L, duration, nowMs = 176_000L))
        assertFalse(detector.feed(-80f, 176_100L, duration, nowMs = 177_100L))
        assertTrue(detector.feed(-80f, 176_200L, duration, nowMs = 177_200L))
    }

    @Test
    fun unknownOrLiveDuration_neverFires() {
        val detector = OutroSilenceDetector()
        for (step in 0..50) {
            val position = 1_000L + step * 100L
            assertFalse(detector.feed(-90f, position, Long.MIN_VALUE + 1, nowMs = position))
            assertFalse(detector.feed(-90f, position, 0L, nowMs = position))
        }
    }

    @Test
    fun loudBlip_resetsSustainTimer() {
        val detector = OutroSilenceDetector()
        assertFalse(detector.feedQuiet(-60f, startPositionMs = 185_000L, spanMs = 1_000L))
        assertFalse(detector.feed(-20f, 186_100L, duration, nowMs = 187_100L))
        assertFalse(detector.feedQuiet(-60f, startPositionMs = 186_200L, spanMs = 1_100L))
        assertTrue(detector.feed(-60f, 187_400L, duration, nowMs = 188_400L))
    }

    @Test
    fun unmeasuredLevel_isNotQuiet() {
        val detector = OutroSilenceDetector()
        assertFalse(detector.feedQuiet(Float.NaN, startPositionMs = 185_000L, spanMs = 3_000L))
    }

    @Test
    fun digitalSilence_counts() {
        assertTrue(OutroSilenceDetector().feedQuiet(Float.NEGATIVE_INFINITY, startPositionMs = 190_000L, spanMs = 1_200L))
    }
}
