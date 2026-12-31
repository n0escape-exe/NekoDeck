package com.noescape.nekodeck.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlin.math.abs
import kotlin.random.Random

class LensGlassWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        provideContent {
            LensGlassWidgetContent(context)
        }
    }
}

@Composable
private fun LensGlassWidgetContent(context: Context) {
    val state = currentState<Preferences>().toWidgetPlaybackState(context)
    val accentInt = state.dominantColor ?: Color.rgb(184, 214, 255)
    val progress = state.playbackPosition.coerceIn(0f, 1f)
    val glassBg = renderLensWidgetGlass(accentInt)
    val waveformBmp = renderLensWaveformBar(state.title.hashCode(), progress, accentInt)

    WidgetTheme(state.dominantColor) { palette ->
        Box(
            modifier =
                GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(28.dp)
                    .clickable(openArchiveTuneAction(context)),
        ) {
            Image(
                provider = ImageProvider(glassBg),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxSize(),
            )

            Column(
                modifier =
                    GlanceModifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WidgetArtwork(
                        artPath = state.artPath,
                        context = context,
                        contentDescription = null,
                        targetSize = 62.dp,
                        cornerRadius = 16.dp,
                        palette = palette,
                        modifier = GlanceModifier.size(62.dp),
                        circular = false,
                    )
                    Spacer(GlanceModifier.width(14.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = state.title.ifBlank { "NekoDeck" },
                            maxLines = 1,
                            style =
                                TextStyle(
                                    color = ColorProvider(androidx.compose.ui.graphics.Color.White),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                        )
                        Spacer(GlanceModifier.height(2.dp))
                        Text(
                            text = state.artist.ifBlank { "Tap to play" },
                            maxLines = 1,
                            style =
                                TextStyle(
                                    color = ColorProvider(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.65f)),
                                    fontSize = 12.sp,
                                ),
                        )
                    }
                    if (state.isAvailable) {
                        Spacer(GlanceModifier.width(8.dp))
                        WidgetPlayPauseButton(state, palette, context)
                    }
                }

                Spacer(GlanceModifier.height(12.dp))

                // Refractive optical waveform bar rendered natively as a crisp bitmap
                Image(
                    provider = ImageProvider(waveformBmp),
                    contentDescription = "Progress waveform",
                    contentScale = ContentScale.FillBounds,
                    modifier = GlanceModifier.fillMaxWidth().height(28.dp),
                )

                if (state.isAvailable) {
                    Spacer(GlanceModifier.height(6.dp))
                    WidgetTransportControls(
                        state = state,
                        palette = palette,
                        context = context,
                        modifier = GlanceModifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

private fun renderLensWidgetGlass(accentInt: Int): Bitmap {
    val w = 640
    val h = 300
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val rect = RectF(2f, 2f, w - 2f, h - 2f)
    val r = 56f

    // Deep smoked translucent base
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f,
            0f,
            w.toFloat(),
            h.toFloat(),
            intArrayOf(
                Color.argb(232, 22, 18, 24),
                Color.argb(242, 12, 11, 16),
                Color.argb(248, 8, 7, 11),
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRoundRect(rect, r, r, fill)

    // Upper-left radial album-art ambient glow
    val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            w * 0.16f,
            h * 0.22f,
            w * 0.62f,
            intArrayOf(
                ColorUtils.setAlphaComponent(accentInt, 118),
                ColorUtils.setAlphaComponent(accentInt, 28),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRoundRect(rect, r, r, glow)

    // Top diagonal Liquid Glass sheen
    val sheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f,
            0f,
            w.toFloat(),
            h * 0.6f,
            intArrayOf(Color.argb(38, 255, 255, 255), Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRoundRect(rect, r, r, sheen)

    // Subtle cyan/rose chromatic dispersion edge
    val cyan = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.4f
        color = Color.argb(72, 92, 210, 255)
    }
    val rose = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.4f
        color = Color.argb(66, 255, 112, 138)
    }
    canvas.drawRoundRect(RectF(1f, 2f, w - 3f, h - 2f), r, r, cyan)
    canvas.drawRoundRect(RectF(3f, 2f, w - 1f, h - 2f), r, r, rose)

    // Specular 1px white bevel border
    val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.2f
        shader = LinearGradient(
            0f,
            0f,
            w.toFloat(),
            h.toFloat(),
            intArrayOf(Color.argb(175, 255, 255, 255), Color.argb(46, 255, 255, 255), Color.argb(95, 255, 255, 255)),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRoundRect(rect, r, r, rim)
    return bmp
}

private fun renderLensWaveformBar(seed: Int, progress: Float, accentInt: Int): Bitmap {
    val w = 560
    val h = 56
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val capRect = RectF(1f, 3f, w - 1f, h - 3f)
    val capR = capRect.height() / 2f

    // Glass capsule background
    val capFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(42, 255, 255, 255) }
    canvas.drawRoundRect(capRect, capR, capR, capFill)

    val bars = 40
    val padX = 18f
    val innerW = w - padX * 2f
    val gap = 4.5f
    val barW = ((innerW - gap * (bars - 1)) / bars).coerceAtLeast(3f)
    val rng = Random(seed)
    val playheadX = padX + innerW * progress
    val lensHalf = 26f
    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val rect = RectF()

    for (i in 0 until bars) {
        val edge = 1f - (abs(i - (bars - 1) / 2f) / (bars / 2f)) * 0.28f
        val amp = (0.24f + rng.nextFloat() * 0.72f) * edge
        val cx = padX + i * (barW + gap) + barW / 2f
        val dist = abs(cx - playheadX)
        val lf = (1f - (dist / lensHalf)).coerceIn(0f, 1f)
        val bh = (h * 0.62f * amp * (1f + 0.26f * lf)).coerceIn(6f, h - 10f)
        val bw = barW * (1f + 0.28f * lf)
        val played = cx <= playheadX
        barPaint.color =
            when {
                lf > 0.35f -> Color.WHITE
                played -> ColorUtils.setAlphaComponent(Color.WHITE, 232)
                else -> Color.argb(72, 255, 255, 255)
            }
        rect.set(cx - bw / 2f, (h - bh) / 2f, cx + bw / 2f, (h + bh) / 2f)
        canvas.drawRoundRect(rect, bw / 2f, bw / 2f, barPaint)
    }

    // Refractive playhead lens with cyan/rose dispersion
    val lx = (playheadX - lensHalf).coerceAtLeast(4f)
    val lw = (lensHalf * 2f).coerceAtMost(w - lx - 4f)
    val lr = RectF(lx, 4f, lx + lw, h - 4f)
    val cyan = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.argb(120, 92, 210, 255)
    }
    val rose = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.argb(120, 255, 112, 138)
    }
    val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.8f
        color = ColorUtils.blendARGB(Color.WHITE, accentInt, 0.25f)
    }
    canvas.drawRoundRect(RectF(lr.left - 2f, lr.top, lr.right - 2f, lr.bottom), h / 2f, h / 2f, cyan)
    canvas.drawRoundRect(RectF(lr.left + 2f, lr.top, lr.right + 2f, lr.bottom), h / 2f, h / 2f, rose)
    canvas.drawRoundRect(lr, h / 2f, h / 2f, rim)
    return bmp
}
