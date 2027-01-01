package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.JournalEntryEntity
import com.example.ui.HomeUiState
import com.example.ui.components.GratitudeConstellationEngine
import com.example.ui.components.GratitudeSkyCanvas
import com.example.ui.components.CalmGlassSurface
import com.example.ui.components.GratitudeSkyMode
import com.example.ui.components.JournalEntriesSheet
import com.example.ui.components.JournalMoodRow
import com.example.ui.components.KeepsakeEntryCard
import com.example.ui.components.MidnightSkyBackdrop
import com.example.ui.components.StarMemoryDetailCard
import com.example.ui.components.StarterPromptChipsRow
import com.example.ui.components.WordSettlingOverlay
import com.example.ui.components.extractHighlightWords
import com.example.ui.components.isReduceMotionEnabled
import com.example.ui.theme.SixtyTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SkyDeepBackdropDark = Color(0xFF080C1C)
private val SkyGlassFillDark = Color(0xFF0C1229).copy(alpha = 0.62f)
private val SkyGlassBorderDark = Color.White.copy(alpha = 0.18f)
private val SkyTextPrimaryDark = Color(0xFFF6F8FE)
private val SkyTextSecondaryDark = Color(0xFFBDC7E3)
private val SkySparkGoldDark = Color(0xFFFFE5A6)
private val SkyCreamDark = Color(0xFFFFF3D6)

@Composable
fun JournalScreen(
    state: HomeUiState,
    onBack: () -> Unit,
    onSaveEntry: (dateKey: String, itemOne: String, itemTwo: String) -> Unit,
    onDeleteEntry: (dateKey: String) -> Unit,
    modifier: Modifier = Modifier,
    showBackButton: Boolean = false,
    onSaveEntryWithMood: ((dateKey: String, itemOne: String, itemTwo: String, mood: String?) -> Unit)? = null
) {
    val colors = SixtyTheme.colors
    val isDark = colors.isDark
    val screenBg = if (isDark) SkyDeepBackdropDark else Color(0xFF46517A)
    val glassFill = if (isDark) SkyGlassFillDark else colors.card.copy(alpha = 0.92f)
    val glassBorder = if (isDark) SkyGlassBorderDark else colors.pillBorder
    val hudFillAlpha = if (isDark) null else 0.90f
    val textPrimary = if (isDark) SkyTextPrimaryDark else colors.ink
    val textSecondary = if (isDark) SkyTextSecondaryDark else colors.mutedInk
    val sparkAccent = if (isDark) SkySparkGoldDark else colors.cobalt
    val recenterText = if (isDark) SkyCreamDark else colors.cobalt
    val deleteTint = if (isDark) Color(0xFFFFB2C2) else colors.ragRedDot

    val context = LocalContext.current
    val density = LocalDensity.current
    val reduceMotion = remember { isReduceMotionEnabled(context) }
    val todayKey = remember { DateUtils.todayKey() }
    val currentMonth = remember(todayKey) { DateUtils.yearMonthFromKey(todayKey) }
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    var editingDateKey by remember { mutableStateOf(todayKey) }
    var isEditingEntry by remember { mutableStateOf(false) }
    var composerDismissedForSession by remember { mutableStateOf(false) }
    var selectedStarDateKey by remember { mutableStateOf<String?>(null) }
    var showEntriesSheet by remember { mutableStateOf(false) }
    var pendingDeleteEntry by remember { mutableStateOf<JournalEntryEntity?>(null) }
    var activeCardIndex by remember { mutableIntStateOf(0) }
    var settlingWords by remember { mutableStateOf<List<String>>(emptyList()) }
    var savedBannerText by remember { mutableStateOf<String?>(null) }

    // Interactive free-pan & pinch-to-zoom transform for the full-screen galaxy
    val scope = rememberCoroutineScope()
    var skyScale by remember { mutableFloatStateOf(1f) }
    var skyOffset by remember { mutableStateOf(Offset.Zero) }
    var recenterJob by remember { mutableStateOf<Job?>(null) }
    val isSkyMoved = kotlin.math.abs(skyScale - 1f) > 0.04f || skyOffset.getDistance() > 24f

    val todayEntry = state.journalEntryFor(todayKey)
    val hasTodayEntry = todayEntry != null && (todayEntry.itemOne.isNotBlank() || todayEntry.itemTwo.isNotBlank())

    // Transparent composer opens on entry when today has no gratitude note yet (unless dismissed) or when editing
    val showComposer = isEditingEntry || (!hasTodayEntry && !composerDismissedForSession)
    val emptyStarYFraction by animateFloatAsState(
        targetValue = if (showComposer) 0.24f else 0.45f,
        animationSpec = if (reduceMotion) tween(1) else spring(dampingRatio = 0.85f, stiffness = 260f),
        label = "emptyStarAnchorY"
    )

    fun recenterSky() {
        recenterJob?.cancel()
        if (reduceMotion) {
            skyScale = 1f
            skyOffset = Offset.Zero
            return
        }
        val startScale = skyScale
        val startOffset = skyOffset
        recenterJob = scope.launch {
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320)
            ) { fraction, _ ->
                skyScale = startScale + (1f - startScale) * fraction
                skyOffset = Offset(
                    x = startOffset.x * (1f - fraction),
                    y = startOffset.y * (1f - fraction)
                )
            }
        }
    }

    BackHandler {
        when {
            isEditingEntry -> {
                isEditingEntry = false
                editingDateKey = todayKey
            }
            else -> onBack()
        }
    }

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
            delay(3200L)
            savedBannerText = null
        }
    }

    val accentTargetColor = if (showComposer) {
        selectedMood?.let { Color(it.accentHex) } ?: colors.cobalt
    } else {
        todayEntry?.moodEnum?.let { Color(it.accentHex) } ?: colors.cobalt
    }
    val accentColor by animateColorAsState(
        targetValue = accentTargetColor,
        animationSpec = tween(260),
        label = "journalAccent"
    )

    val overlayEnter: EnterTransition = if (reduceMotion) {
        EnterTransition.None
    } else {
        fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.96f)
    }
    val overlayExit: ExitTransition = if (reduceMotion) {
        ExitTransition.None
    } else {
        fadeOut(tween(340)) + scaleOut(tween(340), targetScale = 0.95f)
    }

    val allEntriesSorted = remember(state.journalEntries) {
        state.journalEntries
            .filter { it.itemOne.isNotBlank() || it.itemTwo.isNotBlank() }
            .sortedByDescending { it.dateKey }
    }
    val allTimeFilledCount = allEntriesSorted.size

    val skyLayout = remember(state.journalEntries, currentMonth) {
        GratitudeConstellationEngine.buildLayout(
            entries = state.journalEntries,
            mode = GratitudeSkyMode.ALL_TIME,
            monthValue = currentMonth.monthValue,
            daysInMonth = currentMonth.lengthOfMonth()
        )
    }
    val selectedStar = remember(skyLayout, selectedStarDateKey) {
        selectedStarDateKey?.let { key -> skyLayout.stars.firstOrNull { it.entry.dateKey == key } }
    }

    val editingDateLabel = remember(editingDateKey, todayKey) {
        if (editingDateKey == todayKey) {
            "Today"
        } else {
            DateUtils.formatFriendlyDate(editingDateKey).ifBlank { editingDateKey }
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
            .background(screenBg)
            .testTag("journal_screen_root")
    ) {
        // Layer 0a: Fixed full-bleed sky backdrop so panning never reveals blank edges
        MidnightSkyBackdrop(
            isGalaxy = true,
            isDark = isDark,
            modifier = Modifier.fillMaxSize()
        )

        if (!isDark) {
            // Subtle feathered veil strictly behind OS status bar icons so dark light-mode icons stay readable
            val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(statusTop + 16.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFF6EEF4).copy(alpha = 0.68f),
                                Color(0xFFF6EEF4).copy(alpha = 0.24f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // Layer 0b: Always-draggable & pinch-zoomable starfield (behind composer so scrolling never conflicts)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        recenterJob?.cancel()
                        val newScale = (skyScale * zoom).coerceIn(0.85f, 4f)
                        val maxOffsetX = size.width * 0.58f + (newScale - 1f).coerceAtLeast(0f) * size.width * 0.52f
                        val maxOffsetY = size.height * 0.52f + (newScale - 1f).coerceAtLeast(0f) * size.height * 0.52f
                        skyScale = newScale
                        skyOffset = Offset(
                            x = (skyOffset.x + pan.x).coerceIn(-maxOffsetX, maxOffsetX),
                            y = (skyOffset.y + pan.y).coerceIn(-maxOffsetY, maxOffsetY)
                        )
                    }
                }
        ) {
            GratitudeSkyCanvas(
                layout = skyLayout,
                selectedDateKey = selectedStarDateKey,
                reduceMotion = reduceMotion,
                drawBackdrop = false,
                isDark = isDark,
                emptyStarCenterYFraction = emptyStarYFraction,
                onStarTapped = { tapped ->
                    if (!showComposer) {
                        selectedStarDateKey = if (selectedStarDateKey == tapped.entry.dateKey) {
                            null
                        } else {
                            tapped.entry.dateKey
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("journal_word_art_canvas")
                    .graphicsLayer {
                        scaleX = skyScale
                        scaleY = skyScale
                        translationX = skyOffset.x
                        translationY = skyOffset.y
                    }
            )
        }

        // Layer 1: Top Floating HUD (compact translucent pills)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showBackButton) {
                    CalmGlassSurface(
                        shape = CircleShape,
                        onDarkBackdrop = isDark,
                        fillAlphaOverride = hudFillAlpha
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("journal_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = textPrimary
                            )
                        }
                    }
                }

                // Compact all-time galaxy title, tier, star count, and streak pill
                CalmGlassSurface(
                    shape = RoundedCornerShape(24.dp),
                    onDarkBackdrop = isDark,
                    fillAlphaOverride = hudFillAlpha,
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = sparkAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Gratitude Galaxy",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("journal_month_title")
                            )
                            if (state.journalStreakDays > 0) {
                                JournalStreakPill(
                                    streakDays = state.journalStreakDays,
                                    accentColor = accentColor,
                                    darkSurface = isDark
                                )
                            }
                        }
                        Text(
                            text = "${skyLayout.galaxyTierLabel} • ${skyLayout.stars.size} ${if (skyLayout.stars.size == 1) "star" else "stars"} • ${skyLayout.totalWordsCount} words",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = textSecondary,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("journal_layer_stage_label")
                        )
                    }
                }

                CalmGlassSurface(
                    shape = CircleShape,
                    onDarkBackdrop = isDark,
                    fillAlphaOverride = hudFillAlpha,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { showEntriesSheet = true }
                        .testTag("journal_entries_button")
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                            contentDescription = "Entries drawer",
                            tint = textPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            if (isSkyMoved) {
                CalmGlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    onDarkBackdrop = isDark,
                    fillAlphaOverride = hudFillAlpha,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { recenterSky() }
                        .testTag("journal_fullscreen_reset_zoom")
                ) {
                    Text(
                        text = "Recenter",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = recenterText,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            // Transient confirmation pill shown right after saving as the overlay fades away
            AnimatedVisibility(
                visible = !showComposer && savedBannerText != null,
                enter = overlayEnter,
                exit = overlayExit
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isDark) Color(0xCC111834) else colors.card.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("journal_compact_saved_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (isDark) SkyCreamDark else accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = savedBannerText ?: "Star lit",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = textPrimary,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier.testTag("journal_saved_banner_title")
                        )
                    }
                }
            }
        }

        // Layer 2: Transparent readable gratitude composer overlay (fades away on save)
        AnimatedVisibility(
            visible = showComposer,
            enter = overlayEnter,
            exit = overlayExit,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = if (isImeVisible) 12.dp else 94.dp,
                    top = 92.dp
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("journal_entry_editor"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header caption strip directly over the stars
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = glassFill,
                        border = BorderStroke(1.dp, glassBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = sparkAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isEditingEntry) {
                                    "Editing $editingDateLabel"
                                } else {
                                    "Light today's star"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }

                    if (!isEditingEntry && !hasTodayEntry) {
                        Surface(
                            shape = CircleShape,
                            color = glassFill,
                            border = BorderStroke(1.dp, glassBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable { composerDismissedForSession = true }
                                .testTag("journal_hide_composer_button")
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "View sky",
                                    tint = textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                KeepsakeEntryCard(
                    indexLabel = "01",
                    promptLabel = "Something bright",
                    placeholder = "A moment, person, or tiny win...",
                    value = itemOne,
                    onValueChange = { itemOne = it },
                    accentColor = accentColor,
                    inputTestTag = "journal_item_one_input",
                    onFocused = { activeCardIndex = 0 },
                    darkTranslucent = isDark
                )

                KeepsakeEntryCard(
                    indexLabel = "02",
                    promptLabel = "One more good thing",
                    placeholder = "A quiet comfort or surprise...",
                    value = itemTwo,
                    onValueChange = { itemTwo = it },
                    accentColor = accentColor,
                    inputTestTag = "journal_item_two_input",
                    onFocused = { activeCardIndex = 1 },
                    darkTranslucent = isDark
                )

                JournalMoodRow(
                    selectedMood = selectedMood,
                    onSelectMood = { selectedMood = it },
                    darkTranslucent = isDark
                )

                StarterPromptChipsRow(
                    onPickPrompt = ::applyStarterPrompt,
                    accentColor = accentColor,
                    darkTranslucent = isDark
                )

                // Translucent action footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (existingEntry != null) {
                        Surface(
                            shape = CircleShape,
                            color = glassFill,
                            border = BorderStroke(1.dp, glassBorder)
                        ) {
                            IconButton(
                                onClick = { pendingDeleteEntry = existingEntry },
                                modifier = Modifier.testTag("journal_delete_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete entry",
                                    tint = deleteTint
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isEditingEntry) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = glassFill,
                                border = BorderStroke(1.dp, glassBorder)
                            ) {
                                TextButton(
                                    onClick = {
                                        isEditingEntry = false
                                        editingDateKey = todayKey
                                    },
                                    modifier = Modifier.testTag("journal_cancel_edit_button")
                                ) {
                                    Text(
                                        text = "Cancel",
                                        color = textSecondary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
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
                                val savedDate = editingDateKey
                                val totalAfterSave = if (existingEntry == null) {
                                    allTimeFilledCount + 1
                                } else {
                                    allTimeFilledCount.coerceAtLeast(1)
                                }
                                val tier = GratitudeConstellationEngine.galaxyTierForCount(totalAfterSave)
                                savedBannerText = if (existingEntry != null) {
                                    "Updated star in your sky"
                                } else {
                                    "New star lit • $tier"
                                }
                                isEditingEntry = false
                                composerDismissedForSession = true
                                editingDateKey = todayKey
                                selectedStarDateKey = savedDate
                                settlingWords = highlight
                            },
                            enabled = canSave,
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = Color.White,
                                disabledContainerColor = if (isDark) Color(0xFF283052).copy(alpha = 0.72f) else MaterialTheme.colorScheme.surfaceVariant,
                                disabledContentColor = if (isDark) Color(0xFF8C96B8) else colors.subtleInk
                            ),
                            modifier = Modifier.testTag("journal_save_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (existingEntry != null) "Update Star" else "Add to Sky")
                        }
                    }
                }
            }
        }

        // Layer 3: Selected star detail card + minimal bottom floating controls when composer is hidden
        AnimatedVisibility(
            visible = !showComposer,
            enter = overlayEnter,
            exit = overlayExit,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 16.dp, end = 16.dp, bottom = 94.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val activeStar = selectedStar
                if (activeStar != null) {
                    val starDateLabel = remember(activeStar.entry.dateKey, todayKey) {
                        if (activeStar.entry.dateKey == todayKey) {
                            "Today"
                        } else {
                            DateUtils.formatLongDate(activeStar.entry.dateKey)
                                .ifBlank { activeStar.entry.dateKey }
                        }
                    }
                    StarMemoryDetailCard(
                        star = activeStar,
                        dateLabel = starDateLabel,
                        darkSurface = isDark,
                        onEdit = {
                            editingDateKey = activeStar.entry.dateKey
                            isEditingEntry = true
                            composerDismissedForSession = false
                            savedBannerText = null
                        },
                        onDismiss = { selectedStarDateKey = null }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = glassFill,
                        border = BorderStroke(1.dp, glassBorder),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = if (skyLayout.stars.isEmpty()) {
                                "Drag sky • No stars lit yet"
                            } else {
                                "Drag to explore • Pinch to zoom"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(color = textSecondary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Button(
                        onClick = {
                            editingDateKey = todayKey
                            isEditingEntry = true
                            composerDismissedForSession = false
                            savedBannerText = null
                        },
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("journal_write_edit_button")
                    ) {
                        Icon(
                            imageVector = if (hasTodayEntry) Icons.Rounded.Edit else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (hasTodayEntry) "Edit Today" else "Write")
                    }
                }
            }
        }

        // Layer 4: Celebratory stardust word-settling overlay triggered on save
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

    if (showEntriesSheet) {
        JournalEntriesSheet(
            entries = allEntriesSorted,
            todayKey = todayKey,
            editingDateKey = if (showComposer) editingDateKey else null,
            accentColor = accentColor,
            onSelectEntry = { entry ->
                showEntriesSheet = false
                editingDateKey = entry.dateKey
                isEditingEntry = true
                composerDismissedForSession = false
                selectedStarDateKey = entry.dateKey
                savedBannerText = null
            },
            onDeleteRequest = { entry ->
                pendingDeleteEntry = entry
            },
            onDismiss = { showEntriesSheet = false }
        )
    }

    pendingDeleteEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { pendingDeleteEntry = null },
            containerColor = if (isDark) Color(0xFF141A33) else colors.card,
            titleContentColor = textPrimary,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Remove this star?",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    text = "This removes the gratitude entry from ${if (entry.dateKey == todayKey) "today" else DateUtils.formatLongDate(entry.dateKey)}.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = textSecondary)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEntry(entry.dateKey)
                        if (selectedStarDateKey == entry.dateKey) {
                            selectedStarDateKey = null
                        }
                        if (editingDateKey == entry.dateKey) {
                            isEditingEntry = false
                            editingDateKey = todayKey
                        }
                        pendingDeleteEntry = null
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.cobalt,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("journal_confirm_delete_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteEntry = null }) {
                    Text("Keep", color = textSecondary)
                }
            }
        )
    }
}

@Composable
private fun JournalStreakPill(
    streakDays: Int,
    accentColor: Color,
    darkSurface: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (darkSurface) accentColor.copy(alpha = 0.28f) else accentColor.copy(alpha = 0.14f),
        modifier = Modifier.testTag("journal_streak_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = null,
                tint = if (darkSurface) Color(0xFFFFE5A6) else accentColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "${streakDays}d",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (darkSurface) Color(0xFFFFF3D6) else accentColor,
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
                text = "Note two things you're thankful for each day to light up a star in your monthly constellation—and watch them grow into a glowing galaxy over time. It stays off unless you turn it on.",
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
