package app.framewidget

import android.appwidget.AppWidgetManager
import android.content.*

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Prefs.migrateLegacy(context)
        val count = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, PhotoWidgetProvider::class.java)).size
        if (count > 0) try { context.startForegroundService(Intent(context, ShuffleService::class.java)) } catch (_: Exception) { }
    }
}
