package app.vdaily.deskhub

import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

sealed interface HomeItem {
    val stableId: String

    data class App(val key: String) : HomeItem {
        override val stableId: String get() = "app:$key"
    }

    data class Folder(val folder: AppFolder) : HomeItem {
        override val stableId: String get() = "folder:${folder.id}"
    }
}

/** App positions are independent of the number of columns on a particular screen. */
object HomeLayout {
    fun visible(order: List<String>, installed: List<String>, hidden: Set<String>): List<String> {
        val available = installed.toSet() - hidden
        return (order + installed).distinct().filter { it in available }
    }

    fun swap(order: List<String>, source: String, target: String): List<String> {
        if (source !in order || target !in order) return order
        return order.map { when (it) { source -> target; target -> source; else -> it } }
    }

    fun recent(history: List<String>, key: String) = (listOf(key) + history).distinct().take(8)

    fun dockHistory(history: List<String>, pinned: List<String>, installed: Set<String>) =
        history.distinct().filter { it in installed && it !in pinned }.take(3)

    fun columns(width: Int, height: Int) = when {
        width >= 940 && width > height -> 6
        width >= 690 && width > height -> 5
        width >= 420 -> 4
        else -> 3
    }

    fun rows(height: Int, landscape: Boolean) = when {
        height < 450 -> 1
        height < 640 || landscape -> 2
        else -> 3
    }

    fun columns(width: Int, height: Int, density: GridDensity): Int {
        val landscape = width > height
        return when (density) {
            GridDensity.COMFORTABLE -> when {
                width >= 940 && landscape -> 5
                width >= 690 && landscape -> 4
                width >= 420 -> 4
                else -> 3
            }
            GridDensity.BALANCED -> columns(width, height)
            GridDensity.DENSE -> when {
                width >= 940 && landscape -> 7
                width >= 690 && landscape -> 6
                width >= 420 -> 5
                else -> 4
            }
        }
    }

    fun rows(height: Int, landscape: Boolean, density: GridDensity): Int {
        if (height < 450) return 1
        return when (density) {
            GridDensity.COMFORTABLE -> when {
                height < 640 || landscape -> 2
                else -> 3
            }
            GridDensity.BALANCED -> when {
                height < 640 -> 2
                landscape -> 3
                else -> 4
            }
            GridDensity.DENSE -> when {
                height < 640 -> 3
                landscape -> 4
                else -> 5
            }
        }
    }

    fun shortWeekdayLabel(day: DayOfWeek, locale: Locale): String {
        if (locale.language.equals("vi", ignoreCase = true)) {
            return when (day) {
                DayOfWeek.MONDAY -> "T2"
                DayOfWeek.TUESDAY -> "T3"
                DayOfWeek.WEDNESDAY -> "T4"
                DayOfWeek.THURSDAY -> "T5"
                DayOfWeek.FRIDAY -> "T6"
                DayOfWeek.SATURDAY -> "T7"
                DayOfWeek.SUNDAY -> "CN"
            }
        }
        val standalone = day.getDisplayName(TextStyle.SHORT_STANDALONE, locale).trim()
        val raw = standalone.ifEmpty { day.getDisplayName(TextStyle.SHORT, locale).trim() }
        return raw.trimEnd('.').take(3)
    }

    fun homeEntries(visibleKeys: List<String>, folders: List<AppFolder>): List<HomeItem> {
        val visibleSet = visibleKeys.toSet()
        val activeFolders = folders.mapNotNull { folder ->
            val keys = folder.appKeys.filter { it in visibleSet }.distinct()
            if (keys.isEmpty()) null else folder.copy(appKeys = keys)
        }
        val folderByFirstKey = mutableMapOf<String, AppFolder>()
        val groupedKeys = mutableSetOf<String>()
        for (folder in activeFolders) {
            folder.appKeys.forEach { groupedKeys += it }
            folderByFirstKey[folder.appKeys.first()] = folder
        }
        val emittedFolders = mutableSetOf<String>()
        val entries = mutableListOf<HomeItem>()
        for (key in visibleKeys) {
            if (key !in groupedKeys) {
                entries += HomeItem.App(key)
            } else {
                val folder = folderByFirstKey[key]
                if (folder != null && emittedFolders.add(folder.id)) {
                    entries += HomeItem.Folder(folder)
                }
            }
        }
        return entries
    }
}
