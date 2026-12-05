package com.berryqin

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val bg = Color.rgb(8, 11, 16)
    private val panel = Color.rgb(22, 29, 39)
    private val selectedPanel = Color.rgb(34, 55, 75)
    private val white = Color.rgb(238, 243, 248)
    private val muted = Color.rgb(139, 153, 170)
    private val blue = Color.rgb(57, 169, 255)
    private val green = Color.rgb(91, 220, 151)

    private enum class Screen { HOME, PHONE, LOCKED }
    private var screen = Screen.HOME
    private lateinit var root: LinearLayout
    private lateinit var numberView: TextView
    private val entries = mutableListOf<AppEntry>()
    private val appTiles = mutableListOf<View>()
    private lateinit var appScroll: ScrollView
    private var locked = false
    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) locked = true
        }
    }
    private var selected = 0
    private var phoneNumber = ""

    private data class AppEntry(val title: String, val intent: Intent, val icon: android.graphics.drawable.Drawable)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyDarkWindow()
        registerReceiver(screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF))
        loadApps()
        renderHome()
    }

    override fun onDestroy() {
        try { unregisterReceiver(screenOffReceiver) } catch (_: Exception) {}
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        applyDarkWindow()
        if (locked) {
            renderLock()
        } else if (screen == Screen.HOME) {
            loadApps()
            renderHome()
        }
    }

    private fun applyDarkWindow() {
        window.setBackgroundDrawable(ColorDrawable(bg))
        window.statusBarColor = bg
        window.navigationBarColor = Color.rgb(4, 6, 10)
        window.decorView.setBackgroundColor(bg)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = 0
    }

    private fun loadApps() {
        entries.clear()
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(launcher, 0)
            .sortedBy { it.loadLabel(packageManager).toString().lowercase(Locale.getDefault()) }
        for (info in apps) {
            val name = info.loadLabel(packageManager).toString()
            val launch = packageManager.getLaunchIntentForPackage(info.activityInfo.packageName) ?: continue
            if (entries.none { it.title.equals(name, true) }) {
                entries.add(AppEntry(name, launch, info.loadIcon(packageManager)))
            }
        }
        selected = selected.coerceIn(0, (entries.size - 1).coerceAtLeast(0))
    }

    private fun createBase(title: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(8))
            setBackgroundColor(bg)
            isFocusableInTouchMode = true
        }
        root.addView(TextView(this).apply {
            text = "QINBERRY  /  $title"
            setTextColor(blue)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(8))
        })
    }

    private fun renderHome() {
        screen = Screen.HOME
        createBase("HOME")
        root.addView(TextView(this).apply {
            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            setTextColor(white)
            textSize = 34f
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            setPadding(0, 0, 0, dp(1))
        })
        root.addView(TextView(this).apply {
            text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
            setTextColor(muted)
            textSize = 12f
            setPadding(0, 0, 0, dp(10))
        })
        appScroll = ScrollView(this).apply { isFillViewport = true }
        val grid = GridLayout(this).apply {
            columnCount = 3
            alignmentMode = GridLayout.ALIGN_BOUNDS
            useDefaultMargins = false
        }
        appTiles.clear()
        entries.forEachIndexed { index, app ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(5), dp(9), dp(5), dp(8))
                background = ColorDrawable(if (index == selected) selectedPanel else panel)
                isFocusable = false
            }
            val icon = ImageView(this).apply {
                setImageDrawable(app.icon)
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            tile.addView(icon, LinearLayout.LayoutParams(dp(42), dp(42)))
            tile.addView(TextView(this).apply {
                text = app.title
                setTextColor(if (index == selected) white else muted)
                textSize = 10f
                gravity = Gravity.CENTER
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(0, dp(4), 0, 0)
            })
            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = dp(84)
                columnSpec = GridLayout.spec(index % 3, 1f)
                rowSpec = GridLayout.spec(index / 3)
                setMargins(dp(3), dp(3), dp(3), dp(3))
            }
            grid.addView(tile, params)
            appTiles.add(tile)
        }
        appScroll.addView(grid)
        root.addView(appScroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(TextView(this).apply {
            text = "← ↑ ↓ →  НАВИГАЦИЯ     OK  ОТКРЫТЬ     CALL  ТЕЛЕФОН"
            setTextColor(green)
            textSize = 9f
            setPadding(0, dp(6), 0, 0)
        })
        setContentView(root)
        root.requestFocus()
    }

    private fun updateGridSelection() {
        appTiles.forEachIndexed { index, tile ->
            tile.background = ColorDrawable(if (index == selected) selectedPanel else panel)
            val label = (tile as LinearLayout).getChildAt(1) as TextView
            label.setTextColor(if (index == selected) white else muted)
        }
        appTiles.getOrNull(selected)?.let { tile ->
            appScroll.post {
                val top = tile.top
                val bottom = top + tile.height
                if (top < appScroll.scrollY) appScroll.smoothScrollTo(0, top)
                else if (bottom > appScroll.scrollY + appScroll.height) appScroll.smoothScrollTo(0, bottom - appScroll.height)
            }
        }
    }

    private fun openSelectedApp() {
        val app = entries.getOrNull(selected) ?: return
        try {
            startActivity(app.intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Не удалось открыть приложение", Toast.LENGTH_SHORT).show()
        }
    }

    private fun renderPhone() {
        screen = Screen.PHONE
        createBase("ТЕЛЕФОН")
        numberView = TextView(this).apply {
            text = phoneNumber.ifEmpty { " " }
            setTextColor(white)
            textSize = 30f
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            gravity = Gravity.CENTER
            maxLines = 1
            setPadding(0, dp(12), 0, dp(18))
        }
        root.addView(numberView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(68)))
        root.addView(View(this), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(TextView(this).apply {
            text = "CALL  —  ВЫЗОВ       BACK  —  УДАЛИТЬ"
            setTextColor(green)
            textSize = 11f
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(4))
        })
        setContentView(root)
        root.requestFocus()
    }

    private fun renderLock() {
        screen = Screen.LOCKED
        createBase("ЗАБЛОКИРОВАНО")
        root.gravity = Gravity.CENTER
        root.addView(TextView(this).apply {
            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            setTextColor(white)
            textSize = 52f
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(90)))
        root.addView(TextView(this).apply {
            text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
            setTextColor(muted)
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(36))
        })
        root.addView(TextView(this).apply {
            text = "НАЖМИТЕ  *  ДЛЯ РАЗБЛОКИРОВКИ"
            setTextColor(green)
            textSize = 13f
            gravity = Gravity.CENTER
        })
        setContentView(root)
        root.requestFocus()
    }

    private fun updatePhoneNumber() {
        if (::numberView.isInitialized) numberView.text = phoneNumber.ifEmpty { " " }
    }

    private fun makeCall() {
        if (phoneNumber.isBlank()) return
        val callIntent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$phoneNumber"))
        if (checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            try {
                startActivity(callIntent)
            } catch (_: Exception) {
                startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber")))
            }
        } else {
            requestPermissions(arrayOf(Manifest.permission.CALL_PHONE), 41)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        if (requestCode == 41 && results.isNotEmpty() && results[0] == PackageManager.PERMISSION_GRANTED) makeCall()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (locked || screen == Screen.LOCKED) {
            if (keyCode == KeyEvent.KEYCODE_STAR) {
                locked = false
                loadApps()
                renderHome()
            }
            return true
        }
        if (screen == Screen.PHONE) {
            when (keyCode) {
                KeyEvent.KEYCODE_BACK -> {
                    if (phoneNumber.isNotEmpty()) {
                        phoneNumber = phoneNumber.dropLast(1)
                        updatePhoneNumber()
                    } else renderHome()
                    return true
                }
                KeyEvent.KEYCODE_CALL -> { makeCall(); return true }
                in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> {
                    phoneNumber += (keyCode - KeyEvent.KEYCODE_0).toString()
                    updatePhoneNumber()
                    return true
                }
                KeyEvent.KEYCODE_STAR -> { phoneNumber += "*"; updatePhoneNumber(); return true }
                KeyEvent.KEYCODE_POUND -> { phoneNumber += "#"; updatePhoneNumber(); return true }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> { makeCall(); return true }
            }
        } else {
            when (keyCode) {
                KeyEvent.KEYCODE_BACK -> return super.onKeyDown(keyCode, event)
                KeyEvent.KEYCODE_CALL -> { phoneNumber = ""; renderPhone(); return true }
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    if (selected % 3 > 0) selected--
                    updateGridSelection()
                    return true
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    if (selected % 3 < 2 && selected + 1 < entries.size) selected++
                    updateGridSelection()
                    return true
                }
                KeyEvent.KEYCODE_DPAD_UP -> {
                    selected = (selected - 3).coerceAtLeast(0)
                    updateGridSelection()
                    return true
                }
                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    selected = (selected + 3).coerceAtMost((entries.size - 1).coerceAtLeast(0))
                    updateGridSelection()
                    return true
                }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                    openSelectedApp()
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
