package com.noescape.nekodeck.ui.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DockScrollStateTest {
    @Test
    fun hidesAfterDownwardScrollAndReappearsOnReverse() {
        val dock = DockScrollState(threshold = 24f).apply { isAtTop = { false } }
        dock.scroll(-18f)
        assertFalse(dock.hidden)
        dock.scroll(-8f)
        assertTrue(dock.hidden)
        dock.scroll(25f)
        assertFalse(dock.hidden)
    }

    @Test
    fun shortDirectionReversalResetsPendingHide() {
        val dock = DockScrollState(threshold = 24f).apply { isAtTop = { false } }
        dock.scroll(-20f)
        dock.scroll(2f)
        dock.scroll(-20f)
        assertFalse(dock.hidden)
    }

    @Test
    fun dockReappearsAtTopWithoutConsumingFlingMotion() {
        var atTop = false
        val dock = DockScrollState(threshold = 24f).apply { isAtTop = { atTop } }
        dock.scroll(-30f)
        assertTrue(dock.hidden)
        dock.scroll(45f, NestedScrollSource.SideEffect)
        assertTrue(dock.hidden)
        atTop = true
        dock.scroll(0f, NestedScrollSource.SideEffect)
        assertFalse(dock.hidden)
        dock.scroll(-35f)
        assertFalse(dock.hidden)
    }

    private fun DockScrollState.scroll(delta: Float, source: NestedScrollSource = NestedScrollSource.UserInput) {
        assertEquals(Offset.Zero, onPostScroll(Offset(0f, delta), Offset.Zero, source))
    }
}
