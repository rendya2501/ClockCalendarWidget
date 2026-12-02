package io.github.rendya2501.clockcalendarwidget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class WidgetSettingsTest {

    // WeekLayout

    @Test
    fun weekLayout_labels_sundayStart() {
        assertEquals(
            listOf("S", "M", "T", "W", "T", "F", "S"),
            WeekLayout.labels(mondayStart = false)
        )
    }

    @Test
    fun weekLayout_labels_mondayStart() {
        assertEquals(
            listOf("M", "T", "W", "T", "F", "S", "S"),
            WeekLayout.labels(mondayStart = true)
        )
    }

    @Test
    fun weekLayout_gridStart_sundayStart() {
        val nov4 = LocalDate.of(2026, 11, 4) // 水曜日

        assertEquals(
            LocalDate.of(2026, 11, 1), // 11月4日を含む週の開始日(日曜日)
            WeekLayout.gridStart(nov4, mondayStart = false)
        )
    }

    @Test
    fun weekLayout_gridStart_mondayStart() {
        val nov4 = LocalDate.of(2026, 11, 4) // 水曜日

        assertEquals(
            LocalDate.of(2026, 11, 2), // 11月4日を含む週の開始日(月曜日)
            WeekLayout.gridStart(nov4, mondayStart = true)
        )
    }

    @Test
    fun weekLayout_gridStart_firstOfMonth_sundayIsFirst() {
        val nov1 = LocalDate.of(2026, 11, 1) // 日曜日

        // 月初1日が日曜日の場合、月曜始まりでは前月の10月26日(月曜日)がグリッド開始日になる
        assertEquals(
            LocalDate.of(2026, 10, 26),
            WeekLayout.gridStart(nov1, mondayStart = true)
        )
    }

    @Test
    fun weekLayout_isWeekend_sundayStart() {
        val expected = listOf(true, false, false, false, false, false, true)

        expected.forEachIndexed { col, isWeekend ->
            assertEquals(
                "column=$col",
                isWeekend,
                WeekLayout.isWeekend(col, mondayStart = false)
            )
        }
    }

    @Test
    fun weekLayout_isWeekend_mondayStart() {
        val expected = listOf(false, false, false, false, false, true, true)

        expected.forEachIndexed { col, isWeekend ->
            assertEquals(
                "column=$col",
                isWeekend,
                WeekLayout.isWeekend(col, mondayStart = true)
            )
        }
    }

    // MidnightClock

    @Test
    fun midnightClock_nextAfter_utc() {
        val now = Instant.parse("2026-11-27T10:15:30Z")

        assertEquals(
            Instant.parse("2026-11-28T00:00:05Z"),
            MidnightClock.nextAfter(now, ZoneId.of("UTC"))
        )
    }

    @Test
    fun midnightClock_nextAfter_tokyo() {
        val now = Instant.parse("2026-11-27T10:15:30Z")

        assertEquals(
            Instant.parse("2026-11-27T15:00:05Z"),
            MidnightClock.nextAfter(now, ZoneId.of("Asia/Tokyo"))
        )
    }

    @Test
    fun midnightClock_nextAfter_newYork_dstEnd() {
        // 2026年11月1日 00:30 (夏時間中のニューヨーク)
        val now = Instant.parse("2026-11-01T04:30:00Z")

        // 翌日00:00は標準時間に戻っているためUTCでは05:00
        assertEquals(
            Instant.parse("2026-11-02T05:00:05Z"),
            MidnightClock.nextAfter(now, ZoneId.of("America/New_York"))
        )
    }

    // ZoneLabels

    @Test
    fun zoneLabels_cityName() {
        assertEquals("Tokyo", ZoneLabels.cityName("Asia/Tokyo"))
        assertEquals("Ho Chi Minh", ZoneLabels.cityName("Asia/Ho_Chi_Minh"))
        assertEquals("UTC", ZoneLabels.cityName("UTC"))
    }

    @Test
    fun zoneLabels_codeFor() {
        assertEquals("TYO", ZoneLabels.codeFor(ZoneId.of("Asia/Tokyo")))
        assertEquals("LON", ZoneLabels.codeFor(ZoneId.of("Europe/London")))
        assertEquals("NYC", ZoneLabels.codeFor(ZoneId.of("America/New_York")))
        assertEquals("UTC", ZoneLabels.codeFor(ZoneId.of("UTC")))
    }

    @Test
    fun zoneLabels_codeFor_unknownCity() {
        assertEquals("ABI", ZoneLabels.codeFor(ZoneId.of("Africa/Abidjan")))
    }

    // ZoneCatalog

    @Test
    fun zoneCatalog_ids_containsMajorCities() {
        val ids = ZoneCatalog.ids()

        assertTrue(ids.isNotEmpty())
        assertTrue(ids.contains("Asia/Tokyo"))
        assertTrue(ids.contains("UTC"))
    }

    @Test
    fun zoneCatalog_ids_isDistinctAndSorted() {
        val ids = ZoneCatalog.ids()

        assertEquals(ids.distinct(), ids)
        assertEquals(ids.sorted(), ids)
    }
}
