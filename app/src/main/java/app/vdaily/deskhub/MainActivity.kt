package app.vdaily.deskhub

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.view.*
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.Toast
import java.time.LocalDate
import kotlin.math.abs

class MainActivity : Activity() {
    internal val store by lazy { FavoritesStore(this) }
    internal val launcher by lazy { AppLauncher(this) }
    internal var apps = emptyMap<String, DesktopApp>()
        private set
    internal var page = 0
    internal var pages = 1
    internal var moving: String? = null
    internal var query = ""
    internal var onlyPins = false
    private var inLibrary = false
    private var today = LocalDate.now()
    private lateinit var root: FrameLayout
    private lateinit var content: FrameLayout
    private var startX = 0f
    private var startY = 0f
    private var trackGesture = false
    private var dragging = false
    private val slop by lazy { ViewConfiguration.get(this).scaledTouchSlop }

    private val rollover = object : Runnable {
        override fun run() {
            if (today != LocalDate.now()) {
                today = LocalDate.now()
                if (!inLibrary) render()
            }
            content.postDelayed(this, 60_000 - System.currentTimeMillis() % 60_000)
        }
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        page = state?.getInt("page") ?: 0
        inLibrary = state?.getBoolean("library") == true
        query = state?.getString("query").orEmpty()
        onlyPins = state?.getBoolean("pins") == true
        moving = state?.getString("move")
        root = FrameLayout(this)
        content = FrameLayout(this)
        root.addView(Wallpaper(this, store.sunset))
        root.addView(content)
        configureInsets()
        content.addOnLayoutChangeListener { _, l, t, r, b, ol, ot, or, ob ->
            if (r - l != or - ol || b - t != ob - ot) {
                content.post { if (!inLibrary || content.childCount == 0) render() }
            }
        }
        setContentView(root)
        if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, ::back)
        }
    }

    override fun onResume() {
        super.onResume()
        apps = AppCatalog(this).load().associateBy { it.key }
        store.firstRunPins(apps.values.toList())
        if (moving?.let(apps::containsKey) != true) moving = null
        systemBars()
        render()
        rollover.run()
    }

    override fun onPause() {
        content.removeCallbacks(rollover)
        super.onPause()
    }

    override fun onSaveInstanceState(state: Bundle) {
        super.onSaveInstanceState(state)
        state.putInt("page", page)
        state.putBoolean("library", inLibrary)
        state.putBoolean("pins", onlyPins)
        state.putString("query", query)
        state.putString("move", moving)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            page = 0
            home()
        }
    }

    private fun configureInsets() {
        if (Build.VERSION.SDK_INT < 30) return
        // Apps targeting Android 15 are already laid out edge to edge on API 35+.
        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT < 35) window.setDecorFitsSystemWindows(false)
        root.setOnApplyWindowInsetsListener { _, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            val keyboard = insets.getInsets(WindowInsets.Type.ime()).bottom
            // Inset the controls while letting the wallpaper extend under the status bar.
            val bottom = maxOf(bars.bottom, keyboard)
            val lp = content.layoutParams as FrameLayout.LayoutParams
            if (lp.leftMargin != bars.left || lp.topMargin != bars.top ||
                lp.rightMargin != bars.right || lp.bottomMargin != bottom) {
                lp.setMargins(bars.left, bars.top, bars.right, bottom)
                content.layoutParams = lp
            }
            insets
        }
    }

    internal fun systemBars() {
        if (Build.VERSION.SDK_INT < 30) return
        val bars = window.insetsController ?: return
        bars.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (store.immersive && !inLibrary) bars.hide(WindowInsets.Type.navigationBars())
        else bars.show(WindowInsets.Type.navigationBars())
    }

    internal fun changeWallpaper(sunset: Boolean) {
        store.sunset = sunset
        root.removeViewAt(0)
        root.addView(Wallpaper(this, sunset), 0)
        root.getChildAt(0).apply {
            alpha = 0.3f
            animate().alpha(1f).setDuration(210).start()
        }
    }

    internal fun homeKeys() = HomeLayout.visible(store.order(), apps.keys.toList(), store.hidden())

    internal fun render(direction: Int = 0, focus: Boolean = false) {
        if (content.width == 0 || content.height == 0) return
        val density = resources.displayMetrics.density
        val width = (content.width / density).toInt()
        val height = (content.height / density).toInt()
        val screen = if (inLibrary) LibraryView(this, width, focus).view
            else HomeView(this, width, height).view
        content.removeAllViews()
        content.addView(screen, MATCH, MATCH)
        if (direction != 0) {
            screen.alpha = 0.3f
            screen.translationX = dp(34) * direction.toFloat()
            screen.animate().alpha(1f).translationX(0f).setDuration(180).start()
        }
    }

    internal fun library(search: Boolean) {
        moving = null
        inLibrary = true
        systemBars()
        render(1, search)
    }

    internal fun home() {
        getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(content.windowToken, 0)
        query = ""
        onlyPins = false
        moving = null
        inLibrary = false
        systemBars()
        render(-1)
    }

    internal fun pageBy(delta: Int) {
        when {
            inLibrary && delta < 0 -> home()
            inLibrary -> return
            page + delta >= pages && moving == null -> library(false)
            page + delta in 0 until pages -> {
                page += delta
                render(delta)
            }
        }
    }

    internal fun choose(app: DesktopApp) {
        val from = moving
        if (from == null) launch(app, false)
        else {
            store.order(HomeLayout.swap(homeKeys(), from, app.key))
            stopMoving()
        }
    }

    internal fun stopMoving() {
        moving = null
        render()
    }

    internal fun launch(app: DesktopApp, window: Boolean) {
        launcher.launch(app, window) { store.opened(app.key) }?.let { toast(it) }
    }

    internal fun settings() = Menus(this).settings()
    internal fun appMenu(app: DesktopApp) = Menus(this).actions(app)

    internal fun openClock() = openSystem(Intent(AlarmClock.ACTION_SHOW_ALARMS), "Clock is unavailable")

    internal fun openCalendar() {
        val time = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
            .appendPath(System.currentTimeMillis().toString()).build()
        openSystem(Intent(Intent.ACTION_VIEW, time), "Calendar is unavailable")
    }

    internal fun chooseHome() = openSystem(Intent(Settings.ACTION_HOME_SETTINGS),
        "Open Settings → Apps → Default apps to change Home")

    internal fun info(app: DesktopApp) = openSystem(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", app.component.packageName, null)), "App info is unavailable")

    private fun openSystem(intent: Intent, failure: String) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            toast(failure)
        } catch (_: SecurityException) {
            toast(failure)
        }
    }

    private fun toast(value: String) = Toast.makeText(this, value, Toast.LENGTH_LONG).show()

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        if (action == MotionEvent.ACTION_DOWN) {
            startX = event.x
            startY = event.y
            dragging = false
            // Leave horizontal dock scrolling to its own scroll view.
            trackGesture = inLibrary || startY < content.bottom - dp(110)
        }
        if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_POINTER_DOWN) {
            trackGesture = false
        }
        if (!trackGesture || (action != MotionEvent.ACTION_MOVE && action != MotionEvent.ACTION_UP)) {
            return super.dispatchTouchEvent(event)
        }
        val dx = event.x - startX
        val dy = event.y - startY
        val horizontal = abs(dx) > slop && abs(dx) > abs(dy) * 1.5
        val downward = !inLibrary && dy > slop && dy > abs(dx) * 1.5
        if (!dragging && (horizontal || downward)) {
            // Cancel the original target as soon as a pan begins, before its
            // long-press timeout. Slow swipes must work on busy tablets too.
            val cancel = MotionEvent.obtain(event)
            cancel.action = MotionEvent.ACTION_CANCEL
            super.dispatchTouchEvent(cancel)
            cancel.recycle()
            dragging = true
        }
        if (!dragging) return super.dispatchTouchEvent(event)
        if (action == MotionEvent.ACTION_UP) {
            trackGesture = false
            if (downward && dy > dp(80)) library(true)
            else if (horizontal && abs(dx) > dp(76)) pageBy(if (dx < 0) 1 else -1)
        }
        return true
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        when {
            keyCode == KeyEvent.KEYCODE_ESCAPE -> back()
            !inLibrary && keyCode == KeyEvent.KEYCODE_PAGE_DOWN -> pageBy(1)
            !inLibrary && keyCode == KeyEvent.KEYCODE_PAGE_UP -> pageBy(-1)
            keyCode == KeyEvent.KEYCODE_F && event.isCtrlPressed -> library(true)
            else -> return super.onKeyDown(keyCode, event)
        }
        return true
    }

    private fun back() {
        when {
            moving != null -> stopMoving()
            inLibrary -> home()
            page != 0 -> { page = 0; render(-1) }
            !intent.hasCategory(Intent.CATEGORY_HOME) -> moveTaskToBack(true)
        }
    }

    @Deprecated("Compatibility for Android 8 to 12")
    override fun onBackPressed() = back()
}
