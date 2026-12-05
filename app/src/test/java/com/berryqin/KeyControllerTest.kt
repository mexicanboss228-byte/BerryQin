package com.berryqin

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class KeyControllerTest {
    private val controller = KeyController()

    @Test
    fun mapsDirectionalKeys() {
        assertEquals(KeyAction.LEFT, controller.map(KeyEvent.KEYCODE_DPAD_LEFT).action)
        assertEquals(KeyAction.RIGHT, controller.map(KeyEvent.KEYCODE_DPAD_RIGHT).action)
        assertEquals(KeyAction.UP, controller.map(KeyEvent.KEYCODE_DPAD_UP).action)
        assertEquals(KeyAction.DOWN, controller.map(KeyEvent.KEYCODE_DPAD_DOWN).action)
    }

    @Test
    fun mapsCenterVariantsToSingleOkAction() {
        assertEquals(KeyAction.OK, controller.map(KeyEvent.KEYCODE_DPAD_CENTER).action)
        assertEquals(KeyAction.OK, controller.map(KeyEvent.KEYCODE_ENTER).action)
        assertEquals(KeyAction.OK, controller.map(KeyEvent.KEYCODE_NUMPAD_ENTER).action)
    }

    @Test
    fun mapsHardwareCallBackAndSpecialKeys() {
        assertEquals(KeyAction.CALL, controller.map(KeyEvent.KEYCODE_CALL).action)
        assertEquals(KeyAction.BACK, controller.map(KeyEvent.KEYCODE_BACK).action)
        assertEquals(KeyAction.STAR, controller.map(KeyEvent.KEYCODE_STAR).action)
        assertEquals(KeyAction.POUND, controller.map(KeyEvent.KEYCODE_POUND).action)
    }

    @Test
    fun mapsAllNumericKeysToTheirDigits() {
        for (digit in 0..9) {
            val command = controller.map(KeyEvent.KEYCODE_0 + digit)
            assertEquals(KeyAction.DIGIT, command.action)
            assertEquals(('0'.code + digit).toChar(), command.digit)
        }
    }
}
