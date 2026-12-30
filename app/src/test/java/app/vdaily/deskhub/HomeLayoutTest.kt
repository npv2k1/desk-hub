package app.vdaily.deskhub

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class HomeLayoutTest {
    @Test fun homeOrderSurvivesCatalogChanges() {
        val ordered = HomeLayout.visible(listOf("gone", "b", "a"), listOf("a", "b", "c"), setOf("a"))
        assertEquals(listOf("b", "c"), ordered)
        assertEquals(listOf("c", "b"), HomeLayout.swap(ordered, "b", "c"))
        assertEquals(ordered, HomeLayout.swap(ordered, "gone", "c"))
    }

    @Test fun historyIsBoundedAndNeverDuplicatesPins() {
        val history = (0..10).fold(emptyList<String>()) { list, i -> HomeLayout.recent(list, i.toString()) }
        val recent = HomeLayout.recent(history, "7")
        assertEquals(8, recent.size)
        assertEquals("7", recent.first())
        assertEquals(1, recent.count { it == "7" })
        val dock = HomeLayout.dockHistory(recent, listOf("10"), setOf("10", "7", "6", "5", "4"))
        assertEquals(listOf("7", "6", "5"), dock)
        assertFalse("10" in dock)
    }

    @Test fun responsiveGridKeepsTwelveSlotsOnTabletRotation() {
        assertEquals(6, HomeLayout.columns(1280, 800))
        assertEquals(4, HomeLayout.columns(800, 1280))
        assertEquals(2, HomeLayout.rows(776, true))
        assertEquals(3, HomeLayout.rows(1256, false))
        assertEquals(3, HomeLayout.columns(360, 720))
    }
}
