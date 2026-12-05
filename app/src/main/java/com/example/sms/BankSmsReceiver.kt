package com.example.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.notifications.ReminderNotificationManager

class BankSmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        if (!PendingBankSmsStore.isEnabled(context)) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return

        // Reassemble multi-part Persian SMS PDUs grouped by sender
        val groupedBySender = LinkedHashMap<String, StringBuilder>()
        for (sms in messages) {
            val sender = sms.displayOriginatingAddress ?: sms.originatingAddress ?: "Bank"
            val body = sms.displayMessageBody ?: sms.messageBody ?: ""
            if (body.isNotEmpty()) {
                groupedBySender.getOrPut(sender) { StringBuilder() }.append(body)
            }
        }

        val now = System.currentTimeMillis()
        for ((sender, bodyBuilder) in groupedBySender) {
            val parsed = IranBankSmsParser.parse(
                sender = sender,
                rawBody = bodyBuilder.toString(),
                receivedAtMillis = now
            ) ?: continue

            val added = PendingBankSmsStore.enqueue(context, parsed)
            if (added) {
                ReminderNotificationManager.showBankSmsNotification(context, parsed)
            }
        }
    }
}
