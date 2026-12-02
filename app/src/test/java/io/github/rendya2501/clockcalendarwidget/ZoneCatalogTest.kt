package io.github.rendya2501.clockcalendarwidget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoneCatalogTest {

    @Test
    fun containsMajorCities() {
        val ids = ZoneCatalog.ids()

        assertTrue(ids.isNotEmpty())
        assertTrue(ids.contains("Asia/Tokyo"))
        assertTrue(ids.contains("UTC"))
    }

    @Test
    fun idsAreDistinctAndSorted() {
        val ids = ZoneCatalog.ids()

        assertEquals(ids.distinct(), ids)
        assertEquals(ids.sorted(), ids)
    }
}
