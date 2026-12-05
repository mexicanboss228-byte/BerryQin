package com.berryqin

import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import java.util.Locale

class AppRepository(private val packageManager: PackageManager) {
    fun loadLauncherApps(): List<AppEntry> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved: List<ResolveInfo> = packageManager.queryIntentActivities(launcherIntent, 0)
        val packages = HashSet<String>()

        val systemApps = resolved
            .sortedBy { it.loadLabel(packageManager).toString().lowercase(Locale.getDefault()) }
            .mapNotNull { info ->
                val packageName = info.activityInfo?.packageName ?: return@mapNotNull null
                if (!packages.add(packageName)) return@mapNotNull null

                val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
                    ?: return@mapNotNull null

                AppEntry(
                    title = info.loadLabel(packageManager).toString(),
                    packageName = packageName,
                    launchIntent = launchIntent,
                    icon = info.loadIcon(packageManager)
                )
            }

        val phoneApp = AppEntry(
            title = "Телефон",
            packageName = "com.berryqin.internal.phone",
            launchIntent = Intent().setClassName(
                packageManager.applicationInfo.packageName,
                PhoneAppActivity::class.java.name
            ),
            icon = packageManager.getDefaultActivityIcon()
        )
        return listOf(phoneApp) + systemApps
    }
}
