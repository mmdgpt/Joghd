package com.example.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.example.notifications.ReminderNotificationManager

/**
 * Catch-up scanner that checks recent SMS inbox messages received while the app was closed
 * or restricted by OEM battery savers (e.g. Xiaomi MIUI/HyperOS, Samsung Sleeping Apps).
 * Deduplicates cleanly against transactions already captured by BankSmsReceiver or previously handled.
 */
object BankSmsInboxSync {

    private const val MAX_SCAN_COUNT = 30
    private const val INITIAL_LOOKBACK_MS = 12 * 60 * 60_000L // 12 hours max on first sync

    fun hasReadSmsPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun syncMissedBankSms(context: Context, notifyIfFound: Boolean = false): Int {
        val appContext = context.applicationContext
        if (!PendingBankSmsStore.isEnabled(appContext)) return 0
        if (!hasReadSmsPermission(appContext)) return 0

        val now = System.currentTimeMillis()
        val storedSince = PendingBankSmsStore.getLastInboxSyncMillis(appContext)
        // Look back with a small 2-minute overlap; dedup fingerprints prevent duplicates
        val sinceMillis = if (storedSince > 0L) {
            (storedSince - 120_000L).coerceAtLeast(now - INITIAL_LOOKBACK_MS)
        } else {
            now - 10 * 60_000L
        }

        var newlyAdded = 0
        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )
        val selection = "${Telephony.Sms.DATE} >= ?"
        val selectionArgs = arrayOf(sinceMillis.toString())
        val sortOrder = "${Telephony.Sms.DATE} DESC"

        runCatching {
            appContext.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val addrIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)
                if (addrIdx < 0 || bodyIdx < 0 || dateIdx < 0) return@use

                var scanned = 0
                while (cursor.moveToNext() && scanned < MAX_SCAN_COUNT) {
                    scanned++
                    val sender = cursor.getString(addrIdx) ?: continue
                    val body = cursor.getString(bodyIdx) ?: continue
                    val dateMs = cursor.getLong(dateIdx).takeIf { it > 0L } ?: now

                    val parsed = IranBankSmsParser.parse(
                        sender = sender,
                        rawBody = body,
                        receivedAtMillis = dateMs
                    ) ?: continue

                    val added = PendingBankSmsStore.enqueue(appContext, parsed)
                    if (added) {
                        newlyAdded++
                        if (notifyIfFound) {
                            ReminderNotificationManager.showBankSmsNotification(appContext, parsed)
                        }
                    }
                }
            }
        }

        PendingBankSmsStore.setLastInboxSyncMillis(appContext, now)
        PendingBankSmsStore.refresh(appContext)
        return newlyAdded
    }
}
