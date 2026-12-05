package com.berryqin

import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneAppLogicTest {
    @Test
    fun conversationListKeepsNewestMessagePerAddressAndSortsNewestFirst() {
        val messages = listOf(
            SmsMessageRecord(1, "+100", "старое", 1, 100),
            SmsMessageRecord(2, "+200", "другое", 1, 250),
            SmsMessageRecord(3, "+100", "новое", 1, 300)
        )

        val result = PhoneAppLogic.conversations(messages)

        assertEquals(2, result.size)
        assertEquals("+100", result[0].address)
        assertEquals("новое", result[0].preview)
        assertEquals("+200", result[1].address)
    }

    @Test
    fun threadHistoryIsFilteredAndChronological() {
        val messages = listOf(
            SmsMessageRecord(3, "+100", "третье", 1, 300),
            SmsMessageRecord(2, "+200", "чужое", 1, 200),
            SmsMessageRecord(1, "+100", "первое", 1, 100)
        )

        val result = PhoneAppLogic.thread(messages, "+100")

        assertEquals(listOf(1L, 3L), result.map { it.id })
        assertEquals(listOf("первое", "третье"), result.map { it.body })
    }

    @Test
    fun selectedRowAboveViewportScrollsUpToItsTop() {
        assertEquals(20, PhoneAppLogic.visibleScrollTarget(100, 300, 20, 70))
    }

    @Test
    fun selectedRowBelowViewportScrollsDownEnoughToShowItsBottom() {
        assertEquals(900, PhoneAppLogic.visibleScrollTarget(500, 300, 1100, 1200))
    }

    @Test
    fun visibleSelectedRowDoesNotMoveScrollPosition() {
        assertEquals(500, PhoneAppLogic.visibleScrollTarget(500, 300, 600, 680))
    }

    @Test
    fun selectionMovementClampsAtBothEndsAndHandlesEmptyLists() {
        assertEquals(0, PhoneAppLogic.moveSelection(0, 0, 1))
        assertEquals(0, PhoneAppLogic.moveSelection(0, 5, -1))
        assertEquals(4, PhoneAppLogic.moveSelection(3, 5, 1))
        assertEquals(4, PhoneAppLogic.moveSelection(99, 5, 1))
        assertEquals(0, PhoneAppLogic.moveSelection(-5, 5, -1))
    }
}
