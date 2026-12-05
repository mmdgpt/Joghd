package com.example.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.GroupMemberStats
import com.example.model.GroupMonthLedger
import com.example.model.SharedGroup
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object GroupReportPdfExporter {

    private const val PAGE_WIDTH = 595 // A4 points
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 32f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN_X * 2f
    private const val FOOTER_Y = PAGE_HEIGHT - 28f
    private const val MAX_Y = PAGE_HEIGHT - 54f

    private val COLOR_INK = Color.parseColor("#1B2A4E")
    private val COLOR_INK_SOFT = Color.parseColor("#646B84")
    private val COLOR_VIOLET = Color.parseColor("#5B3FD6")
    private val COLOR_VIOLET_SOFT = Color.parseColor("#EEE9FF")
    private val COLOR_BG_LIGHT = Color.parseColor("#F4F5FA")
    private val COLOR_LINE = Color.parseColor("#DDE1EC")
    private val COLOR_GOOD = Color.parseColor("#23794F")
    private val COLOR_GOOD_SOFT = Color.parseColor("#E3F5EC")
    private val COLOR_BAD = Color.parseColor("#C4323A")
    private val COLOR_BAD_SOFT = Color.parseColor("#FDE8E9")
    private val COLOR_WARN = Color.parseColor("#D97706")
    private val COLOR_WHITE = Color.WHITE

    fun buildSuggestedFileName(group: SharedGroup, monthKey: String): String {
        val safeGroup = group.name
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .take(28)
            .ifEmpty { "group" }
        return "joghd-$safeGroup-$monthKey.pdf"
    }

    fun exportToCacheFile(
        context: Context,
        group: SharedGroup,
        ledger: GroupMonthLedger,
        activeMonth: String,
        memberStats: List<GroupMemberStats>
    ): File {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, buildSuggestedFileName(group, activeMonth))
        FileOutputStream(file).use { fos ->
            writeReportPdf(context, group, ledger, activeMonth, memberStats, fos)
        }
        return file
    }

    fun writeReportPdf(
        context: Context,
        group: SharedGroup,
        ledger: GroupMonthLedger,
        activeMonth: String,
        memberStats: List<GroupMemberStats>,
        outputStream: OutputStream
    ) {
        val regularTypeface = ResourcesCompat.getFont(context, R.font.vazir_regular) ?: Typeface.SANS_SERIF
        val boldTypeface = ResourcesCompat.getFont(context, R.font.vazir_bold) ?: Typeface.DEFAULT_BOLD

        val document = PdfDocument()
        val monthLabel = getMonthLabel(activeMonth)
        var pageNumber = 1
        var currentPage = document.startPage(
            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        )
        var canvas = currentPage.canvas
        var y = 30f

        fun drawFooter(c: Canvas, pNum: Int) {
            val linePaint = Paint().apply {
                color = COLOR_LINE
                strokeWidth = 0.8f
            }
            c.drawLine(MARGIN_X, FOOTER_Y - 12f, PAGE_WIDTH - MARGIN_X, FOOTER_Y - 12f, linePaint)
            val footerPaint = makeTextPaint(regularTypeface, 9f, COLOR_INK_SOFT)
            drawRtlText(
                c,
                "گزارش ماهانه گروه «${group.name}» · $monthLabel · تولیدشده با اپلیکیشن جغد",
                MARGIN_X + 70f,
                FOOTER_Y - 8f,
                CONTENT_WIDTH - 70f,
                footerPaint
            )
            drawRtlText(
                c,
                "صفحه ${toPersianDigits(pNum)}",
                MARGIN_X,
                FOOTER_Y - 8f,
                70f,
                footerPaint,
                Layout.Alignment.ALIGN_OPPOSITE
            )
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > MAX_Y) {
                drawFooter(canvas, pageNumber)
                document.finishPage(currentPage)
                pageNumber += 1
                currentPage = document.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                )
                canvas = currentPage.canvas
                // Compact top running header on subsequent pages
                val headerPaint = makeTextPaint(boldTypeface, 11f, COLOR_VIOLET)
                drawRtlText(
                    canvas,
                    "ادامه گزارش ماهانه گروه «${group.name}» — $monthLabel",
                    MARGIN_X,
                    24f,
                    CONTENT_WIDTH,
                    headerPaint
                )
                val dividerPaint = Paint().apply { color = COLOR_LINE; strokeWidth = 1f }
                canvas.drawLine(MARGIN_X, 44f, PAGE_WIDTH - MARGIN_X, 44f, dividerPaint)
                y = 54f
            }
        }

        // ==================== PAGE 1 HEADER BANNER ====================
        val bannerRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 78f)
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_VIOLET }
        canvas.drawRoundRect(bannerRect, 14f, 14f, bannerPaint)

        val bannerTitlePaint = makeTextPaint(boldTypeface, 16f, COLOR_WHITE)
        val bannerSubPaint = makeTextPaint(regularTypeface, 10.5f, Color.parseColor("#E6E0FF"))
        drawRtlText(
            canvas,
            "گزارش مالی ماهانه گروه «${group.name}»",
            MARGIN_X + 16f,
            y + 16f,
            CONTENT_WIDTH - 32f,
            bannerTitlePaint
        )
        drawRtlText(
            canvas,
            "دوره: $monthLabel   |   تعداد اعضا: ${toPersianDigits(group.memberCount)} نفر   |   کد گروه: ${group.inviteCode}",
            MARGIN_X + 16f,
            y + 46f,
            CONTENT_WIDTH - 32f,
            bannerSubPaint
        )
        y += 92f

        // ==================== SUMMARY KPI CARDS ====================
        val balance = ledger.remainingBalance
        val cap = group.monthlyBudget
        val capPercent = if (cap > 0L) ((ledger.totalExpense.toDouble() / cap.toDouble()) * 100.0).toInt() else 0

        val cardGap = 8f
        val cardWidth = (CONTENT_WIDTH - cardGap * 3f) / 4f
        val cardHeight = 64f
        val cards = listOf(
            Triple("درآمد مشترک", "${formatToman(ledger.totalIncome)} ت", COLOR_GOOD),
            Triple("جمع مخارج", "${formatToman(ledger.totalExpense)} ت", COLOR_INK),
            Triple(
                if (balance >= 0L) "مانده مشترک" else "کسری بودجه",
                "${formatToman(balance)} ت",
                if (balance >= 0L) COLOR_GOOD else COLOR_BAD
            ),
            Triple(
                "سقف مخارج ماهانه",
                if (cap > 0L) "${formatToman(cap)} ت" else "تعیین نشده",
                when {
                    cap <= 0L -> COLOR_INK_SOFT
                    ledger.totalExpense > cap -> COLOR_BAD
                    capPercent >= 80 -> COLOR_WARN
                    else -> COLOR_VIOLET
                }
            )
        )

        // Draw RTL right-to-left (card 0 on far right)
        cards.forEachIndexed { idx, (label, value, accentColor) ->
            val left = (PAGE_WIDTH - MARGIN_X) - (idx + 1) * cardWidth - idx * cardGap
            val rect = RectF(left, y, left + cardWidth, y + cardHeight)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_BG_LIGHT }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_LINE
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            }
            canvas.drawRoundRect(rect, 10f, 10f, bgPaint)
            canvas.drawRoundRect(rect, 10f, 10f, strokePaint)

            drawRtlText(
                canvas,
                label,
                left + 8f,
                y + 10f,
                cardWidth - 16f,
                makeTextPaint(regularTypeface, 9.5f, COLOR_INK_SOFT)
            )
            drawRtlText(
                canvas,
                value,
                left + 8f,
                y + 32f,
                cardWidth - 16f,
                makeTextPaint(boldTypeface, 11.5f, accentColor)
            )
        }
        y += cardHeight + 12f

        // Monthly spending cap progress bar if cap > 0
        if (cap > 0L) {
            val statusColor = when {
                ledger.totalExpense > cap -> COLOR_BAD
                capPercent >= 80 -> COLOR_WARN
                else -> COLOR_GOOD
            }
            val statusBg = when {
                ledger.totalExpense > cap -> COLOR_BAD_SOFT
                capPercent >= 80 -> Color.parseColor("#FFF4DD")
                else -> COLOR_GOOD_SOFT
            }
            val capRemain = cap - ledger.totalExpense
            val capStatusText = if (capRemain >= 0L) {
                "مصرف از سقف ماهانه: ${toPersianDigits(capPercent)}٪  |  باقی‌مانده تا سقف: ${formatToman(capRemain)} تومان"
            } else {
                "هشدار: ${toPersianDigits(capPercent)}٪ سقف مصرف شده (${formatToman(-capRemain)} تومان بیش از سقف مجاز)"
            }
            val boxRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 42f)
            canvas.drawRoundRect(boxRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = statusBg })
            drawRtlText(
                canvas,
                capStatusText,
                MARGIN_X + 12f,
                y + 7f,
                CONTENT_WIDTH - 24f,
                makeTextPaint(boldTypeface, 10f, statusColor)
            )
            // Progress track
            val trackRect = RectF(MARGIN_X + 12f, y + 27f, PAGE_WIDTH - MARGIN_X - 12f, y + 34f)
            canvas.drawRoundRect(trackRect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_WHITE })
            val fillRatio = (capPercent.coerceIn(0, 100)) / 100f
            val fillWidth = (trackRect.width() * fillRatio).coerceAtLeast(if (fillRatio > 0f) 6f else 0f)
            if (fillWidth > 0f) {
                val fillRect = RectF(trackRect.right - fillWidth, trackRect.top, trackRect.right, trackRect.bottom)
                canvas.drawRoundRect(fillRect, 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = statusColor })
            }
            y += 54f
        }

        // ==================== SECTION 1: MEMBER BREAKDOWN ====================
        fun drawSectionTitle(title: String) {
            ensureSpace(34f)
            val accentBar = RectF(PAGE_WIDTH - MARGIN_X - 4f, y + 3f, PAGE_WIDTH - MARGIN_X, y + 18f)
            canvas.drawRoundRect(accentBar, 2f, 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_VIOLET })
            drawRtlText(
                canvas,
                title,
                MARGIN_X,
                y,
                CONTENT_WIDTH - 10f,
                makeTextPaint(boldTypeface, 12.5f, COLOR_INK)
            )
            y += 24f
        }

        drawSectionTitle("عملکرد اعضای گروه (${toPersianDigits(memberStats.size)} عضو)")

        // Table Header: Member | Role | Income | Expense
        val memCols = floatArrayOf(170f, 95f, 133f, 133f) // sum = 531
        fun drawTableRow(
            cols: FloatArray,
            values: List<String>,
            isHeader: Boolean,
            shaded: Boolean = false,
            valueColors: List<Int>? = null
        ) {
            val rowHeight = if (isHeader) 24f else 22f
            ensureSpace(rowHeight + 2f)
            val rect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowHeight)
            val bgColor = when {
                isHeader -> COLOR_VIOLET_SOFT
                shaded -> COLOR_BG_LIGHT
                else -> COLOR_WHITE
            }
            canvas.drawRect(rect, Paint().apply { color = bgColor })
            val borderPaint = Paint().apply { color = COLOR_LINE; strokeWidth = 0.6f }
            canvas.drawLine(MARGIN_X, y + rowHeight, PAGE_WIDTH - MARGIN_X, y + rowHeight, borderPaint)

            var rightX = PAGE_WIDTH - MARGIN_X
            cols.forEachIndexed { idx, w ->
                val cellLeft = rightX - w
                val txt = values.getOrElse(idx) { "" }
                val textColor = valueColors?.getOrNull(idx) ?: if (isHeader) COLOR_VIOLET else COLOR_INK
                val paint = makeTextPaint(
                    if (isHeader || idx == 0) boldTypeface else regularTypeface,
                    if (isHeader) 9.5f else 9.5f,
                    textColor
                )
                drawRtlText(canvas, txt, cellLeft + 6f, y + 4f, w - 12f, paint)
                rightX = cellLeft
            }
            y += rowHeight
        }

        drawTableRow(memCols, listOf("نام عضو", "نقش", "درآمد ثبت‌شده", "مخارج پرداخت‌شده"), isHeader = true)
        memberStats.forEachIndexed { idx, m ->
            drawTableRow(
                cols = memCols,
                values = listOf(
                    m.name,
                    if (m.owner) "مدیر گروه" else "عضو",
                    "${formatToman(m.incomeContributed)} ت",
                    "${formatToman(m.expensePaid)} ت"
                ),
                isHeader = false,
                shaded = idx % 2 == 1,
                valueColors = listOf(COLOR_INK, COLOR_INK_SOFT, COLOR_GOOD, COLOR_BAD)
            )
        }
        y += 14f

        // ==================== SECTION 2: CATEGORY BREAKDOWN ====================
        if (ledger.expenses.isNotEmpty()) {
            val categoryGroups = ledger.expenses
                .groupBy { it.categoryLabel.ifBlank { "سایر" } }
                .map { (catName, list) ->
                    Triple(catName, list.size, list.sumOf { it.amount })
                }
                .sortedByDescending { it.third }

            drawSectionTitle("تفکیک مخارج بر اساس دسته‌بندی")
            val catCols = floatArrayOf(210f, 80f, 151f, 90f)
            drawTableRow(catCols, listOf("دسته‌بندی", "تعداد", "جمع مبلغ", "سهم از کل"), isHeader = true)
            categoryGroups.forEachIndexed { idx, (catName, count, sum) ->
                val pct = if (ledger.totalExpense > 0L) ((sum.toDouble() / ledger.totalExpense.toDouble()) * 100.0).toInt() else 0
                drawTableRow(
                    cols = catCols,
                    values = listOf(
                        catName,
                        "${toPersianDigits(count)} مورد",
                        "${formatToman(sum)} تومان",
                        "${toPersianDigits(pct)}٪"
                    ),
                    isHeader = false,
                    shaded = idx % 2 == 1,
                    valueColors = listOf(COLOR_INK, COLOR_INK_SOFT, COLOR_INK, COLOR_VIOLET)
                )
            }
            y += 14f
        }

        // ==================== SECTION 3: DETAILED EXPENSES ====================
        drawSectionTitle("ریز مخارج مشترک (${toPersianDigits(ledger.expenses.size)} مورد)")
        if (ledger.expenses.isEmpty()) {
            ensureSpace(26f)
            drawRtlText(
                canvas,
                "در این ماه هیچ هزینه مشترکی ثبت نشده است.",
                MARGIN_X,
                y,
                CONTENT_WIDTH,
                makeTextPaint(regularTypeface, 10f, COLOR_INK_SOFT)
            )
            y += 24f
        } else {
            val expCols = floatArrayOf(175f, 95f, 95f, 56f, 110f)
            drawTableRow(expCols, listOf("عنوان هزینه", "دسته‌بندی", "پرداخت‌کننده", "روز", "مبلغ"), isHeader = true)
            ledger.expenses.sortedBy { it.dayOfMonth }.forEachIndexed { idx, exp ->
                drawTableRow(
                    cols = expCols,
                    values = listOf(
                        exp.title.take(36),
                        exp.categoryLabel.take(20),
                        exp.paidByName.take(18),
                        "روز ${toPersianDigits(exp.dayOfMonth)}",
                        "${formatToman(exp.amount)} ت"
                    ),
                    isHeader = false,
                    shaded = idx % 2 == 1,
                    valueColors = listOf(COLOR_INK, COLOR_INK_SOFT, COLOR_INK_SOFT, COLOR_INK_SOFT, COLOR_BAD)
                )
            }
            y += 14f
        }

        // ==================== SECTION 4: DETAILED INCOMES ====================
        if (ledger.incomes.isNotEmpty()) {
            drawSectionTitle("ریز درآمدهای مشترک (${toPersianDigits(ledger.incomes.size)} مورد)")
            val incCols = floatArrayOf(225f, 125f, 61f, 120f)
            drawTableRow(incCols, listOf("عنوان درآمد", "ثبت‌کننده", "روز", "مبلغ"), isHeader = true)
            ledger.incomes.sortedBy { it.dayOfMonth }.forEachIndexed { idx, inc ->
                drawTableRow(
                    cols = incCols,
                    values = listOf(
                        inc.title.take(40),
                        inc.addedByName.take(22),
                        "روز ${toPersianDigits(inc.dayOfMonth)}",
                        "+ ${formatToman(inc.amount)} ت"
                    ),
                    isHeader = false,
                    shaded = idx % 2 == 1,
                    valueColors = listOf(COLOR_INK, COLOR_INK_SOFT, COLOR_INK_SOFT, COLOR_GOOD)
                )
            }
        }

        drawFooter(canvas, pageNumber)
        document.finishPage(currentPage)

        try {
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }

    private fun makeTextPaint(typeface: Typeface, sizePt: Float, color: Int): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.textSize = sizePt
            this.color = color
        }
    }

    private fun drawRtlText(
        canvas: Canvas,
        text: String,
        left: Float,
        top: Float,
        width: Float,
        paint: TextPaint,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ) {
        val safeWidth = width.toInt().coerceAtLeast(10)
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, safeWidth)
            .setAlignment(alignment)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(false)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(left, top)
        layout.draw(canvas)
        canvas.restore()
    }
}
