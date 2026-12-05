package com.berryqin

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

class PhoneScreenView(context: Context, number: String) : LinearLayout(context) {
    private val numberText: TextView
    private val numberColor = Color.rgb(238, 243, 248)
    private val muted = Color.rgb(139, 153, 170)
    private val backgroundColor = Color.rgb(8, 11, 16)
    private val accent = Color.rgb(91, 220, 151)

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(18), dp(18), dp(18), dp(14))
        setBackgroundColor(backgroundColor)

        addView(TextView(context).apply {
            text = "QINBERRY  /  ТЕЛЕФОН"
            setTextColor(Color.rgb(57, 169, 255))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
        })

        numberText = TextView(context).apply {
            text = number.ifEmpty { " " }
            setTextColor(numberColor)
            textSize = 34f
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.START
            setPadding(0, dp(20), 0, dp(14))
        }
        addView(numberText, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(92)))

        addView(TextView(context).apply {
            text = "CALL — ВЫЗОВ       BACK — УДАЛИТЬ"
            setTextColor(accent)
            textSize = 11f
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(4))
        }, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
    }

    fun setNumber(number: String) {
        numberText.text = number.ifEmpty { " " }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
