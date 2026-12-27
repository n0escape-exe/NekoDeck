package com.noescape.nekodeck.desktop

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import kotlin.math.max
import kotlin.math.min

data class ArtworkColors(
    val dominant: Color = Color(0xFF1A1F2E),
    val accent: Color = Color(0xFFB8D6FF),
    val glow: Color = Color(0xFF283554),
)

object ArtworkPalette {
    fun extract(bitmap: ImageBitmap?): ArtworkColors {
        if (bitmap == null) return ArtworkColors()
        return runCatching {
            val map = bitmap.toPixelMap()
            val stepX = max(1, map.width / 24)
            val stepY = max(1, map.height / 24)

            var sumR = 0.0
            var sumG = 0.0
            var sumB = 0.0
            var count = 0

            var bestAccent: Color? = null
            var bestScore = 0f

            var y = 0
            while (y < map.height) {
                var x = 0
                while (x < map.width) {
                    val c = map[x, y]
                    if (c.alpha > 0.6f) {
                        sumR += c.red
                        sumG += c.green
                        sumB += c.blue
                        count++

                        val maxC = max(c.red, max(c.green, c.blue))
                        val minC = min(c.red, min(c.green, c.blue))
                        val sat = if (maxC > 0f) (maxC - minC) / maxC else 0f
                        val lum = 0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue
                        val score = sat * (1f - kotlin.math.abs(lum - 0.52f) * 1.4f)
                        if (score > bestScore && lum > 0.16f && lum < 0.88f) {
                            bestScore = score
                            bestAccent = c
                        }
                    }
                    x += stepX
                }
                y += stepY
            }

            if (count == 0) return ArtworkColors()

            val avgR = (sumR / count).toFloat()
            val avgG = (sumG / count).toFloat()
            val avgB = (sumB / count).toFloat()

            val dominant = Color(
                red = (avgR * 0.42f + 0.03f).coerceIn(0f, 0.34f),
                green = (avgG * 0.42f + 0.03f).coerceIn(0f, 0.34f),
                blue = (avgB * 0.42f + 0.05f).coerceIn(0f, 0.38f),
            )
            val glow = Color(
                red = (avgR * 0.72f + 0.04f).coerceIn(0f, 0.58f),
                green = (avgG * 0.72f + 0.04f).coerceIn(0f, 0.58f),
                blue = (avgB * 0.72f + 0.06f).coerceIn(0f, 0.62f),
            )
            val accentRaw = bestAccent ?: Color(avgR, avgG, avgB)
            val accent = liftForDarkSurface(accentRaw)

            ArtworkColors(dominant = dominant, accent = accent, glow = glow)
        }.getOrDefault(ArtworkColors())
    }

    private fun liftForDarkSurface(c: Color): Color {
        val lum = 0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue
        return if (lum < 0.55f) {
            val factor = (0.68f - lum).coerceIn(0f, 0.52f)
            Color(
                red = (c.red + (1f - c.red) * factor).coerceIn(0f, 1f),
                green = (c.green + (1f - c.green) * factor).coerceIn(0f, 1f),
                blue = (c.blue + (1f - c.blue) * factor).coerceIn(0f, 1f),
            )
        } else {
            c
        }
    }
}
