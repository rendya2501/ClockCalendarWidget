package io.github.rendya2501.clockcalendarwidget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class WidgetConfigTest {

    @Test
    fun defaultsKeepTheOriginalLook() {
        val config = WidgetConfig()
        assertEquals(ThemeMode.DARK, config.theme)
        assertEquals(100, config.backgroundPercent)
        assertTrue(config.showSecondHand)
        assertFalse(config.mondayStart)
        assertFalse(config.swapPositions)
        assertEquals(null, config.clockApp)
        assertEquals(null, config.calendarApp)
    }

    @Test
    fun labelFollowsTheZoneAndCanBeHidden() {
        assertEquals("TYO", WidgetConfig(timeZoneId = "Asia/Tokyo").label)
        assertEquals("LON", WidgetConfig(timeZoneId = "Europe/London").label)
        assertEquals("", WidgetConfig(timeZoneId = "Asia/Tokyo", showLabel = false).label)
    }

    @Test
    fun invalidZoneFallsBackToTheSystemZone() {
        assertEquals(ZoneId.systemDefault(), WidgetConfig(timeZoneId = "Nope/Nope").zone)
        assertEquals(ZoneId.systemDefault(), WidgetConfig(timeZoneId = null).zone)
    }

    @Test
    fun japaneseHolidaysOnlyApplyToJapaneseTime() {
        assertTrue(WidgetConfig(timeZoneId = "Asia/Tokyo").usesJapaneseHolidays)
        assertFalse(WidgetConfig(timeZoneId = "Asia/Tokyo", showHolidays = false).usesJapaneseHolidays)
        assertFalse(WidgetConfig(timeZoneId = "Europe/London").usesJapaneseHolidays)
        assertFalse(WidgetConfig(timeZoneId = "America/New_York").usesJapaneseHolidays)
    }

    @Test
    fun noneTapTargetCannotBeAPackageName() {
        // パッケージ名には「:」が使えないので、「何もしない」の印と、アプリ名が重ならない
        assertTrue(TapTarget.NONE.contains(':'))
    }

    @Test
    fun lightAndDarkPalettesDiffer() {
        assertNotEquals(Palette.DARK.background, Palette.LIGHT.background)
        assertEquals(Palette.DARK.accent, Palette.LIGHT.accent)
    }
}
