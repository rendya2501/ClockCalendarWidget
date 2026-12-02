package io.github.rendya2501.clockcalendarwidget

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.ConcurrentHashMap

/**
 * 日本の祝日(国民の祝日・振替休日・国民の休日)を、外部のデータやネットなしで計算する。
 *
 * - 対象は 2000〜2099年。範囲の外は、すべて「祝日ではない」として扱う。
 * - 「祝日法」の2000年以降のルールを実装している(成人の日などの月曜移動、振替休日、国民の休日、
 *   2019年の即位関連の休日、2020・2021年の東京オリンピックに伴う移動)。
 * - 春分の日・秋分の日は、1980〜2099年で使える近似式で求める。実際の日付は、国立天文台が毎年2月に翌年分を発表する。
 * - 2000年から、内閣府が公開している「国民の祝日」のCSVにある最新の年までは、全日付が一致することを、単体テストで確認している。
 *   法改正があったときは、この計算を直す必要がある。
 */
object JapaneseHolidays {
    const val FIRST_YEAR = 2000
    const val LAST_YEAR = 2099

    private val cache = ConcurrentHashMap<Int, Set<LocalDate>>()

    /** その日が祝日(振替休日・国民の休日を含む)か */
    fun isHoliday(date: LocalDate): Boolean {
        if (date.year !in FIRST_YEAR..LAST_YEAR) return false
        return date in holidaysOf(date.year)
    }

    /** その年の祝日(国民の祝日・振替休日・国民の休日)すべて。範囲の外の年は空 */
    fun holidaysOf(year: Int): Set<LocalDate> {
        if (year !in FIRST_YEAR..LAST_YEAR) return emptySet()
        return cache.getOrPut(year) { compute(year) }
    }

    private fun compute(year: Int): Set<LocalDate> {
        val base = nationalHolidays(year)
        val result = base.toMutableSet()

        // 国民の休日: 前の日と次の日が、どちらも「国民の祝日」の平日(日曜は除く)
        var day = LocalDate.of(year, 1, 1)
        while (day.year == year) {
            if (day !in base && day.dayOfWeek != DayOfWeek.SUNDAY &&
                day.minusDays(1) in base && day.plusDays(1) in base
            ) {
                result += day
            }
            day = day.plusDays(1)
        }

        // 振替休日: 「国民の祝日」が日曜に当たるとき、その後の最も近い「国民の祝日」でない日
        for (holiday in base) {
            if (holiday.dayOfWeek == DayOfWeek.SUNDAY) {
                var substitute = holiday.plusDays(1)
                while (substitute in base) substitute = substitute.plusDays(1)
                result += substitute
            }
        }
        return result
    }

    /** 振替休日・国民の休日を含まない、法律で決まっている「国民の祝日」 */
    private fun nationalHolidays(year: Int): Set<LocalDate> {
        val days = mutableSetOf<LocalDate>()
        fun add(month: Int, day: Int) {
            days += LocalDate.of(year, month, day)
        }
        fun nthMonday(month: Int, n: Int): LocalDate =
            LocalDate.of(year, month, 1).with(TemporalAdjusters.dayOfWeekInMonth(n, DayOfWeek.MONDAY))

        add(1, 1)                                          // 元日
        days += nthMonday(1, 2)                            // 成人の日(1月の第2月曜)
        add(2, 11)                                         // 建国記念の日
        when {
            year >= 2020 -> add(2, 23)                     // 天皇誕生日(2020年〜)
            year <= 2018 -> add(12, 23)                    // 天皇誕生日(〜2018年。2019年はなし)
        }
        days += equinox(year, spring = true)               // 春分の日
        add(4, 29)                                         // みどりの日(〜2006年)→ 昭和の日(2007年〜)
        add(5, 3)                                          // 憲法記念日
        if (year >= 2007) add(5, 4)                        // みどりの日(2007年〜)。2006年までの5/4は「国民の休日」として別に求める
        add(5, 5)                                          // こどもの日
        when {                                             // 海の日
            year == 2020 -> add(7, 23)                     // 東京オリンピックに伴う移動
            year == 2021 -> add(7, 22)
            year >= 2003 -> days += nthMonday(7, 3)        // 7月の第3月曜(2003年〜)
            else -> add(7, 20)
        }
        when {                                             // 山の日(2016年〜)
            year == 2020 -> add(8, 10)
            year == 2021 -> add(8, 8)
            year >= 2016 -> add(8, 11)
        }
        if (year >= 2003) days += nthMonday(9, 3) else add(9, 15)   // 敬老の日(9月の第3月曜 / 〜2002年は9/15)
        days += equinox(year, spring = false)              // 秋分の日
        when (year) {                                      // 体育の日 → スポーツの日(10月の第2月曜)
            2020 -> add(7, 24)                             // 東京オリンピックに伴う移動
            2021 -> add(7, 23)
            else -> days += nthMonday(10, 2)
        }
        add(11, 3)                                         // 文化の日
        add(11, 23)                                        // 勤労感謝の日
        if (year == 2019) {
            add(5, 1)                                      // 即位の日
            add(10, 22)                                    // 即位礼正殿の儀の行われる日
        }
        return days
    }

    /** 春分の日・秋分の日(1980〜2099年で使える近似式) */
    private fun equinox(year: Int, spring: Boolean): LocalDate {
        val years = year - 1980
        val base = if (spring) 20.8431 else 23.2488
        val day = (base + 0.242194 * years - years / 4).toInt()
        return LocalDate.of(year, if (spring) 3 else 9, day)
    }
}
