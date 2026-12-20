package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Draws a soft, multi-layered neon outer halo behind a rounded component.
 * Uses layered translucent rounded strokes/fills so it renders crisply across
 * all Android API levels (24+) without requiring RenderEffect blur.
 *
 * Always place this modifier BEFORE `.clip(...)` so the glow extends outside
 * the component's bounds.
 */
fun Modifier.neonGlow(
    color: Color,
    cornerRadius: Dp = 20.dp,
    spread: Dp = 10.dp,
    intensity: Float = 1f,
    enabled: Boolean = true
): Modifier {
    if (!enabled) return this
    val clamped = intensity.coerceIn(0f, 1.5f)
    return this.drawBehind {
        val radiusPx = cornerRadius.toPx()
        val spreadPx = spread.toPx()
        val layers = 4
        for (i in layers downTo 1) {
            val fraction = i.toFloat() / layers.toFloat()
            val expand = spreadPx * fraction
            val alpha = (0.20f * (1f - fraction * 0.72f) * clamped).coerceIn(0f, 0.42f)
            drawRoundRect(
                color = color.copy(alpha = alpha),
                topLeft = Offset(-expand, -expand),
                size = Size(size.width + expand * 2f, size.height + expand * 2f),
                cornerRadius = CornerRadius(radiusPx + expand, radiusPx + expand)
            )
        }
    }
}

/**
 * Draws a crisp dual-color neon outer glow using [startColor] and [endColor].
 * Always place BEFORE `.clip(...)`.
 */
fun Modifier.neonGradientGlow(
    startColor: Color,
    endColor: Color,
    cornerRadius: Dp = 20.dp,
    spread: Dp = 10.dp,
    intensity: Float = 1f,
    enabled: Boolean = true
): Modifier {
    if (!enabled) return this
    val clamped = intensity.coerceIn(0f, 1.5f)
    return this.drawBehind {
        val radiusPx = cornerRadius.toPx()
        val spreadPx = spread.toPx()
        val layers = 4
        for (i in layers downTo 1) {
            val fraction = i.toFloat() / layers.toFloat()
            val expand = spreadPx * fraction
            val alpha = (0.24f * (1f - fraction * 0.74f) * clamped).coerceIn(0f, 0.46f)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(
                        startColor.copy(alpha = alpha),
                        endColor.copy(alpha = alpha)
                    ),
                    startX = -expand,
                    endX = size.width + expand
                ),
                topLeft = Offset(-expand, -expand),
                size = Size(size.width + expand * 2f, size.height + expand * 2f),
                cornerRadius = CornerRadius(radiusPx + expand, radiusPx + expand)
            )
        }
    }
}

/**
 * Draws a bright glowing hairline rim around a rounded box.
 */
fun Modifier.neonStrokeGlow(
    brush: Brush,
    cornerRadius: Dp = 20.dp,
    strokeWidth: Dp = 1.5.dp,
    enabled: Boolean = true
): Modifier {
    if (!enabled) return this
    return this.drawBehind {
        val strokePx = strokeWidth.toPx()
        val radiusPx = cornerRadius.toPx()
        drawRoundRect(
            brush = brush,
            topLeft = Offset(strokePx / 2f, strokePx / 2f),
            size = Size(size.width - strokePx, size.height - strokePx),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(width = strokePx)
        )
    }
}

/**
 * Ambient radial neon glow orbs rendered behind the Midnight Violet background
 * in Neon Pastel mode for a dreamy cyber-pop atmosphere.
 */
@Composable
fun NeonAmbientBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Top-left Bubblegum Pink bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFF9EEA).copy(alpha = 0.24f),
                    Color(0xFFFF9EEA).copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(w * 0.14f, h * 0.10f),
                radius = w * 0.85f
            ),
            radius = w * 0.85f,
            center = Offset(w * 0.14f, h * 0.10f)
        )

        // Mid-right Electric Lavender bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFC9A0FF).copy(alpha = 0.22f),
                    Color(0xFFC9A0FF).copy(alpha = 0.07f),
                    Color.Transparent
                ),
                center = Offset(w * 0.92f, h * 0.42f),
                radius = w * 0.90f
            ),
            radius = w * 0.90f,
            center = Offset(w * 0.92f, h * 0.42f)
        )

        // Bottom-left Neon Aqua bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFA5F3FF).copy(alpha = 0.20f),
                    Color(0xFFA5F3FF).copy(alpha = 0.06f),
                    Color.Transparent
                ),
                center = Offset(w * 0.18f, h * 0.88f),
                radius = w * 0.80f
            ),
            radius = w * 0.80f,
            center = Offset(w * 0.18f, h * 0.88f)
        )
    }
}
