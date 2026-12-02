package io.github.rendya2501.clockcalendarwidget

import android.content.Context
import android.content.SharedPreferences

/** 設定をウィジェットごと(appWidgetIdごと)にSharedPreferencesへ保存する */
object WidgetPrefs {
    private const val FILE = "widget_settings"
    private const val TZ = "tz"
    private const val SHOW_LABEL = "show_label"
    private const val SECOND_HAND = "second_hand"
    private const val MONDAY_START = "monday_start"
    private const val SWAP = "swap"
    private const val THEME = "theme"
    private const val DIGITAL = "digital"
    private const val ALARM = "alarm"
    private const val HOLIDAYS = "holidays"
    private const val BG_PERCENT = "bg_percent"
    private const val CLOCK_APP = "clock_app"
    private const val CALENDAR_APP = "calendar_app"

    /** 保存しているキーの全部。キーを足したら、ここにも足す(ウィジェットを削除したときに消し忘れないように) */
    private val ALL_KEYS = listOf(
        TZ, SHOW_LABEL, SECOND_HAND, MONDAY_START, SWAP, THEME,
        DIGITAL, ALARM, HOLIDAYS, BG_PERCENT, CLOCK_APP, CALENDAR_APP,
    )

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private fun key(name: String, id: Int) = "${name}_$id"

    fun load(context: Context, id: Int): WidgetConfig {
        val p = prefs(context)
        return WidgetConfig(
            timeZoneId = p.getString(key(TZ, id), null),
            showLabel = p.getBoolean(key(SHOW_LABEL, id), true),
            showSecondHand = p.getBoolean(key(SECOND_HAND, id), true),
            mondayStart = p.getBoolean(key(MONDAY_START, id), false),
            swapPositions = p.getBoolean(key(SWAP, id), false),
            theme = p.getString(key(THEME, id), null)
                ?.let { name -> runCatching { ThemeMode.valueOf(name) }.getOrNull() } ?: ThemeMode.DARK,
            showDigital = p.getBoolean(key(DIGITAL, id), true),
            showAlarm = p.getBoolean(key(ALARM, id), true),
            showHolidays = p.getBoolean(key(HOLIDAYS, id), true),
            backgroundPercent = p.getInt(key(BG_PERCENT, id), 100).coerceIn(0, 100),
            clockApp = p.getString(key(CLOCK_APP, id), null),
            calendarApp = p.getString(key(CALENDAR_APP, id), null),
        )
    }

    fun save(context: Context, id: Int, config: WidgetConfig) {
        prefs(context).edit()
            .putOrRemove(key(TZ, id), config.timeZoneId)
            .putBoolean(key(SHOW_LABEL, id), config.showLabel)
            .putBoolean(key(SECOND_HAND, id), config.showSecondHand)
            .putBoolean(key(MONDAY_START, id), config.mondayStart)
            .putBoolean(key(SWAP, id), config.swapPositions)
            .putString(key(THEME, id), config.theme.name)
            .putBoolean(key(DIGITAL, id), config.showDigital)
            .putBoolean(key(ALARM, id), config.showAlarm)
            .putBoolean(key(HOLIDAYS, id), config.showHolidays)
            .putInt(key(BG_PERCENT, id), config.backgroundPercent.coerceIn(0, 100))
            .putOrRemove(key(CLOCK_APP, id), config.clockApp)
            .putOrRemove(key(CALENDAR_APP, id), config.calendarApp)
            .apply()
    }

    fun delete(context: Context, ids: IntArray) {
        val editor = prefs(context).edit()
        for (id in ids) {
            ALL_KEYS.forEach { editor.remove(key(it, id)) }
        }
        editor.apply()
    }

    private fun SharedPreferences.Editor.putOrRemove(key: String, value: String?) =
        if (value == null) remove(key) else putString(key, value)
}
