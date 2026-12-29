package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.CategoryEntity
import com.example.ui.theme.SixtyTheme
import androidx.compose.foundation.border

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReorderCategoriesBottomSheet(
    categories: List<CategoryEntity>,
    onCommitOrder: (List<CategoryEntity>) -> Unit,
    onJumpToCategory: (CategoryEntity) -> Unit,
    onDismiss: () -> Unit,
    onEditCategory: ((CategoryEntity) -> Unit)? = null
) {
    val colors = SixtyTheme.colors
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var localList by remember { mutableStateOf(categories) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var rowHeightPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(categories) {
        if (draggingId == null) {
            localList = categories
        }
    }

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
                .padding(bottom = 20.dp)
                .testTag("reorder_categories_sheet")
        ) {
            Text(
                text = "Reorder categories",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = colors.mutedInk,
                    fontSize = 14.sp
                ),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState(), enabled = draggingId == null)
                    .padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                localList.forEachIndexed { index, category ->
                    val isDragging = draggingId == category.id
                    val liftElevation by animateDpAsState(
                        targetValue = if (isDragging) 6.dp else 0.dp,
                        animationSpec = tween(150),
                        label = "reorderRowElev"
                    )
                    val scale by animateFloatAsState(
                        targetValue = if (isDragging) 1.02f else 1f,
                        animationSpec = tween(150),
                        label = "reorderRowScale"
                    )
                    val rowBg = if (isDragging) {
                        if (colors.isDark) Color(0xFF281B22) else Color(0xFFFCEEF3)
                    } else {
                        Color.Transparent
                    }

                    val a11yActions = buildList {
                        if (index > 0) {
                            add(
                                CustomAccessibilityAction("Move up") {
                                    val mutable = localList.toMutableList()
                                    val moved = mutable.removeAt(index)
                                    mutable.add(index - 1, moved)
                                    localList = mutable
                                    onCommitOrder(mutable)
                                    true
                                }
                            )
                        }
                        if (index < localList.lastIndex) {
                            add(
                                CustomAccessibilityAction("Move down") {
                                    val mutable = localList.toMutableList()
                                    val moved = mutable.removeAt(index)
                                    mutable.add(index + 1, moved)
                                    localList = mutable
                                    onCommitOrder(mutable)
                                    true
                                }
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 10f else 0f)
                            .onSizeChanged { size ->
                                if (size.height > 0 && rowHeightPx == 0) {
                                    rowHeightPx = size.height
                                }
                            }
                            .graphicsLayer {
                                if (isDragging) {
                                    translationY = dragOffsetY
                                    scaleX = scale
                                    scaleY = scale
                                }
                            }
                            .semantics {
                                customActions = a11yActions
                            }
                            .testTag("reorder_cat_row_${category.id}"),
                        shape = RoundedCornerShape(16.dp),
                        color = rowBg,
                        shadowElevation = liftElevation
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 6-dot drag handle (48.dp touch target)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .pointerInput(category.id) {
                                        detectDragGestures(
                                            onDragStart = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                draggingId = category.id
                                                dragOffsetY = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                val stepPx = rowHeightPx.takeIf { it > 0 } ?: 140
                                                dragOffsetY += dragAmount.y
                                                val currentIndex = localList.indexOfFirst { it.id == category.id }
                                                if (currentIndex >= 0) {
                                                    if (dragOffsetY > stepPx * 0.55f && currentIndex < localList.lastIndex) {
                                                        val mutable = localList.toMutableList()
                                                        val item = mutable.removeAt(currentIndex)
                                                        mutable.add(currentIndex + 1, item)
                                                        localList = mutable
                                                        dragOffsetY -= stepPx
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    } else if (dragOffsetY < -stepPx * 0.55f && currentIndex > 0) {
                                                        val mutable = localList.toMutableList()
                                                        val item = mutable.removeAt(currentIndex)
                                                        mutable.add(currentIndex - 1, item)
                                                        localList = mutable
                                                        dragOffsetY += stepPx
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                val finalOrder = localList
                                                draggingId = null
                                                dragOffsetY = 0f
                                                onCommitOrder(finalOrder)
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            onDragCancel = {
                                                draggingId = null
                                                dragOffsetY = 0f
                                                localList = categories
                                            }
                                        )
                                    }
                                    .semantics { contentDescription = "Drag to reorder ${category.name}" }
                                    .testTag("reorder_cat_handle_${category.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DragIndicator,
                                    contentDescription = null,
                                    tint = if (isDragging) colors.cobalt else colors.mutedInk,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            // Category title
                            Text(
                                text = category.name,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = colors.ink
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(role = Role.Button) {
                                        onJumpToCategory(category)
                                    }
                                    .padding(vertical = 10.dp)
                            )

                            if (onEditCategory != null) {
                                IconButton(
                                    onClick = { onEditCategory(category) },
                                    modifier = Modifier.testTag("reorder_cat_edit_${category.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit ${category.name}",
                                        tint = colors.mutedInk,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            // Circular outlined right-arrow button (jumps to that column on the board)
                            IconButton(
                                onClick = { onJumpToCategory(category) },
                                modifier = Modifier.testTag("reorder_cat_jump_${category.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .border(1.8.dp, colors.ink.copy(alpha = 0.78f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                        contentDescription = "Go to ${category.name}",
                                        tint = colors.ink.copy(alpha = 0.85f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
