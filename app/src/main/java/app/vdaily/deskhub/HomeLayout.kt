package app.vdaily.deskhub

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
}
