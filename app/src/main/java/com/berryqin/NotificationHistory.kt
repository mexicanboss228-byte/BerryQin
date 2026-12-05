package com.berryqin

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class AppNotification(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val postedAt: Long,
    val active: Boolean
)

/** Local notification archive. It stores only notifications captured after access is granted. */
class NotificationHistory(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences("qinberry_notification_history", Context.MODE_PRIVATE)

    fun all(): List<AppNotification> = synchronized(LOCK) {
        val array = runCatching {
            JSONArray(preferences.getString(KEY_ITEMS, "[]") ?: "[]")
        }.getOrElse { JSONArray() }
        buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val key = item.optString("key")
                if (key.isBlank()) continue
                add(
                    AppNotification(
                        key = key,
                        packageName = item.optString("package"),
                        appName = item.optString("app"),
                        title = item.optString("title"),
                        text = item.optString("text"),
                        postedAt = item.optLong("postedAt"),
                        active = item.optBoolean("active")
                    )
                )
            }
        }.sortedByDescending { it.postedAt }
    }

    fun upsert(entry: AppNotification) = synchronized(LOCK) {
        val updated = all().filterNot { it.key == entry.key }.toMutableList()
        updated.add(0, entry)
        save(updated.take(MAX_ITEMS))
    }

    fun markInactive(key: String) = synchronized(LOCK) {
        val updated = all().map { if (it.key == key) it.copy(active = false) else it }
        save(updated)
    }

    fun remove(key: String) = synchronized(LOCK) {
        save(all().filterNot { it.key == key })
    }

    private fun save(items: List<AppNotification>) {
        val array = JSONArray()
        items.forEach { entry ->
            array.put(
                JSONObject()
                    .put("key", entry.key)
                    .put("package", entry.packageName)
                    .put("app", entry.appName)
                    .put("title", entry.title)
                    .put("text", entry.text)
                    .put("postedAt", entry.postedAt)
                    .put("active", entry.active)
            )
        }
        preferences.edit().putString(KEY_ITEMS, array.toString()).apply()
    }

    companion object {
        private const val KEY_ITEMS = "items"
        private const val MAX_ITEMS = 200
        private val LOCK = Any()
    }
}
