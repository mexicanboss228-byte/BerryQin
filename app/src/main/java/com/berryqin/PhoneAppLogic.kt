package com.berryqin

data class SmsMessageRecord(
    val id: Long,
    val address: String,
    val body: String,
    val type: Int,
    val date: Long
)

data class SmsConversation(
    val address: String,
    val preview: String,
    val date: Long
)

/** Pure helpers kept separate from Android views so navigation and history can be unit-tested. */
object PhoneAppLogic {
    fun conversations(messages: List<SmsMessageRecord>): List<SmsConversation> {
        return messages
            .filter { it.address.isNotBlank() }
            .groupBy { it.address }
            .mapNotNull { (address, thread) ->
                val latest = thread.maxByOrNull { it.date } ?: return@mapNotNull null
                SmsConversation(address, latest.body, latest.date)
            }
            .sortedByDescending { it.date }
    }

    fun thread(messages: List<SmsMessageRecord>, address: String): List<SmsMessageRecord> {
        return messages
            .filter { it.address == address }
            .sortedBy { it.date }
    }

    fun moveSelection(current: Int, size: Int, delta: Int): Int {
        if (size <= 0) return 0
        return (current.coerceIn(0, size - 1) + delta).coerceIn(0, size - 1)
    }

    /** Returns the smallest vertical scroll that makes the selected row visible. */
    fun visibleScrollTarget(
        currentScroll: Int,
        viewportHeight: Int,
        rowTop: Int,
        rowBottom: Int
    ): Int {
        if (viewportHeight <= 0) return currentScroll.coerceAtLeast(0)
        return when {
            rowTop < currentScroll -> rowTop.coerceAtLeast(0)
            rowBottom > currentScroll + viewportHeight ->
                (rowBottom - viewportHeight).coerceAtLeast(0)
            else -> currentScroll.coerceAtLeast(0)
        }
    }
}
