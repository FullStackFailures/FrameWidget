package app.framewidget

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.Log

class ShuffleService : Service() {
    private var handlerThread: HandlerThread? = null
    private var handler: Handler? = null

    private val tick = object : Runnable {
        override fun run() {
            try {
                Engine.render(this@ShuffleService, true)
            } catch (error: Exception) {
                Log.e("FramesWidget", "Widget photo update failed.", error)
            } finally {
                val intervalMillis = Prefs.intervalSec(this@ShuffleService)
                    .coerceIn(3L, 7L * 24L * 60L * 60L) * 1000L
                handler?.postDelayed(this, intervalMillis)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(
            NotificationChannel(
                "shuffle",
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
        )

        val notification = Notification.Builder(this, "shuffle")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notification)
        }

        if (handlerThread == null) {
            handlerThread = HandlerThread("frames-widget-updates").also { it.start() }
            handler = Handler(requireNotNull(handlerThread).looper)
        }

        handler?.removeCallbacks(tick)
        handler?.post(tick)
        return START_STICKY
    }

    override fun onDestroy() {
        handler?.removeCallbacksAndMessages(null)
        handlerThread?.quitSafely()
        handler = null
        handlerThread = null
        super.onDestroy()
    }
}
