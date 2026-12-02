package io.github.rendya2501.clockcalendarwidget

import java.time.ZoneId

/** ウィジェット1つぶんの設定。null は「既定」を表す */
data class WidgetConfig(
    val timeZoneId: String? = null,   // null = 端末のタイムゾーンに従う
    val showLabel: Boolean = true,    // 文字盤に都市コード(TYOなど)を表示するか
    val showSecondHand: Boolean = true,  // 秒針を表示するか
    val mondayStart: Boolean = false,    // カレンダーを月曜始まりにするか(false = 日曜始まり)
    val swapPositions: Boolean = false,  // 時計とカレンダーの左右を入れ替えるか(true = カレンダーが左)
    val theme: ThemeMode = ThemeMode.DARK,  // ダーク / ライト / 端末に従う
    val showAlarm: Boolean = true,       // 次のアラームがあるとき、ベルを出すか
    val showDigital: Boolean = true,     // 文字盤の中のデジタル時計を表示するか
    val showHolidays: Boolean = true,    // 日本の祝日を赤く表示するか(日本のタイムゾーンのときだけ働く)
    val backgroundPercent: Int = 100,    // 背景の濃さ(0〜100%)
    val clockApp: String? = null,     // 時計部分をタップしたときのアプリ(パッケージ名)。null = 既定の時計アプリ、TapTarget.NONE = 何もしない
    val calendarApp: String? = null,  // カレンダー部分をタップしたときのアプリ。null = 既定のカレンダーアプリ、TapTarget.NONE = 何もしない
) {
    /** 実際に使うタイムゾーン */
    val zone: ZoneId
        get() = timeZoneId?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: ZoneId.systemDefault()

    /** 日本の祝日を表示するか。設定がオンで、日本時間と同じタイムゾーンのときだけ */
    val usesJapaneseHolidays: Boolean
        get() = showHolidays && zone.rules == ZoneId.of("Asia/Tokyo").rules

    /** 文字盤に描くラベル(都市コード)。空文字なら非表示 */
    val label: String
        get() = if (showLabel) ZoneLabels.codeFor(zone) else ""
}

/** テーマ。SYSTEM は端末のダーク/ライト設定に従う */
enum class ThemeMode { DARK, LIGHT, SYSTEM }

/** タップしたときの動きで、アプリ以外の選択肢 */
object TapTarget {
    /** 「何もしない」。パッケージ名には使えない文字(:)を含むので、アプリ名と重ならない */
    const val NONE = ":none:"
}
