package com.berryqin

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.telephony.SmsManager
import android.view.Gravity
import android.view.KeyEvent
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.provider.CallLog
import android.provider.Telephony
import android.net.Uri
import android.content.Intent
import android.widget.Toast

class PhoneAppActivity : Activity() {
    private enum class Page { MENU, CALLS, MESSAGES, THREAD, COMPOSE, DIAL }
    private var page = Page.MENU
    private var selected = 0
    private var number = ""
    private var threadAddress = ""
    private val rows = mutableListOf<TextView>()
    private lateinit var root: LinearLayout
    private val bg = Color.rgb(8, 11, 16)
    private val panel = Color.rgb(22, 29, 39)
    private val active = Color.rgb(34, 55, 75)
    private val foregroundColor = Color.rgb(238, 243, 248)
    private val muted = Color.rgb(139, 153, 170)
    private val green = Color.rgb(91, 220, 151)
    private val keyController = KeyController()
    private var entries: List<Pair<String, String>> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = Color.rgb(4, 6, 10)
        renderMenu()
    }

    private fun base(title: String) {
        rows.clear()
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(10))
            setBackgroundColor(bg)
            isFocusableInTouchMode = true
        }
        root.addView(TextView(this).apply {
            this.text = "QINBERRY  /  $title"
            setTextColor(Color.rgb(57, 169, 255))
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(14))
        })
        setContentView(root)
    }

    private fun renderMenu() {
        page = Page.MENU
        entries = listOf(
            "Журнал звонков" to "Входящие, исходящие и пропущенные",
            "Сообщения" to "SMS и переписки",
            "Набрать номер" to "Телефонная клавиатура",
            "Контакты" to "Адресная книга QinBerry"
        )
        renderList("ТЕЛЕФОН", entries)
    }

    private fun renderList(title: String, data: List<Pair<String, String>>) {
        base(title)
        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        data.forEachIndexed { index, item ->
            val row = TextView(this).apply {
                text = item.first + "\n" + item.second
                textSize = 15f
                setTextColor(muted)
                setPadding(dp(12), dp(12), dp(12), dp(12))
                background = ColorDrawable(panel)
                setOnClickListener { selected = index; activateSelected() }
            }
            rows.add(row)
            list.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) })
        }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply {
            text = "↑ ↓ ВЫБОР    OK — ОТКРЫТЬ    BACK — НАЗАД"
            setTextColor(green); textSize = 10f; gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        })
        updateSelection()
    }

    private fun updateSelection() {
        if (rows.isEmpty()) return
        selected = selected.coerceIn(0, rows.lastIndex)
        rows.forEachIndexed { i, row ->
            row.background = ColorDrawable(if (i == selected) active else panel)
            row.setTextColor(if (i == selected) foregroundColor else muted)
        }
    }

    private fun activateSelected() {
        when (page) {
            Page.MENU -> when (selected) {
                0 -> loadCalls()
                1 -> loadMessages()
                2 -> renderDial()
                3 -> openContacts()
            }
            Page.CALLS -> {
                val n = entries.getOrNull(selected)?.second.orEmpty()
                if (n.isNotBlank()) startCall(n)
            }
            Page.MESSAGES -> {
                threadAddress = entries.getOrNull(selected)?.second.orEmpty()
                if (threadAddress.isNotBlank()) loadThread(threadAddress)
            }
            else -> Unit
        }
    }

    private fun has(permission: String) =
        checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    private fun loadCalls() {
        if (!has(Manifest.permission.READ_CALL_LOG)) {
            requestPermissions(arrayOf(Manifest.permission.READ_CALL_LOG), REQ_CALLS)
            return
        }
        val result = mutableListOf<Pair<String, String>>()
        try {
            contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER, CallLog.Calls.TYPE),
                null, null, CallLog.Calls.DATE + " DESC"
            )?.use { c ->
                val name = c.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val num = c.getColumnIndex(CallLog.Calls.NUMBER)
                val type = c.getColumnIndex(CallLog.Calls.TYPE)
                while (c.moveToNext() && result.size < 100) {
                    val n = c.getString(num).orEmpty()
                    val label = c.getString(name)?.takeIf { it.isNotBlank() } ?: n
                    val kind = when (c.getInt(type)) {
                        CallLog.Calls.INCOMING_TYPE -> "Входящий"
                        CallLog.Calls.OUTGOING_TYPE -> "Исходящий"
                        CallLog.Calls.MISSED_TYPE -> "Пропущенный"
                        CallLog.Calls.REJECTED_TYPE -> "Отклонённый"
                        else -> "Звонок"
                    }
                    result.add("$label\n$kind" to n)
                }
            }
        } catch (_: SecurityException) { }
        page = Page.CALLS; selected = 0
        renderList("ЖУРНАЛ ЗВОНКОВ", result.ifEmpty { listOf("Звонков пока нет" to "") })
    }

    private fun loadMessages() {
        if (!has(Manifest.permission.READ_SMS)) {
            requestPermissions(arrayOf(Manifest.permission.READ_SMS), REQ_SMS)
            return
        }
        val latest = linkedMapOf<String, Pair<String, String>>()
        try {
            contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE),
                null, null, Telephony.Sms.DATE + " DESC"
            )?.use { c ->
                val address = c.getColumnIndex(Telephony.Sms.ADDRESS)
                val body = c.getColumnIndex(Telephony.Sms.BODY)
                while (c.moveToNext() && latest.size < 100) {
                    val n = c.getString(address).orEmpty()
                    if (n.isNotBlank() && !latest.containsKey(n)) {
                        latest[n] = (c.getString(body).orEmpty().take(70) to n)
                    }
                }
            }
        } catch (_: SecurityException) { }
        entries = latest.map { (n, item) -> item.first to n } +
            listOf("＋ Новое сообщение" to "__new__")
        page = Page.MESSAGES; selected = 0
        renderList("СООБЩЕНИЯ", entries)
    }

    private fun loadThread(address: String) {
        if (!has(Manifest.permission.READ_SMS)) {
            requestPermissions(arrayOf(Manifest.permission.READ_SMS), REQ_SMS)
            return
        }
        val result = mutableListOf<Pair<String, String>>()
        try {
            contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                arrayOf(Telephony.Sms.BODY, Telephony.Sms.TYPE),
                Telephony.Sms.ADDRESS + "=?", arrayOf(address), Telephony.Sms.DATE + " ASC"
            )?.use { c ->
                val body = c.getColumnIndex(Telephony.Sms.BODY)
                val type = c.getColumnIndex(Telephony.Sms.TYPE)
                while (c.moveToNext()) {
                    val prefix = if (c.getInt(type) == Telephony.Sms.MESSAGE_TYPE_SENT) "Вы" else address
                    result.add(prefix to c.getString(body).orEmpty())
                }
            }
        } catch (_: SecurityException) { }
        page = Page.THREAD
        base("ПЕРЕПИСКА")
        result.forEach { item ->
            root.addView(TextView(this).apply {
                text = item.first + "\n" + item.second
                setTextColor(foregroundColor); textSize = 14f
                setPadding(dp(10), dp(8), dp(10), dp(8))
                background = ColorDrawable(panel)
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(5) })
        }
        root.addView(Button(this).apply {
            this.text = "ОТВЕТИТЬ"
            setOnClickListener { renderCompose(address) }
        })
    }

    private fun renderCompose(prefill: String = "") {
        page = Page.COMPOSE
        base("НОВОЕ SMS")
        val recipient = EditText(this).apply {
            hint = "Номер получателя"
            setText(prefill)
            setSingleLine()
            inputType = android.text.InputType.TYPE_CLASS_PHONE
        }
        val message = EditText(this).apply {
            hint = "Текст сообщения"
            minLines = 4
            gravity = Gravity.TOP
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        root.addView(recipient, LinearLayout.LayoutParams(-1, -2))
        root.addView(message, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(Button(this).apply {
            text = "ОТПРАВИТЬ"
            setOnClickListener { sendSms(recipient.text.toString(), message.text.toString()) }
        })
        message.requestFocus()
        message.post {
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                .showSoftInput(message, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    private fun sendSms(to: String, body: String) {
        if (to.isBlank() || body.isBlank()) {
            Toast.makeText(this, "Укажи номер и текст сообщения", Toast.LENGTH_SHORT).show()
            return
        }
        if (!has(Manifest.permission.SEND_SMS)) {
            requestPermissions(arrayOf(Manifest.permission.SEND_SMS), REQ_SEND_SMS)
            return
        }
        try {
            @Suppress("DEPRECATION")
            val manager = if (android.os.Build.VERSION.SDK_INT >= 31) getSystemService(SmsManager::class.java)
                else SmsManager.getDefault()
            manager.sendTextMessage(to, null, body, null, null)
            Toast.makeText(this, "SMS отправлено", Toast.LENGTH_SHORT).show()
            loadMessages()
        } catch (e: Exception) {
            Toast.makeText(this, "Не удалось отправить SMS: проверь SIM и сеть", Toast.LENGTH_LONG).show()
        }
    }

    private fun renderDial() {
        page = Page.DIAL
        base("НАБОР НОМЕРА")
        val display = TextView(this).apply {
            text = number.ifBlank { "Введите номер" }
            textSize = 27f; setTextColor(foregroundColor); gravity = Gravity.CENTER
        }
        root.addView(display, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(Button(this).apply {
            text = "ПОЗВОНИТЬ"
            setOnClickListener { startCall(number) }
        })
        root.addView(TextView(this).apply {
            text = "Цифры — ввод    CALL/OK — вызов    BACK — удалить"
            setTextColor(green); gravity = Gravity.CENTER; textSize = 10f
        })
    }

    private fun startCall(value: String) {
        if (value.isBlank()) return
        if (!has(Manifest.permission.CALL_PHONE)) {
            requestPermissions(arrayOf(Manifest.permission.CALL_PHONE), REQ_CALL)
            return
        }
        try { startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:$value"))) }
        catch (_: Exception) { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$value"))) }
    }

    private fun openContacts() {
        if (!has(Manifest.permission.READ_CONTACTS)) {
            requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS), REQ_CONTACTS)
            return
        }
        val intent = Intent(this, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_CONTACTS, true)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
    }

    override fun onRequestPermissionsResult(code: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, permissions, results)
        if (results.isEmpty() || results[0] != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Без разрешения эта функция недоступна", Toast.LENGTH_LONG).show()
            return
        }
        when (code) {
            REQ_CALLS -> loadCalls()
            REQ_SMS -> loadMessages()
            REQ_SEND_SMS -> Toast.makeText(this, "Нажми «Отправить» ещё раз", Toast.LENGTH_SHORT).show()
            REQ_CALL -> startCall(number)
            REQ_CONTACTS -> openContacts()
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val command = keyController.map(keyCode)
        when (page) {
            Page.MENU, Page.CALLS, Page.MESSAGES -> when (command.action) {
                KeyAction.UP -> { selected = (selected - 1).coerceAtLeast(0); updateSelection(); return true }
                KeyAction.DOWN -> { selected = (selected + 1).coerceAtMost((rows.size - 1).coerceAtLeast(0)); updateSelection(); return true }
                KeyAction.OK -> { activateSelected(); return true }
                KeyAction.CALL -> { if (page == Page.MENU) renderDial() else activateSelected(); return true }
                KeyAction.BACK -> { if (page == Page.MENU) finish() else renderMenu(); return true }
                else -> return true
            }
            Page.DIAL -> when (command.action) {
                KeyAction.DIGIT -> { if (command.digit != null && number.length < 24) number += command.digit; renderDial(); return true }
                KeyAction.BACK -> { if (number.isNotEmpty()) number = number.dropLast(1) else renderMenu(); if (page == Page.DIAL) renderDial(); return true }
                KeyAction.CALL, KeyAction.OK -> { startCall(number); return true }
                else -> return true
            }
            Page.THREAD -> { if (command.action == KeyAction.BACK) { loadMessages(); return true }; return true }
            Page.COMPOSE -> { if (command.action == KeyAction.BACK) { renderMenu(); return true }; return super.onKeyDown(keyCode, event) }
        }
    }

    override fun onBackPressed() {
        when (page) {
            Page.MENU -> finish()
            Page.CALLS, Page.MESSAGES, Page.DIAL -> renderMenu()
            Page.THREAD -> loadMessages()
            Page.COMPOSE -> renderMenu()
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQ_CALLS = 51
        private const val REQ_SMS = 52
        private const val REQ_SEND_SMS = 53
        private const val REQ_CALL = 54
        private const val REQ_CONTACTS = 55
    }
}
