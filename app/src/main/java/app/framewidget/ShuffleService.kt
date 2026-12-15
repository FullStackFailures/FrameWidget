package app.framewidget

import android.app.*
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.*

class ShuffleService : Service() {
    private lateinit var thread: HandlerThread
    private lateinit var handler: Handler
    private val tick = object : Runnable {
        override fun run() {
            Engine.renderDue(this@ShuffleService)
            handler.postDelayed(this, Engine.nextDelayMillis(this@ShuffleService))
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("shuffle", getString(R.string.notif_channel), NotificationManager.IMPORTANCE_MIN))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val notification = Notification.Builder(this, "shuffle")
            .setSmallIcon(R.drawable.ic_stat_frame)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(getString(R.string.notif_text))
            .setContentIntent(open)
            .setShowWhen(false)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, notification)
        if (!::thread.isInitialized) {
            thread = HandlerThread("frame-widget-shuffle").also { it.start() }
            handler = Handler(thread.looper)
        }
        handler.removeCallbacks(tick)
        handler.post(tick)
        return START_STICKY
    }

    override fun onDestroy() {
        if (::handler.isInitialized) handler.removeCallbacks(tick)
        if (::thread.isInitialized) thread.quitSafely()
        super.onDestroy()
    }
}
