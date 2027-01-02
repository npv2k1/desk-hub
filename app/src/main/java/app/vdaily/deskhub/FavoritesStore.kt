package app.vdaily.deskhub

import android.content.Context
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

class FavoritesStore(context: Context) {
    private val prefs = context.getSharedPreferences("desktop", Context.MODE_PRIVATE)

    // Keep existing pins, including an intentionally empty dock, when upgrading.
    fun firstRunPins(apps: List<DesktopApp>) {
        if (prefs.contains("favorites") || apps.isEmpty()) return
        val choices = listOf("browser", "chrome", "documentsui", "deskclock", "gallery", "messaging", "camera", "contacts")
        val defaults = choices.mapNotNull { role ->
            apps.firstOrNull { it.component.packageName.substringAfterLast('.').startsWith(role) }?.key
        }.distinct().take(4)
        pins(defaults)
    }

    private fun keys(name: String): List<String> = runCatching {
        val array = JSONArray(prefs.getString(name, "[]"))
        List(array.length()) { array.getString(it) }.distinct()
    }.getOrDefault(emptyList())

    private fun save(name: String, keys: List<String>) {
        prefs.edit().putString(name, JSONArray(keys).toString()).apply()
    }

    fun pins() = keys("favorites")
    fun pins(value: List<String>) = save("favorites", value)
    fun order() = keys("order")
    fun order(value: List<String>) = save("order", value)
    fun hidden() = keys("hidden").toSet()
    fun hide(key: String, hidden: Boolean) {
        val current = hidden()
        save("hidden", (if (hidden) current + key else current - key).toList())
    }

    fun history() = keys("history")
    fun opened(key: String) {
        if (showRecent) save("history", HomeLayout.recent(history(), key))
    }

    fun folders(): List<AppFolder> = runCatching {
        val array = JSONArray(prefs.getString("folders", "[]"))
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val id = obj.optString("id")
                val name = obj.optString("name", "Folder")
                val appArray = obj.optJSONArray("apps") ?: JSONArray()
                val appKeys = List(appArray.length()) { appArray.getString(it) }.distinct()
                if (id.isNotBlank() && appKeys.isNotEmpty()) {
                    add(AppFolder(id = id, name = name, appKeys = appKeys))
                }
            }
        }
    }.getOrDefault(emptyList())

    fun folders(value: List<AppFolder>) {
        val array = JSONArray()
        for (folder in value) {
            if (folder.appKeys.isEmpty()) continue
            val obj = JSONObject()
                .put("id", folder.id)
                .put("name", folder.name)
                .put("apps", JSONArray(folder.appKeys.distinct()))
            array.put(obj)
        }
        prefs.edit().putString("folders", array.toString()).apply()
    }

    var showRecent: Boolean
        get() = prefs.getBoolean("showRecent", true)
        set(value) {
            if (!value) prefs.edit().remove("history").apply()
            prefs.edit().putBoolean("showRecent", value).apply()
        }

    var wallpaperMode: WallpaperMode
        get() = WallpaperMode.fromId(
            prefs.getString("wallpaperMode", null),
            legacySunset = prefs.getBoolean("sunset", false),
        )
        set(value) {
            prefs.edit()
                .putString("wallpaperMode", value.id)
                .putBoolean("sunset", value == WallpaperMode.AFTERGLOW)
                .apply()
        }

    var sunset: Boolean
        get() = prefs.getBoolean("sunset", false)
        set(value) {
            wallpaperMode = if (value) WallpaperMode.AFTERGLOW else WallpaperMode.TIDE
        }

    var dynamicColor: Boolean
        get() = prefs.getBoolean("dynamicColor", Build.VERSION.SDK_INT >= 31)
        set(value) = prefs.edit().putBoolean("dynamicColor", value).apply()

    var gridDensity: GridDensity
        get() = GridDensity.fromId(prefs.getString("gridDensity", null))
        set(value) = prefs.edit().putString("gridDensity", value.id).apply()

    var showDashboard: Boolean
        get() = prefs.getBoolean("showDashboard", true)
        set(value) = prefs.edit().putBoolean("showDashboard", value).apply()

    var immersive: Boolean
        get() = prefs.getBoolean("immersive", true)
        set(value) = prefs.edit().putBoolean("immersive", value).apply()

    var appWidgetId: Int
        get() = prefs.getInt("appWidgetId", -1)
        set(value) = prefs.edit().putInt("appWidgetId", value).apply()
}
