package io.github.rendya2501.clockcalendarwidget

import java.time.ZoneId

/** 設定画面の都市一覧に出すタイムゾーンID */
object ZoneCatalog {
    /**
     * 場所に結びついた標準のタイムゾーンID。別名・旧名は含まれない(Androidに入っているICUのデータ)。
     * ICUから取れなかったときは java.time の一覧で代用する。
     */
    fun ids(): List<String> {
        val icu = runCatching {
            android.icu.util.TimeZone.getAvailableIDs(
                android.icu.util.TimeZone.SystemTimeZoneType.CANONICAL_LOCATION, null, null
            )
        }.getOrNull().orEmpty()
        val base: Collection<String> = icu.ifEmpty {
            ZoneId.getAvailableZoneIds().filter { it.contains('/') && !it.startsWith("Etc/") }
        }
        return (base + "UTC")
            .filter { runCatching { ZoneId.of(it) }.isSuccess }
            .distinct()
            .sorted()
    }
}
