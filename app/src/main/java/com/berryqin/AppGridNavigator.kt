package com.berryqin

/** Навигация по сетке приложений. Вертикальное движение сохраняет колонку. */
class AppGridNavigator(
    private val columns: Int = 3
) {
    init { require(columns > 0) }

    fun move(current: Int, count: Int, direction: KeyAction): Int {
        if (count <= 0) return 0
        val index = current.coerceIn(0, count - 1)
        val row = index / columns
        val column = index % columns
        val lastRow = (count - 1) / columns
        val next = when (direction) {
            KeyAction.LEFT -> if (column > 0) index - 1 else if (row > 0) (row - 1) * columns + (columns - 1) else index
            KeyAction.RIGHT -> if (column < columns - 1 && index + 1 < count) index + 1
                else if (index + 1 < count) index + 1 else index
            KeyAction.UP -> if (row > 0) ((row - 1) * columns + column).coerceAtMost(count - 1) else index
            KeyAction.DOWN -> if (row < lastRow) ((row + 1) * columns + column).coerceAtMost(count - 1) else index
            else -> index
        }
        return next.coerceIn(0, count - 1)
    }
}
