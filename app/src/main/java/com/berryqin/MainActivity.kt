package com.berryqin

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Build
import android.provider.Settings
import android.view.KeyEvent
import android.view.View
import android.widget.Toast

class MainActivity : Activity() {
    private enum class Screen { HOME, PHONE, LOCKED }

    private var screen = Screen.HOME
    private var selected = 0
    private var phoneNumber = ""

    private val keyController = KeyController()
    private val gridNavigator = AppGridNavigator(columns = 3)
    private lateinit var appRepository: AppRepository
    private lateinit var lockState: LockStateStore
    private var apps: List<AppEntry> = emptyList()
    private var homeView: HomeScreenView? = null
    private var phoneView: PhoneScreenView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appRepository = AppRepository(packageManager)
        lockState = LockStateStore(this)
        applyDarkWindow()
        reloadApps()
        startLockServiceWhenAllowed()

        if (lockState.isLocked()) renderLock() else renderHome()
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
            showLockPermissionBanner = !Settings.canDrawOverlays(this),
            onEnableLockPermission = { requestOverlayPermission() },
            onOpen = { index ->
                selected = index
                openSelectedApp()
            }
        )
        homeView = view
        phoneView = null
        setContentView(view)
        view.setSelection(selected)
        view.requestFocus()
    }

    private fun renderPhone() {
        screen = Screen.PHONE
        val view = PhoneScreenView(this, phoneNumber)
        phoneView = view
        homeView = null
        setContentView(view)
        view.requestFocus()
    }

    private fun renderLock() {
        screen = Screen.LOCKED
        homeView = null
        phoneView = null
        val view = LockScreenView(this)
        setContentView(view)
        view.requestFocus()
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

        when (screen) {
            Screen.PHONE -> return handlePhoneKey(command.action, command.digit)
            Screen.HOME -> return handleHomeKey(command.action)
            Screen.LOCKED -> return true
        }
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

    private fun handleHomeKey(action: KeyAction): Boolean {
        when (action) {
            KeyAction.BACK -> return super.onKeyDown(KeyEvent.KEYCODE_BACK, null)
            KeyAction.CALL -> {
                phoneNumber = ""
                renderPhone()
                return true
            }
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

    companion object {
        private const val REQUEST_CALL_PERMISSION = 41
        private const val MAX_PHONE_LENGTH = 32
    }
}
