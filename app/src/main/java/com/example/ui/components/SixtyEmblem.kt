package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.SixtyTheme

/**
 * Canonical Material You "6ty" geometric monoline paths mapped into a (w, h) box
 * (matching res/drawable/ic_launcher_foreground.xml, ic_launcher_monochrome.xml,
 * and ic_notification_6ty.xml verbatim).
 */
internal class SixtyMonogramPaths {
    val six = Path()
    val tStem = Path()
    val tBar = Path()
    val yLeft = Path()
    val yRight = Path()

    fun populate(width: Float, height: Float) {
        val scale = minOf(width / 100f, height / 56f)
        val ox = (width - 100f * scale) * 0.5f
        val oy = (height - 56f * scale) * 0.5f

        fun tx(x: Float) = x * scale + ox
        fun ty(y: Float) = y * scale + oy

        six.reset()
        six.moveTo(tx(29f), ty(8f))
        six.cubicTo(tx(16f), ty(5f), tx(6.5f), ty(14f), tx(6.5f), ty(27f))
        six.cubicTo(tx(6.5f), ty(35f), tx(12f), ty(40f), tx(20f), ty(40f))
        six.cubicTo(tx(28f), ty(40f), tx(33f), ty(35f), tx(33f), ty(28.5f))
        six.cubicTo(tx(33f), ty(22f), tx(28f), ty(17.5f), tx(20.5f), ty(17.5f))
        six.cubicTo(tx(14f), ty(17.5f), tx(9f), ty(21f), tx(7f), ty(26f))

        tStem.reset()
        tStem.moveTo(tx(50f), ty(8f))
        tStem.lineTo(tx(50f), ty(32f))
        tStem.cubicTo(tx(50f), ty(37.5f), tx(53.5f), ty(40f), tx(59f), ty(40f))
        tStem.lineTo(tx(60.5f), ty(40f))

        tBar.reset()
        tBar.moveTo(tx(42.5f), ty(18.5f))
        tBar.lineTo(tx(59.5f), ty(18.5f))

        yLeft.reset()
        yLeft.moveTo(tx(69f), ty(18.5f))
        yLeft.lineTo(tx(78.5f), ty(35.5f))

        yRight.reset()
        yRight.moveTo(tx(93.5f), ty(18.5f))
        yRight.lineTo(tx(79.5f), ty(43f))
        yRight.cubicTo(tx(76.5f), ty(48.5f), tx(72f), ty(50.5f), tx(66.5f), ty(49.5f))
    }

    fun strokeWidthFor(width: Float, height: Float): Float {
        val scale = minOf(width / 100f, height / 56f)
        return 8.45f * scale
    }
}

/**
 * Clean flat tonal Material You "6ty" mark used in the Home header and anywhere
 * the brand emblem appears on light or dark surfaces.
 */
@Composable
fun SixtyRibbonEmblem(
    modifier: Modifier = Modifier,
    lightOnDark: Boolean = false,
    progress: Float = 1f
) {
    val colors = SixtyTheme.colors
    val paths = remember { SixtyMonogramPaths() }
    val pathMeasure = remember { PathMeasure() }
    val segment = remember { Path() }

    val primaryColor = if (lightOnDark) Color.White else if (colors.isDark) Color.White else CobaltAccent
    val accentColor = if (lightOnDark) Color(0xFF9CF5DE) else BrandTeal

    Canvas(
        modifier = modifier.semantics {
            contentDescription = "6ty Second Planning brand mark"
        }
    ) {
        paths.populate(size.width, size.height)
        val strokeW = paths.strokeWidthFor(size.width, size.height)
        val style = Stroke(
            width = strokeW,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val p = progress.coerceIn(0f, 1f)

        fun drawPart(source: Path, color: Color, start: Float, end: Float) {
            val sub = ((p - start) / (end - start)).coerceIn(0f, 1f)
            if (sub <= 0f) return
            if (sub >= 1f) {
                drawPath(source, color = color, style = style)
            } else {
                pathMeasure.setPath(source, false)
                segment.reset()
                pathMeasure.getSegment(0f, pathMeasure.length * sub, segment, true)
                drawPath(segment, color = color, style = style)
            }
        }

        drawPart(paths.six, primaryColor, 0.00f, 0.42f)
        drawPart(paths.tStem, primaryColor, 0.24f, 0.58f)
        drawPart(paths.yRight, primaryColor, 0.48f, 0.90f)
        drawPart(paths.tBar, accentColor, 0.36f, 0.66f)
        drawPart(paths.yLeft, accentColor, 0.56f, 1.00f)
    }
}
