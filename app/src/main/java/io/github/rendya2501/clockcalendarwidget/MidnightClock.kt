package io.github.rendya2501.clockcalendarwidget

import java.time.Instant
import java.time.ZoneId

/** 日付が変わる時刻(その地域の次の0時)を求める */
object MidnightClock {
    /**
     * now のあとに来る「その地域の0時」の、5秒後。
     * 夏時間などで0時がない日は、その日の最初の時刻になる。
     */
    fun nextAfter(now: Instant, zone: ZoneId): Instant =
        now.atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().plusSeconds(5)
}
