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
}
