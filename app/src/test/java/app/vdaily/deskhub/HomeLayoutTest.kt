package app.vdaily.deskhub

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.util.Locale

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

    @Test fun gridDensityAdjustsTabletSlots() {
        assertEquals(5, HomeLayout.columns(1280, 800, GridDensity.COMFORTABLE))
        assertEquals(2, HomeLayout.rows(800, true, GridDensity.COMFORTABLE))
        assertEquals(6, HomeLayout.columns(1280, 800, GridDensity.BALANCED))
        assertEquals(3, HomeLayout.rows(800, true, GridDensity.BALANCED))
        assertEquals(7, HomeLayout.columns(1280, 800, GridDensity.DENSE))
        assertEquals(4, HomeLayout.rows(800, true, GridDensity.DENSE))
        assertEquals(4, HomeLayout.columns(800, 1280, GridDensity.BALANCED))
        assertEquals(4, HomeLayout.rows(1280, false, GridDensity.BALANCED))
    }

    @Test fun weekdayLabelsHandleVietnameseAndEnglish() {
        val vi = Locale.forLanguageTag("vi-VN")
        val viLabels = DayOfWeek.entries.map { HomeLayout.shortWeekdayLabel(it, vi) }
        assertEquals(listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN"), viLabels)
        assertEquals(7, viLabels.toSet().size)

        val enLabels = DayOfWeek.entries.map { HomeLayout.shortWeekdayLabel(it, Locale.US) }
        assertEquals(7, enLabels.toSet().size)
        assertTrue(enLabels.all { it.isNotBlank() && it.length <= 3 })
    }

    @Test fun homeEntriesGroupAppsIntoFoldersAtFirstSlot() {
        val folders = listOf(AppFolder("f1", "Tools", listOf("b", "d", "missing")))
        val entries = HomeLayout.homeEntries(listOf("a", "b", "c", "d"), folders)
        assertEquals(3, entries.size)
        assertEquals(HomeItem.App("a"), entries[0])
        val folderItem = entries[1] as HomeItem.Folder
        assertEquals(listOf("b", "d"), folderItem.folder.appKeys)
        assertEquals(HomeItem.App("c"), entries[2])
    }
}
