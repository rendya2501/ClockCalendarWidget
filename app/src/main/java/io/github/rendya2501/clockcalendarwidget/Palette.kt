package io.github.rendya2501.clockcalendarwidget

/** 見た目の色(ARGB)。ダークは従来の見た目 */
data class Palette(
    val background: Int,     // ウィジェットの背景
    val accent: Int,         // カレンダーの見出しと、今日を示す丸
    val date: Int,           // 平日の日付
    val week: Int,           // 曜日の見出し
    val weekend: Int,        // 土日の日付
    val otherMonth: Int,     // 前月・翌月の日付
    val dialRing: Int?,      // 文字盤の外周の輪郭線(なしならnull)
) {
    companion object {
        val DARK = Palette(
            background = 0xFF0A0A0A.toInt(), accent = 0xFFE5383B.toInt(), date = 0xFFFFFFFF.toInt(),
            week = 0xFF9A9A9E.toInt(), weekend = 0xFF7A7A7E.toInt(), otherMonth = 0xFF48484C.toInt(),
            dialRing = null,
        )
        val LIGHT = Palette(
            background = 0xFFF4F4F5.toInt(), accent = 0xFFE5383B.toInt(), date = 0xFF1A1A1A.toInt(),
            week = 0xFF8A8A8E.toInt(), weekend = 0xFFA2A2A8.toInt(), otherMonth = 0xFFCFCFD3.toInt(),
            dialRing = 0xFFCFCFCF.toInt(),
        )
    }
}
