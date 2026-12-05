package com.berryqin

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

class SettingsScreenView(
    context: Context,
    private val items: List<Pair<String, String>>,
    initialSelection: Int,
    private val onAction: (Int) -> Unit
) : LinearLayout(context) {
    private val panelColor = Color.rgb(22, 29, 39)
    private val selectedColor = Color.rgb(34, 55, 75)
    private val primary = Color.rgb(238, 243, 248)
    private val muted = Color.rgb(139, 153, 170)
    private val rows = mutableListOf<TextView>()

    init {
        orientation = VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(10))
        setBackgroundColor(Color.rgb(8, 11, 16))
        isFocusableInTouchMode = true

        addView(TextView(context).apply {
            text = "QINBERRY  /  НАСТРОЙКИ"
            setTextColor(Color.rgb(57, 169, 255))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(14))
        })

        items.forEachIndexed { index, item ->
            val row = TextView(context).apply {
                text = "${item.first}\n${item.second}"
                textSize = 13f
                setTextColor(muted)
                setPadding(dp(12), dp(12), dp(12), dp(12))
                background = ColorDrawable(panelColor)
                setOnClickListener { onAction(index) }
            }
            rows.add(row)
            addView(row, LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(7) })
        }

        addView(TextView(context).apply {
            text = "↑ ↓ ВЫБОР    OK — ОТКРЫТЬ    BACK — НАЗАД"
            setTextColor(Color.rgb(91, 220, 151))
            textSize = 9f
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        })
        setSelection(initialSelection)
    }

    fun setSelection(index: Int) {
        if (rows.isEmpty()) return
        val safe = index.coerceIn(0, rows.lastIndex)
        rows.forEachIndexed { i, row ->
            row.background = ColorDrawable(if (i == safe) selectedColor else panelColor)
            row.setTextColor(if (i == safe) primary else muted)
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
