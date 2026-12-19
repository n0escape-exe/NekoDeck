package com.noescape.nekodeck.ui.component

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import com.noescape.nekodeck.ui.theme.SonoraMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs

internal inline fun <T> activeLyricsIndex(lines: List<T>, positionMs: Long, startMs: (T) -> Long): Int {
    var start = 0
    var end = lines.size
    while (start < end) {
        val middle = (start + end).ushr(1)
        if (startMs(lines[middle]) <= positionMs) start = middle + 1 else end = middle
    }
    return start - 1
}

internal fun lyricLineAlpha(index: Int, active: Int, synced: Boolean, browsing: Boolean): Float {
    if (!synced || index == active) return 1f
    if (browsing) return 0.86f
    return when (index - active) {
        1 -> 0.70f
        2 -> 0.54f
        -1 -> 0.48f
        else -> 0.34f
    }
}

internal class LyricsFollowState : NestedScrollConnection {
    var browsing by mutableStateOf(false)
        private set
    var gesture by mutableLongStateOf(0L)
        private set
    var hasCentered = false

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y != 0f) {
            browsing = true
            gesture++
        }
        return Offset.Zero
    }

    fun resume() {
        browsing = false
    }
}

@Composable
internal fun rememberLyricsFollow(
    listState: LazyListState,
    sessionKey: Any?,
    activeIndex: Int,
    autoFollow: Boolean,
    reduceMotion: Boolean,
): LyricsFollowState {
    val follow = remember(listState, sessionKey) { LyricsFollowState() }
    LaunchedEffect(follow) {
        snapshotFlow { if (follow.browsing && !listState.isScrollInProgress) follow.gesture else null }
            .collectLatest { gesture ->
                if (gesture != null) {
                    delay(3000L)
                    follow.resume()
                }
            }
    }
    LaunchedEffect(follow, activeIndex, autoFollow, follow.browsing, reduceMotion) {
        if (!autoFollow || follow.browsing || activeIndex < 0) return@LaunchedEffect
        snapshotFlow {
            val layout = listState.layoutInfo
            layout.viewportSize to layout.totalItemsCount
        }.collectLatest { (size, count) ->
            if (activeIndex >= count || size.height <= 0) return@collectLatest
            var canAnimate = follow.hasCentered && !reduceMotion
            if (listState.layoutInfo.visibleItemsInfo.none { it.index == activeIndex }) {
                listState.scrollToItem(activeIndex)
                canAnimate = false
            }
            val layout = listState.layoutInfo
            val line = layout.visibleItemsInfo.firstOrNull { it.index == activeIndex } ?: return@collectLatest
            val center = (layout.viewportStartOffset + layout.viewportEndOffset) / 2f
            val distance = line.offset + line.size / 2f - center
            if (abs(distance) >= 1f) {
                if (canAnimate) {
                    listState.animateScrollBy(distance, SonoraMotion.settleSpring())
                } else {
                    // A negative scroll offset moves the item toward the bottom of the viewport.
                    listState.scrollToItem(activeIndex, (line.size / 2f - center).toInt())
                }
            }
            follow.hasCentered = true
        }
    }
    return follow
}
