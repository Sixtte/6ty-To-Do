package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.data.DateUtils
import com.example.data.JournalEntryEntity
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class GratitudeSkyMode(val label: String) {
    MONTH("Month"),
    ALL_TIME("All-Time")
}

data class ConstellationStar(
    val entry: JournalEntryEntity,
    val normalizedX: Float,
    val normalizedY: Float,
    val baseRadiusDp: Float,
    val brightness: Float,
    val glowColorHex: Long,
    val hasFlare: Boolean,
    val twinklePhase: Float,
    val highlightWord: String?
)

data class StardustMote(
    val normalizedX: Float,
    val normalizedY: Float,
    val radiusDp: Float,
    val baseAlpha: Float,
    val colorHex: Long,
    val twinklePhase: Float
)

data class ConstellationLayout(
    val mode: GratitudeSkyMode,
    val stars: List<ConstellationStar>,
    val connections: List<Pair<Int, Int>>,
    val stardust: List<StardustMote>,
    val titleLabel: String,
    val totalWordsCount: Int,
    val galaxyTierLabel: String
)

object GratitudeConstellationEngine {

    const val DEFAULT_STAR_GLOW_HEX: Long = 0xFFFFF3D6L

    private val MONTHLY_CONSTELLATION_NAMES = listOf(
        "Winter Lantern",   // Jan
        "Frost Crown",      // Feb
        "First Sprout",     // Mar
        "Silver Rain",      // Apr
        "Sunlit Arc",       // May
        "Summer Drift",     // Jun
        "Harbor Light",     // Jul
        "Perseid Trail",    // Aug
        "Amber Compass",    // Sep
        "Harvest Lyre",     // Oct
        "Quiet Hearth",     // Nov
        "Solstice Wing"     // Dec
    )

    fun constellationNameForMonth(monthValue: Int): String {
        val idx = (monthValue - 1).coerceIn(0, MONTHLY_CONSTELLATION_NAMES.lastIndex)
        return MONTHLY_CONSTELLATION_NAMES[idx]
    }

    fun galaxyTierForCount(starCount: Int): String = when {
        starCount <= 0 -> "Unlit Sky"
        starCount < 5 -> "First Spark"
        starCount < 15 -> "Rising Cluster"
        starCount < 30 -> "Bright Nebula"
        starCount < 60 -> "Young Galaxy"
        else -> "Radiant Cosmos"
    }

    fun starGlowHexFor(entry: JournalEntryEntity): Long =
        entry.moodEnum?.accentHex ?: DEFAULT_STAR_GLOW_HEX

    fun computeStreakDays(
        entries: List<JournalEntryEntity>,
        todayKey: String = DateUtils.todayKey()
    ): Int {
        val savedDates = entries
            .filter { it.itemOne.isNotBlank() || it.itemTwo.isNotBlank() }
            .map { it.dateKey }
            .toSet()
        if (savedDates.isEmpty()) return 0
        var cursor = if (todayKey in savedDates) todayKey else DateUtils.plusDaysKey(todayKey, -1)
        if (cursor !in savedDates) return 0
        var streak = 0
        while (cursor in savedDates) {
            streak++
            cursor = DateUtils.plusDaysKey(cursor, -1)
        }
        return streak
    }

    fun buildLayout(
        entries: List<JournalEntryEntity>,
        mode: GratitudeSkyMode,
        monthValue: Int,
        daysInMonth: Int
    ): ConstellationLayout {
        val filled = entries
            .filter { it.itemOne.isNotBlank() || it.itemTwo.isNotBlank() }
            .sortedBy { it.dateKey }
        val weightedWords = extractWeightedWords(filled)
        val totalWords = weightedWords.sumOf { it.count }
        val tier = galaxyTierForCount(filled.size)

        return when (mode) {
            GratitudeSkyMode.MONTH -> buildMonthlyConstellation(
                filled = filled,
                weightedWords = weightedWords,
                monthValue = monthValue,
                daysInMonth = daysInMonth.coerceAtLeast(28),
                totalWords = totalWords,
                tier = tier
            )
            GratitudeSkyMode.ALL_TIME -> buildAllTimeGalaxy(
                filled = filled,
                weightedWords = weightedWords,
                totalWords = totalWords,
                tier = tier
            )
        }
    }

    private fun buildMonthlyConstellation(
        filled: List<JournalEntryEntity>,
        weightedWords: List<WeightedWord>,
        monthValue: Int,
        daysInMonth: Int,
        totalWords: Int,
        tier: String
    ): ConstellationLayout {
        val constellationName = constellationNameForMonth(monthValue)
        val stars = filled.map { entry ->
            val rng = Random(stableSeed("month_${entry.dateKey}"))
            val day = (DateUtils.dayOfMonthFromKey(entry.dateKey) ?: 1).coerceIn(1, daysInMonth)
            val progress = if (daysInMonth <= 1) 0.5f else (day - 1).toFloat() / (daysInMonth - 1).toFloat()

            // Anchor X along a graceful sweeping horizontal path by day-of-month so stars never jump
            val baseX = 0.09f + progress * 0.82f + (rng.nextFloat() - 0.5f) * 0.035f
            val waveSeed = monthValue * 0.72f
            val baseY = 0.50f +
                sin(progress * PI * 2.15 + waveSeed).toFloat() * 0.20f +
                cos(progress * PI * 3.4 - waveSeed * 0.5).toFloat() * 0.07f +
                (rng.nextFloat() - 0.5f) * 0.07f

            val words = extractHighlightWords(entry.itemOne, entry.itemTwo, maxWords = 6)
            val charLen = (entry.itemOne.length + entry.itemTwo.length).coerceAtMost(180)
            val brightness = (0.72f + (charLen / 180f) * 0.28f).coerceIn(0.7f, 1f)
            val radius = (3.4f + (charLen / 180f) * 2.0f + if (entry.moodEnum != null) 0.5f else 0f)

            ConstellationStar(
                entry = entry,
                normalizedX = baseX.coerceIn(0.08f, 0.92f),
                normalizedY = baseY.coerceIn(0.16f, 0.84f),
                baseRadiusDp = radius,
                brightness = brightness,
                glowColorHex = starGlowHexFor(entry),
                hasFlare = words.size >= 3 || entry.moodEnum != null,
                twinklePhase = rng.nextFloat() * (2f * PI.toFloat()),
                highlightWord = words.firstOrNull()
            )
        }

        val connections = if (stars.size >= 2) {
            (0 until stars.lastIndex).map { idx -> idx to (idx + 1) }
        } else {
            emptyList()
        }

        // Generate soft word-derived stardust around the constellation ribbon
        val stardust = buildWordStardust(
            weightedWords = weightedWords,
            isGalaxy = false,
            seedKey = "dust_m_$monthValue",
            baseAmbientCount = 28
        )

        return ConstellationLayout(
            mode = GratitudeSkyMode.MONTH,
            stars = stars,
            connections = connections,
            stardust = stardust,
            titleLabel = constellationName,
            totalWordsCount = totalWords,
            galaxyTierLabel = tier
        )
    }

    private fun buildAllTimeGalaxy(
        filled: List<JournalEntryEntity>,
        weightedWords: List<WeightedWord>,
        totalWords: Int,
        tier: String
    ): ConstellationLayout {
        val armCount = 3
        val total = filled.size.coerceAtLeast(1)

        val stars = filled.mapIndexed { idx, entry ->
            val rng = Random(stableSeed("galaxy_${entry.dateKey}"))
            val rank = idx.toFloat() / total.toFloat()
            val armIdx = idx % armCount
            val armBaseAngle = armIdx * (2.0 * PI / armCount)
            // Older entries rest near the luminous core, newer entries orbit out along spiral arms
            val radius = 0.09f + sqrt(rank) * 0.34f + (rng.nextFloat() - 0.5f) * 0.045f
            val swirl = radius * 6.8 + (rng.nextFloat() - 0.5f) * 0.42
            val angle = armBaseAngle + swirl

            // Gently elliptical aspect ratio to fit 16:10 sky cards gracefully
            val x = 0.50f + (cos(angle) * radius * 1.12).toFloat()
            val y = 0.50f + (sin(angle) * radius * 0.90).toFloat()

            val words = extractHighlightWords(entry.itemOne, entry.itemTwo, maxWords = 6)
            val charLen = (entry.itemOne.length + entry.itemTwo.length).coerceAtMost(180)
            val brightness = (0.70f + (charLen / 180f) * 0.30f).coerceIn(0.68f, 1f)
            val starRadius = (2.8f + (charLen / 180f) * 1.9f + if (entry.moodEnum != null) 0.45f else 0f)

            ConstellationStar(
                entry = entry,
                normalizedX = x.coerceIn(0.06f, 0.94f),
                normalizedY = y.coerceIn(0.10f, 0.90f),
                baseRadiusDp = starRadius,
                brightness = brightness,
                glowColorHex = starGlowHexFor(entry),
                hasFlare = words.size >= 4 || idx == filled.lastIndex,
                twinklePhase = rng.nextFloat() * (2f * PI.toFloat()),
                highlightWord = words.firstOrNull()
            )
        }

        // Weave delicate spiral threads linking adjacent stars on the same arm
        val connections = mutableListOf<Pair<Int, Int>>()
        for (i in 0 until stars.size) {
            val nextSameArm = i + armCount
            if (nextSameArm < stars.size) {
                connections.add(i to nextSameArm)
            }
        }

        val stardust = buildWordStardust(
            weightedWords = weightedWords,
            isGalaxy = true,
            seedKey = "dust_all_time",
            baseAmbientCount = 42
        )

        return ConstellationLayout(
            mode = GratitudeSkyMode.ALL_TIME,
            stars = stars,
            connections = connections,
            stardust = stardust,
            titleLabel = "Gratitude Galaxy",
            totalWordsCount = totalWords,
            galaxyTierLabel = tier
        )
    }

    private fun buildWordStardust(
        weightedWords: List<WeightedWord>,
        isGalaxy: Boolean,
        seedKey: String,
        baseAmbientCount: Int
    ): List<StardustMote> {
        val motes = ArrayList<StardustMote>(baseAmbientCount + weightedWords.size * 2)
        val ambientRng = Random(stableSeed(seedKey))
        val ambientPalette = listOf(0xFFE7ECFFL, 0xFFFCE8D5L, 0xFFC7D8FFL, 0xFFF5D4EBL)

        repeat(baseAmbientCount) {
            val x = if (isGalaxy) {
                val r = sqrt(ambientRng.nextFloat()) * 0.48f
                val theta = ambientRng.nextFloat() * 2f * PI.toFloat()
                0.5f + cos(theta) * r * 1.1f
            } else {
                ambientRng.nextFloat() * 0.96f + 0.02f
            }
            val y = if (isGalaxy) {
                val r = sqrt(ambientRng.nextFloat()) * 0.46f
                val theta = ambientRng.nextFloat() * 2f * PI.toFloat()
                0.5f + sin(theta) * r * 0.92f
            } else {
                ambientRng.nextFloat() * 0.94f + 0.03f
            }
            motes.add(
                StardustMote(
                    normalizedX = x.coerceIn(0.02f, 0.98f),
                    normalizedY = y.coerceIn(0.02f, 0.98f),
                    radiusDp = 0.6f + ambientRng.nextFloat() * 1.1f,
                    baseAlpha = 0.22f + ambientRng.nextFloat() * 0.34f,
                    colorHex = ambientPalette[ambientRng.nextInt(ambientPalette.size)],
                    twinklePhase = ambientRng.nextFloat() * 2f * PI.toFloat()
                )
            )
        }

        // Every distinct gratitude word adds glowing micro-stars so the galaxy thickens with words
        val wordDustCap = 140
        var added = 0
        for (word in weightedWords) {
            if (added >= wordDustCap) break
            val dustCount = word.count.coerceIn(1, 3)
            val wordRng = Random(stableSeed("word_${word.text}_$isGalaxy"))
            repeat(dustCount) {
                if (added >= wordDustCap) return@repeat
                val (wx, wy) = if (isGalaxy) {
                    val arm = wordRng.nextInt(3) * (2.0 * PI / 3.0)
                    val rad = 0.06f + sqrt(wordRng.nextFloat()) * 0.40f
                    val ang = arm + rad * 6.8 + (wordRng.nextFloat() - 0.5f) * 0.75
                    (0.50f + (cos(ang) * rad * 1.12).toFloat()) to
                        (0.50f + (sin(ang) * rad * 0.90).toFloat())
                } else {
                    (0.06f + wordRng.nextFloat() * 0.88f) to
                        (0.14f + wordRng.nextFloat() * 0.72f)
                }
                motes.add(
                    StardustMote(
                        normalizedX = wx.coerceIn(0.03f, 0.97f),
                        normalizedY = wy.coerceIn(0.04f, 0.96f),
                        radiusDp = 0.8f + wordRng.nextFloat() * 1.3f,
                        baseAlpha = 0.36f + wordRng.nextFloat() * 0.42f,
                        colorHex = ambientPalette[wordRng.nextInt(ambientPalette.size)],
                        twinklePhase = wordRng.nextFloat() * 2f * PI.toFloat()
                    )
                )
                added++
            }
        }
        return motes
    }

    fun findNearestStar(
        stars: List<ConstellationStar>,
        tapOffset: Offset,
        canvasWidth: Float,
        canvasHeight: Float,
        maxHitRadiusPx: Float
    ): ConstellationStar? {
        if (stars.isEmpty() || canvasWidth <= 0f || canvasHeight <= 0f) return null
        var bestStar: ConstellationStar? = null
        var bestDist = maxHitRadiusPx
        for (star in stars) {
            val sx = star.normalizedX * canvasWidth
            val sy = star.normalizedY * canvasHeight
            val dist = hypot(tapOffset.x - sx, tapOffset.y - sy)
            if (dist <= bestDist) {
                bestDist = dist
                bestStar = star
            }
        }
        return bestStar
    }

    private fun stableSeed(key: String): Long {
        var h = 1125899906842597L
        for (ch in key) {
            h = 31L * h + ch.code.toLong()
        }
        return h
    }
}

/**
 * Fixed full-bleed midnight sky gradient and soft nebula glow rendered behind the
 * transforming starfield so panning or zooming never reveals clipped edges.
 */
@Composable
fun MidnightSkyBackdrop(
    isGalaxy: Boolean = true,
    isDark: Boolean = true,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawSkyBackdrop(isGalaxy = isGalaxy, isDark = isDark)
    }
}

/**
 * Interactive Compose Canvas rendering Sydue's monthly Constellation or All-Time Spiral Galaxy.
 * Every saved memory glows with its mood tint, word count thickens surrounding stardust,
 * and tapping any star reports the selected entry via [onStarTapped].
 */
@Composable
fun GratitudeSkyCanvas(
    layout: ConstellationLayout,
    selectedDateKey: String?,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    drawBackdrop: Boolean = true,
    isDark: Boolean = true,
    emptyStarCenterYFraction: Float = 0.5f,
    onStarTapped: ((ConstellationStar) -> Unit)? = null
) {
    val density = LocalDensity.current
    val hitRadiusPx = remember(density) { with(density) { 28.dp.toPx() } }

    val twinkleTime: Float = if (reduceMotion) {
        0f
    } else {
        val infinite = rememberInfiniteTransition(label = "skyTwinkle")
        val phase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "twinklePhase"
        )
        phase
    }

    val tapModifier = if (onStarTapped != null) {
        Modifier.pointerInput(layout.stars, hitRadiusPx) {
            detectTapGestures { tapOffset ->
                val hit = GratitudeConstellationEngine.findNearestStar(
                    stars = layout.stars,
                    tapOffset = tapOffset,
                    canvasWidth = size.width.toFloat(),
                    canvasHeight = size.height.toFloat(),
                    maxHitRadiusPx = hitRadiusPx
                )
                if (hit != null) {
                    onStarTapped(hit)
                }
            }
        }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .then(tapModifier)
    ) {
        if (drawBackdrop) {
            drawSkyBackdrop(
                isGalaxy = layout.mode == GratitudeSkyMode.ALL_TIME,
                isDark = isDark
            )
        }
        drawStardustMotes(layout.stardust, twinkleTime, reduceMotion, isDark)

        if (layout.stars.isEmpty()) {
            drawGuidingEmptyStar(
                twinkleTime = twinkleTime,
                centerYFraction = emptyStarCenterYFraction,
                isDark = isDark
            )
            return@Canvas
        }

        drawConstellationFilaments(layout, isDark)

        for (star in layout.stars) {
            val isSelected = star.entry.dateKey == selectedDateKey
            drawMemoryStar(
                star = star,
                isSelected = isSelected,
                twinkleTime = twinkleTime,
                reduceMotion = reduceMotion,
                isDark = isDark
            )
        }
    }
}

private fun DrawScope.drawSkyBackdrop(isGalaxy: Boolean, isDark: Boolean) {
    if (isDark) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF080C1C),
                    Color(0xFF111632),
                    Color(0xFF1D152E)
                )
            )
        )
    } else {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF46517A),
                    Color(0xFF66567D),
                    Color(0xFF8C5F7E)
                )
            )
        )
    }

    val center = Offset(size.width * 0.5f, size.height * 0.5f)
    val maxDim = maxOf(size.width, size.height)

    // Soft upper-left cool nebula blush
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                if (isDark) Color(0xFF4C68C8).copy(alpha = if (isGalaxy) 0.16f else 0.12f)
                else Color(0xFF7E9BE6).copy(alpha = if (isGalaxy) 0.24f else 0.18f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.25f, size.height * 0.30f),
            radius = maxDim * 0.52f
        ),
        center = Offset(size.width * 0.25f, size.height * 0.30f),
        radius = maxDim * 0.52f
    )

    // Warm rose-orchid nebula depth
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                if (isDark) Color(0xFFB55A9A).copy(alpha = if (isGalaxy) 0.17f else 0.11f)
                else Color(0xFFD982B5).copy(alpha = if (isGalaxy) 0.26f else 0.19f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.78f, size.height * 0.70f),
            radius = maxDim * 0.48f
        ),
        center = Offset(size.width * 0.78f, size.height * 0.70f),
        radius = maxDim * 0.48f
    )

    // Luminous galactic core glow in All-Time view
    if (isGalaxy) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (isDark) {
                    listOf(
                        Color(0xFFFFE9C6).copy(alpha = 0.24f),
                        Color(0xFFE08CB8).copy(alpha = 0.10f),
                        Color.Transparent
                    )
                } else {
                    listOf(
                        Color(0xFFFFEBD6).copy(alpha = 0.22f),
                        Color(0xFFE7A2C6).copy(alpha = 0.12f),
                        Color.Transparent
                    )
                },
                center = center,
                radius = minOf(size.width, size.height) * 0.42f
            ),
            center = center,
            radius = minOf(size.width, size.height) * 0.42f
        )
    }
}

private fun DrawScope.drawStardustMotes(
    motes: List<StardustMote>,
    twinkleTime: Float,
    reduceMotion: Boolean,
    isDark: Boolean
) {
    val twilightPalette = listOf(
        Color(0xFFFFF8EE), // warm pearl
        Color(0xFFE9E2FF), // pale lavender
        Color(0xFFD4E7FF), // soft sky-blue
        Color(0xFFFFDFC8)  // blush-gold
    )
    for ((index, mote) in motes.withIndex()) {
        val pulse = if (reduceMotion) 1f else (0.76f + 0.24f * sin(twinkleTime + mote.twinklePhase))
        val base = if (isDark) mote.baseAlpha else (mote.baseAlpha * 1.18f)
        val alpha = (base * pulse).coerceIn(if (isDark) 0.08f else 0.24f, if (isDark) 0.92f else 0.96f)
        val dotColor = if (isDark) Color(mote.colorHex) else twilightPalette[index % twilightPalette.size]
        val radiusScale = if (isDark) 1f else 1.15f
        drawCircle(
            color = dotColor.copy(alpha = alpha),
            radius = (mote.radiusDp * radiusScale).dp.toPx(),
            center = Offset(mote.normalizedX * size.width, mote.normalizedY * size.height)
        )
    }
}

private fun DrawScope.drawGuidingEmptyStar(
    twinkleTime: Float,
    centerYFraction: Float = 0.5f,
    isDark: Boolean = true
) {
    val center = Offset(size.width * 0.5f, size.height * centerYFraction.coerceIn(0.12f, 0.85f))
    val pulse = 0.85f + 0.15f * sin(twinkleTime)
    val ringRadius = 20.dp.toPx() * pulse
    val haloColor = if (isDark) Color(0xFFFFF3D6) else Color(0xFFFFD8E8)
    val ringColor = if (isDark) Color(0xFFDCE6FF) else Color(0xFFFFF8F2)
    val crossColor = if (isDark) Color(0xFFFFF3D6) else Color(0xFFFFFFFF)

    drawCircle(
        color = haloColor.copy(alpha = (if (isDark) 0.10f else 0.18f) * pulse),
        radius = ringRadius * 2.0f,
        center = center
    )
    drawCircle(
        color = ringColor.copy(alpha = if (isDark) 0.48f else 0.78f),
        radius = ringRadius,
        center = center,
        style = Stroke(
            width = 1.4.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
        )
    )
    val arm = 8.dp.toPx()
    drawLine(
        color = crossColor.copy(alpha = if (isDark) 0.65f else 0.90f),
        start = Offset(center.x - arm, center.y),
        end = Offset(center.x + arm, center.y),
        strokeWidth = 1.4.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawLine(
        color = crossColor.copy(alpha = if (isDark) 0.65f else 0.90f),
        start = Offset(center.x, center.y - arm),
        end = Offset(center.x, center.y + arm),
        strokeWidth = 1.4.dp.toPx(),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawConstellationFilaments(
    layout: ConstellationLayout,
    isDark: Boolean
) {
    val lineAlpha = if (layout.mode == GratitudeSkyMode.ALL_TIME) {
        if (isDark) 0.16f else 0.30f
    } else {
        if (isDark) 0.34f else 0.46f
    }
    val strokePx = if (layout.mode == GratitudeSkyMode.ALL_TIME) {
        if (isDark) 0.9.dp.toPx() else 1.05.dp.toPx()
    } else {
        if (isDark) 1.1.dp.toPx() else 1.25.dp.toPx()
    }
    val filamentColor = if (isDark) Color(0xFFD9E3FF) else Color(0xFFE6DCFA)

    for ((fromIdx, toIdx) in layout.connections) {
        val from = layout.stars.getOrNull(fromIdx) ?: continue
        val to = layout.stars.getOrNull(toIdx) ?: continue
        val p1 = Offset(from.normalizedX * size.width, from.normalizedY * size.height)
        val p2 = Offset(to.normalizedX * size.width, to.normalizedY * size.height)
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(from.glowColorHex).copy(alpha = lineAlpha * 1.2f),
                    filamentColor.copy(alpha = lineAlpha),
                    Color(to.glowColorHex).copy(alpha = lineAlpha * 1.2f)
                ),
                start = p1,
                end = p2
            ),
            start = p1,
            end = p2,
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawMemoryStar(
    star: ConstellationStar,
    isSelected: Boolean,
    twinkleTime: Float,
    reduceMotion: Boolean,
    isDark: Boolean
) {
    val center = Offset(star.normalizedX * size.width, star.normalizedY * size.height)
    val twinkle = if (reduceMotion) 1f else (0.86f + 0.14f * sin(twinkleTime * 1.15f + star.twinklePhase))
    val glowColor = Color(star.glowColorHex)
    val coreRadius = star.baseRadiusDp.dp.toPx() * (if (isSelected) 1.32f else if (isDark) 1f else 1.08f)
    val haloScale = when {
        isSelected -> 5.6f
        isDark -> 3.9f
        else -> 4.6f
    }
    val haloRadius = coreRadius * haloScale * twinkle
    val peakHaloAlpha = (if (isDark) 0.58f else 0.78f) * star.brightness * twinkle
    val midHaloAlpha = (if (isDark) 0.20f else 0.34f) * star.brightness * twinkle

    // Soft mood-colored radial glow halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                glowColor.copy(alpha = peakHaloAlpha.coerceIn(0f, 0.92f)),
                glowColor.copy(alpha = midHaloAlpha.coerceIn(0f, 0.52f)),
                Color.Transparent
            ),
            center = center,
            radius = haloRadius
        ),
        center = center,
        radius = haloRadius
    )

    // Delicate 4-point cross flare for expressive stars
    if (star.hasFlare || isSelected) {
        val flareLen = coreRadius * (if (isSelected) 3.7f else if (isDark) 2.6f else 3.1f) * twinkle
        val flareAlpha = ((if (isDark) 0.62f else 0.80f) * star.brightness * twinkle).coerceIn(0.30f, 0.95f)
        val flareColor = if (isDark) glowColor else Color.White
        drawLine(
            color = flareColor.copy(alpha = flareAlpha * (if (isDark) 0.75f else 0.85f)),
            start = Offset(center.x - flareLen, center.y),
            end = Offset(center.x + flareLen, center.y),
            strokeWidth = (if (isDark) 1.1f else 1.25f).dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = flareColor.copy(alpha = flareAlpha * (if (isDark) 0.75f else 0.85f)),
            start = Offset(center.x, center.y - flareLen),
            end = Offset(center.x, center.y + flareLen),
            strokeWidth = (if (isDark) 1.1f else 1.25f).dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Crisp luminous star core (bright white center on twilight dusk blending to mood halo)
    drawCircle(
        color = glowColor.copy(alpha = if (isDark) 0.92f else 0.98f),
        radius = coreRadius * 1.16f,
        center = center
    )
    drawCircle(
        color = if (isDark) Color(0xFFFFFCF2) else Color.White,
        radius = coreRadius * (if (isDark) 0.72f else 0.82f),
        center = center
    )

    // Crisp white selection reticle ring on both twilight dusk and midnight skies
    if (isSelected) {
        drawCircle(
            color = Color.White.copy(alpha = if (isDark) 0.82f else 0.92f),
            radius = coreRadius * 2.95f,
            center = center,
            style = Stroke(width = 1.6.dp.toPx())
        )
    }
}
