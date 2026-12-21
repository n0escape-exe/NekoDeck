/*
 * NekoDeck (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package com.noescape.nekodeck.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring

internal object NekoMotion {
    const val BackdropCrossfadeMs = 300
    const val ContourShimmerDurationMs = 5000

    fun <T> navigationSpring() = spring<T>(dampingRatio = 1.0f, stiffness = 273f)

    fun <T> sharedElementSpring() = spring<T>(dampingRatio = 0.825f, stiffness = 158f)

    fun <T> settleSpring() = spring<T>(dampingRatio = 0.85f, stiffness = 439f)

    fun <T> sheetSpring() =
        spring<T>(
            dampingRatio = 0.92f,
            stiffness = 171f,
        )

    fun <T> smoothSpring() =
        spring<T>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 224f,
        )

    fun <T> coverSpring() =
        spring<T>(
            dampingRatio = 0.72f,
            stiffness = 304f,
        )

    fun <T> buttonSpring() =
        spring<T>(
            dampingRatio = 0.78f,
            stiffness = 685f,
        )

    fun <T> glowSpring() =
        spring<T>(
            dampingRatio = 0.88f,
            stiffness = 247f,
        )

    fun <T> dockLiftSpring() =
        spring<T>(
            dampingRatio = 0.65f,
            stiffness = 322f,
        )

    fun <T> dockScrubSpring() =
        spring<T>(
            dampingRatio = 0.82f,
            stiffness = 584f,
        )

    fun <T> pressSpring() =
        spring<T>(
            dampingRatio = 0.76f,
            stiffness = 987f,
        )

    fun <T> iconPopSpring() =
        spring<T>(
            dampingRatio = 0.56f,
            stiffness = 380f,
        )

    fun <T> colorOsFluidSpring() =
        spring<T>(
            dampingRatio = 0.96f,
            stiffness = 360f,
        )

    fun <T> colorOsBounceSpring() =
        spring<T>(
            dampingRatio = 0.72f,
            stiffness = 420f,
        )

    fun <T> colorOsSheetSpring() =
        spring<T>(
            dampingRatio = 0.94f,
            stiffness = 240f,
        )

    fun <T> colorOsPressSpring() =
        spring<T>(
            dampingRatio = 0.84f,
            stiffness = 780f,
        )
}

internal fun <T> colorOsOpenSpring() = spring<T>(dampingRatio = 0.96f, stiffness = 360f)
