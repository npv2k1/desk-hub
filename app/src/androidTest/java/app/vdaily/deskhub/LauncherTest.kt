package app.vdaily.deskhub

import android.content.pm.PackageManager
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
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
    private val tile = By.desc("Settings").clazz(LinearLayout::class.java)
    private val shortcut = By.desc("Settings").clazz(ImageButton::class.java)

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

    @Before fun openLauncher() {
        device.wakeUp()
        device.setOrientationNatural()
        val launch = checkNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName))
        val activity = instrumentation.startActivitySync(launch)
        assertEquals(MainActivity::class.java, activity.javaClass)
        find(label("Desk settings"))
    }

    @After fun restoreRotation() = device.unfreezeRotation()

    @Test fun pinAndRotate() {
        val input = find(By.clazz(EditText::class.java))
        input.text = "does.not.exist"
        find(label("No matching apps"))
        input.text = "com.android.settings"
        find(tile).longClick()
        find(label("Pin to dock")).click()
        find(shortcut)
        find(By.clazz(EditText::class.java)).text = ""
        find(label("Favorites")).click()
        find(label("All apps"))
        find(By.clazz(EditText::class.java)).text = "Sett"
        assertTrue(device.displayHeight > device.displayWidth)
        screenshot("portrait")
        device.setOrientationLeft()
        find(label("All apps"))
        assertEquals("Sett", find(By.clazz(EditText::class.java)).text)
        find(tile)
        find(shortcut)
        assertTrue(device.displayWidth > device.displayHeight)
        find(label("All apps")).click()
        find(label("Applications"))
        screenshot("landscape")
    }

    @Test fun relaunchFromDock() {
        find(shortcut).click()
        find(By.pkg("com.android.settings").depth(0))
    }

    @Test fun unpinAndRequestWindow() {
        find(shortcut).longClick()
        find(label("Unpin from dock")).click()
        find(label("Long-press an app to pin"))
        assertTrue(device.wait(Until.gone(shortcut), 5_000))
        val advertised = context.packageManager.hasSystemFeature(
            PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)
        find(By.textStartsWith(if (advertised) "Freeform advertised" else "Freeform not advertised"))
        find(By.clazz(EditText::class.java)).text = "Settings"
        find(tile).longClick()
        val option = if (advertised) "Request floating window" else "Floating unavailable · Open normally"
        find(By.text(option)).click()
        find(By.pkg("com.android.settings").depth(0))
    }

    @Test fun homeChooser() {
        find(label("Desk settings")).click()
        find(label("Choose Home app")).click()
        find(By.pkg("com.android.settings").depth(0))
        find(label("Desk Hub"))
    }
}
