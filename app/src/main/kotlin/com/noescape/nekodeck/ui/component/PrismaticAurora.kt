package com.noescape.nekodeck.ui.component

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp

private const val AURORA_SHADER = """
uniform float2 size;
uniform float sweep;
uniform float bloom;
uniform float rim;
uniform float radius;
uniform float rimWidth;

float sdRoundRect(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
}

half3 spectrum(float t) {
    float3 c = 0.56 + 0.44 * cos(6.2831853 * (t + float3(0.0, 0.33, 0.67)));
    return half3(c);
}

half4 main(float2 fragCoord) {
    float2 halfSize = size * 0.5;
    float2 p = fragCoord - halfSize;
    float d = sdRoundRect(p, halfSize, radius);
    if (d > 0.0) {
        return half4(0.0);
    }
    float inner = -d;
    float x = fragCoord.x / size.x;
    float y = fragCoord.y / size.y;

    float front = mix(-0.45, 1.45, sweep);
    float dx = (x - front) / 0.34;
    float band = exp(-dx * dx);
    float edge = exp(-inner / (size.y * 0.42));
    float aurora = bloom * band * (0.35 + 0.65 * edge) * 0.85;
    half3 auroraColor = spectrum(x * 0.85 - y * 0.35 + sweep * 0.9);

    float angle = atan(p.y, p.x) / 6.2831853;
    float rimGlow = rim * exp(-inner / rimWidth);
    half3 rimColor = spectrum(angle + sweep * 0.5 + 0.15);

    float alpha = clamp(aurora + rimGlow, 0.0, 1.0);
    half3 color = min(auroraColor * aurora + rimColor * rimGlow, half3(1.0));
    return half4(color, alpha);
}
"""

private const val CHROMA_SHADER = """
uniform shader content;
uniform float amount;

half4 main(float2 coord) {
    half4 base = content.eval(coord);
    half4 red = content.eval(coord + float2(amount, 0.0));
    half4 blue = content.eval(coord - float2(amount, 0.0));
    return half4(red.r, base.g, blue.b, max(base.a, max(red.a, blue.a)));
}
"""

private val AuroraFallbackColors =
    listOf(
        Color(0xFFFF5FA2),
        Color(0xFFFFB35C),
        Color(0xFF5CC8FF),
        Color(0xFF9B7BFF),
    )

fun Modifier.prismaticAurora(
    cornerRadius: Dp,
    rimWidth: Dp,
    useShader: Boolean,
    sweep: () -> Float,
    bloom: () -> Float,
    rim: () -> Float,
): Modifier =
    composed {
        val shader =
            remember(useShader) {
                if (useShader && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) RuntimeShader(AURORA_SHADER) else null
            }
        auroraDraw(shader, cornerRadius, rimWidth, sweep, bloom, rim)
    }

private fun Modifier.auroraDraw(
    shader: Any?,
    cornerRadius: Dp,
    rimWidth: Dp,
    sweep: () -> Float,
    bloom: () -> Float,
    rim: () -> Float,
): Modifier =
    drawWithCache {
        val radiusPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
        val rimWidthPx = rimWidth.toPx()
        if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            shader as RuntimeShader
            shader.setFloatUniform("size", size.width, size.height)
            shader.setFloatUniform("radius", radiusPx)
            shader.setFloatUniform("rimWidth", rimWidthPx)
            val brush = ShaderBrush(shader)
            onDrawWithContent {
                drawContent()
                val bloomValue = bloom()
                val rimValue = rim()
                if (bloomValue < 0.003f && rimValue < 0.003f) return@onDrawWithContent
                shader.setFloatUniform("sweep", sweep())
                shader.setFloatUniform("bloom", bloomValue)
                shader.setFloatUniform("rim", rimValue)
                drawRect(brush)
            }
        } else {
            val corner = CornerRadius(radiusPx, radiusPx)
            val rimStroke = Stroke(width = rimWidthPx * 0.5f)
            val rimInset = rimStroke.width / 2f
            val rimBrush =
                Brush.sweepGradient(
                    AuroraFallbackColors + AuroraFallbackColors.first(),
                    Offset(size.width / 2f, size.height / 2f),
                )
            val bandBrush =
                Brush.horizontalGradient(
                    colors = listOf(Color.Transparent) + AuroraFallbackColors + Color.Transparent,
                    startX = 0f,
                    endX = size.width,
                )
            onDrawWithContent {
                drawContent()
                val bloomValue = bloom()
                val rimValue = rim()
                if (bloomValue >= 0.003f) {
                    val dx = size.width * (-0.45f + 1.9f * sweep()) - size.width * 0.5f
                    translate(left = dx) {
                        drawRoundRect(
                            brush = bandBrush,
                            topLeft = Offset(-dx, 0f),
                            size = size,
                            cornerRadius = corner,
                            alpha = bloomValue * 0.7f,
                        )
                    }
                }
                if (rimValue >= 0.003f) {
                    drawRoundRect(
                        brush = rimBrush,
                        topLeft = Offset(rimInset, rimInset),
                        size = Size(size.width - rimStroke.width, size.height - rimStroke.width),
                        cornerRadius = CornerRadius(radiusPx - rimInset, radiusPx - rimInset),
                        style = rimStroke,
                        alpha = rimValue,
                    )
                }
            }
        }
    }

fun Modifier.prismaticContent(
    enabled: Boolean,
    maxBlur: Dp,
    maxChroma: Dp,
    intensity: () -> Float,
): Modifier {
    if (!enabled) return this
    return when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
            composed {
                val chroma = remember { RuntimeShader(CHROMA_SHADER) }
                graphicsLayer {
                    val value = intensity()
                    renderEffect =
                        if (value < 0.01f) {
                            null
                        } else {
                            chromaticBlurEffect(chroma, maxBlur.toPx() * value, maxChroma.toPx() * value)
                        }
                }
            }
        }

        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            graphicsLayer {
                val value = intensity()
                renderEffect =
                    if (value < 0.01f) {
                        null
                    } else {
                        val radius = maxBlur.toPx() * value
                        RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.DECAL).asComposeRenderEffect()
                    }
            }
        }

        else -> {
            graphicsLayer { alpha = 1f - 0.6f * intensity() }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun chromaticBlurEffect(
    chroma: RuntimeShader,
    blurPx: Float,
    chromaPx: Float,
): androidx.compose.ui.graphics.RenderEffect {
    chroma.setFloatUniform("amount", chromaPx)
    val split = RenderEffect.createRuntimeShaderEffect(chroma, "content")
    if (blurPx < 0.5f) return split.asComposeRenderEffect()
    val blur = RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.DECAL)
    return RenderEffect.createChainEffect(split, blur).asComposeRenderEffect()
}
