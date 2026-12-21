package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SixtyTheme

enum class DockDestination {
    HOME,
    CALENDAR,
    COMPLETED,
    HUB
}

/**
 * Floating 5-Slot Frosted-Glass Navigation Bar hovering cleanly 18dp above the safe bottom area,
 * with the primary New Task (+) button anchored dead-center.
 */
@Composable
fun FrostedDock(
    activeTab: DockDestination,
    onSelectTab: (DockDestination) -> Unit,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    val dockShape = RoundedCornerShape(36.dp)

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
                    elevation = if (colors.isDark) 22.dp else 26.dp,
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
            Row(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(colors.dockFillTop, colors.dockFillBottom)
                        )
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp),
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
                        modifier = Modifier.weight(1f)
                    )

                    DockTabItem(
                        label = "Calendar",
                        active = activeTab == DockDestination.CALENDAR,
                        activeIcon = Icons.Rounded.CalendarMonth,
                        inactiveIcon = Icons.Outlined.CalendarMonth,
                        testTag = "dock_calendar",
                        onClick = { onSelectTab(DockDestination.CALENDAR) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Centered New Task (+) action button
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .minimumInteractiveComponentSize()
                        .size(50.dp)
                        .shadow(
                            elevation = if (colors.isDark) 8.dp else 10.dp,
                            shape = CircleShape,
                            ambientColor = colors.cobalt.copy(alpha = 0.45f),
                            spotColor = colors.cobalt.copy(alpha = 0.55f)
                        )
                        .clip(CircleShape)
                        .background(colors.cobalt)
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = if (colors.isDark) 0.18f else 0.35f),
                            shape = CircleShape
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = Color.White),
                            role = Role.Button,
                            onClick = onQuickAdd
                        )
                        .testTag("dock_quick_add")
                        .semantics { contentDescription = "Quick add task" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DockTabItem(
                        label = "Done",
                        active = activeTab == DockDestination.COMPLETED,
                        activeIcon = Icons.Rounded.TaskAlt,
                        inactiveIcon = Icons.Outlined.CheckCircle,
                        testTag = "dock_completed",
                        onClick = { onSelectTab(DockDestination.COMPLETED) },
                        modifier = Modifier.weight(1f)
                    )

                    DockTabItem(
                        label = "Hub",
                        active = activeTab == DockDestination.HUB,
                        activeIcon = Icons.Rounded.GridView,
                        inactiveIcon = Icons.Outlined.GridView,
                        testTag = "dock_hub",
                        onClick = { onSelectTab(DockDestination.HUB) },
                        modifier = Modifier.weight(1f)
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
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    val indicatorColor by animateColorAsState(
        targetValue = if (active) colors.cobalt.copy(alpha = if (colors.isDark) 0.24f else 0.14f) else Color.Transparent,
        animationSpec = tween(180),
        label = "dockIndicator"
    )
    val contentColor by animateColorAsState(
        targetValue = if (active) colors.cobalt else colors.dockInactiveIcon,
        animationSpec = tween(180),
        label = "dockFg"
    )

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(50.dp)
            .clip(RoundedCornerShape(22.dp))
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
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(indicatorColor)
                .padding(horizontal = 10.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (active) activeIcon else inactiveIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(modifier = Modifier.height(1.dp))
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
