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
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LockOverlayService : Service() {
    private lateinit var lockState: LockStateStore
    private lateinit var windowManager: WindowManager
    private var lockView: StarLockOverlayView? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    lockState.setLocked(true)
                    removeLockOverlay()
                }
                Intent.ACTION_SCREEN_ON -> {
                    if (lockState.isLocked()) showLockOverlay()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        lockState = LockStateStore(this)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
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
            ACTION_UNLOCK -> unlockAndReturnHome()
            ACTION_SHOW_LOCK -> {
                lockState.setLocked(true)
                showLockOverlay()
            }
            else -> if (lockState.isLocked()) showLockOverlay()
        }
        return START_STICKY
    }

    private fun showLockOverlay() {
        if (!Settings.canDrawOverlays(this) || lockView != null) return

        val view = StarLockOverlayView(this) { unlockAndReturnHome() }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
            windowAnimations = 0
        }

        try {
            windowManager.addView(view, params)
            lockView = view
            view.post { view.requestFocus() }
        } catch (_: SecurityException) {
            lockView = null
            lockState.setLockServiceEnabled(false)
        } catch (_: WindowManager.BadTokenException) {
            lockView = null
        }
    }

    private fun unlockAndReturnHome() {
        lockState.setLocked(false)
        removeLockOverlay()

        // SYSTEM_ALERT_WINDOW is a documented background-activity-launch exemption.
        // Return to the selected HOME handler instead of leaving the prior app exposed.
        val homeIntent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        try {
            startActivity(homeIntent)
        } catch (_: Exception) {
            val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (launchIntent != null) {
                try { startActivity(launchIntent) } catch (_: Exception) { }
            }
        }
    }

    private fun removeLockOverlay() {
        val existing = lockView ?: return
        try {
            windowManager.removeView(existing)
        } catch (_: IllegalArgumentException) {
        } catch (_: WindowManager.BadTokenException) {
        }
        lockView = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "QinBerry экран блокировки",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "Работа пользовательского экрана блокировки QinBerry"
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
            .setContentText("Пользовательская блокировка включена")
            .setCategory(Notification.CATEGORY_SERVICE)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setShowWhen(false)
            .build()
    }

    override fun onDestroy() {
        removeLockOverlay()
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: IllegalArgumentException) {
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private class StarLockOverlayView(
        context: Context,
        private val onUnlock: () -> Unit
    ) : LinearLayout(context) {
        init {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
            setBackgroundColor(Color.rgb(8, 11, 16))
            isFocusable = true
            isFocusableInTouchMode = true

            addView(TextView(context).apply {
                text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                setTextColor(Color.rgb(238, 243, 248))
                textSize = 58f
                gravity = Gravity.CENTER
                typeface = android.graphics.Typeface.create(
                    "sans-serif-light",
                    android.graphics.Typeface.NORMAL
                )
            }, LayoutParams(LayoutParams.MATCH_PARENT, 110))

            addView(TextView(context).apply {
                text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
                setTextColor(Color.rgb(139, 153, 170))
                textSize = 16f
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, 42)
            })

            addView(TextView(context).apply {
                text = "QINBERRY"
                setTextColor(Color.rgb(57, 169, 255))
                textSize = 13f
                gravity = Gravity.CENTER
            })

            addView(TextView(context).apply {
                text = "НАЖМИТЕ  *  ДЛЯ РАЗБЛОКИРОВКИ"
                setTextColor(Color.rgb(91, 220, 151))
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(0, 28, 0, 0)
                setOnClickListener { onUnlock() }
            })
            setOnClickListener { onUnlock() }
        }

        override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
            if (keyCode == KeyEvent.KEYCODE_STAR) {
                onUnlock()
                return true
            }
            return true
        }

        override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean = true
    }

    companion object {
        const val ACTION_SHOW_LOCK = "com.berryqin.action.SHOW_LOCK"
        const val ACTION_UNLOCK = "com.berryqin.action.UNLOCK"
        private const val CHANNEL_ID = "qinberry_lock_service"
        private const val NOTIFICATION_ID = 2301
    }
}
