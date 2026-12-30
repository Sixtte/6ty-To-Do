package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SixtyTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

enum class DockDestination {
    HOME,
    CALENDAR,
    JOURNAL,
    HUB
}

/**
 * Clean, glow-free two-piece floating bottom navigation bar hovering above the system bar:
 * a capsule pill on the left with 4 icon-only tabs and a soft neutral sliding active highlight,
 * paired with a matching detached circular New Task (+) button on the right.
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

    val barShape = RoundedCornerShape(30.dp)
    val barSurfaceColor = if (colors.isDark) colors.card else Color(0xFFEFEDF0)
    val barBorderColor = if (colors.isDark) Color(0xFF33262E) else Color(0xFFC8C2CA)
    val activePillColor = if (colors.isDark) Color(0xFF2D2228) else Color.White
    val activePillBorderColor = if (colors.isDark) Color.Transparent else Color(0xFFD6D0D8)
    val activeIconColor = if (colors.isDark) Color.White else Color(0xFF141519)
    val inactiveIconColor = if (colors.isDark) Color(0xFFB5A6AE) else Color(0xFF454852)
    val barElevation = if (colors.isDark) 3.dp else 10.dp
    val shadowAmbient = if (colors.isDark) Color(0x38000000) else Color(0x301B141A)
    val shadowSpot = if (colors.isDark) Color(0x48000000) else Color(0x471B141A)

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

        val slideSpring = spring<Float>(
            dampingRatio = 0.85f,
            stiffness = 460f
        )
        coroutineScope {
            launch { pillLeft.animateTo(targetLeft, animationSpec = slideSpring) }
            launch { pillRight.animateTo(targetRight, animationSpec = slideSpring) }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 18.dp, end = 18.dp, bottom = 16.dp, top = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .testTag("floating_nav_bar"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left floating capsule pill (icon-only tabs)
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp)
                    .shadow(
                        elevation = barElevation,
                        shape = barShape,
                        ambientColor = shadowAmbient,
                        spotColor = shadowSpot
                    )
                    .clip(barShape)
                    .border(1.dp, barBorderColor, barShape),
                shape = barShape,
                color = barSurfaceColor
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .padding(horizontal = 5.dp, vertical = 5.dp)
                        .onGloballyPositioned { coords ->
                            rowLeftInRoot = coords.positionInRoot().x
                        }
                        .drawBehind {
                            if (hasInitializedPill > 0f && pillRight.value > pillLeft.value) {
                                val left = pillLeft.value.coerceIn(0f, size.width)
                                val right = pillRight.value.coerceIn(left + 1f, size.width)
                                val width = (right - left).coerceAtLeast(1f)
                                val radius = size.height / 2f
                                drawRoundRect(
                                    color = activePillColor,
                                    topLeft = Offset(left, 0f),
                                    size = Size(width, size.height),
                                    cornerRadius = CornerRadius(radius, radius)
                                )
                                if (activePillBorderColor != Color.Transparent) {
                                    drawRoundRect(
                                        color = activePillBorderColor,
                                        topLeft = Offset(left, 0f),
                                        size = Size(width, size.height),
                                        cornerRadius = CornerRadius(radius, radius),
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                                    )
                                }
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    DockTabItem(
                        label = "Home",
                        active = activeTab == DockDestination.HOME,
                        activeIcon = Icons.Rounded.Home,
                        inactiveIcon = Icons.Outlined.Home,
                        activeColor = activeIconColor,
                        inactiveColor = inactiveIconColor,
                        rippleColor = activeIconColor,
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
                        activeColor = activeIconColor,
                        inactiveColor = inactiveIconColor,
                        rippleColor = activeIconColor,
                        testTag = "dock_calendar",
                        onClick = { onSelectTab(DockDestination.CALENDAR) },
                        onPositioned = { left, right ->
                            tabBounds[DockDestination.CALENDAR] = left to right
                        },
                        modifier = Modifier.weight(1f)
                    )

                    DockTabItem(
                        label = "Journal",
                        active = activeTab == DockDestination.JOURNAL,
                        activeIcon = Icons.Rounded.AutoAwesome,
                        inactiveIcon = Icons.Outlined.AutoAwesome,
                        activeColor = activeIconColor,
                        inactiveColor = inactiveIconColor,
                        rippleColor = activeIconColor,
                        testTag = "dock_journal",
                        onClick = { onSelectTab(DockDestination.JOURNAL) },
                        onPositioned = { left, right ->
                            tabBounds[DockDestination.JOURNAL] = left to right
                        },
                        modifier = Modifier.weight(1f)
                    )

                    DockTabItem(
                        label = "Hub",
                        active = activeTab == DockDestination.HUB,
                        activeIcon = Icons.Rounded.GridView,
                        inactiveIcon = Icons.Outlined.GridView,
                        activeColor = activeIconColor,
                        inactiveColor = inactiveIconColor,
                        rippleColor = activeIconColor,
                        testTag = "dock_hub",
                        onClick = { onSelectTab(DockDestination.HUB) },
                        onPositioned = { left, right ->
                            tabBounds[DockDestination.HUB] = left to right
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Detached right-hand solid rose-pink circular (+) Quick Add button
            Surface(
                modifier = Modifier
                    .size(60.dp)
                    .shadow(
                        elevation = barElevation,
                        shape = CircleShape,
                        ambientColor = shadowAmbient,
                        spotColor = shadowSpot
                    )
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true, color = Color.White),
                        role = Role.Button,
                        onClick = onQuickAdd
                    )
                    .testTag("dock_quick_add")
                    .semantics { contentDescription = "Quick add task" },
                shape = CircleShape,
                color = colors.cobalt
            ) {
                Box(
                    modifier = Modifier.background(colors.cobalt),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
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
    activeColor: Color,
    inactiveColor: Color,
    rippleColor: Color,
    testTag: String,
    onClick: () -> Unit,
    onPositioned: (left: Float, right: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor by animateColorAsState(
        targetValue = if (active) activeColor else inactiveColor,
        animationSpec = tween(180),
        label = "dockIconTint"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (active) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "dockIconScale"
    )

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                val left = coords.positionInRoot().x
                onPositioned(left, left + coords.size.width)
            }
            .minimumInteractiveComponentSize()
            .fillMaxHeight()
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = rippleColor),
                role = Role.Tab,
                onClick = onClick
            )
            .testTag(testTag)
            .semantics {
                contentDescription = label
                selected = active
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (active) activeIcon else inactiveIcon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier
                .size(24.dp)
                .scale(iconScale)
        )
    }
}
