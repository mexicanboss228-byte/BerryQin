package com.berryqin

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.IBinder
import android.provider.Settings

/**
 * Keeps screen power-state monitoring alive.
 * SYSTEM_ALERT_WINDOW is requested so Android permits launching the lock activity
 * from this foreground service when the screen wakes.
 */
class LockOverlayService : Service() {
    private lateinit var lockState: LockStateStore

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_CLOSE_SYSTEM_DIALOGS -> {
                    val reason = intent.getStringExtra("reason") ?: "без причины"
                    lockState.setLastSystemCloseReason(reason)
                }
                Intent.ACTION_SCREEN_OFF -> {
                    lockState.setLastScreenPowerEvent("SCREEN_OFF")
                    lockState.setLocked(true)
                }
                Intent.ACTION_SCREEN_ON -> {
                    lockState.setLastScreenPowerEvent("SCREEN_ON")
                    if (lockState.isLocked()) launchLockScreen()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        lockState = LockStateStore(this)
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_CLOSE_SYSTEM_DIALOGS)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(screenReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(screenReceiver, filter)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            lockState.setLockServiceEnabled(false)
            stopSelf()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_SHOW_LOCK -> {
                lockState.setLocked(true)
                launchLockScreen()
            }
            ACTION_UNLOCK -> lockState.setLocked(false)
            else -> if (lockState.isLocked()) launchLockScreen()
        }
        return START_STICKY
    }

    private fun launchLockScreen() {
        if (!Settings.canDrawOverlays(this) || !lockState.isLocked()) return

        val lockIntent = Intent(this, LockScreenActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        }
        try {
            // SYSTEM_ALERT_WINDOW is one of Android's documented background-activity-launch exemptions.
            startActivity(lockIntent)
        } catch (_: Exception) {
            // Keep the lock state. Opening QinBerry again can restart the foreground service.
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "QinBerry экран блокировки",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "Работа фонового сервиса экрана блокировки QinBerry"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("QinBerry активна")
            .setContentText("Экран блокировки QinBerry включён")
            .setCategory(Notification.CATEGORY_SERVICE)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setShowWhen(false)
            .build()
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: IllegalArgumentException) {
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_SHOW_LOCK = "com.berryqin.action.SHOW_LOCK"
        const val ACTION_UNLOCK = "com.berryqin.action.UNLOCK"
        private const val CHANNEL_ID = "qinberry_lock_service"
        private const val NOTIFICATION_ID = 2301
    }
}
