package app.vdaily.deskhub

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable

data class DesktopApp(val name: String, val component: ComponentName, val icon: Drawable) {
    val key: String get() = component.flattenToString()
}

class AppCatalog(private val context: Context) {
    fun load(): List<DesktopApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0).mapNotNull { info ->
            val activity = info.activityInfo ?: return@mapNotNull null
            if (activity.packageName == context.packageName) return@mapNotNull null
            DesktopApp(info.loadLabel(pm).toString(),
                ComponentName(activity.packageName, activity.name), info.loadIcon(pm))
        }.distinctBy { it.key }.sortedBy { it.name.lowercase() }
    }
}
