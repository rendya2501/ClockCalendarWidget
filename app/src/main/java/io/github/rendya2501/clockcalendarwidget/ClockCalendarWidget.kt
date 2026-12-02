package io.github.rendya2501.clockcalendarwidget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.Icon
import android.provider.AlarmClock
import android.view.View
import android.widget.RemoteViews
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

class ClockCalendarWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, manager, it) }
    }

    // ウィジェットを削除したら、そのウィジェットの設定と、0時の更新の予約も消す
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { cancelMidnightUpdate(context, it) }
        WidgetPrefs.delete(context, appWidgetIds)
    }

    // 日付・時刻・タイムゾーン・次のアラームが変わったら描き直す
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            // 0時の更新(Android 8以降は、日付変更の通知がマニフェストの受信では届かないので、自分で予約している)
            ACTION_MIDNIGHT_UPDATE -> {
                val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    update(context, AppWidgetManager.getInstance(context), id)
                }
            }
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, ClockCalendarWidget::class.java)
                )
                onUpdate(context, manager, ids)
            }
        }
    }

    companion object {

        private const val ACTION_TAP_NOOP = "io.github.rendya2501.clockcalendarwidget.ACTION_TAP_NOOP"
        private const val ACTION_MIDNIGHT_UPDATE = "io.github.rendya2501.clockcalendarwidget.ACTION_MIDNIGHT_UPDATE"
        private const val MIDNIGHT_REQUEST_BASE = 100_000   // タップ用のPendingIntentの番号と重ならないようにする

        /** テーマに合わせた色。「端末に従う」は、更新した時点の端末のダーク/ライト設定で決める */
        private fun paletteFor(context: Context, theme: ThemeMode): Palette {
            val dark = when (theme) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> {
                    val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                    night == Configuration.UI_MODE_NIGHT_YES
                }
            }
            return if (dark) Palette.DARK else Palette.LIGHT
        }

        private fun withAlpha(color: Int, alpha: Int): Int =
            Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))

        /** 1つのウィジェットを描き直す(設定画面からも呼ぶ) */
        fun update(context: Context, manager: AppWidgetManager, id: Int) {
            val config = WidgetPrefs.load(context, id)
            val palette = paletteFor(context, config.theme)
            // 左右の入れ替えは、部品の並びだけが違う2つのレイアウトを使い分ける(idは同じ)
            val layout = if (config.swapPositions) R.layout.widget_calendar_clock else R.layout.widget_clock_calendar
            val views = RemoteViews(context.packageName, layout)

            applyClock(context, views, config, palette)
            applyCalendar(views, config, palette)
            applyBackground(views, config, palette)
            applyAlarmBell(context, views, config)
            applyTapTargets(context, views, id, config)

            manager.updateAppWidget(id, views)

            // このウィジェットの地域で、次に日付が変わる時刻に更新する(更新のたびに予約し直す)
            scheduleMidnightUpdate(context, id, config.zone)
        }

        /** 時計の部分: 文字盤、秒針、針のタイムゾーン、デジタル時計 */
        private fun applyClock(context: Context, views: RemoteViews, config: WidgetConfig, palette: Palette) {
            // 文字盤はCanvasで描いた画像
            views.setIcon(
                R.id.analog_clock, "setDial",
                Icon.createWithBitmap(ClockFace.createDial(context, config.label, palette.dialRing))
            )

            // 秒針。オフのときは外す(オンのときも毎回指定して、オフからオンへ戻せるようにする)
            val secondHand = if (config.showSecondHand) {
                Icon.createWithResource(context, R.drawable.hand_second)
            } else {
                null
            }
            views.setIcon(R.id.analog_clock, "setSecondHand", secondHand)

            // 針のタイムゾーン。null なら端末の設定に従う
            // (設定を「端末に従う」へ戻したときに前の値が残らないよう、nullでも必ず指定する)
            views.setString(R.id.analog_clock, "setTimeZone", config.timeZoneId)

            // デジタル時計(文字盤の中)。表示のオン/オフと、針と同じタイムゾーン
            // (板は文字盤と同じ白で、テーマに関係なく共通)
            views.setViewVisibility(R.id.digital_clock, if (config.showDigital) View.VISIBLE else View.GONE)
            views.setString(R.id.digital_clock, "setTimeZone", config.timeZoneId)

            // デジタル時計とベルの位置・大きさは、レイアウト側で文字盤に対する比率として決めてある
            // (ウィジェットの大きさを推定して計算する必要はない)
        }

        /** カレンダーの部分: Canvasで描いた画像。日本のタイムゾーンのときだけ、祝日を赤く描く */
        private fun applyCalendar(views: RemoteViews, config: WidgetConfig, palette: Palette) {
            val isHoliday: (LocalDate) -> Boolean =
                if (config.usesJapaneseHolidays) JapaneseHolidays::isHoliday else { _ -> false }
            views.setImageViewBitmap(
                R.id.calendar_image,
                CalendarRenderer.render(LocalDate.now(config.zone), config.mondayStart, palette, isHoliday)
            )
        }

        /** 背景の濃さ。背景の形(角丸)はそのままに、色の透明度だけを変える */
        private fun applyBackground(views: RemoteViews, config: WidgetConfig, palette: Palette) {
            val alpha = (255 * config.backgroundPercent / 100f).roundToInt()
            views.setColorStateList(
                R.id.root, "setBackgroundTintList",
                ColorStateList.valueOf(withAlpha(palette.background, alpha))
            )
        }

        /** アラームのベル。表示設定がオンで、次のアラームが設定されているときだけ表示する */
        private fun applyAlarmBell(context: Context, views: RemoteViews, config: WidgetConfig) {
            val hasAlarm = config.showAlarm &&
                    context.getSystemService(AlarmManager::class.java)?.nextAlarmClock != null
            views.setViewVisibility(R.id.alarm_icon, if (hasAlarm) View.VISIBLE else View.GONE)
        }

        /** タップしたときの動き。時計の部分は時計アプリ、カレンダーの部分はカレンダーアプリを起動する */
        private fun applyTapTargets(context: Context, views: RemoteViews, id: Int, config: WidgetConfig) {
            val clockPi = launchPendingIntent(context, id * 2, config.clockApp, ::defaultClockIntent)
            val calendarPi = launchPendingIntent(context, id * 2 + 1, config.calendarApp, ::defaultCalendarIntent)
            views.setOnClickPendingIntent(R.id.root, clockPi)
            views.setOnClickPendingIntent(R.id.analog_clock, clockPi)
            views.setOnClickPendingIntent(R.id.digital_area, clockPi)
            views.setOnClickPendingIntent(R.id.calendar_image, calendarPi)
        }

        private fun midnightPendingIntent(context: Context, id: Int, flag: Int): PendingIntent? {
            val intent = Intent(context, ClockCalendarWidget::class.java)
                .setAction(ACTION_MIDNIGHT_UPDATE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            return PendingIntent.getBroadcast(context, MIDNIGHT_REQUEST_BASE + id, intent, flag or PendingIntent.FLAG_IMMUTABLE)
        }

        /**
         * 0時の更新を予約する。正確な時刻のアラームではないので、特別な権限は要らない(数分ずれることはある)。
         * 端末が眠っているときは起こさず、使い始めたときに実行される。
         */
        private fun scheduleMidnightUpdate(context: Context, id: Int, zone: ZoneId) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val triggerAt = MidnightClock.nextAfter(Instant.now(), zone).toEpochMilli()
            val pending = midnightPendingIntent(context, id, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, triggerAt, pending)
        }

        private fun cancelMidnightUpdate(context: Context, id: Int) {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
            val pending = midnightPendingIntent(context, id, PendingIntent.FLAG_NO_CREATE) ?: return
            alarmManager.cancel(pending)
            pending.cancel()
        }

        /** 設定で選ばれたアプリを起動するPendingIntent。未設定(または削除済み)なら既定のアプリ */
        private fun launchPendingIntent(
            context: Context,
            requestCode: Int,
            chosenPackage: String?,
            defaultIntent: (Context) -> Intent,
        ): PendingIntent {
            // 「何もしない」。クリックの設定を外す方法は、前に設定した動きが残ることがあるので、
            // 何も起きない通知(受け取っても無視する)を指定して、確実に上書きする
            if (chosenPackage == TapTarget.NONE) {
                val noop = Intent(context, ClockCalendarWidget::class.java).setAction(ACTION_TAP_NOOP)
                return PendingIntent.getBroadcast(
                    context, requestCode, noop, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            }
            val chosen = chosenPackage?.let { context.packageManager.getLaunchIntentForPackage(it) }
            val intent = (chosen ?: defaultIntent(context)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        /**
         * probe(例: アラームを表示する)を受け付ける端末の既定アプリを探し、アイコンをタップしたときと同じ起動用Intentを作る。
         * 見つからなければ probe そのものを返す。
         */
        @Suppress("DEPRECATION")
        private fun defaultAppIntent(context: Context, probe: Intent): Intent {
            val pm = context.packageManager
            val pkg = pm.resolveActivity(probe, PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName
            return pkg?.let { pm.getLaunchIntentForPackage(it) } ?: probe
        }

        /** 端末の既定の時計アプリ */
        private fun defaultClockIntent(context: Context): Intent =
            defaultAppIntent(context, Intent(AlarmClock.ACTION_SHOW_ALARMS))

        /** 端末の既定のカレンダーアプリ(Googleカレンダーなど) */
        private fun defaultCalendarIntent(context: Context): Intent =
            defaultAppIntent(context, Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR))
    }
}
