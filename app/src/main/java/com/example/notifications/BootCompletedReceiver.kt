package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.MultiLinkApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? MultiLinkApp ?: return@launch
                val pending = app.container.repository.getPendingScheduledOnce()
                val now = System.currentTimeMillis()
                pending.filter { it.triggerAtMillis > now }.forEach { message ->
                    ScheduledMessageScheduler.schedule(context, message)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
