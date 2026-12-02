package io.github.rendya2501.clockcalendarwidget

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class MidnightClockTest {

    private fun next(now: String, zone: String): ZonedDateTime =
        MidnightClock.nextAfter(Instant.parse(now), ZoneId.of(zone)).atZone(ZoneId.of(zone))

    @Test
    fun beforeMidnightReturnsTheComingMidnight() {
        // 東京 23:50 → 10分後の0:00:05
        val result = next("2026-11-26T14:50:00Z", "Asia/Tokyo")
        assertEquals(ZonedDateTime.of(2026, 11, 27, 0, 0, 5, 0, ZoneId.of("Asia/Tokyo")), result)
    }

    @Test
    fun justAfterMidnightReturnsTomorrowsMidnight() {
        val minutes = Duration.between(
            Instant.parse("2026-11-26T15:01:00Z"),
            MidnightClock.nextAfter(Instant.parse("2026-11-26T15:01:00Z"), ZoneId.of("Asia/Tokyo"))
        ).toMinutes()
        assertEquals(1439L, minutes)
    }

    @Test
    fun usesTheLocalMidnightOfEachZone() {
        assertEquals(ZonedDateTime.of(2026, 12, 1, 0, 0, 5, 0, ZoneId.of("Europe/London")), next("2026-11-30T23:30:00Z", "Europe/London"))
        assertEquals(ZonedDateTime.of(2027, 1, 1, 0, 0, 5, 0, ZoneId.of("Asia/Tokyo")), next("2026-12-31T14:59:59Z", "Asia/Tokyo"))
    }

    @Test
    fun handlesDaylightSavingChanges() {
        // ロンドンの夏時間が始まる2026-03-29(1:00→2:00)をまたいでも、0時は存在する
        assertEquals(ZonedDateTime.of(2026, 3, 29, 0, 0, 5, 0, ZoneId.of("Europe/London")), next("2026-03-28T23:30:00Z", "Europe/London"))
        // ニューヨークの夏時間が終わる2026-11-01の0時(EDT)
        assertEquals(60L, Duration.between(
            Instant.parse("2026-11-01T03:00:00Z"),
            MidnightClock.nextAfter(Instant.parse("2026-11-01T03:00:00Z"), ZoneId.of("America/New_York"))
        ).toMinutes())
    }

    @Test
    fun theDayDaylightSavingEndsStillReturnsTheNextLocalMidnight() {
        // ニューヨークの夏時間が終わる2026-11-01の0:30(EDT)。翌日の0時は標準時(EST)なので、UTCでは05:00
        assertEquals(
            ZonedDateTime.of(2026, 11, 2, 0, 0, 5, 0, ZoneId.of("America/New_York")),
            next("2026-11-01T04:30:00Z", "America/New_York")
        )
    }

    @Test
    fun utcMidnightIsTheNextDayAtZero() {
        assertEquals(
            ZonedDateTime.of(2026, 11, 28, 0, 0, 5, 0, ZoneId.of("UTC")),
            next("2026-11-27T10:15:30Z", "UTC")
        )
    }
}
