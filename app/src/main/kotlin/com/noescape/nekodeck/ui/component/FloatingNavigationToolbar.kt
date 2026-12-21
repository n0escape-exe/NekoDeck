@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.noescape.nekodeck.ui.component

import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.ViewConfiguration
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.noescape.nekodeck.LocalAnimationsDisabled
import com.noescape.nekodeck.constants.MiniPlayerHeight
import com.noescape.nekodeck.constants.NavigationBarBackgroundStyle
import com.noescape.nekodeck.constants.NavigationBarHeight
import com.noescape.nekodeck.constants.NavigationBarHorizontalPadding
import com.noescape.nekodeck.constants.NavigationBarMaxWidth
import com.noescape.nekodeck.constants.NavigationBarMode
import com.noescape.nekodeck.ui.screens.Screens
import dev.chrisbanes.haze.HazeState
import kotlin.math.roundToInt

private val InlineTabSize = 48.dp
private val InlineTabGap = 8.dp

@Composable
internal fun InlinePlayerDock(
    collapseFraction: () -> Float,
    pureBlack: Boolean,
    backgroundStyle: NavigationBarBackgroundStyle,
    hazeState: HazeState,
    isSelected: (Screens) -> Boolean,
    onItemClick: (Screens, Boolean) -> Unit,
    player: @Composable (Modifier, Boolean) -> Unit,
) {
    val compact by remember(collapseFraction) { derivedStateOf { collapseFraction() > 0.5f } }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(MiniPlayerHeight)
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)),
    ) {
        player(
            Modifier.layout { measurable, constraints ->
                val side = ((InlineTabSize + InlineTabGap).toPx() * collapseFraction()).roundToInt()
                val placeable = measurable.measure(constraints.offset(horizontal = -2 * side))
                layout(placeable.width + 2 * side, placeable.height) {
                    placeable.placeRelative(side, 0)
                }
            },
            compact,
        )
        if (compact) {
            val colors = MaterialTheme.colorScheme
            val isDark = pureBlack || colors.surface.luminance() < 0.5f
            for (screen in InlineTabs) {
                val selected = isSelected(screen)
                NekoDeckDockSurface(
                    backgroundStyle = backgroundStyle,
                    hazeState = hazeState,
                    shape = CapsuleShape,
                    pureBlack = pureBlack,
                    isDark = isDark,
                    modifier = Modifier
                        .align(if (screen == Screens.Home) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(horizontal = NavigationBarHorizontalPadding)
                        .size(InlineTabSize)
                        .graphicsLayer {
                            alpha = ((collapseFraction() - 0.5f) * 2f).coerceIn(0f, 1f)
                            scaleX = 0.86f + 0.14f * alpha
                            scaleY = scaleX
                        }
                        .clip(CapsuleShape)
                        .selectable(selected = selected, role = Role.Tab) { onItemClick(screen, selected) },
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(if (selected) screen.iconIdActive else screen.iconIdInactive),
                            contentDescription = stringResource(screen.titleId),
                            tint = if (selected) colors.onSurface else colors.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }
}

private val InlineTabs = listOf(Screens.Home, Screens.Search)
private val DockInset = 4.dp
private val CapsuleShape = RoundedCornerShape(percent = 50)
private val GlassEdgeWidth = 0.5.dp
private val GlassEdgeColor = Color.White.copy(alpha = 0.14f)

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
    val appleMusicMode = navigationBarMode == NavigationBarMode.APPLE_MUSIC
    val surfaceStyle = if (appleMusicMode) NavigationBarBackgroundStyle.GLASS else backgroundStyle
    val colorScheme = MaterialTheme.colorScheme
    val isDark = pureBlack || colorScheme.surface.luminance() < 0.5f
    val reducedMotion = LocalAnimationsDisabled.current

    val selectedIndex = items.indexOfFirst(isSelected)
    val scope = rememberCoroutineScope()
    val pillMotion =
        remember(items) {
            GlassPillMotion(scope = scope, initialIndex = selectedIndex.coerceAtLeast(0))
        }
    pillMotion.reduceMotion = reducedMotion

    LaunchedEffect(selectedIndex, pillMotion) {
        if (selectedIndex >= 0) {
            pillMotion.animateTo(selectedIndex)
        }
    }

    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current
    val view = LocalView.current
    val currentIsSelected by rememberUpdatedState(isSelected)
    val currentOnItemClick by rememberUpdatedState(onItemClick)
    var rowSize by remember { mutableStateOf(IntSize.Zero) }

    val swipeToNavigate =
        if (items.size > 1) {
            Modifier.pointerInput(items, layoutDirection, view, pillMotion) {
                var slot = 0f
                var lastSlot = 0
                val lastIndex = items.lastIndex
                fun selectTab(index: Int) {
                    val target = items[index]
                    if (!currentIsSelected(target)) {
                        currentOnItemClick(target, false)
                    }
                }
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val x = if (layoutDirection == LayoutDirection.Ltr) offset.x else size.width - offset.x
                        val slotWidth = size.width.toFloat() / items.size
                        slot = (x / slotWidth - 0.5f).coerceIn(0f, lastIndex.toFloat())
                        lastSlot = slot.roundToInt()
                        pillMotion.startDrag()
                        pillMotion.dragTo(slot)
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val delta = if (layoutDirection == LayoutDirection.Ltr) dragAmount else -dragAmount
                        slot = (slot + delta * items.size / size.width).coerceIn(0f, lastIndex.toFloat())
                        pillMotion.dragTo(slot)
                        val index = slot.roundToInt()
                        if (index != lastSlot) {
                            lastSlot = index
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            selectTab(index)
                        }
                    },
                    onDragCancel = { pillMotion.release(lastSlot) },
                    onDragEnd = {
                        val target = slot.roundToInt()
                        pillMotion.release(target)
                        selectTab(target)
                    },
                )
            }
        } else {
            Modifier
        }

    val restingPillColor =
        if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.50f)
    val lensTopSpecular = Color.White.copy(alpha = if (isDark) 0.62f else 0.92f)
    val lensBottomSpecular = Color.White.copy(alpha = if (isDark) 0.24f else 0.45f)
    val lensFillTint = Color.White.copy(alpha = if (isDark) 0.20f else 0.38f)
    val growHeightPx = with(density) { PillGrowHeight.toPx() }
    val growWidthPx = with(density) { 14.dp.toPx() }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.Center,
    ) {
        if (items.isEmpty()) return@Box

        Box(
            modifier =
                Modifier
                    .widthIn(max = NavigationBarMaxWidth)
                    .fillMaxWidth()
                    .height(NavigationBarHeight)
                    .selectableGroup(),
        ) {
            NekoDeckDockSurface(
                backgroundStyle = surfaceStyle,
                hazeState = hazeState,
                shape = CapsuleShape,
                pureBlack = pureBlack,
                isDark = isDark,
                modifier = Modifier.matchParentSize(),
            ) {}

            // 2. Unclipped selection pill & magnifying liquid-glass lens (draw-phase only, 0 recomposition).
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(DockInset)
                        .onSizeChanged { size ->
                            rowSize = size
                            if (items.isNotEmpty()) {
                                pillMotion.stepDp = with(density) { (size.width.toFloat() / items.size).toDp().value }
                            }
                        }.drawWithCache {
                            val slotWidth = size.width / items.size
                            val slotHeight = size.height
                            val restFill = restingPillColor
                            val glassBorderStroke = Stroke(width = 1.dp.toPx())
                            val innerRadius = (NavigationBarHeight / 2 - DockInset).toPx()
                            onDrawBehind {
                                if (selectedIndex < 0 && pillMotion.isFlat) return@onDrawBehind
                                val pos = pillMotion.position.coerceIn(0f, items.lastIndex.toFloat())
                                val slot = if (layoutDirection == LayoutDirection.Rtl) items.lastIndex - pos else pos
                                val liftX = pillMotion.liftX
                                val liftY = pillMotion.liftY
                                val dev = pillMotion.deviation
                                val glass = pillMotion.glassPresence

                                // Interpolate from rest slot size to lifted magnifying lens size, then apply squash/stretch.
                                val baseW = slotWidth + growWidthPx * liftX
                                val baseH = slotHeight + growHeightPx * liftY
                                val drawW = (baseW * (1f + dev)).coerceAtLeast(slotHeight * 0.6f)
                                val drawH = (baseH * (1f - dev)).coerceAtLeast(slotHeight * 0.6f)
                                val centerX = slot * slotWidth + slotWidth * 0.5f
                                val centerY = slotHeight * 0.5f
                                val topLeft = Offset(centerX - drawW * 0.5f, centerY - drawH * 0.5f)
                                val radius = minOf(drawH * 0.5f, innerRadius)
                                val corner = CornerRadius(radius, radius)

                                // Resting flat translucent pill.
                                drawRoundRect(
                                    color = restFill.copy(alpha = restFill.alpha * (1f - glass * 0.35f)),
                                    topLeft = topLeft,
                                    size = Size(drawW, drawH),
                                    cornerRadius = corner,
                                )

                                // Lifted magnifying glossy glass droplet overlay while travelling or scrubbing.
                                if (glass > 0.01f) {
                                    drawRoundRect(
                                        brush =
                                            Brush.verticalGradient(
                                                0f to lensTopSpecular.copy(alpha = lensTopSpecular.alpha * 0.45f * glass),
                                                0.48f to lensFillTint.copy(alpha = lensFillTint.alpha * glass),
                                                1f to lensBottomSpecular.copy(alpha = lensBottomSpecular.alpha * 0.35f * glass),
                                                startY = topLeft.y,
                                                endY = topLeft.y + drawH,
                                            ),
                                        topLeft = topLeft,
                                        size = Size(drawW, drawH),
                                        cornerRadius = corner,
                                    )
                                    drawRoundRect(
                                        brush =
                                            Brush.linearGradient(
                                                0f to lensTopSpecular.copy(alpha = lensTopSpecular.alpha * glass),
                                                0.42f to Color.Transparent,
                                                1f to lensBottomSpecular.copy(alpha = lensBottomSpecular.alpha * glass),
                                                start = topLeft,
                                                end = Offset(topLeft.x + drawW, topLeft.y + drawH),
                                            ),
                                        topLeft = topLeft,
                                        size = Size(drawW, drawH),
                                        cornerRadius = corner,
                                        style = glassBorderStroke,
                                    )
                                }
                            }
                        }.then(swipeToNavigate),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    items.forEach { screen ->
                        key(screen.route) {
                            val selected = isSelected(screen)
                            NekoDeckNavigationItem(
                                screen = screen,
                                selected = selected,
                                onClick = rememberNavigationItemClick(screen, selected, onItemClick, onSearchItemDoubleClick),
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun Modifier.floatingSurface(shape: Shape, raised: Boolean): Modifier =
    shadow(
        elevation = if (raised) 10.dp else 6.dp,
        shape = shape,
        clip = true,
        ambientColor = Color.Black.copy(alpha = 0.22f),
        spotColor = Color.Black.copy(alpha = 0.20f),
    )

@Composable
private fun NekoDeckDockSurface(
    backgroundStyle: NavigationBarBackgroundStyle,
    hazeState: HazeState,
    shape: Shape,
    pureBlack: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val topRim = Color.White.copy(alpha = if (isDark) 0.28f else 0.72f)
    val bottomRim = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.12f)

    Box(
        modifier =
            if (backgroundStyle == NavigationBarBackgroundStyle.THEME) {
                modifier
                    .clip(shape)
                    .background(colors.surfaceContainerHigh.copy(alpha = 0.94f))
                    .border(GlassEdgeWidth, GlassEdgeColor, shape)
            } else {
                modifier.floatingSurface(shape, raised = pureBlack)
            }.drawWithCache {
                val outline = shape.createOutline(size, layoutDirection, this)
                val rimBrush =
                    Brush.linearGradient(
                        0f to topRim,
                        0.45f to Color.Transparent,
                        1f to bottomRim,
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    )
                val stroke = Stroke(width = 0.75.dp.toPx())
                onDrawWithContent {
                    drawContent()
                    drawOutline(outline = outline, brush = rimBrush, style = stroke)
                }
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
