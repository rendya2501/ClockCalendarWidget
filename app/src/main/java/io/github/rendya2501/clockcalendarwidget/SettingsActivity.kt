package io.github.rendya2501.clockcalendarwidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import java.text.Collator
import java.time.ZoneId

/**
 * ウィジェットを長押しして開く設定画面(Android 12以降の「再設定」)。
 * 都市(タイムゾーン) / 表示(テーマ・デジタル時計・アラームのベル・祝日・都市コード・秒針・週の始まり・左右の並び・背景の濃さ) /
 * タップしたときに開くアプリ を設定する。
 */
class SettingsActivity : Activity() {

    private companion object {
        const val STATE_ZONE = "state_zone"
        const val STATE_THEME = "state_theme"
        const val STATE_CLOCK_TAP = "state_clock_tap"
        const val STATE_CALENDAR_TAP = "state_calendar_tap"
    }

    private data class AppEntry(val label: String, val packageName: String)

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var appliedTheme = ThemeMode.SYSTEM   // この画面にいま適用しているテーマ

    private var selectedZoneId: String? = null   // null = 端末のタイムゾーンに従う
    private var zoneItems: List<PickerItem> = emptyList()
    private var clockTap: String? = null       // 時計の部分をタップしたとき。null = 既定、TapTarget.NONE = 何もしない、それ以外 = アプリ
    private var calendarTap: String? = null    // カレンダーの部分をタップしたとき(同上)
    private var apps: List<AppEntry> = emptyList()

    private lateinit var zoneRow: TextView
    private lateinit var radioTheme: RadioGroup
    private lateinit var switchDigital: Switch
    private lateinit var switchAlarm: Switch
    private lateinit var switchHolidays: Switch
    private lateinit var switchLabel: Switch
    private lateinit var switchSecondHand: Switch
    private lateinit var switchMondayStart: Switch
    private lateinit var switchSwap: Switch
    private lateinit var backgroundLabel: TextView
    private lateinit var seekBackground: SeekBar
    private lateinit var clockRow: TextView
    private lateinit var calendarRow: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        applyWindowTheme(savedInstanceState)   // ウィンドウができる前に決める必要があるので、super.onCreate の前に呼ぶ
        super.onCreate(savedInstanceState)

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        // 保存せずに戻ったときは「キャンセル」として返す
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))

        setContentView(R.layout.activity_settings)
        applyInsets()
        bindViews()

        zoneItems = buildZoneItems()
        apps = loadApps()

        val config = WidgetPrefs.load(this, appWidgetId)
        setUpZone(config, savedInstanceState)
        setUpDisplay(config, savedInstanceState)
        setUpTapTargets(config, savedInstanceState)

        requireViewById<Button>(R.id.button_save).setOnClickListener { save() }
    }

    /**
     * 設定画面の色も、ウィジェットのテーマ(ダーク/ライト/端末に従う)に合わせる。
     * 画面を作り直した直後(テーマ切り替え・画面回転)は、選びかけの値を引き継ぐ。
     */
    private fun applyWindowTheme(savedInstanceState: Bundle?) {
        val savedTheme = savedInstanceState?.getString(STATE_THEME)
            ?.let { name -> runCatching { ThemeMode.valueOf(name) }.getOrNull() }
        appliedTheme = savedTheme
            ?: if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) WidgetPrefs.load(this, appWidgetId).theme
            else ThemeMode.SYSTEM
        setTheme(
            when (appliedTheme) {
                ThemeMode.DARK -> R.style.Theme_ClockCalendarWidget_Settings_Dark
                ThemeMode.LIGHT -> R.style.Theme_ClockCalendarWidget_Settings_Light
                ThemeMode.SYSTEM -> R.style.Theme_ClockCalendarWidget_Settings
            }
        )
    }

    private fun bindViews() {
        zoneRow = requireViewById<TextView>(R.id.zone_row)
        radioTheme = requireViewById<RadioGroup>(R.id.radio_theme)
        switchDigital = requireViewById<Switch>(R.id.switch_digital)
        switchAlarm = requireViewById<Switch>(R.id.switch_alarm)
        switchHolidays = requireViewById<Switch>(R.id.switch_holidays)
        switchLabel = requireViewById<Switch>(R.id.switch_label)
        switchSecondHand = requireViewById<Switch>(R.id.switch_second_hand)
        switchMondayStart = requireViewById<Switch>(R.id.switch_monday_start)
        switchSwap = requireViewById<Switch>(R.id.switch_swap)
        backgroundLabel = requireViewById<TextView>(R.id.background_label)
        seekBackground = requireViewById<SeekBar>(R.id.seek_background)
        clockRow = requireViewById<TextView>(R.id.tap_clock_row)
        calendarRow = requireViewById<TextView>(R.id.tap_calendar_row)
    }

    // ---- 都市(タイムゾーン) ----
    private fun setUpZone(config: WidgetConfig, savedInstanceState: Bundle?) {
        selectedZoneId = if (savedInstanceState != null) {
            savedInstanceState.getString(STATE_ZONE)
        } else {
            config.timeZoneId?.takeIf { runCatching { ZoneId.of(it) }.isSuccess }
        }
        updateZoneRow()
        zoneRow.setOnClickListener { showZonePicker() }
    }

    // ---- 表示 ----
    private fun setUpDisplay(config: WidgetConfig, savedInstanceState: Bundle?) {
        radioTheme.check(
            when (config.theme) {
                ThemeMode.DARK -> R.id.radio_theme_dark
                ThemeMode.LIGHT -> R.id.radio_theme_light
                ThemeMode.SYSTEM -> R.id.radio_theme_system
            }
        )
        // 作り直した直後は、Androidが選択状態を戻し終えてから見張りを始める(途中の状態で反応しないように)
        if (savedInstanceState == null) watchThemeChange()
        switchDigital.isChecked = config.showDigital
        switchAlarm.isChecked = config.showAlarm
        switchHolidays.isChecked = config.showHolidays
        switchLabel.isChecked = config.showLabel
        switchSecondHand.isChecked = config.showSecondHand
        switchMondayStart.isChecked = config.mondayStart
        switchSwap.isChecked = config.swapPositions
        seekBackground.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) =
                updateBackgroundLabel(progress)
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        seekBackground.progress = config.backgroundPercent
        updateBackgroundLabel(config.backgroundPercent)
    }

    // ---- タップしたときの動き(既定 / 何もしない / アプリ) ----
    private fun setUpTapTargets(config: WidgetConfig, savedInstanceState: Bundle?) {
        if (savedInstanceState != null) {
            clockTap = savedInstanceState.getString(STATE_CLOCK_TAP)
            calendarTap = savedInstanceState.getString(STATE_CALENDAR_TAP)
        } else {
            clockTap = installedOrDefault(config.clockApp)
            calendarTap = installedOrDefault(config.calendarApp)
        }
        updateTapRows()
        clockRow.setOnClickListener {
            showTapPicker(getString(R.string.tap_clock), getString(R.string.app_default_clock), clockTap) {
                clockTap = it
                updateTapRows()
            }
        }
        calendarRow.setOnClickListener {
            showTapPicker(getString(R.string.tap_calendar), getString(R.string.app_default_calendar), calendarTap) {
                calendarTap = it
                updateTapRows()
            }
        }
    }

    /** テーマの選択が、いまの画面のテーマと違うものになったら、画面を作り直して色を変える */
    private fun watchThemeChange() {
        radioTheme.setOnCheckedChangeListener { _, _ ->
            if (selectedTheme() != appliedTheme) recreate()
        }
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        watchThemeChange()
    }

    /** ラジオボタンで選ばれているテーマ */
    private fun selectedTheme(): ThemeMode = when (radioTheme.checkedRadioButtonId) {
        R.id.radio_theme_light -> ThemeMode.LIGHT
        R.id.radio_theme_system -> ThemeMode.SYSTEM
        else -> ThemeMode.DARK
    }

    // 画面が作り直されても、保存前の選択(都市・テーマ)が消えないようにする。
    // スイッチやスライダーなど、idのある部品の状態はAndroidが自動で戻す。
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_ZONE, selectedZoneId)
        outState.putString(STATE_CLOCK_TAP, clockTap)
        outState.putString(STATE_CALENDAR_TAP, calendarTap)
        outState.putString(STATE_THEME, selectedTheme().name)
    }

    /** ステータスバー・ナビゲーションバー・キーボードに隠れないように余白を足す */
    private fun applyInsets() {
        val root = requireViewById<View>(R.id.settings_root)
        root.setOnApplyWindowInsetsListener { v, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    // ---------------------------------------------------------------- 都市(タイムゾーン)

    /** 先頭に「端末の設定に従う」、その後ろに都市名順の「東京 (TYO)」を並べる */
    private fun buildZoneItems(): List<PickerItem> {
        val collator = Collator.getInstance()
        val cities = ZoneCatalog.ids().map { id ->
            val zone = ZoneId.of(id)
            PickerItem(
                value = id,
                title = ZoneLabels.title(zone),
                // 画面の名前(端末の言語の都市名・都市コード)に加えて、英語の都市名とIDでも探せる
                searchKey = "${ZoneLabels.cityName(id)} $id".lowercase(),
            )
        }.sortedWith(Comparator { a, b -> collator.compare(a.title, b.title) })
        return listOf(PickerItem(null, getString(R.string.follow_system_zone), pinned = true)) + cities
    }

    /** 設定画面の「東京 (TYO) ▼」の行 */
    private fun updateZoneRow() {
        val id = selectedZoneId
        zoneRow.text = if (id == null) {
            getString(R.string.zone_row_system, ZoneLabels.title(ZoneId.systemDefault()))
        } else {
            ZoneLabels.title(ZoneId.of(id))
        }
    }

    /** 検索欄つきの都市一覧を出す。選ぶとすぐ閉じる */
    private fun showZonePicker() {
        showPicker(getString(R.string.section_zone), getString(R.string.picker_search_hint), zoneItems, selectedZoneId) {
            selectedZoneId = it
            updateZoneRow()
        }
    }

    private fun updateBackgroundLabel(percent: Int) {
        backgroundLabel.text = getString(R.string.background_opacity, percent)
    }

    // ---------------------------------------------------------------- アプリ

    /** ホーム画面に出せる(ランチャーから起動できる)アプリの一覧 */
    @Suppress("DEPRECATION")
    private fun loadApps(): List<AppEntry> {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { AppEntry(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    /** 保存してあるアプリが、もう入っていなければ「既定」に戻す(「既定」「何もしない」はそのまま) */
    private fun installedOrDefault(saved: String?): String? =
        if (saved == null || saved == TapTarget.NONE || apps.any { it.packageName == saved }) saved else null

    /** 設定画面の「既定の時計アプリ ▼」などの行 */
    private fun updateTapRows() {
        clockRow.text = tapTitle(clockTap, getString(R.string.app_default_clock))
        calendarRow.text = tapTitle(calendarTap, getString(R.string.app_default_calendar))
    }

    private fun tapTitle(value: String?, defaultLabel: String): String = when (value) {
        null -> defaultLabel
        TapTarget.NONE -> getString(R.string.app_none)
        else -> apps.firstOrNull { it.packageName == value }?.label ?: defaultLabel
    }

    /** 「既定」「何もしない」を一番上に固定して、そのあとにアプリを並べた、検索できる一覧を出す */
    private fun showTapPicker(title: String, defaultLabel: String, selected: String?, onPicked: (String?) -> Unit) {
        val items = listOf(
            PickerItem(null, defaultLabel, pinned = true),
            PickerItem(TapTarget.NONE, getString(R.string.app_none), pinned = true),
        ) + apps.map { PickerItem(it.packageName, it.label, it.packageName.lowercase()) }
        showPicker(title, getString(R.string.picker_search_hint_app), items, selected, onPicked)
    }

    // ---------------------------------------------------------------- 保存

    private fun save() {
        val config = WidgetConfig(
            timeZoneId = selectedZoneId,
            theme = selectedTheme(),
            showDigital = switchDigital.isChecked,
            showAlarm = switchAlarm.isChecked,
            showHolidays = switchHolidays.isChecked,
            showLabel = switchLabel.isChecked,
            showSecondHand = switchSecondHand.isChecked,
            mondayStart = switchMondayStart.isChecked,
            swapPositions = switchSwap.isChecked,
            backgroundPercent = seekBackground.progress,
            clockApp = clockTap,
            calendarApp = calendarTap,
        )
        WidgetPrefs.save(this, appWidgetId, config)
        ClockCalendarWidget.update(this, AppWidgetManager.getInstance(this), appWidgetId)

        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
        finish()
    }
}
