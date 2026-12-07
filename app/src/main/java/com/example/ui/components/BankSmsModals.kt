package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.Category
import com.example.model.ExpenseType
import com.example.model.PaymentMethod
import com.example.model.SharedGroup
import com.example.sms.PendingBankTransaction
import com.example.sms.SmsTransactionType
import com.example.ui.theme.BadRed
import com.example.ui.theme.BadSoft
import com.example.ui.theme.BgPage
import com.example.ui.theme.GoodGreen
import com.example.ui.theme.GoodSoft
import com.example.ui.theme.Ink
import com.example.ui.theme.InkBody
import com.example.ui.theme.InkFaint
import com.example.ui.theme.InkSoft
import com.example.ui.theme.LineColor
import com.example.ui.theme.SegmentedBg
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Violet
import com.example.ui.theme.VioletTint
import com.example.util.formatToman
import com.example.util.parseAmountInput
import com.example.util.toPersianDigits

private val WITHDRAWAL_REASON_CHIPS = listOf(
    "خرید روزمره",
    "رستوران و کافه",
    "حمل‌ونقل",
    "قبض و اینترنت",
    "خرید آنلاین",
    "انتقال وجه"
)

private val DEPOSIT_REASON_CHIPS = listOf(
    "حقوق و دستمزد",
    "بازگشت پول",
    "واریز مشتری",
    "سود بانکی",
    "هدیه و کمک"
)

@Composable
fun ClassifyBankSmsDialog(
    transaction: PendingBankTransaction,
    categories: List<Category>,
    groups: List<SharedGroup>,
    onDismiss: () -> Unit,
    onCreateGroup: () -> Unit,
    onIgnoreTransaction: (String) -> Unit,
    onSaveWithdrawal: (
        transactionId: String,
        categoryId: String,
        groupId: String,
        bankName: String,
        reason: String,
        amount: Long,
        paymentMethod: PaymentMethod,
        expenseType: ExpenseType,
        note: String?,
        onDone: (error: String?) -> Unit
    ) -> Unit,
    onSaveDeposit: (
        transactionId: String,
        bankName: String,
        reason: String,
        amount: Long,
        addToMonthlyBudget: Boolean,
        targetGroupId: String?,
        note: String?,
        onDone: (error: String?) -> Unit
    ) -> Unit
) {
    var txType by remember(transaction.id) { mutableStateOf(transaction.transactionType) }
    var treatRawAsRial by remember(transaction.id) { mutableStateOf(transaction.wasConvertedFromRial) }
    var amountText by remember(transaction.id) {
        mutableStateOf(toPersianDigits(transaction.amountToman))
    }
    var reason by remember(transaction.id) { mutableStateOf("") }
    var selectedCategoryId by remember(transaction.id, categories) {
        mutableStateOf(categories.firstOrNull()?.id)
    }
    var selectedWithdrawalGroupId by remember(transaction.id, groups) {
        mutableStateOf(groups.firstOrNull()?.id)
    }
    var expenseType by remember(transaction.id) { mutableStateOf(ExpenseType.REGULAR) }
    var addToMonthlyBudget by remember(transaction.id) { mutableStateOf(false) }
    var selectedGroupId by remember(transaction.id) { mutableStateOf<String?>(null) }
    var note by remember(transaction.id) { mutableStateOf("") }
    var showRawSms by remember(transaction.id) { mutableStateOf(false) }
    var isSaving by remember(transaction.id) { mutableStateOf(false) }
    var errorMsg by remember(transaction.id) { mutableStateOf<String?>(null) }

    val parsedAmount = parseAmountInput(amountText)
    val isWithdrawal = txType == SmsTransactionType.WITHDRAWAL
    val reasonChips = if (isWithdrawal) WITHDRAWAL_REASON_CHIPS else DEPOSIT_REASON_CHIPS

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = SurfaceWhite,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isWithdrawal) BadSoft else GoodSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalance,
                                contentDescription = null,
                                tint = if (isWithdrawal) BadRed else GoodGreen,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = transaction.bankName,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink
                            )
                            Text(
                                text = buildString {
                                    append("تراکنش شناسایی‌شده از پیامک")
                                    transaction.cardOrAccountHint?.let { append(" · $it") }
                                },
                                fontSize = 12.sp,
                                color = InkSoft
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(BgPage)
                            .testTag("sms_classify_close")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "بستن", tint = Ink)
                    }
                }

                // Segmented Type Toggle (Withdrawal vs Deposit)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SegmentedBg)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SmsTypeTab(
                        label = "برداشت (هزینه)",
                        icon = Icons.Filled.ArrowUpward,
                        selected = isWithdrawal,
                        accent = BadRed,
                        onClick = { txType = SmsTransactionType.WITHDRAWAL; errorMsg = null },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sms_type_withdrawal")
                    )
                    SmsTypeTab(
                        label = "واریز (درآمد)",
                        icon = Icons.Filled.ArrowDownward,
                        selected = !isWithdrawal,
                        accent = GoodGreen,
                        onClick = { txType = SmsTransactionType.DEPOSIT; errorMsg = null },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sms_type_deposit")
                    )
                }

                // Amount + Rial/Toman toggle
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("مبلغ تراکنش (تومان)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Surface(
                            shape = CircleShape,
                            color = VioletTint,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    treatRawAsRial = !treatRawAsRial
                                    val recalculated = if (treatRawAsRial) {
                                        (transaction.rawAmount / 10L).coerceAtLeast(1L)
                                    } else {
                                        transaction.rawAmount
                                    }
                                    amountText = toPersianDigits(recalculated)
                                }
                                .testTag("sms_toggle_rial_toman")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = Violet, modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (treatRawAsRial) "تبدیل‌شده از ریال" else "عدد خام پیامک",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Violet
                                )
                            }
                        }
                    }

                    JoghdAmountField(
                        value = amountText,
                        onValueChange = { amountText = it; errorMsg = null },
                        placeholder = "مبلغ به تومان",
                        isError = parsedAmount == null || parsedAmount <= 0L,
                        wordsColor = if (isWithdrawal) BadRed else GoodGreen,
                        modifier = Modifier.testTag("sms_amount_input")
                    )
                }

                // Reason input + quick chips
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isWithdrawal) "علت این برداشت چی بوده؟" else "علت این واریز چی بوده؟",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink
                    )
                    JoghdTextField(
                        value = reason,
                        onValueChange = { if (it.length <= 80) reason = it; errorMsg = null },
                        placeholder = if (isWithdrawal) "مثلاً خرید میوه، بنزین، کافه..." else "مثلاً حقوق ماهانه، تسویه قرض...",
                        modifier = Modifier.testTag("sms_reason_input")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        reasonChips.forEach { chip ->
                            val active = reason == chip
                            Surface(
                                shape = CircleShape,
                                color = if (active) VioletTint else BgPage,
                                border = BorderStroke(1.dp, if (active) Violet else LineColor),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { reason = chip; errorMsg = null }
                            ) {
                                Text(
                                    text = chip,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Violet else InkSoft,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                if (isWithdrawal) {
                    // Category picker for withdrawal
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("دسته‌بندی هزینه", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                        if (categories.isEmpty()) {
                            Text(
                                text = "هنوز دسته‌ای نساختی؛ ابتدا از صفحه اصلی یک دسته بساز.",
                                fontSize = 12.sp,
                                color = BadRed
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                categories.forEach { cat ->
                                    val active = selectedCategoryId == cat.id
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (active) VioletTint else BgPage,
                                        border = BorderStroke(1.dp, if (active) Violet else LineColor),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { selectedCategoryId = cat.id; errorMsg = null }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(cat.emoji, fontSize = 15.sp)
                                            Text(
                                                text = cat.name,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (active) Violet else Ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Mandatory Group picker for withdrawal receipt
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("جز مخارج کدام گروه است؟", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                            Surface(shape = CircleShape, color = VioletTint) {
                                Text(
                                    text = "اجباری",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Violet,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (groups.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = BadSoft,
                                border = BorderStroke(1.dp, BadRed.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "هنوز گروهی نساختی؛ ساخت گروه برای ثبت مخارج اجباری است.",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BadRed
                                    )
                                    Button(
                                        onClick = onCreateGroup,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Violet),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 42.dp)
                                            .testTag("sms_create_required_group_button")
                                    ) {
                                        Text("ساخت گروه جدید", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                groups.forEach { grp ->
                                    val active = selectedWithdrawalGroupId == grp.id
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (active) VioletTint else BgPage,
                                        border = BorderStroke(1.dp, if (active) Violet else LineColor),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { selectedWithdrawalGroupId = grp.id; errorMsg = null }
                                            .testTag("sms_withdrawal_group_${grp.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(grp.emoji, fontSize = 15.sp)
                                            Text(
                                                text = grp.name,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (active) Violet else Ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            val activeWithdrawalGroup = groups.firstOrNull { it.id == selectedWithdrawalGroupId }
                            if (activeWithdrawalGroup != null) {
                                Text(
                                    text = "این برداشت در «هزینه‌های مشترک» گروه «${activeWithdrawalGroup.name}» نیز ثبت و محاسبه می‌شود.",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Violet
                                )
                            }
                        }
                    }

                    // Expense type pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            ExpenseType.REGULAR to "هزینه عادی",
                            ExpenseType.RECURRING to "هزینه ثابت ماهانه"
                        ).forEach { (type, label) ->
                            val active = expenseType == type
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) VioletTint else BgPage,
                                border = BorderStroke(1.dp, if (active) Violet else LineColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { expenseType = type }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Violet else InkSoft
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Deposit destination options
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = BgPage,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (selectedGroupId == null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "افزودن به سقف بودجه این ماه",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Ink
                                        )
                                        Text(
                                            text = "علاوه بر ثبت در فعالیت‌ها، به بودجه ماهانه اضافه شود",
                                            fontSize = 11.sp,
                                            color = InkSoft
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Switch(
                                        checked = addToMonthlyBudget,
                                        onCheckedChange = { addToMonthlyBudget = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = SurfaceWhite,
                                            checkedTrackColor = GoodGreen,
                                            uncheckedThumbColor = SurfaceWhite,
                                            uncheckedTrackColor = InkFaint
                                        )
                                    )
                                }
                            }

                            val selectedDepositGroup = groups.firstOrNull { it.id == selectedGroupId }
                            Text(
                                text = "مقصد ثبت این واریز (شخصی یا درآمد گروه):",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Ink
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selectedGroupId == null) VioletTint else SurfaceWhite,
                                    border = BorderStroke(1.dp, if (selectedGroupId == null) Violet else LineColor),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedGroupId = null }
                                        .testTag("sms_deposit_personal_option")
                                ) {
                                    Text(
                                        text = "حساب شخصی",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedGroupId == null) Violet else InkSoft,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                                groups.forEach { grp ->
                                    val active = selectedGroupId == grp.id
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (active) GoodSoft else SurfaceWhite,
                                        border = BorderStroke(1.dp, if (active) GoodGreen else LineColor),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { selectedGroupId = grp.id }
                                            .testTag("sms_deposit_group_${grp.id}")
                                    ) {
                                        Text(
                                            text = "${grp.emoji} ${grp.name}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) GoodGreen else Ink,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                            if (selectedDepositGroup != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = GoodSoft,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "این واریز جز «درآمدهای مشترک» گروه «${selectedDepositGroup.name}» ثبت و در موجودی گروه محاسبه می‌شود.",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoodGreen,
                                        lineHeight = 17.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            } else if (groups.isEmpty()) {
                                Button(
                                    onClick = onCreateGroup,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = VioletTint, contentColor = Violet),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 40.dp)
                                ) {
                                    Text("ساخت گروه برای ثبت درآمد مشترک", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Optional Note
                JoghdTextField(
                    value = note,
                    onValueChange = { if (it.length <= 160) note = it },
                    placeholder = "توضیح اضافه (اختیاری)",
                    modifier = Modifier.testTag("sms_note_input")
                )

                // Expandable Raw SMS text
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BgPage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showRawSms = !showRawSms }
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Sms, contentDescription = null, tint = InkSoft, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (showRawSms) "بستن متن پیامک بانکی" else "مشاهده متن اصلی پیامک",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = InkSoft
                                )
                            }
                            Text(
                                text = transaction.sender.ifBlank { transaction.bankName },
                                fontSize = 11.sp,
                                color = InkSoft
                            )
                        }
                        if (showRawSms) {
                            Text(
                                text = transaction.rawMessage,
                                fontSize = 12.sp,
                                color = InkBody,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }

                if (errorMsg != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = BadSoft,
                        border = BorderStroke(1.dp, BadRed.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg!!,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadRed,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                // Save Button
                Button(
                    enabled = !isSaving,
                    onClick = {
                        if (isSaving) return@Button
                        val cleanReason = reason.trim()
                        if (cleanReason.isEmpty()) {
                            errorMsg = "لطفاً علت تراکنش را بنویس یا یکی از گزینه‌های آماده بالا را انتخاب کن."
                            return@Button
                        }
                        val validAmount = parsedAmount
                        if (validAmount == null || validAmount <= 0L) {
                            errorMsg = "مبلغ تراکنش باید بیشتر از صفر باشد."
                            return@Button
                        }
                        if (isWithdrawal) {
                            val catId = selectedCategoryId ?: categories.firstOrNull()?.id
                            if (catId.isNullOrBlank()) {
                                errorMsg = "ابتدا از صفحه اصلی یک دسته‌بندی هزینه بساز و سپس ثبت کن."
                                return@Button
                            }
                            val grpId = selectedWithdrawalGroupId ?: groups.firstOrNull()?.id
                            if (grpId.isNullOrBlank()) {
                                errorMsg = "ابتدا یک گروه بساز و مشخص کن این خرج برای کدام گروه است."
                                return@Button
                            }
                            errorMsg = null
                            isSaving = true
                            onSaveWithdrawal(
                                transaction.id,
                                catId,
                                grpId,
                                transaction.bankName,
                                cleanReason,
                                validAmount,
                                PaymentMethod.CARD,
                                expenseType,
                                note.trim().ifEmpty { null }
                            ) { err ->
                                isSaving = false
                                if (err != null) {
                                    errorMsg = err
                                }
                            }
                        } else {
                            errorMsg = null
                            isSaving = true
                            onSaveDeposit(
                                transaction.id,
                                transaction.bankName,
                                cleanReason,
                                validAmount,
                                addToMonthlyBudget,
                                selectedGroupId,
                                note.trim().ifEmpty { null }
                            ) { err ->
                                isSaving = false
                                if (err != null) {
                                    errorMsg = err
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isWithdrawal) Violet else GoodGreen
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("sms_classify_save_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = SurfaceWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "در حال ثبت…",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    } else {
                        Text(
                            text = if (isWithdrawal) "ثبت برداشت در مخارج" else "ثبت واریز در جغد",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                OutlinedButton(
                    enabled = !isSaving,
                    onClick = { onIgnoreTransaction(transaction.id) },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, LineColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .testTag("sms_classify_ignore_button")
                ) {
                    Text("نادیده گرفتن این پیامک", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = InkSoft)
                }
            }
        }
    }
}

@Composable
private fun SmsTypeTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(if (selected) SurfaceWhite else SegmentedBg)
            .then(
                if (selected) Modifier.border(1.dp, LineColor, RoundedCornerShape(13.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else InkSoft,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (selected) Ink else InkSoft,
            maxLines = 1
        )
    }
}

