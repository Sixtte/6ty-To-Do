package com.example.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SixtyTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val LaunchBlushLight = Color(0xFFFFE9F0)
private val LaunchBlushSky = Color(0xFFF5ABC4)
private val LaunchSunGold = Color(0xFFF1B159)
private val LaunchParchment = Color(0xFFFDF6EC)
private val LaunchRoseRidge = Color(0xFFCC5481)
private val LaunchTealHill = Color(0xFF30B29A)
private val LaunchTealDeep = Color(0xFF2AAC90)
private val LaunchEmeraldBase = Color(0xFF1D7B6B)

fun isReduceMotionEnabled(context: Context): Boolean {
    return try {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    } catch (_: Exception) {
        false
    }
}

/**
 * Clipped directional horizontal wipe for headlines & month labels.
 */
@Composable
fun DirectionalTextWipe(
    key: Any,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(key, reduceMotion) {
        if (reduceMotion) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
        }
    }

    Box(
        modifier = modifier.drawWithContent {
            val reveal = progress.value
            clipRect(right = size.width * reveal) {
                this@drawWithContent.drawContent()
            }
        }
    ) {
        content()
    }
}

/**
 * Soft layered curved wave sweep using the Sydue logo's blush sky, dusty rose ridge,
 * marigold sun glow, and teal-emerald hill palette.
 */
@Composable
fun LayeredCurvedWaves(
    sweepProgress: Float,
    modifier: Modifier = Modifier,
    canvasColor: Color = SixtyTheme.colors.canvas
) {
    val isDark = SixtyTheme.colors.isDark
    val bgTop = if (isDark) Color(0xFF22141B) else LaunchBlushLight
    val bgMid = if (isDark) Color(0xFF161013) else Color(0xFFFFD8E5)
    val bgBottom = if (isDark) Color(0xFF110C0F) else LaunchBlushSky

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val shift = (1f - sweepProgress)

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(bgTop, bgMid, bgBottom),
                center = Offset(w * 0.5f, h * 0.44f),
                radius = maxOf(w, h) * 0.80f
            )
        )

        // Wave layer 1: dusty rose ridge sweep
        val wave1 = Path().apply {
            val yBase = h * (0.36f - 0.62f * sweepProgress)
            moveTo(0f, yBase)
            cubicTo(
                w * 0.30f, yBase - h * 0.14f,
                w * 0.65f, yBase + h * 0.18f,
                w, yBase - h * 0.04f
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            wave1,
            brush = Brush.linearGradient(
                colors = listOf(
                    LaunchRoseRidge.copy(alpha = if (isDark) 0.46f else 0.38f),
                    LaunchBlushSky.copy(alpha = if (isDark) 0.24f else 0.32f)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h * 0.7f)
            )
        )

        // Wave layer 2: meadow teal to deep emerald crest
        val wave2 = Path().apply {
            val yBase = h * (0.58f - 0.78f * sweepProgress)
            moveTo(0f, yBase + h * 0.06f)
            cubicTo(
                w * 0.28f, yBase - h * 0.16f,
                w * 0.72f, yBase + h * 0.22f,
                w, yBase - h * 0.10f
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            wave2,
            brush = Brush.linearGradient(
                colors = listOf(
                    LaunchTealHill.copy(alpha = if (isDark) 0.48f else 0.40f),
                    LaunchTealDeep.copy(alpha = if (isDark) 0.44f else 0.36f),
                    LaunchEmeraldBase.copy(alpha = if (isDark) 0.50f else 0.42f)
                ),
                start = Offset(0f, h * 0.2f),
                end = Offset(w, h * 0.9f)
            )
        )

        // Wave layer 3: rising sheet wave revealing the active Light or Dark theme canvas
        val wave3 = Path().apply {
            val yBase = h * (1.02f - 1.15f * sweepProgress)
            moveTo(0f, yBase + h * 0.06f)
            cubicTo(
                w * 0.32f, yBase - h * 0.12f,
                w * 0.68f, yBase + h * 0.10f,
                w, yBase - h * 0.05f
            )
            lineTo(w, h * (1.2f + shift * 0.1f))
            lineTo(0f, h * (1.2f + shift * 0.1f))
            close()
        }
        drawPath(wave3, color = canvasColor)
    }
}

/**
 * Seamless launch overlay displaying the transparent Sydue arch logo on the
 * blush sky (or dark plum) canvas, sweeping smoothly via dusty-rose and teal-emerald waves into Home.
 */
@Composable
fun SixtySplashOverlay(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val reduceMotion = remember { isReduceMotionEnabled(context) }

    val logoScale = remember { Animatable(if (reduceMotion) 1f else 0.92f) }
    val logoAlpha = remember { Animatable(1f) }
    val glowPulse = remember { Animatable(0f) }
    val waveSweep = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        if (reduceMotion) {
            delay(250)
            onFinished()
            return@LaunchedEffect
        }
        coroutineScope {
            launch {
                logoScale.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
            }
            launch {
                glowPulse.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
            }
        }
        delay(220)
        waveSweep.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
        onFinished()
    }

    val colors = SixtyTheme.colors
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(1)),
        exit = fadeOut(tween(180))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (colors.isDark) Color(0xFF110C0F) else Color(0xFFFFD8E5)),
            contentAlignment = Alignment.Center
        ) {
            LayeredCurvedWaves(
                sweepProgress = waveSweep.value,
                modifier = Modifier.fillMaxSize()
            )

            // Warm parchment and marigold-sun aura behind the Sydue arch emblem
            Canvas(
                modifier = Modifier
                    .size(274.dp)
                    .alpha(glowPulse.value * (1f - waveSweep.value))
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            LaunchParchment.copy(alpha = if (colors.isDark) 0.16f else 0.65f),
                            LaunchSunGold.copy(alpha = if (colors.isDark) 0.22f else 0.24f),
                            LaunchBlushSky.copy(alpha = if (colors.isDark) 0.12f else 0.16f),
                            Color.Transparent
                        )
                    )
                )
            }

            SixtyRibbonEmblem(
                lightOnDark = true,
                showBorder = false,
                modifier = Modifier
                    .size(204.dp)
                    .offset {
                        IntOffset(
                            x = 0,
                            y = (-96.dp.toPx() * waveSweep.value).roundToInt()
                        )
                    }
                    .alpha(logoAlpha.value * (1f - waveSweep.value * 0.92f))
                    .scale(logoScale.value)
            )
        }
    }
}
