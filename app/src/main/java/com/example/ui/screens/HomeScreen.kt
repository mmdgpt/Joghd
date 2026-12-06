package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Category
import com.example.model.CategoryBudgetStatus
import com.example.model.Expense
import com.example.model.HomeMoodState
import com.example.model.MonthSummary
import com.example.model.PaymentReminder
import com.example.model.UserProfile
import com.example.sms.PendingBankTransaction
import com.example.sms.SmsTransactionType
import com.example.ui.components.OwlAvatar
import com.example.ui.components.OwlAvatarSize
import com.example.ui.components.OwlMascotImage
import com.example.ui.components.ProgressBarRounded
import com.example.ui.theme.BadRed
import com.example.ui.theme.BadSoft
import com.example.ui.theme.BgPage
import com.example.ui.theme.DividerSoft
import com.example.ui.theme.GoodGreen
import com.example.ui.theme.GoodSoft
import com.example.ui.theme.Ink
import com.example.ui.theme.InkBody
import com.example.ui.theme.InkFaint
import com.example.ui.theme.InkSoft
import com.example.ui.theme.LavenderEmptyGlow
import com.example.ui.theme.LavenderHeroCenter
import com.example.ui.theme.LavenderHeroEdge
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Violet
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletDark
import com.example.ui.theme.VioletTint
import com.example.ui.theme.WarnAmber
import com.example.ui.theme.WarnBar
import com.example.ui.theme.WarnSoft
import com.example.util.MonthlySpendingReport
import com.example.util.SplurgeVerdict
import com.example.util.formatRelativePersianDate
import com.example.util.formatReminderCountdown
import com.example.util.formatToman
import com.example.util.getMonthLabel
import com.example.util.isNearEndOfJalaliMonth
import com.example.util.shiftJalaliMonth
import com.example.util.toPersianDigits
import kotlin.math.abs

private data class MoodPresentation(
    val title: String,
    @DrawableRes val imageRes: Int
)

private fun moodPresentation(mood: HomeMoodState): MoodPresentation = when (mood) {
    HomeMoodState.NO_EXPENSES -> MoodPresentation("پروندهٔ این ماهت هنوز سفیده!", R.drawable.owl_healthy)
    HomeMoodState.SETTLED -> MoodPresentation("بودجه ماهت کاملاً روبه‌راهه!", R.drawable.owl_settled)
    HomeMoodState.HEALTHY -> MoodPresentation("جغد حواسش به جیبت هست!", R.drawable.owl_healthy)
    HomeMoodState.WARNING -> MoodPresentation("کم‌کم نزدیک سقف بودجه‌ای!", R.drawable.owl_overbudget)
    HomeMoodState.OVERBUDGET -> MoodPresentation("خرجت از بودجه زده بالا!", R.drawable.owl_overbudget)
}

@Composable
fun HomeScreen(
    profile: UserProfile,
    summary: MonthSummary,
    categories: List<Category>,
    recentExpenses: List<Expense>,
    activeMonth: String,
    prevMonthRecurringCount: Int,
    showReminder: Boolean,
    activeReminderCount: Int = 0,
    nextUpcomingReminder: PaymentReminder? = null,
    pendingSmsTransactions: List<PendingBankTransaction> = emptyList(),
    hasGroups: Boolean = true,
    monthlyReport: MonthlySpendingReport? = null,
    onChangeMonth: (String) -> Unit,
    onCopyPrevRecurring: () -> Unit,
    onDismissReminder: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenPendingSms: (PendingBankTransaction) -> Unit = {},
    onOpenProfile: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenExpense: (String) -> Unit,
    onOpenAllActivities: () -> Unit,
    onAddExpense: (String?) -> Unit,
    onAddCategory: () -> Unit,
    onCreateGroup: () -> Unit = {},
    onJoinGroup: () -> Unit = {},
    onOpenMonthlyReceipt: () -> Unit
) {
    val moodInfo = moodPresentation(summary.mood)
    val monthLabel = getMonthLabel(activeMonth)
    val categoryMap = categories.associateBy { it.id }
    val hasCategories = categories.isNotEmpty()
    val topCategories = summary.categorySummaries.filter { it.spent > 0L }.take(4)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPage),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "صفحه دخل و خرج ${profile.name}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "مدیریت مخارج ماهانه · $monthLabel",
                            fontSize = 12.sp,
                            color = InkSoft
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(SurfaceWhite)
                            .clickable(onClick = onOpenReminders)
                            .testTag("home_reminders_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = "یادآورهای پرداخت",
                            tint = if (activeReminderCount > 0) Violet else InkSoft,
                            modifier = Modifier.size(22.dp)
                        )
                        if (activeReminderCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Violet),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = toPersianDigits(activeReminderCount.coerceAtMost(9)),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SurfaceWhite
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenProfile)
                            .testTag("home_profile_avatar")
                    ) {
                        OwlAvatar(avatarId = profile.avatarId, size = OwlAvatarSize.LG)
                    }
                }
            }

            // Jalali Month Stepper
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceWhite,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onChangeMonth(shiftJalaliMonth(activeMonth, -1)) }
                                .testTag("month_prev_button")
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.ChevronRight, contentDescription = "ماه قبل", tint = InkSoft, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("ماه قبل", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InkSoft)
                        }

                        Text(
                            text = monthLabel,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink
                        )

                        Row(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onChangeMonth(shiftJalaliMonth(activeMonth, 1)) }
                                .testTag("month_next_button")
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ماه بعد", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InkSoft)
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(Icons.Filled.ChevronLeft, contentDescription = "ماه بعد", tint = InkSoft, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Pending Bank SMS Transactions Inbox
            if (pendingSmsTransactions.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = SurfaceWhite,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_pending_sms_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(VioletTint),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.AccountBalance,
                                            contentDescription = null,
                                            tint = Violet,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "${toPersianDigits(pendingSmsTransactions.size)} تراکنش پیامکی جدید",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Ink
                                        )
                                        Text(
                                            text = "برای مشخص کردن علت و ثبت، لمس کن",
                                            fontSize = 11.sp,
                                            color = InkSoft
                                        )
                                    }
                                }
                            }

                            pendingSmsTransactions.take(4).forEachIndexed { idx, tx ->
                                if (idx > 0) {
                                    HorizontalDivider(color = DividerSoft, thickness = 1.dp)
                                }
                                val isWithdrawal = tx.transactionType == SmsTransactionType.WITHDRAWAL
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 54.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onOpenPendingSms(tx) }
                                        .padding(vertical = 6.dp, horizontal = 4.dp)
                                        .testTag("home_pending_sms_item_${tx.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isWithdrawal) BadSoft else GoodSoft
                                    ) {
                                        Text(
                                            text = tx.transactionType.label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isWithdrawal) BadRed else GoodGreen,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tx.bankName,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${formatToman(tx.amountToman)} تومان",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isWithdrawal) BadRed else GoodGreen
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = VioletTint
                                    ) {
                                        Text(
                                            text = "تعیین علت",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Violet,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Upcoming Scheduled Payment Reminder Strip
            if (nextUpcomingReminder != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = SurfaceWhite,
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenReminders)
                            .testTag("home_next_reminder_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(VioletTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Notifications,
                                    contentDescription = null,
                                    tint = Violet,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "یادآور بعدی: ${nextUpcomingReminder.title}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(formatReminderCountdown(nextUpcomingReminder))
                                        if (nextUpcomingReminder.amount > 0L) {
                                            append(" · ${formatToman(nextUpcomingReminder.amount)} تومان")
                                        }
                                    },
                                    fontSize = 12.sp,
                                    color = InkSoft,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "مدیریت",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Violet
                            )
                        }
                    }
                }
            }

            // Dismissible Alert Banner
            if (showReminder && hasCategories && (summary.overBudgetCategories.isNotEmpty() || summary.recurringTotal > 0L)) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = SurfaceWhite,
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(VioletTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.Notifications,
                                    contentDescription = null,
                                    tint = VioletBright,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (summary.overBudgetCategories.isNotEmpty()) {
                                        "هشدار بودجه در ${toPersianDigits(summary.overBudgetCategories.size)} دسته"
                                    } else {
                                        "مخارج ثابت $monthLabel"
                                    },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Ink
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (summary.overBudgetCategories.isNotEmpty()) {
                                        "دسته «${summary.overBudgetCategories.first().category.name}» از سقف بودجه ماهانه عبور کرده است."
                                    } else {
                                        "تا الان ${formatToman(summary.recurringTotal)} تومان هزینه ثابت ماهانه ثبت شده است."
                                    },
                                    fontSize = 12.sp,
                                    color = InkSoft,
                                    lineHeight = 18.sp
                                )
                            }
                            IconButton(
                                onClick = onDismissReminder,
                                modifier = Modifier.testTag("dismiss_reminder_button")
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "بستن یادآور", tint = InkSoft)
                            }
                        }
                    }
                }
            }

            if (!hasCategories) {
                // Brand-new account empty state
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(210.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colorStops = arrayOf(
                                            0.0f to LavenderEmptyGlow,
                                            0.74f to BgPage,
                                            1.0f to BgPage
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            OwlMascotImage(
                                drawableRes = R.drawable.owl_healthy,
                                contentDescription = "جغد منتظر اولین دسته",
                                radialFeather = true,
                                modifier = Modifier.size(190.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "هنوز هیچ خرجی\nزیر نظر جغد نیست!",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink,
                            textAlign = TextAlign.Center,
                            lineHeight = 34.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "اولین دسته‌بندی خرج‌هات (مثل خانه، خوراک یا رفت‌وآمد) رو بساز تا مدیریت بودجه $monthLabel شروع بشه.",
                            fontSize = 14.sp,
                            lineHeight = 24.sp,
                            color = InkBody,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        Button(
                            onClick = onAddCategory,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Violet),
                            modifier = Modifier
                                .widthIn(max = 320.dp)
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("home_create_first_category_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ساخت اولین دسته", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            } else if (!hasGroups) {
                // Mandatory first-group setup state (mirrors mandatory first-category setup)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp, horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(196.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colorStops = arrayOf(
                                            0.0f to LavenderEmptyGlow,
                                            0.74f to BgPage,
                                            1.0f to BgPage
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            OwlMascotImage(
                                drawableRes = R.drawable.owl_healthy,
                                contentDescription = "جغد منتظر اولین گروه",
                                radialFeather = true,
                                modifier = Modifier.size(176.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "اولین گروهت رو بساز!",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "برای ثبت هر رسید پرداختی و مشخص کردن اینکه جز مخارج کدام گروه است، ساخت یک گروه (یا عضویت با کد گروه) اجباری است.",
                            fontSize = 14.sp,
                            lineHeight = 24.sp,
                            color = InkBody,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = onCreateGroup,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Violet),
                            modifier = Modifier
                                .widthIn(max = 320.dp)
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("home_create_first_group_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ساخت اولین گروه", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceWhite,
                            modifier = Modifier
                                .widthIn(max = 320.dp)
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onJoinGroup)
                                .testTag("home_join_first_group_button")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                                Text(
                                    text = "یا عضویت در گروه با کد دعوت",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Violet
                                )
                            }
                        }
                    }
                }
            } else {
                // Signature Lavender Hero Mood Card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(32.dp))
                            .background(
                                Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0.0f to LavenderHeroCenter,
                                        0.56f to LavenderHeroEdge,
                                        1.0f to LavenderHeroEdge
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 18.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            OwlMascotImage(
                                drawableRes = moodInfo.imageRes,
                                contentDescription = moodInfo.title,
                                radialFeather = true,
                                modifier = Modifier.size(168.dp)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = moodInfo.title,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            val heroDescription = buildAnnotatedString {
                                when {
                                    summary.mood == HomeMoodState.NO_EXPENSES -> {
                                        append("در $monthLabel هنوز خرجی ثبت نشده. با اولین خرج، حساب‌وکتاب ماه شروع می‌شه.")
                                    }
                                    summary.totalBudget == 0L -> {
                                        append("در $monthLabel تا الان ")
                                        withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = Ink)) {
                                            append("${formatToman(summary.totalSpent)} تومان")
                                        }
                                        append(" خرج ثبت کردی. برای کنترل دقیق‌تر، سقف بودجه رو در پروفایل تنظیم کن.")
                                    }
                                    summary.remaining >= 0L -> {
                                        append("در $monthLabel تا الان ")
                                        withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = Ink)) {
                                            append("${toPersianDigits(summary.percentUsed)}٪")
                                        }
                                        append(" از بودجه ")
                                        withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = Ink)) {
                                            append("${formatToman(summary.totalBudget)} تومانی")
                                        }
                                        append(" رو خرج کردی.")
                                    }
                                    else -> {
                                        append("در $monthLabel به اندازه ")
                                        withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = BadRed)) {
                                            append("${formatToman(abs(summary.remaining))} تومان")
                                        }
                                        append(" از سقف بودجه ماهانه عبور کردی؛ وقت ترمز گرفتنه!")
                                    }
                                }
                            }

                            Text(
                                text = heroDescription,
                                fontSize = 13.sp,
                                lineHeight = 21.sp,
                                color = InkBody,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // 2-Column White Metric Boxes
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
                                        Text(
                                            text = when {
                                                summary.totalBudget == 0L -> "سقف بودجه ماه"
                                                summary.remaining >= 0L -> "باقی‌مانده بودجه"
                                                else -> "اضافه خرج ماه"
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = InkSoft
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (summary.totalBudget == 0L) {
                                                "تعیین‌نشده"
                                            } else {
                                                formatToman(abs(summary.remaining))
                                            },
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = when {
                                                summary.totalBudget == 0L -> InkSoft
                                                summary.remaining < 0L -> BadRed
                                                summary.mood == HomeMoodState.WARNING -> WarnAmber
                                                else -> GoodGreen
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = if (summary.totalBudget == 0L) "از پروفایل تنظیم کن" else "تومان",
                                            fontSize = 12.sp,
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
                                        Text(
                                            text = "کل خرج $monthLabel",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = InkSoft,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = formatToman(summary.totalSpent),
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = BadRed,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(text = "تومان", fontSize = 12.sp, color = InkSoft)
                                    }
                                }
                            }

                            if (summary.totalBudget > 0L) {
                                Spacer(modifier = Modifier.height(12.dp))
                                ProgressBarRounded(
                                    percent = summary.percentUsed,
                                    barColor = when {
                                        summary.percentUsed > 100 -> BadRed
                                        summary.percentUsed >= 85 -> WarnBar
                                        else -> Violet
                                    },
                                    trackColor = SurfaceWhite.copy(alpha = 0.75f),
                                    heightDp = 8
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Primary CTA + Monthly Receipt Trigger
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onAddExpense(null) },
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Violet),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("home_add_expense_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (summary.expenseCount == 0) "ثبت اولین خرج" else "ثبت خرج جدید",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = SurfaceWhite.copy(alpha = 0.92f),
                                    modifier = Modifier
                                        .heightIn(min = 52.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable(onClick = onOpenMonthlyReceipt)
                                        .testTag("home_monthly_receipt_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.Description,
                                            contentDescription = null,
                                            tint = Violet,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "تحلیل ماهانه",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Ink
                                        )
                                    }
                                }
                            }

                            // Quick copy recurring expenses from previous month
                            if (summary.expenseCount == 0 && prevMonthRecurringCount > 0) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = SurfaceWhite.copy(alpha = 0.88f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable(onClick = onCopyPrevRecurring)
                                        .testTag("home_copy_recurring_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.ContentCopy,
                                            contentDescription = null,
                                            tint = VioletDark,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "کپی ${toPersianDigits(prevMonthRecurringCount)} هزینه ثابت از ماه قبل به $monthLabel",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = VioletDark
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Smart Monthly Splurge & Wrap-Up Insight Teaser Card
                if (monthlyReport != null && summary.expenseCount > 0) {
                    item {
                        val isAlert = monthlyReport.verdict == SplurgeVerdict.HEAVY_SPLURGE ||
                            monthlyReport.verdict == SplurgeVerdict.MODERATE_SPLURGE
                        val badgeBg = when (monthlyReport.verdict) {
                            SplurgeVerdict.HEAVY_SPLURGE -> BadSoft
                            SplurgeVerdict.MODERATE_SPLURGE -> WarnSoft
                            SplurgeVerdict.SUPER_SAVER -> GoodSoft
                            else -> VioletTint
                        }
                        val badgeFg = when (monthlyReport.verdict) {
                            SplurgeVerdict.HEAVY_SPLURGE -> BadRed
                            SplurgeVerdict.MODERATE_SPLURGE -> WarnAmber
                            SplurgeVerdict.SUPER_SAVER -> GoodGreen
                            else -> Violet
                        }
                        val showEndOfMonthTag = isNearEndOfJalaliMonth()

                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = SurfaceWhite,
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .clickable(onClick = onOpenMonthlyReceipt)
                                .testTag("home_splurge_insight_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(shape = CircleShape, color = badgeBg) {
                                            Text(
                                                text = monthlyReport.verdict.badgeLabel,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = badgeFg,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        if (showEndOfMonthTag) {
                                            Surface(shape = CircleShape, color = VioletTint) {
                                                Text(
                                                    text = "گزارش پایان ماه",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Violet,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = "شاخص ولخرجی: ${toPersianDigits(monthlyReport.splurgeScore)}٪",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isAlert) badgeFg else InkSoft
                                    )
                                }

                                Text(
                                    text = monthlyReport.headline,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Ink
                                )

                                Text(
                                    text = when {
                                        monthlyReport.foodAndSnackSharePercent >= 28 && monthlyReport.foodAndSnackTotal > 0L ->
                                            "این ماه ${formatToman(monthlyReport.foodAndSnackTotal)} تومان (${toPersianDigits(monthlyReport.foodAndSnackSharePercent)}٪ کل خرج‌ها) روی خوراکی و غذا خرج کردی."
                                        monthlyReport.splurgeAmount > 0L ->
                                            "برآورد ولخرجی و اضافه خرج ماه: ${formatToman(monthlyReport.splurgeAmount)} تومان. برای دیدن تحلیل کامل لمس کن."
                                        else ->
                                            monthlyReport.nextMonthTip
                                    },
                                    fontSize = 12.sp,
                                    color = InkBody,
                                    lineHeight = 19.sp
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "مشاهده گزارش و تحلیل کامل",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Violet
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Icon(
                                        Icons.Filled.ChevronLeft,
                                        contentDescription = null,
                                        tint = Violet,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // White Ledger Card 1: Top spending categories
                if (topCategories.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = SurfaceWhite,
                            shadowElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "بیشترین خرج‌های این ماه",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Ink
                                    )
                                    Text(
                                        text = "میانگین روزانه ${formatToman(summary.dailyAverage)} ت",
                                        fontSize = 11.sp,
                                        color = InkSoft
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "با زدن دکمه بنفش، سریع توی همون دسته خرج جدید ثبت کن یا جزئیاتش رو ببین.",
                                    fontSize = 12.sp,
                                    color = InkSoft,
                                    lineHeight = 19.sp
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                topCategories.forEachIndexed { idx, item ->
                                    if (idx > 0) {
                                        HorizontalDivider(color = DividerSoft, thickness = 1.dp)
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 68.dp)
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onOpenCategory(item.category.id) }
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(item.category.tone.bgColor),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(item.category.emoji, fontSize = 22.sp)
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.category.name,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Ink,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = buildString {
                                                        if (item.budget > 0L) {
                                                            append("${toPersianDigits(item.percentUsed)}٪ از بودجه · ")
                                                        }
                                                        append("${toPersianDigits(item.count)} خرج")
                                                    },
                                                    fontSize = 11.sp,
                                                    color = InkSoft,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = formatToman(item.spent),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (item.status == CategoryBudgetStatus.OVER) BadRed else Ink
                                            )
                                            Text("تومان", fontSize = 10.sp, color = InkSoft)
                                        }

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(Violet)
                                                .clickable { onAddExpense(item.category.id) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Filled.Add,
                                                contentDescription = "ثبت خرج در ${item.category.name}",
                                                tint = SurfaceWhite,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // White Ledger Card 2: Recent expenses
                item {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = SurfaceWhite,
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "خرج‌های اخیر $monthLabel",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Ink
                                )
                                Text(
                                    text = "همه فعالیت‌ها",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Violet,
                                    textDecoration = TextDecoration.Underline,
                                    modifier = Modifier
                                        .clickable(onClick = onOpenAllActivities)
                                        .padding(vertical = 6.dp, horizontal = 4.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            if (recentExpenses.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        Icons.Filled.ReceiptLong,
                                        contentDescription = null,
                                        tint = InkFaint,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "هنوز هزینه‌ای برای $monthLabel ثبت نشده است.",
                                        fontSize = 13.sp,
                                        color = InkSoft
                                    )
                                }
                            } else {
                                recentExpenses.take(6).forEachIndexed { idx, exp ->
                                    if (idx > 0) {
                                        HorizontalDivider(color = DividerSoft, thickness = 1.dp)
                                    }
                                    val cat = categoryMap[exp.categoryId]
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 68.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onOpenExpense(exp.id) }
                                            .padding(vertical = 10.dp, horizontal = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(cat?.tone?.bgColor ?: Color(0xFFECE4FF)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(cat?.emoji ?: "🧾", fontSize = 20.sp)
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = exp.title,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "${cat?.name ?: "سایر"} · ${exp.paymentMethod.label} · ${formatRelativePersianDate(exp.createdAt)}",
                                                fontSize = 11.sp,
                                                color = InkSoft,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = formatToman(exp.amount),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Ink
                                            )
                                            Text("تومان", fontSize = 10.sp, color = InkSoft)
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            Icons.Filled.ChevronLeft,
                                            contentDescription = null,
                                            tint = InkFaint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
