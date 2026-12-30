package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.JournalEntryEntity

/**
 * Frosted midnight modal bottom sheet displaying saved gratitude memories so the main
 * Journal screen stays an unobstructed full-screen interactive star sky.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalEntriesSheet(
    skyMode: GratitudeSkyMode,
    monthLabel: String,
    entries: List<JournalEntryEntity>,
    todayKey: String,
    editingDateKey: String?,
    accentColor: Color,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectEntry: (JournalEntryEntity) -> Unit,
    onDeleteRequest: (JournalEntryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0E1328),
        contentColor = Color(0xFFF3F6FD),
        scrimColor = Color.Black.copy(alpha = 0.56f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("journal_entries_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (skyMode == GratitudeSkyMode.MONTH) {
                    IconButton(
                        onClick = onPreviousMonth,
                        modifier = Modifier.testTag("journal_sheet_prev_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous month",
                            tint = Color(0xFFE6ECFC)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = monthLabel,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF6F8FE)
                            )
                        )
                        Text(
                            text = "${entries.size} ${if (entries.size == 1) "star" else "stars"}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFF9EAAC9),
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                    IconButton(
                        onClick = onNextMonth,
                        modifier = Modifier.testTag("journal_sheet_next_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next month",
                            tint = Color(0xFFE6ECFC)
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "All Memories",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF6F8FE)
                            )
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.08f)
                    ) {
                        Text(
                            text = "${entries.size} ${if (entries.size == 1) "star" else "stars"}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFFD1DAF1),
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (entries.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (skyMode == GratitudeSkyMode.MONTH) {
                            "No stars lit in $monthLabel yet."
                        } else {
                            "Your galaxy is quiet for now.\nWrite today's two thankful notes to light the first star."
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFFB4BFE0)),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 20.dp)
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(items = entries, key = { "sheet_jentry_${it.dateKey}" }) { entry ->
                        val dateLabel = remember(entry.dateKey, todayKey) {
                            if (entry.dateKey == todayKey) {
                                "Today"
                            } else {
                                DateUtils.formatFriendlyDate(entry.dateKey).ifBlank { entry.dateKey }
                            }
                        }
                        val entryMood = entry.moodEnum
                        val entryTint = entryMood?.let { Color(it.accentHex) } ?: accentColor
                        val isHighlighted = entry.dateKey == editingDateKey

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White.copy(alpha = if (isHighlighted) 0.11f else 0.06f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isHighlighted) entryTint.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.12f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onSelectEntry(entry) }
                                .testTag("journal_history_item_${entry.dateKey}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = dateLabel,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = entryTint,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                        if (entryMood != null) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = entryTint.copy(alpha = 0.22f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = journalMoodIcon(entryMood),
                                                        contentDescription = null,
                                                        tint = entryTint,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = entryMood.label,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = Color(0xFFF3F6FD),
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (entry.itemOne.isNotBlank()) {
                                        Text(
                                            text = "01 · ${entry.itemOne}",
                                            style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFFF3F6FD)),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (entry.itemTwo.isNotBlank()) {
                                        Text(
                                            text = "02 · ${entry.itemTwo}",
                                            style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFFE1E6F5)),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onDeleteRequest(entry) },
                                        modifier = Modifier.testTag("journal_sheet_delete_${entry.dateKey}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete $dateLabel entry",
                                            tint = Color(0xFF9EAAC9),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit $dateLabel entry",
                                        tint = Color(0xFFD0D9F0),
                                        modifier = Modifier
                                            .padding(end = 10.dp)
                                            .size(18.dp)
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
