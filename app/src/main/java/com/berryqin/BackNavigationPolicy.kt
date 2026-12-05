package com.berryqin

enum class ShellPage { HOME, PHONE, CONTACTS, SETTINGS, LOCKED }
enum class BackAction { STAY, GO_HOME, DELETE_LAST_DIGIT }

class BackNavigationPolicy {
    fun resolve(page: ShellPage, hasPhoneNumber: Boolean): BackAction = when (page) {
        ShellPage.HOME, ShellPage.LOCKED -> BackAction.STAY
        ShellPage.PHONE -> if (hasPhoneNumber) BackAction.DELETE_LAST_DIGIT else BackAction.GO_HOME
        ShellPage.CONTACTS, ShellPage.SETTINGS -> BackAction.GO_HOME
    }
}
