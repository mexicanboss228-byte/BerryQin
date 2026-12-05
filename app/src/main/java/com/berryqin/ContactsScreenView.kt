package com.berryqin

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class ContactsScreenView(
    context: Context,
    private val contacts: List<ContactEntry>,
    initialSelection: Int,
    private val onSelect: (Int) -> Unit
) : LinearLayout(context) {
    private val backgroundColor = Color.rgb(8, 11, 16)
    private val panelColor = Color.rgb(22, 29, 39)
    private val selectedColor = Color.rgb(34, 55, 75)
    private val textColor = Color.rgb(238, 243, 248)
    private val mutedColor = Color.rgb(139, 153, 170)
    private val rows = mutableListOf<TextView>()
    private val scrollView = ScrollView(context)

    init {
        orientation = VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(10))
        setBackgroundColor(backgroundColor)
        isFocusableInTouchMode = true

        addView(TextView(context).apply {
            text = "QINBERRY  /  КОНТАКТЫ"
            setTextColor(Color.rgb(57, 169, 255))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(12))
        })

        val list = LinearLayout(context).apply { orientation = VERTICAL }
        if (contacts.isEmpty()) {
            list.addView(TextView(context).apply {
                text = "Контактов с номерами не найдено"
                setTextColor(mutedColor)
                textSize = 14f
                setPadding(dp(8), dp(18), dp(8), dp(18))
            })
        } else {
            contacts.forEachIndexed { index, contact ->
                val row = TextView(context).apply {
                    text = "${contact.name}\n${contact.phoneNumber}"
                    setTextColor(mutedColor)
                    textSize = 14f
                    setPadding(dp(12), dp(9), dp(12), dp(9))
                    background = ColorDrawable(panelColor)
                    setOnClickListener { onSelect(index) }
                }
                rows.add(row)
                list.addView(row, LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(4) })
            }
        }
        scrollView.addView(list)
        addView(scrollView, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        addView(TextView(context).apply {
            text = "↑ ↓ ВЫБОР    OK — НАБРАТЬ    BACK — НАЗАД"
            setTextColor(Color.rgb(91, 220, 151))
            textSize = 9f
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        })

        setSelection(initialSelection)
    }

    fun setSelection(index: Int) {
        if (rows.isEmpty()) return
        val safeIndex = index.coerceIn(0, rows.lastIndex)
        rows.forEachIndexed { i, row ->
            row.background = ColorDrawable(if (i == safeIndex) selectedColor else panelColor)
            row.setTextColor(if (i == safeIndex) textColor else mutedColor)
        }
        val row = rows[safeIndex]
        scrollView.post {
            val top = row.top
            val bottom = top + row.height
            if (top < scrollView.scrollY) scrollView.smoothScrollTo(0, top)
            else if (bottom > scrollView.scrollY + scrollView.height) {
                scrollView.smoothScrollTo(0, bottom - scrollView.height)
            }
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
