package app.vdaily.deskhub

import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.ImageButton
import android.widget.LinearLayout
import java.time.LocalDate

internal class HomeView(private val host: MainActivity, widthDp: Int, heightDp: Int) {
    private val wide = widthDp > heightDp
    private val columns = HomeLayout.columns(widthDp, heightDp)
    private val rows = HomeLayout.rows(heightDp, wide)
    private val size = when {
        heightDp < 500 || widthDp < 500 -> 48
        widthDp < 690 -> 58
        wide -> 80
        else -> 84
    }
    private val store = host.store
    private val margin = (widthDp / 16).coerceIn(10, 108)
    private val pageSize = columns * rows
    private val appWidth = (widthDp - margin * 2).coerceAtMost(1280)
    private val today = LocalDate.now()

    val view = LinearLayout(host).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        val order = host.homeKeys()
        val pages = ((order.size + pageSize - 1) / pageSize).coerceAtLeast(1)
        host.page = host.page.coerceIn(0, pages - 1)
        host.pages = pages
        val compact = heightDp < 600
        if (host.moving != null) {
            addView(moveBar(), layout(MATCH, host.dp(if (compact) 58 else 105)))
        } else if (heightDp >= 430) {
            val heroHeight = if (compact) 104 else (heightDp / 4).coerceAtMost(272)
            addView(widgets(compact), layout(host.dp(appWidth), host.dp(heroHeight)).apply {
                topMargin = host.dp(if (compact) 0 else if (wide) 18 else 32)
            })
        }
        val grid = host.stack()
        val current = order.drop(host.page * pageSize).take(pageSize)
        repeat(rows) { row ->
            val line = host.stack(true)
            repeat(columns) { col ->
                val key = current.getOrNull(row * columns + col)
                val app = key?.let(host.apps::get)
                val tile = if (app == null) View(host) else host.tile(app, size, key == host.moving,
                    { host.choose(app) }, { host.appMenu(app) })
                line.addView(tile, layout(0, WRAP, 1f))
            }
            grid.addView(line, layout(MATCH, 0, 1f))
        }
        addView(grid, layout(host.dp(appWidth), 0, 1f))
        addView(indicator(pages), layout(WRAP, host.dp(if (heightDp < 380) 26 else 48)))
        val dock = dock(widthDp, compact)
        val scroller = HorizontalScrollView(host).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(dock)
        }
        addView(scroller, layout(WRAP, WRAP).apply { bottomMargin = host.dp(if (compact) 8 else 20) })
        setOnLongClickListener { host.settings(); true }
    }

    private fun widgets(compact: Boolean) = host.stack(true).apply {
        val week = appWidth >= 528 && !compact
        val spacing = if (appWidth > 800) 44 else 10
        val timeSize = when {
            compact -> 50
            appWidth >= 800 -> 90
            appWidth >= 628 -> 76
            else -> 56
        }
        addView(host.clockWidget(timeSize, host::openClock), layout(0, WRAP, 1f).apply {
            marginStart = host.dp(spacing)
        })
        if (week) {
            val max = if (appWidth >= 800) 372 else 302
            addView(host.weekWidget(today, appWidth < 800, host::openCalendar),
                layout(host.dp(max), WRAP).apply { marginEnd = host.dp(spacing) })
        }
    }

    private fun moveBar() = host.stack(true).apply {
        val app = host.moving?.let(host.apps::get)
        addView(host.label("Move " + app?.name + " · Choose another icon", 16f, medium = true))
        addView(host.symbol(R.drawable.ic_close, "Cancel move", host::stopMoving),
            layout(host.dp(48), host.dp(48)))
    }

    private fun indicator(count: Int) = host.stack(true).apply {
        val visible = (count + 1).coerceAtMost(7)
        val start = (host.page - 3).coerceIn(0, count + 1 - visible)
        repeat(visible) { index ->
            val target = index + start
            val active = target == host.page
            val dot = View(host).apply {
                background = host.surface(8, if (active) INK else 0x77ffffff)
            }
            addView(dot, layout(host.dp(if (active) 18 else 7), host.dp(7)).apply {
                marginStart = host.dp(4)
                marginEnd = host.dp(4)
            })
        }
        isFocusable = true
        contentDescription = "Page ${host.page + 1} of ${count + 1}. Next page"
        minimumWidth = host.dp(64)
        background = host.control(24)
        setOnClickListener { host.pageBy(1) }
    }

    private fun dock(widthDp: Int, compact: Boolean) = host.stack(true).apply {
        val keys = store.pins().filter { it in host.apps }
        val recent = HomeLayout.dockHistory(store.history(), keys, host.apps.keys)
        val pitch = ((widthDp - 62) / (keys.size + recent.size + 2)).coerceIn(62, if (compact) 62 else 78)
        val slot = host.dp(pitch)
        val iconSize = (pitch - 14).coerceAtMost(60)
        val pad = host.dp(if (compact) 6 else 11)
        background = host.glass(34)
        elevation = host.dp(8).toFloat()
        setPadding(pad, pad, pad, pad)
        fun divider() = addView(View(host).apply { setBackgroundColor(0x62ffffff) },
            layout(host.dp(1), host.dp(iconSize - 12)).apply {
                marginStart = host.dp(5)
                marginEnd = host.dp(5)
            })
        fun shortcut(key: String, recent: Boolean) {
            val app = host.apps.getValue(key)
            val button = ImageButton(host).apply {
                background = null
                setPadding(0, 0, 0, 0)
                host.icon(app, iconSize, this)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
                contentDescription = if (recent) "Recent · " + app.name else app.name
                foreground = host.control(18)
                setOnClickListener { host.choose(app) }
                setOnLongClickListener { host.appMenu(app); true }
            }
            val span = host.dp(iconSize)
            addView(button, layout(span, span).apply {
                marginStart = (slot - span) / 2
                marginEnd = (slot - span) / 2
            })
        }
        val button = host.dp(iconSize)
        addView(host.symbol(R.drawable.ic_search, "Search apps") { host.library(true) }, layout(button, button))
        keys.forEach { shortcut(it, false) }
        if (recent.isNotEmpty()) {
            divider()
            recent.forEach { shortcut(it, true) }
        }
        divider()
        addView(host.symbol(R.drawable.ic_library, "App Library") { host.library(false) },
            layout(button, button))
    }
}
