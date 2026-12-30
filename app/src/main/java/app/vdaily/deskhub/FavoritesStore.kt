package app.vdaily.deskhub

import android.content.Context
import org.json.JSONArray

class FavoritesStore(context: Context) {
    private val preferences = context.getSharedPreferences("desktop", Context.MODE_PRIVATE)
    fun load(): List<String> = runCatching {
        val array = JSONArray(preferences.getString("favorites", "[]"))
        List(array.length()) { array.getString(it) }.distinct()
    }.getOrDefault(emptyList())
    fun save(keys: List<String>) {
        preferences.edit().putString("favorites", JSONArray(keys).toString()).apply()
    }
}
