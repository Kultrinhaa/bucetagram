package com.kultri.bucetagram.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.kultri.bucetagram.data.AppPreferences

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val preferences = AppPreferences(context)
                if (preferences.loggedIn && preferences.backgroundSyncEnabled) {
                    NotificationSyncService.start(context)
                }
            }
        }
    }
}
