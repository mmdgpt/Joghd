package com.example.sms

import com.example.util.toEnglishDigits
import kotlinx.serialization.Serializable
import kotlin.math.abs

@Serializable
enum class SmsTransactionType(val wireKey: String, val label: String) {
    WITHDRAWAL("withdrawal", "برداشت"),
    DEPOSIT("deposit", "واریز")
}

@Serializable
data class PendingBankTransaction(
    val id: String,
    val bankName: String,
    val sender: String,
    val transactionType: SmsTransactionType,
    val amountToman: Long,
    val rawAmount: Long,
    val wasConvertedFromRial: Boolean,
    val cardOrAccountHint: String? = null,
    val rawMessage: String,
    val receivedAtMillis: Long = System.currentTimeMillis()
)

object IranBankSmsParser {

    private data class BankPattern(
        val displayName: String,
        val senderKeywords: List<String>,
        val bodyKeywords: List<String>
    )

    private val BANK_PATTERNS = listOf(
        BankPattern("بلوبانک سامان", listOf("blubank", "blu"), listOf("بلوبانک", "بلو بانک", "blubank", "بلوکارت")),
        BankPattern("ویپاد پاسارگاد", listOf("wepod"), listOf("ویپاد", "wepod")),
        BankPattern("توبانک گردشگری", listOf("tobank"), listOf("توبانک", "تو بانک", "tobank")),
        BankPattern("باجت تجارت", listOf("bajet"), listOf("باجت", "bajet")),
        BankPattern("بانکینو", listOf("bankino"), listOf("بانکینو", "bankino")),
        BankPattern("امیدبانک سپه", listOf("omidbank"), listOf("امیدبانک", "امید بانک", "omidbank")),
        BankPattern("آبانک آینده", listOf("abank", "abantak"), listOf("آبانک", "آبانتک", "abank")),
        BankPattern("بانک ملت", listOf("mellat", "bankmellat", "bmellat"), listOf("بانک ملت", "بملت", "ملت")),
        BankPattern("بانک ملی ایران", listOf("bmi", "melli", "bankmelli", "baam", "982000142", "30000142"), listOf("بانک ملی", "ملی ایران", "بام ملی", "سامانه بام")),
        BankPattern("بانک سامان", listOf("saman", "sb24"), listOf("بانک سامان", "سامان")),
        BankPattern("بانک پاسارگاد", listOf("pasargad", "bpi"), listOf("بانک پاسارگاد", "پاسارگاد")),
        BankPattern("بانک تجارت", listOf("tejarat", "tjb"), listOf("بانک تجارت", "تجارت")),
        BankPattern("بانک صادرات ایران", listOf("saderat", "bsi", "sepehr"), listOf("بانک صادرات", "سپهر صادرات", "صادرات")),
        BankPattern("بانک سپه", listOf("sepah", "banksepah", "ansar", "ghavamin", "kosar", "hekmat"), listOf("بانک سپه", "سپه", "انصار", "قوامین", "حکمت ایرانیان")),
        BankPattern("بانک کشاورزی", listOf("keshavarzi", "bki", "agri"), listOf("بانک کشاورزی", "کشاورزی", "بکا")),
        BankPattern("بانک مسکن", listOf("maskan"), listOf("بانک مسکن", "مسکن")),
        BankPattern("بانک شهر", listOf("shahr", "shahrbank"), listOf("بانک شهر")),
        BankPattern("بانک رفاه", listOf("refah"), listOf("بانک رفاه", "رفاه کارگران")),
        BankPattern("بانک آینده", listOf("ayandeh"), listOf("بانک آینده")),
        BankPattern("بانک پارسیان", listOf("parsian", "pec"), listOf("بانک پارسیان", "پارسیان")),
        BankPattern("بانک سینا", listOf("sina", "sinabank"), listOf("بانک سینا")),
        BankPattern("بانک اقتصاد نوین", listOf("enbank", "eghtesad"), listOf("اقتصاد نوین")),
        BankPattern("بانک مهر ایران", listOf("qmb", "mehreiran", "mehrbank"), listOf("مهر ایران", "قرض الحسنه مهر", "بانک مهر")),
        BankPattern("بانک رسالت", listOf("resalat", "rqbank"), listOf("بانک رسالت", "قرض الحسنه رسالت", "رسالت")),
        BankPattern("بانک کارآفرین", listOf("karafarin"), listOf("کارآفرین")),
        BankPattern("بانک دی", listOf("daybank", "bankday"), listOf("بانک دی")),
        BankPattern("بانک گردشگری", listOf("tourism"), listOf("گردشگری")),
        BankPattern("بانک خاورمیانه", listOf("mebank", "middleeast"), listOf("خاورمیانه")),
        BankPattern("بانک ایران‌زمین", listOf("iranzamin", "izbank"), listOf("ایران زمین")),
        BankPattern("پست‌بانک ایران", listOf("postbank"), listOf("پست بانک")),
        BankPattern("بانک توسعه تعاون", listOf("ttbank"), listOf("توسعه تعاون")),
        BankPattern("بانک صنعت و معدن", listOf("bim"), listOf("صنعت و معدن")),
        BankPattern("موسسه ملل", listOf("melal"), listOf("موسسه ملل", "بانک ملل"))
    )

    private val EXCLUDE_KEYWORDS = listOf(
        "رمز پویا", "رمزپویا", "رمز دوم", "رمزدوم", "رمز یکبار", "رمز عبور",
        "کد تایید", "کد تأیید", "کد ورود", "کد فعال", "کد امنیتی",
        "محرمانه", "در اختیار دیگران قرار ندهید", "در اختیار کسی قرار ندهید",
        "otp", "passcode", "verification code", "one-time",
        "تراکنش ناموفق", "ناموفق", "عدم موجودی", "موجودی ناکافی",
        "کسر نشد", "لغو شد", "رد شد", "انجام نشد",
        "حساب مسدود", "کارت مسدود", "مسدود شد", "خطا در تراکنش"
    )

    private val DEPOSIT_STRONG_PHRASES = listOf(
        "واریز به حساب", "واریز به کارت", "واریز وجه", "واریز شد", "واریز گردید", "واریز",
        "به حسابتان واریز", "به حساب شما واریز", "به حسابتان اضافه", "به حساب شما اضافه",
        "به حسابت نشست", "به حسابتان نشست", "به حسابت اومد", "به حسابت آمد", "پول اومد",
        "به کارت شما", "به حساب شما", "به حسابتان", "به حسابت", "انتقال به حساب شما",
        "اضافه شد", "اضافه گردید",
        "افزایش موجودی", "افزایش", "افزایشی", "بستانکار", "بستانکاری",
        "دریافت وجه", "دریافت شد", "دریافتی", "دریافت",
        "برگشت وجه", "برگشت خورد", "برگشت", "عودت", "استرداد",
        "ورودی", "حقوق", "سود سپرده", "سود ماهانه", "یارانه", "پاداش",
        "شارژ حساب", "شارژ کیف", "deposit", "credited", "credit"
    )

    private val WITHDRAWAL_STRONG_PHRASES = listOf(
        "برداشت از حساب", "برداشت از کارت", "برداشت وجه", "برداشت شد", "برداشت گردید", "برداشته شد", "برداشت",
        "از حسابتان کم", "از حساب شما کم", "از حسابت کم", "از حسابت رفت", "پولی از حسابت رفت",
        "از کارت شما", "از حساب شما", "از حسابتان", "از حسابت",
        "کم شد", "کم گردید", "خارج شد", "خرج کردی", "خرید کردی", "پرداخت کردی", "انتقال دادی",
        "کسر از حساب", "کسر شد", "کسر گردید", "کسر وجه", "کسر",
        "خرید کالا", "خرید اینترنتی", "خرید شارژ", "خرید از", "خرید",
        "پرداخت قبض", "پرداخت قسط", "پرداخت وجه", "پرداخت شد", "پرداخت گردید", "پرداخت",
        "انتقال از حساب", "انتقال از کارت", "انتقال از",
        "بدهکار", "بدهکاری", "خروجی", "کاهش موجودی", "کاهش", "کاهشی",
        "کارمزد", "قسط", "قبض", "تراکنش پوز", "عابر بانک", "خودپرداز",
        "withdraw", "withdrawal", "debited", "debit", "purchase", "payment"
    )

    // Transfer keywords that default to withdrawal ONLY when no unambiguous deposit/withdrawal cue exists
    private val TRANSFER_FALLBACK_PHRASES = listOf(
        "کارت به کارت", "انتقال وجه", "انتقال به", "پایا", "ساتنا", "پل", "انتقال"
    )

    private val BANK_CONTEXT_KEYWORDS = listOf(
        "مانده", "موجودی", "حساب", "کارت", "ریال", "تومان", "تومن",
        "تراکنش", "شبا", "پایا", "ساتنا", "بانک", "عابر", "شاپرک",
        "خودپرداز", "پوز", "مبلغ", "بدهکار", "بستانکار", "برداشت", "واریز",
        "balance", "rial", "irr", "toman"
    )

    // Regexes for sanitizing non-amount numbers before extracting transaction amounts
    private val BIDI_AND_CONTROL_REGEX = Regex("[\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069\\u061C\\uFEFF]")
    private val DATE_REGEX = Regex("\\b(?:13|14)?\\d{2}[/-]\\d{1,2}[/-]\\d{1,2}\\b")
    private val TIME_REGEX = Regex("\\b\\d{1,2}:\\d{2}(?::\\d{2})?\\b")
    private val MASKED_CARD_REGEX = Regex("(?:\\d{4,6}[ \\t]*[*.\\-xX]{2,}[ \\t]*\\d{2,4}|\\*{2,}\\d{2,6})")
    private val BALANCE_CLAUSE_REGEX = Regex(
        "(?:مانده(?:[ \\t]*حساب|[ \\t]*کارت|[ \\t]*کل|[ \\t]*قابل[ \\t]*برداشت|[ \\t]*جدید|[ \\t]*فعلی)?|موجودی(?:[ \\t]*حساب|[ \\t]*کارت|[ \\t]*کل|[ \\t]*فعلی|[ \\t]*جدید|[ \\t]*قابل[ \\t]*برداشت)?|باقی[ \\t]*مانده|balance)[ \\t]*[:=\\-]?[ \\t]*[+-]?[ \\t]*\\d[\\d,.]{0,20}(?:[ \\t]*[+-])?(?:[ \\t]*(?:ریال|تومان|تومن|irr|rial|toman))?",
        RegexOption.IGNORE_CASE
    )
    private val LABELED_ID_REGEX = Regex(
        "(?:شماره[ \\t]*حساب|شماره[ \\t]*کارت|شبا|شماره[ \\t]*پیگیری|کد[ \\t]*پیگیری|پیگیری|مرجع|ارجاع|شماره[ \\t]*مرجع|کد[ \\t]*مرجع|شعبه|کد[ \\t]*شعبه|ترمینال|پایانه|پذیرنده|کد[ \\t]*ملی|تلفن|شماره[ \\t]*تماس)[ \\t]*[:=\\-]?[ \\t]*(?:IR)?[\\d*.\\-/]{3,28}",
        RegexOption.IGNORE_CASE
    )
    private val BARE_ACCOUNT_ID_REGEX = Regex(
        "(?:حساب|کارت)(?:[ \\t]*[:=][ \\t]*(?:IR)?[\\d*.\\-/]{4,28}|[ \\t]+(?:IR)?(?:\\d[\\d*.\\-/]*[*.\\-/][\\d*.\\-/]+|\\d{7,24}))(?![,\\d])(?![ \\t]*(?:ریال|تومان|تومن|irr|rial|toman))",
        RegexOption.IGNORE_CASE
    )

    // Extraction patterns in priority order (sign must be directly attached to digits)
    private val LABELED_AMOUNT_REGEX = Regex(
        "(?:مبلغ(?:[ \\t]*تراکنش)?|برداشت(?:[ \\t]*وجه)?|واریز(?:[ \\t]*وجه)?|خرید|پرداخت|کسر|انتقال(?:[ \\t]*وجه)?|افزایش|کاهش|بدهکار|بستانکار|دریافت|برگشت|عودت|کارمزد|قسط|تراکنش|amount|debit|credit)[ \\t]*[:=]?[ \\t]*([+-]?)(\\d{1,3}(?:,\\d{3})+|\\d{3,13})(?:\\.\\d{1,2})?([+-]?)(?:[ \\t]*(ریال|تومان|تومن|irr|rial|toman))?",
        RegexOption.IGNORE_CASE
    )
    private val CURRENCY_AMOUNT_REGEX = Regex(
        "([+-]?)(\\d{1,3}(?:,\\d{3})+|\\d{3,13})(?:\\.\\d{1,2})?([+-]?)[ \\t]*(ریال|تومان|تومن|irr|rial|toman)",
        RegexOption.IGNORE_CASE
    )
    private val SIGNED_AMOUNT_REGEX = Regex(
        "(?:^|[\\s:])([+-])(\\d{1,3}(?:,\\d{3})+|\\d{3,13})(?:\\.\\d{1,2})?(?=$|[\\s\\n.,])|(?:^|[\\s:])(\\d{1,3}(?:,\\d{3})+|\\d{3,13})(?:\\.\\d{1,2})?([+-])(?=$|[\\s\\n.,])"
    )
    private val GROUPED_NUMBER_REGEX = Regex("([+-]?)(\\d{1,3}(?:,\\d{3})+)(?:\\.\\d{1,2})?([+-]?)")
    private val PLAIN_NUMBER_REGEX = Regex("\\b(\\d{3,11})\\b")

    private val CARD_OR_ACCOUNT_HINT_REGEX = Regex(
        "(?:کارت|حساب|شماره[ \\t]*حساب|شماره[ \\t]*کارت)[ \\t]*[:=\\-]?[ \\t]*([\\d*.\\-]{4,24})"
    )

    private data class AmountMatch(
        val amount: Long,
        val sign: Char?,
        val matchedSnippet: String,
        val explicitUnit: String? = null
    )

    /**
     * Parses an incoming Iranian bank SMS into a PendingBankTransaction.
     * Supports 30+ Iranian banks, neobanks, short codes, BiDi Unicode marks,
     * Rial/Toman units, and excludes OTP/failed/non-banking messages.
     */
    fun parse(
        sender: String,
        rawBody: String,
        receivedAtMillis: Long = System.currentTimeMillis()
    ): PendingBankTransaction? {
        val normalizedBody = normalizeText(rawBody)
        if (normalizedBody.length < 6) return null

        val lowerBody = normalizedBody.lowercase()
        val lowerSender = normalizeText(sender).lowercase()

        // 1. Exclude OTPs, verification codes, and failed transactions
        if (EXCLUDE_KEYWORDS.any { lowerBody.contains(it) }) {
            return null
        }

        // 2. Detect bank name (optional — falls back to "بانک" if bank context is valid)
        val detectedBank = detectBankName(lowerSender, lowerBody)

        // 3. Extract card/account hint BEFORE masking IDs
        val cardHint = extractCardOrAccountHint(normalizedBody)

        // 4. Sanitize text so dates, times, card/account IDs, tracking codes, and balance clauses
        //    (including "مانده قابل برداشت") never interfere with amount or direction detection
        val sanitized = sanitizeForAmountExtraction(normalizedBody)
        val sanitizedLower = sanitized.lowercase().replace("قابل برداشت", " ")

        // 5. Extract transaction amount using prioritized strategies
        val amountMatch = extractAmount(sanitized, normalizedBody) ?: return null
        val rawAmount = amountMatch.amount
        if (rawAmount < 100L || rawAmount > 100_000_000_000_000L) return null

        // 6. Detect transaction direction (withdrawal vs deposit) using sanitized text
        val txType = detectTransactionType(
            sanitizedLower = sanitizedLower,
            snippetLower = amountMatch.matchedSnippet.lowercase(),
            detectedSign = amountMatch.sign
        ) ?: return null

        // 7. Require bank identity OR at least one banking/currency context cue
        val hasBankContext = detectedBank != null ||
            BANK_CONTEXT_KEYWORDS.any { lowerBody.contains(it) }
        if (!hasBankContext) return null

        // 8. Determine unit (Rial vs Toman) and convert to Toman
        val isToman = isAmountInToman(
            lowerBody = lowerBody,
            snippetLower = amountMatch.matchedSnippet.lowercase(),
            explicitUnit = amountMatch.explicitUnit
        )
        val amountToman = if (isToman) rawAmount else (rawAmount / 10L)
        if (amountToman < 10L) return null

        return PendingBankTransaction(
            id = "sms_${receivedAtMillis}_${abs((sender + rawAmount + txType.wireKey).hashCode())}",
            bankName = detectedBank ?: "بانک",
            sender = sender.trim().take(40),
            transactionType = txType,
            amountToman = amountToman,
            rawAmount = rawAmount,
            wasConvertedFromRial = !isToman,
            cardOrAccountHint = cardHint,
            rawMessage = rawBody.trim().take(280),
            receivedAtMillis = receivedAtMillis
        )
    }

    private fun normalizeText(input: String): String {
        val noBidi = BIDI_AND_CONTROL_REGEX.replace(input, "")
        val digits = toEnglishDigits(noBidi)
        val sb = StringBuilder(digits.length)
        for (ch in digits) {
            when (ch) {
                'ي', 'ئ' -> sb.append('ی')
                'ك' -> sb.append('ک')
                'ة' -> sb.append('ه')
                'أ', 'إ' -> sb.append('ا')
                'ؤ' -> sb.append('و')
                '٬', '،', '٫' -> sb.append(',')
                '\u2212', '\u2013', '\u2014', '\uFE63', '\uFF0D' -> sb.append('-')
                '\uFE62', '\uFF0B' -> sb.append('+')
                '\u200C', '\u00A0' -> sb.append(' ')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .trim()
    }

    private fun detectBankName(lowerSender: String, lowerBody: String): String? {
        for (bank in BANK_PATTERNS) {
            if (bank.senderKeywords.any { lowerSender.contains(it) }) {
                return bank.displayName
            }
        }
        for (bank in BANK_PATTERNS) {
            if (bank.bodyKeywords.any { lowerBody.contains(it) }) {
                return bank.displayName
            }
        }
        // Check standalone line "ملی" or "بلو" without colliding with ordinary words
        val lines = lowerBody.split("\n").map { it.trim() }
        if (lines.any { it == "ملی" || it == "بام" }) return "بانک ملی ایران"
        if (lines.any { it == "بلو" }) return "بلوبانک سامان"
        return null
    }

    private fun sanitizeForAmountExtraction(normalized: String): String {
        var text = normalized
        text = BALANCE_CLAUSE_REGEX.replace(text, " ")
        text = MASKED_CARD_REGEX.replace(text, " ")
        text = DATE_REGEX.replace(text, " ")
        text = TIME_REGEX.replace(text, " ")
        text = LABELED_ID_REGEX.replace(text, " ")
        text = BARE_ACCOUNT_ID_REGEX.replace(text, " ")
        return text
    }

    private fun parseDigits(numStr: String): Long? {
        val clean = numStr.filter { it.isDigit() }
        if (clean.isEmpty()) return null
        return clean.toLongOrNull()
    }

    private fun isLikelyYearOrAccount(numStr: String, value: Long, hasSignOrComma: Boolean): Boolean {
        val digitsOnly = numStr.filter { it.isDigit() }
        if (!hasSignOrComma && digitsOnly.length == 4 && value in 1390L..1425L) return true
        if (!hasSignOrComma && digitsOnly.length >= 11) return true
        return false
    }

    private fun extractAmount(sanitized: String, fullNormalized: String): AmountMatch? {
        // Priority 1: Explicitly labeled amount ("مبلغ: 500,000 ریال", "برداشت:250,000-", "واریز 1,000,000")
        for (m in LABELED_AMOUNT_REGEX.findAll(sanitized)) {
            val leadSign = m.groupValues[1].firstOrNull()
            val numStr = m.groupValues[2]
            val trailSign = m.groupValues[3].firstOrNull()
            val unit = m.groupValues[4].lowercase().takeIf { it.isNotEmpty() }
            val sign = leadSign ?: trailSign
            val value = parseDigits(numStr) ?: continue
            if (value >= 100L && !isLikelyYearOrAccount(numStr, value, sign != null || numStr.contains(',') || unit != null)) {
                return AmountMatch(amount = value, sign = sign, matchedSnippet = m.value, explicitUnit = unit)
            }
        }

        // Priority 2: Amount directly followed by currency ("250,000 ریال", "500 تومان")
        for (m in CURRENCY_AMOUNT_REGEX.findAll(sanitized)) {
            val leadSign = m.groupValues[1].firstOrNull()
            val numStr = m.groupValues[2]
            val trailSign = m.groupValues[3].firstOrNull()
            val unit = m.groupValues[4].lowercase()
            val sign = leadSign ?: trailSign
            val value = parseDigits(numStr) ?: continue
            if (value >= 100L) {
                return AmountMatch(amount = value, sign = sign, matchedSnippet = m.value, explicitUnit = unit)
            }
        }

        // Priority 3: Explicitly signed amount ("-1,500,000", "500,000-", "+2,000,000")
        for (m in SIGNED_AMOUNT_REGEX.findAll(sanitized)) {
            val isLead = m.groupValues[1].isNotEmpty()
            val sign = if (isLead) m.groupValues[1].firstOrNull() else m.groupValues[4].firstOrNull()
            val numStr = if (isLead) m.groupValues[2] else m.groupValues[3]
            val value = parseDigits(numStr) ?: continue
            if (value >= 100L) {
                return AmountMatch(amount = value, sign = sign, matchedSnippet = m.value)
            }
        }

        // Priority 4: Comma-grouped number anywhere in sanitized non-balance text
        for (m in GROUPED_NUMBER_REGEX.findAll(sanitized)) {
            val leadSign = m.groupValues[1].firstOrNull()
            val numStr = m.groupValues[2]
            val trailSign = m.groupValues[3].firstOrNull()
            val value = parseDigits(numStr) ?: continue
            if (value >= 100L) {
                return AmountMatch(amount = value, sign = leadSign ?: trailSign, matchedSnippet = m.value)
            }
        }

        // Priority 5: Plain numeric amount on sanitized text (e.g. "برداشت 500000")
        for (m in PLAIN_NUMBER_REGEX.findAll(sanitized)) {
            val numStr = m.groupValues[1]
            val value = parseDigits(numStr) ?: continue
            if (value >= 100L && !isLikelyYearOrAccount(numStr, value, false)) {
                return AmountMatch(amount = value, sign = null, matchedSnippet = m.value)
            }
        }

        // Fallback: check full normalized text line-by-line excluding balance lines in case
        // a bank put account + amount on one segment that got overly masked
        val nonBalanceLines = fullNormalized.split("\n").filter { line ->
            val l = line.lowercase()
            !l.contains("مانده") && !l.contains("موجودی") && !l.contains("balance")
        }
        for (line in nonBalanceLines) {
            val cleanLine = TIME_REGEX.replace(DATE_REGEX.replace(MASKED_CARD_REGEX.replace(line, " "), " "), " ")
            CURRENCY_AMOUNT_REGEX.find(cleanLine)?.let { m ->
                val value = parseDigits(m.groupValues[2])
                if (value != null && value >= 100L) {
                    return AmountMatch(
                        amount = value,
                        sign = m.groupValues[1].firstOrNull() ?: m.groupValues[3].firstOrNull(),
                        matchedSnippet = m.value,
                        explicitUnit = m.groupValues[4].lowercase()
                    )
                }
            }
        }

        return null
    }

    private fun detectTransactionType(
        sanitizedLower: String,
        snippetLower: String,
        detectedSign: Char?
    ): SmsTransactionType? {
        if (detectedSign == '-') return SmsTransactionType.WITHDRAWAL
        if (detectedSign == '+') return SmsTransactionType.DEPOSIT

        // Check matched snippet first (highest locality)
        val snippetDeposit = DEPOSIT_STRONG_PHRASES.any { snippetLower.contains(it) }
        val snippetWithdrawal = WITHDRAWAL_STRONG_PHRASES.any { snippetLower.contains(it) }
        if (snippetDeposit && !snippetWithdrawal) return SmsTransactionType.DEPOSIT
        if (snippetWithdrawal && !snippetDeposit) return SmsTransactionType.WITHDRAWAL

        // Check sanitized body for unambiguous deposit/withdrawal phrases
        val firstDepositIdx = DEPOSIT_STRONG_PHRASES
            .map { sanitizedLower.indexOf(it) }
            .filter { it >= 0 }
            .minOrNull()
        val firstWithdrawalIdx = WITHDRAWAL_STRONG_PHRASES
            .map { sanitizedLower.indexOf(it) }
            .filter { it >= 0 }
            .minOrNull()

        return when {
            firstWithdrawalIdx != null && firstDepositIdx == null -> SmsTransactionType.WITHDRAWAL
            firstDepositIdx != null && firstWithdrawalIdx == null -> SmsTransactionType.DEPOSIT
            firstWithdrawalIdx != null && firstDepositIdx != null -> {
                if (sanitizedLower.contains("به حساب شما") || sanitizedLower.contains("به حسابتان") || sanitizedLower.contains("به حسابت")) {
                    SmsTransactionType.DEPOSIT
                } else if (sanitizedLower.contains("از حساب شما") || sanitizedLower.contains("از حسابتان") || sanitizedLower.contains("از حسابت")) {
                    SmsTransactionType.WITHDRAWAL
                } else if (firstWithdrawalIdx <= firstDepositIdx) {
                    SmsTransactionType.WITHDRAWAL
                } else {
                    SmsTransactionType.DEPOSIT
                }
            }
            TRANSFER_FALLBACK_PHRASES.any { sanitizedLower.contains(it) } -> SmsTransactionType.WITHDRAWAL
            else -> null
        }
    }

    private fun isAmountInToman(
        lowerBody: String,
        snippetLower: String,
        explicitUnit: String?
    ): Boolean {
        if (explicitUnit != null) {
            return explicitUnit == "تومان" || explicitUnit == "تومن" || explicitUnit == "toman"
        }
        if (snippetLower.contains("تومان") || snippetLower.contains("تومن") || snippetLower.contains("toman")) return true
        if (snippetLower.contains("ریال") || snippetLower.contains("rial") || snippetLower.contains("irr")) return false
        val hasToman = lowerBody.contains("تومان") || lowerBody.contains("تومن") || lowerBody.contains("toman")
        val hasRial = lowerBody.contains("ریال") || lowerBody.contains("rial") || lowerBody.contains("irr")
        return hasToman && !hasRial
    }

    private fun extractCardOrAccountHint(normalizedBody: String): String? {
        MASKED_CARD_REGEX.find(normalizedBody)?.let { match ->
            val last4 = match.value.filter { it.isDigit() }.takeLast(4)
            if (last4.length == 4) return "****$last4"
        }
        CARD_OR_ACCOUNT_HINT_REGEX.find(normalizedBody)?.let { match ->
            val digits = match.groupValues[1].filter { it.isDigit() }
            if (digits.length >= 4) return "****${digits.takeLast(4)}"
        }
        return null
    }
}
