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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGlowMint
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.CobaltDeep
import com.example.ui.theme.PeriwinkleWave
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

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
 * Clipped directional horizontal wipe inspired by 86047.mp4 for headlines & month labels.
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
 * Diagonal multi-layered curved waves backdrop used during the splash->home sweep
 * and subtle ambient header glow matching the motion choreography of 86047.mp4.
 */
@Composable
fun LayeredCurvedWaves(
    sweepProgress: Float,
    modifier: Modifier = Modifier,
    canvasColor: Color = com.example.ui.theme.SixtyTheme.colors.canvas
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val shift = (1f - sweepProgress)

        // Base cobalt-to-teal canvas
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(CobaltDeep, CobaltAccent, BrandEmerald),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        // Wave layer 1: soft periwinkle diagonal ribbon
        val wave1 = Path().apply {
            val yBase = h * (0.28f - 0.55f * sweepProgress)
            moveTo(0f, yBase)
            cubicTo(
                w * 0.30f, yBase - h * 0.14f,
                w * 0.65f, yBase + h * 0.22f,
                w, yBase - h * 0.04f
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            wave1,
            brush = Brush.linearGradient(
                colors = listOf(PeriwinkleWave.copy(alpha = 0.45f), Color(0xFF4A7DFF).copy(alpha = 0.55f)),
                start = Offset(0f, 0f),
                end = Offset(w, h * 0.7f)
            )
        )

        // Wave layer 2: glowing emerald/teal ribbon curve
        val wave2 = Path().apply {
            val yBase = h * (0.48f - 0.72f * sweepProgress)
            moveTo(0f, yBase + h * 0.08f)
            cubicTo(
                w * 0.28f, yBase - h * 0.16f,
                w * 0.72f, yBase + h * 0.26f,
                w, yBase - h * 0.10f
            )
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            wave2,
            brush = Brush.linearGradient(
                colors = listOf(BrandTeal.copy(alpha = 0.62f), BrandGlowMint.copy(alpha = 0.28f), CobaltAccent.copy(alpha = 0.7f)),
                start = Offset(0f, h * 0.2f),
                end = Offset(w, h * 0.9f)
            )
        )

        // Wave layer 3: airy rising sheet wave from bottom matching active theme canvas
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
 * Snappy (<= 1.2s) cobalt-to-teal animated splash overlay matching PRD Section 4:
 * Interlocking ribbon converges into 6ty mark, glides left as wordmark wipes in,
 * then layered curved waves sweep upward directly into Home with zero login wall.
 */
@Composable
fun SixtySplashOverlay(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val reduceMotion = remember { isReduceMotionEnabled(context) }

    val logoProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val wordmarkProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val waveSweep = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        if (reduceMotion) {
            delay(250)
            onFinished()
            return@LaunchedEffect
        }
        logoProgress.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
        wordmarkProgress.animateTo(1f, tween(durationMillis = 280, easing = FastOutSlowInEasing))
        delay(120)
        waveSweep.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(1)),
        exit = fadeOut(tween(180))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CobaltAccent),
            contentAlignment = Alignment.Center
        ) {
            LayeredCurvedWaves(
                sweepProgress = waveSweep.value,
                modifier = Modifier.fillMaxSize()
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (-26.dp.toPx() * waveSweep.value).roundToInt(),
                            y = (-120.dp.toPx() * waveSweep.value).roundToInt()
                        )
                    }
                    .alpha(1f - waveSweep.value * 0.9f)
                    .scale(0.92f + 0.08f * logoProgress.value)
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF020308)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_6ty_splash_mark),
                        contentDescription = "6ty",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Box(
                    modifier = Modifier.drawWithContent {
                        clipRect(right = size.width * wordmarkProgress.value) {
                            this@drawWithContent.drawContent()
                        }
                    }
                ) {
                    Text(
                        text = "6ty",
                        style = MaterialTheme.typography.displayLarge.copy(
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 36.sp,
                            letterSpacing = (-1).sp
                        )
                    )
                }
            }
        }
    }
}
