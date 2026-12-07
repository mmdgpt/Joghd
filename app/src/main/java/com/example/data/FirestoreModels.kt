package com.example.data

import androidx.annotation.Keep
import com.example.model.ActivityIconType
import com.example.model.ActivityItem
import com.example.model.ActivityStatus
import com.example.model.Category
import com.example.model.CategoryTone
import com.example.model.Expense
import com.example.model.ExpenseType
import com.example.model.GroupInvitePreview
import com.example.model.GroupMonthLedger
import com.example.model.PaymentMethod
import com.example.model.PaymentReminder
import com.example.model.ReminderScheduleType
import com.example.model.SharedExpense
import com.example.model.SharedGroup
import com.example.model.SharedIncome
import com.example.model.UserProfile
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal fun Timestamp?.toIsoString(): String {
    val date = this?.toDate() ?: Date()
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(date)
}

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String? = null,
    val avatarId: Int = 1,
    val card: String = "",
    val monthlyBudget: Long = 0L,
    val pushEnabled: Boolean = true,
    val activeMonth: String = "",
    val dismissedReminderIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): UserProfile = UserProfile(
        userId = userId.ifBlank { id },
        name = name.ifBlank { "کاربر جغد" },
        email = email.orEmpty(),
        avatarId = avatarId.coerceIn(1, 9),
        card = card,
        monthlyBudget = monthlyBudget.coerceAtLeast(0L),
        pushEnabled = pushEnabled
    )
}

@Keep
@IgnoreExtraProperties
data class CategoryDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val emoji: String = "🧾",
    val tone: String = "purple",
    val monthlyBudget: Long = 0L,
    val description: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): Category = Category(
        id = id,
        name = name,
        emoji = emoji,
        tone = CategoryTone.fromWire(tone),
        monthlyBudget = monthlyBudget.coerceAtLeast(0L),
        description = description,
        createdAt = createdAt.toIsoString()
    )
}

@Keep
@IgnoreExtraProperties
data class ExpenseDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val categoryId: String = "",
    val monthKey: String = "",
    val title: String = "",
    val amount: Long = 0L,
    val paymentMethod: String = "card",
    val expenseType: String = "regular",
    val note: String? = null,
    val dayOfMonth: Int = 1,
    val groupId: String? = null,
    val sharedExpenseId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): Expense = Expense(
        id = id,
        categoryId = categoryId,
        monthKey = monthKey,
        title = title,
        amount = amount.coerceAtLeast(0L),
        paymentMethod = PaymentMethod.fromWire(paymentMethod),
        expenseType = ExpenseType.fromWire(expenseType),
        note = note,
        dayOfMonth = dayOfMonth.coerceIn(1, 31),
        groupId = groupId?.takeIf { it.isNotBlank() },
        sharedExpenseId = sharedExpenseId?.takeIf { it.isNotBlank() },
        createdAt = createdAt.toIsoString()
    )
}

@Keep
@IgnoreExtraProperties
data class ActivityDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val icon: String = "expense",
    val summary: String = "",
    val detail: String = "",
    val financialLabel: String? = null,
    val status: String? = null,
    val categoryId: String? = null,
    val expenseId: String? = null,
    val monthKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toDomain(): ActivityItem = ActivityItem(
        id = id,
        icon = ActivityIconType.fromWire(icon),
        summary = summary,
        detail = detail,
        financialLabel = financialLabel,
        status = ActivityStatus.fromWire(status),
        categoryId = categoryId,
        expenseId = expenseId,
        monthKey = monthKey,
        createdAt = createdAt.toIsoString()
    )
}

@Keep
@IgnoreExtraProperties
data class PaymentReminderDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val amount: Long = 0L,
    val categoryId: String? = null,
    val scheduleType: String = "monthly",
    val dayOfMonth: Int = 1,
    val specificDate: String? = null,
    val hour: Int = 9,
    val minute: Int = 0,
    val enabled: Boolean = true,
    val note: String? = null,
    val lastPaidMonth: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): PaymentReminder = PaymentReminder(
        id = id,
        title = title,
        amount = amount.coerceAtLeast(0L),
        categoryId = categoryId?.takeIf { it.isNotBlank() },
        scheduleType = ReminderScheduleType.fromWire(scheduleType),
        dayOfMonth = dayOfMonth.coerceIn(1, 31),
        specificDate = specificDate?.takeIf { it.isNotBlank() },
        hour = hour.coerceIn(0, 23),
        minute = minute.coerceIn(0, 59),
        enabled = enabled,
        note = note?.takeIf { it.isNotBlank() },
        lastPaidMonth = lastPaidMonth?.takeIf { it.isNotBlank() },
        createdAt = createdAt.toIsoString()
    )
}

@Keep
@IgnoreExtraProperties
data class SharedGroupDoc(
    @DocumentId val id: String = "",
    val name: String = "",
    val emoji: String = "🏡",
    val tone: String = "purple",
    val description: String? = null,
    val ownerId: String = "",
    val inviteCode: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val memberAvatars: Map<String, Long> = emptyMap(),
    val latestMonthKey: String = "",
    val latestIncomeTotal: Long = 0L,
    val latestExpenseTotal: Long = 0L,
    val monthlyBudget: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toDomain(): SharedGroup = SharedGroup(
        id = id,
        name = name,
        emoji = emoji,
        tone = CategoryTone.fromWire(tone),
        description = description,
        ownerId = ownerId,
        inviteCode = inviteCode,
        memberUids = memberUids,
        memberNames = memberNames,
        memberAvatars = memberAvatars.mapValues { (_, v) -> v.toInt().coerceIn(1, 9) },
        latestMonthKey = latestMonthKey,
        latestIncomeTotal = latestIncomeTotal.coerceAtLeast(0L),
        latestExpenseTotal = latestExpenseTotal.coerceAtLeast(0L),
        monthlyBudget = monthlyBudget.coerceAtLeast(0L),
        createdAt = createdAt.toIsoString()
    )
}

@Keep
@IgnoreExtraProperties
data class GroupInviteDoc(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val groupName: String = "",
    val emoji: String = "🏡",
    val ownerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toDomain(): GroupInvitePreview = GroupInvitePreview(
        inviteCode = id,
        groupId = groupId,
        groupName = groupName,
        emoji = emoji,
        ownerId = ownerId
    )
}

internal fun parseGroupMonthLedger(
    groupId: String,
    monthKey: String,
    rawData: Map<String, Any>?
): GroupMonthLedger {
    if (rawData == null) {
        return GroupMonthLedger(groupId = groupId, monthKey = monthKey)
    }

    @Suppress("UNCHECKED_CAST")
    val rawIncomes = rawData["incomes"] as? Map<String, Any?> ?: emptyMap()
    val incomes = rawIncomes.mapNotNull { (entryId, entryVal) ->
        @Suppress("UNCHECKED_CAST")
        val map = entryVal as? Map<String, Any?> ?: return@mapNotNull null
        val amount = (map["amount"] as? Number)?.toLong() ?: return@mapNotNull null
        SharedIncome(
            id = entryId,
            title = (map["title"] as? String).orEmpty().ifBlank { "درآمد مشترک" },
            amount = amount.coerceAtLeast(0L),
            addedByUid = (map["addedByUid"] as? String).orEmpty(),
            addedByName = (map["addedByName"] as? String).orEmpty().ifBlank { "عضو گروه" },
            dayOfMonth = ((map["dayOfMonth"] as? Number)?.toInt() ?: 1).coerceIn(1, 31),
            note = map["note"] as? String,
            createdAtMillis = (map["createdAtMillis"] as? Number)?.toLong() ?: 0L
        )
    }.sortedByDescending { it.createdAtMillis }

    @Suppress("UNCHECKED_CAST")
    val rawExpenses = rawData["expenses"] as? Map<String, Any?> ?: emptyMap()
    val expenses = rawExpenses.mapNotNull { (entryId, entryVal) ->
        @Suppress("UNCHECKED_CAST")
        val map = entryVal as? Map<String, Any?> ?: return@mapNotNull null
        val amount = (map["amount"] as? Number)?.toLong() ?: return@mapNotNull null
        SharedExpense(
            id = entryId,
            title = (map["title"] as? String).orEmpty().ifBlank { "هزینه مشترک" },
            amount = amount.coerceAtLeast(0L),
            categoryEmoji = (map["categoryEmoji"] as? String).orEmpty().ifBlank { "🧾" },
            categoryLabel = (map["categoryLabel"] as? String).orEmpty().ifBlank { "سایر" },
            paidByUid = (map["paidByUid"] as? String).orEmpty(),
            paidByName = (map["paidByName"] as? String).orEmpty().ifBlank { "عضو گروه" },
            paymentMethod = PaymentMethod.fromWire(map["paymentMethod"] as? String),
            dayOfMonth = ((map["dayOfMonth"] as? Number)?.toInt() ?: 1).coerceIn(1, 31),
            note = map["note"] as? String,
            createdAtMillis = (map["createdAtMillis"] as? Number)?.toLong() ?: 0L
        )
    }.sortedByDescending { it.createdAtMillis }

    return GroupMonthLedger(
        groupId = groupId,
        monthKey = monthKey,
        incomes = incomes,
        expenses = expenses
    )
}

internal fun SharedIncome.toLedgerEntryMap(): Map<String, Any> = buildMap {
    put("title", title.trim().take(80))
    put("amount", amount)
    put("addedByUid", addedByUid)
    put("addedByName", addedByName.trim().take(60))
    put("dayOfMonth", dayOfMonth.coerceIn(1, 31))
    note?.trim()?.takeIf { it.isNotEmpty() }?.let { put("note", it.take(240)) }
    put("createdAtMillis", createdAtMillis)
}

internal fun SharedExpense.toLedgerEntryMap(): Map<String, Any> = buildMap {
    put("title", title.trim().take(80))
    put("amount", amount)
    put("categoryEmoji", categoryEmoji.trim().take(12))
    put("categoryLabel", categoryLabel.trim().take(48))
    put("paidByUid", paidByUid)
    put("paidByName", paidByName.trim().take(60))
    put("paymentMethod", paymentMethod.wireKey)
    put("dayOfMonth", dayOfMonth.coerceIn(1, 31))
    note?.trim()?.takeIf { it.isNotEmpty() }?.let { put("note", it.take(240)) }
    put("createdAtMillis", createdAtMillis)
}
