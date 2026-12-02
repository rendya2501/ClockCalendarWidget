package io.github.rendya2501.clockcalendarwidget

import android.icu.text.TimeZoneNames
import android.icu.util.ULocale
import java.time.ZoneId

/** タイムゾーン → 文字盤の3文字ラベル(空港コード風)。表にない都市は都市名の頭3文字 */
object ZoneLabels {
    // Calcutta / Saigon / Kiev は旧名。別名でも同じコードになるよう、表に入れてある
    private val CODES = mapOf(
        // 東アジア
        "Tokyo" to "TYO", "Osaka" to "OSA", "Seoul" to "SEL", "Shanghai" to "SHA",
        "Hong_Kong" to "HKG", "Taipei" to "TPE",
        // 東南アジア
        "Singapore" to "SIN", "Bangkok" to "BKK", "Jakarta" to "JKT", "Manila" to "MNL",
        "Kuala_Lumpur" to "KUL", "Ho_Chi_Minh" to "SGN", "Saigon" to "SGN",
        // 南アジア・中東
        "Kolkata" to "CCU", "Calcutta" to "CCU", "Karachi" to "KHI", "Dhaka" to "DAC",
        "Dubai" to "DXB", "Riyadh" to "RUH", "Tehran" to "THR", "Istanbul" to "IST",
        // ヨーロッパ
        "London" to "LON", "Dublin" to "DUB", "Lisbon" to "LIS", "Paris" to "PAR", "Madrid" to "MAD",
        "Berlin" to "BER", "Rome" to "ROM", "Amsterdam" to "AMS", "Brussels" to "BRU",
        "Zurich" to "ZRH", "Vienna" to "VIE", "Prague" to "PRG", "Warsaw" to "WAW",
        "Stockholm" to "STO", "Oslo" to "OSL", "Copenhagen" to "CPH", "Helsinki" to "HEL",
        "Athens" to "ATH", "Moscow" to "MOW", "Kyiv" to "IEV", "Kiev" to "IEV",
        // アフリカ
        "Cairo" to "CAI", "Lagos" to "LOS", "Nairobi" to "NBO", "Johannesburg" to "JNB",
        // 北米
        "New_York" to "NYC", "Chicago" to "CHI", "Denver" to "DEN", "Los_Angeles" to "LAX",
        "Anchorage" to "ANC", "Honolulu" to "HNL", "Toronto" to "YTO", "Vancouver" to "YVR",
        "Mexico_City" to "MEX",
        // 南米
        "Sao_Paulo" to "SAO", "Buenos_Aires" to "BUE",
        // オセアニア
        "Sydney" to "SYD", "Melbourne" to "MEL", "Auckland" to "AKL",
    )

    /** タイムゾーンIDから都市名を取り出す(Asia/Ho_Chi_Minh → Ho Chi Minh) */
    fun cityName(zoneId: String): String =
        if (zoneId == "UTC") "UTC" else zoneId.substringAfterLast('/').replace('_', ' ')

    // 端末の言語での都市名(Androidに入っているICUのデータ)
    private val names by lazy { TimeZoneNames.getInstance(ULocale.getDefault()) }

    /** 都市名。端末の言語で取れればそれ(東京)、取れなければIDから作った名前(Tokyo) */
    fun displayName(zoneId: String): String {
        if (zoneId == "UTC") return "UTC"
        val localized = runCatching { names.getExemplarLocationName(zoneId) }.getOrNull()
        return if (localized.isNullOrBlank()) cityName(zoneId) else localized
    }

    /** 一覧や設定画面に出す名前。「東京 (TYO)」の形 */
    fun title(zone: ZoneId): String {
        val city = displayName(zone.id)
        val code = codeFor(zone)
        return if (city == code) city else "$city ($code)"
    }

    fun codeFor(zone: ZoneId): String {
        val id = zone.id
        if (id == "UTC" || id == "GMT" || id == "Z") return "UTC"
        val city = id.substringAfterLast('/')
        return CODES[city] ?: city.replace("_", "").take(3).uppercase()
    }
}
