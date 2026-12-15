package app.framewidget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.*
import android.os.Bundle

class PhotoWidgetProvider : AppWidgetProvider() {
    companion object { const val NEXT = "app.framewidget.NEXT" }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == NEXT) {
            val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            val pending = goAsync()
            Thread {
                try { Engine.renderWidget(context, widgetId, true) }
                finally { pending.finish() }
            }.start()
        } else super.onReceive(context, intent)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        try { context.startForegroundService(Intent(context, ShuffleService::class.java)) } catch (_: Exception) { }
        val pending = goAsync()
        Thread {
            try {
                Prefs.migrateLegacy(context)
                ids.forEach { Prefs.ensure(context, it) }
                Engine.renderAll(context, false)
            } finally { pending.finish() }
        }.start()
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        val pending = goAsync()
        Thread {
            try { Engine.renderWidget(context, id, false) }
            finally { pending.finish() }
        }.start()
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach { Engine.reset(it); Prefs.delete(context, it) }
        if (managerHasNoWidgets(context)) {
            try { context.stopService(Intent(context, ShuffleService::class.java)) } catch (_: Exception) { }
        }
    }

    override fun onEnabled(context: Context) {
        try { context.startForegroundService(Intent(context, ShuffleService::class.java)) } catch (_: Exception) { }
    }

    override fun onDisabled(context: Context) {
        try { context.stopService(Intent(context, ShuffleService::class.java)) } catch (_: Exception) { }
    }

    private fun managerHasNoWidgets(context: Context): Boolean =
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, PhotoWidgetProvider::class.java)).isEmpty()
}
