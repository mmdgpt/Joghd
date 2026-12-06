package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class EndOfMonthReportReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val monthKey = intent.getStringExtra(MonthlyReportNotificationManager.EXTRA_MONTHLY_REPORT_MONTH)
        MonthlyReportNotificationManager.fireEndOfMonthNotification(appContext, monthKey)
        // Advance past the current trigger minute to schedule the last day of next Jalali month
        MonthlyReportNotificationManager.scheduleNextEndOfMonthAlarm(
            context = appContext,
            nowMillis = System.currentTimeMillis() + 65_000L
        )
    }
}
