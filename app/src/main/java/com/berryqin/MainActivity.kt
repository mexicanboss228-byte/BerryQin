package com.berryqin

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val bg = Color.rgb(8, 11, 16)
    private val panel = Color.rgb(18, 24, 33)
    private val white = Color.rgb(238, 243, 248)
    private val muted = Color.rgb(139, 153, 170)
    private val blue = Color.rgb(57, 169, 255)
    private val green = Color.rgb(91, 220, 151)

    private enum class Screen { HOME, APPS, PHONE, SEARCH }
    private var screen = Screen.HOME
    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private val entries = mutableListOf<AppEntry>()
    private val rows = mutableListOf<TextView>()
    private var selected = 0
    private var phoneNumber = ""
    private var searchDigits = ""
    private var searchResults = listOf<AppEntry>()

    private data class AppEntry(val title: String, val intent: Intent)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        loadApps()
        renderHome()
    }

    override fun onResume() {
        super.onResume()
        if (screen == Screen.HOME || screen == Screen.APPS) {
            loadApps()
            if (screen == Screen.HOME) renderHome() else renderApps()
        }
    }

    private fun loadApps() {
        entries.clear()
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(launcher, 0)
            .sortedBy { it.loadLabel(packageManager).toString().lowercase(Locale.getDefault()) }
        for (info in apps) {
            val name = info.loadLabel(packageManager).toString()
            val launch = packageManager.getLaunchIntentForPackage(info.activityInfo.packageName) ?: continue
            if (entries.none { it.title.equals(name, true) }) entries.add(AppEntry(name, launch))
        }
        if (selected >= entries.size) selected = (entries.size - 1).coerceAtLeast(0)
    }

    private fun base(title: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(12))
            setBackgroundColor(bg)
            isFocusableInTouchMode = true
        }
        root.addView(TextView(this).apply {
            text = "QINBERRY  /  $title"
            setTextColor(blue)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(14))
        })
    }

    private fun label(text: String, size: Float = 13f, color: Int = muted) {
        root.addView(TextView(this).apply {
            this.text = text
            setTextColor(color)
            textSize = size
            setPadding(0, dp(7), 0, dp(7))
        })
    }

    private fun finishScreen() {
        setContentView(root)
        root.requestFocus()
    }

    private fun renderHome() {
        screen = Screen.HOME
        base("HOME")
        label(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()), 42f, white)
        label(SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()))
        label("●  ГОТОВ К РАБОТЕ     ${entries.size} ПРИЛОЖЕНИЙ", 10f, green)
        label("ЦИФРЫ — ПОИСК T9   •   CALL — ТЕЛЕФОН", 10f)
        label("OK — ПРИЛОЖЕНИЯ   •   BACK — НАЗАД", 10f)
        finishScreen()
    }

    private fun renderApps() {
        screen = Screen.APPS
        base("ПРИЛОЖЕНИЯ")
        rows.clear()
        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        entries.forEachIndexed { index, entry ->
            val row = TextView(this).apply {
                text = (if (index == selected) "›  " else "   ") + entry.title
                textSize = 16f
                setTextColor(if (index == selected) white else muted)
                setPadding(dp(12), dp(12), dp(12), dp(12))
                setBackgroundColor(if (index == selected) panel else bg)
                rows.add(this)
            }
            list.addView(row)
        }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        label("↑ ↓ ВЫБОР    OK ОТКРЫТЬ    BACK НАЗАД", 10f)
        finishScreen()
    }

    private fun refreshAppSelection() {
        rows.forEachIndexed { i, row ->
            row.text = (if (i == selected) "›  " else "   ") + entries[i].title
            row.setTextColor(if (i == selected) white else muted)
            row.setBackgroundColor(if (i == selected) panel else bg)
        }
        rows.getOrNull(selected)?.let { row ->
            (row.parent?.parent as? ScrollView)?.smoothScrollTo(0, row.top)
        }
    }

    private fun renderPhone() {
        screen = Screen.PHONE
        base("ТЕЛЕФОН")
        label(if (phoneNumber.isEmpty()) "Введите номер" else phoneNumber, 28f, white)
        label("1       2 ABC     3 DEF", 18f, white)
        label("4 GHI   5 JKL     6 MNO", 18f, white)
        label("7 PQRS  8 TUV     9 WXYZ", 18f, white)
        label("*       0          #", 18f, white)
        label("CALL — ВЫЗОВ    BACK — УДАЛИТЬ / НАЗАД", 10f, green)
        finishScreen()
    }

    private fun renderSearch() {
        screen = Screen.SEARCH
        searchResults = if (searchDigits.isEmpty()) entries else entries.filter {
            t9(it.title).contains(searchDigits)
        }
        selected = selected.coerceIn(0, (searchResults.size - 1).coerceAtLeast(0))
        base("ПОИСК T9")
        label("ЦИФРЫ: $searchDigits", 28f, white)
        label("Найдено: ${searchResults.size}", 11f, green)
        rows.clear()
        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        searchResults.take(30).forEachIndexed { i, entry ->
            val row = TextView(this).apply {
                text = (if (i == selected) "›  " else "   ") + entry.title
                textSize = 16f
                setTextColor(if (i == selected) white else muted)
                setPadding(dp(10), dp(8), dp(10), dp(8))
                setBackgroundColor(if (i == selected) panel else bg)
                rows.add(this)
            }
            list.addView(row)
        }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        label("OK — ОТКРЫТЬ   BACK — УДАЛИТЬ ЦИФРУ / ВЫХОД", 10f)
        finishScreen()
    }

    private fun t9(value: String): String {
        val map = mapOf(
            'a' to '2','b' to '2','c' to '2','d' to '3','e' to '3','f' to '3',
            'g' to '4','h' to '4','i' to '4','j' to '5','k' to '5','l' to '5',
            'm' to '6','n' to '6','o' to '6','p' to '7','q' to '7','r' to '7','s' to '7',
            't' to '8','u' to '8','v' to '8','w' to '9','x' to '9','y' to '9','z' to '9'
        )
        val russian = mapOf(
            'а' to '2','б' to '2','в' to '2','г' to '2',
            'д' to '3','е' to '3','ё' to '3','ж' to '3','з' to '3',
            'и' to '4','й' to '4','к' to '4','л' to '4',
            'м' to '5','н' to '5','о' to '5','п' to '5',
            'р' to '6','с' to '6','т' to '6','у' to '6',
            'ф' to '7','х' to '7','ц' to '7','ч' to '7',
            'ш' to '8','щ' to '8','ъ' to '8','ы' to '8',
            'ь' to '9','э' to '9','ю' to '9','я' to '9'
        )
        return value.lowercase(Locale.ROOT).mapNotNull { map[it] ?: russian[it] }.joinToString("")
    }

    private fun openSelected(list: List<AppEntry>) {
        if (list.isEmpty() || selected !in list.indices) return
        try { startActivity(list[selected].intent) }
        catch (_: Exception) { Toast.makeText(this, "Не удалось открыть приложение", Toast.LENGTH_SHORT).show() }
    }

    private fun makeCall() {
        if (phoneNumber.isBlank()) return
        val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$phoneNumber"))
        if (checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            try { startActivity(intent) } catch (_: Exception) {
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
        when (keyCode) {
            KeyEvent.KEYCODE_BACK -> {
                when (screen) {
                    Screen.PHONE -> { if (phoneNumber.isNotEmpty()) { phoneNumber = phoneNumber.dropLast(1); renderPhone() } else renderHome() }
                    Screen.SEARCH -> { if (searchDigits.isNotEmpty()) { searchDigits = searchDigits.dropLast(1); renderSearch() } else renderHome() }
                    Screen.APPS -> renderHome()
                    Screen.HOME -> return super.onKeyDown(keyCode, event)
                }
                return true
            }
            KeyEvent.KEYCODE_CALL -> { if (screen != Screen.PHONE) { phoneNumber = ""; renderPhone() } else makeCall(); return true }
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                val count = when (screen) { Screen.APPS -> entries.size; Screen.SEARCH -> searchResults.size; else -> 0 }
                if (count > 0) { selected = (selected + 1).coerceAtMost(count - 1); if (screen == Screen.APPS) refreshAppSelection() else renderSearch() }
                return true
            }
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_LEFT -> {
                val count = when (screen) { Screen.APPS -> entries.size; Screen.SEARCH -> searchResults.size; else -> 0 }
                if (count > 0) { selected = (selected - 1).coerceAtLeast(0); if (screen == Screen.APPS) refreshAppSelection() else renderSearch() }
                return true
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                when (screen) {
                    Screen.HOME -> { selected = 0; renderApps() }
                    Screen.APPS -> openSelected(entries)
                    Screen.SEARCH -> openSelected(searchResults)
                    Screen.PHONE -> makeCall()
                }
                return true
            }
            in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> {
                val digit = (keyCode - KeyEvent.KEYCODE_0).toString()
                when (screen) {
                    Screen.PHONE -> { phoneNumber += digit; renderPhone() }
                    Screen.HOME, Screen.APPS -> { searchDigits = digit; selected = 0; renderSearch() }
                    Screen.SEARCH -> { searchDigits += digit; selected = 0; renderSearch() }
                }
                return true
            }
            KeyEvent.KEYCODE_STAR, KeyEvent.KEYCODE_POUND -> {
                if (screen == Screen.PHONE) { phoneNumber += if (keyCode == KeyEvent.KEYCODE_STAR) "*" else "#" ; renderPhone() }
                else if (screen == Screen.SEARCH) { searchDigits = ""; renderSearch() }
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
