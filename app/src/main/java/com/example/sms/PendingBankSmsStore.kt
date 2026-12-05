package com.example.sms

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object PendingBankSmsStore {
    private const val PREFS_NAME = "joghd_bank_sms_prefs"
    private const val KEY_ENABLED = "sms_auto_detect_enabled"
    private const val KEY_PENDING_JSON = "pending_transactions_json"
    private const val MAX_ITEMS = 40
    private const val DEDUP_WINDOW_MS = 60_000L

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _pending = MutableStateFlow<List<PendingBankTransaction>>(emptyList())
    val pendingTransactions: StateFlow<List<PendingBankTransaction>> = _pending.asStateFlow()

    private val _enabled = MutableStateFlow(false)
    val autoDetectEnabled: StateFlow<Boolean> = _enabled.asStateFlow()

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
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
        _enabled.value = enabled
    }

    @Synchronized
    fun enqueue(context: Context, tx: PendingBankTransaction): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = loadList(prefs)
        val duplicate = current.any {
            it.amountToman == tx.amountToman &&
                it.transactionType == tx.transactionType &&
                it.bankName == tx.bankName &&
                kotlin.math.abs(it.receivedAtMillis - tx.receivedAtMillis) < DEDUP_WINDOW_MS
        }
        if (duplicate) return false

        val updated = (listOf(tx) + current).take(MAX_ITEMS)
        saveList(prefs, updated)
        _pending.value = updated
        return true
    }

    @Synchronized
    fun remove(context: Context, transactionId: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updated = loadList(prefs).filterNot { it.id == transactionId }
        saveList(prefs, updated)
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
        saveList(prefs, emptyList())
        _pending.value = emptyList()
    }

    private fun loadList(prefs: android.content.SharedPreferences): List<PendingBankTransaction> {
        val raw = prefs.getString(KEY_PENDING_JSON, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<PendingBankTransaction>>(raw) }
            .getOrDefault(emptyList())
            .sortedByDescending { it.receivedAtMillis }
    }

    private fun saveList(prefs: android.content.SharedPreferences, items: List<PendingBankTransaction>) {
        prefs.edit().putString(KEY_PENDING_JSON, json.encodeToString(items)).apply()
    }
}
