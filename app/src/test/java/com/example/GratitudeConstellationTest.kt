package com.example

import androidx.compose.ui.geometry.Offset
import com.example.data.JournalEntryEntity
import com.example.data.JournalMood
import com.example.ui.components.GratitudeConstellationEngine
import com.example.ui.components.GratitudeSkyMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GratitudeConstellationTest {

    private fun entry(
        dateKey: String,
        itemOne: String,
        itemTwo: String = "",
        mood: JournalMood? = null
    ) = JournalEntryEntity(
        dateKey = dateKey,
        itemOne = itemOne,
        itemTwo = itemTwo,
        updatedAt = "${dateKey}T20:00:00.000Z",
        mood = mood?.dbValue
    )

    @Test
    fun emptySky_producesNoStarsAndUnlitTier() {
        val layout = GratitudeConstellationEngine.buildLayout(
            entries = emptyList(),
            mode = GratitudeSkyMode.MONTH,
            monthValue = 12,
            daysInMonth = 31
        )
        assertTrue(layout.stars.isEmpty())
        assertTrue(layout.connections.isEmpty())
        assertEquals("Unlit Sky", layout.galaxyTierLabel)
        assertEquals("Solstice Wing", layout.titleLabel)
    }

    @Test
    fun monthlyConstellation_keepsExistingStarCoordinatesStableWhenNewStarAdded() {
        val first = entry("2026-12-03", "Morning coffee", "Warm sun", JournalMood.COZY)
        val second = entry("2026-12-14", "Walk by the river", "Kind friend", JournalMood.CALM)

        val before = GratitudeConstellationEngine.buildLayout(
            entries = listOf(first),
            mode = GratitudeSkyMode.MONTH,
            monthValue = 12,
            daysInMonth = 31
        )
        val after = GratitudeConstellationEngine.buildLayout(
            entries = listOf(first, second),
            mode = GratitudeSkyMode.MONTH,
            monthValue = 12,
            daysInMonth = 31
        )

        assertEquals(1, before.stars.size)
        assertEquals(2, after.stars.size)
        assertEquals(1, after.connections.size)

        val firstBefore = before.stars.single()
        val firstAfter = after.stars.first { it.entry.dateKey == "2026-12-03" }
        assertEquals(firstBefore.normalizedX, firstAfter.normalizedX, 0.0001f)
        assertEquals(firstBefore.normalizedY, firstAfter.normalizedY, 0.0001f)
        assertEquals(JournalMood.COZY.accentHex, firstAfter.glowColorHex)
    }

    @Test
    fun moodGlow_usesMoodAccentOrWarmStarlightFallback() {
        val withMood = entry("2026-12-01", "Sun", mood = JournalMood.JOYFUL)
        val noMood = entry("2026-12-02", "Tea", mood = null)
        assertEquals(JournalMood.JOYFUL.accentHex, GratitudeConstellationEngine.starGlowHexFor(withMood))
        assertEquals(
            GratitudeConstellationEngine.DEFAULT_STAR_GLOW_HEX,
            GratitudeConstellationEngine.starGlowHexFor(noMood)
        )
    }

    @Test
    fun allTimeGalaxy_growsStardustAsMoreWordsAreAdded() {
        val sparse = listOf(
            entry("2026-10-01", "Coffee"),
            entry("2026-11-02", "Smile")
        )
        val rich = sparse + listOf(
            entry("2026-11-10", "Golden autumn leaves during morning stroll", "Music and laughter with family"),
            entry("2026-12-05", "Cozy blanket rain reading favorite book", "Warm soup and quiet evening"),
            entry("2026-12-20", "Peaceful sunrise ocean breeze fresh air", "Grateful heart for good health")
        )

        val sparseGalaxy = GratitudeConstellationEngine.buildLayout(sparse, GratitudeSkyMode.ALL_TIME, 12, 31)
        val richGalaxy = GratitudeConstellationEngine.buildLayout(rich, GratitudeSkyMode.ALL_TIME, 12, 31)

        assertEquals("Gratitude Galaxy", richGalaxy.titleLabel)
        assertEquals(5, richGalaxy.stars.size)
        assertEquals("Rising Cluster", richGalaxy.galaxyTierLabel)
        assertTrue(richGalaxy.stardust.size > sparseGalaxy.stardust.size)
        assertTrue(richGalaxy.totalWordsCount > sparseGalaxy.totalWordsCount)
        assertTrue(richGalaxy.connections.isNotEmpty())
    }

    @Test
    fun findNearestStar_selectsClosestWithinHitRadiusAndNullOutside() {
        val layout = GratitudeConstellationEngine.buildLayout(
            entries = listOf(
                entry("2026-12-04", "Morning light", mood = JournalMood.HOPEFUL),
                entry("2026-12-24", "Holiday eve", mood = JournalMood.GRATEFUL)
            ),
            mode = GratitudeSkyMode.MONTH,
            monthValue = 12,
            daysInMonth = 31
        )
        val target = layout.stars.first()
        val width = 1000f
        val height = 600f
        val hit = GratitudeConstellationEngine.findNearestStar(
            stars = layout.stars,
            tapOffset = Offset(target.normalizedX * width + 6f, target.normalizedY * height - 4f),
            canvasWidth = width,
            canvasHeight = height,
            maxHitRadiusPx = 40f
        )
        assertNotNull(hit)
        assertEquals(target.entry.dateKey, hit!!.entry.dateKey)

        val miss = GratitudeConstellationEngine.findNearestStar(
            stars = layout.stars,
            tapOffset = Offset(500f, 595f),
            canvasWidth = width,
            canvasHeight = height,
            maxHitRadiusPx = 10f
        )
        assertNull(miss)
    }

    @Test
    fun computeStreakDays_countsConsecutiveEntriesAndBreaksOnGap() {
        val entries = listOf(
            entry("2026-12-30", "Coffee"),
            entry("2026-12-29", "Walk"),
            entry("2026-12-28", "Music"),
            entry("2026-12-26", "Skipped 27th")
        )
        assertEquals(3, GratitudeConstellationEngine.computeStreakDays(entries, todayKey = "2026-12-30"))
        assertEquals(3, GratitudeConstellationEngine.computeStreakDays(entries, todayKey = "2026-12-31"))
        assertEquals(0, GratitudeConstellationEngine.computeStreakDays(entries, todayKey = "2027-01-02"))
        assertEquals(0, GratitudeConstellationEngine.computeStreakDays(emptyList(), todayKey = "2026-12-30"))
    }

    @Test
    fun widgetFormatting_matchesEmptySingularAndPluralStates() {
        assertEquals("Light your first star", com.example.widget.GratitudeWidgetProvider.formatSubtitle(0, "Unlit Sky"))
        assertEquals("First Spark · 1 star", com.example.widget.GratitudeWidgetProvider.formatSubtitle(1, "First Spark"))
        assertEquals("Rising Cluster · 8 stars", com.example.widget.GratitudeWidgetProvider.formatSubtitle(8, "Rising Cluster"))
        assertEquals("5d streak", com.example.widget.GratitudeWidgetProvider.formatStreakLabel(5))
    }
}
