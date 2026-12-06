package com.example.util

import com.example.model.BankInfo
import com.example.model.Category
import com.example.model.CategoryBudgetStatus
import com.example.model.CategorySummary
import com.example.model.Expense
import com.example.model.ExpenseType
import com.example.model.HomeMoodState
import com.example.model.MonthSummary
import com.example.model.PaymentMethod
import com.example.model.PaymentReminder
import com.example.model.ReminderScheduleType
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

private val JALALI_MONTH_NAMES = listOf(
    "فروردین",
    "اردیبهشت",
    "خرداد",
    "تیر",
    "مرداد",
    "شهریور",
    "مهر",
    "آبان",
    "آذر",
    "دی",
    "بهمن",
    "اسفند"
)

private val IRAN_BANKS: Map<String, BankInfo> = mapOf(
    "603799" to BankInfo("بانک ملی ایران", "ملی", 0xFF0F4C81, 0xFFE6F0FA),
    "610433" to BankInfo("بانک ملت", "ملت", 0xFFB91C1C, 0xFFFEE2E2),
    "621986" to BankInfo("بانک سامان", "سامان", 0xFF0284C7, 0xFFE0F2FE),
    "502229" to BankInfo("بانک پاسارگاد", "پاسارگاد", 0xFFB45309, 0xFFFEF3C7),
    "62198619" to BankInfo("بلوبانک سامان", "بلو", 0xFF2563EB, 0xFFDBEAFE),
    "627353" to BankInfo("بانک تجارت", "تجارت", 0xFF1D4ED8, 0xFFDBEAFE),
    "585983" to BankInfo("بانک تجارت", "تجارت", 0xFF1D4ED8, 0xFFDBEAFE),
    "603769" to BankInfo("بانک صادرات ایران", "صادرات", 0xFF1E3A8A, 0xFFE0E7FF),
    "603770" to BankInfo("بانک کشاورزی", "کشاورزی", 0xFF15803D, 0xFFDCFCE7),
    "589210" to BankInfo("بانک سپه", "سپه", 0xFF991B1B, 0xFFFEE2E2),
    "589463" to BankInfo("بانک رفاه کارگران", "رفاه", 0xFF0369A1, 0xFFE0F2FE),
    "628023" to BankInfo("بانک مسکن", "مسکن", 0xFFC2410C, 0xFFFFEDD5),
    "504706" to BankInfo("بانک شهر", "شهر", 0xFFDC2626, 0xFFFEE2E2),
    "636214" to BankInfo("بانک آینده", "آینده", 0xFF7C2D12, 0xFFFFEDD5),
    "622106" to BankInfo("بانک پارسیان", "پارسیان", 0xFF92400E, 0xFFFEF3C7),
    "639346" to BankInfo("بانک سینا", "سینا", 0xFF4338CA, 0xFFE0E7FF)
)

private val MONTH_KEY_REGEX = Regex("^(\\d{4})-(0[1-9]|1[0-2])$")
private val USERNAME_REGEX = Regex("^[a-z0-9._-]+$")

const val MAX_SAFE_AMOUNT = 10_000_000_000_000L

fun toEnglishDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
        when (ch) {
            in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
            in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
            else -> sb.append(ch)
        }
    }
    return sb.toString()
}

fun toPersianDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
        if (ch in '0'..'9') {
            sb.append(PERSIAN_DIGITS[ch - '0'])
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}

fun toPersianDigits(number: Number): String = toPersianDigits(number.toString())

fun formatToman(amount: Long): String {
    val symbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = '٬'
    }
    val df = DecimalFormat("#,###", symbols)
    val formatted = toPersianDigits(df.format(abs(amount)))
    return if (amount < 0) "−$formatted" else formatted
}

fun parseAmountInput(raw: String): Long? {
    val cleaned = toEnglishDigits(raw)
        .replace(Regex("[,\\s٬،_]"), "")
        .trim()
    if (cleaned.isEmpty()) return 0L
    if (!cleaned.all { it.isDigit() }) return null
    val parsed = cleaned.toLongOrNull() ?: return null
    if (parsed < 0L || parsed > MAX_SAFE_AMOUNT) return null
    return parsed
}

fun sanitizeAmountDigits(raw: String, maxDigits: Int = 14): String {
    val asciiDigits = toEnglishDigits(raw).filter { it in '0'..'9' }.take(maxDigits)
    if (asciiDigits.isEmpty()) return ""
    val trimmed = asciiDigits.trimStart('0')
    return if (trimmed.isEmpty()) "0" else trimmed
}

private val PERSIAN_ONES = arrayOf(
    "", "یک", "دو", "سه", "چهار", "پنج", "شش", "هفت", "هشت", "نه"
)

private val PERSIAN_TEENS = arrayOf(
    "ده", "یازده", "دوازده", "سیزده", "چهارده", "پانزده", "شانزده", "هفده", "هجده", "نوزده"
)

private val PERSIAN_TENS = arrayOf(
    "", "", "بیست", "سی", "چهل", "پنجاه", "شصت", "هفتاد", "هشتاد", "نود"
)

private val PERSIAN_HUNDREDS = arrayOf(
    "", "صد", "دویست", "سیصد", "چهارصد", "پانصد", "ششصد", "هفتصد", "هشتصد", "نهصد"
)

private val PERSIAN_SCALES = arrayOf(
    "", "هزار", "میلیون", "میلیارد", "تریلیون"
)

private fun threeDigitsToPersianWords(n: Int): String {
    val parts = mutableListOf<String>()
    val h = n / 100
    val rem = n % 100
    if (h > 0) parts.add(PERSIAN_HUNDREDS[h])
    when {
        rem in 10..19 -> parts.add(PERSIAN_TEENS[rem - 10])
        rem > 0 -> {
            val t = rem / 10
            val o = rem % 10
            if (t > 0) parts.add(PERSIAN_TENS[t])
            if (o > 0) parts.add(PERSIAN_ONES[o])
        }
    }
    return parts.joinToString(" و ")
}

fun numberToPersianWords(number: Long): String {
    if (number == 0L) return "صفر"
    val isNegative = number < 0L
    var remaining = abs(number)
    val groups = mutableListOf<String>()
    var scaleIndex = 0
    while (remaining > 0L && scaleIndex < PERSIAN_SCALES.size) {
        val chunk = (remaining % 1000L).toInt()
        if (chunk > 0) {
            val chunkWords = threeDigitsToPersianWords(chunk)
            val scale = PERSIAN_SCALES[scaleIndex]
            val segment = if (scale.isEmpty()) chunkWords else "$chunkWords $scale"
            groups.add(segment)
        }
        remaining /= 1000L
        scaleIndex++
    }
    val words = groups.reversed().joinToString(" و ")
    return if (isNegative) "منفی $words" else words
}

fun numberToPersianTomanWords(amount: Long): String = "${numberToPersianWords(amount)} تومان"

fun normalizeCardNumber(raw: String): String =
    toEnglishDigits(raw).filter { it.isDigit() }.take(16)

fun formatCardNumber(raw: String, persian: Boolean = true): String {
    val digits = normalizeCardNumber(raw)
    val grouped = digits.chunked(4).joinToString(" ")
    return if (persian) toPersianDigits(grouped) else grouped
}

fun isValidLuhnCard(raw: String): Boolean {
    val digits = normalizeCardNumber(raw)
    if (digits.length != 16) return false
    var sum = 0
    for (i in 0 until 16) {
        var value = digits[i] - '0'
        if (i % 2 == 0) {
            value *= 2
            if (value > 9) value -= 9
        }
        sum += value
    }
    return sum % 10 == 0
}

fun detectIranBank(raw: String): BankInfo? {
    val digits = normalizeCardNumber(raw)
    if (digits.length < 6) return null
    if (digits.length >= 8) {
        IRAN_BANKS[digits.substring(0, 8)]?.let { return it }
    }
    return IRAN_BANKS[digits.substring(0, 6)]
}

fun computeCategorySummary(
    category: Category,
    expenses: List<Expense>,
    monthKey: String
): CategorySummary {
    val monthExpenses = expenses.filter { it.categoryId == category.id && it.monthKey == monthKey }
    val spent = monthExpenses.sumOf { it.amount }
    val budget = category.monthlyBudget.coerceAtLeast(0L)
    val remaining = budget - spent
    val percentUsed = when {
        budget > 0L -> ((spent.toDouble() / budget.toDouble()) * 100.0).roundToInt()
        spent > 0L -> 100
        else -> 0
    }
    val status = when {
        monthExpenses.isEmpty() -> CategoryBudgetStatus.EMPTY
        budget > 0L && spent > budget -> CategoryBudgetStatus.OVER
        budget > 0L && percentUsed >= 80 -> CategoryBudgetStatus.NEAR
        else -> CategoryBudgetStatus.GOOD
    }
    return CategorySummary(
        category = category,
        spent = spent,
        budget = budget,
        remaining = remaining,
        percentUsed = percentUsed,
        count = monthExpenses.size,
        status = status
    )
}

fun computeMonthSummary(
    categories: List<Category>,
    expenses: List<Expense>,
    monthKey: String,
    monthlyBudgetCap: Long,
    currentDayOfMonth: Int = getCurrentJalaliDay()
): MonthSummary {
    val monthExpenses = expenses.filter { it.monthKey == monthKey }
    val totalSpent = monthExpenses.sumOf { it.amount }
    val sumCategoryBudgets = categories.sumOf { it.monthlyBudget.coerceAtLeast(0L) }
    val totalBudget = if (monthlyBudgetCap > 0L) monthlyBudgetCap else sumCategoryBudgets
    val remaining = totalBudget - totalSpent
    val percentUsed = when {
        totalBudget > 0L -> ((totalSpent.toDouble() / totalBudget.toDouble()) * 100.0).roundToInt()
        totalSpent > 0L -> 100
        else -> 0
    }
    val recurringTotal = monthExpenses
        .filter { it.expenseType == ExpenseType.RECURRING }
        .sumOf { it.amount }
    val safeDays = currentDayOfMonth.coerceIn(1, 30)
    val dailyAverage = if (monthExpenses.isNotEmpty()) {
        (totalSpent.toDouble() / safeDays.toDouble()).roundToLong()
    } else {
        0L
    }

    val paymentBreakdown = mutableMapOf(
        PaymentMethod.CARD to 0L,
        PaymentMethod.CASH to 0L,
        PaymentMethod.ONLINE to 0L
    )
    for (exp in monthExpenses) {
        paymentBreakdown[exp.paymentMethod] = (paymentBreakdown[exp.paymentMethod] ?: 0L) + exp.amount
    }

    val categorySummaries = categories
        .map { computeCategorySummary(it, expenses, monthKey) }
        .sortedByDescending { it.spent }

    val overBudgetCategories = categorySummaries.filter { it.status == CategoryBudgetStatus.OVER }
    val nearLimitCategories = categorySummaries.filter { it.status == CategoryBudgetStatus.NEAR }

    val mood = when {
        monthExpenses.isEmpty() -> HomeMoodState.NO_EXPENSES
        totalBudget > 0L && totalSpent > totalBudget -> HomeMoodState.OVERBUDGET
        (totalBudget > 0L && percentUsed >= 85) || overBudgetCategories.isNotEmpty() -> HomeMoodState.WARNING
        totalBudget > 0L && percentUsed <= 45 -> HomeMoodState.SETTLED
        else -> HomeMoodState.HEALTHY
    }

    return MonthSummary(
        monthKey = monthKey,
        totalSpent = totalSpent,
        totalBudget = totalBudget,
        remaining = remaining,
        percentUsed = percentUsed,
        expenseCount = monthExpenses.size,
        recurringTotal = recurringTotal,
        dailyAverage = dailyAverage,
        mood = mood,
        categorySummaries = categorySummaries,
        overBudgetCategories = overBudgetCategories,
        nearLimitCategories = nearLimitCategories,
        paymentBreakdown = paymentBreakdown
    )
}

fun nowIsoTimestamp(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date())
}

fun parseIsoTimestampMillis(isoDate: String): Long? {
    val formats = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'"
    )
    for (pattern in formats) {
        try {
            val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            return sdf.parse(isoDate)?.time
        } catch (_: Exception) {
            // try next format
        }
    }
    return null
}

fun formatRelativePersianDate(isoDate: String, nowMillis: Long = System.currentTimeMillis()): String {
    val targetMillis = parseIsoTimestampMillis(isoDate) ?: return "امروز"
    val diffSec = ((nowMillis - targetMillis) / 1000L).coerceAtLeast(0L)
    if (diffSec < 60L) return "لحظاتی پیش"
    val diffMin = diffSec / 60L
    if (diffMin < 60L) return "${toPersianDigits(diffMin)} دقیقه پیش"
    val diffHours = diffMin / 60L
    if (diffHours < 24L) return "${toPersianDigits(diffHours)} ساعت پیش"
    val diffDays = diffHours / 24L
    if (diffDays == 1L) return "دیروز"
    if (diffDays < 7L) return "${toPersianDigits(diffDays)} روز پیش"
    val cal = Calendar.getInstance().apply { timeInMillis = targetMillis }
    val (_, jMonth, jDay) = gregorianToJalali(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )
    val monthName = JALALI_MONTH_NAMES.getOrElse(jMonth - 1) { "" }
    return "${toPersianDigits(jDay)} $monthName"
}

fun isValidMonthKey(monthKey: String): Boolean = MONTH_KEY_REGEX.matches(monthKey)

fun getMonthLabel(monthKey: String): String {
    val match = MONTH_KEY_REGEX.matchEntire(monthKey) ?: return monthKey
    val year = match.groupValues[1]
    val monthIdx = match.groupValues[2].toInt() - 1
    val name = JALALI_MONTH_NAMES.getOrNull(monthIdx) ?: return monthKey
    return "$name ${toPersianDigits(year)}"
}

fun shiftJalaliMonth(monthKey: String, delta: Int): String {
    val match = MONTH_KEY_REGEX.matchEntire(monthKey) ?: return monthKey
    val year = match.groupValues[1].toInt()
    val month = match.groupValues[2].toInt()
    val totalMonths = year * 12 + (month - 1) + delta
    val nextYear = floor(totalMonths.toDouble() / 12.0).toInt()
    val nextMonth = ((totalMonths % 12) + 12) % 12 + 1
    return String.format(Locale.US, "%04d-%02d", nextYear, nextMonth)
}

/**
 * Standard Kazimierz Borkowski / Gregorian-to-Jalali calendar conversion.
 */
fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
    val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    val gy2 = if (gm > 2) gy + 1 else gy
    var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
    var jy = -1595 + (33 * (days / 12053))
    days %= 12053
    jy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
        jy += (days - 1) / 365
        days = (days - 1) % 365
    }
    val jm: Int
    val jd: Int
    if (days < 186) {
        jm = 1 + (days / 31)
        jd = 1 + (days % 31)
    } else {
        jm = 7 + ((days - 186) / 30)
        jd = 1 + ((days - 186) % 30)
    }
    return Triple(jy, jm, jd)
}

fun getCurrentJalaliMonthKey(date: Date = Date()): String {
    val cal = Calendar.getInstance().apply { time = date }
    val (jy, jm, _) = gregorianToJalali(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )
    return String.format(Locale.US, "%04d-%02d", jy, jm)
}

fun getCurrentJalaliDay(date: Date = Date()): Int {
    val cal = Calendar.getInstance().apply { time = date }
    val (_, _, jd) = gregorianToJalali(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )
    return jd.coerceIn(1, 31)
}

fun getCurrentJalaliDate(date: Date = Date()): Triple<Int, Int, Int> {
    val cal = Calendar.getInstance().apply { time = date }
    return gregorianToJalali(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )
}

fun getJalaliMonthNames(): List<String> = JALALI_MONTH_NAMES

/**
 * Inverse Kazimierz Borkowski Jalali-to-Gregorian calendar conversion.
 */
fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
    val jYear = jy + 1595
    var days = -355668 + (365 * jYear) + ((jYear / 33) * 8) + (((jYear % 33) + 3) / 4) + jd +
        if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186
    var gy = 400 * (days / 146097)
    days %= 146097
    if (days > 36524) {
        gy += 100 * (--days / 36524)
        days %= 36524
        if (days >= 365) days++
    }
    gy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
        gy += (days - 1) / 365
        days = (days - 1) % 365
    }
    var gd = days + 1
    val isLeap = (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
    val salA = intArrayOf(0, 31, if (isLeap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    var gm = 0
    while (gm < 13 && gd > salA[gm]) {
        gd -= salA[gm]
        gm++
    }
    return Triple(gy, gm, gd)
}

fun daysInJalaliMonth(jy: Int, jm: Int): Int {
    if (jm in 1..6) return 31
    if (jm in 7..11) return 30
    val (gy, gm, gd) = jalaliToGregorian(jy, 12, 30)
    val check = gregorianToJalali(gy, gm, gd)
    return if (check == Triple(jy, 12, 30)) 30 else 29
}

fun formatJalaliDateKey(jy: Int, jm: Int, jd: Int): String =
    String.format(Locale.US, "%04d-%02d-%02d", jy, jm.coerceIn(1, 12), jd.coerceIn(1, daysInJalaliMonth(jy, jm.coerceIn(1, 12))))

private val JALALI_DATE_REGEX = Regex("^(\\d{4})-(0[1-9]|1[0-2])-(0[1-9]|[12]\\d|3[01])$")

fun parseJalaliDateKey(dateKey: String?): Triple<Int, Int, Int>? {
    if (dateKey.isNullOrBlank()) return null
    val match = JALALI_DATE_REGEX.matchEntire(dateKey.trim()) ?: return null
    val y = match.groupValues[1].toIntOrNull() ?: return null
    val m = match.groupValues[2].toIntOrNull() ?: return null
    val d = match.groupValues[3].toIntOrNull() ?: return null
    return Triple(y, m, d.coerceIn(1, daysInJalaliMonth(y, m)))
}

fun formatJalaliDateLabel(dateKey: String?): String {
    val parsed = parseJalaliDateKey(dateKey) ?: return dateKey.orEmpty()
    val (y, m, d) = parsed
    val monthName = JALALI_MONTH_NAMES.getOrElse(m - 1) { "" }
    return "${toPersianDigits(d)} $monthName ${toPersianDigits(y)}"
}

fun formatReminderTime(hour: Int, minute: Int): String {
    val h = String.format(Locale.US, "%02d", hour.coerceIn(0, 23))
    val m = String.format(Locale.US, "%02d", minute.coerceIn(0, 59))
    return toPersianDigits("$h:$m")
}

private fun jalaliDateTimeToMillis(jy: Int, jm: Int, jd: Int, hour: Int, minute: Int): Long {
    val safeDay = jd.coerceIn(1, daysInJalaliMonth(jy, jm))
    val (gy, gm, gd) = jalaliToGregorian(jy, jm, safeDay)
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, gy)
        set(Calendar.MONTH, gm - 1)
        set(Calendar.DAY_OF_MONTH, gd)
        set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        set(Calendar.MINUTE, minute.coerceIn(0, 59))
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

/**
 * Computes the next trigger timestamp (epoch millis) for a PaymentReminder.
 * Returns null if disabled or if a SPECIFIC_DATE reminder is already in the past.
 */
fun computeNextReminderTriggerMillis(
    reminder: PaymentReminder,
    nowMillis: Long = System.currentTimeMillis()
): Long? {
    if (!reminder.enabled) return null
    val minFuture = nowMillis + 5_000L
    return when (reminder.scheduleType) {
        ReminderScheduleType.SPECIFIC_DATE -> {
            val (jy, jm, jd) = parseJalaliDateKey(reminder.specificDate) ?: return null
            val target = jalaliDateTimeToMillis(jy, jm, jd, reminder.hour, reminder.minute)
            if (target > minFuture) target else null
        }
        ReminderScheduleType.MONTHLY -> {
            val (curY, curM, _) = getCurrentJalaliDate(Date(nowMillis))
            val thisMonthCandidate = jalaliDateTimeToMillis(curY, curM, reminder.dayOfMonth, reminder.hour, reminder.minute)
            if (thisMonthCandidate > minFuture) {
                thisMonthCandidate
            } else {
                val nextM = if (curM == 12) 1 else curM + 1
                val nextY = if (curM == 12) curY + 1 else curY
                jalaliDateTimeToMillis(nextY, nextM, reminder.dayOfMonth, reminder.hour, reminder.minute)
            }
        }
    }
}

fun formatReminderCountdown(
    reminder: PaymentReminder,
    nowMillis: Long = System.currentTimeMillis()
): String {
    if (!reminder.enabled) return "متوقف شده"
    val nextMillis = computeNextReminderTriggerMillis(reminder, nowMillis)
        ?: return "زمان سررسید گذشته"
    val diffMinutes = ((nextMillis - nowMillis) / 60_000L).coerceAtLeast(1L)
    val diffHours = diffMinutes / 60L
    val diffDays = diffHours / 24L
    return when {
        diffMinutes < 60L -> "${toPersianDigits(diffMinutes)} دقیقه دیگر"
        diffHours < 24L -> "${toPersianDigits(diffHours)} ساعت دیگر"
        diffDays == 1L -> "فردا ساعت ${formatReminderTime(reminder.hour, reminder.minute)}"
        else -> "${toPersianDigits(diffDays)} روز دیگر"
    }
}

/**
 * Computes the next trigger timestamp for the last day of a Jalali month at the given hour/minute.
 * Returns Pair(triggerMillis, targetMonthKey "YYYY-MM").
 */
fun computeNextEndOfJalaliMonthTrigger(
    nowMillis: Long = System.currentTimeMillis(),
    hour: Int = 20,
    minute: Int = 30
): Pair<Long, String> {
    val minFuture = nowMillis + 5_000L
    val (curY, curM, _) = getCurrentJalaliDate(Date(nowMillis))
    val lastDayThisMonth = daysInJalaliMonth(curY, curM)
    val thisMonthMillis = jalaliDateTimeToMillis(curY, curM, lastDayThisMonth, hour, minute)
    if (thisMonthMillis > minFuture) {
        val key = String.format(Locale.US, "%04d-%02d", curY, curM)
        return thisMonthMillis to key
    }
    val nextM = if (curM == 12) 1 else curM + 1
    val nextY = if (curM == 12) curY + 1 else curY
    val lastDayNextMonth = daysInJalaliMonth(nextY, nextM)
    val nextMonthMillis = jalaliDateTimeToMillis(nextY, nextM, lastDayNextMonth, hour, minute)
    val nextKey = String.format(Locale.US, "%04d-%02d", nextY, nextM)
    return nextMonthMillis to nextKey
}

/**
 * Formats the upcoming last day of the Jalali month as e.g. "۳۰ آذر ساعت ۲۰:۳۰".
 */
fun formatNextEndOfMonthScheduleLabel(
    nowMillis: Long = System.currentTimeMillis(),
    hour: Int = 20,
    minute: Int = 30
): String {
    val (_, targetMonthKey) = computeNextEndOfJalaliMonthTrigger(nowMillis, hour, minute)
    val parts = targetMonthKey.split("-")
    val y = parts.getOrNull(0)?.toIntOrNull() ?: return getMonthLabel(targetMonthKey)
    val m = parts.getOrNull(1)?.toIntOrNull() ?: return getMonthLabel(targetMonthKey)
    val lastDay = daysInJalaliMonth(y, m)
    val monthName = JALALI_MONTH_NAMES.getOrElse(m - 1) { "" }
    return "${toPersianDigits(lastDay)} $monthName ساعت ${formatReminderTime(hour, minute)}"
}

/**
 * Returns true if today is within the last 2 days of the current Jalali month.
 */
fun isNearEndOfJalaliMonth(date: Date = Date()): Boolean {
    val (jy, jm, jd) = getCurrentJalaliDate(date)
    val lastDay = daysInJalaliMonth(jy, jm)
    return jd >= (lastDay - 1)
}

data class PasswordStrength(
    val level: Int,
    val label: String,
    val colorHex: Long
)

fun getPasswordStrength(password: String): PasswordStrength {
    if (password.isEmpty()) return PasswordStrength(0, "", 0xFFDDE1EC)
    var score = 0
    if (password.length >= 6) score += 1
    if (password.length >= 10 || (password.any { it.isLetter() } && password.any { it.isDigit() })) {
        score += 1
    }
    if (password.any { !it.isLetterOrDigit() } || (password.any { it.isUpperCase() } && password.any { it.isLowerCase() })) {
        score += 1
    }
    return when {
        score <= 1 -> PasswordStrength(1, "ضعیف", 0xFFC4323A)
        score == 2 -> PasswordStrength(2, "متوسط", 0xFFD97706)
        else -> PasswordStrength(3, "قوی", 0xFF23794F)
    }
}

fun normalizeUsername(raw: String): String = raw.trim().lowercase(Locale.US)

fun validateUsername(raw: String): Pair<Boolean, String?> {
    val normalized = normalizeUsername(raw)
    if (normalized.length < 3 || normalized.length > 30) {
        return false to "نام کاربری باید بین ۳ تا ۳۰ کاراکتر باشد."
    }
    if (!USERNAME_REGEX.matches(normalized)) {
        return false to "نام کاربری فقط می‌تواند شامل حروف انگلیسی، عدد، نقطه، خط تیره یا زیرخط باشد."
    }
    return true to null
}

fun validatePassword(raw: String): Pair<Boolean, String?> {
    if (raw.length < 6) {
        return false to "رمز عبور باید حداقل ۶ کاراکتر باشد."
    }
    if (raw.length > 128) {
        return false to "رمز عبور نباید بیشتر از ۱۲۸ کاراکتر باشد."
    }
    return true to null
}
