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
    modifier: Modifier = Modifier
) {
    val colors = SixtyTheme.colors
    var isFocused by remember { mutableStateOf(false) }
    val isFilled = value.isNotBlank()

    val borderColor by animateColorAsState(
        targetValue = when {
            isFocused -> accentColor.copy(alpha = 0.72f)
            isFilled -> accentColor.copy(alpha = 0.34f)
            else -> colors.pillBorder
        },
        animationSpec = tween(220),
        label = "keepsakeBorder"
    )
    val cardElevation by animateDpAsState(
        targetValue = if (isFocused) 4.dp else 1.dp,
        animationSpec = tween(220),
        label = "keepsakeElevation"
    )
    val ribbonColor by animateColorAsState(
        targetValue = if (isFocused || isFilled) accentColor else accentColor.copy(alpha = 0.35f),
        animationSpec = tween(240),
        label = "keepsakeRibbon"
    )
    val paperTint = if (colors.isDark) {
        accentColor.copy(alpha = if (isFocused) 0.11f else 0.05f)
    } else {
        accentColor.copy(alpha = if (isFocused) 0.06f else 0.025f)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.card,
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
                                color = colors.mutedInk,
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
                                .background(accentColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Note filled",
                                tint = accentColor,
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
                                color = colors.subtleInk.copy(alpha = 0.78f)
                            )
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        maxLines = 3,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = colors.ink,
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
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isSelected) moodColor.copy(alpha = if (colors.isDark) 0.28f else 0.16f) else colors.canvas.copy(alpha = 0.6f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) moodColor else colors.pillBorder
                ),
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
                        tint = if (isSelected) moodColor else colors.mutedInk,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = mood.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (isSelected) (if (colors.isDark) Color.White else moodColor) else colors.mutedInk,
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
                color = colors.card,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.24f)),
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
                        tint = accentColor.copy(alpha = 0.8f),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = spark.trim(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.mutedInk,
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
