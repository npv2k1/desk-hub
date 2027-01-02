package app.vdaily.deskhub.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import app.vdaily.deskhub.DesktopApp
import app.vdaily.deskhub.DesktopModel
import app.vdaily.deskhub.R

enum class LibraryFilter(val id: String, val label: String) {
    ALL("all", "All apps"),
    FAVORITES("favorites", "Favorites"),
    RECENT("recent", "Recent"),
    WORK("work", "Work");

    companion object {
        fun fromId(id: String?): LibraryFilter = entries.firstOrNull { it.id == id } ?: ALL
    }
}

@Composable
fun LibraryScreen(
    apps: Map<String, DesktopApp>,
    pinnedKeys: List<String>,
    recentKeys: List<String>,
    badgeCounts: Map<String, Int>,
    query: String,
    filter: LibraryFilter,
    focusSearch: Boolean,
    onQueryChange: (String) -> Unit,
    onFilterChange: (LibraryFilter) -> Unit,
    onAppClick: (DesktopApp) -> Unit,
    onAppLongClick: (DesktopApp) -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    val hasWorkApps = remember(apps) { apps.values.any { it.isWorkProfile } }
    val candidates = remember(apps, pinnedKeys, recentKeys, filter) {
        when (filter) {
            LibraryFilter.ALL -> apps.values.toList()
            LibraryFilter.FAVORITES -> pinnedKeys.mapNotNull(apps::get)
            LibraryFilter.RECENT -> recentKeys.mapNotNull(apps::get)
            LibraryFilter.WORK -> apps.values.filter { it.isWorkProfile }
        }
    }
    val results = remember(candidates, query) {
        candidates.filter { DesktopModel.matches(it.name, it.component.packageName, query) }
    }

    LaunchedEffect(focusSearch) {
        if (focusSearch) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.86f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val widthDp = maxWidth.value.toInt()
        val horizontalPad = (widthDp / 16).coerceIn(16, 72).dp
        val minTile = if (widthDp >= 700) 128.dp else 96.dp

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPad, vertical = 14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1120.dp),
            ) {
                Text(
                    text = "App Library",
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.weight(1f),
                )
                FilledTonalIconButton(
                    onClick = onOpenSettings,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("settings_button"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings),
                        contentDescription = "Desk settings",
                    )
                }
                Spacer(Modifier.width(8.dp))
                FilledTonalIconButton(
                    onClick = onClose,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("close_library_button"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = "Close library",
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = { Text("Search apps or packages") },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = "Clear search",
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(28.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        if (results.size == 1) onAppClick(results.single())
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .focusRequester(focusRequester)
                    .testTag("search_input"),
            )

            Spacer(Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1120.dp)
                    .horizontalScroll(rememberScrollState()),
            ) {
                val visibleFilters = buildList {
                    add(LibraryFilter.ALL)
                    add(LibraryFilter.FAVORITES)
                    if (recentKeys.isNotEmpty()) add(LibraryFilter.RECENT)
                    if (hasWorkApps) add(LibraryFilter.WORK)
                }
                visibleFilters.forEach { item ->
                    val selected = item == filter
                    FilterChip(
                        selected = selected,
                        onClick = { onFilterChange(item) },
                        label = { Text(item.label, maxLines = 1) },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    painter = painterResource(R.drawable.ic_check),
                                    contentDescription = null,
                                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                                )
                            }
                        } else null,
                        modifier = Modifier.testTag("filter_${item.id}"),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (results.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                ) {
                    Text(
                        text = if (filter == LibraryFilter.FAVORITES && candidates.isEmpty()) {
                            "Long-press an app to pin it to the dock"
                        } else {
                            "No matching apps"
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = minTile),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1120.dp)
                        .weight(1f),
                ) {
                    items(results, key = { it.key }) { app ->
                        AppTile(
                            app = app,
                            iconSize = 60.dp,
                            badgeCount = badgeCounts[app.component.packageName] ?: 0,
                            selected = false,
                            tag = "library_tile_${app.component.packageName}",
                            onClick = { onAppClick(app) },
                            onLongClick = { onAppLongClick(app) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
