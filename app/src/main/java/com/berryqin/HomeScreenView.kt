package com.berryqin

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HomeScreenView(
    context: Context,
    private val apps: List<AppEntry>,
    initialSelection: Int,
    private val showLockPermissionBanner: Boolean,
    private val onEnableLockPermission: () -> Unit,
    private val onOpen: (Int) -> Unit
) : LinearLayout(context) {
    private val backgroundColor = Color.rgb(8, 11, 16)
    private val tileColor = Color.rgb(22, 29, 39)
    private val selectedColor = Color.rgb(34, 55, 75)
    private val primaryText = Color.rgb(238, 243, 248)
    private val mutedText = Color.rgb(139, 153, 170)
    private val accent = Color.rgb(57, 169, 255)
    private val success = Color.rgb(91, 220, 151)
    private val scrollView = ScrollView(context)
    private val tiles = mutableListOf<View>()
    private val labels = mutableListOf<TextView>()
    private var selected = 0

    init {
        orientation = VERTICAL
        setPadding(dp(16), dp(12), dp(16), dp(8))
        setBackgroundColor(backgroundColor)
        isFocusableInTouchMode = true

        addView(TextView(context).apply {
            text = "QINBERRY"
            setTextColor(accent)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(7))
        })

        addView(TextView(context).apply {
            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            setTextColor(primaryText)
            textSize = 34f
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        })

        addView(TextView(context).apply {
            text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
            setTextColor(mutedText)
            textSize = 12f
            setPadding(0, 0, 0, dp(8))
        })

        scrollView.isFillViewport = true
        val grid = GridLayout(context).apply {
            columnCount = 3
            alignmentMode = GridLayout.ALIGN_BOUNDS
            useDefaultMargins = false
        }

        apps.forEachIndexed { index, app ->
            val tile = LinearLayout(context).apply {
                orientation = VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(7), dp(4), dp(6))
                background = ColorDrawable(tileColor)
                isFocusable = false
                setOnClickListener { onOpen(index) }
            }
            val icon = ImageView(context).apply {
                setImageDrawable(app.icon)
                scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = app.title
            }
            tile.addView(icon, LinearLayout.LayoutParams(dp(44), dp(44)))
            val title = TextView(context).apply {
                text = app.title
                setTextColor(mutedText)
                textSize = 10f
                gravity = Gravity.CENTER
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, dp(3), 0, 0)
            }
            tile.addView(title)
            labels.add(title)

            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = dp(82)
                columnSpec = GridLayout.spec(index % 3, 1f)
                rowSpec = GridLayout.spec(index / 3)
                setMargins(dp(3), dp(3), dp(3), dp(3))
            }
            grid.addView(tile, params)
            tiles.add(tile)
        }

        scrollView.addView(grid)
        addView(scrollView, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        if (showLockPermissionBanner) {
            addView(TextView(context).apply {
                text = "ВКЛЮЧИТЬ БЛОКИРОВКУ QINBERRY"
                setTextColor(primaryText)
                textSize = 11f
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(10), dp(8), dp(10))
                background = ColorDrawable(selectedColor)
                setOnClickListener { onEnableLockPermission() }
            }, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }

        addView(TextView(context).apply {
            text = "ДЖОЙСТИК — НАВИГАЦИЯ     OK — ОТКРЫТЬ"
            setTextColor(success)
            textSize = 9f
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, 0)
        })

        setSelection(initialSelection)
    }

    fun setSelection(index: Int) {
        if (apps.isEmpty()) {
            selected = 0
            return
        }
        selected = index.coerceIn(0, apps.lastIndex)
        tiles.forEachIndexed { tileIndex, tile ->
            tile.background = ColorDrawable(if (tileIndex == selected) selectedColor else tileColor)
            labels[tileIndex].setTextColor(if (tileIndex == selected) primaryText else mutedText)
        }
        val tile = tiles.getOrNull(selected) ?: return
        scrollView.post {
            val top = tile.top
            val bottom = top + tile.height
            val visibleTop = scrollView.scrollY
            val visibleBottom = visibleTop + scrollView.height
            when {
                top < visibleTop -> scrollView.smoothScrollTo(0, top)
                bottom > visibleBottom -> scrollView.smoothScrollTo(0, bottom - scrollView.height)
            }
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
