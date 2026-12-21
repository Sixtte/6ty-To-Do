package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SwipeAction
import com.example.ui.theme.SixtyColorPalette
import com.example.ui.theme.SixtyTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

@Immutable
data class SwipeActionSpec(
    val label: String,
    val icon: ImageVector,
    val backgroundColor: Color,
    val contentColor: Color = Color.White
)

fun swipeActionSpec(
    action: SwipeAction,
    colors: SixtyColorPalette,
    forCategory: Boolean = false
): SwipeActionSpec? = when (action) {
    SwipeAction.NONE -> null
    SwipeAction.COMPLETE -> if (forCategory) null else SwipeActionSpec(
        label = "Complete",
        icon = Icons.Rounded.Check,
        backgroundColor = colors.ragGreenDot,
        contentColor = Color.White
    )
    SwipeAction.MANAGE -> SwipeActionSpec(
        label = "Manage",
        icon = Icons.Rounded.Tune,
        backgroundColor = colors.teal,
        contentColor = if (colors.isDark) Color(0xFF0A2420) else Color.White
    )
    SwipeAction.MOVE -> SwipeActionSpec(
        label = "Move",
        icon = Icons.AutoMirrored.Outlined.DriveFileMove,
        backgroundColor = colors.cobalt,
        contentColor = Color.White
    )
    SwipeAction.DELETE -> SwipeActionSpec(
        label = "Delete",
        icon = Icons.Outlined.DeleteOutline,
        backgroundColor = colors.ragRedDot,
        contentColor = Color.White
    )
}

/**
 * Reusable horizontal swipe wrapper with an animated action preview behind the row.
 * - Swiping right-to-left (negative offset) reveals and triggers [leftSwipeSpec] / [onSwipeLeft].
 * - Swiping left-to-right (positive offset) reveals and triggers [rightSwipeSpec] / [onSwipeRight].
 * Sprung cleanly back to rest after firing so non-destructive actions (rename, manage, priority,
 * move, add task) and confirmation dialogs (delete category) feel effortless.
 */
@Composable
fun SwipeActionContainer(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    enabled: Boolean = true,
    leftSwipeSpec: SwipeActionSpec? = null,
    onSwipeLeft: (() -> Unit)? = null,
    rightSwipeSpec: SwipeActionSpec? = null,
    onSwipeRight: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val canSwipeLeft = enabled && leftSwipeSpec != null && onSwipeLeft != null
    val canSwipeRight = enabled && rightSwipeSpec != null && onSwipeRight != null
    val swipeEnabled = canSwipeLeft || canSwipeRight

    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val colors = SixtyTheme.colors

    val thresholdPx = with(density) { 88.dp.toPx() }
    val maxPullPx = with(density) { 140.dp.toPx() }

    val offsetX = remember { Animatable(0f) }
    var wasArmed by remember { mutableStateOf(false) }

    LaunchedEffect(swipeEnabled) {
        if (!swipeEnabled && offsetX.value != 0f) {
            wasArmed = false
            offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
        }
    }

    val currentOffset = offsetX.value
    val isSwipingLeft = currentOffset < -1f && leftSwipeSpec != null
    val isSwipingRight = currentOffset > 1f && rightSwipeSpec != null
    val activeSpec = when {
        isSwipingLeft -> leftSwipeSpec
        isSwipingRight -> rightSwipeSpec
        else -> null
    }
    val rawProgress = if (activeSpec != null) (abs(currentOffset) / thresholdPx).coerceIn(0f, 1.3f) else 0f
    val visualProgress = rawProgress.coerceIn(0f, 1f)
    val isArmed = rawProgress >= 1f

    LaunchedEffect(isArmed) {
        if (isArmed && !wasArmed) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        wasArmed = isArmed
    }

    val iconScale by animateFloatAsState(
        targetValue = when {
            isArmed -> 1.18f
            activeSpec != null -> 0.72f + (0.28f * visualProgress)
            else -> 0.7f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "swipeIconScale"
    )
    val badgeBgAlpha by animateFloatAsState(
        targetValue = if (isArmed) 0.28f else 0.0f,
        animationSpec = tween(140),
        label = "swipeBadgeAlpha"
    )
    val backdropColor by animateColorAsState(
        targetValue = when {
            activeSpec == null -> Color.Transparent
            isArmed -> activeSpec.backgroundColor
            else -> activeSpec.backgroundColor.copy(alpha = 0.22f + 0.62f * visualProgress)
        },
        animationSpec = tween(110),
        label = "swipeBackdropColor"
    )
    val previewContentColor by animateColorAsState(
        targetValue = when {
            activeSpec == null -> Color.Transparent
            isArmed -> activeSpec.contentColor
            visualProgress > 0.45f -> activeSpec.contentColor
            else -> if (colors.isDark) activeSpec.contentColor else activeSpec.backgroundColor
        },
        animationSpec = tween(110),
        label = "swipeContentColor"
    )

    val draggableState = rememberDraggableState { delta ->
        if (!swipeEnabled) return@rememberDraggableState
        val current = offsetX.value
        val candidate = current + delta
        val minBound = if (canSwipeLeft) -maxPullPx else 0f
        val maxBound = if (canSwipeRight) maxPullPx else 0f

        // Smooth rubber-band damping past the trigger threshold
        val adjusted = when {
            candidate < -thresholdPx && current <= candidate -> candidate
            candidate > thresholdPx && current >= candidate -> candidate
            candidate < -thresholdPx -> current + (delta * 0.42f)
            candidate > thresholdPx -> current + (delta * 0.42f)
            else -> candidate
        }.coerceIn(minBound, maxBound)

        scope.launch {
            offsetX.snapTo(adjusted)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
    ) {
        // Revealed animated action backdrop behind the sliding foreground row
        if (activeSpec != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(backdropColor, shape)
                    .padding(horizontal = 18.dp),
                contentAlignment = if (isSwipingRight) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                val labelAlpha = ((visualProgress - 0.18f) / 0.52f).coerceIn(0f, 1f)
                val slideDir = if (isSwipingRight) -1f else 1f
                val slidePx = (1f - visualProgress) * with(density) { 12.dp.toPx() } * slideDir

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.graphicsLayer {
                        translationX = slidePx
                    }
                ) {
                    if (isSwipingLeft) {
                        Text(
                            text = activeSpec.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = previewContentColor,
                                fontWeight = if (isArmed) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.alpha(labelAlpha)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .scale(iconScale)
                            .clip(CircleShape)
                            .background(previewContentColor.copy(alpha = badgeBgAlpha)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = activeSpec.icon,
                            contentDescription = activeSpec.label,
                            tint = previewContentColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    if (isSwipingRight) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = activeSpec.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = previewContentColor,
                                fontWeight = if (isArmed) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.alpha(labelAlpha)
                        )
                    }
                }
            }
        }

        // Foreground row sliding horizontally over the action backdrop
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = offsetX.value
                }
                .then(
                    if (swipeEnabled) {
                        Modifier.draggable(
                            orientation = Orientation.Horizontal,
                            state = draggableState,
                            onDragStopped = {
                                val finalOffset = offsetX.value
                                val triggeredLeft = canSwipeLeft && finalOffset <= -thresholdPx
                                val triggeredRight = canSwipeRight && finalOffset >= thresholdPx

                                if (triggeredLeft) {
                                    onSwipeLeft.invoke()
                                } else if (triggeredRight) {
                                    onSwipeRight.invoke()
                                }

                                wasArmed = false
                                scope.launch {
                                    offsetX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                            }
                        )
                    } else {
                        Modifier
                    }
                ),
            content = content
        )
    }
}
