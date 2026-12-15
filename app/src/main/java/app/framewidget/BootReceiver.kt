package app.framewidget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val appContext = context.applicationContext
        val widgetCount = AppWidgetManager.getInstance(appContext)
            .getAppWidgetIds(ComponentName(appContext, PhotoWidgetProvider::class.java))
            .size

        if (widgetCount == 0) return

        try {
            appContext.startForegroundService(Intent(appContext, ShuffleService::class.java))
        } catch (error: Exception) {
            Log.w("FramesWidget", "Could not resume widget updates after boot.", error)
        }
    }
}
