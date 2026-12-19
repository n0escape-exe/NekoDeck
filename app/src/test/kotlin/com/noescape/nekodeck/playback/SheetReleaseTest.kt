package com.noescape.nekodeck.playback

import com.noescape.nekodeck.ui.component.COLLAPSED_ANCHOR
import com.noescape.nekodeck.ui.component.DISMISSED_ANCHOR
import com.noescape.nekodeck.ui.component.EXPANDED_ANCHOR
import com.noescape.nekodeck.ui.component.sheetReleaseAnchor
import org.junit.Assert.assertEquals
import org.junit.Test

class SheetReleaseTest {
    @Test
    fun nearestAnchorUsesAbsoluteBounds() {
        assertEquals(COLLAPSED_ANCHOR, release(value = 280f))
        assertEquals(EXPANDED_ANCHOR, release(value = 390f))
        assertEquals(DISMISSED_ANCHOR, release(value = 70f))
    }

    @Test
    fun releaseVelocityCanSettleAcrossTheMidpoint() {
        assertEquals(EXPANDED_ANCHOR, release(value = 300f, velocity = 400f))
        assertEquals(COLLAPSED_ANCHOR, release(value = 350f, velocity = -360f))
    }

    @Test
    fun downwardFlingDoesNotSkipPastTheMiniPlayer() {
        assertEquals(COLLAPSED_ANCHOR, release(value = 240f, velocity = -4000f))
        assertEquals(DISMISSED_ANCHOR, release(value = 90f, velocity = -400f))
        assertEquals(COLLAPSED_ANCHOR, release(value = 90f, velocity = -400f, canDismiss = false))
    }

    private fun release(value: Float, velocity: Float = 0f, canDismiss: Boolean = true): Int =
        sheetReleaseAnchor(value, dismissed = 40f, collapsed = 120f, expanded = 520f, velocity = velocity, canDismiss = canDismiss)
}
