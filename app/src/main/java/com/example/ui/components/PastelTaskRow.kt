package com.example.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.TaskEntity
import com.example.ui.theme.SixtyTheme

@Composable
fun PastelTaskRow(
    task: TaskEntity,
    onCheckToggle: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pendingCompleted: Boolean = false,
    isDragging: Boolean = false,
    mutedStyle: Boolean = false,
    showDateSubtitle: Boolean = false,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    onOpenMoveDialog: (() -> Unit)? = null
) {
    val colors = SixtyTheme.colors
    val priority = task.priorityEnum
    val targetBg = if (mutedStyle) colors.mutedFillFor(priority) else colors.fillFor(priority)
    val bgColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(220),
        label = "ragBg"
    )
    val scale by animateFloatAsState(
        targetValue = if (isDragging) 1.028f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dragScale"
    )
    val rowAlpha by animateFloatAsState(
        targetValue = if (pendingCompleted) 0.56f else 1f,
        animationSpec = tween(180),
        label = "completeAlpha"
    )

    val subtitle = remember(task.dueDate, task.dueTime, showDateSubtitle) {
        buildString {
            if (showDateSubtitle && !task.dueDate.isNullOrBlank()) {
                append(DateUtils.formatFriendlyDate(task.dueDate))
                if (!task.dueTime.isNullOrBlank()) append(" · ")
            }
            if (!task.dueTime.isNullOrBlank()) {
                append(DateUtils.formatFriendlyTime(task.dueTime))
            }
        }
    }

    val a11yActions = remember(onMoveUp, onMoveDown, onOpenMoveDialog) {
        buildList {
            if (onMoveUp != null) add(CustomAccessibilityAction("Move up") { onMoveUp(); true })
            if (onMoveDown != null) add(CustomAccessibilityAction("Move down") { onMoveDown(); true })
            if (onOpenMoveDialog != null) add(CustomAccessibilityAction("Move to category") { onOpenMoveDialog(); true })
        }
    }

    val descriptionText = remember(task.description) {
        task.description?.trim().orEmpty()
    }

    val checkedVisual = task.isCompleted || pendingCompleted
    val shape = RoundedCornerShape(16.dp)
    val ink = colors.ragInk

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .alpha(rowAlpha)
            .semantics(mergeDescendants = false) {
                contentDescription = buildString {
                    append(task.title)
                    if (descriptionText.isNotEmpty()) append(", $descriptionText")
                    append(", ")
                    append(priority.a11yLabel)
                    if (subtitle.isNotEmpty()) append(", due $subtitle")
                    if (checkedVisual) append(", completed")
                }
                if (a11yActions.isNotEmpty()) customActions = a11yActions
            }
            .testTag("task_row_${task.id}"),
        shape = shape,
        color = bgColor,
        shadowElevation = if (isDragging) 12.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = colors.borderFor(priority).copy(alpha = if (isDragging) 0.95f else 0.72f),
                    shape = shape
                )
                .clip(shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true, color = ink.copy(alpha = 0.14f)),
                    onClick = onClick
                )
                .padding(start = 4.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = false, radius = 22.dp, color = ink.copy(alpha = 0.2f)),
                        role = Role.Checkbox,
                        onClick = onCheckToggle
                    )
                    .testTag("task_check_${task.id}")
                    .semantics {
                        contentDescription = if (checkedVisual) {
                            "Mark ${task.title} incomplete"
                        } else {
                            "Complete ${task.title}"
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                val boxColor by animateColorAsState(
                    targetValue = if (checkedVisual) ink else Color.Transparent,
                    animationSpec = tween(150),
                    label = "checkboxFill"
                )
                Box(
                    modifier = Modifier
                        .size(21.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(boxColor)
                        .border(
                            width = 1.6.dp,
                            color = if (checkedVisual) ink else ink.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(6.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (checkedVisual) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = bgColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = ink.copy(alpha = if (mutedStyle) 0.78f else 1f),
                        fontWeight = FontWeight.Medium,
                        textDecoration = if (checkedVisual) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (descriptionText.isNotEmpty()) {
                    Text(
                        text = descriptionText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = ink.copy(alpha = if (mutedStyle) 0.60f else 0.78f),
                            textDecoration = if (checkedVisual) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .testTag("task_description_${task.id}")
                    )
                }
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = ink.copy(alpha = 0.68f),
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = if (descriptionText.isNotEmpty()) 2.dp else 0.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = priority.label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = ink.copy(alpha = 0.68f),
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1
            )
        }
    }
}
