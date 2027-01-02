package app.vdaily.deskhub

import org.junit.Assert.*
import org.junit.Test

class DesktopModelTest {
    @Test fun windowsStayInBounds() {
        val area = Bounds(40, 20, 2400, 1100)
        for (position in -10..10) {
            val result = DesktopModel.windowBounds(area, position)
            assertTrue(result.left >= area.left && result.top >= area.top)
            assertTrue(result.right <= area.right && result.bottom <= area.bottom)
            assertTrue(result.right > result.left && result.bottom > result.top)
        }
    }

    @Test fun favoritesAreStableAndUnique() {
        assertEquals(listOf("a", "b"), DesktopModel.toggleFavorite(listOf("a"), "b"))
        assertEquals(listOf("b"), DesktopModel.toggleFavorite(listOf("a", "b"), "a"))
    }

    @Test fun searchFindsNameOrPackage() {
        assertTrue(DesktopModel.matches("Chrome", "com.android.chrome", " CHROME "))
        assertTrue(DesktopModel.matches("Browser", "com.example.browser", "example"))
        assertFalse(DesktopModel.matches("Chrome", "com.android.chrome", "terminal"))
    }

    @Test fun onlyRequestBoundsOnExplicitSupportedLaunch() {
        assertEquals(LaunchPlan.NORMAL, DesktopModel.launchPlan(false, false))
        assertEquals(LaunchPlan.NORMAL, DesktopModel.launchPlan(false, true))
        assertEquals(LaunchPlan.FALLBACK, DesktopModel.launchPlan(true, false))
        assertEquals(LaunchPlan.REQUEST_BOUNDS, DesktopModel.launchPlan(true, true))
    }

    @Test fun handlesTinyWindowsAndCyclesPositions() {
        val area = Bounds(-1, 20, 0, 21)
        assertEquals(area, DesktopModel.windowBounds(area, Int.MIN_VALUE))
        val tablet = Bounds(0, 0, 1280, 800)
        assertEquals(DesktopModel.windowBounds(tablet, -1), DesktopModel.windowBounds(tablet, 4))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsEmptyWindows() {
        DesktopModel.windowBounds(Bounds(0, 0, 0, 20), 0)
    }

    @Test fun folderOperationsCreateMoveRenameAndPrune() {
        val created = DesktopModel.createFolder(emptyList(), "f1", "  Work  ", listOf("a", "b", "a"))
        assertEquals(1, created.size)
        assertEquals("Work", created.first().name)
        assertEquals(listOf("a", "b"), created.first().appKeys)

        val renamed = DesktopModel.renameFolder(created, "f1", "Tools")
        assertEquals("Tools", renamed.first().name)
        assertEquals(renamed, DesktopModel.renameFolder(renamed, "f1", "   "))

        val second = DesktopModel.createFolder(renamed, "f2", "Media", listOf("c"))
        val moved = DesktopModel.addToFolder(second, "f2", "a")
        assertEquals(listOf("b"), moved.first { it.id == "f1" }.appKeys)
        assertEquals(listOf("c", "a"), moved.first { it.id == "f2" }.appKeys)

        val removed = DesktopModel.removeFromFolder(moved, "f1", "b")
        assertEquals(listOf("f2"), removed.map { it.id })

        val pruned = DesktopModel.removeMissingAppsFromFolders(removed, setOf("c"))
        assertEquals(listOf("c"), pruned.single().appKeys)
        assertTrue(DesktopModel.removeMissingAppsFromFolders(pruned, emptySet()).isEmpty())
    }
}
