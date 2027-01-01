package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SixtyTheme

/**
 * Calm translucent floating surface combining Material 3 tonal layering with subtle
 * Apple HIG edge-refraction rims and zero heavy drop shadows.
 * Any API 31+ blur is applied strictly to the backdrop layer so foreground text stays crisp.
 */
@Composable
fun CalmGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    onDarkBackdrop: Boolean = false,
    fillAlphaOverride: Float? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = SixtyTheme.colors
    val useDark = onDarkBackdrop || colors.isDark
    val fillColor = if (useDark) {
        if (onDarkBackdrop) Color(0xFF0E1328).copy(alpha = fillAlphaOverride ?: 0.72f)
        else Color(0xFF21171D).copy(alpha = fillAlphaOverride ?: 0.86f)
    } else {
        Color(0xFFFFFFFF).copy(alpha = fillAlphaOverride ?: 0.82f)
    }
    val topRim = if (useDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.92f)
    val bottomRim = if (useDark) Color.White.copy(alpha = 0.06f) else Color(0xFF755C69).copy(alpha = 0.16f)
    val rimBrush = Brush.verticalGradient(listOf(topRim, bottomRim))
    val specularColor = if (useDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.50f)

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillColor, shape)
            .border(width = 1.dp, brush = rimBrush, shape = shape),
        contentAlignment = contentAlignment
    ) {
        // Dedicated subtle specular layer behind foreground content (never blurs text/icons)
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        clip = true
                    }
                }
                .drawBehind {
                    drawLine(
                        color = specularColor,
                        start = Offset(size.width * 0.08f, 1.dp.toPx()),
                        end = Offset(size.width * 0.92f, 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                }
        )
        content()
    }
}

fun concentricCorner(outerRadius: Dp, insetPadding: Dp): Dp =
    (outerRadius - insetPadding).coerceAtLeast(8.dp)
