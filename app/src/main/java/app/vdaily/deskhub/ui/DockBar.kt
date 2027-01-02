package app.vdaily.deskhub.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.vdaily.deskhub.DesktopApp
import app.vdaily.deskhub.R

@Composable
fun DockBar(
    pinnedApps: List<DesktopApp>,
    recentApps: List<DesktopApp>,
    badgeCounts: Map<String, Int>,
    compact: Boolean,
    onSearch: () -> Unit,
    onOpenLibrary: () -> Unit,
    onAppClick: (DesktopApp) -> Unit,
    onAppLongClick: (DesktopApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dockShape = RoundedCornerShape(32.dp)
    val iconSize = if (compact) 46.dp else 54.dp
    val buttonSize = if (compact) 46.dp else 52.dp

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.86f),
        shape = dockShape,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, dockShape),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) 8.dp else 10.dp),
        ) {
            FilledTonalIconButton(
                onClick = onSearch,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
                modifier = Modifier
                    .size(buttonSize)
                    .testTag("search_button"),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = "Search apps",
                    modifier = Modifier.size(22.dp),
                )
            }

            pinnedApps.forEach { app ->
                DockShortcut(
                    app = app,
                    size = iconSize,
                    badgeCount = badgeCounts[app.component.packageName] ?: 0,
                    isRecent = false,
                    onClick = { onAppClick(app) },
                    onLongClick = { onAppLongClick(app) },
                )
            }

            if (recentApps.isNotEmpty()) {
                DockDivider(height = iconSize - 14.dp)
                recentApps.forEach { app ->
                    DockShortcut(
                        app = app,
                        size = iconSize,
                        badgeCount = badgeCounts[app.component.packageName] ?: 0,
                        isRecent = true,
                        onClick = { onAppClick(app) },
                        onLongClick = { onAppLongClick(app) },
                    )
                }
            }

            DockDivider(height = iconSize - 14.dp)
            FilledTonalIconButton(
                onClick = onOpenLibrary,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier
                    .size(buttonSize)
                    .testTag("library_button"),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_library),
                    contentDescription = "App Library",
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun DockDivider(height: Dp) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(height)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

@Composable
private fun DockShortcut(
    app: DesktopApp,
    size: Dp,
    badgeCount: Int,
    isRecent: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = DeskMotion.fastSpring(),
        label = "dockScale",
    )
    val label = if (isRecent) "Recent · ${app.name}" else app.name
    val tag = if (isRecent) "dock_recent_${app.component.packageName}"
    else "dock_item_${app.component.packageName}"

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(size * 0.28f))
            .semantics { contentDescription = label }
            .testTag(tag)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            )
            .padding(2.dp),
    ) {
        AppIconGlyph(app = app, size = size, badgeCount = badgeCount)
    }
}
