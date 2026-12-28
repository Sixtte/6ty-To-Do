package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DateUtils
import com.example.data.JournalMood
import com.example.ui.HomeUiState
import com.example.ui.components.JournalMoodRow
import com.example.ui.components.KeepsakeEntryCard
import com.example.ui.components.LayerMilestoneStrip
import com.example.ui.components.MonthlyLandscape
import com.example.ui.components.MonthlyLandscapeCanvas
import com.example.ui.components.StarterPromptChipsRow
import com.example.ui.components.WordSettlingOverlay
import com.example.ui.components.computeLayerRevealPlan
import com.example.ui.components.extractHighlightWords
import com.example.ui.components.isReduceMotionEnabled
import com.example.ui.components.journalMoodIcon
import com.example.ui.components.landscapeBlueprintFor
import com.example.ui.theme.SixtyTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MONTH_LABEL_FORMATTER = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
private val ENTRY_DATE_FORMATTER = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())

@Composable
fun JournalScreen(
    state: HomeUiState,
    onBack: () -> Unit,
    onSaveEntry: (dateKey: String, itemOne: String, itemTwo: String) -> Unit,
    onDeleteEntry: (dateKey: String) -> Unit,
    modifier: Modifier = Modifier,
    onSaveEntryWithMood: ((dateKey: String, itemOne: String, itemTwo: String, mood: String?) -> Unit)? = null
) {
    BackHandler(onBack = onBack)
    val colors = SixtyTheme.colors
    val context = LocalContext.current
    val reduceMotion = remember { isReduceMotionEnabled(context) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val todayKey = remember { DateUtils.todayKey() }
    val todayDate = remember(todayKey) { runCatching { LocalDate.parse(todayKey) }.getOrElse { LocalDate.now() } }
    val currentMonth = remember(todayDate) { YearMonth.from(todayDate) }

    var editingDateKey by remember { mutableStateOf(todayKey) }
    var isEditingEntry by remember { mutableStateOf(false) }
    var visibleMonth by remember { mutableStateOf(currentMonth) }
    var showFullScreenArt by remember { mutableStateOf(false) }
    var activeCardIndex by remember { mutableIntStateOf(0) }
    var settlingWords by remember { mutableStateOf<List<String>>(emptyList()) }
    var savedBannerText by remember { mutableStateOf<String?>(null) }

    val todayEntry = state.journalEntryFor(todayKey)
    val hasTodayEntry = todayEntry != null && (todayEntry.itemOne.isNotBlank() || todayEntry.itemTwo.isNotBlank())
    val isCurrentMonth = visibleMonth == currentMonth
    val showComposer = isEditingEntry || (isCurrentMonth && !hasTodayEntry)
    val showCompactSavedBanner = !showComposer && ((isCurrentMonth && hasTodayEntry) || savedBannerText != null)

    val existingEntry = state.journalEntryFor(editingDateKey)
    var itemOne by remember(editingDateKey) { mutableStateOf(existingEntry?.itemOne ?: "") }
    var itemTwo by remember(editingDateKey) { mutableStateOf(existingEntry?.itemTwo ?: "") }
    var selectedMood by remember(editingDateKey) { mutableStateOf(existingEntry?.moodEnum) }

    LaunchedEffect(existingEntry?.updatedAt, editingDateKey) {
        itemOne = existingEntry?.itemOne ?: ""
        itemTwo = existingEntry?.itemTwo ?: ""
        selectedMood = existingEntry?.moodEnum
    }

    LaunchedEffect(savedBannerText) {
        if (savedBannerText != null) {
            delay(2800L)
            savedBannerText = null
        }
    }

    val bannerMood = if (isCurrentMonth) todayEntry?.moodEnum else existingEntry?.moodEnum
    val accentTargetColor = if (showComposer) {
        selectedMood?.let { Color(it.accentHex) } ?: colors.cobalt
    } else {
        bannerMood?.let { Color(it.accentHex) } ?: colors.cobalt
    }
    val accentColor by animateColorAsState(
        targetValue = accentTargetColor,
        animationSpec = tween(260),
        label = "journalAccent"
    )

    val panelEnter: EnterTransition = if (reduceMotion) {
        EnterTransition.None
    } else {
        expandVertically(animationSpec = tween(280), expandFrom = Alignment.Top) + fadeIn(tween(220))
    }
    val panelExit: ExitTransition = if (reduceMotion) {
        ExitTransition.None
    } else {
        shrinkVertically(animationSpec = tween(260), shrinkTowards = Alignment.Top) + fadeOut(tween(180))
    }

    val monthPrefix = remember(visibleMonth) {
        "%04d-%02d".format(visibleMonth.year, visibleMonth.monthValue)
    }
    val monthEntries = remember(state.journalEntries, monthPrefix) {
        state.journalEntriesForMonth(monthPrefix).sortedByDescending { it.dateKey }
    }
    val monthlyLandscape = remember(visibleMonth) {
        MonthlyLandscape.forMonth(visibleMonth.monthValue)
    }
    val blueprint = remember(visibleMonth) {
        landscapeBlueprintFor(visibleMonth.monthValue)
    }
    val daysInMonth = visibleMonth.lengthOfMonth()
    val filledDaysCount = monthEntries.count { it.itemOne.isNotBlank() || it.itemTwo.isNotBlank() }
    val revealPlan = remember(blueprint, filledDaysCount, daysInMonth) {
        computeLayerRevealPlan(blueprint, filledDaysCount, daysInMonth)
    }

    val editingDateLabel = remember(editingDateKey, todayKey) {
        if (editingDateKey == todayKey) {
            "Today"
        } else {
            runCatching { LocalDate.parse(editingDateKey).format(ENTRY_DATE_FORMATTER) }
                .getOrDefault(editingDateKey)
        }
    }

    val canSave = itemOne.isNotBlank() || itemTwo.isNotBlank()

    fun applyStarterPrompt(spark: String) {
        val useFirst = when {
            activeCardIndex == 0 -> true
            activeCardIndex == 1 -> false
            itemOne.isBlank() -> true
            else -> false
        }
        if (useFirst) {
            itemOne = if (itemOne.isBlank()) spark else "$itemOne ${spark.trimStart()}"
        } else {
            itemTwo = if (itemTwo.isBlank()) spark else "$itemTwo ${spark.trimStart()}"
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("journal_screen_root"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.card,
                    border = BorderStroke(1.dp, colors.pillBorder)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("journal_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.ink
                        )
                    }
                }
                Text(
                    text = "Gratitude Journal",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = colors.ink
                    )
                )
                if (!isCurrentMonth || (isEditingEntry && editingDateKey != todayKey)) {
                    TextButton(
                        onClick = {
                            editingDateKey = todayKey
                            isEditingEntry = false
                            visibleMonth = currentMonth
                        },
                        modifier = Modifier.testTag("journal_today_button")
                    ) {
                        Text("Today", color = accentColor, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Progressive painting hero + collapsible inline keepsake composer / compact saved banner
                item(key = "journal_hero_stack") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AnimatedVisibility(
                            visible = showComposer,
                            enter = panelEnter,
                            exit = panelExit
                        ) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = colors.card,
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f)),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .padding(bottom = 14.dp)
                                    .testTag("journal_entry_editor")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = accentColor,
                                                modifier = Modifier.size(19.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = if (editingDateKey == todayKey) {
                                                        "Today's two thankful notes"
                                                    } else {
                                                        "Notes for $editingDateLabel"
                                                    },
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = colors.ink
                                                    )
                                                )
                                                Text(
                                                    text = if (existingEntry != null) {
                                                        "Saved for $editingDateLabel • Update below"
                                                    } else {
                                                        "Adds a touch of colour to ${monthlyLandscape.displayName}"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
                                                )
                                            }
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (state.journalStreakDays > 0) {
                                                JournalStreakPill(
                                                    streakDays = state.journalStreakDays,
                                                    accentColor = accentColor
                                                )
                                            }
                                            if (existingEntry != null) {
                                                IconButton(
                                                    onClick = {
                                                        val deletedDate = editingDateKey
                                                        onDeleteEntry(deletedDate)
                                                        isEditingEntry = false
                                                        editingDateKey = todayKey
                                                        savedBannerText = null
                                                    },
                                                    modifier = Modifier.testTag("journal_delete_entry_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Delete entry",
                                                        tint = colors.mutedInk,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            if (isEditingEntry) {
                                                IconButton(
                                                    onClick = {
                                                        isEditingEntry = false
                                                        editingDateKey = todayKey
                                                    },
                                                    modifier = Modifier.testTag("journal_cancel_edit_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = "Cancel editing",
                                                        tint = colors.mutedInk,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Mood tint selector
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "How did today feel?",
                                            style = MaterialTheme.typography.labelSmall.copy(color = colors.mutedInk)
                                        )
                                        JournalMoodRow(
                                            selectedMood = selectedMood,
                                            onSelectMood = { selectedMood = it }
                                        )
                                    }

                                    // Two warm keepsake stationery cards
                                    KeepsakeEntryCard(
                                        indexLabel = "01",
                                        promptLabel = "A small moment of warmth",
                                        placeholder = "Morning sunlight through the window…",
                                        value = itemOne,
                                        onValueChange = { itemOne = it },
                                        accentColor = accentColor,
                                        inputTestTag = "journal_item_one_input",
                                        onFocused = { activeCardIndex = 0 }
                                    )

                                    KeepsakeEntryCard(
                                        indexLabel = "02",
                                        promptLabel = "Someone or something I appreciate",
                                        placeholder = "A kind message from a friend…",
                                        value = itemTwo,
                                        onValueChange = { itemTwo = it },
                                        accentColor = accentColor,
                                        inputTestTag = "journal_item_two_input",
                                        onFocused = { activeCardIndex = 1 }
                                    )

                                    // One-tap starter prompt sparks
                                    StarterPromptChipsRow(
                                        onPickPrompt = ::applyStarterPrompt,
                                        accentColor = accentColor
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        if (isEditingEntry) {
                                            TextButton(
                                                onClick = {
                                                    isEditingEntry = false
                                                    editingDateKey = todayKey
                                                },
                                                modifier = Modifier
                                                    .padding(end = 6.dp)
                                                    .testTag("journal_cancel_edit_text_button")
                                            ) {
                                                Text(
                                                    text = "Cancel",
                                                    color = colors.mutedInk,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }

                                        Button(
                                            onClick = {
                                                val highlight = extractHighlightWords(itemOne, itemTwo, maxWords = 6)
                                                if (onSaveEntryWithMood != null) {
                                                    onSaveEntryWithMood(editingDateKey, itemOne, itemTwo, selectedMood?.dbValue)
                                                } else {
                                                    onSaveEntry(editingDateKey, itemOne, itemTwo)
                                                }
                                                val targetFilled = if (existingEntry == null && editingDateKey.startsWith(monthPrefix)) {
                                                    filledDaysCount + 1
                                                } else {
                                                    filledDaysCount.coerceAtLeast(1)
                                                }
                                                val nextPlan = computeLayerRevealPlan(blueprint, targetFilled, daysInMonth)
                                                savedBannerText = if (nextPlan.isComplete) {
                                                    "Added • Painting complete!"
                                                } else {
                                                    "Added to ${nextPlan.activeStageLabel} layer"
                                                }
                                                isEditingEntry = false
                                                editingDateKey = todayKey
                                                settlingWords = highlight
                                                coroutineScope.launch {
                                                    listState.animateScrollToItem(0)
                                                }
                                            },
                                            enabled = canSave,
                                            shape = RoundedCornerShape(20.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = accentColor,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier.testTag("journal_save_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (existingEntry != null) "Update Painting" else "Add to Painting")
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = showCompactSavedBanner,
                            enter = panelEnter,
                            exit = panelExit
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = colors.card,
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.24f)),
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp)
                                    .testTag("journal_compact_saved_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(accentColor.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = accentColor,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = savedBannerText ?: "Saved for Today",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.ink
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.testTag("journal_saved_banner_title")
                                            )
                                            Text(
                                                text = if (isCurrentMonth && hasTodayEntry) {
                                                    "Tap any entry below to edit"
                                                } else {
                                                    "Your painting has been updated"
                                                },
                                                style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val savedMoodEnum = if (isCurrentMonth) todayEntry?.moodEnum else null
                                        if (savedMoodEnum != null) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = accentColor.copy(alpha = 0.12f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = journalMoodIcon(savedMoodEnum),
                                                        contentDescription = null,
                                                        tint = accentColor,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = savedMoodEnum.label,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            color = accentColor,
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                        if (state.journalStreakDays > 0) {
                                            JournalStreakPill(
                                                streakDays = state.journalStreakDays,
                                                accentColor = accentColor
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Progressive monthly landscape canvas card
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = colors.card,
                            border = BorderStroke(1.dp, colors.pillBorder),
                            shadowElevation = 2.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    IconButton(
                                        onClick = {
                                            visibleMonth = visibleMonth.minusMonths(1)
                                            isEditingEntry = false
                                            editingDateKey = todayKey
                                            savedBannerText = null
                                        },
                                        modifier = Modifier.testTag("journal_prev_month")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                            contentDescription = "Previous month",
                                            tint = colors.ink
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = visibleMonth.format(MONTH_LABEL_FORMATTER),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = colors.ink
                                            ),
                                            modifier = Modifier.testTag("journal_month_title")
                                        )
                                        Text(
                                            text = if (filledDaysCount <= 0) {
                                                "Mystery landscape • Unfolds layer by layer"
                                            } else {
                                                monthlyLandscape.displayName
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = accentColor,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            modifier = Modifier.testTag("journal_landscape_title")
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            visibleMonth = visibleMonth.plusMonths(1)
                                            isEditingEntry = false
                                            editingDateKey = todayKey
                                            savedBannerText = null
                                        },
                                        modifier = Modifier.testTag("journal_next_month")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = "Next month",
                                            tint = colors.ink
                                        )
                                    }
                                }

                            LayerMilestoneStrip(
                                revealPlan = revealPlan,
                                filledDays = filledDaysCount,
                                daysInMonth = daysInMonth,
                                accentColor = accentColor
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 10f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(1.dp, colors.pillBorder, RoundedCornerShape(18.dp))
                                    .clickable { showFullScreenArt = true }
                                    .testTag("journal_word_art_canvas")
                            ) {
                                MonthlyLandscapeCanvas(
                                    entries = monthEntries,
                                    year = visibleMonth.year,
                                    monthValue = visibleMonth.monthValue,
                                    daysInMonth = daysInMonth,
                                    targetWidthPx = 1040,
                                    targetHeightPx = 650,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = colors.card.copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, colors.pillBorder),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Fullscreen,
                                        contentDescription = "Expand and zoom landscape",
                                        tint = colors.ink,
                                        modifier = Modifier
                                            .padding(6.dp)
                                            .size(18.dp)
                                    )
                                }
                            }

                                if (filledDaysCount > 0) {
                                    Text(
                                        text = if (revealPlan.isComplete) {
                                            "Tap to zoom & explore every layer of your finished painting."
                                        } else {
                                            "Keep logging daily to unlock the next layer • Tap to zoom in."
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(color = colors.mutedInk),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                // Entries history header
                item(key = "journal_history_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Entries in ${visibleMonth.format(MONTH_LABEL_FORMATTER)}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = colors.ink
                            )
                        )
                        Text(
                            text = "${monthEntries.size}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.mutedInk,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                }

                if (monthEntries.isEmpty()) {
                    item(key = "journal_history_empty") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.card,
                            border = BorderStroke(1.dp, colors.pillBorder)
                        ) {
                            Text(
                                text = "No entries saved for this month yet.",
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp, horizontal = 16.dp)
                            )
                        }
                    }
                } else {
                    items(items = monthEntries, key = { "jentry_${it.dateKey}" }) { entry ->
                        val dateLabel = remember(entry.dateKey, todayKey) {
                            if (entry.dateKey == todayKey) {
                                "Today"
                            } else {
                                runCatching { LocalDate.parse(entry.dateKey).format(ENTRY_DATE_FORMATTER) }
                                    .getOrDefault(entry.dateKey)
                            }
                        }
                        val entryMood = entry.moodEnum
                        val entryTint = entryMood?.let { Color(it.accentHex) } ?: accentColor
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.card,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isEditingEntry && entry.dateKey == editingDateKey) entryTint else colors.pillBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    editingDateKey = entry.dateKey
                                    isEditingEntry = true
                                    savedBannerText = null
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(0)
                                    }
                                }
                                .testTag("journal_history_item_${entry.dateKey}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp),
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
                                                color = entryTint.copy(alpha = 0.14f)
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
                                                            color = entryTint,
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
                                            style = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (entry.itemTwo.isNotBlank()) {
                                        Text(
                                            text = "02 · ${entry.itemTwo}",
                                            style = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit $dateLabel entry",
                                    tint = colors.mutedInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Celebratory floating word-settling overlay triggered on save
        if (settlingWords.isNotEmpty()) {
            WordSettlingOverlay(
                words = settlingWords,
                accentColor = accentColor,
                reduceMotion = reduceMotion,
                onFinished = { settlingWords = emptyList() },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    if (showFullScreenArt) {
        Dialog(
            onDismissRequest = { showFullScreenArt = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            var scale by remember { mutableFloatStateOf(1f) }
            var offset by remember { mutableStateOf(Offset.Zero) }

            Surface(
                color = colors.canvas,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("journal_fullscreen_art_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = visibleMonth.format(MONTH_LABEL_FORMATTER),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = colors.ink
                                )
                            )
                            Text(
                                text = if (filledDaysCount <= 0) {
                                    "Blank canvas • $filledDaysCount / $daysInMonth days"
                                } else {
                                    "${monthlyLandscape.displayName} • Layer ${revealPlan.unlockedStages}/${revealPlan.totalStages}"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk)
                            )
                        }
                        if (scale > 1.05f) {
                            TextButton(
                                onClick = {
                                    scale = 1f
                                    offset = Offset.Zero
                                },
                                modifier = Modifier.testTag("journal_fullscreen_reset_zoom")
                            ) {
                                Text("Reset", color = accentColor, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = colors.card,
                            border = BorderStroke(1.dp, colors.pillBorder)
                        ) {
                            IconButton(
                                onClick = { showFullScreenArt = false },
                                modifier = Modifier.testTag("journal_fullscreen_close")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close full screen landscape",
                                    tint = colors.ink
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (scale > 1.2f) {
                                            scale = 1f
                                            offset = Offset.Zero
                                        } else {
                                            scale = 2.4f
                                        }
                                    }
                                )
                            }
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 4f)
                                    val maxOffsetX = (newScale - 1f) * size.width * 0.45f
                                    val maxOffsetY = (newScale - 1f) * size.height * 0.35f
                                    scale = newScale
                                    offset = if (newScale <= 1.02f) {
                                        Offset.Zero
                                    } else {
                                        Offset(
                                            x = (offset.x + pan.x).coerceIn(-maxOffsetX, maxOffsetX),
                                            y = (offset.y + pan.y).coerceIn(-maxOffsetY, maxOffsetY)
                                        )
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        MonthlyLandscapeCanvas(
                            entries = monthEntries,
                            year = visibleMonth.year,
                            monthValue = visibleMonth.monthValue,
                            daysInMonth = daysInMonth,
                            targetWidthPx = 1600,
                            targetHeightPx = 1000,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 10f)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.dp, colors.pillBorder, RoundedCornerShape(18.dp))
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = offset.x
                                    translationY = offset.y
                                }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Pinch to zoom into unlocked layers • Double-tap to reset",
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.mutedInk),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun JournalStreakPill(
    streakDays: Int,
    accentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accentColor.copy(alpha = 0.14f),
        modifier = Modifier.testTag("journal_streak_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "${streakDays}d",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }
}

@Composable
fun JournalOptInDialog(
    onEnable: () -> Unit,
    onNotNow: () -> Unit
) {
    val colors = SixtyTheme.colors
    AlertDialog(
        onDismissRequest = onNotNow,
        containerColor = colors.card,
        titleContentColor = colors.ink,
        shape = RoundedCornerShape(26.dp),
        modifier = Modifier.testTag("journal_opt_in_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = colors.cobalt,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Turn on Gratitude Journal?",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = "Note two things you're thankful for each day and watch a seasonal landscape slowly build layer by layer every month. It stays off unless you turn it on.",
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.mutedInk),
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Button(
                onClick = onEnable,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.cobalt,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("journal_opt_in_enable")
            ) {
                Text("Enable")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onNotNow,
                modifier = Modifier.testTag("journal_opt_in_not_now")
            ) {
                Text("Not now", color = colors.mutedInk)
            }
        }
    )
}
