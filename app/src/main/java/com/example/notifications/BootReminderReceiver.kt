package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.sms.BankSmsInboxSync

class BootReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val appContext = context.applicationContext
            ReminderNotificationManager.rescheduleFromCache(appContext)
            MonthlyReportNotificationManager.rescheduleFromCache(appContext)
            BankSmsInboxSync.syncMissedBankSms(appContext, notifyIfFound = true)
        }
    }
}
