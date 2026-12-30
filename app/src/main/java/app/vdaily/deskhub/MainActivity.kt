package app.vdaily.deskhub

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.*

class MainActivity : Activity() {
    private val ink = Color.rgb(231, 238, 246)
    private val muted = Color.rgb(155, 172, 188)
    private val surface = Color.rgb(26, 39, 54)
    private val accent = Color.rgb(119, 214, 199)
    private lateinit var launcher: AppLauncher
    private lateinit var store: FavoritesStore
    private lateinit var grid: GridView
    private lateinit var dock: LinearLayout
    private lateinit var search: EditText
    private lateinit var heading: TextView
    private lateinit var capability: TextView
    private var apps = emptyList<DesktopApp>()
    private var favorites = emptyList<String>()
    private lateinit var switchView: Button
    private lateinit var empty: TextView
    private var showAll = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        launcher = AppLauncher(this)
        store = FavoritesStore(this)
        showAll = savedInstanceState?.getBoolean("all", true) ?: true
        buildDesktop()
        search.setText(savedInstanceState?.getString("query").orEmpty())
        search.setSelection(search.length())
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("all", showAll)
        outState.putString("query", search.text.toString())
    }

    override fun onResume() {
        super.onResume()
        apps = AppCatalog(this).load()
        favorites = store.load()
        capability.text = if (launcher.advertisesFreeform())
            "Freeform advertised · Android decides placement" else "Freeform not advertised · Opens normally"
        refresh()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun text(value: String, size: Float, color: Int = ink): TextView =
        TextView(this).apply { text = value; textSize = size; setTextColor(color) }

    private fun round(color: Int, radius: Int = 12) =
        GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }

    private fun interactive(radius: Int = 12) = StateListDrawable().apply {
        for (state in listOf(android.R.attr.state_pressed, android.R.attr.state_selected, android.R.attr.state_focused)) {
            addState(intArrayOf(state), round(Color.rgb(35, 80, 84), radius).apply { setStroke(dp(2), accent) })
        }
        addState(intArrayOf(), round(surface, radius))
    }

    private fun action(label: String, callback: () -> Unit): Button =
        Button(this).apply {
            text = label; isAllCaps = false; setTextColor(ink)
            background = interactive()
            minimumHeight = dp(48); minHeight = dp(48)
            setPadding(dp(16), 0, dp(16), 0)
            setOnClickListener { callback() }
        }

    private fun buildDesktop() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(11, 20, 33), Color.rgb(24, 54, 62), Color.rgb(16, 23, 39)))
            isFocusableInTouchMode = true
            setOnApplyWindowInsetsListener { view, insets ->
                @Suppress("DEPRECATION")
                view.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
                insets
            }
        }
        setContentView(root)
        root.addView(header())
        root.addView(appSurface(), LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(taskbar())
        root.requestFocus()
        root.requestApplyInsets()
    }

    private fun header(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(24), dp(12), dp(24), dp(8))
        val labels = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(text("DESK / HUB", 23f, accent).apply { setTypeface(null, Typeface.BOLD) })
            capability = text("", 12f, muted); addView(capability)
        }
        addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        addView(action("Desk settings") { settings() })
    }

    private fun appSurface(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(24), dp(12), dp(24), dp(8))
        heading = text("Applications", 26f).apply { setTypeface(null, Typeface.BOLD) }
        addView(heading)
        search = EditText(context).apply {
            hint = "Search apps…"; setHintTextColor(muted); setTextColor(ink)
            textSize = 16f; isSingleLine = true; background = interactive()
            setPadding(dp(16), dp(12), dp(16), dp(12))
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setOnEditorActionListener { _, action, event ->
                val submit = action == EditorInfo.IME_ACTION_SEARCH ||
                    (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
                if (submit && grid.count == 1) open(grid.getItemAtPosition(0) as DesktopApp, false)
                submit
            }
        }
        addView(search, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(12); bottomMargin = dp(12) })
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { refreshGrid() }
            override fun afterTextChanged(s: Editable?) {}
        })
        grid = GridView(context).apply {
            numColumns = GridView.AUTO_FIT; columnWidth = dp(112)
            horizontalSpacing = dp(10); verticalSpacing = dp(10)
            stretchMode = GridView.STRETCH_COLUMN_WIDTH
            gravity = Gravity.CENTER
            setOnKeyListener { _, key, event ->
                if (event.action == KeyEvent.ACTION_DOWN && selectedItem != null &&
                    (key == KeyEvent.KEYCODE_MENU || (event.isShiftPressed && key == KeyEvent.KEYCODE_F10))) {
                    appMenu(selectedItem as DesktopApp)
                    true
                } else false
            }
        }
        addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))
        empty = text("", 16f, muted).apply {
            gravity = Gravity.CENTER
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        addView(empty, LinearLayout.LayoutParams(-1, 0, 1f))
        grid.emptyView = empty
    }

    private fun taskbar(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(12), dp(6), dp(12), dp(6)); setBackgroundColor(Color.rgb(14, 24, 35))
        switchView = action("Favorites") {
            showAll = !showAll
            search.text.clear()
            refreshGrid()
        }
        addView(switchView)
        val scroll = HorizontalScrollView(context).apply { isHorizontalScrollBarEnabled = false }
        dock = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        scroll.addView(dock)
        addView(scroll, LinearLayout.LayoutParams(0, dp(60), 1f).apply { marginStart = dp(8); marginEnd = dp(8) })
        addView(TextClock(context).apply {
            format12Hour = "h:mm a"; format24Hour = "HH:mm"
            textSize = 14f; setTextColor(ink)
        })
    }

    private fun refresh() {
        refreshGrid()
        dock.removeAllViews()
        favorites.mapNotNull { key -> apps.find { it.key == key } }.forEach { app ->
            val shortcut = ImageButton(this).apply {
                setImageDrawable(app.icon); scaleType = ImageView.ScaleType.FIT_CENTER
                background = interactive(); contentDescription = app.name
                setPadding(dp(10), dp(10), dp(10), dp(10))
                setOnClickListener { open(app, false) }
                setOnLongClickListener { appMenu(app); true }
            }
            dock.addView(shortcut, LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginEnd = dp(6) })
        }
        if (dock.childCount == 0) dock.addView(text("Long-press an app to pin", 12f, muted))
    }

    private fun refreshGrid() {
        if (!::grid.isInitialized) return
        heading.text = if (showAll) "Applications" else "Favorites"
        switchView.text = if (showAll) "Favorites" else "All apps"
        val candidates = if (showAll) apps else favorites.mapNotNull { key -> apps.find { it.key == key } }
        val query = search.text.toString()
        empty.text = if (!showAll && candidates.isEmpty()) "Long-press an app in All apps to pin it here"
            else "No matching apps"
        val filtered = candidates.filter { DesktopModel.matches(it.name, it.component.packageName, query) }
        grid.adapter = object : BaseAdapter() {
            override fun getCount() = filtered.size
            override fun getItem(position: Int) = filtered[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
                appTile(getItem(position))
        }
        grid.setOnItemClickListener { _, _, p, _ -> open(filtered[p], false) }
        grid.setOnItemLongClickListener { _, _, p, _ -> appMenu(filtered[p]); true }
    }

    private fun appTile(app: DesktopApp): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
        setPadding(dp(8), dp(12), dp(8), dp(12))
        background = interactive(16)
        addView(ImageView(context).apply {
            setImageDrawable(app.icon); scaleType = ImageView.ScaleType.FIT_CENTER
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        addView(text(app.name, 13f).apply {
            gravity = Gravity.CENTER; maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(-1, dp(44)))
        layoutParams = AbsListView.LayoutParams(-1, dp(116))
        contentDescription = app.name
    }

    private fun open(app: DesktopApp, window: Boolean) {
        launcher.launch(app, window)?.let { Toast.makeText(this, it, Toast.LENGTH_LONG).show() }
    }

    private fun appMenu(app: DesktopApp) {
        val pinLabel = if (app.key in favorites) "Unpin from dock" else "Pin to dock"
        val request = if (launcher.advertisesFreeform()) "Request floating window"
            else "Floating unavailable · Open normally"
        val options = arrayOf("Open normally", request, pinLabel, "App info")
        AlertDialog.Builder(this).setTitle(app.name).setItems(options) { _, choice ->
            when (choice) {
                0 -> open(app, false)
                1 -> open(app, true)
                2 -> { favorites = DesktopModel.toggleFavorite(favorites, app.key); store.save(favorites); refresh() }
                3 -> openSettings(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(android.net.Uri.parse("package:" + app.component.packageName)))
            }
        }.show()
    }

    private fun settings() {
        val status = if (launcher.advertisesFreeform()) "Android advertises Freeform."
            else "Android does not advertise Freeform. Apps open normally."
        AlertDialog.Builder(this).setTitle("Desktop settings")
            .setMessage("$status Android decides actual window placement.\n\n" +
                "The dock appears only on this Home screen. Choose Desk Hub as Home below, " +
                "or return here and choose your previous launcher to switch back.")
            .setPositiveButton("Choose Home app") { _, _ ->
                openSettings(Intent(Settings.ACTION_HOME_SETTINGS))
            }
            .setNegativeButton("Close", null).show()
    }

    private fun openSettings(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            settingsUnavailable(intent)
        } catch (_: SecurityException) {
            settingsUnavailable(intent)
        }
    }

    private fun settingsUnavailable(intent: Intent) {
        val message = if (intent.action == Settings.ACTION_HOME_SETTINGS)
            "Open Settings → Apps → Default apps to change Home" else "App info is unavailable"
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
