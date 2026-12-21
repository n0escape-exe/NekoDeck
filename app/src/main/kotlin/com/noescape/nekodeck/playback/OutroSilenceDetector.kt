package com.noescape.nekodeck.playback

internal const val SMART_TRANSITION_QUIET_THRESHOLD_DB = -45f

/** Decides when a track's outro has gone quiet long enough to start the crossfade early. */
internal class OutroSilenceDetector(
    private val quietThresholdDb: Float = SMART_TRANSITION_QUIET_THRESHOLD_DB,
    private val requiredQuietMs: Long = 1_200L,
    private val windowMs: Long = OUTRO_WINDOW_MS,
) {
    private var quietSinceMs = NOT_QUIET

    fun reset() {
        quietSinceMs = NOT_QUIET
    }

    fun feed(
        levelDb: Float,
        positionMs: Long,
        durationMs: Long,
        nowMs: Long,
    ): Boolean {
        val remainingMs = durationMs - positionMs
        if (durationMs <= 0L || positionMs < 0L || remainingMs > windowMs || !(levelDb <= quietThresholdDb)) {
            reset()
            return false
        }
        if (quietSinceMs == NOT_QUIET) quietSinceMs = nowMs
        return nowMs - quietSinceMs >= requiredQuietMs
    }

    companion object {
        const val OUTRO_WINDOW_MS = 25_000L
        private const val NOT_QUIET = Long.MIN_VALUE
    }
}
