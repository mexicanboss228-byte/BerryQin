package com.berryqin

import org.junit.Assert.assertEquals
import org.junit.Test

class BackNavigationPolicyTest {
    private val policy = BackNavigationPolicy()

    @Test
    fun backOnLauncherNeverExitsToSystemHome() {
        assertEquals(BackAction.STAY, policy.resolve(ShellPage.HOME, false))
    }

    @Test
    fun backOnLockScreenIsConsumed() {
        assertEquals(BackAction.STAY, policy.resolve(ShellPage.LOCKED, false))
    }

    @Test
    fun backInContactsAndSettingsReturnsToQinBerryHome() {
        assertEquals(BackAction.GO_HOME, policy.resolve(ShellPage.CONTACTS, false))
        assertEquals(BackAction.GO_HOME, policy.resolve(ShellPage.SETTINGS, false))
    }

    @Test
    fun backInPhoneDeletesDigitsBeforeLeaving() {
        assertEquals(BackAction.DELETE_LAST_DIGIT, policy.resolve(ShellPage.PHONE, true))
        assertEquals(BackAction.GO_HOME, policy.resolve(ShellPage.PHONE, false))
    }
}
