package io.github.rendya2501.clockcalendarwidget

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId

class ZoneLabelsTest {

    private fun code(id: String) = ZoneLabels.codeFor(ZoneId.of(id))

    @Test
    fun knownCitiesUseTheirCodes() {
        assertEquals("TYO", code("Asia/Tokyo"))
        assertEquals("LON", code("Europe/London"))
        assertEquals("NYC", code("America/New_York"))
        assertEquals("BUE", code("America/Argentina/Buenos_Aires"))
    }

    @Test
    fun oldNamesStillMapToTheSameCode() {
        assertEquals("CCU", code("Asia/Calcutta"))
        assertEquals("SGN", code("Asia/Saigon"))
        assertEquals("IEV", code("Europe/Kiev"))
    }

    @Test
    fun unknownCitiesUseTheFirstThreeLetters() {
        assertEquals("ABI", code("Africa/Abidjan"))
        assertEquals("POR", code("Pacific/Port_Moresby"))
    }

    @Test
    fun utcIsJustUtc() {
        assertEquals("UTC", code("UTC"))
        assertEquals("UTC", ZoneLabels.cityName("UTC"))
    }

    @Test
    fun cityNameComesFromTheLastPartOfTheId() {
        assertEquals("Ho Chi Minh", ZoneLabels.cityName("Asia/Ho_Chi_Minh"))
        assertEquals("Buenos Aires", ZoneLabels.cityName("America/Argentina/Buenos_Aires"))
    }
}
