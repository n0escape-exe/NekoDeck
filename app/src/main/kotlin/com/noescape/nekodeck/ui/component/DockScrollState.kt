package com.noescape.nekodeck.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import kotlinx.coroutines.flow.collect
import kotlin.math.abs

internal val LocalDockScrollState = staticCompositionLocalOf<DockScrollState?> { null }

/** Observes scroll intent without consuming content or app bar motion. */
internal class DockScrollState(private val threshold: Float) : NestedScrollConnection {
    var hidden by mutableStateOf(false)
        private set

    private var travel = 0f
    var isAtTop: (() -> Boolean)? = null

    fun reveal() {
        hidden = false
        travel = 0f
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (isAtTop?.invoke() ?: (available.y > 0f)) {
            reveal()
        } else if (source == NestedScrollSource.UserInput) {
            updateVisibility(if (hidden) consumed.y + available.y else consumed.y)
        }
        return Offset.Zero
    }

    private fun updateVisibility(delta: Float) {
        if (delta == 0f) return
        val wantsHidden = delta < 0f
        if (hidden == wantsHidden) {
            travel = 0f
        } else {
            travel += abs(delta)
            if (travel >= threshold) {
                hidden = wantsHidden
                travel = 0f
            }
        }
    }
}

@Composable
internal fun ReportDockScrollTop(isAtTop: () -> Boolean) {
    val dock = LocalDockScrollState.current ?: return
    val currentIsAtTop by rememberUpdatedState(isAtTop)
    val reportTop: () -> Boolean = remember { { currentIsAtTop() } }
    DisposableEffect(dock, reportTop) {
        dock.isAtTop = reportTop
        onDispose {
            if (dock.isAtTop === reportTop) dock.isAtTop = null
        }
    }
    LaunchedEffect(dock) {
        snapshotFlow { currentIsAtTop() }.collect { atTop ->
            if (atTop) dock.reveal()
        }
    }
}
