package com.berryqin

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.role.RoleManager
import android.content.ContentUris
import android.content.ContentValues
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import android.provider.Settings
import android.provider.Telephony
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PhoneAppActivity : Activity() {
    private enum class Page { MENU, CALLS, MESSAGES, THREAD, COMPOSE, DIAL, NOTIFICATIONS }

    private var page = Page.MENU
    private var selected = 0
    private var number = ""
    private var threadAddress = ""
    private var pendingThreadAddress: String? = null
    private var pendingCallNumber: String? = null
    private var pendingSmsTo: String? = null
    private var pendingSmsBody: String? = null
    private var composeReturnAddress: String? = null

    private val rows = mutableListOf<TextView>()
    private lateinit var root: LinearLayout
    private var listScroll: ScrollView? = null
    private var smsMessages: List<SmsMessageRecord> = emptyList()
    private var threadMessages: List<SmsMessageRecord> = emptyList()
    private var notifications: List<AppNotification> = emptyList()
    private var entries: List<Pair<String, String>> = emptyList()

    private val bg = Color.rgb(8, 11, 16)
    private val panel = Color.rgb(22, 29, 39)
    private val active = Color.rgb(34, 55, 75)
    private val foregroundColor = Color.rgb(238, 243, 248)
    private val muted = Color.rgb(139, 153, 170)
    private val green = Color.rgb(91, 220, 151)
    private val keyController = KeyController()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = Color.rgb(4, 6, 10)
        val incoming = intent?.data
        if (intent?.action == Intent.ACTION_SENDTO && incoming != null) {
            if (incoming.scheme == "mms" || incoming.scheme == "mmsto") {
                Toast.makeText(this, "MMS пока не поддерживаются", Toast.LENGTH_LONG).show()
                renderMenu()
            } else {
                renderCompose(incoming.schemeSpecificPart.orEmpty())
            }
        } else {
            renderMenu()
        }
    }

    override fun onResume() {
        super.onResume()
        if (page == Page.NOTIFICATIONS) loadNotifications()
        if (page == Page.THREAD && has(Manifest.permission.READ_SMS)) {
            loadThread(threadAddress)
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun base(title: String) {
        rows.clear()
        listScroll = null
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(10))
            setBackgroundColor(bg)
            isFocusableInTouchMode = true
        }
        root.addView(TextView(this).apply {
            text = "QINBERRY  /  $title"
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
            "Сообщения" to "Вся история SMS и переписки",
            "Уведомления" to "Уведомления установленных приложений",
            "Набрать номер" to "Телефонная клавиатура",
            "Контакты" to "Адресная книга QinBerry"
        )
        selected = selected.coerceIn(0, entries.lastIndex)
        renderList("ТЕЛЕФОН", entries)
    }

    private fun renderList(title: String, data: List<Pair<String, String>>) {
        base(title)
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
        }
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        data.forEachIndexed { index, item ->
            val row = TextView(this).apply {
                text = item.first + "\n" + item.second
                textSize = 15f
                setTextColor(muted)
                setPadding(dp(12), dp(12), dp(12), dp(12))
                background = ColorDrawable(panel)
                isClickable = true
                setOnClickListener {
                    selected = index
                    updateSelection()
                    activateSelected()
                }
            }
            rows.add(row)
            list.addView(row, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(6)
            })
        }
        scroll.addView(list)
        listScroll = scroll
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply {
            text = when (page) {
                Page.NOTIFICATIONS -> "OK — ОТКРЫТЬ    * — УДАЛИТЬ    BACK — НАЗАД"
                else -> "↑ ↓ — ВЫБОР    OK — ОТКРЫТЬ    BACK — НАЗАД"
            }
            setTextColor(green)
            textSize = 10f
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        })
        updateSelection()
    }

    /** Updates highlighting and keeps the selected item inside the visible ScrollView viewport. */
    private fun updateSelection() {
        if (rows.isEmpty()) return
        selected = selected.coerceIn(0, rows.lastIndex)
        rows.forEachIndexed { index, row ->
            row.background = ColorDrawable(if (index == selected) active else panel)
            row.setTextColor(if (index == selected) foregroundColor else muted)
        }
        listScroll?.post {
            val row = rows.getOrNull(selected) ?: return@post
            val scroll = listScroll ?: return@post
            val visibleTop = scroll.scrollY
            val visibleBottom = visibleTop + scroll.height
            when {
                row.top < visibleTop -> scroll.smoothScrollTo(0, row.top)
                row.bottom > visibleBottom -> scroll.smoothScrollTo(0, row.bottom - scroll.height)
            }
        }
    }

    private fun activateSelected() {
        when (page) {
            Page.MENU -> when (selected) {
                0 -> loadCalls()
                1 -> loadMessages()
                2 -> loadNotifications()
                3 -> renderDial()
                4 -> openContacts()
            }
            Page.CALLS -> entries.getOrNull(selected)?.second
                ?.takeIf { it.isNotBlank() }?.let { startCall(it) }
            Page.MESSAGES -> {
                val address = entries.getOrNull(selected)?.second.orEmpty()
                if (address == NEW_MESSAGE) {
                    renderCompose()
                } else if (address.isNotBlank()) {
                    threadAddress = address
                    loadThread(address)
                }
            }
            Page.NOTIFICATIONS -> {
                if (!isNotificationAccessEnabled()) {
                    openNotificationAccessSettings()
                } else {
                    notifications.getOrNull(selected)?.let { openNotification(it) }
                }
            }
            else -> Unit
        }
    }

    private fun has(permission: String): Boolean =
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
            )?.use { cursor ->
                val name = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
                val num = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
                val type = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
                while (cursor.moveToNext() && result.size < 100) {
                    val phone = cursor.getString(num).orEmpty()
                    val label = cursor.getString(name)?.takeIf { it.isNotBlank() } ?: phone
                    val kind = when (cursor.getInt(type)) {
                        CallLog.Calls.INCOMING_TYPE -> "Входящий"
                        CallLog.Calls.OUTGOING_TYPE -> "Исходящий"
                        CallLog.Calls.MISSED_TYPE -> "Пропущенный"
                        CallLog.Calls.REJECTED_TYPE -> "Отклонённый"
                        else -> "Звонок"
                    }
                    result.add("$label\n$kind" to phone)
                }
            }
        } catch (_: SecurityException) {
            Toast.makeText(this, "Android запретил читать журнал звонков", Toast.LENGTH_LONG).show()
        }
        page = Page.CALLS
        selected = 0
        entries = result.ifEmpty { listOf("Звонков пока нет" to "") }
        renderList("ЖУРНАЛ ЗВОНКОВ", entries)
    }

    private fun querySms(): List<SmsMessageRecord> {
        val result = mutableListOf<SmsMessageRecord>()
        try {
            contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                arrayOf("_id", Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.TYPE, Telephony.Sms.DATE),
                null, null, Telephony.Sms.DATE + " DESC"
            )?.use { cursor ->
                val id = cursor.getColumnIndexOrThrow("_id")
                val address = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val body = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val type = cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE)
                val date = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
                while (cursor.moveToNext()) {
                    result.add(
                        SmsMessageRecord(
                            id = cursor.getLong(id),
                            address = cursor.getString(address).orEmpty(),
                            body = cursor.getString(body).orEmpty(),
                            type = cursor.getInt(type),
                            date = cursor.getLong(date)
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            Toast.makeText(this, "Android запретил читать SMS", Toast.LENGTH_LONG).show()
        }
        return result
    }

    private fun loadMessages() {
        if (!has(Manifest.permission.READ_SMS)) {
            requestPermissions(arrayOf(Manifest.permission.READ_SMS), REQ_SMS)
            return
        }
        smsMessages = querySms()
        val conversations = PhoneAppLogic.conversations(smsMessages)
        val data = conversations.map { conversation ->
            val preview = conversation.preview.ifBlank { " " }
            (conversation.address + "\n" + preview) to conversation.address
        }.toMutableList()
        if (conversations.isEmpty()) data.add("Пока нет сохранённых SMS" to "")
        data.add("＋ Новое сообщение" to NEW_MESSAGE)
        entries = data
        page = Page.MESSAGES
        selected = 0
        renderList("ИСТОРИЯ СООБЩЕНИЙ", entries)
    }

    private fun loadThread(address: String) {
        if (!has(Manifest.permission.READ_SMS)) {
            pendingThreadAddress = address
            requestPermissions(arrayOf(Manifest.permission.READ_SMS), REQ_SMS)
            return
        }
        pendingThreadAddress = null
        smsMessages = querySms()
        threadMessages = PhoneAppLogic.thread(smsMessages, address)
        page = Page.THREAD
        selected = (threadMessages.size - 1).coerceAtLeast(0)
        renderThread()
    }

    private fun renderThread() {
        base("ПЕРЕПИСКА  /  $threadAddress")
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
        }
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        if (threadMessages.isEmpty()) {
            list.addView(TextView(this).apply {
                text = "История пока пуста"
                setTextColor(muted)
                textSize = 14f
                setPadding(dp(10), dp(16), dp(10), dp(16))
            })
        }
        threadMessages.forEachIndexed { index, message ->
            val sender = if (message.type == Telephony.Sms.MESSAGE_TYPE_SENT) "ВЫ" else threadAddress
            val stamp = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
                .format(Date(message.date))
            val row = TextView(this).apply {
                text = sender + "  ·  " + stamp + "\n" + message.body
                textSize = 14f
                setTextColor(muted)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = ColorDrawable(panel)
                setOnClickListener {
                    selected = index
                    updateSelection()
                }
            }
            rows.add(row)
            list.addView(row, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(7)
            })
        }
        scroll.addView(list)
        listScroll = scroll
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply {
            text = "↑ ↓ — СООБЩЕНИЕ    CALL — ОТВЕТИТЬ    * — УДАЛИТЬ"
            setTextColor(green)
            textSize = 10f
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        })
        updateSelection()
    }

    private fun renderCompose(prefill: String = "", returnAddress: String? = null) {
        page = Page.COMPOSE
        composeReturnAddress = returnAddress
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
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        root.addView(recipient, LinearLayout.LayoutParams(-1, -2))
        root.addView(message, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(Button(this).apply {
            text = "ОТПРАВИТЬ"
            setOnClickListener {
                sendSms(recipient.text.toString().trim(), message.text.toString())
            }
        })
        root.addView(TextView(this).apply {
            text = "BACK — вернуться без отправки"
            setTextColor(green)
            gravity = Gravity.CENTER
            textSize = 10f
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
            pendingSmsTo = to
            pendingSmsBody = body
            requestPermissions(arrayOf(Manifest.permission.SEND_SMS), REQ_SEND_SMS)
            return
        }
        try {
            @Suppress("DEPRECATION")
            val manager = if (Build.VERSION.SDK_INT >= 31) {
                getSystemService(android.telephony.SmsManager::class.java)
            } else {
                android.telephony.SmsManager.getDefault()
            }
            val parts = manager.divideMessage(body)
            if (parts.size == 1) manager.sendTextMessage(to, null, body, null, null)
            else manager.sendMultipartTextMessage(to, null, parts, null, null)

            if (isDefaultSmsApp()) saveSentMessage(to, body)
            Toast.makeText(this, "SMS передано оператору", Toast.LENGTH_SHORT).show()
            threadAddress = to
            loadThread(to)
        } catch (_: Exception) {
            Toast.makeText(this, "Не удалось отправить SMS: проверь SIM и сеть", Toast.LENGTH_LONG).show()
        }
    }

    private fun saveSentMessage(to: String, body: String) {
        runCatching {
            val values = ContentValues().apply {
                put(Telephony.Sms.ADDRESS, to)
                put(Telephony.Sms.BODY, body)
                put(Telephony.Sms.DATE, System.currentTimeMillis())
                put(Telephony.Sms.DATE_SENT, System.currentTimeMillis())
                put(Telephony.Sms.READ, 1)
                put(Telephony.Sms.SEEN, 1)
                put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
            }
            contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, values)
        }
    }

    private fun startCall(value: String) {
        if (value.isBlank()) return
        pendingCallNumber = value
        if (!has(Manifest.permission.CALL_PHONE)) {
            requestPermissions(arrayOf(Manifest.permission.CALL_PHONE), REQ_CALL)
            return
        }
        try {
            startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:$value")))
        } catch (_: Exception) {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$value")))
        }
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

    private fun isNotificationAccessEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver,
            "enabled_notification_listeners"
        ).orEmpty()
        val component = AppNotificationListenerService.component(this)
        return enabled.split(':').any {
            ComponentName.unflattenFromString(it) == component
        }
    }

    private fun openNotificationAccessSettings() {
        try {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (_: Exception) {
            Toast.makeText(this, "Открой настройки доступа к уведомлениям Android", Toast.LENGTH_LONG).show()
        }
    }

    private fun loadNotifications() {
        page = Page.NOTIFICATIONS
        selected = 0
        if (!isNotificationAccessEnabled()) {
            notifications = emptyList()
            entries = listOf(
                "Разрешить QinBerry доступ к уведомлениям" to "Откроются настройки Android",
                "После разрешения здесь появятся уведомления приложений" to ""
            )
        } else {
            notifications = NotificationHistory(this).all()
            entries = notifications.map { item ->
                val heading = item.title.ifBlank { item.appName }
                val detail = item.text.ifBlank { item.appName }
                (item.appName + "\n" + heading + " — " + detail +
                    "  ·  " + formatNotificationDate(item.postedAt)) to item.key
            }.ifEmpty {
                listOf("Уведомлений пока нет" to "")
            }
        }
        renderList("УВЕДОМЛЕНИЯ ПРИЛОЖЕНИЙ", entries)
    }

    private fun formatNotificationDate(timestamp: Long): String =
        SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date(timestamp))

    private fun openNotification(entry: AppNotification) {
        if (!entry.active) {
            Toast.makeText(this, "Это уведомление уже не активно", Toast.LENGTH_SHORT).show()
            return
        }
        if (!AppNotificationListenerService.open(entry.key)) {
            Toast.makeText(this, "Не удалось открыть уведомление", Toast.LENGTH_SHORT).show()
        }
    }

    private fun deleteSelectedNotification() {
        val entry = notifications.getOrNull(selected) ?: return
        if (entry.active && !AppNotificationListenerService.dismiss(entry.key)) {
            Toast.makeText(this, "Сервис уведомлений не подключён. Проверь доступ Android.", Toast.LENGTH_LONG).show()
            return
        }
        NotificationHistory(this).remove(entry.key)
        loadNotifications()
        Toast.makeText(this, "Уведомление удалено", Toast.LENGTH_SHORT).show()
    }

    private fun isDefaultSmsApp(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_SMS) == true
        } else {
            Telephony.Sms.getDefaultSmsPackage(this) == packageName
        }
    }

    private fun requestDefaultSmsRole() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val manager = getSystemService(RoleManager::class.java)
                if (manager != null && manager.isRoleAvailable(RoleManager.ROLE_SMS)) {
                    startActivityForResult(
                        manager.createRequestRoleIntent(RoleManager.ROLE_SMS),
                        REQ_SMS_ROLE
                    )
                    return
                }
            }
            val intent = Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT).apply {
                putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, packageName)
            }
            startActivityForResult(intent, REQ_SMS_ROLE)
        } catch (_: Exception) {
            Toast.makeText(this, "Не удалось открыть выбор SMS-приложения Android", Toast.LENGTH_LONG).show()
        }
    }

    private fun deleteSelectedSms() {
        val message = threadMessages.getOrNull(selected) ?: return
        if (!isDefaultSmsApp()) {
            AlertDialog.Builder(this)
                .setTitle("Нужно разрешение Android")
                .setMessage(
                    "Для удаления SMS Android требует назначить QinBerry приложением SMS по умолчанию. " +
                        "Это изменит обработчик входящих SMS. В этой версии MMS пока не поддерживаются."
                )
                .setNegativeButton("Не сейчас", null)
                .setPositiveButton("Назначить QinBerry") { _, _ -> requestDefaultSmsRole() }
                .show()
            return
        }
        try {
            val uri = ContentUris.withAppendedId(Telephony.Sms.CONTENT_URI, message.id)
            val deleted = contentResolver.delete(uri, null, null)
            if (deleted > 0) {
                Toast.makeText(this, "SMS удалено", Toast.LENGTH_SHORT).show()
                loadThread(threadAddress)
            } else {
                Toast.makeText(this, "Android не удалил это SMS", Toast.LENGTH_LONG).show()
            }
        } catch (_: SecurityException) {
            Toast.makeText(this, "Нет доступа на удаление SMS. Проверь SMS-приложение по умолчанию.", Toast.LENGTH_LONG).show()
        }
    }

    private fun returnFromCompose() {
        val address = composeReturnAddress
        composeReturnAddress = null
        if (address != null) {
            threadAddress = address
            loadThread(address)
        } else {
            loadMessages()
        }
    }

    override fun onRequestPermissionsResult(
        code: Int,
        permissions: Array<out String>,
        results: IntArray
    ) {
        super.onRequestPermissionsResult(code, permissions, results)
        if (results.isEmpty() || results[0] != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Без разрешения эта функция недоступна", Toast.LENGTH_LONG).show()
            return
        }
        when (code) {
            REQ_CALLS -> loadCalls()
            REQ_SMS -> {
                val address = pendingThreadAddress
                if (address != null) loadThread(address) else loadMessages()
            }
            REQ_SEND_SMS -> {
                val to = pendingSmsTo
                val body = pendingSmsBody
                pendingSmsTo = null
                pendingSmsBody = null
                if (to != null && body != null) sendSms(to, body)
            }
            REQ_CALL -> {
                val value = pendingCallNumber
                pendingCallNumber = null
                if (value != null) startCall(value)
            }
            REQ_CONTACTS -> openContacts()
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val command = keyController.map(keyCode)
        when (page) {
            Page.MENU, Page.CALLS, Page.MESSAGES, Page.NOTIFICATIONS -> when (command.action) {
                KeyAction.UP -> {
                    selected = PhoneAppLogic.moveSelection(selected, rows.size, -1)
                    updateSelection()
                    return true
                }
                KeyAction.DOWN -> {
                    selected = PhoneAppLogic.moveSelection(selected, rows.size, 1)
                    updateSelection()
                    return true
                }
                KeyAction.OK -> { activateSelected(); return true }
                KeyAction.CALL -> {
                    if (page == Page.MENU) renderDial() else activateSelected()
                    return true
                }
                KeyAction.STAR -> {
                    if (page == Page.NOTIFICATIONS) deleteSelectedNotification()
                    return true
                }
                KeyAction.BACK -> {
                    if (page == Page.MENU) finish() else renderMenu()
                    return true
                }
                else -> return true
            }
            Page.THREAD -> when (command.action) {
                KeyAction.UP -> {
                    selected = PhoneAppLogic.moveSelection(selected, rows.size, -1)
                    updateSelection()
                    return true
                }
                KeyAction.DOWN -> {
                    selected = PhoneAppLogic.moveSelection(selected, rows.size, 1)
                    updateSelection()
                    return true
                }
                KeyAction.CALL, KeyAction.OK -> {
                    renderCompose(threadAddress, threadAddress)
                    return true
                }
                KeyAction.STAR -> { deleteSelectedSms(); return true }
                KeyAction.BACK -> { loadMessages(); return true }
                else -> return true
            }
            Page.DIAL -> when (command.action) {
                KeyAction.DIGIT -> {
                    if (command.digit != null && number.length < 24) number += command.digit
                    renderDial()
                    return true
                }
                KeyAction.BACK -> {
                    if (number.isNotEmpty()) number = number.dropLast(1) else renderMenu()
                    if (page == Page.DIAL) renderDial()
                    return true
                }
                KeyAction.CALL, KeyAction.OK -> { startCall(number); return true }
                else -> return true
            }
            Page.COMPOSE -> {
                if (command.action == KeyAction.BACK) {
                    returnFromCompose()
                    return true
                }
                return super.onKeyDown(keyCode, event)
            }
        }
    }

    private fun renderDial() {
        page = Page.DIAL
        base("НАБОР НОМЕРА")
        val display = TextView(this).apply {
            text = number.ifBlank { "Введите номер" }
            textSize = 27f
            setTextColor(foregroundColor)
            gravity = Gravity.CENTER
        }
        root.addView(display, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(Button(this).apply {
            text = "ПОЗВОНИТЬ"
            setOnClickListener { startCall(number) }
        })
        root.addView(TextView(this).apply {
            text = "Цифры — ввод    CALL/OK — вызов    BACK — удалить"
            setTextColor(green)
            gravity = Gravity.CENTER
            textSize = 10f
        })
    }

    override fun onBackPressed() {
        when (page) {
            Page.MENU -> finish()
            Page.CALLS, Page.MESSAGES, Page.DIAL, Page.NOTIFICATIONS -> renderMenu()
            Page.THREAD -> loadMessages()
            Page.COMPOSE -> returnFromCompose()
        }
    }

    companion object {
        private const val REQ_CALLS = 51
        private const val REQ_SMS = 52
        private const val REQ_SEND_SMS = 53
        private const val REQ_CALL = 54
        private const val REQ_CONTACTS = 55
        private const val REQ_SMS_ROLE = 56
        private const val NEW_MESSAGE = "__new__"
    }
}
