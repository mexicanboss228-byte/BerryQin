package com.berryqin

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LockScreenView(context: Context) : LinearLayout(context) {
    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        setPadding(dp(18), dp(18), dp(18), dp(18))
        setBackgroundColor(Color.rgb(8, 11, 16))

        addView(TextView(context).apply {
            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            setTextColor(Color.rgb(238, 243, 248))
            textSize = 52f
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        }, LayoutParams(LayoutParams.MATCH_PARENT, dp(92)))

        addView(TextView(context).apply {
            text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
            setTextColor(Color.rgb(139, 153, 170))
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(38))
        })

        addView(TextView(context).apply {
            text = "НАЖМИТЕ  *  ДЛЯ РАЗБЛОКИРОВКИ"
            setTextColor(Color.rgb(91, 220, 151))
            textSize = 13f
            gravity = Gravity.CENTER
        })
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
