package app.vdaily.deskhub

import android.app.Activity
import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Build

class AppLauncher(private val activity: Activity) {
    var nextPosition = 0
        private set

    fun supportsFreeform(): Boolean =
        activity.packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)

    fun launch(app: DesktopApp, window: Boolean): String? {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(app.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            val options = if (window && supportsFreeform()) windowOptions() else null
            activity.startActivity(intent, options?.toBundle())
            if (window && options == null) "Freeform unavailable; opened normally" else null
        } catch (_: ActivityNotFoundException) {
            "Application no longer available"
        } catch (_: SecurityException) {
            "Android refused to open this activity"
        } catch (_: IllegalArgumentException) {
            "Android rejected the launch options. Try Open normally."
        }
    }

    @Suppress("DEPRECATION")
    private fun windowOptions(): ActivityOptions {
        val area = if (Build.VERSION.SDK_INT >= 30) activity.windowManager.currentWindowMetrics.bounds
        else Rect(0, 0, activity.resources.displayMetrics.widthPixels, activity.resources.displayMetrics.heightPixels)
        val b = DesktopModel.windowBounds(Bounds(area.left, area.top, area.right, area.bottom), nextPosition++)
        return ActivityOptions.makeBasic().setLaunchBounds(Rect(b.left, b.top, b.right, b.bottom))
    }
}
