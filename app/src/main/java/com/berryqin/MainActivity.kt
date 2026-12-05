package com.berryqin

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.widget.Toast

class MainActivity : Activity() {
    private enum class Screen { HOME, PHONE, CONTACTS, SETTINGS, LOCKED }

    private var screen = Screen.HOME
    private var selected = 0
    private var phoneNumber = ""
    private var selectedContact = 0
    private var selectedSetting = 0

    private val keyController = KeyController()
    private val backNavigation = BackNavigationPolicy()
    private val gridNavigator = AppGridNavigator(columns = 3)
    private lateinit var appRepository: AppRepository
    private lateinit var contactsRepository: ContactsRepository
    private lateinit var lockState: LockStateStore
    private var apps: List<AppEntry> = emptyList()
    private var homeView: HomeScreenView? = null
    private var phoneView: PhoneScreenView? = null
    private var contactsView: ContactsScreenView? = null
    private var settingsView: SettingsScreenView? = null
    private var contacts: List<ContactEntry> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appRepository = AppRepository(packageManager)
        contactsRepository = ContactsRepository(contentResolver)
        lockState = LockStateStore(this)
        applyDarkWindow()
        reloadApps()
        startLockServiceWhenAllowed()

        if (lockState.isLocked()) renderLock() else renderHome()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_CONTACTS, false)) {\n            lockState.setLocked(false)\n            openContacts()\n            return\n        }\n        if (intent.getBooleanExtra(EXTRA_SHOW_HOME, false)) {
            lockState.setLocked(false)
            screen = Screen.HOME
            reloadApps()
            renderHome()
        }
    }

    override fun onResume() {
        super.onResume()
        applyDarkWindow()
        startLockServiceWhenAllowed()
        if (lockState.isLocked()) {
            renderLock()
        } else if (screen == Screen.HOME) {
            reloadApps()
            renderHome()
        } else if (screen == Screen.SETTINGS) {
            renderSettings()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    private fun applyDarkWindow() {
        window.setBackgroundDrawableResource(android.R.color.black)
        window.statusBarColor = android.graphics.Color.rgb(8, 11, 16)
        window.navigationBarColor = android.graphics.Color.rgb(4, 6, 10)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = 0
    }

    private fun startLockServiceWhenAllowed() {
        if (!Settings.canDrawOverlays(this)) return
        lockState.setLockServiceEnabled(true)
        val serviceIntent = Intent(this, LockOverlayService::class.java)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
        } catch (_: Exception) {
            // The home screen remains usable even if the device vendor blocks background services.
        }
    }

    private fun isQinBerryDefaultHome(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == packageName
    }

    private fun getHomeSetupPrompt(): String? {
        return when {
            !isQinBerryDefaultHome() -> "НАЗНАЧИТЬ QINBERRY ГЛАВНЫМ ЭКРАНОМ"
            !Settings.canDrawOverlays(this) -> "ВКЛЮЧИТЬ БЛОКИРОВКУ QINBERRY"
            else -> null
        }
    }

    private fun performHomeSetupAction() {
        if (!isQinBerryDefaultHome()) {
            requestDefaultHomeRole()
        } else {
            requestOverlayPermission()
        }
    }

    private fun requestDefaultHomeRole() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    startActivityForResult(
                        roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME),
                        REQUEST_HOME_ROLE
                    )
                    return
                }
            }
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        } catch (_: Exception) {
            Toast.makeText(this, "Выбери QinBerry в настройках приложения Домашний экран", Toast.LENGTH_LONG).show()
        }
    }

    private fun requestOverlayPermission() {
        if (Settings.canDrawOverlays(this)) {
            startLockServiceWhenAllowed()
            return
        }
        try {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Откройте настройки специальных разрешений и разрешите QinBerry показывать поверх других окон", Toast.LENGTH_LONG).show()
        }
    }

    private fun reloadApps() {
        apps = appRepository.loadLauncherApps()
        selected = selected.coerceIn(0, (apps.size - 1).coerceAtLeast(0))
    }

    private fun renderHome() {
        screen = Screen.HOME
        val view = HomeScreenView(
            context = this,
            apps = apps,
            initialSelection = selected,
            setupPrompt = getHomeSetupPrompt(),
            onSetupAction = { performHomeSetupAction() },
            onOpen = { index ->
                selected = index
                openSelectedApp()
            }
        )
        homeView = view
        phoneView = null
        contactsView = null
        settingsView = null
        setContentView(view)
        view.setSelection(selected)
        view.requestFocus()
    }

    private fun renderPhone() {
        screen = Screen.PHONE
        val view = PhoneScreenView(this, phoneNumber)
        phoneView = view
        homeView = null
        contactsView = null
        settingsView = null
        setContentView(view)
        view.requestFocus()
    }

    private fun renderLock() {
        screen = Screen.LOCKED
        homeView = null
        phoneView = null
        contactsView = null
        settingsView = null
        val view = LockScreenView(this)
        setContentView(view)
        view.requestFocus()
    }

    private fun renderSettings() {
        screen = Screen.SETTINGS
        homeView = null
        phoneView = null
        contactsView = null

        val homeStatus = if (isQinBerryDefaultHome()) {
            "QinBerry выбран домашним экраном"
        } else {
            "Сейчас домашним экраном может быть системный лаунчер"
        }
        val overlayStatus = if (Settings.canDrawOverlays(this)) {
            "Разрешение выдано"
        } else {
            "Требуется разрешение Android"
        }
        val items = listOf(
            "Домашний экран" to homeStatus,
            "Экран блокировки" to overlayStatus,
            "Проверить блокировку" to "Открыть экран QinBerry вручную",
            "Диагностика событий" to lockState.getDiagnostics()
        )
        val view = SettingsScreenView(this, items, selectedSetting) { index ->
            selectedSetting = index
            when (index) {
                0 -> requestDefaultHomeRole()
                1 -> requestOverlayPermission()
                2 -> openManualLock()
                3 -> Toast.makeText(this, lockState.getDiagnostics(), Toast.LENGTH_LONG).show()
            }
        }
        settingsView = view
        setContentView(view)
        view.setSelection(selectedSetting)
        view.requestFocus()
    }

    private fun handleSettingsKey(action: KeyAction): Boolean {
        when (action) {
            KeyAction.BACK -> { renderHome(); return true }
            KeyAction.UP -> {
                selectedSetting = (selectedSetting - 1).coerceAtLeast(0)
                settingsView?.setSelection(selectedSetting)
                return true
            }
            KeyAction.DOWN -> {
                selectedSetting = (selectedSetting + 1).coerceAtMost(3)
                settingsView?.setSelection(selectedSetting)
                return true
            }
            KeyAction.OK -> {
                when (selectedSetting) {
                    0 -> requestDefaultHomeRole()
                    1 -> requestOverlayPermission()
                    2 -> openManualLock()
                    3 -> Toast.makeText(this, lockState.getLastSystemCloseReason(), Toast.LENGTH_SHORT).show()
                }
                return true
            }
            else -> return true
        }
    }

    private fun openManualLock() {
        lockState.setLocked(true)
        try {
            startActivity(Intent(this, LockScreenActivity::class.java))
        } catch (_: Exception) {
            renderLock()
        }
    }

    private fun openContacts() {
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS), REQUEST_CONTACTS_PERMISSION)
            return
        }
        contacts = contactsRepository.loadPhoneContacts()
        selectedContact = selectedContact.coerceIn(0, (contacts.size - 1).coerceAtLeast(0))
        renderContacts()
    }

    private fun renderContacts() {
        screen = Screen.CONTACTS
        homeView = null
        phoneView = null
        val view = ContactsScreenView(this, contacts, selectedContact) { index ->
            selectedContact = index
            val contact = contacts.getOrNull(index)
            if (contact != null) {
                phoneNumber = contact.phoneNumber
                renderPhone()
            }
        }
        contactsView = view
        settingsView = null
        setContentView(view)
        view.setSelection(selectedContact)
        view.requestFocus()
    }

    private fun selectContactForCall(callImmediately: Boolean) {
        val contact = contacts.getOrNull(selectedContact) ?: return
        phoneNumber = contact.phoneNumber
        if (callImmediately) makeCall() else renderPhone()
    }

    private fun handleContactsKey(action: KeyAction): Boolean {
        when (action) {
            KeyAction.BACK -> { renderHome(); return true }
            KeyAction.UP -> {
                selectedContact = (selectedContact - 1).coerceAtLeast(0)
                contactsView?.setSelection(selectedContact)
                return true
            }
            KeyAction.DOWN -> {
                selectedContact = (selectedContact + 1).coerceAtMost((contacts.size - 1).coerceAtLeast(0))
                contactsView?.setSelection(selectedContact)
                return true
            }
            KeyAction.OK -> { selectContactForCall(false); return true }
            KeyAction.CALL -> { selectContactForCall(true); return true }
            else -> return true
        }
    }

    private fun updatePhoneNumber() {
        phoneView?.setNumber(phoneNumber)
    }

    private fun openSelectedApp() {
        val app = apps.getOrNull(selected) ?: return
        try {
            startActivity(app.launchIntent)
        } catch (_: Exception) {
            Toast.makeText(this, "Не удалось открыть приложение", Toast.LENGTH_SHORT).show()
        }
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
            requestPermissions(arrayOf(Manifest.permission.CALL_PHONE), REQUEST_CALL_PERMISSION)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CONTACTS_PERMISSION && grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            openContacts()
            return
        }
        if (requestCode == REQUEST_CALL_PERMISSION &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            makeCall()
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val command = keyController.map(keyCode)

        if (lockState.isLocked() || screen == Screen.LOCKED) {
            if (command.action == KeyAction.STAR) {
                lockState.setLocked(false)
                reloadApps()
                renderHome()
            }
            return true
        }

        if (command.action == KeyAction.BACK) return handleBackNavigation()

        when (screen) {
            Screen.PHONE -> return handlePhoneKey(command.action, command.digit)
            Screen.CONTACTS -> return handleContactsKey(command.action)
            Screen.SETTINGS -> return handleSettingsKey(command.action)
            Screen.HOME -> return handleHomeKey(command.action, command.digit)
            Screen.LOCKED -> return true
        }
    }

    private fun handleBackNavigation(): Boolean {
        val page = when (screen) {
            Screen.HOME -> ShellPage.HOME
            Screen.PHONE -> ShellPage.PHONE
            Screen.CONTACTS -> ShellPage.CONTACTS
            Screen.SETTINGS -> ShellPage.SETTINGS
            Screen.LOCKED -> ShellPage.LOCKED
        }
        when (backNavigation.resolve(page, phoneNumber.isNotEmpty())) {
            BackAction.STAY -> Unit
            BackAction.GO_HOME -> {
                if (screen == Screen.PHONE) phoneNumber = ""
                renderHome()
            }
            BackAction.DELETE_LAST_DIGIT -> {
                phoneNumber = phoneNumber.dropLast(1)
                updatePhoneNumber()
            }
        }
        return true
    }

    private fun handlePhoneKey(action: KeyAction, digit: Char?): Boolean {
        when (action) {
            KeyAction.BACK -> {
                if (phoneNumber.isNotEmpty()) {
                    phoneNumber = phoneNumber.dropLast(1)
                    updatePhoneNumber()
                } else {
                    renderHome()
                }
                return true
            }
            KeyAction.CALL, KeyAction.OK -> {
                makeCall()
                return true
            }
            KeyAction.DIGIT -> {
                if (digit != null && phoneNumber.length < MAX_PHONE_LENGTH) {
                    phoneNumber += digit
                    updatePhoneNumber()
                }
                return true
            }
            KeyAction.STAR -> {
                if (phoneNumber.length < MAX_PHONE_LENGTH) {
                    phoneNumber += "*"
                    updatePhoneNumber()
                }
                return true
            }
            KeyAction.POUND -> {
                if (phoneNumber.length < MAX_PHONE_LENGTH) {
                    phoneNumber += "#"
                    updatePhoneNumber()
                }
                return true
            }
            else -> return true
        }
    }

    private fun handleHomeKey(action: KeyAction, digit: Char?): Boolean {
        when (action) {
            // The launcher is the root screen. BACK must never finish it or reveal stock Home.
            KeyAction.BACK -> return true
            KeyAction.CALL -> {
                phoneNumber = ""
                renderPhone()
                return true
            }
            KeyAction.POUND -> {
                openContacts()
                return true
            }
            KeyAction.DIGIT -> {
                if (digit == '0') renderSettings()
                return true
            }
            KeyAction.STAR -> { openManualLock(); return true }
            KeyAction.LEFT, KeyAction.RIGHT, KeyAction.UP, KeyAction.DOWN -> {
                selected = gridNavigator.move(selected, apps.size, action)
                homeView?.setSelection(selected)
                return true
            }
            KeyAction.OK -> {
                openSelectedApp()
                return true
            }
            else -> return false
        }
    }

    @Deprecated("Handled by the QinBerry screen router")
    override fun onBackPressed() {
        handleBackNavigation()
    }

    companion object {
        private const val REQUEST_HOME_ROLE = 43
        const val EXTRA_SHOW_HOME = "com.berryqin.extra.SHOW_HOME"\n        const val EXTRA_OPEN_CONTACTS = "com.berryqin.extra.OPEN_CONTACTS"
        private const val REQUEST_CALL_PERMISSION = 41
        private const val REQUEST_CONTACTS_PERMISSION = 42
        private const val MAX_PHONE_LENGTH = 32
    }
}
