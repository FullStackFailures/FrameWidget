package app.framewidget
import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.*

class ShuffleService : Service() {
    private lateinit var ht: HandlerThread
    private lateinit var h: Handler
    private val tick = object : Runnable {
        override fun run() {
            Engine.render(this@ShuffleService, true)
            h.postDelayed(this, Prefs.intervalSec(this@ShuffleService).coerceAtLeast(3) * 1000)
        }
    }
    override fun onBind(i: Intent?): IBinder? = null
    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("shuffle", "Photo shuffle", NotificationManager.IMPORTANCE_MIN))
        val n = Notification.Builder(this, "shuffle").setSmallIcon(android.R.drawable.ic_menu_gallery)
            .setContentTitle("Photo widget is shuffling").build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(1, n)
        if (!::ht.isInitialized) { ht = HandlerThread("tick").also { it.start() }; h = Handler(ht.looper) }
        h.removeCallbacks(tick); h.post(tick)
        return START_STICKY
    }
    override fun onDestroy() { if (::h.isInitialized) h.removeCallbacks(tick); if (::ht.isInitialized) ht.quitSafely() }
}
