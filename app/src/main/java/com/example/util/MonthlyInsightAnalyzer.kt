package com.example.util

import com.example.model.Category
import com.example.model.CategoryTone
import com.example.model.Expense
import com.example.model.ExpenseType
import com.example.model.PaymentMethod
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class SplurgeVerdict(val badgeLabel: String) {
    NO_DATA("بدون خرج ثبت‌شده"),
    SUPER_SAVER("مدیریت طلایی و اقتصادی"),
    BALANCED("متعادل و باحساب‌وکتاب"),
    MODERATE_SPLURGE("کمی ولخرجی داشتی!"),
    HEAVY_SPLURGE("ولخرجی حسابی این ماه!")
}

enum class InsightSeverity {
    GOOD,
    INFO,
    WARNING,
    DANGER
}

data class CategorySpendInsight(
    val categoryId: String,
    val name: String,
    val emoji: String,
    val tone: CategoryTone,
    val spent: Long,
    val budget: Long,
    val overBudgetAmount: Long,
    val sharePercent: Int,
    val prevMonthSpent: Long,
    val deltaVsPrevPercent: Int?,
    val expenseCount: Int,
    val isFoodOrSnack: Boolean,
    val isSplurgeFlagged: Boolean,
    val tagLabel: String
)

data class MonthlyInsightHighlight(
    val emoji: String,
    val title: String,
    val detail: String,
    val severity: InsightSeverity
)

data class MonthlySpendingReport(
    val monthKey: String,
    val monthLabel: String,
    val totalSpent: Long,
    val totalBudget: Long,
    val remainingBudget: Long,
    val percentBudgetUsed: Int,
    val prevMonthKey: String,
    val prevMonthLabel: String,
    val prevMonthSpent: Long,
    val monthChangePercent: Int?,
    val expenseCount: Int,
    val dailyAverage: Long,
    val recurringTotal: Long,
    val nonRecurringTotal: Long,
    val paymentBreakdown: Map<PaymentMethod, Long>,
    val splurgeAmount: Long,
    val splurgeScore: Int,
    val verdict: SplurgeVerdict,
    val headline: String,
    val subheadline: String,
    val notificationTitle: String,
    val notificationBody: String,
    val topCulpritCategory: CategorySpendInsight?,
    val foodAndSnackTotal: Long,
    val foodAndSnackSharePercent: Int,
    val foodAndSnackCount: Int,
    val categoryInsights: List<CategorySpendInsight>,
    val highlights: List<MonthlyInsightHighlight>,
    val biggestExpenseTitle: String?,
    val biggestExpenseAmount: Long,
    val biggestExpenseCategory: String?,
    val biggestExpenseDay: Int?,
    val busiestDayOfMonth: Int?,
    val busiestDayAmount: Long,
    val nextMonthTip: String
)

object MonthlyInsightAnalyzer {

    private val FOOD_SNACK_KEYWORDS = listOf(
        "خوراک", "خوراکی", "غذا", "رستوران", "کافه", "فست", "پیتزا", "برگر",
        "ساندویچ", "قهوه", "بستنی", "شیرینی", "کیک", "تنقلات", "چیپس", "پفک",
        "آجیل", "نوشیدنی", "اسنپ فود", "اسنپ‌فود", "میوه", "سوپر", "نان",
        "صبحانه", "ناهار", "شام", "چای", "آبمیوه", "دسر", "شکلات"
    )

    private val FOOD_SNACK_EMOJIS = setOf(
        "🍽️", "🍽", "🍔", "🍕", "☕", "🍰", "🍩", "🍟", "🥪", "🍣", "🍜", "🍦", "🛒"
    )

    private val LIFESTYLE_KEYWORDS = listOf(
        "تفریح", "سینما", "گردش", "سفر", "پوشاک", "لباس", "خرید", "هدیه",
        "مهمانی", "دورهمی", "بازی", "گیم", "آرایش", "زیبایی", "اکسسوری", "کادو"
    )

    private val LIFESTYLE_EMOJIS = setOf(
        "🎬", "👕", "🎁", "✈️", "✈", "🎉", "🛍️", "🛍", "🎮"
    )

    private val ESSENTIAL_KEYWORDS = listOf(
        "اجاره", "خانه", "مسکن", "قبض", "قسط", "وام", "درمان", "سلامت",
        "دارو", "دکتر", "بیمه", "شارژ", "اینترنت", "آموزش", "شهریه", "حمل", "رفت"
    )

    private fun isFoodCategory(category: Category): Boolean {
        val text = "${category.name} ${category.description.orEmpty()}".lowercase()
        return category.emoji in FOOD_SNACK_EMOJIS || FOOD_SNACK_KEYWORDS.any { text.contains(it) }
    }

    private fun isFoodExpense(expense: Expense, category: Category?): Boolean {
        if (category != null && isFoodCategory(category)) return true
        val text = "${expense.title} ${expense.note.orEmpty()}".lowercase()
        return FOOD_SNACK_KEYWORDS.any { text.contains(it) }
    }

    private fun isDiscretionaryCategory(category: Category): Boolean {
        val text = "${category.name} ${category.description.orEmpty()}".lowercase()
        if (ESSENTIAL_KEYWORDS.any { text.contains(it) }) return false
        return isFoodCategory(category) ||
            category.emoji in LIFESTYLE_EMOJIS ||
            LIFESTYLE_KEYWORDS.any { text.contains(it) }
    }

    fun analyzeMonth(
        categories: List<Category>,
        expenses: List<Expense>,
        monthKey: String,
        monthlyBudgetCap: Long,
        userName: String = ""
    ): MonthlySpendingReport {
        val monthLabel = getMonthLabel(monthKey)
        val prevMonthKey = shiftJalaliMonth(monthKey, -1)
        val prevMonthLabel = getMonthLabel(prevMonthKey)

        val monthExpenses = expenses.filter { it.monthKey == monthKey }
        val prevMonthExpenses = expenses.filter { it.monthKey == prevMonthKey }
        val categoryMap = categories.associateBy { it.id }

        val totalSpent = monthExpenses.sumOf { it.amount }
        val prevMonthSpent = prevMonthExpenses.sumOf { it.amount }
        val sumCategoryBudgets = categories.sumOf { it.monthlyBudget.coerceAtLeast(0L) }
        val totalBudget = if (monthlyBudgetCap > 0L) monthlyBudgetCap else sumCategoryBudgets
        val remainingBudget = totalBudget - totalSpent
        val percentBudgetUsed = when {
            totalBudget > 0L -> ((totalSpent.toDouble() / totalBudget.toDouble()) * 100.0).roundToInt()
            totalSpent > 0L -> 100
            else -> 0
        }

        val monthChangePercent: Int? = if (prevMonthSpent > 0L && totalSpent > 0L) {
            (((totalSpent - prevMonthSpent).toDouble() / prevMonthSpent.toDouble()) * 100.0).roundToInt()
        } else {
            null
        }

        val recurringTotal = monthExpenses
            .filter { it.expenseType == ExpenseType.RECURRING }
            .sumOf { it.amount }
        val nonRecurringTotal = (totalSpent - recurringTotal).coerceAtLeast(0L)

        val paymentBreakdown = mutableMapOf(
            PaymentMethod.CARD to 0L,
            PaymentMethod.CASH to 0L,
            PaymentMethod.ONLINE to 0L
        )
        monthExpenses.forEach { exp ->
            paymentBreakdown[exp.paymentMethod] = (paymentBreakdown[exp.paymentMethod] ?: 0L) + exp.amount
        }

        val daysDivisor = run {
            val currentKey = getCurrentJalaliMonthKey()
            if (monthKey == currentKey) {
                getCurrentJalaliDay().coerceAtLeast(1)
            } else {
                val parts = monthKey.split("-")
                val y = parts.getOrNull(0)?.toIntOrNull()
                val m = parts.getOrNull(1)?.toIntOrNull()
                if (y != null && m != null) daysInJalaliMonth(y, m) else 30
            }
        }
        val dailyAverage = if (monthExpenses.isNotEmpty()) {
            (totalSpent.toDouble() / daysDivisor.toDouble()).roundToLong()
        } else {
            0L
        }

        // Empty month fast path
        if (monthExpenses.isEmpty()) {
            val notifTitle = "گزارش پایان $monthLabel جغد آماده است"
            val notifBody = "در $monthLabel هیچ خرجی ثبت نشده است. برای بررسی بودجه و برنامه‌ریزی ماه جدید وارد جغد شو."
            return MonthlySpendingReport(
                monthKey = monthKey,
                monthLabel = monthLabel,
                totalSpent = 0L,
                totalBudget = totalBudget,
                remainingBudget = totalBudget,
                percentBudgetUsed = 0,
                prevMonthKey = prevMonthKey,
                prevMonthLabel = prevMonthLabel,
                prevMonthSpent = prevMonthSpent,
                monthChangePercent = null,
                expenseCount = 0,
                dailyAverage = 0L,
                recurringTotal = 0L,
                nonRecurringTotal = 0L,
                paymentBreakdown = paymentBreakdown,
                splurgeAmount = 0L,
                splurgeScore = 0,
                verdict = SplurgeVerdict.NO_DATA,
                headline = "در $monthLabel هنوز خرجی ثبت نشده!",
                subheadline = "با ثبت مخارج روزانه یا فعال‌سازی تشخیص پیامک بانکی، جغد آخر ماه گزارش دقیق ولخرجی‌ها رو برات آماده می‌کنه.",
                notificationTitle = notifTitle,
                notificationBody = notifBody,
                topCulpritCategory = null,
                foodAndSnackTotal = 0L,
                foodAndSnackSharePercent = 0,
                foodAndSnackCount = 0,
                categoryInsights = emptyList(),
                highlights = listOf(
                    MonthlyInsightHighlight(
                        emoji = "🦉",
                        title = "پرونده این ماه هنوز خالیه",
                        detail = "هیچ تراکنشی در $monthLabel ثبت نشده تا جغد الگوی خرج‌کردنت رو تحلیل کنه.",
                        severity = InsightSeverity.INFO
                    )
                ),
                biggestExpenseTitle = null,
                biggestExpenseAmount = 0L,
                biggestExpenseCategory = null,
                biggestExpenseDay = null,
                busiestDayOfMonth = null,
                busiestDayAmount = 0L,
                nextMonthTip = "برای ماه بعد برای دسته‌های مهم مثل خوراک و تفریح سقف بودجه مشخص کن تا جغد به موقع هشدار بده."
            )
        }

        // Food & snack dedicated aggregation (covers both food categories and food-titled expenses)
        val foodExpenses = monthExpenses.filter { isFoodExpense(it, categoryMap[it.categoryId]) }
        val foodAndSnackTotal = foodExpenses.sumOf { it.amount }
        val foodAndSnackCount = foodExpenses.size
        val foodAndSnackSharePercent = if (totalSpent > 0L) {
            ((foodAndSnackTotal.toDouble() / totalSpent.toDouble()) * 100.0).roundToInt()
        } else 0

        // Per-category insights
        val prevByCat = prevMonthExpenses.groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val rawCategoryInsights = categories.mapNotNull { cat ->
            val catExpenses = monthExpenses.filter { it.categoryId == cat.id }
            val spent = catExpenses.sumOf { it.amount }
            if (spent <= 0L) return@mapNotNull null
            val budget = cat.monthlyBudget.coerceAtLeast(0L)
            val overBudget = if (budget > 0L) (spent - budget).coerceAtLeast(0L) else 0L
            val share = ((spent.toDouble() / totalSpent.toDouble()) * 100.0).roundToInt()
            val prevSpent = prevByCat[cat.id] ?: 0L
            val deltaPercent = if (prevSpent > 0L) {
                (((spent - prevSpent).toDouble() / prevSpent.toDouble()) * 100.0).roundToInt()
            } else null

            val isFood = isFoodCategory(cat)
            val isDiscretionary = isDiscretionaryCategory(cat)
            val highShareSpike = isDiscretionary && share >= 30 && catExpenses.size >= 2
            val jumpVsPrev = deltaPercent != null && deltaPercent >= 35 && spent >= 200_000L
            val isSplurgeFlagged = overBudget > 0L || highShareSpike || jumpVsPrev

            val tagLabel = when {
                overBudget > 0L -> "عبور از سقف (+${formatToman(overBudget)} ت)"
                jumpVsPrev && deltaPercent != null -> "جهش ${toPersianDigits(deltaPercent)}٪ نسبت به ماه قبل"
                highShareSpike -> "${toPersianDigits(share)}٪ از کل خرج ماه"
                budget > 0L && spent >= (budget * 85L) / 100L -> "نزدیک سقف بودجه"
                else -> "تحت کنترل"
            }

            CategorySpendInsight(
                categoryId = cat.id,
                name = cat.name,
                emoji = cat.emoji,
                tone = cat.tone,
                spent = spent,
                budget = budget,
                overBudgetAmount = overBudget,
                sharePercent = share,
                prevMonthSpent = prevSpent,
                deltaVsPrevPercent = deltaPercent,
                expenseCount = catExpenses.size,
                isFoodOrSnack = isFood,
                isSplurgeFlagged = isSplurgeFlagged,
                tagLabel = tagLabel
            )
        }.sortedByDescending { it.spent }

        // Compute Splurge Amount («مبلغ ولخرجی»)
        val sumCategoryOverBudget = rawCategoryInsights.sumOf { it.overBudgetAmount }
        val totalOverBudget = if (totalBudget > 0L) (totalSpent - totalBudget).coerceAtLeast(0L) else 0L

        // Discretionary excess when budgets aren't fully set
        val discretionaryExtra = rawCategoryInsights
            .filter { it.overBudgetAmount == 0L && (it.isFoodOrSnack || isDiscretionaryCategory(categoryMap[it.categoryId]!!)) }
            .sumOf { ins ->
                when {
                    ins.prevMonthSpent > 0L && ins.spent > ins.prevMonthSpent ->
                        ((ins.spent - ins.prevMonthSpent) * 0.75).roundToLong()
                    ins.sharePercent >= 32 ->
                        ((ins.spent * (ins.sharePercent - 25).coerceAtLeast(10)) / 100.0).roundToLong()
                    else -> 0L
                }
            }

        val splurgeAmount = maxOf(
            sumCategoryOverBudget,
            totalOverBudget,
            sumCategoryOverBudget + discretionaryExtra
        ).coerceAtMost(totalSpent)

        // Compute Splurge Score (0..100)
        var score = 15
        if (totalBudget > 0L) {
            score = when {
                percentBudgetUsed <= 60 -> 12
                percentBudgetUsed <= 80 -> 26
                percentBudgetUsed <= 95 -> 44
                percentBudgetUsed <= 105 -> 62
                percentBudgetUsed <= 125 -> 78
                else -> 92
            }
        } else {
            val nonRecRatio = if (totalSpent > 0L) (nonRecurringTotal * 100L / totalSpent).toInt() else 0
            score = (nonRecRatio * 0.45).roundToInt().coerceIn(15, 55)
        }
        val overCount = rawCategoryInsights.count { it.overBudgetAmount > 0L }
        score += (overCount * 10).coerceAtMost(25)
        if (foodAndSnackSharePercent >= 35) score += 14
        else if (foodAndSnackSharePercent >= 25) score += 7
        if (monthChangePercent != null && monthChangePercent >= 25) score += 12
        else if (monthChangePercent != null && monthChangePercent <= -10) score -= 12
        if (splurgeAmount == 0L && totalBudget > 0L && percentBudgetUsed <= 85) score -= 10
        val splurgeScore = score.coerceIn(5, 99)

        val verdict = when {
            splurgeScore >= 72 || (totalBudget > 0L && percentBudgetUsed > 110) -> SplurgeVerdict.HEAVY_SPLURGE
            splurgeScore >= 48 || overCount > 0 || splurgeAmount > 0L -> SplurgeVerdict.MODERATE_SPLURGE
            splurgeScore <= 28 -> SplurgeVerdict.SUPER_SAVER
            else -> SplurgeVerdict.BALANCED
        }

        // Top culprit category: prioritize over-budget categories, then flagged discretionary/food, then highest spend
        val topCulprit = rawCategoryInsights
            .sortedWith(
                compareByDescending<CategorySpendInsight> { it.overBudgetAmount > 0L }
                    .thenByDescending { it.overBudgetAmount }
                    .thenByDescending { it.isSplurgeFlagged }
                    .thenByDescending { it.isFoodOrSnack && it.sharePercent >= 25 }
                    .thenByDescending { it.spent }
            )
            .firstOrNull()

        // Biggest single expense & busiest day
        val biggestExpense = monthExpenses.maxByOrNull { it.amount }
        val biggestCat = biggestExpense?.let { categoryMap[it.categoryId]?.name }
        val busiestDayEntry = monthExpenses
            .groupBy { it.dayOfMonth }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .maxByOrNull { it.value }

        // Personalized Persian headline & notification copy
        val namePrefix = if (userName.isNotBlank()) "${userName.trim()} جان، " else ""
        val culpritName = topCulprit?.name
        val headline = when {
            verdict == SplurgeVerdict.HEAVY_SPLURGE && topCulprit != null && topCulprit.overBudgetAmount > 0L ->
                "این ماه روی «${topCulprit.name}» حسابی ولخرجی کردی!"
            verdict == SplurgeVerdict.HEAVY_SPLURGE && foodAndSnackSharePercent >= 32 ->
                "این ماه برای خوراکی و غذا خیلی بیشتر از معمول خرج کردی!"
            verdict == SplurgeVerdict.HEAVY_SPLURGE ->
                "خرج $monthLabel از کنترل خارج شد؛ وقت ترمز گرفتنه!"
            verdict == SplurgeVerdict.MODERATE_SPLURGE && topCulprit != null && topCulprit.isFoodOrSnack ->
                "این ماه یکم زیاد روی «${topCulprit.name}» خرج کردی!"
            verdict == SplurgeVerdict.MODERATE_SPLURGE && topCulprit != null ->
                "بیشترین فشار مالی این ماه روی «${topCulprit.name}» بود!"
            verdict == SplurgeVerdict.SUPER_SAVER ->
                "دمت گرم! در $monthLabel عالی مدیریت کردی!"
            else ->
                "وضعیت مخارج $monthLabel متعادل و روبه‌راه بود!"
        }

        val subheadline = buildString {
            append("در $monthLabel جمعاً ${formatToman(totalSpent)} تومان در ${toPersianDigits(monthExpenses.size)} تراکنش خرج کردی")
            if (splurgeAmount > 0L) {
                append(" که حدود ${formatToman(splurgeAmount)} تومان آن جزو اضافه خرج و ولخرجی ماه بوده است.")
            } else if (totalBudget > 0L && remainingBudget > 0L) {
                append(" و ${formatToman(remainingBudget)} تومان زیر سقف بودجه ماهانه ماندی.")
            } else {
                append(".")
            }
        }

        val notificationTitle = when (verdict) {
            SplurgeVerdict.HEAVY_SPLURGE -> "🦉 گزارش پایان $monthLabel: ولخرجی بالا!"
            SplurgeVerdict.MODERATE_SPLURGE -> "🦉 گزارش پایان $monthLabel: حواست به خرج‌ها باشه!"
            SplurgeVerdict.SUPER_SAVER -> "🦉 گزارش پایان $monthLabel: آفرین، عالی مدیریت کردی!"
            else -> "🦉 گزارش کامل پایان $monthLabel آماده شد"
        }

        val notificationBody = buildString {
            append("${namePrefix}کل خرج $monthLabel: ${formatToman(totalSpent)} تومان.")
            if (splurgeAmount > 0L) {
                append(" میزان ولخرجی: ${formatToman(splurgeAmount)} تومان.")
            }
            when {
                foodAndSnackSharePercent >= 30 && foodAndSnackTotal > 0L -> {
                    append(" این ماه برای خوراکی و غذا زیادی خرج کردی (${toPersianDigits(foodAndSnackSharePercent)}٪ کل مخارج: ${formatToman(foodAndSnackTotal)} تومان).")
                }
                topCulprit != null && topCulprit.overBudgetAmount > 0L -> {
                    append(" دسته «${topCulprit.name}» به اندازه ${formatToman(topCulprit.overBudgetAmount)} تومان از بودجه جلو زد.")
                }
                culpritName != null && topCulprit != null -> {
                    append(" بیشترین خرجت در «$culpritName» بود (${toPersianDigits(topCulprit.sharePercent)}٪ کل خرج‌ها).")
                }
            }
            append(" برای دیدن تحلیل کامل لمس کن.")
        }

        // Build 3-5 rich Persian insight cards
        val highlights = mutableListOf<MonthlyInsightHighlight>()

        if (foodAndSnackTotal > 0L && (foodAndSnackSharePercent >= 25 || foodAndSnackCount >= 4)) {
            val foodSeverity = when {
                foodAndSnackSharePercent >= 38 -> InsightSeverity.DANGER
                foodAndSnackSharePercent >= 28 -> InsightSeverity.WARNING
                else -> InsightSeverity.INFO
            }
            highlights.add(
                MonthlyInsightHighlight(
                    emoji = "🍽️",
                    title = if (foodAndSnackSharePercent >= 30) "خرج زیاد روی خوراکی و غذا" else "سهم خوراکی و غذا در این ماه",
                    detail = "در $monthLabel تعداد ${toPersianDigits(foodAndSnackCount)} بار برای خوراکی، غذا یا کافه جمعاً ${formatToman(foodAndSnackTotal)} تومان (${toPersianDigits(foodAndSnackSharePercent)}٪ از کل مخارجت) خرج کردی.",
                    severity = foodSeverity
                )
            )
        }

        if (topCulprit != null && topCulprit.overBudgetAmount > 0L) {
            highlights.add(
                MonthlyInsightHighlight(
                    emoji = topCulprit.emoji,
                    title = "عبور از سقف بودجه «${topCulprit.name}»",
                    detail = "برای «${topCulprit.name}» سقف ${formatToman(topCulprit.budget)} تومان گذاشته بودی ولی ${formatToman(topCulprit.spent)} تومان خرج شد (${formatToman(topCulprit.overBudgetAmount)} تومان اضافه خرج).",
                    severity = InsightSeverity.DANGER
                )
            )
        } else if (topCulprit != null && (!topCulprit.isFoodOrSnack || highlights.isEmpty())) {
            highlights.add(
                MonthlyInsightHighlight(
                    emoji = topCulprit.emoji,
                    title = "پرهزینه‌ترین دسته: ${topCulprit.name}",
                    detail = "${toPersianDigits(topCulprit.sharePercent)}٪ از کل خرج‌های $monthLabel (${formatToman(topCulprit.spent)} تومان در ${toPersianDigits(topCulprit.expenseCount)} تراکنش) مربوط به این دسته بوده.",
                    severity = if (topCulprit.sharePercent >= 40) InsightSeverity.WARNING else InsightSeverity.INFO
                )
            )
        }

        if (monthChangePercent != null) {
            val diffAbs = abs(totalSpent - prevMonthSpent)
            if (monthChangePercent > 5) {
                highlights.add(
                    MonthlyInsightHighlight(
                        emoji = "📈",
                        title = "${toPersianDigits(monthChangePercent)}٪ بیشتر از $prevMonthLabel خرج کردی",
                        detail = "مخارج این ماه نسبت به $prevMonthLabel به اندازه ${formatToman(diffAbs)} تومان افزایش داشته است.",
                        severity = if (monthChangePercent >= 25) InsightSeverity.DANGER else InsightSeverity.WARNING
                    )
                )
            } else if (monthChangePercent < -5) {
                highlights.add(
                    MonthlyInsightHighlight(
                        emoji = "📉",
                        title = "${toPersianDigits(abs(monthChangePercent))}٪ صرفه‌جویی نسبت به $prevMonthLabel",
                        detail = "عالیه! این ماه ${formatToman(diffAbs)} تومان کمتر از $prevMonthLabel خرج کردی.",
                        severity = InsightSeverity.GOOD
                    )
                )
            }
        }

        if (biggestExpense != null) {
            highlights.add(
                MonthlyInsightHighlight(
                    emoji = "🧾",
                    title = "بزرگ‌ترین خرج ماه: ${biggestExpense.title}",
                    detail = "مبلغ ${formatToman(biggestExpense.amount)} تومان در روز ${toPersianDigits(biggestExpense.dayOfMonth)} $monthLabel${if (biggestCat != null) " (دسته $biggestCat)" else ""}.",
                    severity = InsightSeverity.INFO
                )
            )
        }

        if (busiestDayEntry != null && monthExpenses.size >= 3) {
            highlights.add(
                MonthlyInsightHighlight(
                    emoji = "📅",
                    title = "پُرخرج‌ترین روز: ${toPersianDigits(busiestDayEntry.key)} $monthLabel",
                    detail = "فقط در همین یک روز ${formatToman(busiestDayEntry.value)} تومان از حساب خارج شده است (میانگین روزانه ماه: ${formatToman(dailyAverage)} تومان).",
                    severity = if (busiestDayEntry.value > dailyAverage * 3L) InsightSeverity.WARNING else InsightSeverity.INFO
                )
            )
        }

        // Actionable next-month tip
        val nextMonthTip = when {
            topCulprit != null && topCulprit.overBudgetAmount > 0L -> {
                val saveTarget = (topCulprit.overBudgetAmount).coerceAtLeast((topCulprit.spent * 20L) / 100L)
                "اگر ماه آینده خرج «${topCulprit.name}» رو به سقف بودجه‌اش برگردونی، حدود ${formatToman(saveTarget)} تومان مستقیم توی جیبت می‌مونه."
            }
            foodAndSnackSharePercent >= 28 && foodAndSnackTotal > 0L -> {
                val saveTarget = (foodAndSnackTotal * 25L) / 100L
                "با کم کردن فقط ۲۵٪ از هزینه‌های خوراکی، کافه و سفارش غذا در ماه آینده، حدود ${formatToman(saveTarget)} تومان پس‌انداز می‌کنی."
            }
            topCulprit != null -> {
                val saveTarget = (topCulprit.spent * 15L) / 100L
                "اگر ماه آینده ۱۵٪ در دسته «${topCulprit.name}» صرفه‌جویی کنی، ${formatToman(saveTarget)} تومان به پس‌اندازت اضافه می‌شه."
            }
            else -> "تعیین سقف بودجه برای هر دسته کمک می‌کنه قبل از پایان ماه، جغد به موقع هشدار بده."
        }

        return MonthlySpendingReport(
            monthKey = monthKey,
            monthLabel = monthLabel,
            totalSpent = totalSpent,
            totalBudget = totalBudget,
            remainingBudget = remainingBudget,
            percentBudgetUsed = percentBudgetUsed,
            prevMonthKey = prevMonthKey,
            prevMonthLabel = prevMonthLabel,
            prevMonthSpent = prevMonthSpent,
            monthChangePercent = monthChangePercent,
            expenseCount = monthExpenses.size,
            dailyAverage = dailyAverage,
            recurringTotal = recurringTotal,
            nonRecurringTotal = nonRecurringTotal,
            paymentBreakdown = paymentBreakdown,
            splurgeAmount = splurgeAmount,
            splurgeScore = splurgeScore,
            verdict = verdict,
            headline = headline,
            subheadline = subheadline,
            notificationTitle = notificationTitle,
            notificationBody = notificationBody,
            topCulpritCategory = topCulprit,
            foodAndSnackTotal = foodAndSnackTotal,
            foodAndSnackSharePercent = foodAndSnackSharePercent,
            foodAndSnackCount = foodAndSnackCount,
            categoryInsights = rawCategoryInsights,
            highlights = highlights,
            biggestExpenseTitle = biggestExpense?.title,
            biggestExpenseAmount = biggestExpense?.amount ?: 0L,
            biggestExpenseCategory = biggestCat,
            biggestExpenseDay = biggestExpense?.dayOfMonth,
            busiestDayOfMonth = busiestDayEntry?.key,
            busiestDayAmount = busiestDayEntry?.value ?: 0L,
            nextMonthTip = nextMonthTip
        )
    }

    fun formatShareableText(report: MonthlySpendingReport, userName: String): String {
        val sb = StringBuilder()
        sb.appendLine("🦉 گزارش هوشمند پایان ماه جغد — ${report.monthLabel}")
        if (userName.isNotBlank()) sb.appendLine("کاربر: $userName")
        sb.appendLine("وضعیت: ${report.verdict.badgeLabel} (شاخص ولخرجی: ${toPersianDigits(report.splurgeScore)} از ۱۰۰)")
        sb.appendLine("جمع کل مخارج: ${formatToman(report.totalSpent)} تومان (${toPersianDigits(report.expenseCount)} تراکنش)")
        if (report.splurgeAmount > 0L) {
            sb.appendLine("برآورد ولخرجی و اضافه خرج: ${formatToman(report.splurgeAmount)} تومان")
        }
        if (report.totalBudget > 0L) {
            sb.appendLine("سقف بودجه ماهانه: ${formatToman(report.totalBudget)} تومان (${toPersianDigits(report.percentBudgetUsed)}٪ مصرف‌شده)")
        }
        if (report.foodAndSnackTotal > 0L) {
            sb.appendLine("خوراکی و غذا: ${formatToman(report.foodAndSnackTotal)} تومان (${toPersianDigits(report.foodAndSnackSharePercent)}٪ کل مخارج)")
        }
        report.topCulpritCategory?.let { top ->
            sb.appendLine("پرهزینه‌ترین دسته: ${top.emoji} ${top.name} — ${formatToman(top.spent)} تومان (${toPersianDigits(top.sharePercent)}٪)")
        }
        sb.appendLine("پیشنهاد ماه بعد: ${report.nextMonthTip}")
        return sb.toString().trim()
    }
}
