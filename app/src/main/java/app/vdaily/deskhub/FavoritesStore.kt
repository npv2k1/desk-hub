package app.vdaily.deskhub

import android.content.Context
import org.json.JSONArray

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

    var showRecent: Boolean
        get() = prefs.getBoolean("showRecent", true)
        set(value) {
            if (!value) prefs.edit().remove("history").apply()
            prefs.edit().putBoolean("showRecent", value).apply()
        }
    var sunset: Boolean
        get() = prefs.getBoolean("sunset", false)
        set(value) = prefs.edit().putBoolean("sunset", value).apply()
    var immersive: Boolean
        get() = prefs.getBoolean("immersive", true)
        set(value) = prefs.edit().putBoolean("immersive", value).apply()
}
