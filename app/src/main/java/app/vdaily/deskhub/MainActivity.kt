package app.vdaily.deskhub

import android.app.Activity
import android.app.AlertDialog
import android.app.role.RoleManager
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import android.content.Context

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
    private var showAll = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        launcher = AppLauncher(this)
        store = FavoritesStore(this)
        favorites = store.load()
        buildDesktop()
    }

    override fun onResume() {
        super.onResume()
        apps = AppCatalog(this).load()
        favorites = store.load()
        capability.text = if (launcher.supportsFreeform())
            "Freeform available · OS decides layout" else "Native windows unavailable"
        refresh()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun text(value: String, size: Float, color: Int = ink): TextView =
        TextView(this).apply { text = value; textSize = size; setTextColor(color) }

    private fun round(color: Int, radius: Int = 12) =
        GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }

    private fun action(label: String, callback: () -> Unit): Button =
        Button(this).apply {
            text = label; isAllCaps = false; setTextColor(ink)
            background = round(surface, 12)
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
        addView(action("Settings") { settings() })
    }

    private fun appSurface(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(24), dp(12), dp(24), dp(8))
        heading = text("Applications", 26f).apply { setTypeface(null, Typeface.BOLD) }
        addView(heading)
        search = EditText(context).apply {
            hint = "Search apps…"; setHintTextColor(muted); setTextColor(ink)
            textSize = 16f; isSingleLine = true; background = round(surface)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            contentDescription = "Search installed apps"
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
            emptyView = null
        }
        addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))
    }

    private fun taskbar(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(12), dp(6), dp(12), dp(6)); setBackgroundColor(Color.rgb(14, 24, 35))
        addView(action("Apps") {
            showAll = !showAll
            search.text.clear()
            refreshGrid()
        })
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
                background = round(surface); contentDescription = app.name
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
        val candidates = if (showAll) apps else favorites.mapNotNull { key -> apps.find { it.key == key } }
        val query = search.text.toString()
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
        background = round(surface, 16)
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
        val options = arrayOf("Open normally", "Request floating window", pinLabel, "App info")
        AlertDialog.Builder(this).setTitle(app.name).setItems(options) { _, choice ->
            when (choice) {
                0 -> open(app, false)
                1 -> open(app, true)
                2 -> { favorites = DesktopModel.toggleFavorite(favorites, app.key); store.save(favorites); refresh() }
                3 -> startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(android.net.Uri.parse("package:" + app.component.packageName)))
            }
        }.show()
    }

    private fun settings() {
        AlertDialog.Builder(this).setTitle("Desktop settings")
            .setMessage("Freeform: " + (if (launcher.supportsFreeform()) "advertised by Android" else "not advertised") +
                "\nWindow placement is a request, not a guarantee. This app does not inject input, control other tasks or change ROM settings.")
            .setPositiveButton("Choose Home app") { _, _ -> chooseHome() }
            .setNegativeButton("Close", null).show()
    }

    private fun chooseHome() {
        if (Build.VERSION.SDK_INT >= 29) {
            val manager = getSystemService(RoleManager::class.java)
            if (manager.isRoleAvailable(RoleManager.ROLE_HOME) && !manager.isRoleHeld(RoleManager.ROLE_HOME)) {
                startActivityForResult(manager.createRequestRoleIntent(RoleManager.ROLE_HOME), 1)
                return
            }
        }
        startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
    }
}
