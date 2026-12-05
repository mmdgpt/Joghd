package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.model.GroupMemberStats
import com.example.model.GroupMonthLedger
import com.example.model.SharedGroup
import com.example.ui.theme.BadRed
import com.example.ui.theme.BadSoft
import com.example.ui.theme.BgPage
import com.example.ui.theme.GoodGreen
import com.example.ui.theme.GoodSoft
import com.example.ui.theme.Ink
import com.example.ui.theme.InkSoft
import com.example.ui.theme.LineColor
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Violet
import com.example.ui.theme.VioletTint
import com.example.ui.theme.WarnAmber
import com.example.ui.theme.WarnBar
import com.example.ui.theme.WarnSoft
import com.example.util.GroupReportPdfExporter
import com.example.util.formatToman
import com.example.util.getMonthLabel
import com.example.util.toPersianDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun GroupMonthlyReportDialog(
    group: SharedGroup,
    ledger: GroupMonthLedger,
    activeMonth: String,
    memberStats: List<GroupMemberStats>,
    onClose: () -> Unit,
    onToast: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var exporting by remember { mutableStateOf(false) }

    val monthLabel = remember(activeMonth) { getMonthLabel(activeMonth) }
    val balance = ledger.remainingBalance
    val cap = group.monthlyBudget
    val capPercent = if (cap > 0L) ((ledger.totalExpense.toDouble() / cap.toDouble()) * 100.0).toInt() else 0

    val categoryBreakdown = remember(ledger.expenses) {
        ledger.expenses
            .groupBy { it.categoryLabel.ifBlank { "سایر" } }
            .map { (label, items) ->
                val emoji = items.firstOrNull()?.categoryEmoji ?: "🧾"
                Triple("$emoji $label", items.size, items.sumOf { it.amount })
            }
            .sortedByDescending { it.third }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        exporting = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        GroupReportPdfExporter.writeReportPdf(
                            context = context,
                            group = group,
                            ledger = ledger,
                            activeMonth = activeMonth,
                            memberStats = memberStats,
                            outputStream = out
                        )
                    } ?: error("دسترسی به مسیر ذخیره‌سازی میسر نشد.")
                }
            }
            exporting = false
            result.onSuccess {
                onToast("فایل PDF گزارش ماهانه گروه با موفقیت ذخیره شد.", false)
            }.onFailure {
                onToast("ذخیره فایل PDF ناموفق بود: ${it.localizedMessage.orEmpty()}", true)
            }
        }
    }

    val sharePdf: () -> Unit = {
        if (!exporting) {
            exporting = true
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val file = GroupReportPdfExporter.exportToCacheFile(
                            context = context,
                            group = group,
                            ledger = ledger,
                            activeMonth = activeMonth,
                            memberStats = memberStats
                        )
                        FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file
                        )
                    }
                }
                exporting = false
                result.onSuccess { uri ->
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "گزارش ماهانه گروه ${group.name} - $monthLabel")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "ارسال گزارش PDF گروه"))
                }.onFailure {
                    onToast("ساخت فایل PDF ناموفق بود.", true)
                }
            }
        }
    }

    val copySummaryText: () -> Unit = {
        val text = buildString {
            append("📊 گزارش ماهانه گروه «${group.name}» ($monthLabel)\n")
            append("━━━━━━━━━━━━━━\n")
            append("💰 درآمد مشترک: ${formatToman(ledger.totalIncome)} تومان\n")
            append("🧾 جمع مخارج مشترک: ${formatToman(ledger.totalExpense)} تومان\n")
            append(
                if (balance >= 0L) "✅ مانده مشترک: ${formatToman(balance)} تومان\n"
                else "⚠️ کسری بودجه: ${formatToman(-balance)} تومان\n"
            )
            if (cap > 0L) {
                append("🎯 سقف مخارج ماهانه: ${formatToman(cap)} تومان (${toPersianDigits(capPercent)}٪ مصرف)\n")
            }
            if (categoryBreakdown.isNotEmpty()) {
                append("\n📌 تفکیک دسته‌بندی‌ها:\n")
                categoryBreakdown.forEach { (label, count, sum) ->
                    append("• $label (${toPersianDigits(count)} مورد): ${formatToman(sum)} تومان\n")
                }
            }
            append("\n👥 عملکرد اعضا:\n")
            memberStats.forEach { m ->
                append("• ${m.name}: درآمد ${formatToman(m.incomeContributed)} ت | خرج ${formatToman(m.expensePaid)} ت\n")
            }
        }
        clipboard.setText(AnnotatedString(text))
        onToast("خلاصه گزارش ماهانه کپی شد.", false)
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = SurfaceWhite,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(VioletTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = Violet, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "گزارش ماهانه «${group.name}»",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$monthLabel · ${toPersianDigits(ledger.expenses.size)} هزینه و ${toPersianDigits(ledger.incomes.size)} درآمد",
                                fontSize = 12.sp,
                                color = InkSoft
                            )
                        }
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(BgPage)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "بستن", tint = Ink)
                    }
                }

                // Summary Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportStatMiniCard(
                        label = "درآمد مشترک",
                        value = "${formatToman(ledger.totalIncome)} ت",
                        valueColor = GoodGreen,
                        bgColor = GoodSoft,
                        modifier = Modifier.weight(1f)
                    )
                    ReportStatMiniCard(
                        label = "مخارج مشترک",
                        value = "${formatToman(ledger.totalExpense)} ت",
                        valueColor = BadRed,
                        bgColor = BadSoft,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportStatMiniCard(
                        label = if (balance >= 0L) "مانده مشترک" else "کسری بودجه",
                        value = "${formatToman(balance)} ت",
                        valueColor = if (balance >= 0L) GoodGreen else BadRed,
                        bgColor = BgPage,
                        modifier = Modifier.weight(1f)
                    )
                    ReportStatMiniCard(
                        label = "سقف مخارج ماهانه",
                        value = if (cap > 0L) "${formatToman(cap)} ت" else "تعیین نشده",
                        valueColor = when {
                            cap <= 0L -> InkSoft
                            ledger.totalExpense > cap -> BadRed
                            capPercent >= 80 -> WarnAmber
                            else -> Violet
                        },
                        bgColor = BgPage,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Monthly spending cap progress bar
                if (cap > 0L) {
                    val capBarColor = when {
                        ledger.totalExpense > cap -> BadRed
                        capPercent >= 80 -> WarnBar
                        else -> GoodGreen
                    }
                    val capRemain = cap - ledger.totalExpense
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (capRemain < 0L) BadSoft else if (capPercent >= 80) WarnSoft else GoodSoft)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (capRemain >= 0L) {
                                    "مانده تا سقف: ${formatToman(capRemain)} ت"
                                } else {
                                    "عبور از سقف: ${formatToman(-capRemain)} ت"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (capRemain < 0L) BadRed else if (capPercent >= 80) WarnAmber else GoodGreen
                            )
                            Text(
                                text = "${toPersianDigits(capPercent)}٪",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = capBarColor
                            )
                        }
                        ProgressBarRounded(
                            percent = capPercent,
                            barColor = capBarColor,
                            trackColor = SurfaceWhite.copy(alpha = 0.7f),
                            heightDp = 8
                        )
                    }
                }

                // Category breakdown
                if (categoryBreakdown.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(BgPage)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "تفکیک مخارج بر اساس دسته‌بندی",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink
                        )
                        categoryBreakdown.forEach { (label, count, sum) ->
                            val pct = if (ledger.totalExpense > 0L) ((sum.toDouble() / ledger.totalExpense.toDouble()) * 100.0).toInt() else 0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$label (${toPersianDigits(count)})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${formatToman(sum)} ت · ${toPersianDigits(pct)}٪",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Violet
                                )
                            }
                        }
                    }
                }

                // Member summary
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(BgPage)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "عملکرد اعضا در $monthLabel",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink
                    )
                    memberStats.forEach { m ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (m.owner) "${m.name} (مدیر)" else m.name,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "خرج ${formatToman(m.expensePaid)} ت",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = BadRed
                            )
                        }
                    }
                }

                // PDF Export Actions
                Button(
                    onClick = {
                        if (!exporting) {
                            savePdfLauncher.launch(
                                GroupReportPdfExporter.buildSuggestedFileName(group, activeMonth)
                            )
                        }
                    },
                    enabled = !exporting,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Violet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("group_report_save_pdf_button")
                ) {
                    if (exporting) {
                        CircularProgressIndicator(
                            color = SurfaceWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("در حال ساخت فایل PDF…", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    } else {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ذخیره فایل PDF در گوشی", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = sharePdf,
                        enabled = !exporting,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Violet),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("group_report_share_pdf_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, tint = Violet, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ارسال PDF", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Violet)
                    }

                    OutlinedButton(
                        onClick = copySummaryText,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, LineColor),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("group_report_copy_text_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = Ink, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("کپی متن", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportStatMiniCard(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    bgColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = InkSoft
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
