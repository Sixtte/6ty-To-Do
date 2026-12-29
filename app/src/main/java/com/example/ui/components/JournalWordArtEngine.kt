package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.JournalEntryEntity
import com.example.ui.theme.SixtyTheme
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.random.Random

data class WeightedWord(
    val text: String,
    val count: Int,
    val firstSeenOrder: Int
)

data class LayerRevealPlan(
    val skyProgress: Float,
    val layerProgress: List<Float>,
    val totalStages: Int,
    val unlockedStages: Int,
    val activeStageLabel: String,
    val isComplete: Boolean
)

fun stageLabelForRole(role: LandscapeLayerRole): String = when (role) {
    LandscapeLayerRole.SKY -> "Sky"
    LandscapeLayerRole.CELESTIAL -> "Sun & Moon"
    LandscapeLayerRole.CLOUD -> "Clouds"
    LandscapeLayerRole.MOUNTAIN -> "Mountains"
    LandscapeLayerRole.HILL -> "Rolling Hills"
    LandscapeLayerRole.WATER -> "Water"
    LandscapeLayerRole.TRUNK -> "Tree Trunks"
    LandscapeLayerRole.FOLIAGE -> "Tree Canopies"
    LandscapeLayerRole.FOREGROUND -> "Foreground"
}

/**
 * Computes progressive back-to-front reveal fractions from sky to foreground.
 * With 0 filled days, nothing is revealed (true blank gallery canvas).
 * On each saved day, the active layer grows smoother & denser and unlocks the next.
 */
fun computeLayerRevealPlan(
    blueprint: LandscapeBlueprint,
    filledDays: Int,
    daysInMonth: Int
): LayerRevealPlan {
    val totalStages = blueprint.layers.size + 1 // Stage 0 = Sky
    val safeDays = daysInMonth.coerceAtLeast(1)
    if (filledDays <= 0) {
        return LayerRevealPlan(
            skyProgress = 0f,
            layerProgress = List(blueprint.layers.size) { 0f },
            totalStages = totalStages,
            unlockedStages = 0,
            activeStageLabel = "Sky",
            isComplete = false
        )
    }

    val overall = (filledDays.toFloat() / safeDays.toFloat()).coerceIn(0f, 1f)
    fun stageFraction(stageIndex: Int): Float {
        if (overall >= 1f) return 1f
        val start = stageIndex.toFloat() / totalStages.toFloat()
        val end = (stageIndex + 1).toFloat() / totalStages.toFloat()
        return ((overall - start) / (end - start)).coerceIn(0f, 1f)
    }

    val skyProgress = stageFraction(0)
    val layersProgress = blueprint.layers.indices.map { idx -> stageFraction(idx + 1) }
    val unlockedCount = (if (skyProgress > 0f) 1 else 0) + layersProgress.count { it > 0f }
    val isComplete = overall >= 1f

    val activeLabel = when {
        isComplete -> "Complete"
        layersProgress.all { it <= 0f } -> "Sky"
        else -> {
            val activeIdx = layersProgress.indexOfLast { it > 0f }.coerceAtLeast(0)
            stageLabelForRole(blueprint.layers[activeIdx].role)
        }
    }

    return LayerRevealPlan(
        skyProgress = skyProgress,
        layerProgress = layersProgress,
        totalStages = totalStages,
        unlockedStages = unlockedCount.coerceIn(0, totalStages),
        activeStageLabel = activeLabel,
        isComplete = isComplete
    )
}

private val STOP_WORDS = setOf(
    "the", "and", "for", "that", "with", "this", "from", "your", "have", "been",
    "they", "them", "what", "when", "where", "very", "just", "into", "about",
    "more", "some", "also", "then", "than", "over", "much", "will", "would",
    "could", "should", "really", "today", "thankful", "grateful", "being",
    "my", "me", "to", "of", "in", "on", "at", "is", "am", "are", "was", "were",
    "it", "its", "as", "an", "or", "so", "be", "by", "we", "us", "our", "he",
    "she", "him", "her", "his", "not", "but", "all", "can", "had", "has", "do",
    "did", "up", "out", "no", "if", "you", "their", "there", "these", "those",
    "who", "whom", "whose", "which", "because", "while", "through", "during",
    "before", "after", "again", "got", "get", "getting", "having", "made",
    "make", "things", "thing"
)

private val TOKEN_REGEX = Regex("[\\p{L}][\\p{L}'’-]*")

fun extractHighlightWords(itemOne: String, itemTwo: String, maxWords: Int = 6): List<String> {
    val raw = "$itemOne $itemTwo"
    val meaningful = LinkedHashSet<String>()
    val fallback = LinkedHashSet<String>()
    for (match in TOKEN_REGEX.findAll(raw)) {
        val cleaned = match.value.trim('\'', '’', '-').lowercase()
        if (cleaned.length < 2) continue
        val titled = cleaned.replaceFirstChar { it.uppercaseChar() }
        fallback.add(titled)
        if (cleaned !in STOP_WORDS) {
            meaningful.add(titled)
        }
    }
    return (if (meaningful.isNotEmpty()) meaningful else fallback).take(maxWords)
}

fun extractWeightedWords(entries: List<JournalEntryEntity>): List<WeightedWord> {
    val ordered = entries.sortedBy { it.dateKey }
    val counts = LinkedHashMap<String, Int>()
    val fallbackCounts = LinkedHashMap<String, Int>()

    for (entry in ordered) {
        val rawText = "${entry.itemOne} ${entry.itemTwo}"
        for (match in TOKEN_REGEX.findAll(rawText)) {
            val cleaned = match.value
                .trim('\'', '’', '-')
                .lowercase()
            if (cleaned.length < 2) continue
            fallbackCounts[cleaned] = (fallbackCounts[cleaned] ?: 0) + 1
            if (cleaned !in STOP_WORDS) {
                counts[cleaned] = (counts[cleaned] ?: 0) + 1
            }
        }
    }

    val chosen = if (counts.isNotEmpty()) counts else fallbackCounts
    var idx = 0
    return chosen.entries.map { (word, count) ->
        WeightedWord(
            text = word.replaceFirstChar { it.uppercaseChar() },
            count = count,
            firstSeenOrder = idx++
        )
    }.sortedWith(compareByDescending<WeightedWord> { it.count }.thenBy { it.firstSeenOrder })
}

/**
 * Expands the month's real journal vocabulary into a dense cycling pool so every
 * unlocked scenic layer looks richly textured even during the first days of a month.
 */
fun buildDenseWordPool(words: List<WeightedWord>, minPoolSize: Int = 90): List<WeightedWord> {
    if (words.isEmpty()) return emptyList()
    val weightedBase = ArrayList<WeightedWord>(words.size * 2)
    for (w in words) {
        val repeats = w.count.coerceIn(1, 3)
        repeat(repeats) { weightedBase.add(w) }
    }
    if (weightedBase.size >= minPoolSize) return weightedBase
    val result = ArrayList<WeightedWord>(minPoolSize)
    var i = 0
    while (result.size < minPoolSize) {
        result.add(weightedBase[i % weightedBase.size])
        i++
    }
    return result
}

private val landscapeBitmapCache = object : LruCache<String, Bitmap>(6) {}

private fun withAlpha(argb: Long, alphaFraction: Float): Int {
    val a = (alphaFraction.coerceIn(0f, 1f) * 255f).toInt()
    val r = ((argb shr 16) and 0xFF).toInt()
    val g = ((argb shr 8) and 0xFF).toInt()
    val b = (argb and 0xFF).toInt()
    return AndroidColor.argb(a, r, g, b)
}

private fun pickShadedColor(ramp: List<Long>, yFraction: Float, rng: Random): Int {
    if (ramp.isEmpty()) return AndroidColor.DKGRAY
    if (ramp.size == 1) return withAlpha(ramp[0], 0.92f)
    val jitter = (rng.nextFloat() - 0.5f) * 0.24f
    val clamped = (yFraction + jitter).coerceIn(0f, 1f)
    val idx = (clamped * (ramp.size - 1) + 0.5f).toInt().coerceIn(0, ramp.size - 1)
    return withAlpha(ramp[idx], 0.86f + rng.nextFloat() * 0.14f)
}

private fun fillBoundsWithHorizontalWords(
    canvas: AndroidCanvas,
    bounds: RectF,
    wordPool: List<WeightedWord>,
    colorsHex: List<Long>,
    baseTextSizePx: Float,
    alphaMultiplier: Float,
    boldBias: Boolean,
    rng: Random,
    cursorStart: Int,
    waveDrift: Boolean = false,
    densityProgress: Float = 1f
): Int {
    if (wordPool.isEmpty() || densityProgress <= 0f || bounds.width() <= 2f || bounds.height() <= 2f) {
        return cursorStart
    }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.LEFT
    }
    val regularTypeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    val boldTypeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)

    var cursor = cursorStart
    val rowStep = (baseTextSizePx * 1.04f).coerceAtLeast(6f)
    val startY = bounds.top + baseTextSizePx * 0.78f
    val endY = bounds.bottom + baseTextSizePx * 0.45f
    var row = 0
    var y = startY

    // Early inside a layer, leave airy breathing room so every new day visibly fills it denser.
    val placementChance = (0.30f + 0.70f * densityProgress).coerceIn(0.30f, 1f)
    val progressAlpha = (0.45f + 0.55f * densityProgress).coerceIn(0.45f, 1f)

    while (y <= endY) {
        val yFrac = ((y - bounds.top) / max(1f, bounds.height())).coerceIn(0f, 1f)
        val stagger = if (row % 2 == 1) -baseTextSizePx * 1.9f else -baseTextSizePx * 0.4f
        val waveShift = if (waveDrift) (if (row % 3 == 0) baseTextSizePx * 0.8f else -baseTextSizePx * 0.5f) else 0f
        var x = bounds.left + stagger + waveShift

        while (x < bounds.right + baseTextSizePx * 0.5f) {
            val word = wordPool[cursor % wordPool.size]
            cursor++

            val isHero = boldBias && (word.count > 1 || rng.nextFloat() < 0.42f)
            val sizeJitter = 0.86f + rng.nextFloat() * 0.30f + (if (word.count > 1) 0.08f else 0f)
            paint.textSize = (baseTextSizePx * sizeJitter).coerceAtLeast(5.5f)
            paint.typeface = if (isHero) boldTypeface else regularTypeface
            val w = paint.measureText(word.text)

            if (rng.nextFloat() <= placementChance) {
                val baseColor = pickShadedColor(colorsHex, yFrac, rng)
                val finalAlpha = (AndroidColor.alpha(baseColor) * alphaMultiplier * progressAlpha)
                    .toInt()
                    .coerceIn(38, 255)
                paint.color = AndroidColor.argb(
                    finalAlpha,
                    AndroidColor.red(baseColor),
                    AndroidColor.green(baseColor),
                    AndroidColor.blue(baseColor)
                )
                canvas.drawText(word.text, x, y, paint)
            }

            x += w + paint.textSize * (0.28f + rng.nextFloat() * 0.16f)
        }
        row++
        y += rowStep
    }
    return cursor
}

private fun fillBoundsWithVerticalWords(
    canvas: AndroidCanvas,
    bounds: RectF,
    wordPool: List<WeightedWord>,
    colorsHex: List<Long>,
    baseTextSizePx: Float,
    rng: Random,
    cursorStart: Int,
    densityProgress: Float
): Int {
    if (wordPool.isEmpty() || densityProgress <= 0f || bounds.width() <= 2f || bounds.height() <= 2f) {
        return cursorStart
    }
    canvas.save()
    val cx = bounds.centerX()
    val cy = bounds.centerY()
    canvas.rotate(-90f, cx, cy)
    val rotatedBounds = RectF(
        cx - bounds.height() * 0.55f,
        cy - bounds.width() * 0.55f,
        cx + bounds.height() * 0.55f,
        cy + bounds.width() * 0.55f
    )
    val nextCursor = fillBoundsWithHorizontalWords(
        canvas = canvas,
        bounds = rotatedBounds,
        wordPool = wordPool,
        colorsHex = colorsHex,
        baseTextSizePx = baseTextSizePx,
        alphaMultiplier = 0.96f,
        boldBias = true,
        rng = rng,
        cursorStart = cursorStart,
        densityProgress = densityProgress
    )
    canvas.restore()
    return nextCursor
}

fun renderLandscapeBitmap(
    entries: List<JournalEntryEntity>,
    year: Int,
    monthValue: Int,
    daysInMonth: Int,
    widthPx: Int,
    heightPx: Int,
    isDark: Boolean = false
): Bitmap {
    val safeW = widthPx.coerceIn(320, 1800)
    val safeH = heightPx.coerceIn(200, 1200)
    val blueprint = landscapeBlueprintFor(monthValue)
    val filledDays = entries.count { it.itemOne.isNotBlank() || it.itemTwo.isNotBlank() }
    val revealPlan = computeLayerRevealPlan(blueprint, filledDays, daysInMonth)
    val weighted = extractWeightedWords(entries)
    val wordPool = buildDenseWordPool(weighted, minPoolSize = 110)

    val signature = weighted.joinToString(",") { "${it.text}:${it.count}" }
    val cacheKey = "$year-$monthValue-$filledDays/$daysInMonth-$isDark-${safeW}x$safeH-$signature"
    landscapeBitmapCache.get(cacheKey)?.let { cached ->
        if (!cached.isRecycled) return cached
    }

    val bitmap = createBitmap(safeW, safeH)
    val canvas = AndroidCanvas(bitmap)
    val w = safeW.toFloat()
    val h = safeH.toFloat()
    val rng = Random(year * 1009L + monthValue * 97L + 13L)

    // Quiet gallery parchment base — never spoils the full painting at 0 days!
    val parchmentColor = if (isDark) {
        AndroidColor.rgb(34, 27, 32)
    } else {
        AndroidColor.rgb(252, 246, 248)
    }
    canvas.drawColor(parchmentColor)

    if (filledDays <= 0 || wordPool.isEmpty()) {
        // Subtle corner gallery marks hinting at the blank canvas waiting for Day 1
        val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) AndroidColor.argb(48, 255, 224, 236) else AndroidColor.argb(44, 122, 57, 234)
            strokeWidth = max(2f, minOf(w, h) * 0.004f)
            style = Paint.Style.STROKE
        }
        val pad = minOf(w, h) * 0.055f
        val len = minOf(w, h) * 0.065f
        // Top-left
        canvas.drawLine(pad, pad, pad + len, pad, markPaint)
        canvas.drawLine(pad, pad, pad, pad + len, markPaint)
        // Top-right
        canvas.drawLine(w - pad, pad, w - pad - len, pad, markPaint)
        canvas.drawLine(w - pad, pad, w - pad, pad + len, markPaint)
        // Bottom-left
        canvas.drawLine(pad, h - pad, pad + len, h - pad, markPaint)
        canvas.drawLine(pad, h - pad, pad, h - pad - len, markPaint)
        // Bottom-right
        canvas.drawLine(w - pad, h - pad, w - pad - len, h - pad, markPaint)
        canvas.drawLine(w - pad, h - pad, w - pad, h - pad - len, markPaint)

        landscapeBitmapCache.put(cacheKey, bitmap)
        return bitmap
    }

    val baseUnit = minOf(w, h) * 0.0255f
    var cursor = 0

    // Stage 0: Sky wash & airy sky words appear proportionally as Day 1 begins
    if (revealPlan.skyProgress > 0f) {
        val skyAlpha = (0.38f + 0.62f * revealPlan.skyProgress).coerceIn(0.38f, 1f)
        val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h * 0.72f,
                withAlpha(blueprint.skyTopHex, skyAlpha),
                withAlpha(blueprint.skyHorizonHex, skyAlpha * 0.96f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, skyPaint)

        cursor = fillBoundsWithHorizontalWords(
            canvas = canvas,
            bounds = RectF(0f, 0f, w, h * 0.62f),
            wordPool = wordPool,
            colorsHex = blueprint.skyWordColorsHex,
            baseTextSizePx = baseUnit * 0.96f,
            alphaMultiplier = 0.56f,
            boldBias = false,
            rng = rng,
            cursorStart = cursor,
            densityProgress = revealPlan.skyProgress
        )
    }

    // Subsequent stages: strictly paint ONLY unlocked scenic layers back-to-front
    val washPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = max(1f, minOf(w, h) * 0.0022f)
    }

    blueprint.layers.forEachIndexed { idx, layer ->
        val progress = revealPlan.layerProgress.getOrElse(idx) { 0f }
        if (progress <= 0f) return@forEachIndexed

        val path = layer.buildPath(w, h)
        val bounds = RectF()
        path.computeBounds(bounds, true)

        val smoothWashAlpha = layer.washAlpha * (0.32f + 0.68f * progress)
        washPaint.color = withAlpha(layer.washColorHex, smoothWashAlpha)
        canvas.drawPath(path, washPaint)

        canvas.withClip(path) {
            cursor = if (layer.vertical) {
                fillBoundsWithVerticalWords(
                    canvas = this,
                    bounds = bounds,
                    wordPool = wordPool,
                    colorsHex = layer.wordColorsHex,
                    baseTextSizePx = baseUnit * layer.wordScale,
                    rng = rng,
                    cursorStart = cursor,
                    densityProgress = progress
                )
            } else {
                fillBoundsWithHorizontalWords(
                    canvas = this,
                    bounds = bounds,
                    wordPool = wordPool,
                    colorsHex = layer.wordColorsHex,
                    baseTextSizePx = baseUnit * layer.wordScale,
                    alphaMultiplier = if (layer.role == LandscapeLayerRole.WATER) 0.78f else 0.94f,
                    boldBias = layer.boldBias,
                    rng = rng,
                    cursorStart = cursor,
                    waveDrift = layer.role == LandscapeLayerRole.WATER,
                    densityProgress = progress
                )
            }
        }

        if (layer.role == LandscapeLayerRole.FOLIAGE || layer.role == LandscapeLayerRole.MOUNTAIN) {
            edgePaint.color = withAlpha(layer.wordColorsHex.lastOrNull() ?: layer.washColorHex, 0.16f * progress)
            canvas.drawPath(path, edgePaint)
        }
    }

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = max(2f, minOf(w, h) * 0.004f)
        color = AndroidColor.argb(30, 0, 0, 0)
    }
    canvas.drawRect(0f, 0f, w, h, borderPaint)

    landscapeBitmapCache.put(cacheKey, bitmap)
    return bitmap
}

@Composable
fun MonthlyLandscapeCanvas(
    entries: List<JournalEntryEntity>,
    year: Int,
    monthValue: Int,
    daysInMonth: Int,
    modifier: Modifier = Modifier,
    targetWidthPx: Int = 1040,
    targetHeightPx: Int = 650,
    emptyLabel: String = "Your sky begins with today's first two thankful things."
) {
    val colors = SixtyTheme.colors
    val isDark = colors.isDark
    val filledDays = remember(entries) {
        entries.count { it.itemOne.isNotBlank() || it.itemTwo.isNotBlank() }
    }
    val signature = remember(entries) {
        entries.sortedBy { it.dateKey }.joinToString("|") { "${it.dateKey}:${it.itemOne}:${it.itemTwo}" }
    }

    val renderedBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = year,
        key2 = monthValue,
        key3 = "$filledDays/$daysInMonth-$isDark-$signature-$targetWidthPx-$targetHeightPx"
    ) {
        value = withContext(Dispatchers.Default) {
            renderLandscapeBitmap(
                entries = entries,
                year = year,
                monthValue = monthValue,
                daysInMonth = daysInMonth,
                widthPx = targetWidthPx,
                heightPx = targetHeightPx,
                isDark = isDark
            )
        }
    }

    Box(
        modifier = modifier.background(colors.canvas),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(
            targetState = renderedBitmap,
            animationSpec = tween(durationMillis = 380),
            label = "landscapeRevealFade"
        ) { bmp ->
            if (bmp != null && !bmp.isRecycled) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "${MonthlyLandscape.forMonth(monthValue).displayName} word landscape",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (filledDays <= 0) {
            val isCompactPreview = targetWidthPx < 500
            Surface(
                shape = RoundedCornerShape(if (isCompactPreview) 10.dp else 16.dp),
                color = if (isDark) Color.White.copy(alpha = 0.08f) else colors.cobalt.copy(alpha = 0.08f),
                modifier = Modifier.padding(horizontal = if (isCompactPreview) 8.dp else 24.dp)
            ) {
                Text(
                    text = emptyLabel,
                    style = (if (isCompactPreview) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall)
                        .copy(color = colors.mutedInk),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(
                        horizontal = if (isCompactPreview) 8.dp else 16.dp,
                        vertical = if (isCompactPreview) 4.dp else 10.dp
                    )
                )
            }
        }
    }
}
