package app.framewidget
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.*
import android.os.Bundle

class PhotoWidgetProvider : AppWidgetProvider() {
    companion object { const val NEXT = "app.framewidget.NEXT" }
    private fun async(c: Context, adv: Boolean) {
        val pr = goAsync()
        Thread { try { Engine.render(c, adv) } finally { pr.finish() } }.start()
    }
    override fun onReceive(c: Context, i: Intent) { if (i.action == NEXT) async(c, true) else super.onReceive(c, i) }
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) = async(c, false)
    override fun onAppWidgetOptionsChanged(c: Context, m: AppWidgetManager, id: Int, o: Bundle) = async(c, false)
    override fun onEnabled(c: Context) { try { c.startForegroundService(Intent(c, ShuffleService::class.java)) } catch (_: Exception) {} }
    override fun onDisabled(c: Context) { c.stopService(Intent(c, ShuffleService::class.java)) }
}
