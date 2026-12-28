package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Computes effective glass opacity respecting the user transparency slider
 * while keeping maximized cards readable and avoiding completely invisible panes.
 */
internal fun effectiveGlassAlpha(
    cardOpacity: Float,
    isMaximized: Boolean = false
): Float {
    val safeOpacity = cardOpacity.coerceIn(0f, 1f)
    return if (isMaximized) {
        maxOf(safeOpacity, 0.86f)
    } else {
        // Blend into a subtle frosted film even near 0% so crystal edges remain legible.
        safeOpacity
    }
}

/**
 * Gradient border evoking beveled automotive glass edges catching ambient light
 * at the top-left corner and tinted with the active accent color on the bottom-right.
 */
@Composable
fun veloGlassBorderStroke(
    accentColor: Color = MaterialTheme.colorScheme.primary,
    outlineColor: Color = MaterialTheme.colorScheme.outline,
    secondaryColor: Color = MaterialTheme.colorScheme.secondary,
    errorColor: Color = MaterialTheme.colorScheme.error,
    isLightSurface: Boolean = MaterialTheme.colorScheme.surface.luminance() > 0.5f,
    isNeonAccent: Boolean = false,
    isMoving: Boolean = false,
    isResizing: Boolean = false,
    isDropBlocked: Boolean = false,
    cardOpacity: Float = 0.58f
): BorderStroke {
    val width: Dp = when {
        isMoving || isResizing -> 2.dp
        isNeonAccent -> 1.4.dp
        else -> 1.dp
    }
    if (isMoving && isDropBlocked) return BorderStroke(width, errorColor)
    if (isMoving) return BorderStroke(width, secondaryColor)
    if (isResizing) return BorderStroke(width, accentColor)

    val sheenBoost = (0.65f + 0.35f * (1f - cardOpacity.coerceIn(0f, 1f))).coerceIn(0.65f, 1f)
    val topLeftHighlight = if (isLightSurface) {
        Color.White.copy(alpha = (0.85f * sheenBoost).coerceIn(0.45f, 0.92f))
    } else if (isNeonAccent) {
        lerp(Color.White, accentColor, 0.42f).copy(alpha = (0.72f * sheenBoost).coerceIn(0.45f, 0.85f))
    } else {
        Color.White.copy(alpha = (0.34f * sheenBoost).coerceIn(0.20f, 0.42f))
    }

    val midEdge = if (isLightSurface) {
        lerp(Color.White, outlineColor, 0.45f).copy(alpha = 0.60f)
    } else if (isNeonAccent) {
        accentColor.copy(alpha = 0.36f)
    } else {
        Color.White.copy(alpha = 0.11f)
    }

    val bottomRightEdge = if (isLightSurface) {
        outlineColor.copy(alpha = 0.72f)
    } else if (isNeonAccent) {
        accentColor.copy(alpha = 0.68f)
    } else {
        lerp(outlineColor, accentColor, 0.28f).copy(alpha = 0.55f)
    }

    return BorderStroke(
        width = width,
        brush = Brush.linearGradient(
            colors = listOf(topLeftHighlight, midEdge, bottomRightEdge)
        )
    )
}

/**
 * Draws a crisp multi-layer frosted crystal backdrop behind card contents without
 * blurring child text, icons, gauges, or maps. Works identically on API 24+.
 */
fun Modifier.veloGlassBackdrop(
    baseColor: Color,
    cardOpacity: Float,
    accentColor: Color,
    shape: Shape = RoundedCornerShape(22.dp),
    isMaximized: Boolean = false,
    isNeonAccent: Boolean = false,
    cornerRadiusDp: Dp = 22.dp
): Modifier = this
    .clip(shape)
    .drawWithCache {
        val alpha = effectiveGlassAlpha(cardOpacity = cardOpacity, isMaximized = isMaximized)
        val isLight = baseColor.luminance() > 0.5f

        // Frosted fill with slight thickness difference from top-left to bottom-right
        val topLeftTint = if (isLight) {
            lerp(baseColor, Color.White, 0.35f).copy(alpha = (alpha + 0.08f).coerceIn(0.10f, 0.96f))
        } else {
            val lift = if (isNeonAccent) lerp(Color.White, accentColor, 0.35f) else Color.White
            lerp(baseColor, lift, if (isNeonAccent) 0.11f else 0.08f)
                .copy(alpha = (alpha + 0.06f).coerceIn(0.08f, 0.94f))
        }
        val centerTint = baseColor.copy(alpha = alpha.coerceIn(0.05f, 0.92f))
        val bottomRightTint = if (isLight) {
            lerp(baseColor, accentColor, 0.07f).copy(alpha = (alpha + 0.04f).coerceIn(0.08f, 0.95f))
        } else {
            lerp(baseColor, accentColor, if (isNeonAccent) 0.09f else 0.05f)
                .copy(alpha = (alpha + 0.10f).coerceIn(0.10f, 0.96f))
        }

        val glassBodyBrush = Brush.linearGradient(
            colors = listOf(topLeftTint, centerTint, bottomRightTint),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )

        // Overhead specular reflection band giving unmistakable curved-glass depth
        val sheenPeakAlpha = if (isLight) {
            (0.42f * (0.5f + 0.5f * alpha)).coerceIn(0.18f, 0.45f)
        } else {
            (0.14f + 0.05f * (1f - alpha)).coerceIn(0.10f, 0.20f)
        }
        val topSheenBrush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = sheenPeakAlpha),
                Color.White.copy(alpha = sheenPeakAlpha * 0.28f),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.40f
        )

        // Subtle inner accent refraction glow in the bottom-right corner
        val glowRadius = maxOf(size.width, size.height) * 0.65f
        val cornerGlowBrush = Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = if (isNeonAccent) 0.14f else 0.07f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.92f, size.height * 0.94f),
            radius = glowRadius.coerceAtLeast(1f)
        )

        // Delicate crisp inner glass rim
        val insetPx = 1.dp.toPx()
        val radiusPx = (cornerRadiusDp.toPx() - insetPx).coerceAtLeast(0f)
        val innerRimBrush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isLight) 0.65f else 0.20f),
                Color.Transparent,
                accentColor.copy(alpha = if (isNeonAccent) 0.18f else 0.08f)
            ),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
        val innerStroke = Stroke(width = 0.85.dp.toPx())

        onDrawBehind {
            drawRect(brush = glassBodyBrush)
            drawRect(brush = topSheenBrush)
            drawRect(brush = cornerGlowBrush)
            if (size.width > insetPx * 2f && size.height > insetPx * 2f) {
                drawRoundRect(
                    brush = innerRimBrush,
                    topLeft = Offset(insetPx, insetPx),
                    size = Size(size.width - insetPx * 2f, size.height - insetPx * 2f),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    style = innerStroke
                )
            }
        }
    }
