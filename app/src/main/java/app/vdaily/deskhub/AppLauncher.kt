package app.vdaily.deskhub

import android.app.Activity
import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.os.Build

class AppLauncher(private val activity: Activity) {
    private var nextPosition = 0

    fun advertisesFreeform(): Boolean =
        activity.packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)

    fun launch(app: DesktopApp, window: Boolean, onStarted: () -> Unit): String? {
        val plan = DesktopModel.launchPlan(window, advertisesFreeform())
        return try {
            if (!available(app.component)) return "App is disabled or unavailable"
            val intent = Intent.makeMainActivity(app.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val feedback = if (plan == LaunchPlan.REQUEST_BOUNDS) {
                activity.startActivity(intent, windowOptions().toBundle())
                "Window requested. Android may open the app full screen."
            } else {
                activity.startActivity(intent)
                if (plan == LaunchPlan.FALLBACK) "Freeform not advertised. Opened normally." else null
            }
            onStarted()
            feedback
        } catch (_: PackageManager.NameNotFoundException) {
            "App is no longer installed"
        } catch (_: ActivityNotFoundException) {
            "App is no longer available"
        } catch (_: SecurityException) {
            "Android refused to open this app"
        } catch (_: IllegalArgumentException) {
            "Android rejected the launch. Try Open normally."
        }
    }

    private fun available(component: ComponentName): Boolean {
        val info = activity.packageManager.getActivityInfo(component, 0)
        return info.exported && info.enabled && info.applicationInfo.enabled
    }

    private fun windowOptions(): ActivityOptions {
        val area = if (Build.VERSION.SDK_INT >= 30) activity.windowManager.currentWindowMetrics.bounds
        else activity.resources.displayMetrics.run { Rect(0, 0, widthPixels, heightPixels) }
        val b = DesktopModel.windowBounds(Bounds(area.left, area.top, area.right, area.bottom), nextPosition++)
        return ActivityOptions.makeBasic().setLaunchBounds(Rect(b.left, b.top, b.right, b.bottom))
    }
}
