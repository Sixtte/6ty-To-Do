package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.JournalMood
import com.example.ui.theme.SixtyTheme
import kotlin.math.roundToInt
import kotlin.math.sin

val JOURNAL_STARTER_PROMPTS = listOf(
    "A quiet cup of ",
    "Made me smile: ",
    "Outside today: ",
    "Kind words from ",
    "Something cozy: ",
    "A tiny win: "
)

fun journalMoodIcon(mood: JournalMood): ImageVector = when (mood) {
    JournalMood.CALM -> Icons.Rounded.Spa
    JournalMood.JOYFUL -> Icons.Rounded.WbSunny
    JournalMood.COZY -> Icons.Rounded.LocalCafe
    JournalMood.GRATEFUL -> Icons.Rounded.Favorite
    JournalMood.INSPIRED -> Icons.Rounded.Lightbulb
    JournalMood.HOPEFUL -> Icons.Rounded.WbTwilight
}

@Composable
fun KeepsakeEntryCard(
    indexLabel: String,
    promptLabel: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    accentColor: Color,
    inputTestTag: String,
    onFocused: () -> Unit,
    darkTranslucent: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    var isFocused by remember { mutableStateOf(false) }
    val isFilled = value.isNotBlank()

    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused -> accentColor.copy(alpha = if (darkTranslucent) 0.9f else 0.72f)
            isFilled -> accentColor.copy(alpha = if (darkTranslucent) 0.56f else 0.34f)
            darkTranslucent -> Color.White.copy(alpha = 0.22f)
            else -> colors.pillBorder
        },
        animationSpec = tween(220),
        label = "keepsakeBorder"
    )
    val cardElevation by animateDpAsState(
        targetValue = when {
            darkTranslucent -> 0.dp
            isFocused -> 4.dp
            else -> 1.dp
        },
        animationSpec = tween(220),
        label = "keepsakeElevation"
    )
    val ribbonColor by animateColorAsState(
        targetValue = if (isFocused || isFilled) accentColor else accentColor.copy(alpha = if (darkTranslucent) 0.6f else 0.35f),
        animationSpec = tween(240),
        label = "keepsakeRibbon"
    )
    val surfaceFill = if (darkTranslucent) {
        Color(0xFF0C1127).copy(alpha = if (isFocused) 0.76f else 0.58f)
    } else {
        colors.card
    }
    val paperTint = when {
        darkTranslucent -> accentColor.copy(alpha = if (isFocused) 0.14f else 0.06f)
        colors.isDark -> accentColor.copy(alpha = if (isFocused) 0.11f else 0.05f)
        else -> accentColor.copy(alpha = if (isFocused) 0.06f else 0.025f)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = surfaceFill,
        border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor),
        shadowElevation = cardElevation,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(paperTint)
                .heightIn(min = 82.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left botanical stationery ribbon
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(68.dp)
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(ribbonColor)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 13.dp, end = 12.dp, top = 11.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = indexLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                letterSpacing = 0.6.sp
                            )
                        )
                        Text(
                            text = promptLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (darkTranslucent) Color(0xFFD6DDF2) else colors.mutedInk,
                                fontStyle = FontStyle.Italic
                            )
                        )
                    }
                    AnimatedVisibility(
                        visible = isFilled,
                        enter = scaleIn(tween(180)) + fadeIn(tween(160)),
                        exit = scaleOut(tween(140)) + fadeOut(tween(120))
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = if (darkTranslucent) 0.28f else 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Note filled",
                                tint = if (darkTranslucent) Color.White else accentColor,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 1.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                color = if (darkTranslucent) {
                                    Color(0xFFB4BFE0).copy(alpha = 0.85f)
                                } else {
                                    colors.subtleInk.copy(alpha = 0.78f)
                                }
                            )
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        maxLines = 3,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = if (darkTranslucent) Color(0xFFF6F8FE) else colors.ink,
                            lineHeight = 22.sp
                        ),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        cursorBrush = SolidColor(accentColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { state ->
                                isFocused = state.isFocused
                                if (state.isFocused) onFocused()
                            }
                            .testTag(inputTestTag)
                    )
                }
            }
        }
    }
}

@Composable
fun JournalMoodRow(
    selectedMood: JournalMood?,
    onSelectMood: (JournalMood?) -> Unit,
    darkTranslucent: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        JournalMood.entries.forEach { mood ->
            val isSelected = selectedMood == mood
            val moodColor = Color(mood.accentHex)
            val chipFill = when {
                isSelected && darkTranslucent -> moodColor.copy(alpha = 0.36f)
                isSelected -> moodColor.copy(alpha = if (colors.isDark) 0.28f else 0.16f)
                darkTranslucent -> Color(0xFF0D132B).copy(alpha = 0.62f)
                else -> colors.canvas.copy(alpha = 0.6f)
            }
            val chipBorder = when {
                isSelected -> moodColor
                darkTranslucent -> Color.White.copy(alpha = 0.20f)
                else -> colors.pillBorder
            }
            val chipContent = when {
                isSelected && (darkTranslucent || colors.isDark) -> Color.White
                isSelected -> moodColor
                darkTranslucent -> Color(0xFFDCE2F4)
                else -> colors.mutedInk
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = chipFill,
                border = BorderStroke(width = 1.dp, color = chipBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelectMood(if (isSelected) null else mood) }
                    .testTag("journal_mood_${mood.dbValue}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = journalMoodIcon(mood),
                        contentDescription = null,
                        tint = if (isSelected) moodColor else chipContent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = mood.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = chipContent,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun StarterPromptChipsRow(
    onPickPrompt: (String) -> Unit,
    accentColor: Color,
    darkTranslucent: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        JOURNAL_STARTER_PROMPTS.forEachIndexed { idx, spark ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (darkTranslucent) Color(0xFF0D132B).copy(alpha = 0.56f) else colors.card,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (darkTranslucent) Color.White.copy(alpha = 0.18f) else accentColor.copy(alpha = 0.24f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onPickPrompt(spark) }
                    .testTag("journal_prompt_chip_$idx")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (darkTranslucent) Color(0xFFFFE5A6) else accentColor.copy(alpha = 0.8f),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = spark.trim(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (darkTranslucent) Color(0xFFE0E5F5) else colors.mutedInk,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun LayerMilestoneStrip(
    revealPlan: LayerRevealPlan,
    filledDays: Int,
    daysInMonth: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = when {
                    filledDays <= 0 -> "Canvas empty • Layer 0 / ${revealPlan.totalStages}"
                    revealPlan.isComplete -> "Scene complete • All ${revealPlan.totalStages} layers painted"
                    else -> "Building: ${revealPlan.activeStageLabel} • Layer ${revealPlan.unlockedStages} / ${revealPlan.totalStages}"
                },
                style = MaterialTheme.typography.labelMedium.copy(
                    color = colors.ink,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                modifier = Modifier.testTag("journal_layer_stage_label")
            )
            Text(
                text = "$filledDays / $daysInMonth days",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.mutedInk,
                    fontFeatureSettings = "tnum"
                )
            )
        }

        // Segmented layer bar matching each scenic layer from sky to foreground
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (stage in 0 until revealPlan.totalStages) {
                val fillFraction = when {
                    stage == 0 -> revealPlan.skyProgress
                    else -> revealPlan.layerProgress.getOrElse(stage - 1) { 0f }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(accentColor.copy(alpha = 0.14f))
                ) {
                    if (fillFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fillFraction.coerceIn(0f, 1f))
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(accentColor)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Lightweight celebratory animation floating newly saved gratitude words toward
 * the landscape painting frame and fading cleanly as they settle into the scene.
 */
@Composable
fun WordSettlingOverlay(
    words: List<String>,
    accentColor: Color,
    reduceMotion: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (words.isEmpty()) return
    val progress = remember(words) { Animatable(0f) }

    LaunchedEffect(words) {
        if (reduceMotion) {
            progress.snapTo(1f)
            onFinished()
        } else {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing)
            )
            onFinished()
        }
    }

    val t = progress.value
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("journal_word_settling_overlay"),
        contentAlignment = Alignment.Center
    ) {
        words.take(6).forEachIndexed { idx, word ->
            val delay = (idx * 0.07f)
            val localT = ((t - delay) / (1f - delay).coerceAtLeast(0.2f)).coerceIn(0f, 1f)
            val startX = (idx - (words.size.coerceAtMost(6) - 1) / 2f) * 52f
            val driftX = startX * (1f - localT * 0.65f) + sin(localT * Math.PI).toFloat() * (if (idx % 2 == 0) 14f else -14f)
            val driftY = (1f - localT) * 180f - localT * 70f
            val alpha = when {
                localT < 0.16f -> localT / 0.16f
                localT > 0.72f -> (1f - localT) / 0.28f
                else -> 1f
            }.coerceIn(0f, 1f)
            val scale = 0.85f + sin(localT * Math.PI).toFloat() * 0.28f

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = accentColor.copy(alpha = 0.90f),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .offset { IntOffset(driftX.roundToInt(), driftY.roundToInt()) }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .alpha(alpha)
            ) {
                Text(
                    text = word,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun SkyModeSegmentedToggle(
    mode: GratitudeSkyMode,
    onSelectMode: (GratitudeSkyMode) -> Unit,
    accentColor: Color,
    darkSurface: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    val containerBg = if (darkSurface) Color.White.copy(alpha = 0.12f) else colors.canvas
    val borderCol = if (darkSurface) Color.White.copy(alpha = 0.18f) else colors.pillBorder
    val inactiveInk = if (darkSurface) Color(0xFFD6DAE8) else colors.mutedInk

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerBg,
        border = BorderStroke(1.dp, borderCol),
        modifier = modifier.testTag("journal_sky_mode_toggle")
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GratitudeSkyMode.entries.forEach { option ->
                val selected = mode == option
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) accentColor else Color.Transparent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectMode(option) }
                        .testTag(
                            if (option == GratitudeSkyMode.MONTH) "journal_sky_mode_month"
                            else "journal_sky_mode_all_time"
                        )
                        .semantics { this.selected = selected }
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (selected) Color.White else inactiveInk,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ConstellationMilestoneStrip(
    mode: GratitudeSkyMode,
    starCount: Int,
    daysInMonth: Int,
    totalWordsCount: Int,
    tierLabel: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    val isGalaxy = mode == GratitudeSkyMode.ALL_TIME
    val progressFraction = if (isGalaxy) {
        when {
            starCount <= 0 -> 0f
            starCount < 5 -> starCount / 5f
            starCount < 15 -> starCount / 15f
            starCount < 30 -> starCount / 30f
            starCount < 60 -> starCount / 60f
            else -> 1f
        }.coerceIn(0f, 1f)
    } else {
        (starCount.toFloat() / daysInMonth.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    }

    val statusText = when {
        starCount <= 0 -> if (isGalaxy) "Unlit Sky • 0 stars" else "Unlit Sky • 0 / $daysInMonth stars"
        isGalaxy -> "$tierLabel • $starCount ${if (starCount == 1) "star" else "stars"} • $totalWordsCount words"
        else -> "$starCount / $daysInMonth stars lit • $totalWordsCount words"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = colors.ink,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                modifier = Modifier.testTag("journal_layer_stage_label")
            )
            if (isGalaxy && starCount > 0) {
                Text(
                    text = tierLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(accentColor.copy(alpha = 0.14f))
        ) {
            if (progressFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(accentColor)
                )
            }
        }
    }
}

@Composable
fun StarMemoryDetailCard(
    star: ConstellationStar,
    dateLabel: String,
    onEdit: () -> Unit,
    onDismiss: () -> Unit,
    darkSurface: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    val mood = star.entry.moodEnum
    val glowColor = Color(star.glowColorHex)
    val cardColor = if (darkSurface) Color(0xFF141930) else colors.card
    val titleInk = if (darkSurface) Color(0xFFF6F7FB) else colors.ink
    val bodyInk = if (darkSurface) Color(0xFFDDE2F0) else colors.ink
    val mutedInk = if (darkSurface) Color(0xFFA9B2CC) else colors.mutedInk
    val borderCol = glowColor.copy(alpha = if (darkSurface) 0.50f else 0.40f)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardColor,
        border = BorderStroke(1.dp, borderCol),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("journal_star_memory_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(glowColor)
                    )
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = titleInk,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    if (mood != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = glowColor.copy(alpha = 0.18f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = journalMoodIcon(mood),
                                    contentDescription = null,
                                    tint = glowColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = mood.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = glowColor,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.TextButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("journal_star_memory_edit")
                    ) {
                        Text(
                            text = "Edit",
                            color = glowColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    androidx.compose.material3.IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("journal_star_memory_close")
                    ) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Rounded.Close,
                            contentDescription = "Close memory",
                            tint = mutedInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (star.entry.itemOne.isNotBlank()) {
                Text(
                    text = "01 · ${star.entry.itemOne}",
                    style = MaterialTheme.typography.bodyMedium.copy(color = bodyInk)
                )
            }
            if (star.entry.itemTwo.isNotBlank()) {
                Text(
                    text = "02 · ${star.entry.itemTwo}",
                    style = MaterialTheme.typography.bodyMedium.copy(color = bodyInk)
                )
            }
        }
    }
}

