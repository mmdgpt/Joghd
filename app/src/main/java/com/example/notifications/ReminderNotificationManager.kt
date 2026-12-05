package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.PaymentReminder
import com.example.model.ReminderScheduleType
import com.example.sms.PendingBankTransaction
import com.example.sms.SmsTransactionType
import com.example.util.computeNextReminderTriggerMillis
import com.example.util.formatToman
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.abs

@Serializable
private data class CachedReminderStore(
    val pushEnabled: Boolean = true,
    val reminders: List<PaymentReminder> = emptyList()
)

object ReminderNotificationManager {
    const val CHANNEL_ID = "joghd_payment_reminders"
    const val BANK_SMS_CHANNEL_ID = "joghd_bank_sms"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_AMOUNT = "extra_amount"
    const val EXTRA_NOTE = "extra_note"
    const val EXTRA_SCHEDULE_TYPE = "extra_schedule_type"
    const val EXTRA_OPEN_REMINDERS = "extra_open_reminders"
    const val EXTRA_PENDING_SMS_ID = "extra_pending_sms_id"

    private const val PREFS_NAME = "joghd_scheduled_reminders_prefs"
    private const val KEY_STORE_JSON = "store_json"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "یادآور پرداخت‌ها و مخارج ثابت",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "اعلان سررسید اجاره، قبوض، اقساط و پرداخت‌های زمان‌بندی‌شده در جغد"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
            if (manager.getNotificationChannel(BANK_SMS_CHANNEL_ID) == null) {
                val smsChannel = NotificationChannel(
                    BANK_SMS_CHANNEL_ID,
                    "تراکنش‌های پیامکی بانکی",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "شناسایی خودکار پیامک واریز و برداشت بانک برای ثبت سریع علت تراکنش در جغد"
                    enableVibration(true)
                }
                manager.createNotificationChannel(smsChannel)
            }
        }
    }

    fun hasSmsReceivePermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECEIVE_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasSmsReadPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasAllSmsPermissions(context: Context): Boolean =
        hasSmsReceivePermission(context) && hasSmsReadPermission(context)

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun buildBatteryOptimizationIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val direct = Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:${context.packageName}")
            )
            if (direct.resolveActivity(context.packageManager) != null) {
                return direct
            }
            val listIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            if (listIntent.resolveActivity(context.packageManager) != null) {
                return listIntent
            }
        }
        return buildAppDetailsIntent(context)
    }

    fun buildAppNotificationSettingsIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                return intent
            }
        }
        return buildAppDetailsIntent(context)
    }

    fun buildAppDetailsIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        )
    }

    private fun requestCodeFor(reminderId: String): Int {
        val hash = reminderId.hashCode()
        return if (hash == Int.MIN_VALUE) 1001 else abs(hash) % 900_000 + 1000
    }

    private fun buildAlarmPendingIntent(
        context: Context,
        reminderId: String,
        title: String = "",
        amount: Long = 0L,
        note: String? = null,
        scheduleType: String = ReminderScheduleType.MONTHLY.wireKey
    ): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = "com.example.joghd.REMINDER_ALARM_$reminderId"
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_AMOUNT, amount)
            putExtra(EXTRA_NOTE, note.orEmpty())
            putExtra(EXTRA_SCHEDULE_TYPE, scheduleType)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(reminderId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun scheduleReminder(context: Context, reminder: PaymentReminder) {
        ensureChannel(context)
        val triggerAt = computeNextReminderTriggerMillis(reminder)
        if (triggerAt == null) {
            cancelReminder(context, reminder.id)
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(
            context = context,
            reminderId = reminder.id,
            title = reminder.title,
            amount = reminder.amount,
            note = reminder.note,
            scheduleType = reminder.scheduleType.wireKey
        )
        try {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun cancelReminder(context: Context, reminderId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(context, reminderId)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun syncAllReminders(
        context: Context,
        reminders: List<PaymentReminder>,
        pushEnabled: Boolean
    ) {
        ensureChannel(context)
        val previous = loadStore(context)
        // Cancel any previously scheduled reminders that were removed or disabled
        previous.reminders.forEach { old ->
            val current = reminders.firstOrNull { it.id == old.id }
            if (!pushEnabled || current == null || !current.enabled) {
                cancelReminder(context, old.id)
            }
        }

        saveStore(context, CachedReminderStore(pushEnabled = pushEnabled, reminders = reminders))

        if (pushEnabled) {
            reminders.forEach { reminder ->
                if (reminder.enabled) {
                    scheduleReminder(context, reminder)
                } else {
                    cancelReminder(context, reminder.id)
                }
            }
        }
    }

    fun rescheduleFromCache(context: Context) {
        val store = loadStore(context)
        if (!store.pushEnabled) return
        ensureChannel(context)
        store.reminders.filter { it.enabled }.forEach { reminder ->
            scheduleReminder(context, reminder)
        }
    }

    fun rescheduleSingleAfterFire(context: Context, reminderId: String) {
        val store = loadStore(context)
        if (!store.pushEnabled) return
        val reminder = store.reminders.firstOrNull { it.id == reminderId } ?: return
        if (reminder.enabled && reminder.scheduleType == ReminderScheduleType.MONTHLY) {
            // Advance slightly past the trigger minute so next month is computed cleanly
            val nextMillis = computeNextReminderTriggerMillis(
                reminder = reminder,
                nowMillis = System.currentTimeMillis() + 65_000L
            ) ?: return
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pendingIntent = buildAlarmPendingIntent(
                context = context,
                reminderId = reminder.id,
                title = reminder.title,
                amount = reminder.amount,
                note = reminder.note,
                scheduleType = reminder.scheduleType.wireKey
            )
            try {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMillis, pendingIntent)
            } catch (_: SecurityException) {
                alarmManager.set(AlarmManager.RTC_WAKEUP, nextMillis, pendingIntent)
            }
        }
    }

    fun clearAllScheduled(context: Context) {
        val previous = loadStore(context)
        previous.reminders.forEach { cancelReminder(context, it.id) }
        saveStore(context, CachedReminderStore(pushEnabled = false, reminders = emptyList()))
    }

    fun showReminderNotification(
        context: Context,
        reminderId: String,
        title: String,
        amount: Long,
        note: String?
    ): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_REMINDERS, true)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            requestCodeFor(reminderId),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = buildString {
            if (amount > 0L) {
                append("مبلغ: ${formatToman(amount)} تومان")
            } else {
                append("یادآور پرداخت زمان‌بندی‌شده در جغد")
            }
            if (!note.isNullOrBlank()) {
                append(" · ")
                append(note)
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_owl)
            .setColor(0xFF5B3FD6.toInt())
            .setContentTitle("یادآور پرداخت: $title")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(requestCodeFor(reminderId), notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showBankSmsNotification(
        context: Context,
        tx: PendingBankTransaction
    ): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_PENDING_SMS_ID, tx.id)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            requestCodeFor(tx.id),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val verb = if (tx.transactionType == SmsTransactionType.WITHDRAWAL) "برداشت از" else "واریز به"
        val titleText = "$verb ${tx.bankName}: ${formatToman(tx.amountToman)} تومان"
        val bodyText = "برای مشخص کردن علت و ثبت در جغد، روی این اعلان لمس کنید."

        val notification = NotificationCompat.Builder(context, BANK_SMS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_owl)
            .setColor(0xFF5B3FD6.toInt())
            .setContentTitle(titleText)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(requestCodeFor(tx.id), notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    private fun saveStore(context: Context, store: CachedReminderStore) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_STORE_JSON, json.encodeToString(store)).apply()
    }

    private fun loadStore(context: Context): CachedReminderStore {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_STORE_JSON, null) ?: return CachedReminderStore()
        return runCatching { json.decodeFromString<CachedReminderStore>(raw) }
            .getOrDefault(CachedReminderStore())
    }
}
