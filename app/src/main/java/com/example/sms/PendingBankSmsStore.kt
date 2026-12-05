package com.example.sms

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.abs

object PendingBankSmsStore {
    private const val PREFS_NAME = "joghd_bank_sms_prefs"
    private const val KEY_ENABLED = "sms_auto_detect_enabled"
    private const val KEY_PENDING_JSON = "pending_transactions_json"
    private const val KEY_HANDLED_KEYS_JSON = "handled_sms_fingerprints_json"
    private const val KEY_LAST_INBOX_SYNC_MS = "last_inbox_sync_millis"
    private const val MAX_ITEMS = 40
    private const val MAX_HANDLED_FINGERPRINTS = 120
    private const val DEDUP_WINDOW_MS = 120_000L

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _pending = MutableStateFlow<List<PendingBankTransaction>>(emptyList())
    val pendingTransactions: StateFlow<List<PendingBankTransaction>> = _pending.asStateFlow()

    private val _enabled = MutableStateFlow(false)
    val autoDetectEnabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private fun fingerprintFor(tx: PendingBankTransaction): String {
        // Bucket timestamp to 2-minute window so SMS_RECEIVED and inbox sync map to the same key
        val bucket = tx.receivedAtMillis / DEDUP_WINDOW_MS
        return "${tx.bankName}|${tx.transactionType.wireKey}|${tx.amountToman}|$bucket"
    }

    fun refresh(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _enabled.value = prefs.getBoolean(KEY_ENABLED, false)
        _pending.value = loadList(prefs)
    }

    fun isEnabled(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val value = prefs.getBoolean(KEY_ENABLED, false)
        _enabled.value = value
        return value
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ENABLED, enabled).commit()
        _enabled.value = enabled
        if (enabled && prefs.getLong(KEY_LAST_INBOX_SYNC_MS, 0L) == 0L) {
            // Start tracking new SMS from now (minus 5 min grace for an immediately preceding SMS)
            prefs.edit().putLong(KEY_LAST_INBOX_SYNC_MS, System.currentTimeMillis() - 5 * 60_000L).commit()
        }
    }

    fun getLastInboxSyncMillis(context: Context): Long {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getLong(KEY_LAST_INBOX_SYNC_MS, 0L)
    }

    fun setLastInboxSyncMillis(context: Context, millis: Long) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_LAST_INBOX_SYNC_MS, millis).apply()
    }

    @Synchronized
    fun enqueue(context: Context, tx: PendingBankTransaction, allowHandledDuplicate: Boolean = false): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = loadList(prefs)
        val duplicateInPending = current.any {
            it.amountToman == tx.amountToman &&
                it.transactionType == tx.transactionType &&
                it.bankName == tx.bankName &&
                abs(it.receivedAtMillis - tx.receivedAtMillis) < DEDUP_WINDOW_MS
        }
        if (duplicateInPending) return false

        if (!allowHandledDuplicate) {
            val handled = loadHandledFingerprints(prefs)
            if (fingerprintFor(tx) in handled) return false
        }

        val updated = (listOf(tx) + current).take(MAX_ITEMS)
        // Use synchronous commit() so background BroadcastReceiver writes survive process termination
        saveListSync(prefs, updated)
        _pending.value = updated
        return true
    }

    @Synchronized
    fun remove(context: Context, transactionId: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = loadList(prefs)
        val removed = existing.firstOrNull { it.id == transactionId }
        val updated = existing.filterNot { it.id == transactionId }
        saveListSync(prefs, updated)
        if (removed != null) {
            val handled = (listOf(fingerprintFor(removed)) + loadHandledFingerprints(prefs))
                .distinct()
                .take(MAX_HANDLED_FINGERPRINTS)
            prefs.edit().putString(KEY_HANDLED_KEYS_JSON, json.encodeToString(handled)).apply()
        }
        _pending.value = updated
    }

    fun getById(context: Context, transactionId: String): PendingBankTransaction? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val list = loadList(prefs)
        _pending.value = list
        return list.firstOrNull { it.id == transactionId }
    }

    @Synchronized
    fun clearAll(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        saveListSync(prefs, emptyList())
        _pending.value = emptyList()
    }

    private fun loadList(prefs: android.content.SharedPreferences): List<PendingBankTransaction> {
        val raw = prefs.getString(KEY_PENDING_JSON, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<PendingBankTransaction>>(raw) }
            .getOrDefault(emptyList())
            .sortedByDescending { it.receivedAtMillis }
    }

    private fun loadHandledFingerprints(prefs: android.content.SharedPreferences): List<String> {
        val raw = prefs.getString(KEY_HANDLED_KEYS_JSON, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }
            .getOrDefault(emptyList())
    }

    private fun saveListSync(prefs: android.content.SharedPreferences, items: List<PendingBankTransaction>) {
        prefs.edit().putString(KEY_PENDING_JSON, json.encodeToString(items)).commit()
    }
}
