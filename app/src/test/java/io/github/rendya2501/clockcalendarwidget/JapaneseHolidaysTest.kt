package io.github.rendya2501.clockcalendarwidget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class JapaneseHolidaysTest {

    /** 内閣府のCSVから取り出した、年ごとの祝日(src/test/resources) */
    private fun official(): Map<Int, Set<LocalDate>> {
        val text = javaClass.getResourceAsStream("/japanese_holidays.txt")!!
            .bufferedReader(Charsets.UTF_8).readText()
        return text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .associate { line ->
                val parts = line.split(" ")
                val year = parts[0].toInt()
                year to parts.drop(1).map { md ->
                    val (month, day) = md.split("/").map { it.toInt() }
                    LocalDate.of(year, month, day)
                }.toSet()
            }
    }

    @Test
    fun matchesOfficialCabinetOfficeData() {
        val data = official()
        // 2000年から、途中の抜けなく並んでいること(翌年分を足すときは、行を足すだけでよい)
        assertEquals((2000..data.keys.max()).toList(), data.keys.sorted())
        for ((year, expected) in data) {
            val actual = JapaneseHolidays.holidaysOf(year)
            val missing = (expected - actual).sorted()
            val extra = (actual - expected).sorted()
            assertTrue("$year: 足りない日=$missing 余分な日=$extra", missing.isEmpty() && extra.isEmpty())
        }
    }

    @Test
    fun substituteAndCitizensHolidays2026() {
        assertTrue(JapaneseHolidays.isHoliday(LocalDate.of(2026, 5, 6)))    // 振替休日(5/3が日曜)
        assertTrue(JapaneseHolidays.isHoliday(LocalDate.of(2026, 9, 22)))   // 国民の休日(敬老の日と秋分の日の間)
        assertFalse(JapaneseHolidays.isHoliday(LocalDate.of(2026, 11, 24)))
    }

    @Test
    fun ordinaryDaysAreNotHolidays() {
        assertFalse(JapaneseHolidays.isHoliday(LocalDate.of(2026, 11, 26)))
        assertFalse(JapaneseHolidays.isHoliday(LocalDate.of(2026, 12, 25)))
    }

    @Test
    fun outsideSupportedYearsAreNotHolidays() {
        assertFalse(JapaneseHolidays.isHoliday(LocalDate.of(1999, 1, 1)))
        assertFalse(JapaneseHolidays.isHoliday(LocalDate.of(2100, 1, 1)))
        assertTrue(JapaneseHolidays.holidaysOf(1999).isEmpty())
    }
}
