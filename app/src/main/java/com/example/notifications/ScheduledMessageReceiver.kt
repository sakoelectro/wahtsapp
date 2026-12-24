package com.example.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.MultiLinkApp
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ScheduledMessageReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(ScheduledMessageScheduler.EXTRA_REMINDER_ID, -1L)
        val accountId = intent.getLongExtra(ScheduledMessageScheduler.EXTRA_ACCOUNT_ID, -1L)
        val recipient = intent.getStringExtra(ScheduledMessageScheduler.EXTRA_RECIPIENT_NAME)
            .orEmpty()
            .ifBlank { intent.getStringExtra(ScheduledMessageScheduler.EXTRA_PHONE_NUMBER).orEmpty() }
            .ifBlank { "Contact WhatsApp" }
        val phone = intent.getStringExtra(ScheduledMessageScheduler.EXTRA_PHONE_NUMBER).orEmpty()
        val body = intent.getStringExtra(ScheduledMessageScheduler.EXTRA_MESSAGE_BODY).orEmpty()

        ScheduledMessageScheduler.ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(ScheduledMessageScheduler.EXTRA_REMINDER_ID, reminderId)
            putExtra(ScheduledMessageScheduler.EXTRA_ACCOUNT_ID, accountId)
            putExtra(ScheduledMessageScheduler.EXTRA_PHONE_NUMBER, phone)
            putExtra(ScheduledMessageScheduler.EXTRA_MESSAGE_BODY, body)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            reminderId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canNotify = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        if (canNotify) {
            val notification = NotificationCompat.Builder(context, ScheduledMessageScheduler.CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Rappel d'envoi : $recipient")
                .setContentText(body.ifBlank { "Ouvrez MultiLink pour envoyer votre message." })
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .addAction(
                    android.R.drawable.ic_menu_send,
                    context.getString(R.string.notif_action_send),
                    contentPendingIntent
                )
                .build()
            NotificationManagerCompat.from(context).notify(reminderId.toInt(), notification)
        }

        if (reminderId > 0L) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val app = context.applicationContext as? MultiLinkApp
                    app?.container?.repository?.updateScheduledStatus(reminderId, "NOTIFIED")
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
