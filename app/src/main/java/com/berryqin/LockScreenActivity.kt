package com.berryqin

import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager

class LockScreenActivity : Activity() {
    private lateinit var lockState: LockStateStore
    private var unlockInProgress = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lockState = LockStateStore(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        if (!lockState.isLocked()) {
            returnToHome()
            return
        }

        val view = LockScreenView(this).apply {
            isFocusableInTouchMode = true
            requestFocus()
        }
        setContentView(view)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (lockState.isLocked()) {
            if (event.action == KeyEvent.ACTION_DOWN && event.keyCode == KeyEvent.KEYCODE_STAR) {
                requestUnlock()
            }
            // Consume all physical keys while the QinBerry lock screen is visible.
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun requestUnlock() {
        if (unlockInProgress) return
        unlockInProgress = true

        val keyguard = getSystemService(KEYGUARD_SERVICE) as KeyguardManager
        if (!keyguard.isKeyguardLocked) {
            completeUnlock()
            return
        }

        keyguard.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() {
                completeUnlock()
            }

            override fun onDismissCancelled() {
                unlockInProgress = false
            }

            override fun onDismissError() {
                unlockInProgress = false
            }
        })
    }

    private fun completeUnlock() {
        lockState.setLocked(false)
        returnToHome()
    }

    private fun returnToHome() {
        finish()
        val home = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        try {
            startActivity(home)
        } catch (_: Exception) {
            val launch = packageManager.getLaunchIntentForPackage(packageName)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (launch != null) {
                try { startActivity(launch) } catch (_: Exception) { }
            }
        }
    }
}
