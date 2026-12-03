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
    val name: String,
    val username: String,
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

@Serializable
data class BackupCategoryDto(
    val id: String? = null,
    val name: String = "",
    val emoji: String? = null,
    val tone: String? = null,
    val monthlyBudget: Long = 0L,
    val description: String? = null,
    val createdAt: String? = null
)

@Serializable
data class BackupExpenseDto(
    val id: String? = null,
    val categoryId: String = "",
    val monthKey: String = "",
    val title: String = "",
    val amount: Long = 0L,
    val paymentMethod: String? = null,
    val expenseType: String? = null,
    val dayOfMonth: Int = 1,
    val note: String? = null,
    val createdAt: String? = null
)

@Serializable
data class BackupPayload(
    val exportedAt: String? = null,
    val monthlyBudget: Long? = null,
    val categories: List<BackupCategoryDto> = emptyList(),
    val expenses: List<BackupExpenseDto> = emptyList()
)
