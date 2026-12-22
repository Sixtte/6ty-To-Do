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
 * Transparent octopus brand emblem rendered directly on the active surface.
 * In dark mode (outside the obsidian launch screen), adds a very soft cool-white radial rim glow
 * so the dark ink tentacle outlines remain sharp and readable against the dark slate canvas.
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
            contentDescription = "6ty Daily Tasks logo"
        },
        contentAlignment = Alignment.Center
    ) {
        if (isDarkSurface) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.24f),
                            Color.White.copy(alpha = 0.08f),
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
