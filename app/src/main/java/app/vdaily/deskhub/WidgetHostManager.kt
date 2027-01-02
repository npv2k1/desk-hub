package app.vdaily.deskhub

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent

class WidgetHostManager(context: Context) {
    private val appContext = context.applicationContext
    val widgetManager: AppWidgetManager? = AppWidgetManager.getInstance(appContext)
    val widgetHost = AppWidgetHost(appContext, HOST_ID)

    fun startListening() {
        runCatching { widgetHost.startListening() }
    }

    fun stopListening() {
        runCatching { widgetHost.stopListening() }
    }

    fun allocateId(): Int = widgetHost.allocateAppWidgetId()

    fun deleteId(widgetId: Int) {
        if (widgetId != -1) runCatching { widgetHost.deleteAppWidgetId(widgetId) }
    }

    fun getProviderInfo(widgetId: Int): AppWidgetProviderInfo? =
        if (widgetId == -1) null else runCatching { widgetManager?.getAppWidgetInfo(widgetId) }.getOrNull()

    fun createView(context: Context, widgetId: Int): AppWidgetHostView? {
        val info = getProviderInfo(widgetId) ?: return null
        return runCatching {
            widgetHost.createView(context, widgetId, info)?.apply {
                setAppWidget(widgetId, info)
            }
        }.getOrNull()
    }

    fun pickWidgetIntent(widgetId: Int): Intent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
    }

    fun bindWidgetIntent(widgetId: Int, provider: AppWidgetProviderInfo): Intent =
        Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
        }

    fun configureWidgetIntent(widgetId: Int, provider: AppWidgetProviderInfo): Intent? {
        val configure = provider.configure ?: return null
        return Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
            component = configure
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        }
    }

    companion object {
        const val HOST_ID = 0xD35C
    }
}
