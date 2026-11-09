package app.framewidget
import android.appwidget.AppWidgetManager
import android.content.*
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val n = AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c, PhotoWidgetProvider::class.java)).size
        if (n > 0) try { c.startForegroundService(Intent(c, ShuffleService::class.java)) } catch (_: Exception) {}
    }
}
