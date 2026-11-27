package com.sequoia.desktop.systemintegration

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sequoia.desktop.SequoiaApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Policy-compliant BOOT_COMPLETED receiver.
 * Does NOT launch background activities or persistent foreground services.
 * Records boot timestamp in DataStore so state restoration can verify cold boot cleanly
 * when Android launches the user-selected HOME activity.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            val pendingResult = goAsync()
            val app = context.applicationContext as? SequoiaApplication
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    app?.preferencesRepository?.recordBootCompleted(System.currentTimeMillis())
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
