package app.vdaily.deskhub

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.pm.ShortcutInfo
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

data class DesktopApp(
    val name: String,
    val component: ComponentName,
    val icon: Drawable,
    val user: UserHandle = Process.myUserHandle(),
    val isWorkProfile: Boolean = false,
    val isSystemApp: Boolean = false,
) {
    val key: String
        get() = if (!isWorkProfile) component.flattenToString()
        else "${component.flattenToString()}#${user.hashCode()}"
}

object IconBitmapCache {
    private val cache = object : LruCache<String, ImageBitmap>(180) {}

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun getOrRender(app: DesktopApp, sizePx: Int): ImageBitmap {
        val clamped = sizePx.coerceIn(48, 256)
        val cacheKey = "${app.key}@$clamped"
        cache.get(cacheKey)?.let { return it }
        val bitmap = Bitmap.createBitmap(clamped, clamped, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val drawable = app.icon.constantState?.newDrawable()?.mutate() ?: app.icon
        drawable.setBounds(0, 0, clamped, clamped)
        drawable.draw(canvas)
        val image = bitmap.asImageBitmap()
        cache.put(cacheKey, image)
        return image
    }

    fun clear() = cache.evictAll()
}

class AppCatalog(private val context: Context) {
    private val pm = context.packageManager
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)

    fun load(): List<DesktopApp> {
        val fromLauncherApps = loadViaLauncherApps()
        val apps = if (fromLauncherApps.isNotEmpty()) fromLauncherApps else loadViaPackageManager()
        return apps.distinctBy { it.key }.sortedBy { it.name.lowercase() }
    }

    private fun loadViaLauncherApps(): List<DesktopApp> = runCatching {
        val la = launcherApps ?: return emptyList()
        val profiles = userManager?.userProfiles ?: listOf(Process.myUserHandle())
        val myUser = Process.myUserHandle()
        buildList {
            for (profile in profiles) {
                val isWork = profile != myUser
                val activities = runCatching { la.getActivityList(null, profile) }.getOrDefault(emptyList())
                for (info in activities) {
                    entryFromLauncherInfo(info, profile, isWork)?.let(::add)
                }
            }
        }
    }.getOrDefault(emptyList())

    private fun entryFromLauncherInfo(
        info: LauncherActivityInfo,
        user: UserHandle,
        isWork: Boolean,
    ): DesktopApp? {
        val component = info.componentName ?: return null
        if (component.packageName == context.packageName) return null
        val appInfo = info.applicationInfo ?: return null
        if (!appInfo.enabled) return null
        val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
            (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
        val density = maxOf(context.resources.displayMetrics.densityDpi, 320)
        val drawable = runCatching { info.getBadgedIcon(density) }
            .recoverCatching { info.getIcon(density) }
            .getOrNull() ?: return null
        return runCatching {
            DesktopApp(
                name = info.label.toString(),
                component = component,
                icon = drawable,
                user = user,
                isWorkProfile = isWork,
                isSystemApp = isSystem,
            )
        }.getOrNull()
    }

    private fun loadViaPackageManager(): List<DesktopApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0).mapNotNull(::entryFromResolveInfo)
    }

    // Prefer a sharp launcher asset even on mdpi tablets where Home icons exceed 48 dp.
    private fun launcherIcon(info: ResolveInfo): Drawable {
        if (info.iconResource != 0 && info.resolvePackageName == null) {
            try {
                val resources = pm.getResourcesForApplication(info.activityInfo.applicationInfo)
                val density = maxOf(resources.displayMetrics.densityDpi, 320)
                resources.getDrawableForDensity(info.iconResource, density, null)?.let { return it }
            } catch (_: Resources.NotFoundException) {
                // Fallback includes platform defaults for incomplete launcher resources.
            } catch (_: PackageManager.NameNotFoundException) {
                // Package changed during enumeration.
            }
        }
        return info.loadIcon(pm)
    }

    private fun entryFromResolveInfo(info: ResolveInfo): DesktopApp? {
        val activity = info.activityInfo ?: return null
        if (activity.packageName == context.packageName || !activity.exported ||
            !activity.enabled || !activity.applicationInfo.enabled
        ) return null
        val isSystem = (activity.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
            (activity.applicationInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
        return try {
            DesktopApp(
                name = info.loadLabel(pm).toString(),
                component = ComponentName(activity.packageName, activity.name),
                icon = launcherIcon(info),
                isSystemApp = isSystem,
            )
        } catch (_: Resources.NotFoundException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    fun loadShortcuts(app: DesktopApp): List<ShortcutInfo> {
        val la = launcherApps ?: return emptyList()
        if (!runCatching { la.hasShortcutHostPermission() }.getOrDefault(false)) return emptyList()
        return runCatching {
            val query = LauncherApps.ShortcutQuery()
                .setPackage(app.component.packageName)
                .setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
                )
            la.getShortcuts(query, app.user).orEmpty()
                .filter { it.isEnabled }
                .sortedBy { it.rank }
                .take(4)
        }.getOrDefault(emptyList())
    }

    companion object {
        fun isAdaptiveIcon(drawable: Drawable): Boolean = drawable is AdaptiveIconDrawable
    }
}
