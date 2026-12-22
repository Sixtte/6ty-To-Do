package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.SixtyTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class DockDestination {
    HOME,
    CALENDAR,
    ACTIVITY,
    HUB
}

/**
 * Floating 5-Slot Frosted-Glass Navigation Bar hovering cleanly 18dp above the safe bottom area,
 * with the primary New Task (+) button anchored dead-center and a tap-pull-glide active indicator
 * whose leading edge moves out first while the trailing edge catches up elastically.
 */
@Composable
fun FrostedDock(
    activeTab: DockDestination,
    onSelectTab: (DockDestination) -> Unit,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    val context = LocalContext.current
    val reduceMotion = remember { isReduceMotionEnabled(context) }
    val dockShape = RoundedCornerShape(36.dp)

    var rowLeftInRoot by remember { mutableFloatStateOf(0f) }
    val tabBounds = remember { mutableStateMapOf<DockDestination, Pair<Float, Float>>() }
    var hasInitializedPill by remember { mutableFloatStateOf(0f) }

    val pillLeft = remember { Animatable(0f) }
    val pillRight = remember { Animatable(0f) }

    val activeRawBounds = tabBounds[activeTab]
    val activeBounds = activeRawBounds?.let { (it.first - rowLeftInRoot) to (it.second - rowLeftInRoot) }
    LaunchedEffect(activeTab, activeBounds, reduceMotion) {
        val target = activeBounds ?: return@LaunchedEffect
        val targetLeft = target.first
        val targetRight = target.second

        if (hasInitializedPill == 0f || reduceMotion) {
            hasInitializedPill = 1f
            pillLeft.snapTo(targetLeft)
            pillRight.snapTo(targetRight)
            return@LaunchedEffect
        }

        val currentLeft = pillLeft.value
        val currentRight = pillRight.value
        if (kotlin.math.abs(targetLeft - currentLeft) < 0.5f &&
            kotlin.math.abs(targetRight - currentRight) < 0.5f
        ) {
            return@LaunchedEffect
        }

        val movingRight = targetLeft >= currentLeft
        val leadingSpring = spring<Float>(
            dampingRatio = 0.78f,
            stiffness = 700f
        )
        val trailingSpring = spring<Float>(
            dampingRatio = 0.72f,
            stiffness = 240f
        )

        coroutineScope {
            if (movingRight) {
                // Front (right) edge shoots ahead immediately; back (left) edge trails and catches up
                launch {
                    pillRight.animateTo(targetRight, animationSpec = leadingSpring)
                }
                launch {
                    delay(65L)
                    pillLeft.animateTo(targetLeft, animationSpec = trailingSpring)
                }
            } else {
                // Front (left) edge shoots ahead immediately; back (right) edge trails and catches up
                launch {
                    pillLeft.animateTo(targetLeft, animationSpec = leadingSpring)
                }
                launch {
                    delay(65L)
                    pillRight.animateTo(targetRight, animationSpec = trailingSpring)
                }
            }
        }
    }

    val pillFill = colors.cobalt.copy(alpha = if (colors.isDark) 0.24f else 0.13f)
    val pillStroke = colors.cobalt.copy(alpha = if (colors.isDark) 0.45f else 0.26f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 18.dp, end = 18.dp, bottom = 18.dp, top = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = if (colors.isDark) 24.dp else 26.dp,
                    shape = dockShape,
                    ambientColor = colors.dockShadowAmbient,
                    spotColor = colors.dockShadowSpot
                )
                .clip(dockShape)
                .border(if (colors.isDark) 1.2.dp else 1.5.dp, colors.dockBorder, dockShape)
                .testTag("floating_nav_bar"),
            shape = dockShape,
            color = Color.Transparent
        ) {
            Box(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(colors.dockFillTop, colors.dockFillBottom)
                        )
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .onGloballyPositioned { coords ->
                        rowLeftInRoot = coords.positionInRoot().x
                    }
                    .drawBehind {
                        if (hasInitializedPill > 0f && pillRight.value > pillLeft.value) {
                            val left = pillLeft.value.coerceIn(0f, size.width)
                            val right = pillRight.value.coerceIn(left + 1f, size.width)
                            val width = right - left

                            // Subtle volume-preserving vertical squash while stretched mid-glide
                            val restWidth = activeBounds?.let { (it.second - it.first).coerceAtLeast(1f) } ?: width
                            val extraRatio = ((width - restWidth) / restWidth).coerceIn(0f, 1.4f)
                            val verticalScale = 1f - 0.14f * extraRatio.coerceAtMost(1f)

                            val padH = 2.dp.toPx()
                            val baseHeight = size.height - 2.dp.toPx()
                            val drawHeight = baseHeight * verticalScale
                            val drawTop = (size.height - drawHeight) / 2f
                            val drawLeft = left + padH
                            val drawWidth = (width - padH * 2f).coerceAtLeast(drawHeight * 0.65f)
                            val radius = (drawHeight / 2f).coerceAtLeast(12.dp.toPx())

                            drawRoundRect(
                                color = pillFill,
                                topLeft = Offset(drawLeft, drawTop),
                                size = Size(drawWidth, drawHeight),
                                cornerRadius = CornerRadius(radius, radius)
                            )
                            drawRoundRect(
                                color = pillStroke,
                                topLeft = Offset(drawLeft + 0.5f, drawTop + 0.5f),
                                size = Size((drawWidth - 1f).coerceAtLeast(0f), (drawHeight - 1f).coerceAtLeast(0f)),
                                cornerRadius = CornerRadius(radius, radius),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                    DockTabItem(
                        label = "Home",
                        active = activeTab == DockDestination.HOME,
                        activeIcon = Icons.Rounded.Home,
                        inactiveIcon = Icons.Outlined.Home,
                        testTag = "dock_home",
                        onClick = { onSelectTab(DockDestination.HOME) },
                        onPositioned = { left, right ->
                            tabBounds[DockDestination.HOME] = left to right
                        },
                        modifier = Modifier.weight(1f)
                    )

                    DockTabItem(
                        label = "Calendar",
                        active = activeTab == DockDestination.CALENDAR,
                        activeIcon = Icons.Rounded.CalendarMonth,
                        inactiveIcon = Icons.Outlined.CalendarMonth,
                        testTag = "dock_calendar",
                        onClick = { onSelectTab(DockDestination.CALENDAR) },
                        onPositioned = { left, right ->
                            tabBounds[DockDestination.CALENDAR] = left to right
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Centered New Task custom octopus (+) action button
                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .minimumInteractiveComponentSize()
                        .size(54.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = Color(0xFFE52535)),
                            role = Role.Button,
                            onClick = onQuickAdd
                        )
                        .testTag("dock_quick_add")
                        .semantics { contentDescription = "Quick add task" },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFE52535).copy(alpha = if (colors.isDark) 0.28f else 0.14f),
                                    Color.White.copy(alpha = if (colors.isDark) 0.08f else 0.0f),
                                    Color.Transparent
                                )
                            )
                        )
                    }
                    Image(
                        painter = painterResource(id = R.drawable.ic_octopus_add),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(52.dp)
                            .padding(1.dp)
                    )
                }

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DockTabItem(
                        label = "Activity",
                        active = activeTab == DockDestination.ACTIVITY,
                        activeIcon = Icons.Rounded.Insights,
                        inactiveIcon = Icons.Outlined.Insights,
                        testTag = "dock_activity",
                        onClick = { onSelectTab(DockDestination.ACTIVITY) },
                        onPositioned = { left, right ->
                            tabBounds[DockDestination.ACTIVITY] = left to right
                        },
                        modifier = Modifier.weight(1f)
                    )

                    DockTabItem(
                        label = "Hub",
                        active = activeTab == DockDestination.HUB,
                        activeIcon = Icons.Rounded.GridView,
                        inactiveIcon = Icons.Outlined.GridView,
                        testTag = "dock_hub",
                        onClick = { onSelectTab(DockDestination.HUB) },
                        onPositioned = { left, right ->
                            tabBounds[DockDestination.HUB] = left to right
                        },
                        modifier = Modifier.weight(1f)
                    )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockTabItem(
    label: String,
    active: Boolean,
    activeIcon: ImageVector,
    inactiveIcon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    onPositioned: (left: Float, right: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    val contentColor by animateColorAsState(
        targetValue = if (active) colors.cobalt else colors.dockInactiveIcon,
        animationSpec = tween(190),
        label = "dockFg"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (active) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium),
        label = "dockIconScale"
    )

    Column(
        modifier = modifier
            .onGloballyPositioned { coords ->
                val left = coords.positionInRoot().x
                onPositioned(left, left + coords.size.width)
            }
            .minimumInteractiveComponentSize()
            .height(50.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = colors.cobalt),
                role = Role.Tab,
                onClick = onClick
            )
            .testTag(testTag)
            .semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (active) activeIcon else inactiveIcon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier
                .size(21.dp)
                .scale(iconScale)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = contentColor,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                fontSize = 10.5.sp,
                lineHeight = 12.sp
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
