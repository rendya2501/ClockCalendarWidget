package io.github.rendya2501.clockcalendarwidget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class WeekLayoutTest {

    @Test
    fun gridStartIsTheFirstDayOfTheWeekContainingThe1st() {
        // 2026年11月1日は日曜日
        assertEquals(LocalDate.of(2026, 11, 1), WeekLayout.gridStart(LocalDate.of(2026, 11, 1), mondayStart = false))
        assertEquals(LocalDate.of(2026, 10, 26), WeekLayout.gridStart(LocalDate.of(2026, 11, 1), mondayStart = true))
        // 2026年8月1日は土曜日
        assertEquals(LocalDate.of(2026, 7, 26), WeekLayout.gridStart(LocalDate.of(2026, 8, 1), mondayStart = false))
        assertEquals(LocalDate.of(2026, 7, 27), WeekLayout.gridStart(LocalDate.of(2026, 8, 1), mondayStart = true))
    }

    @Test
    fun gridStartIsAlwaysTheFirstWeekdayAndCoversTheWholeMonthIn42Days() {
        for (month in 1..12) {
            val first = LocalDate.of(2026, month, 1)
            val last = first.withDayOfMonth(first.lengthOfMonth())
            for (mondayStart in listOf(false, true)) {
                val start = WeekLayout.gridStart(first, mondayStart)
                assertEquals(if (mondayStart) DayOfWeek.MONDAY else DayOfWeek.SUNDAY, start.dayOfWeek)
                assertTrue(start <= first)
                assertTrue(last <= start.plusDays(41))
            }
        }
    }

    @Test
    fun labelsStartWithTheFirstDayOfTheWeek() {
        assertEquals("SMTWTFS", WeekLayout.labels(false).joinToString(""))
        assertEquals("MTWTFSS", WeekLayout.labels(true).joinToString(""))
    }

    @Test
    fun weekendColumns() {
        assertEquals(listOf(0, 6), (0..6).filter { WeekLayout.isWeekend(it, mondayStart = false) })
        assertEquals(listOf(5, 6), (0..6).filter { WeekLayout.isWeekend(it, mondayStart = true) })
        assertFalse(WeekLayout.isWeekend(3, mondayStart = false))
    }
}
