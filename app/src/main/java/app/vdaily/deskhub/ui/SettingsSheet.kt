package app.vdaily.deskhub.ui

import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.vdaily.deskhub.DeviceStatus
import app.vdaily.deskhub.GridDensity
import app.vdaily.deskhub.R
import app.vdaily.deskhub.WallpaperMode

@Composable
fun SettingsSheet(
    wallpaperMode: WallpaperMode,
    dynamicColor: Boolean,
    gridDensity: GridDensity,
    showRecent: Boolean,
    immersive: Boolean,
    showDashboard: Boolean,
    hasWidget: Boolean,
    advertisesFreeform: Boolean,
    status: DeviceStatus,
    onDismiss: () -> Unit,
    onSelectWallpaper: (WallpaperMode) -> Unit,
    onPickSystemWallpaper: () -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onGridDensityChange: (GridDensity) -> Unit,
    onShowRecentChange: (Boolean) -> Unit,
    onImmersiveChange: (Boolean) -> Unit,
    onShowDashboardChange: (Boolean) -> Unit,
    onAddWidget: () -> Unit,
    onRemoveWidget: () -> Unit,
    onChooseHome: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenUsageAccess: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetMaxWidth = 540.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Desk settings",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = "Close menu",
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            SectionTitle("Appearance")
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                WallpaperMode.entries.forEach { mode ->
                    WallpaperPreviewCard(
                        mode = mode,
                        selected = mode == wallpaperMode,
                        onClick = {
                            onDismiss()
                            onSelectWallpaper(mode)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (wallpaperMode == WallpaperMode.SYSTEM) {
                Spacer(Modifier.height(8.dp))
                PermissionRow(
                    iconRes = R.drawable.ic_wallpaper,
                    title = "Pick device wallpaper",
                    badge = "System",
                    active = true,
                    onClick = {
                        onDismiss()
                        onPickSystemWallpaper()
                    },
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SettingSwitchRow(
                    label = "Material You dynamic color",
                    checked = dynamicColor,
                    onCheckedChange = onDynamicColorChange,
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = "Home grid density",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                GridDensity.entries.forEachIndexed { index, density ->
                    SegmentedButton(
                        selected = density == gridDensity,
                        onClick = { onGridDensityChange(density) },
                        shape = SegmentedButtonDefaults.itemShape(index, GridDensity.entries.size),
                    ) {
                        Text(density.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))

            SectionTitle("Home & Dock")
            SettingSwitchRow(
                label = "Recent apps in dock",
                checked = showRecent,
                onCheckedChange = onShowRecentChange,
            )
            SettingSwitchRow(
                label = "Show clock & calendar dashboard",
                checked = showDashboard,
                onCheckedChange = onShowDashboardChange,
            )
            if (Build.VERSION.SDK_INT >= 30) {
                SettingSwitchRow(
                    label = "Hide navigation bar on Home",
                    checked = immersive,
                    onCheckedChange = onImmersiveChange,
                )
            }
            PermissionRow(
                iconRes = R.drawable.ic_widgets,
                title = if (hasWidget) "Remove Android widget" else "Add Android widget",
                badge = if (hasWidget) "Pinned" else "Optional",
                active = hasWidget,
                onClick = {
                    onDismiss()
                    if (hasWidget) onRemoveWidget() else onAddWidget()
                },
            )

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))

            SectionTitle("System & Permissions")
            PermissionRow(
                iconRes = R.drawable.ic_home,
                title = "Choose Home app",
                badge = if (status.isDefaultHome) "Active" else "Set default",
                active = status.isDefaultHome,
                onClick = {
                    onDismiss()
                    onChooseHome()
                },
            )
            PermissionRow(
                iconRes = R.drawable.ic_notifications,
                title = "Notification badges",
                badge = if (status.notificationAccess) "Enabled" else "Grant access",
                active = status.notificationAccess,
                onClick = {
                    onDismiss()
                    onOpenNotificationAccess()
                },
            )
            PermissionRow(
                iconRes = R.drawable.ic_insights,
                title = "Smart usage suggestions",
                badge = if (status.usageAccess) "Enabled" else "Grant access",
                active = status.usageAccess,
                onClick = {
                    onDismiss()
                    onOpenUsageAccess()
                },
            )

            Spacer(Modifier.height(14.dp))
            val freeformText = if (advertisesFreeform) {
                "Freeform advertised. Android decides where a requested window opens."
            } else {
                "Freeform not advertised. Apps open normally."
            }
            Text(
                text = "Desk Hub stays offline with zero INTERNET permission. " +
                    "The dock appears on Home only.\n\n$freeformText",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
    )
}

@Composable
private fun WallpaperPreviewCard(
    mode: WallpaperMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(shape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(4.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(14.dp)),
        ) {
            if (mode == WallpaperMode.SYSTEM) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_wallpaper),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            } else {
                WallpaperCanvas(mode = mode, modifier = Modifier.fillMaxSize())
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = mode.label,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 2.dp),
        )
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionRow(
    iconRes: Int,
    title: String,
    badge: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(title, style = MaterialTheme.typography.bodyMedium) },
        leadingContent = {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (active) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        },
        trailingContent = {
            Surface(
                color = if (active) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(
                    text = badge,
                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    )
}
