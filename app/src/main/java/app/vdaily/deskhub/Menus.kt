package app.vdaily.deskhub

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.Window
import android.widget.*

/** Short-lived native dialogs keep actions reachable on touch, keyboard and narrow windows. */
internal class Menus(private val host: MainActivity) {
    private val dialog = Dialog(host)
    private val store = host.store
    private val panel = host.stack().apply {
        val p = host.dp(14)
        setPadding(p, p, p, p)
    }

    private fun show(width: Int) {
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(ScrollView(host).apply {
            background = host.surface(32, 0xf3293053.toInt(), 0xf31c1e39.toInt(), 0x50ffffff)
            addView(panel)
        })
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(0.28f)
            setLayout(host.dp(width).coerceAtMost(host.resources.displayMetrics.widthPixels - host.dp(32)), WRAP)
        }
        dialog.show()
    }

    private fun action(icon: Int, name: String, perform: () -> Unit) {
        val row = host.stack(true).apply {
            background = host.control(16, host.surface(16, 0x12ffffff))
            isFocusable = true
            addView(ImageView(context).apply { setImageResource(icon) },
                layout(host.dp(22), host.dp(22)).apply { marginStart = host.dp(16) })
            addView(host.label(name, 15f, medium = true).apply { gravity = Gravity.START },
                layout(0, WRAP, 1f).apply { marginStart = host.dp(14); marginEnd = host.dp(10) })
            setOnClickListener { dialog.dismiss(); perform() }
        }
        panel.addView(row, layout(MATCH, host.dp(52)).apply { topMargin = host.dp(5) })
    }

    private fun title(text: String, app: DesktopApp? = null) {
        val row = host.stack(true)
        if (app != null) {
            row.addView(ImageView(host).apply { host.icon(app, 42, this) },
                layout(host.dp(42), host.dp(42)).apply { marginStart = host.dp(8) })
        }
        row.addView(host.label(text, 21f, medium = true).apply {
            gravity = Gravity.START
            maxLines = 2
        }, layout(0, WRAP, 1f).apply { marginStart = host.dp(12) })
        row.addView(host.symbol(R.drawable.ic_close, "Close menu") { dialog.dismiss() },
            layout(host.dp(48), host.dp(48)))
        panel.addView(row, layout(MATCH, WRAP).apply { bottomMargin = host.dp(10) })
    }

    fun actions(app: DesktopApp) {
        title(app.name, app)
        val key = app.key
        val pinned = key in store.pins()
        val hidden = key in store.hidden()
        action(R.drawable.ic_pin, if (pinned) "Unpin from dock" else "Pin to dock") {
            store.pins(DesktopModel.toggleFavorite(store.pins(), key))
            host.render()
        }
        if (!hidden) action(R.drawable.ic_move, "Move on Home") {
            host.home()
            host.moving = key
            host.render()
        }
        action(if (hidden) R.drawable.ic_plus else R.drawable.ic_minus,
            if (hidden) "Add to Home" else "Remove from Home") {
            store.hide(key, !hidden)
            host.render()
        }
        action(R.drawable.ic_open, "Open normally") { host.launch(app, false) }
        val option = if (host.launcher.advertisesFreeform()) "Request floating window"
            else "Floating unavailable · Open normally"
        action(R.drawable.ic_window, option) { host.launch(app, true) }
        action(R.drawable.ic_info, "App info") { host.info(app) }
        show(362)
    }

    private fun toggle(name: String, initial: Boolean, changed: (Boolean) -> Unit) {
        val button = Switch(host).apply {
            text = name
            textSize = 15f
            setTextColor(INK)
            isChecked = initial
            setPadding(host.dp(12), 0, host.dp(12), 0)
            setOnCheckedChangeListener { _, value -> changed(value) }
        }
        panel.addView(button, layout(MATCH, host.dp(52)))
    }

    private fun scene(name: String, sunset: Boolean) = host.stack().apply {
        val preview = Wallpaper(host, sunset).apply {
            background = host.surface(16, INK)
            clipToOutline = true
        }
        addView(preview, layout(MATCH, host.dp(90)))
        val active = store.sunset == sunset
        addView(host.label(name, 14f, if (active) ACCENT else INK, true),
            layout(MATCH, host.dp(34)))
        val p = host.dp(4)
        setPadding(p, p, p, 0)
        isSelected = active
        background = host.control(20, if (active) host.surface(20, 0x20ffffff, 0x10ffffff, ACCENT) else null)
        isFocusable = true
        setOnClickListener {
            dialog.dismiss()
            host.changeWallpaper(sunset)
            host.home()
        }
    }

    fun settings() {
        title("Desk settings")
        panel.addView(host.stack(true).apply {
            addView(scene("Tide", false), layout(0, WRAP, 1f).apply { marginEnd = host.dp(5) })
            addView(scene("Afterglow", true), layout(0, WRAP, 1f).apply { marginStart = host.dp(5) })
        }, layout(MATCH, WRAP))
        toggle("Recent apps in dock", store.showRecent) {
            store.showRecent = it
            host.render()
        }
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            toggle("Hide navigation bar on Home", store.immersive) {
                store.immersive = it
                host.systemBars()
            }
        }
        action(R.drawable.ic_home, "Choose Home app", host::chooseHome)
        val status = if (host.launcher.advertisesFreeform())
            "Freeform advertised. Android decides where a requested window opens."
        else "Freeform not advertised. Apps open normally."
        panel.addView(host.label("The dock is on Home only. Recent apps come from Desk Hub launches. " +
            "Choose your previous launcher above to switch back.\n\n$status", 14f, MUTED).apply {
            gravity = Gravity.START
            setLineSpacing(0f, 1.12f)
            setPadding(host.dp(12), host.dp(16), host.dp(12), host.dp(8))
        }, layout(MATCH, WRAP))
        show(416)
    }
}
