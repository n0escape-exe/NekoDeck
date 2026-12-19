/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.noescape.nekodeck.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.noescape.nekodeck.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun buildTypography(fontFamily: FontFamily): Typography {
    fun style(size: Int, lineHeight: Int, weight: FontWeight, tracking: Double = 0.0) =
        TextStyle(
            fontFamily = fontFamily,
            fontSize = size.sp,
            lineHeight = lineHeight.sp,
            fontWeight = weight,
            letterSpacing = tracking.sp,
        )

    val displayLarge = style(54, 60, FontWeight.Bold, -1.4)
    val displayMedium = style(42, 48, FontWeight.Bold, -1.0)
    val displaySmall = style(34, 40, FontWeight.Bold, -0.7)
    val headlineLarge = style(30, 36, FontWeight.SemiBold, -0.5)
    val headlineMedium = style(26, 32, FontWeight.SemiBold, -0.4)
    val headlineSmall = style(22, 28, FontWeight.SemiBold, -0.3)
    val titleLarge = style(20, 26, FontWeight.SemiBold, -0.2)
    val titleMedium = style(16, 22, FontWeight.SemiBold)
    val titleSmall = style(14, 20, FontWeight.SemiBold)
    val bodyLarge = style(16, 23, FontWeight.Normal, 0.1)
    val bodyMedium = style(14, 20, FontWeight.Normal, 0.15)
    val bodySmall = style(12, 16, FontWeight.Normal, 0.2)
    val labelLarge = style(14, 20, FontWeight.SemiBold, 0.1)
    val labelMedium = style(12, 16, FontWeight.SemiBold, 0.25)
    val labelSmall = style(11, 15, FontWeight.SemiBold, 0.35)

    return Typography(
        displayLarge = displayLarge,
        displayMedium = displayMedium,
        displaySmall = displaySmall,
        headlineLarge = headlineLarge,
        headlineMedium = headlineMedium,
        headlineSmall = headlineSmall,
        titleLarge = titleLarge,
        titleMedium = titleMedium,
        titleSmall = titleSmall,
        bodyLarge = bodyLarge,
        bodyMedium = bodyMedium,
        bodySmall = bodySmall,
        labelLarge = labelLarge,
        labelMedium = labelMedium,
        labelSmall = labelSmall,
        displayLargeEmphasized = displayLarge,
        displayMediumEmphasized = displayMedium,
        displaySmallEmphasized = displaySmall,
        headlineLargeEmphasized = headlineLarge.copy(fontWeight = FontWeight.Bold),
        headlineMediumEmphasized = headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmallEmphasized = headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLargeEmphasized = titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMediumEmphasized = titleMedium.copy(fontWeight = FontWeight.Bold),
        titleSmallEmphasized = titleSmall.copy(fontWeight = FontWeight.Bold),
        bodyLargeEmphasized = bodyLarge.copy(fontWeight = FontWeight.SemiBold),
        bodyMediumEmphasized = bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        bodySmallEmphasized = bodySmall.copy(fontWeight = FontWeight.SemiBold),
        labelLargeEmphasized = labelLarge.copy(fontWeight = FontWeight.Bold),
        labelMediumEmphasized = labelMedium.copy(fontWeight = FontWeight.Bold),
        labelSmallEmphasized = labelSmall.copy(fontWeight = FontWeight.Bold),
    )
}

val AppFontFamily =
    FontFamily(
        Font(
            resId = R.font.nunito_sans,
            weight = FontWeight.Normal,
            style = FontStyle.Normal,
            variationSettings = FontVariation.Settings(FontVariation.weight(400)),
        ),
        Font(
            resId = R.font.nunito_sans,
            weight = FontWeight.Medium,
            style = FontStyle.Normal,
            variationSettings = FontVariation.Settings(FontVariation.weight(500)),
        ),
        Font(
            resId = R.font.nunito_sans,
            weight = FontWeight.SemiBold,
            style = FontStyle.Normal,
            variationSettings = FontVariation.Settings(FontVariation.weight(600)),
        ),
        Font(
            resId = R.font.nunito_sans,
            weight = FontWeight.Bold,
            style = FontStyle.Normal,
            variationSettings = FontVariation.Settings(FontVariation.weight(700)),
        ),
        Font(
            resId = R.font.nunito_sans_italic,
            weight = FontWeight.Normal,
            style = FontStyle.Italic,
            variationSettings = FontVariation.Settings(FontVariation.weight(400)),
        ),
        Font(
            resId = R.font.nunito_sans_italic,
            weight = FontWeight.Medium,
            style = FontStyle.Italic,
            variationSettings = FontVariation.Settings(FontVariation.weight(500)),
        ),
        Font(
            resId = R.font.nunito_sans_italic,
            weight = FontWeight.SemiBold,
            style = FontStyle.Italic,
            variationSettings = FontVariation.Settings(FontVariation.weight(600)),
        ),
        Font(
            resId = R.font.nunito_sans_italic,
            weight = FontWeight.Bold,
            style = FontStyle.Italic,
            variationSettings = FontVariation.Settings(FontVariation.weight(700)),
        ),
    )

val DisplayFontFamily =
    FontFamily(
        Font(
            resId = R.font.fredoka,
            weight = FontWeight.Normal,
            variationSettings = FontVariation.Settings(FontVariation.weight(400)),
        ),
        Font(
            resId = R.font.fredoka,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(500)),
        ),
        Font(
            resId = R.font.fredoka,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(600)),
        ),
        Font(
            resId = R.font.fredoka,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(700)),
        ),
    )

val LyricsFontFamily = FontFamily(Font(R.font.sfprodisplaybold))
val AppTypography = buildTypography(AppFontFamily)
val SystemTypography = buildTypography(FontFamily.Default)

fun typographyFor(fontFamily: FontFamily) = buildTypography(fontFamily)

fun TextStyle.withTabularNumbers(): TextStyle = copy(fontFeatureSettings = "tnum")
