package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.R
import com.example.ui.theme.SixtyTheme

/**
 * Transparent layered-landscape brand emblem rendered directly on the active surface.
 * Adds a delicate rose-and-teal glow in dark mode so the emblem stands out softly.
 */
@Composable
fun SixtyRibbonEmblem(
    modifier: Modifier = Modifier,
    lightOnDark: Boolean = false,
    progress: Float = 1f,
    showBorder: Boolean = false
) {
    val isDarkSurface = SixtyTheme.colors.isDark && !lightOnDark
    Box(
        modifier = modifier.semantics {
            contentDescription = "Daily Tasks logo"
        },
        contentAlignment = Alignment.Center
    ) {
        if (isDarkSurface) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFD14A82).copy(alpha = 0.22f),
                            Color(0xFF1BB89A).copy(alpha = 0.12f),
                            Color.Transparent
                        )
                    )
                )
            }
        }
        Image(
            painter = painterResource(id = R.drawable.ic_octopus_transparent),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}
