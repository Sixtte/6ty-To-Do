package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TaskDueFilter
import com.example.data.TaskGrouping
import com.example.data.TaskSortOrder
import com.example.data.TaskViewLayout
import com.example.ui.theme.SixtyTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDisplayBottomSheet(
    layout: TaskViewLayout,
    grouping: TaskGrouping,
    sortOrder: TaskSortOrder,
    dueFilter: TaskDueFilter,
    hasCustomSettings: Boolean,
    onSelectLayout: (TaskViewLayout) -> Unit,
    onSelectGrouping: (TaskGrouping) -> Unit,
    onSelectSortOrder: (TaskSortOrder) -> Unit,
    onSelectDueFilter: (TaskDueFilter) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit,
    onOpenReorderCategories: (() -> Unit)? = null
) {
    val colors = SixtyTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var layoutExpanded by remember { mutableStateOf(true) }
    var sortExpanded by remember { mutableStateOf(true) }
    var filterExpanded by remember { mutableStateOf(true) }

    var showGroupingDialog by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showDueFilterDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.card,
        contentColor = colors.ink,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.pillBorder)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp)
                .testTag("display_sheet_root")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Display",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                )
                if (hasCustomSettings) {
                    TextButton(
                        onClick = onResetDefaults,
                        modifier = Modifier.testTag("display_reset_button")
                    ) {
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = colors.cobalt,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // LAYOUT section
            DisplaySectionHeader(
                title = "LAYOUT",
                expanded = layoutExpanded,
                onClick = { layoutExpanded = !layoutExpanded },
                testTag = "display_section_layout"
            )
            AnimatedVisibility(
                visible = layoutExpanded,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally)
                ) {
                    LayoutPreviewCard(
                        label = "List",
                        isBoard = false,
                        isSelected = layout == TaskViewLayout.LIST,
                        onClick = { onSelectLayout(TaskViewLayout.LIST) },
                        testTag = "display_layout_list",
                        modifier = Modifier.weight(1f)
                    )
                    LayoutPreviewCard(
                        label = "Board",
                        isBoard = true,
                        isSelected = layout == TaskViewLayout.BOARD,
                        onClick = { onSelectLayout(TaskViewLayout.BOARD) },
                        testTag = "display_layout_board",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                color = colors.divider
            )

            // SORT section
            DisplaySectionHeader(
                title = "SORT",
                expanded = sortExpanded,
                onClick = { sortExpanded = !sortExpanded },
                testTag = "display_section_sort"
            )
            AnimatedVisibility(
                visible = sortExpanded,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    DisplayOptionRow(
                        icon = Icons.Outlined.GridView,
                        title = "Grouping",
                        value = grouping.label,
                        onClick = { showGroupingDialog = true },
                        testTag = "display_grouping_row"
                    )
                    DisplayOptionRow(
                        icon = Icons.Outlined.SwapVert,
                        title = "Sorting",
                        value = sortOrder.label,
                        onClick = { showSortDialog = true },
                        testTag = "display_sorting_row"
                    )
                    if (grouping == TaskGrouping.CATEGORY && onOpenReorderCategories != null) {
                        DisplayOptionRow(
                            icon = Icons.Rounded.DragIndicator,
                            title = "Reorder categories",
                            value = "Arrange board columns",
                            onClick = onOpenReorderCategories,
                            testTag = "display_reorder_categories_row"
                        )
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                color = colors.divider
            )

            // FILTER section
            DisplaySectionHeader(
                title = "FILTER",
                expanded = filterExpanded,
                onClick = { filterExpanded = !filterExpanded },
                testTag = "display_section_filter"
            )
            AnimatedVisibility(
                visible = filterExpanded,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    DisplayOptionRow(
                        icon = Icons.Outlined.Event,
                        title = "Due date",
                        value = dueFilter.label,
                        onClick = { showDueFilterDialog = true },
                        testTag = "display_due_filter_row"
                    )
                }
            }
        }
    }

    if (showGroupingDialog) {
        SingleChoiceDisplayDialog(
            title = "Group tasks by",
            options = TaskGrouping.entries,
            selected = grouping,
            labelFor = { it.label },
            subtitleFor = {
                when (it) {
                    TaskGrouping.CATEGORY -> "One section or column per category"
                    TaskGrouping.PRIORITY -> "High, Medium, Low, and None"
                    TaskGrouping.DUE_DATE -> "Overdue, Today, Upcoming, Later, No date"
                }
            },
            onSelect = {
                onSelectGrouping(it)
                showGroupingDialog = false
            },
            onDismiss = { showGroupingDialog = false }
        )
    }

    if (showSortDialog) {
        SingleChoiceDisplayDialog(
            title = "Sort tasks by",
            options = TaskSortOrder.entries,
            selected = sortOrder,
            labelFor = { it.label },
            subtitleFor = {
                when (it) {
                    TaskSortOrder.MANUAL -> "Keep your custom drag-and-drop order"
                    TaskSortOrder.SMART -> "Soonest deadlines first, then highest priority"
                    TaskSortOrder.DUE_DATE -> "Earliest due date first"
                    TaskSortOrder.PRIORITY -> "High priority to none"
                }
            },
            onSelect = {
                onSelectSortOrder(it)
                showSortDialog = false
            },
            onDismiss = { showSortDialog = false }
        )
    }

    if (showDueFilterDialog) {
        SingleChoiceDisplayDialog(
            title = "Filter by due date",
            options = TaskDueFilter.entries,
            selected = dueFilter,
            labelFor = { it.label },
            subtitleFor = {
                when (it) {
                    TaskDueFilter.ALL -> "Show all active tasks"
                    TaskDueFilter.OVERDUE -> "Past due before today"
                    TaskDueFilter.TODAY -> "Scheduled for today"
                    TaskDueFilter.NEXT_7_DAYS -> "Due from today through next week"
                    TaskDueFilter.NO_DATE -> "Tasks without a due date"
                }
            },
            onSelect = {
                onSelectDueFilter(it)
                showDueFilterDialog = false
            },
            onDismiss = { showDueFilterDialog = false }
        )
    }
}

@Composable
private fun DisplaySectionHeader(
    title: String,
    expanded: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = SixtyTheme.colors
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 0f else -90f,
        animationSpec = tween(180),
        label = "sectionChevron"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = colors.mutedInk
            )
        )
        Icon(
            imageVector = Icons.Rounded.ExpandMore,
            contentDescription = if (expanded) "Collapse $title" else "Expand $title",
            tint = colors.mutedInk,
            modifier = Modifier
                .size(20.dp)
                .rotate(rotation)
        )
    }
}

@Composable
private fun LayoutPreviewCard(
    label: String,
    isBoard: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    val strokeColor = if (isSelected) colors.cobalt else colors.pillBorder
    val accentFill = if (isSelected) colors.cobalt else colors.subtleInk.copy(alpha = 0.55f)
    val cardBg = if (isSelected) colors.cobalt.copy(alpha = 0.06f) else colors.canvas

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics {
                selected = isSelected
                contentDescription = "$label layout"
            }
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier
                .width(104.dp)
                .height(132.dp),
            shape = RoundedCornerShape(18.dp),
            color = cardBg,
            border = BorderStroke(if (isSelected) 2.2.dp else 1.4.dp, strokeColor)
        ) {
            if (isBoard) {
                MiniBoardWireframe(accent = accentFill, soft = strokeColor.copy(alpha = 0.25f))
            } else {
                MiniListWireframe(accent = accentFill, soft = strokeColor.copy(alpha = 0.25f))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) colors.cobalt else colors.mutedInk
            )
        )

        Spacer(modifier = Modifier.height(2.dp))

        RadioButton(
            selected = isSelected,
            onClick = null, // handled by parent clickable column
            colors = RadioButtonDefaults.colors(
                selectedColor = colors.cobalt,
                unselectedColor = colors.subtleInk
            )
        )
    }
}

@Composable
private fun MiniListWireframe(accent: Color, soft: Color) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        repeat(4) { idx ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, accent, CircleShape)
                )
                Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (idx % 2 == 0) 0.92f else 0.72f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(accent.copy(alpha = 0.75f))
                    )
                    if (idx == 0 || idx == 2) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.45f)
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(soft)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniBoardWireframe(accent: Color, soft: Color) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 10.dp, end = 0.dp, top = 14.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Left full column
            Column(
                modifier = Modifier
                    .width(66.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(soft.copy(alpha = 0.55f))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(accent)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(accent.copy(alpha = 0.85f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(accent.copy(alpha = 0.65f))
                )
            }

            // Right peeking column
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                    .background(soft.copy(alpha = 0.55f))
                    .padding(start = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp))
                        .background(accent.copy(alpha = 0.6f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .clip(RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp))
                        .background(accent.copy(alpha = 0.8f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .clip(RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp))
                        .background(accent.copy(alpha = 0.6f))
                )
            }
        }

        // Subtle pagination dots at bottom of board preview
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
        ) {
            repeat(3) { idx ->
                Box(
                    modifier = Modifier
                        .size(if (idx == 0) 5.dp else 4.dp)
                        .clip(CircleShape)
                        .background(if (idx == 0) accent else soft)
                )
            }
        }
    }
}

@Composable
private fun DisplayOptionRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = SixtyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.mutedInk,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Medium,
                    color = colors.ink
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = colors.mutedInk
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun <T> SingleChoiceDisplayDialog(
    title: String,
    options: List<T>,
    selected: T,
    labelFor: (T) -> String,
    subtitleFor: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = SixtyTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.card,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEach { option ->
                    val isSelected = option == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) colors.cobalt.copy(alpha = 0.08f) else Color.Transparent)
                            .clickable(role = Role.RadioButton) { onSelect(option) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = labelFor(option),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) colors.cobalt else colors.ink
                                )
                            )
                            Text(
                                text = subtitleFor(option),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = colors.mutedInk
                                )
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = colors.cobalt,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = colors.cobalt)
            }
        }
    )
}
