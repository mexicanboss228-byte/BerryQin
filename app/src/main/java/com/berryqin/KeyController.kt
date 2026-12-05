package com.berryqin

import android.view.KeyEvent

enum class KeyAction {
    BACK, CALL, DIGIT, STAR, POUND, LEFT, RIGHT, UP, DOWN, OK, OTHER
}

data class KeyCommand(val action: KeyAction, val digit: Char? = null)

/** Единственная точка преобразования физических Android keyCode в команды QinBerry. */
class KeyController {
    fun map(keyCode: Int): KeyCommand = when (keyCode) {
        KeyEvent.KEYCODE_BACK -> KeyCommand(KeyAction.BACK)
        KeyEvent.KEYCODE_CALL -> KeyCommand(KeyAction.CALL)
        KeyEvent.KEYCODE_STAR -> KeyCommand(KeyAction.STAR)
        KeyEvent.KEYCODE_POUND -> KeyCommand(KeyAction.POUND)
        KeyEvent.KEYCODE_DPAD_LEFT -> KeyCommand(KeyAction.LEFT)
        KeyEvent.KEYCODE_DPAD_RIGHT -> KeyCommand(KeyAction.RIGHT)
        KeyEvent.KEYCODE_DPAD_UP -> KeyCommand(KeyAction.UP)
        KeyEvent.KEYCODE_DPAD_DOWN -> KeyCommand(KeyAction.DOWN)
        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER ->
            KeyCommand(KeyAction.OK)
        in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 ->
            KeyCommand(KeyAction.DIGIT, ('0'.code + keyCode - KeyEvent.KEYCODE_0).toChar())
        else -> KeyCommand(KeyAction.OTHER)
    }
}
