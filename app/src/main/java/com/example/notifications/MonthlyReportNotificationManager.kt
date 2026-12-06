package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.model.Category
import com.example.model.Expense
import com.example.util.MonthlyInsightAnalyzer
import com.example.util.computeNextEndOfJalaliMonthTrigger
import com.example.util.getCurrentJalaliMonthKey
import com.example.util.getMonthLabel
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class CachedMonthlyReportStore(
    val featureEnabled: Boolean = true,
    val pushEnabled: Boolean = true,
    val monthKey: String = "",
    val title: String = "",
    val body: String = "",
    val userName: String = "",
    val totalSpent: Long = 0L,
    val splurgeAmount: Long = 0L
)

object MonthlyReportNotificationManager {
    const val CHANNEL_ID = "joghd_monthly_report"
    const val EXTRA_OPEN_MONTHLY_REPORT = "extra_open_monthly_report"
    const val EXTRA_MONTHLY_REPORT_MONTH = "extra_monthly_report_month"
    const val ACTION_END_OF_MONTH_REPORT = "com.example.joghd.ACTION_END_OF_MONTH_REPORT"

    const val DEFAULT_HOUR = 20
    const val DEFAULT_MINUTE = 30

    private const val ALARM_REQUEST_CODE = 942_301
    private const val NOTIFICATION_ID = 942_302
    private const val PREFS_NAME = "joghd_monthly_report_prefs"
    private const val KEY_STORE_JSON = "monthly_report_store_json"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "گزارش پایان ماه و تحلیل ولخرجی",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "ارسال گزارش کامل مخارج، میزان ولخرجی و بیشترین دسته‌های خرج در روز آخر هر ماه شمسی"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun isFeatureEnabled(context: Context): Boolean = loadStore(context).featureEnabled

    fun setFeatureEnabled(context: Context, enabled: Boolean, pushEnabled: Boolean) {
        ensureChannel(context)
        val current = loadStore(context)
        val updated = current.copy(featureEnabled = enabled, pushEnabled = pushEnabled)
        saveStore(context, updated)
        if (enabled && pushEnabled) {
            scheduleNextEndOfMonthAlarm(context)
        } else {
            cancelScheduledAlarm(context)
        }
    }

    fun syncSnapshotAndSchedule(
        context: Context,
        categories: List<Category>,
        expenses: List<Expense>,
        monthlyBudgetCap: Long,
        userName: String,
        pushEnabled: Boolean
    ) {
        ensureChannel(context)
        val currentMonthKey = getCurrentJalaliMonthKey()
        val report = MonthlyInsightAnalyzer.analyzeMonth(
            categories = categories,
            expenses = expenses,
            monthKey = currentMonthKey,
            monthlyBudgetCap = monthlyBudgetCap,
            userName = userName
        )

        val existing = loadStore(context)
        val updated = existing.copy(
            pushEnabled = pushEnabled,
            monthKey = currentMonthKey,
            title = report.notificationTitle,
            body = report.notificationBody,
            userName = userName,
            totalSpent = report.totalSpent,
            splurgeAmount = report.splurgeAmount
        )
        saveStore(context, updated)

        if (updated.featureEnabled && updated.pushEnabled) {
            scheduleNextEndOfMonthAlarm(context)
        } else {
            cancelScheduledAlarm(context)
        }
    }

    fun scheduleNextEndOfMonthAlarm(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        ensureChannel(context)
        val (triggerMillis, targetMonthKey) = computeNextEndOfJalaliMonthTrigger(
            nowMillis = nowMillis,
            hour = DEFAULT_HOUR,
            minute = DEFAULT_MINUTE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(context, targetMonthKey)
        try {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        }
    }

    fun rescheduleFromCache(context: Context) {
        val store = loadStore(context)
        if (store.featureEnabled && store.pushEnabled) {
            scheduleNextEndOfMonthAlarm(context)
        }
    }

    fun cancelScheduledAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(context, "")
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun clearOnSignOut(context: Context) {
        cancelScheduledAlarm(context)
        val current = loadStore(context)
        saveStore(
            context,
            CachedMonthlyReportStore(
                featureEnabled = current.featureEnabled,
                pushEnabled = false
            )
        )
    }

    fun fireEndOfMonthNotification(context: Context, targetMonthKey: String?): Boolean {
        ensureChannel(context)
        val store = loadStore(context)
        val monthKey = targetMonthKey?.takeIf { it.isNotBlank() } ?: getCurrentJalaliMonthKey()
        if (!store.featureEnabled || !store.pushEnabled) return false
        if (!ReminderNotificationManager.hasNotificationPermission(context)) return false

        val monthLabel = getMonthLabel(monthKey)
        val hasMatchingSnapshot = store.monthKey == monthKey && store.body.isNotBlank()

        val title = if (hasMatchingSnapshot && store.title.isNotBlank()) {
            store.title
        } else {
            "🦉 گزارش پایان $monthLabel جغد آماده است"
        }

        val body = if (hasMatchingSnapshot) {
            store.body
        } else {
            "روز آخر $monthLabel رسید! برای دیدن گزارش کامل مخارج، میزان ولخرجی و بیشترین خرج‌های این ماه لمس کن."
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_MONTHLY_REPORT, true)
            putExtra(EXTRA_MONTHLY_REPORT_MONTH, monthKey)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_owl)
            .setColor(0xFF5B3FD6.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun buildAlarmPendingIntent(context: Context, monthKey: String): PendingIntent {
        val intent = Intent(context, EndOfMonthReportReceiver::class.java).apply {
            action = ACTION_END_OF_MONTH_REPORT
            putExtra(EXTRA_MONTHLY_REPORT_MONTH, monthKey)
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun saveStore(context: Context, store: CachedMonthlyReportStore) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_STORE_JSON, json.encodeToString(store)).apply()
    }

    private fun loadStore(context: Context): CachedMonthlyReportStore {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_STORE_JSON, null) ?: return CachedMonthlyReportStore()
        return runCatching { json.decodeFromString<CachedMonthlyReportStore>(raw) }
            .getOrDefault(CachedMonthlyReportStore())
    }
}
