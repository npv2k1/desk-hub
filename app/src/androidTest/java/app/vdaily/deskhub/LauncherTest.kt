package app.vdaily.deskhub

import android.content.pm.PackageManager
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.regex.Pattern

/** Each phase runs in a fresh instrumentation process on a disposable English AOSP tablet. */
class LauncherTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val device = UiDevice.getInstance(instrumentation)
    private val homeTile = By.res("home_tile_com.android.settings")
    private val libraryTile = By.res("library_tile_com.android.settings")
    private val calendarTile = By.res("home_tile_com.android.calendar")
    private val shortcut = By.res("dock_item_com.android.settings")
    private val searchField = By.res("search_input")

    private fun find(selector: BySelector): UiObject2 =
        checkNotNull(device.wait(Until.findObject(selector), 15_000)) {
            val visible = device.findObjects(By.text(Pattern.compile(".+"))).map { it.text }
            "Missing $selector in ${device.currentPackageName}. Visible text: $visible"
        }

    private fun label(text: String) = By.text(Pattern.compile(Pattern.quote(text), Pattern.CASE_INSENSITIVE))

    private fun screenshot(name: String) {
        device.waitForIdle()
        assertTrue(device.takeScreenshot(File(context.filesDir, "$name.png")))
    }

    private fun ready() {
        device.waitForIdle()
        val tutorial = label("Got it")
        device.findObject(tutorial)?.click()
        assertTrue(device.wait(Until.gone(tutorial), 5_000))
        find(By.res("library_button"))
        device.waitForIdle()
    }

    @Before fun openLauncher() {
        device.wakeUp()
        device.setOrientationNatural()
        val launch = checkNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName))
        assertEquals(MainActivity::class.java, instrumentation.startActivitySync(launch).javaClass)
        ready()
    }

    @After fun restoreRotation() = device.unfreezeRotation()

    private fun closeLibrary() {
        find(By.res("close_library_button")).click()
        assertTrue(device.wait(Until.gone(label("All apps")), 5_000))
        device.waitForIdle()
        ready()
    }

    private fun library() {
        find(By.res("library_button")).click()
        find(label("All apps"))
        device.waitForIdle()
    }

    private fun openSettingsMenu(query: String) {
        find(searchField).text = "does.not.exist"
        find(label("No matching apps"))
        assertTrue(device.wait(Until.gone(libraryTile), 5_000))
        find(searchField).text = query
        find(By.res("search_input").text(query))
        find(libraryTile).longClick()
    }

    @Test fun pinAndRotate() {
        assertTrue(device.displayHeight > device.displayWidth)
        screenshot("portrait")
        device.setOrientationLeft()
        ready()
        assertTrue(device.displayWidth > device.displayHeight)
        screenshot("landscape")
        // A pull down on the wallpaper should put the cursor straight in search.
        assertTrue(device.swipe(210, 260, 210, 520, 14))
        find(searchField)
        closeLibrary()
        library()
        screenshot("library")
        openSettingsMenu("com.android.settings")
        find(label("Pin to dock")).click()
        device.waitForIdle()
        find(By.res("filter_favorites")).click()
        find(searchField).text = "Sett"
        find(By.res("search_input").text("Sett"))
        device.setOrientationNatural()
        find(By.res("filter_favorites").checked(true))
        assertEquals("Sett", find(searchField).text)
        find(libraryTile)
        closeLibrary()
        find(shortcut)
        find(homeTile).longClick()
        find(label("Move on Home"))
        screenshot("edit")
        find(label("Move on Home")).click()
        find(By.res("cancel_move_button"))
        screenshot("move")
        find(calendarTile).click()
        assertTrue(device.wait(Until.gone(By.res("cancel_move_button")), 5_000))
    }

    @Test fun relaunchFromDock() {
        val calendar = find(calendarTile)
        assertTrue(find(homeTile).visibleCenter.y < calendar.visibleCenter.y)
        find(shortcut).click()
        find(By.pkg("com.android.settings").depth(0))
    }

    @Test fun unpinAndRequestWindow() {
        find(shortcut).longClick()
        find(label("Unpin from dock")).click()
        assertTrue(device.wait(Until.gone(shortcut), 5_000))
        find(By.res("dock_recent_com.android.settings"))
        library()
        find(By.res("settings_button")).click()
        find(label("Afterglow")).click()
        ready()
        device.setOrientationLeft()
        ready()
        screenshot("afterglow")
        library()
        val advertised = context.packageManager.hasSystemFeature(
            PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)
        openSettingsMenu("Settings")
        val option = if (advertised) "Request floating window" else "Floating unavailable · Open normally"
        find(By.text(option)).click()
        find(By.pkg("com.android.settings").depth(0))
    }

    @Test fun homeChooser() {
        assertTrue(FavoritesStore(context).sunset)
        library()
        find(By.res("settings_button")).click()
        find(By.textContains("Freeform"))
        screenshot("customize")
        find(label("Choose Home app")).click()
        val home = find(label("Desk Hub"))
        assertTrue(home.applicationPackage in setOf("com.android.settings", "com.android.permissioncontroller"))
    }
}
