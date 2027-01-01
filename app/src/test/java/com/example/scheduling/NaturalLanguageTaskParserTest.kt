package com.example.scheduling

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class NaturalLanguageTaskParserTest {

    private fun refCalendar(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Calendar =
        Calendar.getInstance().apply {
            set(year, monthZeroBased, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }

    @Test
    fun parse_goToTheShopsAt7_marksAmbiguousAndPicksNextSensibleOccurrence() {
        val morningRef = refCalendar(2027, Calendar.JANUARY, 12, 6, 0)
        val morningParsed = NaturalLanguageTaskParser.parse(
            input = "go to the shops at 7",
            referenceNow = morningRef,
            locale = Locale.UK
        )
        assertNotNull(morningParsed)
        morningParsed!!
        assertEquals("07:00", morningParsed.detectedTimeKey)
        assertEquals("2027-01-12", morningParsed.detectedDateKey)
        assertTrue(morningParsed.isAmPmAmbiguous)
        assertTrue(morningParsed.canStripCleanly)
        assertEquals("go to the shops", morningParsed.cleanedTitle)

        // When current time is 10:00, "at 7" picks 19:00 today
        val daytimeRef = refCalendar(2027, Calendar.JANUARY, 12, 10, 0)
        val daytimeParsed = NaturalLanguageTaskParser.parse(
            input = "go to the shops at 7",
            referenceNow = daytimeRef,
            locale = Locale.UK
        )
        assertNotNull(daytimeParsed)
        assertEquals("19:00", daytimeParsed!!.detectedTimeKey)
        assertEquals("2027-01-12", daytimeParsed.detectedDateKey)
        assertTrue(daytimeParsed.isAmPmAmbiguous)
    }

    @Test
    fun parse_gymTomorrowAt7pm_detectsTomorrowAnd1900() {
        val ref = refCalendar(2027, Calendar.JANUARY, 12, 9, 0)
        val parsed = NaturalLanguageTaskParser.parse(
            input = "Gym tomorrow at 7pm",
            referenceNow = ref,
            locale = Locale.UK
        )
        assertNotNull(parsed)
        parsed!!
        assertEquals("2027-01-13", parsed.detectedDateKey)
        assertEquals("19:00", parsed.detectedTimeKey)
        assertFalse(parsed.isAmPmAmbiguous)
        assertEquals("Gym", parsed.cleanedTitle)
    }

    @Test
    fun flipAmPm_toggles12HoursCorrectly() {
        val ref = refCalendar(2027, Calendar.JANUARY, 12, 10, 0)
        val parsed = NaturalLanguageTaskParser.parse(
            input = "go to the shops at 7",
            referenceNow = ref,
            locale = Locale.UK
        )!!
        assertEquals("19:00", parsed.detectedTimeKey)

        val flipped = NaturalLanguageTaskParser.flipAmPm(parsed, ref)
        assertEquals("07:00", flipped.detectedTimeKey)
        assertEquals("2027-01-13", flipped.detectedDateKey)
    }

    @Test
    fun parse_durationAndRange_detectedAccurately() {
        val ref = refCalendar(2027, Calendar.JANUARY, 12, 9, 0)
        val withDuration = NaturalLanguageTaskParser.parse(
            input = "Prep slides for 45m",
            referenceNow = ref
        )
        assertNotNull(withDuration)
        assertEquals(45, withDuration!!.detectedDurationMinutes)
        assertEquals("Prep slides", withDuration.cleanedTitle)

        val withRange = NaturalLanguageTaskParser.parse(
            input = "Workshop from 2pm to 3:30pm",
            referenceNow = ref
        )
        assertNotNull(withRange)
        assertEquals("14:00", withRange!!.detectedTimeKey)
        assertEquals(90, withRange.detectedDurationMinutes)
        assertTrue(withRange.hasExplicitRange)
        assertEquals("Workshop", withRange.cleanedTitle)
    }

    @Test
    fun parse_localeNumericDates_respectsUkAndUsOrdering() {
        val ref = refCalendar(2027, Calendar.JANUARY, 1, 9, 0)

        val ukParsed = NaturalLanguageTaskParser.parse(
            input = "Dentist 05/03",
            referenceNow = ref,
            locale = Locale.UK
        )
        assertNotNull(ukParsed)
        assertEquals("2027-03-05", ukParsed!!.detectedDateKey)

        val usParsed = NaturalLanguageTaskParser.parse(
            input = "Dentist 05/03",
            referenceNow = ref,
            locale = Locale.US
        )
        assertNotNull(usParsed)
        assertEquals("2027-05-03", usParsed!!.detectedDateKey)
    }

    @Test
    fun parse_literalNumbers_notMisreadAsTimes() {
        val ref = refCalendar(2027, Calendar.JANUARY, 12, 9, 0)
        assertNull(NaturalLanguageTaskParser.parse("Read chapter 7", ref))
        assertNull(NaturalLanguageTaskParser.parse("Fix bug 404", ref))
        assertNull(NaturalLanguageTaskParser.parse("Buy 3 apples", ref))
    }

    @Test
    fun parse_preservesRawInputForReversibleTitleStrip() {
        val ref = refCalendar(2027, Calendar.JANUARY, 12, 9, 0)
        val raw = "Call mum tomorrow at 6pm"
        val parsed = NaturalLanguageTaskParser.parse(raw, ref)!!
        assertEquals(raw, parsed.rawInput)
        assertEquals("Call mum", parsed.cleanedTitle)
    }
}
