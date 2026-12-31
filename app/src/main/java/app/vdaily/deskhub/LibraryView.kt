package app.vdaily.deskhub

import android.graphics.Typeface
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.*

internal class LibraryView(private val host: MainActivity, widthDp: Int, focus: Boolean) {
    private val field = EditText(host)
    private val clear = host.symbol(R.drawable.ic_close, "Clear search") { field.text.clear() }
    private val grid = GridView(host)
    private val empty = host.label("", 17f, MUTED)
    private val all = host.label("All apps", medium = true)
    private val pinned = host.label("Favorites", medium = true)
    private var results = emptyList<DesktopApp>()

    val view = LinearLayout(host).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        isFocusableInTouchMode = true
        val pad = host.dp((widthDp / 16).coerceIn(16, 120))
        setPadding(pad, host.dp(if (widthDp < 520) 8 else 30), pad, host.dp(12))
        setBackgroundColor(0xc510142f.toInt())
        val header = host.stack(true)
        header.addView(host.label("App Library", if (widthDp < 520) 24f else 32f, medium = true).apply {
            gravity = Gravity.START
        }, layout(0, WRAP, 1f))
        val button = host.dp(48)
        header.addView(host.symbol(R.drawable.ic_settings, "Desk settings", host::settings), layout(button, button))
        header.addView(host.symbol(R.drawable.ic_close, "Close library", host::home), layout(button, button))
        addView(header, layout(MATCH, WRAP))
        addView(search(), layout(MATCH, host.dp(54)).apply { topMargin = host.dp(16) })
        val filters = host.stack(true).apply { gravity = Gravity.START or Gravity.CENTER_VERTICAL }
        for (item in listOf(all, pinned)) {
            item.isFocusable = true
            item.setOnClickListener {
                host.onlyPins = item === pinned
                refresh()
            }
            filters.addView(item, layout(host.dp(112), button).apply { marginEnd = host.dp(8) })
        }
        addView(filters, layout(MATCH, WRAP).apply {
            topMargin = host.dp(14)
            bottomMargin = host.dp(12)
        })
        grid.numColumns = GridView.AUTO_FIT
        grid.columnWidth = host.dp(if (widthDp > 690) 166 else 96)
        grid.verticalSpacing = host.dp(12)
        grid.stretchMode = GridView.STRETCH_COLUMN_WIDTH
        addView(grid, layout(MATCH, 0, 1f))
        empty.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        addView(empty, layout(MATCH, 0, 1f))
        grid.emptyView = empty
        refresh()
        requestFocus()
        if (focus) field.post {
            field.requestFocus()
            context.getSystemService(InputMethodManager::class.java)?.showSoftInput(field, 0)
        }
    }

    private fun search() = host.stack(true).apply {
        background = host.control(24, host.surface(24, 0x24ffffff, 0x18ffffff, 0x4cffffff))
        addView(ImageView(context).apply { setImageResource(R.drawable.ic_search) },
            layout(host.dp(24), host.dp(24)).apply { marginStart = host.dp(18) })
        field.apply {
            hint = "Search apps or packages"
            setHintTextColor(MUTED)
            setTextColor(INK)
            typeface = Typeface.DEFAULT
            textSize = 17f
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            isSingleLine = true
            background = null
            setPadding(host.dp(12), 0, 0, 0)
            setText(host.query)
            setSelection(length())
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    host.query = s.toString()
                    refresh()
                }
                override fun afterTextChanged(s: Editable?) {}
            })
            setOnEditorActionListener { _, action, event ->
                val submit = action == EditorInfo.IME_ACTION_SEARCH ||
                    (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
                if (submit && results.size == 1) host.choose(results.single())
                submit
            }
        }
        addView(field, layout(0, MATCH, 1f))
        addView(clear,
            layout(host.dp(48), host.dp(48)))
    }

    private fun refresh() {
        clear.visibility = if (host.query.isEmpty()) View.GONE else View.VISIBLE
        for (item in listOf(all, pinned)) {
            val selected = (item === pinned) == host.onlyPins
            item.isSelected = selected
            item.setTextColor(if (selected) 0xff162447.toInt() else INK)
            item.background = host.control(24, host.surface(24, if (selected) ACCENT else 0x19ffffff))
        }
        val candidates = if (host.onlyPins) host.store.pins().mapNotNull(host.apps::get) else host.apps.values
        results = candidates.filter { DesktopModel.matches(it.name, it.component.packageName, host.query) }
        empty.text = if (host.onlyPins && candidates.isEmpty()) "Long-press an app to pin it to the dock"
            else "No matching apps"
        grid.adapter = object : BaseAdapter() {
            override fun getCount() = results.size
            override fun getItem(position: Int) = results[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val app = results[position]
                return host.tile(app, 60, false, { host.choose(app) }, { host.appMenu(app) }).apply {
                    layoutParams = AbsListView.LayoutParams(MATCH, host.dp(110))
                }
            }
        }
    }
}
