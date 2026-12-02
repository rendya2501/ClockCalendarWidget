package io.github.rendya2501.clockcalendarwidget

import java.time.LocalDate

/** カレンダーの週の並び(日曜始まり/月曜始まり) */
object WeekLayout {
    /** 曜日の見出し */
    fun labels(mondayStart: Boolean): List<String> =
        if (mondayStart) listOf("M", "T", "W", "T", "F", "S", "S")
        else listOf("S", "M", "T", "W", "T", "F", "S")

    /** 表の左上の日付(その月の1日を含む週の、最初の日) */
    fun gridStart(first: LocalDate, mondayStart: Boolean): LocalDate {
        val offset = if (mondayStart) first.dayOfWeek.value - 1 else first.dayOfWeek.value % 7
        return first.minusDays(offset.toLong())
    }

    /** 土日の列か(列は左から0〜6) */
    fun isWeekend(col: Int, mondayStart: Boolean): Boolean =
        if (mondayStart) col >= 5 else col == 0 || col == 6
}
