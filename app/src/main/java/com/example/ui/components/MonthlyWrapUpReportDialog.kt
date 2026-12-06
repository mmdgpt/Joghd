package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.PaymentMethod
import com.example.ui.theme.BadRed
import com.example.ui.theme.BadSoft
import com.example.ui.theme.BgPage
import com.example.ui.theme.DividerSoft
import com.example.ui.theme.GoodGreen
import com.example.ui.theme.GoodSoft
import com.example.ui.theme.Ink
import com.example.ui.theme.InkBody
import com.example.ui.theme.InkSoft
import com.example.ui.theme.LavenderHeroCenter
import com.example.ui.theme.LavenderHeroEdge
import com.example.ui.theme.LineSoft
import com.example.ui.theme.SegmentedAuthBg
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Violet
import com.example.ui.theme.VioletTint
import com.example.ui.theme.WarnAmber
import com.example.ui.theme.WarnBar
import com.example.ui.theme.WarnSoft
import com.example.util.CategorySpendInsight
import com.example.util.InsightSeverity
import com.example.util.MonthlyInsightAnalyzer
import com.example.util.MonthlySpendingReport
import com.example.util.SplurgeVerdict
import com.example.util.formatNextEndOfMonthScheduleLabel
import com.example.util.formatToman
import com.example.util.toPersianDigits
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun MonthlyWrapUpReportDialog(
    userName: String,
    report: MonthlySpendingReport,
    endOfMonthNotifEnabled: Boolean,
    onChangeMonth: (Int) -> Unit,
    onClose: () -> Unit,
    onCopied: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }

    val verdictAccent = when (report.verdict) {
        SplurgeVerdict.SUPER_SAVER -> GoodGreen
        SplurgeVerdict.BALANCED, SplurgeVerdict.NO_DATA -> Violet
        SplurgeVerdict.MODERATE_SPLURGE -> WarnBar
        SplurgeVerdict.HEAVY_SPLURGE -> BadRed
    }
    val verdictBadgeBg = when (report.verdict) {
        SplurgeVerdict.SUPER_SAVER -> GoodSoft
        SplurgeVerdict.BALANCED, SplurgeVerdict.NO_DATA -> VioletTint
        SplurgeVerdict.MODERATE_SPLURGE -> WarnSoft
        SplurgeVerdict.HEAVY_SPLURGE -> BadSoft
    }
    val verdictBadgeText = when (report.verdict) {
        SplurgeVerdict.SUPER_SAVER -> GoodGreen
        SplurgeVerdict.BALANCED, SplurgeVerdict.NO_DATA -> Violet
        SplurgeVerdict.MODERATE_SPLURGE -> WarnAmber
        SplurgeVerdict.HEAVY_SPLURGE -> BadRed
    }
    val heroCenterColor = when (report.verdict) {
        SplurgeVerdict.SUPER_SAVER -> GoodSoft
        SplurgeVerdict.MODERATE_SPLURGE -> WarnSoft
        SplurgeVerdict.HEAVY_SPLURGE -> BadSoft
        else -> LavenderHeroCenter
    }
    val heroOwlDrawable = when (report.verdict) {
        SplurgeVerdict.SUPER_SAVER -> R.drawable.owl_settled
        SplurgeVerdict.MODERATE_SPLURGE, SplurgeVerdict.HEAVY_SPLURGE -> R.drawable.owl_overbudget
        else -> R.drawable.owl_healthy
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = BgPage,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .testTag("monthly_wrapup_report_dialog")
        ) {
            Column(modifier = Modifier.fillMaxHeight()) {
                // Top Header Bar with Month Stepper
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(SurfaceWhite)
                            .testTag("monthly_wrapup_close_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "بستن گزارش ماهانه", tint = Ink)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(SurfaceWhite)
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        IconButton(
                            onClick = { onChangeMonth(-1) },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("monthly_wrapup_prev_month")
                        ) {
                            Icon(Icons.Filled.ChevronRight, contentDescription = "ماه قبل", tint = InkSoft)
                        }
                        Text(
                            text = report.monthLabel,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        IconButton(
                            onClick = { onChangeMonth(1) },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("monthly_wrapup_next_month")
                        ) {
                            Icon(Icons.Filled.ChevronLeft, contentDescription = "ماه بعد", tint = InkSoft)
                        }
                    }

                    Spacer(modifier = Modifier.size(48.dp))
                }

                // Scrollable Report Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Atmospheric Verdict Hero Card + Splurge Gauge
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0.0f to heroCenterColor,
                                        0.68f to LavenderHeroEdge,
                                        1.0f to SurfaceWhite
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 18.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = verdictBadgeBg
                            ) {
                                Text(
                                    text = report.verdict.badgeLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = verdictBadgeText,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OwlMascotImage(
                                drawableRes = heroOwlDrawable,
                                contentDescription = report.verdict.badgeLabel,
                                radialFeather = true,
                                modifier = Modifier.size(132.dp)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = report.headline,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink,
                                textAlign = TextAlign.Center,
                                lineHeight = 28.sp
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = report.subheadline,
                                fontSize = 13.sp,
                                color = InkBody,
                                textAlign = TextAlign.Center,
                                lineHeight = 21.sp,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )

                            if (report.expenseCount > 0) {
                                Spacer(modifier = Modifier.height(14.dp))
                                SplurgeScoreGauge(
                                    score = report.splurgeScore,
                                    accentColor = verdictAccent
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // 2-Column KPI Cards
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(20.dp),
                                    color = SurfaceWhite
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text("کل خرج ${report.monthLabel}", fontSize = 11.sp, color = InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = formatToman(report.totalSpent),
                                            fontSize = 19.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "تومان · ${toPersianDigits(report.expenseCount)} تراکنش",
                                            fontSize = 11.sp,
                                            color = InkSoft
                                        )
                                    }
                                }

                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(20.dp),
                                    color = SurfaceWhite
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        val showSplurge = report.splurgeAmount > 0L
                                        Text(
                                            text = if (showSplurge) "برآورد ولخرجی" else "مانده بودجه",
                                            fontSize = 11.sp,
                                            color = InkSoft,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (showSplurge) {
                                                formatToman(report.splurgeAmount)
                                            } else if (report.totalBudget > 0L) {
                                                formatToman(abs(report.remainingBudget))
                                            } else {
                                                "۰"
                                            },
                                            fontSize = 19.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (showSplurge) BadRed else GoodGreen,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (showSplurge) "تومان اضافه خرج" else "تومان در کنترل",
                                            fontSize = 11.sp,
                                            color = InkSoft
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. Food & Snack Warning Spotlight (if notable)
                    if (report.foodAndSnackTotal > 0L && report.foodAndSnackSharePercent >= 22) {
                        val isHighFood = report.foodAndSnackSharePercent >= 32
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = if (isHighFood) BadSoft else WarnSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(SurfaceWhite),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("🍽️", fontSize = 24.sp)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isHighFood) "برای خوراکی و غذا زیادی خرج کردی!" else "چشم‌انداز خرج خوراکی و غذا",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isHighFood) BadRed else WarnAmber
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "${formatToman(report.foodAndSnackTotal)} تومان (${toPersianDigits(report.foodAndSnackSharePercent)}٪ کل خرج ماه) در ${toPersianDigits(report.foodAndSnackCount)} مورد خوراکی، کافه و غذا.",
                                        fontSize = 12.sp,
                                        color = InkBody,
                                        lineHeight = 19.sp
                                    )
                                }
                            }
                        }
                    }

                    // 3. Personalized Smart Insights
                    if (report.highlights.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = SurfaceWhite,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "تحلیل هوشمند جغد از ${report.monthLabel}",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Ink
                                )
                                report.highlights.forEachIndexed { idx, item ->
                                    if (idx > 0) {
                                        HorizontalDivider(color = DividerSoft, thickness = 1.dp)
                                    }
                                    val badgeBg = when (item.severity) {
                                        InsightSeverity.GOOD -> GoodSoft
                                        InsightSeverity.INFO -> VioletTint
                                        InsightSeverity.WARNING -> WarnSoft
                                        InsightSeverity.DANGER -> BadSoft
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(13.dp))
                                                .background(badgeBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(item.emoji, fontSize = 19.sp)
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Ink
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = item.detail,
                                                fontSize = 12.sp,
                                                color = InkBody,
                                                lineHeight = 19.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Category Breakdown (Where did the money go?)
                    if (report.categoryInsights.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = SurfaceWhite,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "پول‌هایت کجا خرج شد؟",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Ink
                                )
                                report.categoryInsights.take(6).forEachIndexed { idx, cat ->
                                    if (idx > 0) {
                                        HorizontalDivider(color = DividerSoft, thickness = 1.dp)
                                    }
                                    CategoryInsightRow(cat = cat)
                                }
                            }
                        }
                    }

                    // 5. Payment Method Breakdown Strip
                    if (report.expenseCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = SurfaceWhite,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "تفکیک روش پرداخت",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Ink
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Filled.CreditCard, contentDescription = null, tint = Violet, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text("کارت", fontSize = 11.sp, color = InkSoft)
                                        Text(
                                            text = formatToman(report.paymentBreakdown[PaymentMethod.CARD] ?: 0L),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Ink
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                        Text("🌐", fontSize = 15.sp)
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text("آنلاین", fontSize = 11.sp, color = InkSoft)
                                        Text(
                                            text = formatToman(report.paymentBreakdown[PaymentMethod.ONLINE] ?: 0L),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Ink
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                        Text("💵", fontSize = 15.sp)
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text("نقدی", fontSize = 11.sp, color = InkSoft)
                                        Text(
                                            text = formatToman(report.paymentBreakdown[PaymentMethod.CASH] ?: 0L),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Ink
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 6. Actionable Next-Month Tip & Auto-Notification Schedule Footer
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = VioletTint,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = Violet,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "پیشنهاد جغد برای ماه بعد",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Violet
                                )
                            }
                            Text(
                                text = report.nextMonthTip,
                                fontSize = 13.sp,
                                color = Ink,
                                lineHeight = 21.sp
                            )
                            if (endOfMonthNotifEnabled) {
                                HorizontalDivider(color = Violet.copy(alpha = 0.14f), thickness = 1.dp)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.NotificationsActive,
                                        contentDescription = null,
                                        tint = Violet,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "اعلان خودکار پایان ماه بعدی: ${formatNextEndOfMonthScheduleLabel()}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = InkBody
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }

                HorizontalDivider(color = LineSoft, thickness = 1.dp)

                // Sticky Bottom Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceWhite)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val text = MonthlyInsightAnalyzer.formatShareableText(report, userName)
                            clipboard.setText(AnnotatedString(text))
                            copied = true
                            onCopied()
                            scope.launch {
                                delay(2000L)
                                copied = false
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Violet),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("monthly_wrapup_copy_button")
                    ) {
                        Icon(
                            if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (copied) "کپی شد" else "کپی گزارش",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Button(
                        onClick = onClose,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SegmentedAuthBg, contentColor = Ink),
                        modifier = Modifier
                            .weight(0.75f)
                            .heightIn(min = 50.dp)
                    ) {
                        Text("بستن", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SplurgeScoreGauge(
    score: Int,
    accentColor: Color
) {
    var target by remember { mutableStateOf(0f) }
    LaunchedEffect(score) {
        target = score.coerceIn(0, 100) / 100f
    }
    val animatedFraction by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "splurge_gauge_sweep"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .width(196.dp)
                .height(108.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .width(196.dp)
                    .height(108.dp)
            ) {
                val strokePx = 14.dp.toPx()
                val arcDiameter = (size.width - strokePx * 2f).coerceAtMost((size.height - strokePx) * 2f)
                val topLeft = Offset(
                    x = (size.width - arcDiameter) / 2f,
                    y = size.height - arcDiameter / 2f - strokePx / 2f
                )
                val arcSize = Size(arcDiameter, arcDiameter)

                drawArc(
                    color = SurfaceWhite.copy(alpha = 0.85f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentColor,
                    startAngle = 180f,
                    sweepAngle = 180f * animatedFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Text(
                    text = "${toPersianDigits(score)} / ۱۰۰",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink
                )
                Text(
                    text = "شاخص ولخرجی ماه",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkSoft
                )
            }
        }
    }
}

@Composable
private fun CategoryInsightRow(cat: CategorySpendInsight) {
    val barColor = when {
        cat.overBudgetAmount > 0L -> BadRed
        cat.isSplurgeFlagged -> WarnBar
        else -> Violet
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(cat.tone.bgColor),
                contentAlignment = Alignment.Center
            ) {
                Text(cat.emoji, fontSize = 20.sp)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cat.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = cat.tagLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (cat.overBudgetAmount > 0L) BadRed else if (cat.isSplurgeFlagged) WarnAmber else InkSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${formatToman(cat.spent)} ت",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (cat.overBudgetAmount > 0L) BadRed else Ink
                )
                Text(
                    text = "${toPersianDigits(cat.sharePercent)}٪ · ${toPersianDigits(cat.expenseCount)} خرج",
                    fontSize = 11.sp,
                    color = InkSoft
                )
            }
        }
        ProgressBarRounded(
            percent = cat.sharePercent.coerceIn(4, 100),
            barColor = barColor,
            trackColor = BgPage,
            heightDp = 7
        )
    }
}
