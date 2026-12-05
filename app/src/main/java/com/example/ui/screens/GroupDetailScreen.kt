package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.CategoryTone
import com.example.model.GroupMemberStats
import com.example.model.GroupMonthLedger
import com.example.model.PaymentMethod
import com.example.model.SharedExpense
import com.example.model.SharedGroup
import com.example.model.SharedIncome
import com.example.ui.components.GroupBudgetCapDialog
import com.example.ui.components.GroupFormDialog
import com.example.ui.components.GroupMonthlyReportDialog
import com.example.ui.components.OwlAvatar
import com.example.ui.components.OwlAvatarSize
import com.example.ui.components.ProgressBarRounded
import com.example.ui.components.SegmentedTabs
import com.example.ui.components.SharedExpenseFormDialog
import com.example.ui.components.SharedIncomeFormDialog
import com.example.ui.components.TransferGroupOwnerDialog
import com.example.ui.theme.BadBorder
import com.example.ui.theme.BadRed
import com.example.ui.theme.BadSoft
import com.example.ui.theme.BgPage
import com.example.ui.theme.GoodGreen
import com.example.ui.theme.GoodSoft
import com.example.ui.theme.Ink
import com.example.ui.theme.InkSoft
import com.example.ui.theme.LavenderHeroCenter
import com.example.ui.theme.LavenderHeroEdge
import com.example.ui.theme.LineColor
import com.example.ui.theme.SegmentedAuthBg
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Violet
import com.example.ui.theme.VioletTint
import com.example.ui.theme.WarnAmber
import com.example.ui.theme.WarnBar
import com.example.ui.theme.WarnSoft
import com.example.util.formatToman
import com.example.util.getMonthLabel
import com.example.util.toPersianDigits

private enum class GroupDetailTab {
    EXPENSES,
    INCOMES,
    MEMBERS
}

@Composable
fun GroupDetailScreen(
    group: SharedGroup,
    ledger: GroupMonthLedger,
    activeMonth: String,
    currentUserId: String,
    onBack: () -> Unit,
    onChangeMonth: (Int) -> Unit,
    onUpdateGroup: (name: String, emoji: String, tone: CategoryTone, description: String?, monthlyBudget: Long) -> Unit,
    onUpdateMonthlyBudget: (Long) -> Unit,
    onTransferOwnership: (newOwnerUid: String) -> Unit,
    onLeaveGroup: () -> Unit,
    onDeleteGroup: () -> Unit,
    onSaveIncome: (existingId: String?, title: String, amount: Long, dayOfMonth: Int, note: String?) -> Unit,
    onDeleteIncome: (String) -> Unit,
    onSaveExpense: (
        existingId: String?,
        title: String,
        amount: Long,
        categoryEmoji: String,
        categoryLabel: String,
        paymentMethod: PaymentMethod,
        dayOfMonth: Int,
        note: String?
    ) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onToast: (String, Boolean) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isOwner = group.ownerId == currentUserId

    var selectedTab by remember { mutableStateOf(GroupDetailTab.EXPENSES) }
    var showEditGroup by remember { mutableStateOf(false) }
    var showBudgetCapModal by remember { mutableStateOf(false) }
    var showMonthlyReport by remember { mutableStateOf(false) }
    var transferTargetMember by remember { mutableStateOf<GroupMemberStats?>(null) }
    var showIncomeModal by remember { mutableStateOf(false) }
    var editingIncome by remember { mutableStateOf<SharedIncome?>(null) }
    var showExpenseModal by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<SharedExpense?>(null) }
    var showConfirmDanger by remember { mutableStateOf(false) }

    val memberStats = remember(group, ledger) {
        group.memberUids.map { uid ->
            val incomeSum = ledger.incomes.filter { it.addedByUid == uid }.sumOf { it.amount }
            val expenseSum = ledger.expenses.filter { it.paidByUid == uid }.sumOf { it.amount }
            GroupMemberStats(
                uid = uid,
                name = group.memberNames[uid] ?: "عضو گروه",
                avatarId = group.memberAvatars[uid] ?: 1,
                owner = uid == group.ownerId,
                incomeContributed = incomeSum,
                expensePaid = expenseSum
            )
        }
    }

    val shareGroupCode: () -> Unit = {
        val shareText = buildString {
            append("سلام! به گروه مشترک «${group.name}» در اپلیکیشن جغد دعوت شدی 🦉\n")
            append("در بخش «گروه‌ها» گزینه «عضویت با کد» رو بزن و این کد رو وارد کن:\n\n")
            append("کد عضویت: ${group.inviteCode}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "ارسال کد عضویت گروه"))
    }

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
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(SurfaceWhite)
                                .testTag("group_detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "بازگشت",
                                tint = Ink
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(group.tone.bgColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(group.emoji, fontSize = 21.sp)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = group.name,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${toPersianDigits(group.memberCount)} عضو فعال",
                                fontSize = 12.sp,
                                color = InkSoft
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = { showMonthlyReport = true },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(SurfaceWhite)
                                .testTag("group_detail_report_button")
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = "گزارش ماهانه و PDF", tint = Violet)
                        }

                        if (isOwner) {
                            IconButton(
                                onClick = { showEditGroup = true },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(SurfaceWhite)
                                    .testTag("group_detail_edit_button")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "ویرایش گروه", tint = Ink)
                            }
                        }
                    }
                }
            }

            // Month Switcher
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
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onChangeMonth(-1) }) {
                            Icon(Icons.Filled.ChevronRight, contentDescription = "ماه قبل", tint = Ink)
                        }
                        Text(
                            text = getMonthLabel(activeMonth),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink
                        )
                        IconButton(onClick = { onChangeMonth(1) }) {
                            Icon(Icons.Filled.ChevronLeft, contentDescription = "ماه بعد", tint = Ink)
                        }
                    }
                }
            }

            // Shared Income & Shared Expense Hero Card
            item {
                val balance = ledger.remainingBalance
                val percent = ledger.percentSpent
                val barColor = when {
                    ledger.totalIncome > 0L && balance < 0L -> BadRed
                    percent >= 80 -> WarnBar
                    else -> GoodGreen
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(LavenderHeroCenter, LavenderHeroEdge)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column {
                            Text(
                                text = "درآمد مشترک ${getMonthLabel(activeMonth)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkSoft
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${formatToman(ledger.totalIncome)} تومان",
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Black,
                                color = Ink,
                                modifier = Modifier.testTag("group_total_income_text")
                            )
                        }

                        // Stats Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(SurfaceWhite.copy(alpha = 0.88f))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("جمع مخارج مشترک", fontSize = 11.sp, color = InkSoft)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${formatToman(ledger.totalExpense)} تومان",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Ink
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = if (balance >= 0L) "مانده مشترک" else "کسری بودجه",
                                    fontSize = 11.sp,
                                    color = InkSoft
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${formatToman(balance)} تومان",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (balance >= 0L) GoodGreen else BadRed
                                )
                            }
                        }

                        if (ledger.totalIncome > 0L || ledger.totalExpense > 0L) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "مصرف از درآمد مشترک",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = InkSoft
                                    )
                                    Text(
                                        text = "${toPersianDigits(percent)}٪",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = barColor
                                    )
                                }
                                ProgressBarRounded(
                                    percent = percent,
                                    barColor = barColor,
                                    trackColor = SurfaceWhite.copy(alpha = 0.6f),
                                    heightDp = 9
                                )
                            }
                        }

                        // Monthly Shared Spending Cap section
                        val monthlyCap = group.monthlyBudget
                        if (monthlyCap > 0L) {
                            val capPercent = ((ledger.totalExpense.toDouble() / monthlyCap.toDouble()) * 100.0).toInt()
                            val capRemain = monthlyCap - ledger.totalExpense
                            val capColor = when {
                                ledger.totalExpense > monthlyCap -> BadRed
                                capPercent >= 80 -> WarnBar
                                else -> GoodGreen
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(SurfaceWhite.copy(alpha = 0.88f))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "سقف مخارج ماهانه مشترک",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = InkSoft
                                        )
                                        Text(
                                            text = "${formatToman(monthlyCap)} تومان",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Ink,
                                            modifier = Modifier.testTag("group_monthly_cap_text")
                                        )
                                    }
                                    if (isOwner) {
                                        Surface(
                                            shape = CircleShape,
                                            color = VioletTint,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { showBudgetCapModal = true }
                                                .testTag("group_edit_budget_cap_button")
                                        ) {
                                            Text(
                                                text = "ویرایش سقف",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Violet,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (capRemain >= 0L) {
                                            "باقی‌مانده تا سقف: ${formatToman(capRemain)} ت"
                                        } else {
                                            "عبور از سقف: ${formatToman(-capRemain)} ت"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (capRemain < 0L) BadRed else if (capPercent >= 80) WarnAmber else GoodGreen
                                    )
                                    Text(
                                        text = "${toPersianDigits(capPercent)}٪",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = capColor
                                    )
                                }
                                ProgressBarRounded(
                                    percent = capPercent,
                                    barColor = capColor,
                                    trackColor = BgPage,
                                    heightDp = 8
                                )
                            }
                        } else if (isOwner) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SurfaceWhite.copy(alpha = 0.8f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { showBudgetCapModal = true }
                                    .testTag("group_set_budget_cap_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "تعیین سقف مخارج ماهانه مشترک",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Violet
                                    )
                                    Text(
                                        text = "+ تنظیم",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Violet
                                    )
                                }
                            }
                        }

                        // Quick Action Buttons: Add Shared Income & Add Shared Expense
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    editingIncome = null
                                    showIncomeModal = true
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = GoodGreen),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("group_add_income_button")
                            ) {
                                Icon(Icons.Filled.TrendingUp, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("ثبت درآمد", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            }

                            Button(
                                onClick = {
                                    editingExpense = null
                                    showExpenseModal = true
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Violet),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("group_add_expense_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("ثبت هزینه", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        // Monthly Report & PDF Export Button
                        Button(
                            onClick = { showMonthlyReport = true },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SurfaceWhite,
                                contentColor = Violet
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("group_open_monthly_report_button")
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = Violet, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "گزارش ماهانه گروه و خروجی PDF",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Violet
                            )
                        }
                    }
                }
            }

            // Group Code Card (Code-Only Join)
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = SurfaceWhite,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "کد عضویت در گروه",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Ink
                                )
                                Text(
                                    text = "این کد را به بقیه بده تا از بخش «عضویت با کد» وارد گروه شوند",
                                    fontSize = 11.sp,
                                    color = InkSoft
                                )
                            }
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(VioletTint)
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = group.inviteCode,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 5.sp,
                                    color = Violet,
                                    modifier = Modifier.testTag("group_invite_code_text")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    clipboard.setText(AnnotatedString(group.inviteCode))
                                    onToast("کد عضویت گروه (${group.inviteCode}) کپی شد.", false)
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Violet),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("group_copy_invite_button")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("کپی کد گروه", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            }

                            OutlinedButton(
                                onClick = shareGroupCode,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, LineColor),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("group_share_invite_button")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, tint = Ink, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("ارسال", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                            }
                        }
                    }
                }
            }

            // Segmented Tabs
            item {
                SegmentedTabs(
                    options = listOf(
                        GroupDetailTab.EXPENSES to "مخارج (${toPersianDigits(ledger.expenses.size)})",
                        GroupDetailTab.INCOMES to "درآمدها (${toPersianDigits(ledger.incomes.size)})",
                        GroupDetailTab.MEMBERS to "اعضا (${toPersianDigits(group.memberCount)})"
                    ),
                    selected = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }

            when (selectedTab) {
                GroupDetailTab.EXPENSES -> {
                    if (ledger.expenses.isEmpty()) {
                        item {
                            EmptyGroupTabCard(
                                title = "هنوز هزینه مشترکی ثبت نشده",
                                subtitle = "با دکمه «ثبت هزینه» اولین خرج مشترک این ماه رو ثبت کن تا بقیه اعضا هم ببینن."
                            )
                        }
                    } else {
                        items(ledger.expenses, key = { it.id }) { exp ->
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = SurfaceWhite,
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        editingExpense = exp
                                        showExpenseModal = true
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(BgPage),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(exp.categoryEmoji, fontSize = 20.sp)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = exp.title,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "پرداخت: ${exp.paidByName} · روز ${toPersianDigits(exp.dayOfMonth)} · ${exp.paymentMethod.label}",
                                            fontSize = 11.sp,
                                            color = InkSoft,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "− ${formatToman(exp.amount)} ت",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = BadRed
                                    )
                                }
                            }
                        }
                    }
                }

                GroupDetailTab.INCOMES -> {
                    if (ledger.incomes.isEmpty()) {
                        item {
                            EmptyGroupTabCard(
                                title = "درآمد مشترکی برای این ماه ثبت نشده",
                                subtitle = "هر عضو می‌تونه حقوق یا سهم درآمد خودش رو با دکمه «ثبت درآمد» اضافه کنه تا جمع درآمد مشترک گروه مشخص بشه."
                            )
                        }
                    } else {
                        items(ledger.incomes, key = { it.id }) { inc ->
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = SurfaceWhite,
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        editingIncome = inc
                                        showIncomeModal = true
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(GoodSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.TrendingUp,
                                            contentDescription = null,
                                            tint = GoodGreen,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = inc.title,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "ثبت توسط ${inc.addedByName} · روز ${toPersianDigits(inc.dayOfMonth)}",
                                            fontSize = 11.sp,
                                            color = InkSoft
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "+ ${formatToman(inc.amount)} ت",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = GoodGreen
                                    )
                                }
                            }
                        }
                    }
                }

                GroupDetailTab.MEMBERS -> {
                    items(memberStats, key = { it.uid }) { member ->
                        val incomePercent = if (ledger.totalIncome > 0L) {
                            ((member.incomeContributed.toDouble() / ledger.totalIncome.toDouble()) * 100.0).toInt()
                        } else 0

                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = SurfaceWhite,
                            shadowElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OwlAvatar(avatarId = member.avatarId, size = OwlAvatarSize.MD)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = member.name,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Ink
                                            )
                                            if (member.uid == currentUserId) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("(شما)", fontSize = 11.sp, color = Violet, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Text(
                                            text = if (member.owner) "سازنده و مدیر گروه" else "عضو گروه",
                                            fontSize = 11.sp,
                                            color = InkSoft
                                        )
                                    }
                                    if (incomePercent > 0) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(GoodSoft)
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "سهم درآمد ${toPersianDigits(incomePercent)}٪",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = GoodGreen
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(BgPage)
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("درآمد ثبت‌شده", fontSize = 11.sp, color = InkSoft)
                                        Text(
                                            text = "${formatToman(member.incomeContributed)} ت",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = GoodGreen
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("مخارج پرداخت‌شده", fontSize = 11.sp, color = InkSoft)
                                        Text(
                                            text = "${formatToman(member.expensePaid)} ت",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Ink
                                        )
                                    }
                                }

                                if (isOwner && !member.owner) {
                                    OutlinedButton(
                                        onClick = { transferTargetMember = member },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, Violet.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("group_transfer_owner_${member.uid}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SwapHoriz,
                                            contentDescription = null,
                                            tint = Violet,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "انتقال مدیریت به ${member.name}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Violet
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showConfirmDanger = true },
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, BadBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("group_danger_action_button")
                            ) {
                                Icon(
                                    imageVector = if (isOwner) Icons.Filled.DeleteOutline else Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = null,
                                    tint = BadRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isOwner) "حذف کامل گروه مشترک" else "خروج از گروه مشترک",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BadRed
                                )
                            }
                            if (isOwner && group.memberCount > 1) {
                                Text(
                                    text = "برای خروج از گروه بدون حذف آن، ابتدا از دکمه «انتقال مدیریت» بالا مدیریت گروه را به یکی از اعضا واگذار کنید.",
                                    fontSize = 11.sp,
                                    color = InkSoft,
                                    lineHeight = 18.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditGroup) {
        GroupFormDialog(
            existing = group,
            onClose = { showEditGroup = false },
            onSave = { name, emoji, tone, desc, monthlyBudget ->
                onUpdateGroup(name, emoji, tone, desc, monthlyBudget)
                showEditGroup = false
            }
        )
    }

    if (showBudgetCapModal) {
        GroupBudgetCapDialog(
            currentCap = group.monthlyBudget,
            onClose = { showBudgetCapModal = false },
            onSave = { newCap ->
                onUpdateMonthlyBudget(newCap)
                showBudgetCapModal = false
            }
        )
    }

    if (showMonthlyReport) {
        GroupMonthlyReportDialog(
            group = group,
            ledger = ledger,
            activeMonth = activeMonth,
            memberStats = memberStats,
            onClose = { showMonthlyReport = false },
            onToast = onToast
        )
    }

    val targetForTransfer = transferTargetMember
    if (targetForTransfer != null) {
        TransferGroupOwnerDialog(
            groupName = group.name,
            targetMemberName = targetForTransfer.name,
            targetAvatarId = targetForTransfer.avatarId,
            onClose = { transferTargetMember = null },
            onConfirm = {
                val uid = targetForTransfer.uid
                transferTargetMember = null
                onTransferOwnership(uid)
            }
        )
    }

    if (showIncomeModal) {
        SharedIncomeFormDialog(
            existing = editingIncome,
            onClose = {
                showIncomeModal = false
                editingIncome = null
            },
            onSave = { title, amount, day, note ->
                onSaveIncome(editingIncome?.id, title, amount, day, note)
                showIncomeModal = false
                editingIncome = null
            },
            onDelete = editingIncome?.let { inc ->
                {
                    onDeleteIncome(inc.id)
                    showIncomeModal = false
                    editingIncome = null
                }
            }
        )
    }

    if (showExpenseModal) {
        SharedExpenseFormDialog(
            existing = editingExpense,
            onClose = {
                showExpenseModal = false
                editingExpense = null
            },
            onSave = { title, amount, catEmoji, catLabel, pay, day, note ->
                onSaveExpense(editingExpense?.id, title, amount, catEmoji, catLabel, pay, day, note)
                showExpenseModal = false
                editingExpense = null
            },
            onDelete = editingExpense?.let { exp ->
                {
                    onDeleteExpense(exp.id)
                    showExpenseModal = false
                    editingExpense = null
                }
            }
        )
    }

    if (showConfirmDanger) {
        Dialog(onDismissRequest = { showConfirmDanger = false }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = SurfaceWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isOwner) "گروه «${group.name}» حذف بشه؟" else "از گروه «${group.name}» خارج می‌شی؟",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isOwner) {
                            "با حذف گروه، کد عضویت غیرفعال می‌شود و گروه برای همه اعضا بسته خواهد شد."
                        } else {
                            "پس از خروج، دیگر به درآمد و مخارج این گروه دسترسی نداری مگر دوباره با کد عضویت وارد شوی."
                        },
                        fontSize = 13.sp,
                        lineHeight = 22.sp,
                        color = InkSoft,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = {
                            showConfirmDanger = false
                            if (isOwner) onDeleteGroup() else onLeaveGroup()
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BadRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = if (isOwner) "بله، گروه حذف شود" else "بله، خارج می‌شوم",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { showConfirmDanger = false },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SegmentedAuthBg, contentColor = Ink),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("انصراف", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyGroupTabCard(
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SurfaceWhite,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                fontSize = 13.sp,
                lineHeight = 21.sp,
                color = InkSoft,
                textAlign = TextAlign.Center
            )
        }
    }
}
