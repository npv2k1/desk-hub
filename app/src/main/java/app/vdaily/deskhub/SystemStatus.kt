package app.vdaily.deskhub

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Process

data class DeviceStatus(
    val batteryPercent: Int = -1,
    val charging: Boolean = false,
    val wifiConnected: Boolean = false,
    val isDefaultHome: Boolean = false,
    val notificationAccess: Boolean = false,
    val usageAccess: Boolean = false,
)

object SystemStatus {
    fun read(context: Context): DeviceStatus {
        val battery = readBattery(context)
        return DeviceStatus(
            batteryPercent = battery.first,
            charging = battery.second,
            wifiConnected = isWifiConnected(context),
            isDefaultHome = isDefaultHome(context),
            notificationAccess = NotificationBadgeStore.isNotificationAccessEnabled(context),
            usageAccess = hasUsageAccess(context),
        )
    }

    private fun readBattery(context: Context): Pair<Int, Boolean> = runCatching {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return@runCatching -1 to false
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        pct to charging
    }.getOrDefault(-1 to false)

    private fun isWifiConnected(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return@runCatching false
        val active = cm.activeNetwork ?: return@runCatching false
        val caps = cm.getNetworkCapabilities(active) ?: return@runCatching false
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }.getOrDefault(false)

    private fun isDefaultHome(context: Context): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        resolved?.activityInfo?.packageName == context.packageName
    }.getOrDefault(false)

    @Suppress("DEPRECATION")
    fun hasUsageAccess(context: Context): Boolean = runCatching {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return@runCatching false
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        mode == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    fun recentFromUsageStats(
        context: Context,
        installedByPkg: Map<String, DesktopApp>,
        limit: Int = 8,
    ): List<String> {
        if (!hasUsageAccess(context)) return emptyList()
        return runCatching {
            val usm = context.getSystemService(UsageStatsManager::class.java) ?: return@runCatching emptyList()
            val end = System.currentTimeMillis()
            val start = end - 7L * 24L * 60L * 60L * 1000L
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
                ?: return@runCatching emptyList()
            stats.filter { it.lastTimeUsed > 0 && it.packageName != context.packageName }
                .groupBy { it.packageName }
                .mapValues { (_, items) -> items.maxOf { it.lastTimeUsed } }
                .entries
                .sortedByDescending { it.value }
                .mapNotNull { installedByPkg[it.key]?.key }
                .distinct()
                .take(limit)
        }.getOrDefault(emptyList())
    }
}
