package app.vdaily.deskhub.ui

import android.content.pm.ShortcutInfo
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.vdaily.deskhub.AppFolder
import app.vdaily.deskhub.DesktopApp
import app.vdaily.deskhub.R

@Composable
fun AppActionSheet(
    app: DesktopApp,
    pinned: Boolean,
    hidden: Boolean,
    advertisesFreeform: Boolean,
    shortcuts: List<ShortcutInfo>,
    folders: List<AppFolder>,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onMoveOnHome: () -> Unit,
    onToggleHidden: () -> Unit,
    onOpenNormal: () -> Unit,
    onOpenWindow: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onLaunchShortcut: (ShortcutInfo) -> Unit,
    onCreateFolderWithApp: (String) -> Unit,
    onAddToFolder: (String) -> Unit,
    onRemoveFromFolder: (String) -> Unit,
) {
    var showFolderDialog by remember { mutableStateOf(false) }
    val containingFolder = remember(folders, app.key) {
        folders.firstOrNull { app.key in it.appKeys }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetMaxWidth = 460.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                AppIconGlyph(app = app, size = 48.dp)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = app.component.packageName,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = "Close menu",
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                QuickActionCard(
                    iconRes = R.drawable.ic_pin,
                    label = if (pinned) "Unpin from dock" else "Pin to dock",
                    highlighted = pinned,
                    onClick = {
                        onDismiss()
                        onTogglePin()
                    },
                    modifier = Modifier.weight(1f),
                )
                if (!hidden) {
                    QuickActionCard(
                        iconRes = R.drawable.ic_move,
                        label = "Move on Home",
                        highlighted = false,
                        onClick = {
                            onDismiss()
                            onMoveOnHome()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                QuickActionCard(
                    iconRes = R.drawable.ic_info,
                    label = "App info",
                    highlighted = false,
                    onClick = {
                        onDismiss()
                        onAppInfo()
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            if (shortcuts.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Shortcuts",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
                shortcuts.forEach { shortcut ->
                    val label = shortcut.shortLabel?.toString()
                        ?: shortcut.longLabel?.toString()
                        ?: shortcut.id
                    SheetActionRow(
                        iconRes = R.drawable.ic_shortcut,
                        label = label,
                        onClick = {
                            onDismiss()
                            onLaunchShortcut(shortcut)
                        },
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))

            SheetActionRow(
                iconRes = R.drawable.ic_open,
                label = "Open normally",
                onClick = {
                    onDismiss()
                    onOpenNormal()
                },
            )
            SheetActionRow(
                iconRes = R.drawable.ic_window,
                label = if (advertisesFreeform) "Request floating window"
                else "Floating unavailable · Open normally",
                onClick = {
                    onDismiss()
                    onOpenWindow()
                },
            )
            if (containingFolder != null) {
                SheetActionRow(
                    iconRes = R.drawable.ic_folder,
                    label = "Remove from ${containingFolder.name}",
                    onClick = {
                        onDismiss()
                        onRemoveFromFolder(containingFolder.id)
                    },
                )
            } else {
                SheetActionRow(
                    iconRes = R.drawable.ic_folder,
                    label = "Add to folder",
                    onClick = { showFolderDialog = true },
                )
            }
            SheetActionRow(
                iconRes = if (hidden) R.drawable.ic_plus else R.drawable.ic_minus,
                label = if (hidden) "Add to Home" else "Remove from Home",
                onClick = {
                    onDismiss()
                    onToggleHidden()
                },
            )
            if (!app.isSystemApp) {
                SheetActionRow(
                    iconRes = R.drawable.ic_delete,
                    label = "Uninstall",
                    tint = MaterialTheme.colorScheme.error,
                    onClick = {
                        onDismiss()
                        onUninstall()
                    },
                )
            }
        }
    }

    if (showFolderDialog) {
        FolderChooserDialog(
            folders = folders,
            onDismiss = { showFolderDialog = false },
            onSelectFolder = { folderId ->
                showFolderDialog = false
                onDismiss()
                onAddToFolder(folderId)
            },
            onCreateFolder = { name ->
                showFolderDialog = false
                onDismiss()
                onCreateFolderWithApp(name)
            },
        )
    }
}

@Composable
private fun QuickActionCard(
    iconRes: Int,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = shape,
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SheetActionRow(
    iconRes: Int,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = {
            Text(
                text = label,
                color = tint,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        leadingContent = {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    )
}

@Composable
private fun FolderChooserDialog(
    folders: List<AppFolder>,
    onDismiss: () -> Unit,
    onSelectFolder: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
) {
    var folderName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Add to folder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                folders.forEach { folder ->
                    SheetActionRow(
                        iconRes = R.drawable.ic_folder,
                        label = folder.name,
                        onClick = { onSelectFolder(folder.id) },
                    )
                }
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    singleLine = true,
                    label = { Text("New folder name") },
                    placeholder = { Text("Productivity") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onCreateFolder(folderName.ifBlank { "Folder" }) }) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
