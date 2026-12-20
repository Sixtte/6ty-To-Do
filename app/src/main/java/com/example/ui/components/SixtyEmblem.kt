package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGlowMint
import com.example.ui.theme.BrandTeal

/**
 * Clean light-surface vector interlocking emerald/teal ribbon "6ty" mark
 * matching the attached dark-canvas 3D brand logo without any dark backdrop.
 */
@Composable
fun SixtyRibbonEmblem(
    modifier: Modifier = Modifier,
    lightOnDark: Boolean = false,
    progress: Float = 1f
) {
    Canvas(
        modifier = modifier.semantics {
            contentDescription = "6ty brand mark"
        }
    ) {
        val w = size.width
        val h = size.height
        val strokeW = h * 0.145f
        val p = progress.coerceIn(0f, 1f)

        val primaryBrush = if (lightOnDark) {
            Brush.linearGradient(
                colors = listOf(Color(0xFFFFFFFF), BrandGlowMint, BrandTeal),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(BrandGlowMint, BrandTeal, BrandEmerald),
                start = Offset(0f, h * 0.1f),
                end = Offset(w, h * 0.9f)
            )
        }

        val highlightBrush = if (lightOnDark) {
            Brush.linearGradient(
                colors = listOf(Color(0xE6FFFFFF), Color(0x994BE3B9)),
                start = Offset(0f, 0f),
                end = Offset(w, h * 0.7f)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(BrandEmerald, BrandTeal, Color(0xFF0A6658)),
                start = Offset(w * 0.2f, 0f),
                end = Offset(w * 0.8f, h)
            )
        }

        val drawStroke = Stroke(
            width = strokeW * (0.6f + 0.4f * p),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        // Ribbon "6"
        val sixPath = Path().apply {
            moveTo(w * 0.34f, h * 0.17f)
            cubicTo(w * 0.20f, h * 0.15f, w * 0.10f, h * 0.36f, w * 0.11f, h * 0.60f)
            cubicTo(w * 0.12f, h * 0.82f, w * 0.28f, h * 0.88f, w * 0.35f, h * 0.74f)
            cubicTo(w * 0.41f, h * 0.60f, w * 0.31f, h * 0.44f, w * 0.16f, h * 0.50f)
        }
        drawPath(sixPath, brush = primaryBrush, style = drawStroke, alpha = p)

        // Interlocking ribbon bridge from "6" into "t" crossbar
        val bridgePath = Path().apply {
            moveTo(w * 0.45f, h * 0.38f)
            cubicTo(w * 0.54f, h * 0.38f, w * 0.62f, h * 0.38f, w * 0.68f, h * 0.36f)
        }
        drawPath(bridgePath, brush = highlightBrush, style = Stroke(width = strokeW * 0.78f, cap = StrokeCap.Round), alpha = p)

        // Ribbon "t" stem looping into "y"
        val tyPath = Path().apply {
            moveTo(w * 0.53f, h * 0.18f)
            lineTo(w * 0.53f, h * 0.70f)
            cubicTo(w * 0.53f, h * 0.82f, w * 0.62f, h * 0.83f, w * 0.68f, h * 0.74f)
            lineTo(w * 0.68f, h * 0.40f)
        }
        drawPath(tyPath, brush = highlightBrush, style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round), alpha = p)

        // Ribbon "y" right flourish loop
        val yPath = Path().apply {
            moveTo(w * 0.88f, h * 0.38f)
            lineTo(w * 0.74f, h * 0.76f)
            cubicTo(w * 0.70f, h * 0.89f, w * 0.58f, h * 0.92f, w * 0.51f, h * 0.86f)
        }
        drawPath(yPath, brush = primaryBrush, style = Stroke(width = strokeW * 0.88f, cap = StrokeCap.Round), alpha = p)

        // Tiny emerald accent dot beside the ribbon
        drawCircle(
            color = if (lightOnDark) Color(0xFFFFFFFF) else BrandTeal,
            radius = strokeW * 0.30f * p,
            center = Offset(w * 0.88f, h * 0.21f),
            alpha = 0.88f * p
        )
        // Subtle orbit arc matching the brand mark
        val arcPath = Path().apply {
            moveTo(w * 0.08f, h * 0.44f)
            cubicTo(w * 0.05f, h * 0.25f, w * 0.17f, h * 0.10f, w * 0.31f, h * 0.08f)
        }
        drawPath(
            arcPath,
            color = if (lightOnDark) Color(0x99FFFFFF) else BrandTeal.copy(alpha = 0.45f),
            style = Stroke(width = strokeW * 0.22f, cap = StrokeCap.Round),
            alpha = p
        )
    }
}
