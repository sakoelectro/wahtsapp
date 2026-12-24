package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.R
import com.example.data.model.ScheduledMessageEntity

object ScheduledMessageScheduler {

    const val CHANNEL_ID = "multilink_reminders"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_ACCOUNT_ID = "extra_account_id"
    const val EXTRA_RECIPIENT_NAME = "extra_recipient_name"
    const val EXTRA_PHONE_NUMBER = "extra_phone_number"
    const val EXTRA_MESSAGE_BODY = "extra_message_body"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notif_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notif_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun schedule(context: Context, message: ScheduledMessageEntity) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ScheduledMessageReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, message.id)
            putExtra(EXTRA_ACCOUNT_ID, message.accountId)
            putExtra(EXTRA_RECIPIENT_NAME, message.recipientName)
            putExtra(EXTRA_PHONE_NUMBER, message.phoneNumber)
            putExtra(EXTRA_MESSAGE_BODY, message.body)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            message.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerTime = maxOf(message.triggerAtMillis, System.currentTimeMillis() + 5_000L)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerTime,
            pendingIntent
        )
    }

    fun cancel(context: Context, reminderId: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ScheduledMessageReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
