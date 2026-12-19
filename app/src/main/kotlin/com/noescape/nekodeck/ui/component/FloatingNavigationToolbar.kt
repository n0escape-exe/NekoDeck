@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.noescape.nekodeck.ui.component

import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.ViewConfiguration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.noescape.nekodeck.LocalAnimationsDisabled
import com.noescape.nekodeck.constants.NavigationBarBackgroundStyle
import com.noescape.nekodeck.constants.NavigationBarHeight
import com.noescape.nekodeck.constants.NavigationBarMaxWidth
import com.noescape.nekodeck.constants.NavigationBarMode
import com.noescape.nekodeck.ui.screens.Screens
import com.noescape.nekodeck.ui.theme.SonoraMotion
import dev.chrisbanes.haze.HazeState
import kotlin.math.roundToInt

private val DockInset = 4.dp

@Composable
fun FloatingNavigationToolbar(
    items: List<Screens>,
    pureBlack: Boolean,
    backgroundStyle: NavigationBarBackgroundStyle,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    miniPlayerProximityProvider: () -> Float = { 0f },
    navigationBarMode: NavigationBarMode = NavigationBarMode.CONNECTED,
    isSelected: (Screens) -> Boolean,
    onItemClick: (Screens, Boolean) -> Unit,
    onSearchItemDoubleClick: (() -> Unit)? = null,
) {
    val primaryTabs = remember(items) { items.filterNot { it == Screens.Search } }
    val hasSearch = Screens.Search in items
    val appleMusicMode = navigationBarMode == NavigationBarMode.APPLE_MUSIC
    val surfaceStyle = if (appleMusicMode) NavigationBarBackgroundStyle.GLASS else backgroundStyle
    // iOS tab bars are fully rounded capsules with a translucent, neutral selection pill.
    val shape: Shape = CircleShape
    val activeShape: Shape = CircleShape
    val activeColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    val reducedMotion = LocalAnimationsDisabled.current
    val selectedIndex = primaryTabs.indexOfFirst(isSelected)
    val indicatorPosition = remember(primaryTabs) { Animatable(selectedIndex.coerceAtLeast(0).toFloat()) }
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (selectedIndex >= 0) 1f else 0f,
        animationSpec = if (reducedMotion) snap() else MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "dockActiveAlpha",
    )
    LaunchedEffect(selectedIndex, reducedMotion, indicatorPosition) {
        if (selectedIndex >= 0) {
            if (reducedMotion) indicatorPosition.snapTo(selectedIndex.toFloat())
            else indicatorPosition.animateTo(selectedIndex.toFloat(), SonoraMotion.sharedElementSpring())
        }
    }

    val layoutDirection = LocalLayoutDirection.current
    val view = LocalView.current
    val currentIsSelected by rememberUpdatedState(isSelected)
    val currentOnItemClick by rememberUpdatedState(onItemClick)
    val swipeToNavigate =
        if (primaryTabs.size > 1) {
            Modifier.pointerInput(primaryTabs, layoutDirection, view) {
                var slot = 0f
                var lastSlot = 0
                val lastIndex = primaryTabs.lastIndex
                fun selectTab(index: Int) {
                    val target = primaryTabs[index]
                    if (!currentIsSelected(target)) {
                        currentOnItemClick(target, false)
                    }
                }
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val x = if (layoutDirection == LayoutDirection.Ltr) offset.x else size.width - offset.x
                        val slotWidth = size.width.toFloat() / primaryTabs.size
                        slot = (x / slotWidth - 0.5f).coerceIn(0f, lastIndex.toFloat())
                        lastSlot = slot.roundToInt()
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val delta = if (layoutDirection == LayoutDirection.Ltr) dragAmount else -dragAmount
                        slot = (slot + delta * primaryTabs.size / size.width).coerceIn(0f, lastIndex.toFloat())
                        val index = slot.roundToInt()
                        if (index != lastSlot) {
                            lastSlot = index
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            selectTab(index)
                        }
                    },
                    onDragEnd = { selectTab(slot.roundToInt()) },
                )
            }
        } else {
            Modifier
        }

    Box(
        modifier = modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.widthIn(max = NavigationBarMaxWidth).fillMaxWidth().height(NavigationBarHeight).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (primaryTabs.isNotEmpty()) {
                NekoDeckDockSurface(
                    backgroundStyle = surfaceStyle,
                    hazeState = hazeState,
                    shape = shape,
                    pureBlack = pureBlack,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(DockInset)
                                .then(swipeToNavigate)
                                .drawWithCache {
                                    val slotWidth = size.width / primaryTabs.size
                                    val outline = activeShape.createOutline(Size(slotWidth, size.height), layoutDirection, this)
                                    onDrawBehind {
                                        val alpha = indicatorAlpha
                                        if (alpha > 0f) {
                                            val index = indicatorPosition.value.coerceIn(0f, primaryTabs.lastIndex.toFloat())
                                            val slot = if (layoutDirection == LayoutDirection.Rtl) primaryTabs.lastIndex - index else index
                                            // Stretch along the direction of travel, then settle, like iOS 26.
                                            val stretch = 1f + (kotlin.math.abs(indicatorPosition.velocity) * 0.035f).coerceAtMost(0.3f)
                                            translate(left = slotWidth * slot) {
                                                scale(stretch, 1f, pivot = Offset(slotWidth / 2f, size.height / 2f)) {
                                                    drawOutline(outline, activeColor, alpha = alpha)
                                                }
                                            }
                                        }
                                    }
                                },
                    ) {
                        primaryTabs.forEach { screen ->
                            key(screen.route) {
                                val selected = isSelected(screen)
                                NekoDeckNavigationItem(
                                    screen = screen,
                                    selected = selected,
                                    onClick = rememberNavigationItemClick(screen, selected, onItemClick, null),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            if (hasSearch) {
                val selected = isSelected(Screens.Search)
                NekoDeckDockSurface(
                    backgroundStyle = surfaceStyle,
                    hazeState = hazeState,
                    shape = shape,
                    pureBlack = pureBlack,
                    modifier = Modifier.width(NavigationBarHeight).fillMaxHeight(),
                ) {
                    NekoDeckNavigationItem(
                        screen = Screens.Search,
                        selected = selected,
                        onClick = rememberNavigationItemClick(Screens.Search, selected, onItemClick, onSearchItemDoubleClick),
                        modifier = Modifier.fillMaxWidth().padding(DockInset),
                    )
                }
            }
        }
    }
}

internal fun Modifier.floatingSurface(shape: Shape, raised: Boolean): Modifier =
    shadow(elevation = if (raised) 8.dp else 4.dp, shape = shape, clip = true)

@Composable
private fun NekoDeckDockSurface(
    backgroundStyle: NavigationBarBackgroundStyle,
    hazeState: HazeState,
    shape: Shape,
    pureBlack: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier =
            if (backgroundStyle == NavigationBarBackgroundStyle.THEME) {
                modifier
                    .clip(shape)
                    .background(colors.surfaceContainerHigh)
                    .border(1.dp, colors.outlineVariant, shape)
            } else {
                modifier.floatingSurface(shape, raised = pureBlack)
            },
    ) {
        when (backgroundStyle) {
            NavigationBarBackgroundStyle.GLASS ->
                FloatingBarGlassBackground(hazeState, shape, pureBlack, modifier = Modifier.matchParentSize())

            NavigationBarBackgroundStyle.BLUR, NavigationBarBackgroundStyle.ACRYLIC ->
                FloatingBarBlurBackground(
                    hazeState = hazeState,
                    isAcrylic = backgroundStyle == NavigationBarBackgroundStyle.ACRYLIC,
                    pureBlack = pureBlack,
                    modifier = Modifier.matchParentSize(),
                )

            NavigationBarBackgroundStyle.THEME -> Unit
        }
        content()
    }
}

@Composable
internal fun rememberNavigationItemClick(
    screen: Screens,
    selected: Boolean,
    onItemClick: (Screens, Boolean) -> Unit,
    onSearchItemDoubleClick: (() -> Unit)?,
): () -> Unit {
    val onDoubleClick = if (screen == Screens.Search) onSearchItemDoubleClick else null
    if (onDoubleClick == null) {
        return remember(screen, selected, onItemClick) { { onItemClick(screen, selected) } }
    }
    val lastClickTime = remember(screen) { mutableLongStateOf(0L) }
    return remember(screen, selected, onItemClick, onDoubleClick) {
        {
            val currentTime = SystemClock.uptimeMillis()
            val isDoubleClick =
                lastClickTime.longValue != 0L &&
                    currentTime - lastClickTime.longValue <= ViewConfiguration.getDoubleTapTimeout()
            lastClickTime.longValue = if (isDoubleClick) 0L else currentTime
            if (isDoubleClick) {
                onDoubleClick()
            } else {
                onItemClick(screen, selected)
            }
        }
    }
}
