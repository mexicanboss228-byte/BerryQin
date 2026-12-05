package com.berryqin

import org.junit.Assert.assertEquals
import org.junit.Test

class AppGridNavigatorTest {
    private val navigator = AppGridNavigator(columns = 3)

    @Test
    fun emptyGridStaysAtZero() {
        assertEquals(0, navigator.move(0, 0, KeyAction.RIGHT))
    }

    @Test
    fun horizontalMovementAdvancesAcrossRows() {
        assertEquals(1, navigator.move(0, 9, KeyAction.RIGHT))
        assertEquals(3, navigator.move(2, 9, KeyAction.RIGHT))
        assertEquals(2, navigator.move(3, 9, KeyAction.LEFT))
    }

    @Test
    fun verticalMovementPreservesColumn() {
        assertEquals(4, navigator.move(1, 9, KeyAction.DOWN))
        assertEquals(1, navigator.move(4, 9, KeyAction.UP))
    }

    @Test
    fun incompleteLastRowClampsToLastAvailableApp() {
        assertEquals(6, navigator.move(4, 7, KeyAction.DOWN))
        assertEquals(3, navigator.move(6, 7, KeyAction.UP))
    }

    @Test
    fun navigationNeverLeavesListBounds() {
        assertEquals(0, navigator.move(-20, 7, KeyAction.LEFT))
        assertEquals(6, navigator.move(99, 7, KeyAction.RIGHT))
        assertEquals(6, navigator.move(6, 7, KeyAction.DOWN))
        assertEquals(0, navigator.move(0, 7, KeyAction.UP))
    }
}
