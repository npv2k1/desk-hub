package app.vdaily.deskhub

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.content.res.Resources
import android.graphics.drawable.Drawable

data class DesktopApp(val name: String, val component: ComponentName, val icon: Drawable) {
    val key: String get() = component.flattenToString()
}

class AppCatalog(private val context: Context) {
    private val pm = context.packageManager

    fun load(): List<DesktopApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0).mapNotNull(::entry)
            .distinctBy { it.key }.sortedBy { it.name.lowercase() }
    }

    private fun entry(info: ResolveInfo): DesktopApp? {
        val activity = info.activityInfo ?: return null
        if (activity.packageName == context.packageName || !activity.exported ||
            !activity.enabled || !activity.applicationInfo.enabled) return null
        return try {
            DesktopApp(info.loadLabel(pm).toString(),
                ComponentName(activity.packageName, activity.name), info.loadIcon(pm))
        } catch (_: Resources.NotFoundException) {
            // A package can disappear between enumeration and loading its icon.
            null
        } catch (_: SecurityException) {
            null
        }
    }
}
