package com.fuga.app.platform.permissions

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** System screens FUGA can open. Each one has a generic fallback if a manufacturer activity is missing. */
enum class SettingsTarget { USAGE_ACCESS, APP_NOTIFICATIONS, BATTERY_OPTIMIZATION_LIST, APP_DETAILS }

object SystemSettings {
    /**
     * Opens [target]. Returns false when no screen could be opened (2.9): the caller shows a notice and the
     * permission stays "not granted". The battery step opens the settings LIST, not the direct exemption
     * dialog, because the direct request needs REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, which is not declared (D12 open).
     */
    fun open(context: Context, target: SettingsTarget): Boolean {
        for (intent in candidates(context, target)) {
            try {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return true
            } catch (_: ActivityNotFoundException) {
                // try the next candidate
            } catch (_: SecurityException) {
                // a manufacturer screen that refuses: try the next candidate
            }
        }
        return false
    }

    internal fun candidates(context: Context, target: SettingsTarget): List<Intent> {
        val pkg = context.packageName
        val packageUri = Uri.fromParts("package", pkg, null)
        val appDetails = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
        return when (target) {
            SettingsTarget.USAGE_ACCESS -> listOf(
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, packageUri), // package data supported from API 29
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS),
                appDetails,
            )
            SettingsTarget.APP_NOTIFICATIONS -> listOf(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, pkg),
                appDetails,
            )
            SettingsTarget.BATTERY_OPTIMIZATION_LIST -> listOf(
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                appDetails,
            )
            SettingsTarget.APP_DETAILS -> listOf(appDetails)
        }
    }
}
