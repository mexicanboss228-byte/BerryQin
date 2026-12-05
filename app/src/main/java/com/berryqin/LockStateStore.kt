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

    fun setLastSystemCloseReason(reason: String) {
        preferences.edit().putString("last_system_close_reason", reason).apply()
    }

    fun getLastSystemCloseReason(): String =
        preferences.getString("last_system_close_reason", "ещё не зафиксировано") ?: "ещё не зафиксировано"

    fun setLastScreenPowerEvent(event: String) {
        preferences.edit().putString("last_screen_power_event", event).apply()
    }

    fun getLastScreenPowerEvent(): String =
        preferences.getString("last_screen_power_event", "ещё не зафиксировано") ?: "ещё не зафиксировано"

    fun getDiagnostics(): String =
        "Экран: ${getLastScreenPowerEvent()}\nСистемные окна: ${getLastSystemCloseReason()}"
}
