package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CategoryIconOption
import com.example.data.DateUtils
import com.example.data.Priority
import com.example.ui.CategoryActivityStat
import com.example.ui.HomeUiState
import com.example.ui.StreakBadge
import com.example.ui.components.GratitudeConstellationEngine
import com.example.ui.components.GratitudeSkyCanvas
import com.example.ui.components.GratitudeSkyMode
import com.example.ui.components.categoryIconVector
import com.example.ui.components.parseCategoryColor
import com.example.ui.theme.SixtyTheme
import java.util.Locale

@Composable
fun WeeklyActivityScreen(
    state: HomeUiState,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onOpenCompleted: () -> Unit = {},
    onOpenJournal: () -> Unit = {}
) {
    val colors = SixtyTheme.colors
    var showOpenPriorities by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .testTag("activity_screen_root")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .testTag("activity_list"),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 18.dp,
                bottom = 148.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (onBack != null) {
                            Surface(
                                shape = CircleShape,
                                color = colors.card,
                                border = BorderStroke(1.dp, colors.pillBorder)
                            ) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier.testTag("activity_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back",
                                        tint = colors.ink
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Weekly Activity",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Streaks, priorities & category momentum",
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.cobalt.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.cobalt.copy(alpha = 0.28f)),
                        modifier = Modifier.testTag("activity_level_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = colors.cobalt,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Lv ${state.streakLevel}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.cobalt,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }
                }
            }

            item {
                StreakHeroCard(
                    currentStreak = state.currentStreakDays,
                    bestStreak = state.bestStreakDays,
                    level = state.streakLevel,
                    levelTitle = state.streakLevelTitle,
                    xpIntoLevel = state.xpIntoCurrentLevel,
                    xpPerLevel = state.xpPerLevel,
                    weeklyXp = state.weeklyXp,
                    weeklyCounts = state.weeklyCompletedCounts
                )
            }

            item(key = "activity_journal_section") {
                ActivityJournalCard(
                    state = state,
                    onOpenJournal = onOpenJournal
                )
            }

            item {
                WeeklyBarChartCard(
                    weeklyCounts = state.weeklyCompletedCounts,
                    completedToday = state.completedTodayCount,
                    weeklyTotal = state.weeklyCompletedTotal,
                    allTimeTotal = state.completedTasks.size + state.pendingCompletedIds.size
                )
            }

            item {
                PriorityBreakdownCard(
                    weeklyCompleted = state.weeklyPriorityBreakdown,
                    activeOpen = state.activePriorityBreakdown,
                    showOpen = showOpenPriorities,
                    onToggleMode = { showOpenPriorities = it }
                )
            }

            item {
                CategoryBreakdownCard(
                    stats = state.weeklyCategoryStats
                )
            }

            item {
                StreakBadgesCard(
                    badges = state.streakBadges
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.card,
                    border = BorderStroke(1.dp, colors.pillBorder),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenCompleted)
                        .testTag("activity_open_completed_row")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.teal.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircleOutline,
                                contentDescription = null,
                                tint = colors.teal,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Completed Tasks",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.ink
                                )
                            )
                            Text(
                                text = if (state.completedTasks.isEmpty()) {
                                    "Finished tasks will appear here"
                                } else {
                                    "Browse or restore ${state.completedTasks.size} finished"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = colors.subtleInk
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityJournalCard(
    state: HomeUiState,
    onOpenJournal: () -> Unit
) {
    val colors = SixtyTheme.colors
    val todayKey = remember { DateUtils.todayKey() }
    val currentMonth = remember(todayKey) { DateUtils.yearMonthFromKey(todayKey) }
    val todayEntry = state.journalEntryFor(todayKey)
    val hasTodayEntry = todayEntry != null && (todayEntry.itemOne.isNotBlank() || todayEntry.itemTwo.isNotBlank())
    val accentColor = todayEntry?.moodEnum?.let { Color(it.accentHex) } ?: colors.cobalt
    val daysInMonth = currentMonth.lengthOfMonth()
    val allTimeEntries = remember(state.journalEntries) {
        state.journalEntries.filter { it.itemOne.isNotBlank() || it.itemTwo.isNotBlank() }
    }
    val totalStarsCount = allTimeEntries.size
    val skyLayout = remember(allTimeEntries, currentMonth, daysInMonth) {
        GratitudeConstellationEngine.buildLayout(
            entries = allTimeEntries,
            mode = GratitudeSkyMode.ALL_TIME,
            monthValue = currentMonth.monthValue,
            daysInMonth = daysInMonth
        )
    }

    val progressCaption = when {
        totalStarsCount <= 0 -> "0 stars • Unlit sky"
        totalStarsCount == 1 -> "${skyLayout.titleLabel} • 1 star"
        else -> "${skyLayout.titleLabel} • $totalStarsCount stars"
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.card,
        border = BorderStroke(
            width = 1.dp,
            color = if (hasTodayEntry) accentColor.copy(alpha = 0.28f) else colors.pillBorder
        ),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onOpenJournal)
            .testTag("activity_journal_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Gratitude Journal",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (state.journalStreakDays > 0) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accentColor.copy(alpha = 0.14f),
                            modifier = Modifier.testTag("activity_journal_streak_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "${state.journalStreakDays}d",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = accentColor,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                        }
                    }
                    Text(
                        text = if (hasTodayEntry) "Saved for Today" else "Log two notes",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (hasTodayEntry) colors.ink else colors.mutedInk,
                            fontWeight = if (hasTodayEntry) FontWeight.Medium else FontWeight.Normal
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = progressCaption,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.mutedInk,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenJournal)
                        .testTag("activity_open_journal_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(accentColor.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Open Journal",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = accentColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(116.dp)
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, Color(0xFF282E4C), RoundedCornerShape(14.dp))
                    .testTag("activity_journal_preview")
            ) {
                GratitudeSkyCanvas(
                    layout = skyLayout,
                    selectedDateKey = null,
                    reduceMotion = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun StreakHeroCard(
    currentStreak: Int,
    bestStreak: Int,
    level: Int,
    levelTitle: String,
    xpIntoLevel: Int,
    xpPerLevel: Int,
    weeklyXp: Int,
    weeklyCounts: List<Pair<String, Int>>
) {
    val colors = SixtyTheme.colors
    val xpFraction by animateFloatAsState(
        targetValue = (xpIntoLevel.toFloat() / xpPerLevel.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(420),
        label = "xpProgress"
    )
    val gradient = Brush.linearGradient(
        colors = if (colors.isDark) {
            listOf(Color(0xFF1A2942), Color(0xFF13303A))
        } else {
            listOf(Color(0xFFEAF2FF), Color(0xFFE6F8F4))
        }
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, colors.cobalt.copy(alpha = if (colors.isDark) 0.35f else 0.22f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("activity_streak_hero_card")
    ) {
        Column(
            modifier = Modifier
                .background(gradient)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.ragAmberDot.copy(alpha = 0.16f))
                            .border(1.dp, colors.ragAmberDot.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = "Current streak",
                            tint = colors.ragAmberDot,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "$currentStreak-day streak",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.ink,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        Text(
                            text = when {
                                currentStreak == 0 -> "Finish 1 task today to start your streak"
                                currentStreak >= bestStreak -> "Personal best! Keep the flame lit"
                                else -> "Best streak: $bestStreak days"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
                        )
                    }
                }
            }

            // 7-day check-in strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                weeklyCounts.forEachIndexed { idx, (label, count) ->
                    val done = count > 0
                    val isToday = idx == weeklyCounts.lastIndex
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        done && isToday -> colors.cobalt
                                        done -> colors.teal
                                        else -> colors.card.copy(alpha = 0.7f)
                                    }
                                )
                                .border(
                                    width = if (isToday && !done) 1.5.dp else 1.dp,
                                    color = when {
                                        done -> Color.Transparent
                                        isToday -> colors.cobalt
                                        else -> colors.pillBorder
                                    },
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Completed",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Text(
                                    text = "·",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = colors.subtleInk,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isToday) colors.ink else colors.mutedInk,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 10.5.sp
                            )
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Level $level · $levelTitle",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = colors.ink,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "$xpIntoLevel / $xpPerLevel XP · +$weeklyXp this week",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.mutedInk,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
                LinearProgressIndicator(
                    progress = { xpFraction },
                    color = colors.cobalt,
                    trackColor = colors.card.copy(alpha = 0.72f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            }
        }
    }
}

@Composable
private fun WeeklyBarChartCard(
    weeklyCounts: List<Pair<String, Int>>,
    completedToday: Int,
    weeklyTotal: Int,
    allTimeTotal: Int
) {
    val colors = SixtyTheme.colors
    val maxCount = remember(weeklyCounts) { (weeklyCounts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.pillBorder),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("activity_weekly_chart_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = colors.teal,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "7-Day Completions",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ActivityStatTile(label = "Today", value = "$completedToday", modifier = Modifier.weight(1f))
                ActivityStatTile(label = "Last 7d", value = "$weeklyTotal", modifier = Modifier.weight(1f))
                ActivityStatTile(label = "All time", value = "$allTimeTotal", modifier = Modifier.weight(1f))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                weeklyCounts.forEachIndexed { index, (dayLabel, count) ->
                    val isTodayBar = index == weeklyCounts.lastIndex
                    val barFraction = (count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        if (count > 0) {
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isTodayBar) colors.cobalt else colors.mutedInk,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.60f)
                                .height((barFraction * 52f).dp.coerceAtLeast(5.dp))
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    when {
                                        count == 0 -> colors.pillBorder.copy(alpha = 0.72f)
                                        isTodayBar -> colors.cobalt
                                        else -> colors.teal
                                    }
                                )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isTodayBar) colors.ink else colors.mutedInk,
                                fontWeight = if (isTodayBar) FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colors.canvas,
        border = BorderStroke(1.dp, colors.pillBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = colors.ink,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(color = colors.mutedInk)
            )
        }
    }
}

@Composable
private fun PriorityBreakdownCard(
    weeklyCompleted: Map<Priority, Int>,
    activeOpen: Map<Priority, Int>,
    showOpen: Boolean,
    onToggleMode: (Boolean) -> Unit
) {
    val colors = SixtyTheme.colors
    val counts = if (showOpen) activeOpen else weeklyCompleted
    val total = counts.values.sum()

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.pillBorder),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("activity_priority_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = null,
                        tint = colors.cobalt,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Priority Mix",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.canvas)
                        .border(1.dp, colors.pillBorder, RoundedCornerShape(14.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ModeChip(
                        label = "Done 7d",
                        selected = !showOpen,
                        onClick = { onToggleMode(false) },
                        testTag = "activity_priority_mode_done"
                    )
                    ModeChip(
                        label = "Open",
                        selected = showOpen,
                        onClick = { onToggleMode(true) },
                        testTag = "activity_priority_mode_open"
                    )
                }
            }

            // Segmented bar
            if (total > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.pillBorder.copy(alpha = 0.45f)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Priority.entries.forEach { p ->
                        val count = counts[p] ?: 0
                        if (count > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(count.toFloat())
                                    .fillMaxHeight()
                                    .background(colors.dotFor(p))
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = if (showOpen) "No open tasks right now." else "Complete tasks this week to see your priority mix.",
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Priority.entries.forEach { p ->
                    val count = counts[p] ?: 0
                    val pct = if (total > 0) ((count * 100f) / total).toInt() else 0
                    val xpVal = when (p) {
                        Priority.RED -> 30
                        Priority.AMBER -> 20
                        Priority.GREEN -> 10
                        Priority.NONE -> 5
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(colors.dotFor(p))
                            )
                            Text(
                                text = p.label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = colors.ink,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            Text(
                                text = "+$xpVal XP",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.subtleInk,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                        Text(
                            text = "$count ($pct%)",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = colors.ink,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = SixtyTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) colors.cobalt else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (selected) Color.White else colors.mutedInk,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun CategoryBreakdownCard(
    stats: List<CategoryActivityStat>
) {
    val colors = SixtyTheme.colors
    val maxCompleted = remember(stats) { (stats.maxOfOrNull { it.completedThisWeek } ?: 1).coerceAtLeast(1) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.pillBorder),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("activity_category_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = colors.cobalt,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Categories This Week",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                )
            }

            if (stats.isEmpty()) {
                Text(
                    text = "Add categories and complete tasks to track where your focus goes.",
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
                )
            } else {
                stats.forEach { stat ->
                    val tagColor = parseCategoryColor(stat.colorHex, colors.cobalt)
                    val progress = (stat.completedThisWeek.toFloat() / maxCompleted.toFloat()).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (!stat.iconName.isNullOrBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(tagColor.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = categoryIconVector(CategoryIconOption.fromDb(stat.iconName)),
                                            contentDescription = null,
                                            tint = tagColor,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(tagColor)
                                    )
                                }
                                Text(
                                    text = stat.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = colors.ink,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${stat.completedThisWeek} done · ${stat.activeCount} open",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.mutedInk,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                        LinearProgressIndicator(
                            progress = { if (stat.completedThisWeek == 0) 0f else progress },
                            color = tagColor,
                            trackColor = colors.pillBorder.copy(alpha = 0.55f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakBadgesCard(
    badges: List<StreakBadge>
) {
    val colors = SixtyTheme.colors
    val unlockedCount = remember(badges) { badges.count { it.unlocked } }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.pillBorder),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("activity_badges_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = colors.ragAmberDot,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Streak Badges",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = colors.ink
                        )
                    )
                }
                Text(
                    text = "$unlockedCount / ${badges.size}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.cobalt,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    )
                )
            }

            badges.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { badge ->
                        BadgeTile(
                            badge = badge,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeTile(
    badge: StreakBadge,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    val icon: ImageVector = when (badge.id) {
        "first_spark" -> Icons.Rounded.AutoAwesome
        "streak_3" -> Icons.Rounded.LocalFireDepartment
        "streak_7" -> Icons.Rounded.EmojiEvents
        "high_impact" -> Icons.Rounded.MilitaryTech
        "all_rounder" -> Icons.Rounded.Star
        else -> Icons.Rounded.Check
    }
    val accent = when {
        !badge.unlocked -> colors.subtleInk
        badge.id == "streak_3" || badge.id == "streak_7" -> colors.ragAmberDot
        badge.id == "all_rounder" -> colors.teal
        else -> colors.cobalt
    }

    Surface(
        modifier = modifier.testTag("activity_badge_${badge.id}"),
        shape = RoundedCornerShape(16.dp),
        color = if (badge.unlocked) accent.copy(alpha = 0.11f) else colors.canvas,
        border = BorderStroke(
            width = 1.dp,
            color = if (badge.unlocked) accent.copy(alpha = 0.35f) else colors.pillBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(
                    imageVector = if (badge.unlocked) icon else Icons.Rounded.Lock,
                    contentDescription = if (badge.unlocked) badge.title else "${badge.title} locked",
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (badge.unlocked) "Unlocked" else badge.progressLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (badge.unlocked) accent else colors.mutedInk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
            Text(
                text = badge.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = if (badge.unlocked) colors.ink else colors.mutedInk,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = badge.subtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.mutedInk,
                    fontSize = 10.5.sp
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
