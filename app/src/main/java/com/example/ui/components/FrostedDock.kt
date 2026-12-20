package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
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
import androidx.compose.ui.unit.dp
import com.example.ui.theme.SixtyTheme

enum class DockDestination {
    HOME,
    CALENDAR,
    HUB
}

/**
 * Floating 4-Slot Frosted-Glass Navigation Bar hovering cleanly 18-20dp above the safe bottom area.
 * Adapts smoothly between Light frosted glass and Dark frosted glass.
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
            .padding(start = 24.dp, end = 24.dp, bottom = 18.dp, top = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 396.dp)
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
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DockTabItem(
                    label = "Home",
                    active = activeTab == DockDestination.HOME,
                    activeIcon = Icons.Rounded.Home,
                    inactiveIcon = Icons.Outlined.Home,
                    testTag = "dock_home",
                    onClick = { onSelectTab(DockDestination.HOME) }
                )

                DockTabItem(
                    label = "Calendar",
                    active = activeTab == DockDestination.CALENDAR,
                    activeIcon = Icons.Rounded.CalendarMonth,
                    inactiveIcon = Icons.Outlined.CalendarMonth,
                    testTag = "dock_calendar",
                    onClick = { onSelectTab(DockDestination.CALENDAR) }
                )

                // Quick Add (+) floating slot
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.cobalt.copy(alpha = if (colors.isDark) 0.22f else 0.14f))
                        .border(
                            width = 1.dp,
                            color = colors.cobalt.copy(alpha = if (colors.isDark) 0.35f else 0.30f),
                            shape = CircleShape
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = true, color = colors.cobalt),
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
                        tint = colors.cobalt,
                        modifier = Modifier.size(26.dp)
                    )
                }

                DockTabItem(
                    label = "Hub",
                    active = activeTab == DockDestination.HUB,
                    activeIcon = Icons.Rounded.GridView,
                    inactiveIcon = Icons.Outlined.GridView,
                    testTag = "dock_hub",
                    onClick = { onSelectTab(DockDestination.HUB) }
                )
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
    onClick: () -> Unit
) {
    val colors = SixtyTheme.colors
    val bgColor by animateColorAsState(
        targetValue = if (active) colors.cobalt else Color.Transparent,
        label = "dockBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (active) Color.White else colors.dockInactiveIcon,
        label = "dockFg"
    )
    val horizontalPad by animateDpAsState(
        targetValue = if (active) 16.dp else 12.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dockPad"
    )

    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(bgColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = if (active) Color.White else colors.cobalt),
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = horizontalPad)
            .testTag(testTag)
            .semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (active) activeIcon else inactiveIcon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
        if (active) {
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = contentColor,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1
            )
        }
    }
}
