package com.example.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

enum class PaymentMethod(val wireKey: String, val label: String) {
    CARD("card", "کارت بانکی"),
    CASH("cash", "نقدی"),
    ONLINE("online", "پرداخت آنلاین");

    companion object {
        fun fromWire(value: String?): PaymentMethod =
            entries.firstOrNull { it.wireKey == value } ?: CARD
    }
}

enum class ExpenseType(val wireKey: String) {
    REGULAR("regular"),
    RECURRING("recurring");

    companion object {
        fun fromWire(value: String?): ExpenseType =
            entries.firstOrNull { it.wireKey == value } ?: REGULAR
    }
}

enum class TabPage {
    HOME,
    GROUPS,
    CATEGORIES,
    ACTIVITY,
    PROFILE
}

enum class HomeMoodState {
    NO_EXPENSES,
    SETTLED,
    HEALTHY,
    WARNING,
    OVERBUDGET
}

enum class CategoryTone(val wireKey: String, val bgHex: Long) {
    PURPLE("purple", 0xFFEEE9FF),
    ROSE("rose", 0xFFFDE8EC),
    SKY("sky", 0xFFE0F2FE),
    SLATE("slate", 0xFFE9EDF5),
    AMBER("amber", 0xFFFEF3C7),
    EMERALD("emerald", 0xFFE3F5EC);

    val bgColor: Color get() = Color(bgHex)

    companion object {
        fun fromWire(value: String?): CategoryTone =
            entries.firstOrNull { it.wireKey == value } ?: PURPLE
    }
}

enum class ActivityIconType(val wireKey: String) {
    EXPENSE("expense"),
    CATEGORY("category"),
    BUDGET("budget"),
    DELETE("delete");

    companion object {
        fun fromWire(value: String?): ActivityIconType =
            entries.firstOrNull { it.wireKey == value } ?: EXPENSE
    }
}

enum class ActivityStatus(val wireKey: String) {
    DEBT("debt"),
    CREDIT("credit"),
    NEUTRAL("neutral");

    companion object {
        fun fromWire(value: String?): ActivityStatus? =
            entries.firstOrNull { it.wireKey == value }
    }
}

enum class CategoryBudgetStatus {
    EMPTY,
    GOOD,
    NEAR,
    OVER
}

data class UserProfile(
    val userId: String = "",
    val name: String,
    val email: String = "",
    val avatarId: Int = 1,
    val card: String = "",
    val monthlyBudget: Long = 0L,
    val pushEnabled: Boolean = true
)

data class Category(
    val id: String,
    val name: String,
    val emoji: String,
    val tone: CategoryTone,
    val monthlyBudget: Long,
    val description: String? = null,
    val createdAt: String
)

data class Expense(
    val id: String,
    val categoryId: String,
    val monthKey: String,
    val title: String,
    val amount: Long,
    val paymentMethod: PaymentMethod,
    val expenseType: ExpenseType,
    val note: String? = null,
    val dayOfMonth: Int,
    val groupId: String? = null,
    val sharedExpenseId: String? = null,
    val createdAt: String
)

data class ActivityItem(
    val id: String,
    val icon: ActivityIconType,
    val summary: String,
    val detail: String,
    val financialLabel: String? = null,
    val status: ActivityStatus? = null,
    val categoryId: String? = null,
    val expenseId: String? = null,
    val monthKey: String,
    val createdAt: String
)

data class SharedGroup(
    val id: String,
    val name: String,
    val emoji: String,
    val tone: CategoryTone,
    val description: String? = null,
    val ownerId: String,
    val inviteCode: String,
    val memberUids: List<String>,
    val memberNames: Map<String, String>,
    val memberAvatars: Map<String, Int>,
    val latestMonthKey: String,
    val latestIncomeTotal: Long,
    val latestExpenseTotal: Long,
    val monthlyBudget: Long = 0L,
    val createdAt: String
) {
    val memberCount: Int get() = memberUids.size
    val latestBalance: Long get() = latestIncomeTotal - latestExpenseTotal
}

data class GroupInvitePreview(
    val inviteCode: String,
    val groupId: String,
    val groupName: String,
    val emoji: String,
    val ownerId: String
)

data class SharedIncome(
    val id: String,
    val title: String,
    val amount: Long,
    val addedByUid: String,
    val addedByName: String,
    val dayOfMonth: Int,
    val note: String? = null,
    val createdAtMillis: Long
)

data class SharedExpense(
    val id: String,
    val title: String,
    val amount: Long,
    val categoryEmoji: String,
    val categoryLabel: String,
    val paidByUid: String,
    val paidByName: String,
    val paymentMethod: PaymentMethod,
    val dayOfMonth: Int,
    val note: String? = null,
    val createdAtMillis: Long
)

data class GroupMonthLedger(
    val groupId: String,
    val monthKey: String,
    val incomes: List<SharedIncome> = emptyList(),
    val expenses: List<SharedExpense> = emptyList()
) {
    val totalIncome: Long get() = incomes.sumOf { it.amount }
    val totalExpense: Long get() = expenses.sumOf { it.amount }
    val remainingBalance: Long get() = totalIncome - totalExpense
    val percentSpent: Int
        get() = when {
            totalIncome > 0L -> ((totalExpense.toDouble() / totalIncome.toDouble()) * 100.0).toInt()
            totalExpense > 0L -> 100
            else -> 0
        }
}

data class GroupMemberStats(
    val uid: String,
    val name: String,
    val avatarId: Int,
    val owner: Boolean,
    val incomeContributed: Long,
    val expensePaid: Long
)

data class BankInfo(
    val name: String,
    val shortName: String,
    val colorHex: Long,
    val bgHex: Long
)

data class CategorySummary(
    val category: Category,
    val spent: Long,
    val budget: Long,
    val remaining: Long,
    val percentUsed: Int,
    val count: Int,
    val status: CategoryBudgetStatus
)

data class MonthSummary(
    val monthKey: String,
    val totalSpent: Long,
    val totalBudget: Long,
    val remaining: Long,
    val percentUsed: Int,
    val expenseCount: Int,
    val recurringTotal: Long,
    val dailyAverage: Long,
    val mood: HomeMoodState,
    val categorySummaries: List<CategorySummary>,
    val overBudgetCategories: List<CategorySummary>,
    val nearLimitCategories: List<CategorySummary>,
    val paymentBreakdown: Map<PaymentMethod, Long>
)

enum class ReminderScheduleType(val wireKey: String, val label: String) {
    MONTHLY("monthly", "ماهانه ثابت"),
    SPECIFIC_DATE("specific_date", "تاریخ مشخص");

    companion object {
        fun fromWire(value: String?): ReminderScheduleType =
            entries.firstOrNull { it.wireKey == value } ?: MONTHLY
    }
}

@Serializable
data class PaymentReminder(
    val id: String,
    val title: String,
    val amount: Long = 0L,
    val categoryId: String? = null,
    val scheduleType: ReminderScheduleType = ReminderScheduleType.MONTHLY,
    val dayOfMonth: Int = 1,
    val specificDate: String? = null, // Jalali YYYY-MM-DD when SPECIFIC_DATE
    val hour: Int = 9,
    val minute: Int = 0,
    val enabled: Boolean = true,
    val note: String? = null,
    val lastPaidMonth: String? = null,
    val createdAt: String = ""
)

val REMINDER_QUICK_PRESETS = listOf(
    "اجاره خانه",
    "قسط وام",
    "شارژ ساختمان",
    "قبض برق و گاز",
    "اینترنت و موبایل",
    "بیمه و سرویس خودرو"
)

data class WorkspaceState(
    val profile: UserProfile,
    val activeMonth: String,
    val dismissedReminderIds: List<String>,
    val categories: List<Category>,
    val expenses: List<Expense>,
    val activities: List<ActivityItem>
)

enum class OwlAccessory {
    NONE,
    GLASSES,
    CROWN,
    SCARF,
    HEADPHONES,
    HAT,
    COIN,
    MOON,
    LEAF
}

data class OwlAvatarOption(
    val id: Int,
    val label: String,
    val bgHex: Long,
    val owlColorHex: Long,
    val accessory: OwlAccessory
)

data class CategoryEmojiChoice(
    val emoji: String,
    val label: String,
    val tone: CategoryTone
)

val OWL_AVATARS = listOf(
    OwlAvatarOption(1, "کلاسیک", 0xFFE7E2FF, 0xFF6B4FE0, OwlAccessory.NONE),
    OwlAvatarOption(2, "عینکی", 0xFFE0F2FE, 0xFF3E63A8, OwlAccessory.GLASSES),
    OwlAvatarOption(3, "تاج‌دار", 0xFFFEF3C7, 0xFF8B5CF6, OwlAccessory.CROWN),
    OwlAvatarOption(4, "شال‌گردنی", 0xFFFDE8EC, 0xFF53408C, OwlAccessory.SCARF),
    OwlAvatarOption(5, "هدفون", 0xFFEEE9FF, 0xFF2D4573, OwlAccessory.HEADPHONES),
    OwlAvatarOption(6, "کلاه‌دار", 0xFFFFEDD5, 0xFF6E4B9E, OwlAccessory.HAT),
    OwlAvatarOption(7, "سکه‌دار", 0xFFE3F5EC, 0xFF3A7B61, OwlAccessory.COIN),
    OwlAvatarOption(8, "شب‌زنده‌دار", 0xFFE6E9F5, 0xFF25355C, OwlAccessory.MOON),
    OwlAvatarOption(9, "طبیعت‌دوست", 0xFFDCFCE7, 0xFF4B7F52, OwlAccessory.LEAF)
)

val CATEGORY_EMOJI_CHOICES = listOf(
    CategoryEmojiChoice("🏠", "خانه و اجاره", CategoryTone.PURPLE),
    CategoryEmojiChoice("🛒", "خرید و خوراک", CategoryTone.EMERALD),
    CategoryEmojiChoice("🍽️", "رستوران و کافه", CategoryTone.AMBER),
    CategoryEmojiChoice("🚗", "رفت‌وآمد", CategoryTone.SKY),
    CategoryEmojiChoice("💡", "قبض و اینترنت", CategoryTone.SLATE),
    CategoryEmojiChoice("🏥", "درمان و سلامت", CategoryTone.ROSE),
    CategoryEmojiChoice("🎬", "تفریح و سینما", CategoryTone.PURPLE),
    CategoryEmojiChoice("👕", "پوشاک", CategoryTone.ROSE),
    CategoryEmojiChoice("📚", "آموزش و کتاب", CategoryTone.SKY),
    CategoryEmojiChoice("🏋️", "ورزش و باشگاه", CategoryTone.EMERALD),
    CategoryEmojiChoice("🎁", "هدیه و مناسبت", CategoryTone.AMBER),
    CategoryEmojiChoice("✈️", "سفر", CategoryTone.SKY),
    CategoryEmojiChoice("📱", "دیجیتال", CategoryTone.SLATE),
    CategoryEmojiChoice("🐾", "حیوان خانگی", CategoryTone.AMBER),
    CategoryEmojiChoice("💳", "قسط و وام", CategoryTone.ROSE),
    CategoryEmojiChoice("💼", "کار و ابزار", CategoryTone.SLATE),
    CategoryEmojiChoice("🌿", "گل و گیاه", CategoryTone.EMERALD),
    CategoryEmojiChoice("🧾", "سایر", CategoryTone.PURPLE)
)

val GROUP_EMOJI_CHOICES = listOf(
    CategoryEmojiChoice("🏡", "خانه و خانواده", CategoryTone.PURPLE),
    CategoryEmojiChoice("🤝", "دخل‌وخرج مشترک", CategoryTone.EMERALD),
    CategoryEmojiChoice("✈️", "سفر و گردش", CategoryTone.SKY),
    CategoryEmojiChoice("🏢", "هم‌اتاقی", CategoryTone.SLATE),
    CategoryEmojiChoice("🎉", "دورهمی و مهمانی", CategoryTone.AMBER),
    CategoryEmojiChoice("💼", "تیم و پروژه", CategoryTone.ROSE),
    CategoryEmojiChoice("🛒", "خرید مشترک", CategoryTone.EMERALD),
    CategoryEmojiChoice("🚗", "ماشین و مسیر", CategoryTone.SKY)
)

/**
 * Normalizes a 6..12 char uppercase alphanumeric group invite code (supporting Persian/Arabic digits).
 */
fun normalizeGroupCode(rawInput: String): String? {
    val sb = StringBuilder(rawInput.length)
    for (ch in rawInput) {
        when (ch) {
            in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
            in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
            in 'a'..'z' -> sb.append(ch.uppercaseChar())
            in 'A'..'Z', in '0'..'9' -> sb.append(ch)
        }
    }
    val cleanCode = sb.toString()
    return if (cleanCode.length in 6..12) cleanCode else null
}

