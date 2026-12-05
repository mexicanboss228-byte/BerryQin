package com.berryqin

import android.app.Activity
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val screenBackground = Color.rgb(8, 11, 16)
    private val panel = Color.rgb(18, 24, 33)
    private val white = Color.rgb(238, 243, 248)
    private val muted = Color.rgb(139, 153, 170)
    private val blue = Color.rgb(57, 169, 255)
    private val green = Color.rgb(91, 220, 151)

    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private var selected = 0
    private val entries = mutableListOf<AppEntry>()
    private val appRows = mutableListOf<TextView>()
    private lateinit var appScroll: android.widget.ScrollView
    private val diagnosticMode = true
    private lateinit var diagnosticLast: TextView
    private lateinit var diagnosticLog: TextView
    private val diagnosticEvents = mutableListOf<String>()

    private data class AppEntry(val title: String, val intent: Intent)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = screenBackground
        window.navigationBarColor = screenBackground
        loadApps()
        if (diagnosticMode) renderDiagnostic() else render()
    }

    override fun onResume() {
        super.onResume()
        if (::root.isInitialized) {
            if (diagnosticMode) renderDiagnostic() else {
                loadApps()
                render()
            }
        }
    }

    private fun renderDiagnostic() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(14))
            setBackgroundColor(screenBackground)
            isFocusableInTouchMode = true
        }
        root.addView(TextView(this).apply {
            text = "QINBERRY / ДИАГНОСТИКА"
            setTextColor(blue)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = "Нажимай физические кнопки по одной. Здесь отображаются события, полученные Android."
            setTextColor(muted)
            textSize = 13f
            setPadding(0, dp(12), 0, dp(18))
        })
        root.addView(TextView(this).apply {
            text = "ПОСЛЕДНЯЯ КНОПКА"
            setTextColor(muted)
            textSize = 10f
        })
        diagnosticLast = TextView(this).apply {
            text = "Пока нет нажатий"
            setTextColor(green)
            textSize = 20f
            setPadding(0, dp(8), 0, dp(18))
        }
        root.addView(diagnosticLast)
        root.addView(TextView(this).apply {
            text = "ЖУРНАЛ СОБЫТИЙ"
            setTextColor(muted)
            textSize = 10f
        })
        diagnosticLog = TextView(this).apply {
            text = "Ожидаю нажатия…"
            setTextColor(white)
            textSize = 13f
            setPadding(0, dp(8), 0, dp(12))
        }
        root.addView(diagnosticLog)
        root.addView(TextView(this).apply {
            text = "Проверь: джойстик во все стороны и OK, обе верхние кнопки, вызов, отбой, 0–9, * и #."
            setTextColor(muted)
            textSize = 12f
            setPadding(0, dp(12), 0, 0)
        })
        setContentView(root)
        root.requestFocus()
    }

    private fun recordKey(action: String, keyCode: Int, event: KeyEvent?): Boolean {
        val keyName = KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
        val scan = event?.scanCode ?: 0
        val line = "$action  $keyName  (код $keyCode, scan $scan)"
        diagnosticLast.text = "$keyName\nКод: $keyCode   Scan: $scan"
        diagnosticEvents.add(0, line)
        if (diagnosticEvents.size > 12) diagnosticEvents.removeAt(diagnosticEvents.lastIndex)
        diagnosticLog.text = diagnosticEvents.joinToString("\n")
        return true
    }

    private fun loadApps() {
        entries.clear()
        addSystemEntry("Телефон", Intent(Intent.ACTION_DIAL))
        addSystemEntry("Контакты", Intent(Intent.ACTION_VIEW).setType("vnd.android.cursor.dir/contact"))
        addSystemEntry("Сообщения", Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.APP_MESSAGING"))
        addSystemEntry("Настройки", Intent(android.provider.Settings.ACTION_SETTINGS))

        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps: List<ResolveInfo> = packageManager.queryIntentActivities(launcher, 0)
            .sortedBy { it.loadLabel(packageManager).toString().lowercase(Locale.getDefault()) }

        for (info in apps) {
            val name = info.loadLabel(packageManager).toString()
            val launchIntent = packageManager.getLaunchIntentForPackage(info.activityInfo.packageName) ?: continue
            if (entries.none { it.title == name }) entries.add(AppEntry(name, launchIntent))
        }
        if (selected >= entries.size) selected = (entries.size - 1).coerceAtLeast(0)
    }

    private fun addSystemEntry(title: String, intent: Intent) {
        val resolved = intent.resolveActivity(packageManager) ?: return
        val launch = Intent(intent).setClassName(resolved.packageName, resolved.className)
        if (entries.none { it.title == title }) entries.add(AppEntry(title, launch))
    }

    private fun render() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(12))
            setBackgroundColor(screenBackground)
            isFocusableInTouchMode = true
        }

        root.addView(TextView(this).apply {
            text = "QINBERRY"
            setTextColor(blue)
            textSize = 13f
            letterSpacing = 0.22f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        })

        root.addView(TextView(this).apply {
            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            setTextColor(white)
            textSize = 42f
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            setPadding(0, dp(5), 0, 0)
        })

        root.addView(TextView(this).apply {
            text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
            setTextColor(muted)
            textSize = 13f
            setPadding(0, 0, 0, dp(12))
        })

        status = TextView(this).apply {
            text = "●  ГОТОВ К РАБОТЕ     ${entries.size} ПРИЛОЖЕНИЙ"
            setTextColor(green)
            textSize = 10f
            setPadding(dp(10), dp(9), dp(10), dp(9))
            setBackgroundColor(panel)
        }
        root.addView(status)

        root.addView(TextView(this).apply {
            text = "  ПРИЛОЖЕНИЯ"
            setTextColor(muted)
            textSize = 10f
            letterSpacing = 0.12f
            setPadding(0, dp(18), 0, dp(8))
        })

        appRows.clear()
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        appScroll = android.widget.ScrollView(this).apply {
            isFillViewport = true
            isSmoothScrollingEnabled = true
            addView(list)
        }
        root.addView(appScroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        entries.forEachIndexed { index, entry ->
            val row = TextView(this).apply {
                text = (if (index == selected) "›  " else "   ") + entry.title
                textSize = 16f
                setTextColor(if (index == selected) white else muted)
                setPadding(dp(12), dp(13), dp(12), dp(13))
                setBackgroundColor(if (index == selected) panel else screenBackground)
                appRows.add(this)
                setOnClickListener {
                    selected = index
                    updateSelection()
                    launchSelected()
                }
            }
            list.addView(row, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(3) })
        }

        root.addView(TextView(this).apply {
            text = "↑ ↓ НАВИГАЦИЯ     OK ОТКРЫТЬ"
            setTextColor(muted)
            textSize = 9f
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(2))
        })

        setContentView(root)
        root.requestFocus()
    }

    private fun updateSelection() {
        appRows.forEachIndexed { index, row ->
            val entry = entries[index]
            row.text = (if (index == selected) "›  " else "   ") + entry.title
            row.setTextColor(if (index == selected) white else muted)
            row.setBackgroundColor(if (index == selected) panel else screenBackground)
        }
        if (selected in appRows.indices) {
            val row = appRows[selected]
            appScroll.post {
                val rowTop = row.top
                val rowBottom = row.bottom
                val visibleTop = appScroll.scrollY
                val visibleBottom = visibleTop + appScroll.height
                when {
                    rowTop < visibleTop -> appScroll.smoothScrollTo(0, rowTop)
                    rowBottom > visibleBottom -> appScroll.smoothScrollTo(0, rowBottom - appScroll.height)
                }
            }
        }
    }

    private fun launchSelected() {
        if (entries.isEmpty()) return
        try {
            startActivity(entries[selected].intent)
        } catch (_: Exception) {
            status.text = "ПРИЛОЖЕНИЕ НЕ УДАЛОСЬ ОТКРЫТЬ"
            status.setTextColor(Color.RED)
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (diagnosticMode) return recordKey("DOWN", keyCode, event)
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (entries.isNotEmpty()) selected = (selected + 1).coerceAtMost(entries.lastIndex)
                updateSelection()
                return true
            }
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_LEFT -> {
                selected = (selected - 1).coerceAtLeast(0)
                updateSelection()
                return true
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                launchSelected()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (diagnosticMode) return recordKey("UP", keyCode, event)
        return super.onKeyUp(keyCode, event)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
