package com.berryqin

import android.content.Context

class LockStateStore(context: Context) {
    private val preferences = context.getSharedPreferences("qinberry_state", Context.MODE_PRIVATE)

    fun isLocked(): Boolean = preferences.getBoolean("screen_locked", false)

    fun setLocked(locked: Boolean) {
        preferences.edit().putBoolean("screen_locked", locked).apply()
    }

    fun isLockServiceEnabled(): Boolean = preferences.getBoolean("lock_service_enabled", false)

    fun setLockServiceEnabled(enabled: Boolean) {
        preferences.edit().putBoolean("lock_service_enabled", enabled).apply()
    }
}
