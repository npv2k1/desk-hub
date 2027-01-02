package app.vdaily.deskhub.ui

import android.appwidget.AppWidgetHostView
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.vdaily.deskhub.AppFolder
import app.vdaily.deskhub.DesktopApp
import app.vdaily.deskhub.DeviceStatus
import app.vdaily.deskhub.GridDensity
import app.vdaily.deskhub.HomeItem
import app.vdaily.deskhub.HomeLayout
import app.vdaily.deskhub.R
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun HomeScreen(
    apps: Map<String, DesktopApp>,
    homeItems: List<HomeItem>,
    pinnedApps: List<DesktopApp>,
    recentApps: List<DesktopApp>,
    badgeCounts: Map<String, Int>,
    notificationTotal: Int,
    status: DeviceStatus,
    gridDensity: GridDensity,
    showDashboard: Boolean,
    movingKey: String?,
    currentPage: Int,
    nowTime: LocalTime,
    today: LocalDate,
    appWidgetView: AppWidgetHostView?,
    onPageChanged: (Int) -> Unit,
    onAppClick: (DesktopApp) -> Unit,
    onAppLongClick: (DesktopApp) -> Unit,
    onCancelMove: () -> Unit,
    onOpenLibrary: (search: Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenClock: () -> Unit,
    onOpenCalendar: () -> Unit,
    onExpandNotifications: () -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onRemoveFromFolder: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var openFolderId by remember { mutableStateOf<String?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
                onLongClick = onOpenSettings,
            ),
    ) {
        val widthDp = maxWidth.value.toInt()
        val heightDp = maxHeight.value.toInt()
        val landscape = widthDp > heightDp
        val compact = heightDp < 600
        val columns = HomeLayout.columns(widthDp, heightDp, gridDensity)
        val rows = HomeLayout.rows(heightDp, landscape, gridDensity)
        val pageSize = (columns * rows).coerceAtLeast(1)
        val pageCount = ((homeItems.size + pageSize - 1) / pageSize).coerceAtLeast(1)
        val clampedPage = currentPage.coerceIn(0, pageCount - 1)
        val horizontalMargin = (widthDp / 18).coerceIn(12, 72).dp
        val iconSize = when {
            gridDensity == GridDensity.DENSE -> if (landscape) 54.dp else 50.dp
            gridDensity == GridDensity.COMFORTABLE -> if (widthDp >= 690) 76.dp else 62.dp
            heightDp < 520 || widthDp < 480 -> 48.dp
            widthDp < 690 -> 58.dp
            landscape -> 66.dp
            else -> 70.dp
        }

        val pagerState = rememberPagerState(initialPage = clampedPage, pageCount = { pageCount })
        LaunchedEffect(pagerState.currentPage) {
            if (pagerState.currentPage != currentPage) onPageChanged(pagerState.currentPage)
        }
        LaunchedEffect(clampedPage, pageCount) {
            if (pagerState.currentPage != clampedPage) {
                pagerState.animateScrollToPage(clampedPage, animationSpec = DeskMotion.spatialSpring())
            }
        }

        var verticalDrag by remember { mutableFloatStateOf(0f) }
        val dragThresholdPx = with(density) { 64.dp.toPx() }
        val topRightThresholdPx = with(density) { (widthDp * 0.7f).dp.toPx() }
        var dragStartedOnRight by remember { mutableStateOf(false) }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            verticalDrag = 0f
                            dragStartedOnRight = offset.x > topRightThresholdPx
                        },
                        onDragCancel = { verticalDrag = 0f },
                        onDragEnd = {
                            if (verticalDrag > dragThresholdPx) {
                                if (dragStartedOnRight) onExpandNotifications()
                                else onOpenLibrary(true)
                            } else if (verticalDrag < -dragThresholdPx) {
                                onOpenLibrary(false)
                            }
                            verticalDrag = 0f
                        },
                        onVerticalDrag = { _, dragAmount ->
                            verticalDrag += dragAmount
                        },
                    )
                }
                .padding(horizontal = horizontalMargin),
        ) {
            Spacer(Modifier.height(if (compact) 6.dp else 14.dp))

            if (movingKey != null) {
                val movingApp = apps[movingKey]
                MoveModeBanner(
                    appName = movingApp?.name.orEmpty(),
                    onCancel = onCancelMove,
                    modifier = Modifier.widthIn(max = 620.dp),
                )
            } else if (showDashboard && heightDp >= 440) {
                HomeDashboard(
                    nowTime = nowTime,
                    today = today,
                    status = status,
                    notificationTotal = notificationTotal,
                    widthDp = widthDp,
                    compact = compact,
                    appWidgetView = appWidgetView,
                    onOpenClock = onOpenClock,
                    onOpenCalendar = onOpenCalendar,
                    onOpenSearch = { onOpenLibrary(true) },
                    onExpandNotifications = onExpandNotifications,
                    modifier = Modifier.widthIn(max = 1280.dp),
                )
            }

            Spacer(Modifier.height(if (compact) 6.dp else 14.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1280.dp)
                    .weight(1f),
            ) { pageIndex ->
                val pageItems = homeItems.drop(pageIndex * pageSize).take(pageSize)
                Column(
                    verticalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    repeat(rows) { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        ) {
                            repeat(columns) { col ->
                                val item = pageItems.getOrNull(row * columns + col)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    when (item) {
                                        is HomeItem.App -> {
                                            val app = apps[item.key]
                                            if (app != null) {
                                                AppTile(
                                                    app = app,
                                                    iconSize = iconSize,
                                                    badgeCount = badgeCounts[app.component.packageName] ?: 0,
                                                    selected = item.key == movingKey,
                                                    tag = "home_tile_${app.component.packageName}",
                                                    onClick = { onAppClick(app) },
                                                    onLongClick = { onAppLongClick(app) },
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }
                                        }
                                        is HomeItem.Folder -> {
                                            val folderApps = item.folder.appKeys.mapNotNull(apps::get)
                                            val folderBadges = folderApps.sumOf { badgeCounts[it.component.packageName] ?: 0 }
                                            FolderTile(
                                                folder = item.folder,
                                                apps = folderApps,
                                                iconSize = iconSize,
                                                badgeCount = folderBadges,
                                                onClick = { openFolderId = item.folder.id },
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                        null -> Spacer(Modifier.size(iconSize))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            PageIndicatorPill(
                pageCount = pageCount,
                currentPage = pagerState.currentPage,
                onClick = {
                    val next = pagerState.currentPage + 1
                    if (next < pageCount) {
                        scope.launch {
                            pagerState.animateScrollToPage(next, animationSpec = DeskMotion.spatialSpring())
                        }
                    } else {
                        onOpenLibrary(false)
                    }
                },
            )

            DockBar(
                pinnedApps = pinnedApps,
                recentApps = recentApps,
                badgeCounts = badgeCounts,
                compact = compact,
                onSearch = { onOpenLibrary(true) },
                onOpenLibrary = { onOpenLibrary(false) },
                onAppClick = onAppClick,
                onAppLongClick = onAppLongClick,
                modifier = Modifier.padding(bottom = if (compact) 8.dp else 14.dp),
            )
        }
    }

    val activeFolder = openFolderId?.let { id ->
        homeItems.filterIsInstance<HomeItem.Folder>().firstOrNull { it.folder.id == id }?.folder
    }
    if (activeFolder != null) {
        FolderDialog(
            folder = activeFolder,
            apps = activeFolder.appKeys.mapNotNull(apps::get),
            badgeCounts = badgeCounts,
            onDismiss = { openFolderId = null },
            onAppClick = { app ->
                openFolderId = null
                onAppClick(app)
            },
            onAppLongClick = { app ->
                openFolderId = null
                onAppLongClick(app)
            },
            onRename = { name -> onRenameFolder(activeFolder.id, name) },
            onRemoveApp = { appKey -> onRemoveFromFolder(activeFolder.id, appKey) },
        )
    }
}

@Composable
private fun MoveModeBanner(
    appName: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
        shape = RoundedCornerShape(28.dp),
        tonalElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(28.dp)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 20.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_move),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Move $appName · Tap another icon",
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onCancel,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("cancel_move_button"),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = "Cancel move",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun PageIndicatorPill(
    pageCount: Int,
    currentPage: Int,
    onClick: () -> Unit,
) {
    val visible = (pageCount + 1).coerceAtMost(7)
    val start = (currentPage - 3).coerceIn(0, (pageCount + 1 - visible).coerceAtLeast(0))
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .semantics(mergeDescendants = true) {
                contentDescription = "Page ${currentPage + 1} of ${pageCount + 1}. Next page"
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(visible) { index ->
                val active = index + start == currentPage
                val dotWidth by animateDpAsState(
                    targetValue = if (active) 22.dp else 7.dp,
                    animationSpec = DeskMotion.fastSpring(),
                    label = "dotWidth",
                )
                Box(
                    modifier = Modifier
                        .size(width = dotWidth, height = 7.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) MaterialTheme.colorScheme.primary
                            else Color.White.copy(alpha = 0.45f),
                        ),
                )
            }
        }
    }
}

@Composable
private fun FolderDialog(
    folder: AppFolder,
    apps: List<DesktopApp>,
    badgeCounts: Map<String, Int>,
    onDismiss: () -> Unit,
    onAppClick: (DesktopApp) -> Unit,
    onAppLongClick: (DesktopApp) -> Unit,
    onRename: (String) -> Unit,
    onRemoveApp: (String) -> Unit,
) {
    var editingName by remember(folder.id) { mutableStateOf(false) }
    var draftName by remember(folder.name) { mutableStateOf(folder.name) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            if (editingName) {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    singleLine = true,
                    label = { Text("Folder name") },
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = folder.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { editingName = true }) {
                        Text("Rename")
                    }
                }
            }
        },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 84.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                items(apps, key = { it.key }) { app ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AppTile(
                            app = app,
                            iconSize = 54.dp,
                            badgeCount = badgeCounts[app.component.packageName] ?: 0,
                            selected = false,
                            tag = "folder_app_${app.component.packageName}",
                            onClick = { onAppClick(app) },
                            onLongClick = { onAppLongClick(app) },
                        )
                        TextButton(onClick = { onRemoveApp(app.key) }) {
                            Text("Remove", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (editingName) {
                TextButton(
                    onClick = {
                        onRename(draftName)
                        editingName = false
                    },
                ) { Text("Save") }
            } else {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        },
        dismissButton = {
            if (editingName) {
                TextButton(onClick = {
                    draftName = folder.name
                    editingName = false
                }) { Text("Cancel") }
            }
        },
    )
}
