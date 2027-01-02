package app.vdaily.deskhub

data class Bounds(val left: Int, val top: Int, val right: Int, val bottom: Int)

enum class LaunchPlan { NORMAL, FALLBACK, REQUEST_BOUNDS }

enum class WallpaperMode(val id: String, val label: String) {
    TIDE("tide", "Tide"),
    AFTERGLOW("afterglow", "Afterglow"),
    AURORA("aurora", "Aurora"),
    SYSTEM("system", "Device");

    companion object {
        fun fromId(id: String?, legacySunset: Boolean = false): WallpaperMode =
            entries.firstOrNull { it.id == id } ?: if (legacySunset) AFTERGLOW else TIDE
    }
}

enum class GridDensity(val id: String, val label: String) {
    COMFORTABLE("comfortable", "Comfort"),
    BALANCED("balanced", "Balanced"),
    DENSE("dense", "Dense");

    companion object {
        fun fromId(id: String?): GridDensity = entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

data class AppFolder(
    val id: String,
    val name: String,
    val appKeys: List<String>,
)

object DesktopModel {
    fun launchPlan(requestWindow: Boolean, advertised: Boolean): LaunchPlan = when {
        !requestWindow -> LaunchPlan.NORMAL
        advertised -> LaunchPlan.REQUEST_BOUNDS
        else -> LaunchPlan.FALLBACK
    }

    fun windowBounds(area: Bounds, position: Int): Bounds {
        val width = area.right - area.left
        val height = area.bottom - area.top
        require(width > 0 && height > 0)
        val w = (width * 0.72).toInt().coerceAtLeast(1)
        val h = (height * 0.72).toInt().coerceAtLeast(1)
        val step = Math.floorMod(position, 5)
        val x = area.left + (width - w) * step / 4
        val y = area.top + (height - h) * step / 4
        return Bounds(x, y, x + w, y + h)
    }

    fun toggleFavorite(current: List<String>, key: String): List<String> =
        if (key in current) current.filterNot { it == key } else current + key

    fun matches(label: String, packageName: String, query: String): Boolean =
        query.trim().let { label.contains(it, ignoreCase = true) || packageName.contains(it, ignoreCase = true) }

    fun createFolder(
        folders: List<AppFolder>,
        id: String,
        name: String,
        appKeys: List<String>,
    ): List<AppFolder> {
        val cleanName = name.trim().ifEmpty { "Folder" }
        val uniqueKeys = appKeys.distinct()
        if (uniqueKeys.isEmpty()) return folders
        val pruned = folders.mapNotNull { folder ->
            val remaining = folder.appKeys.filterNot { it in uniqueKeys }
            if (remaining.isEmpty()) null else folder.copy(appKeys = remaining)
        }
        return pruned + AppFolder(id = id, name = cleanName, appKeys = uniqueKeys)
    }

    fun addToFolder(
        folders: List<AppFolder>,
        folderId: String,
        appKey: String,
    ): List<AppFolder> {
        if (folders.none { it.id == folderId }) return folders
        return folders.mapNotNull { folder ->
            when (folder.id) {
                folderId -> folder.copy(appKeys = (folder.appKeys + appKey).distinct())
                else -> {
                    val remaining = folder.appKeys.filterNot { it == appKey }
                    if (remaining.isEmpty()) null else folder.copy(appKeys = remaining)
                }
            }
        }
    }

    fun removeFromFolder(
        folders: List<AppFolder>,
        folderId: String,
        appKey: String,
    ): List<AppFolder> = folders.mapNotNull { folder ->
        if (folder.id != folderId) {
            folder
        } else {
            val remaining = folder.appKeys.filterNot { it == appKey }
            if (remaining.isEmpty()) null else folder.copy(appKeys = remaining)
        }
    }

    fun renameFolder(
        folders: List<AppFolder>,
        folderId: String,
        newName: String,
    ): List<AppFolder> {
        val cleanName = newName.trim().ifEmpty { return folders }
        return folders.map { folder ->
            if (folder.id == folderId) folder.copy(name = cleanName) else folder
        }
    }

    fun removeMissingAppsFromFolders(
        folders: List<AppFolder>,
        installedKeys: Set<String>,
    ): List<AppFolder> = folders.mapNotNull { folder ->
        val remaining = folder.appKeys.filter { it in installedKeys }.distinct()
        if (remaining.isEmpty()) null else folder.copy(appKeys = remaining)
    }
}
