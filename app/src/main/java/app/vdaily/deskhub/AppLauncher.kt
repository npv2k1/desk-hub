package app.vdaily.deskhub

import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.graphics.Rect
import android.net.Uri
import android.os.Build

class AppLauncher(private val activity: Activity) {
    private var nextPosition = 0
    private val launcherApps = activity.getSystemService(LauncherApps::class.java)

    fun advertisesFreeform(): Boolean =
        activity.packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)

    fun launch(app: DesktopApp, window: Boolean, onStarted: () -> Unit): String? {
        val plan = DesktopModel.launchPlan(window, advertisesFreeform())
        return try {
            val opts = if (plan == LaunchPlan.REQUEST_BOUNDS) windowOptions().toBundle() else null
            val la = launcherApps
            if (la != null && app.isWorkProfile) {
                la.startMainActivity(app.component, app.user, null, opts)
            } else {
                if (!available(app.component)) return "App is disabled or unavailable"
                if (la != null) {
                    val started = runCatching {
                        la.startMainActivity(app.component, app.user, null, opts)
                    }.isSuccess
                    if (!started) {
                        val intent = Intent.makeMainActivity(app.component)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                        activity.startActivity(intent, opts)
                    }
                } else {
                    val intent = Intent.makeMainActivity(app.component)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                    activity.startActivity(intent, opts)
                }
            }
            onStarted()
            when (plan) {
                LaunchPlan.REQUEST_BOUNDS -> "Window requested. Android may open the app full screen."
                LaunchPlan.FALLBACK -> "Freeform not advertised. Opened normally."
                LaunchPlan.NORMAL -> null
            }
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

    fun launchShortcut(shortcut: ShortcutInfo): String? {
        val la = launcherApps ?: return "Shortcuts are unavailable"
        return try {
            la.startShortcut(shortcut, null, null)
            null
        } catch (_: ActivityNotFoundException) {
            "Shortcut is no longer available"
        } catch (_: SecurityException) {
            "Android refused to open this shortcut"
        } catch (_: IllegalStateException) {
            "Shortcut cannot be started right now"
        }
    }

    fun uninstall(packageName: String): String? = try {
        val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        activity.startActivity(intent)
        null
    } catch (_: ActivityNotFoundException) {
        "Uninstall is unavailable"
    } catch (_: SecurityException) {
        "Android refused uninstall request"
    }

    @SuppressLint("WrongConstant", "PrivateApi")
    fun expandNotificationShade(): Boolean = runCatching {
        val statusBar = activity.getSystemService("statusbar") ?: return false
        val method = Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel")
        method.invoke(statusBar)
        true
    }.getOrDefault(false)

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
