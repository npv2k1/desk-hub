package app.vdaily.deskhub

data class Bounds(val left: Int, val top: Int, val right: Int, val bottom: Int)

enum class LaunchPlan { NORMAL, FALLBACK, REQUEST_BOUNDS }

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
}
