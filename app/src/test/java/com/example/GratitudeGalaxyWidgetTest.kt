package com.example

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.example.data.DateUtils
import com.example.data.JournalEntryEntity
import com.example.data.JournalMood
import com.example.ui.HomeUiState
import com.example.ui.components.GratitudeConstellationEngine
import com.example.ui.components.GratitudeSkyMode
import com.example.ui.screens.JournalScreen
import com.example.ui.theme.SixtyTheme
import com.example.widget.GratitudeGalaxyBitmapRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GratitudeGalaxyWidgetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun galaxyBitmapRenderer_rendersEmptyAndPopulatedBitmaps() {
        val emptyLayout = GratitudeConstellationEngine.buildLayout(
            entries = emptyList(),
            mode = GratitudeSkyMode.ALL_TIME,
            monthValue = 12,
            daysInMonth = 31
        )
        val populatedLayout = GratitudeConstellationEngine.buildLayout(
            entries = listOf(
                JournalEntryEntity("2026-12-28", "Warm tea", "Quiet rain", "2026-12-28T20:00:00.000Z", JournalMood.COZY.dbValue),
                JournalEntryEntity("2026-12-29", "Evening walk", "Kind note", "2026-12-29T20:00:00.000Z", JournalMood.CALM.dbValue),
                JournalEntryEntity("2026-12-30", "Sunshine", "Family dinner", "2026-12-30T20:00:00.000Z", JournalMood.JOYFUL.dbValue)
            ),
            mode = GratitudeSkyMode.ALL_TIME,
            monthValue = 12,
            daysInMonth = 31
        )

        val emptyBmp = GratitudeGalaxyBitmapRenderer.render(emptyLayout, 640, 320, 2f)
        val fullBmp = GratitudeGalaxyBitmapRenderer.render(populatedLayout, 640, 320, 2f)
        val clampedSmallBmp = GratitudeGalaxyBitmapRenderer.render(populatedLayout, 10, 10, 1f)
        val clampedLargeBmp = GratitudeGalaxyBitmapRenderer.render(populatedLayout, 1600, 1200, 3f)

        assertEquals(640, emptyBmp.width)
        assertEquals(320, emptyBmp.height)
        assertEquals(Bitmap.Config.ARGB_8888, emptyBmp.config)
        assertEquals(false, emptyBmp.isRecycled)
        assertEquals(640, fullBmp.width)
        assertEquals(320, fullBmp.height)
        assertEquals(false, fullBmp.isRecycled)
        assertEquals(220, clampedSmallBmp.width)
        assertEquals(120, clampedSmallBmp.height)
        assertEquals(1024, clampedLargeBmp.width)
        assertEquals(768, clampedLargeBmp.height)
    }

    @Test
    fun journalScreen_allowsPanningAtDefaultZoomAndRecentering() {
        val today = DateUtils.todayKey()
        val entry = JournalEntryEntity(today, "Morning sun", "Fresh air", "${today}T09:00:00.000Z", JournalMood.CALM.dbValue)

        composeTestRule.setContent {
            SixtyTheme(darkTheme = true) {
                JournalScreen(
                    state = HomeUiState(journalEntries = listOf(entry), isLoaded = true),
                    onBack = {},
                    onSaveEntry = { _, _, _ -> },
                    onDeleteEntry = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("journal_fullscreen_reset_zoom").assertDoesNotExist()

        // Dragging on the sky at default 1x zoom pans freely and shows the Recenter pill
        composeTestRule.onNodeWithTag("journal_word_art_canvas").performTouchInput {
            swipe(
                start = Offset(centerX, centerY * 0.5f),
                end = Offset(centerX + 140f, centerY * 0.5f + 80f),
                durationMillis = 200L
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("journal_fullscreen_reset_zoom").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(450L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("journal_fullscreen_reset_zoom").assertDoesNotExist()
    }
}
