package app.vdaily.deskhub

import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.UserHandle
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.view.KeyEvent
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import app.vdaily.deskhub.ui.AppActionSheet
import app.vdaily.deskhub.ui.DeskHubTheme
import app.vdaily.deskhub.ui.DeskMotion
import app.vdaily.deskhub.ui.HomeScreen
import app.vdaily.deskhub.ui.LibraryFilter
import app.vdaily.deskhub.ui.LibraryScreen
import app.vdaily.deskhub.ui.SettingsSheet
import app.vdaily.deskhub.ui.WallpaperCanvas
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private val store by lazy { FavoritesStore(this) }
    private val launcher by lazy { AppLauncher(this) }
    private val catalog by lazy { AppCatalog(this) }
    private val widgetHost by lazy { WidgetHostManager(this) }
    private val executor = Executors.newSingleThreadExecutor()

    private var apps by mutableStateOf<Map<String, DesktopApp>>(emptyMap())
    private var orderKeys by mutableStateOf<List<String>>(emptyList())
    private var pinnedKeys by mutableStateOf<List<String>>(emptyList())
    private var hiddenKeys by mutableStateOf<Set<String>>(emptySet())
    private var historyKeys by mutableStateOf<List<String>>(emptyList())
    private var usageRecentKeys by mutableStateOf<List<String>>(emptyList())
    private var folders by mutableStateOf<List<AppFolder>>(emptyList())

    private var wallpaperMode by mutableStateOf(WallpaperMode.TIDE)
    private var dynamicColor by mutableStateOf(true)
    private var gridDensity by mutableStateOf(GridDensity.BALANCED)
    private var showRecent by mutableStateOf(true)
    private var immersiveMode by mutableStateOf(true)
    private var showDashboard by mutableStateOf(true)

    private var currentPage by mutableIntStateOf(0)
    private var inLibrary by mutableStateOf(false)
    private var focusSearch by mutableStateOf(false)
    private var query by mutableStateOf("")
    private var libraryFilter by mutableStateOf(LibraryFilter.ALL)
    private var movingKey by mutableStateOf<String?>(null)
    private var selectedApp by mutableStateOf<DesktopApp?>(null)
    private var selectedShortcuts by mutableStateOf<List<ShortcutInfo>>(emptyList())
    private var showSettings by mutableStateOf(false)

    private var nowTime by mutableStateOf(LocalTime.now())
    private var today by mutableStateOf(LocalDate.now())
    private var status by mutableStateOf(DeviceStatus())
    private var activeWidgetId by mutableIntStateOf(-1)
    private var appWidgetView by mutableStateOf<AppWidgetHostView?>(null)
    private var pendingWidgetId: Int = -1

    private val pickWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val widgetId = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) ?: pendingWidgetId
        if (result.resultCode == RESULT_OK && widgetId != -1) {
            val info = widgetHost.getProviderInfo(widgetId)
            val configureIntent = info?.let { widgetHost.configureWidgetIntent(widgetId, it) }
            if (configureIntent != null) {
                pendingWidgetId = widgetId
                runCatching { configureWidgetLauncher.launch(configureIntent) }
                    .onFailure { finishWidgetBinding(widgetId) }
            } else {
                finishWidgetBinding(widgetId)
            }
        } else {
            widgetHost.deleteId(widgetId)
            pendingWidgetId = -1
        }
    }

    private val configureWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val widgetId = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) ?: pendingWidgetId
        if (result.resultCode == RESULT_OK && widgetId != -1) {
            finishWidgetBinding(widgetId)
        } else {
            widgetHost.deleteId(widgetId)
            pendingWidgetId = -1
        }
    }

    private val launcherCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = reloadCatalog()
        override fun onPackageAdded(packageName: String, user: UserHandle) = reloadCatalog()
        override fun onPackageChanged(packageName: String, user: UserHandle) = reloadCatalog()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = reloadCatalog()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = reloadCatalog()
    }

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_TIME_TICK,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
                Intent.ACTION_DATE_CHANGED,
                -> {
                    nowTime = LocalTime.now()
                    today = LocalDate.now()
                }
                Intent.ACTION_BATTERY_CHANGED -> {
                    status = SystemStatus.read(this@MainActivity)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        loadPreferences()
        savedInstanceState?.let { state ->
            currentPage = state.getInt("page", 0)
            inLibrary = state.getBoolean("library", false)
            query = state.getString("query").orEmpty()
            libraryFilter = LibraryFilter.fromId(state.getString("filter"))
            movingKey = state.getString("move")
        }
        applyWallpaperWindowFlag()
        if (activeWidgetId != -1) {
            appWidgetView = widgetHost.createView(this, activeWidgetId)
        }

        getSystemService(LauncherApps::class.java)?.registerCallback(launcherCallback)
        reloadCatalog()

        setContent {
            val badgeCounts by NotificationBadgeStore.counts.collectAsState()
            val notificationTotal by NotificationBadgeStore.totalCount.collectAsState()

            val visibleKeys = HomeLayout.visible(orderKeys, apps.keys.toList(), hiddenKeys)
            val homeItems = HomeLayout.homeEntries(visibleKeys, folders)
            val pinnedApps = pinnedKeys.mapNotNull(apps::get)
            val combinedHistory = if (showRecent) (historyKeys + usageRecentKeys).distinct() else emptyList()
            val recentDockKeys = HomeLayout.dockHistory(combinedHistory, pinnedKeys, apps.keys)
            val recentApps = recentDockKeys.mapNotNull(apps::get)

            DeskHubTheme(
                wallpaperMode = wallpaperMode,
                dynamicColor = dynamicColor,
            ) {
                BackHandler(
                    enabled = selectedApp != null || showSettings || movingKey != null || inLibrary || currentPage != 0,
                ) { handleBack() }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics { testTagsAsResourceId = true },
                ) {
                    val blurHome = inLibrary && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (blurHome) Modifier.blur(20.dp) else Modifier),
                    ) {
                        WallpaperCanvas(
                            mode = wallpaperMode,
                            modifier = Modifier.fillMaxSize(),
                        )
                        HomeScreen(
                            apps = apps,
                            homeItems = homeItems,
                            pinnedApps = pinnedApps,
                            recentApps = recentApps,
                            badgeCounts = badgeCounts,
                            notificationTotal = notificationTotal,
                            status = status,
                            gridDensity = gridDensity,
                            showDashboard = showDashboard,
                            movingKey = movingKey,
                            currentPage = currentPage,
                            nowTime = nowTime,
                            today = today,
                            appWidgetView = appWidgetView,
                            onPageChanged = { currentPage = it },
                            onAppClick = ::chooseApp,
                            onAppLongClick = ::openAppMenu,
                            onCancelMove = { movingKey = null },
                            onOpenLibrary = { openSearch -> openLibrary(openSearch) },
                            onOpenSettings = {
                                status = SystemStatus.read(this@MainActivity)
                                showSettings = true
                            },
                            onOpenClock = ::openClock,
                            onOpenCalendar = ::openCalendar,
                            onExpandNotifications = ::expandNotifications,
                            onRenameFolder = ::renameFolder,
                            onRemoveFromFolder = ::removeFromFolder,
                        )
                    }

                    AnimatedVisibility(
                        visible = inLibrary,
                        enter = fadeIn(DeskMotion.effectsSpring()) +
                            slideInVertically(DeskMotion.spatialSpring()) { it / 12 },
                        exit = fadeOut(DeskMotion.effectsSpring()) +
                            slideOutVertically(DeskMotion.spatialSpring()) { it / 12 },
                    ) {
                        LibraryScreen(
                            apps = apps,
                            pinnedKeys = pinnedKeys,
                            recentKeys = combinedHistory,
                            badgeCounts = badgeCounts,
                            query = query,
                            filter = libraryFilter,
                            focusSearch = focusSearch,
                            onQueryChange = { query = it },
                            onFilterChange = { libraryFilter = it },
                            onAppClick = ::chooseApp,
                            onAppLongClick = ::openAppMenu,
                            onOpenSettings = {
                                status = SystemStatus.read(this@MainActivity)
                                showSettings = true
                            },
                            onClose = ::returnHome,
                        )
                    }

                    selectedApp?.let { app ->
                        AppActionSheet(
                            app = app,
                            pinned = app.key in pinnedKeys,
                            hidden = app.key in hiddenKeys,
                            advertisesFreeform = launcher.advertisesFreeform(),
                            shortcuts = selectedShortcuts,
                            folders = folders,
                            onDismiss = {
                                selectedApp = null
                                selectedShortcuts = emptyList()
                            },
                            onTogglePin = { togglePin(app.key) },
                            onMoveOnHome = { startMove(app.key) },
                            onToggleHidden = { toggleHidden(app.key) },
                            onOpenNormal = { launchApp(app, false) },
                            onOpenWindow = { launchApp(app, true) },
                            onAppInfo = { openAppInfo(app) },
                            onUninstall = { launcher.uninstall(app.component.packageName)?.let(::toast) },
                            onLaunchShortcut = { shortcut ->
                                launcher.launchShortcut(shortcut)?.let(::toast)
                            },
                            onCreateFolderWithApp = { name -> createFolder(name, app.key) },
                            onAddToFolder = { folderId -> addToFolder(folderId, app.key) },
                            onRemoveFromFolder = { folderId -> removeFromFolder(folderId, app.key) },
                        )
                    }

                    if (showSettings) {
                        SettingsSheet(
                            wallpaperMode = wallpaperMode,
                            dynamicColor = dynamicColor,
                            gridDensity = gridDensity,
                            showRecent = showRecent,
                            immersive = immersiveMode,
                            showDashboard = showDashboard,
                            hasWidget = activeWidgetId != -1,
                            advertisesFreeform = launcher.advertisesFreeform(),
                            status = status,
                            onDismiss = { showSettings = false },
                            onSelectWallpaper = ::selectWallpaper,
                            onPickSystemWallpaper = ::pickSystemWallpaper,
                            onDynamicColorChange = {
                                dynamicColor = it
                                store.dynamicColor = it
                            },
                            onGridDensityChange = {
                                gridDensity = it
                                store.gridDensity = it
                            },
                            onShowRecentChange = {
                                showRecent = it
                                store.showRecent = it
                                if (!it) {
                                    historyKeys = emptyList()
                                    usageRecentKeys = emptyList()
                                }
                            },
                            onImmersiveChange = {
                                immersiveMode = it
                                store.immersive = it
                                applySystemBars()
                            },
                            onShowDashboardChange = {
                                showDashboard = it
                                store.showDashboard = it
                            },
                            onAddWidget = ::startPickWidget,
                            onRemoveWidget = ::removeWidget,
                            onChooseHome = ::chooseHome,
                            onOpenNotificationAccess = ::openNotificationAccessSettings,
                            onOpenUsageAccess = ::openUsageAccessSettings,
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        widgetHost.startListening()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        ContextCompat.registerReceiver(
            this,
            systemReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onStop() {
        runCatching { unregisterReceiver(systemReceiver) }
        widgetHost.stopListening()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        nowTime = LocalTime.now()
        today = LocalDate.now()
        status = SystemStatus.read(this)
        applySystemBars()
        reloadCatalog()
    }

    override fun onDestroy() {
        runCatching { getSystemService(LauncherApps::class.java)?.unregisterCallback(launcherCallback) }
        executor.shutdownNow()
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("page", currentPage)
        outState.putBoolean("library", inLibrary)
        outState.putString("query", query)
        outState.putString("filter", libraryFilter.id)
        outState.putString("move", movingKey)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            currentPage = 0
            returnHome()
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        when {
            keyCode == KeyEvent.KEYCODE_ESCAPE -> handleBack()
            keyCode == KeyEvent.KEYCODE_F && event.isCtrlPressed -> openLibrary(true)
            !inLibrary && keyCode == KeyEvent.KEYCODE_PAGE_DOWN -> currentPage++
            !inLibrary && keyCode == KeyEvent.KEYCODE_PAGE_UP -> currentPage = (currentPage - 1).coerceAtLeast(0)
            else -> return super.onKeyDown(keyCode, event)
        }
        return true
    }

    private fun loadPreferences() {
        orderKeys = store.order()
        pinnedKeys = store.pins()
        hiddenKeys = store.hidden()
        historyKeys = store.history()
        folders = store.folders()
        wallpaperMode = store.wallpaperMode
        dynamicColor = store.dynamicColor
        gridDensity = store.gridDensity
        showRecent = store.showRecent
        immersiveMode = store.immersive
        showDashboard = store.showDashboard
        activeWidgetId = store.appWidgetId
    }

    private fun reloadCatalog() {
        executor.execute {
            val loadedList = catalog.load()
            val loadedMap = loadedList.associateBy { it.key }
            val byPackage = loadedList.filterNot { it.isWorkProfile }.associateBy { it.component.packageName }
            val usageKeys = if (showRecent) SystemStatus.recentFromUsageStats(this, byPackage) else emptyList()
            runOnUiThread {
                apps = loadedMap
                store.firstRunPins(loadedList)
                pinnedKeys = store.pins()
                orderKeys = store.order()
                hiddenKeys = store.hidden()
                historyKeys = store.history()
                usageRecentKeys = usageKeys
                val cleanedFolders = DesktopModel.removeMissingAppsFromFolders(folders, loadedMap.keys)
                if (cleanedFolders != folders) {
                    folders = cleanedFolders
                    store.folders(cleanedFolders)
                }
                if (movingKey?.let(loadedMap::containsKey) != true) movingKey = null
            }
        }
    }

    private fun applyWallpaperWindowFlag() {
        if (wallpaperMode == WallpaperMode.SYSTEM) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        }
    }

    private fun applySystemBars() {
        if (Build.VERSION.SDK_INT < 30) return
        val controller = window.insetsController ?: return
        controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.setSystemBarsAppearance(
            0,
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
        )
        if (immersiveMode && !inLibrary) {
            controller.hide(WindowInsets.Type.navigationBars())
        } else {
            controller.show(WindowInsets.Type.navigationBars())
        }
    }

    private fun openLibrary(search: Boolean) {
        movingKey = null
        focusSearch = search
        inLibrary = true
        applySystemBars()
    }

    private fun returnHome() {
        query = ""
        libraryFilter = LibraryFilter.ALL
        focusSearch = false
        movingKey = null
        inLibrary = false
        applySystemBars()
    }

    private fun handleBack() {
        when {
            selectedApp != null -> {
                selectedApp = null
                selectedShortcuts = emptyList()
            }
            showSettings -> showSettings = false
            movingKey != null -> movingKey = null
            inLibrary -> returnHome()
            currentPage != 0 -> currentPage = 0
            !intent.hasCategory(Intent.CATEGORY_HOME) -> moveTaskToBack(true)
        }
    }

    private fun chooseApp(app: DesktopApp) {
        val from = movingKey
        if (from == null) {
            launchApp(app, false)
        } else {
            val visible = HomeLayout.visible(orderKeys, apps.keys.toList(), hiddenKeys)
            val updated = HomeLayout.swap(visible, from, app.key)
            orderKeys = updated
            store.order(updated)
            movingKey = null
        }
    }

    private fun openAppMenu(app: DesktopApp) {
        selectedShortcuts = emptyList()
        selectedApp = app
        executor.execute {
            val shortcuts = catalog.loadShortcuts(app)
            runOnUiThread {
                if (selectedApp?.key == app.key) {
                    selectedShortcuts = shortcuts
                }
            }
        }
    }

    private fun launchApp(app: DesktopApp, window: Boolean) {
        launcher.launch(app, window) {
            store.opened(app.key)
            historyKeys = store.history()
        }?.let(::toast)
    }

    private fun togglePin(key: String) {
        val updated = DesktopModel.toggleFavorite(pinnedKeys, key)
        pinnedKeys = updated
        store.pins(updated)
    }

    private fun startMove(key: String) {
        returnHome()
        movingKey = key
    }

    private fun toggleHidden(key: String) {
        val shouldHide = key !in hiddenKeys
        store.hide(key, shouldHide)
        hiddenKeys = store.hidden()
    }

    private fun createFolder(name: String, appKey: String) {
        val updated = DesktopModel.createFolder(folders, UUID.randomUUID().toString(), name, listOf(appKey))
        folders = updated
        store.folders(updated)
    }

    private fun addToFolder(folderId: String, appKey: String) {
        val updated = DesktopModel.addToFolder(folders, folderId, appKey)
        folders = updated
        store.folders(updated)
    }

    private fun removeFromFolder(folderId: String, appKey: String) {
        val updated = DesktopModel.removeFromFolder(folders, folderId, appKey)
        folders = updated
        store.folders(updated)
    }

    private fun renameFolder(folderId: String, newName: String) {
        val updated = DesktopModel.renameFolder(folders, folderId, newName)
        folders = updated
        store.folders(updated)
    }

    private fun selectWallpaper(mode: WallpaperMode) {
        wallpaperMode = mode
        store.wallpaperMode = mode
        applyWallpaperWindowFlag()
        returnHome()
    }

    private fun pickSystemWallpaper() {
        openSystem(Intent(Intent.ACTION_SET_WALLPAPER), "Wallpaper picker is unavailable")
    }

    private fun startPickWidget() {
        runCatching {
            pendingWidgetId = widgetHost.allocateId()
            pickWidgetLauncher.launch(widgetHost.pickWidgetIntent(pendingWidgetId))
        }.onFailure {
            toast("Widget picker is unavailable")
        }
    }

    private fun finishWidgetBinding(widgetId: Int) {
        if (activeWidgetId != -1 && activeWidgetId != widgetId) {
            widgetHost.deleteId(activeWidgetId)
        }
        activeWidgetId = widgetId
        store.appWidgetId = widgetId
        appWidgetView = widgetHost.createView(this, widgetId)
        pendingWidgetId = -1
    }

    private fun removeWidget() {
        if (activeWidgetId != -1) {
            widgetHost.deleteId(activeWidgetId)
            activeWidgetId = -1
            store.appWidgetId = -1
            appWidgetView = null
        }
    }

    private fun expandNotifications() {
        if (!launcher.expandNotificationShade()) {
            toast("Swipe from the top edge to view notifications")
        }
    }

    private fun openClock() = openSystem(Intent(AlarmClock.ACTION_SHOW_ALARMS), "Clock is unavailable")

    private fun openCalendar() {
        val time = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
            .appendPath(System.currentTimeMillis().toString()).build()
        openSystem(Intent(Intent.ACTION_VIEW, time), "Calendar is unavailable")
    }

    private fun chooseHome() = openSystem(
        Intent(Settings.ACTION_HOME_SETTINGS),
        "Open Settings → Apps → Default apps to change Home",
    )

    private fun openNotificationAccessSettings() = openSystem(
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
        "Notification access settings are unavailable",
    )

    private fun openUsageAccessSettings() = openSystem(
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS),
        "Usage access settings are unavailable",
    )

    private fun openAppInfo(app: DesktopApp) = openSystem(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", app.component.packageName, null),
        ),
        "App info is unavailable",
    )

    private fun openSystem(intent: Intent, failure: String) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            toast(failure)
        } catch (_: SecurityException) {
            toast(failure)
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
