package com.example.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.notifications.ReminderNotificationManager

class BankSmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val appContext = context.applicationContext
        if (!PendingBankSmsStore.isEnabled(appContext)) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return

        // Reassemble multi-part Persian SMS PDUs grouped by sender
        val groupedBySender = LinkedHashMap<String, StringBuilder>()
        var latestTimestamp = System.currentTimeMillis()
        for (sms in messages) {
            val sender = sms.displayOriginatingAddress ?: sms.originatingAddress ?: "Bank"
            val body = sms.displayMessageBody ?: sms.messageBody ?: ""
            if (sms.timestampMillis > 0L) {
                latestTimestamp = sms.timestampMillis
            }
            if (body.isNotEmpty()) {
                groupedBySender.getOrPut(sender) { StringBuilder() }.append(body)
            }
        }

        ReminderNotificationManager.ensureChannel(appContext)

        for ((sender, bodyBuilder) in groupedBySender) {
            val parsed = IranBankSmsParser.parse(
                sender = sender,
                rawBody = bodyBuilder.toString(),
                receivedAtMillis = latestTimestamp
            ) ?: continue

            val added = PendingBankSmsStore.enqueue(appContext, parsed)
            if (added) {
                ReminderNotificationManager.showBankSmsNotification(appContext, parsed)
            }
        }
        PendingBankSmsStore.setLastInboxSyncMillis(appContext, System.currentTimeMillis())
    }
}
