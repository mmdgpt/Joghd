package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getStringExtra(ReminderNotificationManager.EXTRA_REMINDER_ID) ?: return
        val title = intent.getStringExtra(ReminderNotificationManager.EXTRA_TITLE).orEmpty().ifBlank { "پرداخت زمان‌بندی‌شده" }
        val amount = intent.getLongExtra(ReminderNotificationManager.EXTRA_AMOUNT, 0L)
        val note = intent.getStringExtra(ReminderNotificationManager.EXTRA_NOTE)

        ReminderNotificationManager.showReminderNotification(
            context = context,
            reminderId = reminderId,
            title = title,
            amount = amount,
            note = note
        )
        ReminderNotificationManager.rescheduleSingleAfterFire(context, reminderId)
    }
}
