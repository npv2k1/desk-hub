package app.vdaily.deskhub.ui

import android.appwidget.AppWidgetHostView
import android.text.format.DateFormat
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.vdaily.deskhub.DeviceStatus
import app.vdaily.deskhub.HomeLayout
import app.vdaily.deskhub.R
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
fun HomeDashboard(
    nowTime: LocalTime,
    today: LocalDate,
    status: DeviceStatus,
    notificationTotal: Int,
    widthDp: Int,
    compact: Boolean,
    appWidgetView: AppWidgetHostView?,
    onOpenClock: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSearch: () -> Unit,
    onExpandNotifications: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showCalendar = widthDp >= 560 && !compact
    val context = LocalContext.current
    val is24Hour = DateFormat.is24HourFormat(context)
    val locale = Locale.getDefault()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenClock)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                val timeText = nowTime.format(
                    DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm", locale),
                )
                val periodText = if (is24Hour) "" else nowTime.format(DateTimeFormatter.ofPattern("a", locale))
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = timeText,
                        color = Color.White,
                        style = (if (compact || widthDp < 620) MaterialTheme.typography.displayMedium
                        else MaterialTheme.typography.displayLarge).copy(
                            shadow = Shadow(
                                color = Color(0x66000000),
                                offset = Offset(0f, 3f),
                                blurRadius = 12f,
                            ),
                        ),
                        maxLines = 1,
                    )
                    if (periodText.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(bottom = if (compact) 8.dp else 12.dp),
                        ) {
                            Text(
                                text = periodText,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                val datePattern = DateFormat.getBestDateTimePattern(locale, "EEEEMMMMd")
                Text(
                    text = today.format(DateTimeFormatter.ofPattern(datePattern, locale)),
                    color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.titleMedium.copy(
                        shadow = Shadow(
                            color = Color(0x88000000),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 6f,
                        ),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(10.dp))
                QuickStatusRow(
                    status = status,
                    notificationTotal = notificationTotal,
                    onOpenSearch = onOpenSearch,
                    onExpandNotifications = onExpandNotifications,
                )
            }

            if (showCalendar) {
                Spacer(Modifier.width(16.dp))
                WeekCalendarCard(
                    today = today,
                    compact = widthDp < 840,
                    onClick = onOpenCalendar,
                    modifier = Modifier.widthIn(min = 292.dp, max = 368.dp),
                )
            }
        }

        if (appWidgetView != null && !compact) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp, max = 148.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp)),
            ) {
                AndroidView(
                    factory = { appWidgetView },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                )
            }
        }
    }
}

@Composable
private fun QuickStatusRow(
    status: DeviceStatus,
    notificationTotal: Int,
    onOpenSearch: () -> Unit,
    onExpandNotifications: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (status.batteryPercent >= 0) {
            StatusPill(
                iconRes = if (status.charging) R.drawable.ic_bolt else R.drawable.ic_battery,
                label = "${status.batteryPercent}%",
                tint = if (status.charging) MaterialTheme.colorScheme.primary else Color.White,
            )
        }
        StatusPill(
            iconRes = R.drawable.ic_wifi,
            label = if (status.wifiConnected) "Wi-Fi" else "Offline",
            tint = if (status.wifiConnected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.72f),
        )
        StatusPill(
            iconRes = R.drawable.ic_notifications,
            label = if (notificationTotal > 0) notificationTotal.toString() else "Shade",
            tint = if (notificationTotal > 0) MaterialTheme.colorScheme.tertiary else Color.White,
            onClick = onExpandNotifications,
        )
        StatusPill(
            iconRes = R.drawable.ic_search,
            label = "Find",
            tint = Color.White,
            onClick = onOpenSearch,
        )
    }
}

@Composable
private fun StatusPill(
    iconRes: Int,
    label: String,
    tint: Color,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.66f),
        shape = shape,
        modifier = Modifier
            .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), shape)
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun WeekCalendarCard(
    today: LocalDate,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = Locale.getDefault()
    val startOfWeek = WeekFields.of(locale).firstDayOfWeek
    val weekStart = today.minusDays(Math.floorMod(today.dayOfWeek.value - startOfWeek.value, 7).toLong())
    val shape = RoundedCornerShape(28.dp)
    val monthLabel = today.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
    val a11yLabel = "Calendar, " + today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", locale))

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.74f),
        shape = shape,
        tonalElevation = 3.dp,
        modifier = modifier
            .semantics(mergeDescendants = true) { contentDescription = a11yLabel }
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compact) 14.dp else 18.dp,
                vertical = if (compact) 12.dp else 16.dp,
            ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = monthLabel,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    painter = painterResource(R.drawable.ic_open),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                repeat(7) { index ->
                    val date = weekStart.plusDays(index.toLong())
                    val isToday = date == today
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = HomeLayout.shortWeekdayLabel(date.dayOfWeek, locale),
                            color = if (isToday) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(if (compact) 30.dp else 34.dp)
                                .clip(CircleShape)
                                .then(
                                    if (isToday) Modifier
                                        .clip(CircleShape)
                                        .border(0.dp, Color.Transparent, CircleShape)
                                    else Modifier,
                                ),
                        ) {
                            if (isToday) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = CircleShape,
                                    modifier = Modifier.size(if (compact) 30.dp else 34.dp),
                                ) {}
                            }
                            Text(
                                text = date.dayOfMonth.toString(),
                                color = if (isToday) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                    fontFeatureSettings = "tnum",
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
