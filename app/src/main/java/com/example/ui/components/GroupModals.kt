package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.CATEGORY_EMOJI_CHOICES
import com.example.model.CategoryTone
import com.example.model.GROUP_EMOJI_CHOICES
import com.example.model.GroupInvitePreview
import com.example.model.PaymentMethod
import com.example.model.SharedExpense
import com.example.model.SharedGroup
import com.example.model.SharedIncome
import com.example.model.normalizeGroupCode
import com.example.ui.theme.BadBorder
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
import com.example.util.formatToman
import com.example.util.getCurrentJalaliDay
import com.example.util.parseAmountInput
import com.example.util.toEnglishDigits
import com.example.util.toPersianDigits
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupFormDialog(
    existing: SharedGroup? = null,
    onClose: () -> Unit,
    onSave: (name: String, emoji: String, tone: CategoryTone, description: String?, monthlyBudget: Long) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var emoji by remember { mutableStateOf(existing?.emoji ?: GROUP_EMOJI_CHOICES.first().emoji) }
    var tone by remember { mutableStateOf(existing?.tone ?: GROUP_EMOJI_CHOICES.first().tone) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var monthlyBudgetText by remember {
        mutableStateOf(
            if (existing != null && existing.monthlyBudget > 0L) toPersianDigits(existing.monthlyBudget) else ""
        )
    }

    val parsedMonthlyBudget = if (monthlyBudgetText.trim().isEmpty()) 0L else parseAmountInput(monthlyBudgetText)
    val budgetInvalid = parsedMonthlyBudget == null || parsedMonthlyBudget < 0L
    val canSave = name.trim().length >= 2 && !budgetInvalid

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = SurfaceWhite,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (existing == null) "ساخت گروه مشترک جدید" else "ویرایش گروه مشترک",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink
                    )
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

                Column {
                    Text("نام گروه", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(6.dp))
                    JoghdTextField(
                        value = name,
                        onValueChange = { if (it.length <= 50) name = it },
                        placeholder = "مثلاً خانه ما، سفر شمال، هم‌اتاقی‌ها",
                        modifier = Modifier.testTag("group_name_input")
                    )
                }

                Column {
                    Text("آیکون و رنگ گروه", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GROUP_EMOJI_CHOICES.forEach { choice ->
                            val selected = emoji == choice.emoji
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) VioletTint else choice.tone.bgColor)
                                    .then(
                                        if (selected) Modifier.border(2.dp, Violet, RoundedCornerShape(14.dp))
                                        else Modifier
                                    )
                                    .clickable {
                                        emoji = choice.emoji
                                        tone = choice.tone
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(choice.emoji, fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = choice.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = Ink
                                )
                            }
                        }
                    }
                }

                Column {
                    Text("سقف مخارج ماهانه مشترک (تومان - اختیاری)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(6.dp))
                    JoghdTextField(
                        value = monthlyBudgetText,
                        onValueChange = { monthlyBudgetText = it },
                        placeholder = "مثلاً ۲۰,۰۰۰,۰۰۰ (یا خالی برای بدون سقف)",
                        isLtr = true,
                        isError = budgetInvalid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.testTag("group_monthly_budget_input")
                    )
                    if (!budgetInvalid && (parsedMonthlyBudget ?: 0L) > 0L) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "سقف ماهانه: ${formatToman(parsedMonthlyBudget!!)} تومان",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Violet
                        )
                    } else if (budgetInvalid) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "مبلغ سقف مخارج را با عدد صحیح وارد کن.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadRed
                        )
                    }
                }

                Column {
                    Text("توضیحات کوتاه (اختیاری)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(6.dp))
                    JoghdTextField(
                        value = description,
                        onValueChange = { if (it.length <= 140) description = it },
                        placeholder = "مثلاً دخل‌وخرج مشترک ماهانه خونه",
                        modifier = Modifier.testTag("group_description_input")
                    )
                }

                Button(
                    onClick = {
                        if (!canSave) return@Button
                        onSave(
                            name.trim(),
                            emoji,
                            tone,
                            description.trim().ifEmpty { null },
                            parsedMonthlyBudget ?: 0L
                        )
                    },
                    enabled = canSave,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Violet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("group_save_button")
                ) {
                    Text(
                        text = if (existing == null) "ساخت گروه و دریافت کد عضویت" else "ذخیره تغییرات",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
fun JoinGroupDialog(
    initialInput: String,
    onInputChange: (String) -> Unit,
    onPreviewInvite: suspend (String) -> Result<GroupInvitePreview?>,
    onJoinGroup: suspend (String) -> String?,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var preview by remember { mutableStateOf<GroupInvitePreview?>(null) }
    var searching by remember { mutableStateOf(false) }
    var joining by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val extracted = remember(initialInput) { normalizeGroupCode(initialInput) }

    LaunchedEffect(initialInput) {
        val code = normalizeGroupCode(initialInput)
        if (code != null && preview?.inviteCode != code) {
            searching = true
            errorMsg = null
            onPreviewInvite(code)
                .onSuccess { found ->
                    preview = found
                    if (found == null) {
                        errorMsg = "گروهی با این کد عضویت پیدا نشد."
                    }
                }
                .onFailure {
                    preview = null
                }
            searching = false
        } else if (code == null) {
            preview = null
        }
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
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Groups, contentDescription = null, tint = Violet, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "عضویت در گروه با کد",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink
                        )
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

                Text(
                    text = "کد ۶ کاراکتری گروهی که از اعضای گروه گرفتی را اینجا وارد کن تا بلافاصله عضو گروه بشی.",
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = InkSoft
                )

                JoghdTextField(
                    value = initialInput,
                    onValueChange = {
                        if (it.length <= 12) {
                            onInputChange(it.uppercase())
                            errorMsg = null
                        }
                    },
                    placeholder = "کد گروه (مثلاً JGH4K9)",
                    isLtr = true,
                    trailingIcon = {
                        if (searching) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = Violet,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = InkSoft)
                        }
                    },
                    modifier = Modifier.testTag("join_group_code_input")
                )

                preview?.let { found ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(GoodSoft)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceWhite),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(found.emoji, fontSize = 22.sp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "گروه پیدا شد!",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoodGreen
                            )
                            Text(
                                text = found.groupName,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink
                            )
                        }
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(BadSoft)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = errorMsg!!,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadRed
                        )
                    }
                }

                Button(
                    onClick = {
                        if (joining || extracted == null) return@Button
                        joining = true
                        errorMsg = null
                        scope.launch {
                            val err = onJoinGroup(initialInput)
                            if (err != null) {
                                errorMsg = err
                            }
                            joining = false
                        }
                    },
                    enabled = !joining && extracted != null,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Violet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("join_group_submit_button")
                ) {
                    if (joining) {
                        CircularProgressIndicator(
                            color = SurfaceWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("در حال عضویت…", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    } else {
                        Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ورود به گروه مشترک", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedIncomeFormDialog(
    existing: SharedIncome? = null,
    onClose: () -> Unit,
    onSave: (title: String, amount: Long, dayOfMonth: Int, note: String?) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var amountText by remember {
        mutableStateOf(if (existing != null) toPersianDigits(existing.amount) else "")
    }
    var dayText by remember {
        mutableStateOf(toPersianDigits(existing?.dayOfMonth ?: getCurrentJalaliDay()))
    }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }

    val parsedAmount = parseAmountInput(amountText)
    val parsedDay = toEnglishDigits(dayText).filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 31) ?: getCurrentJalaliDay()
    val canSave = title.trim().isNotEmpty() && parsedAmount != null && parsedAmount > 0L

    val presets = listOf("حقوق ماهانه", "سهم مشترک ماه", "پاداش و اضافه درآمد", "واریزی به صندوق گروه")

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = SurfaceWhite,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (existing == null) "ثبت درآمد مشترک" else "ویرایش درآمد مشترک",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink
                    )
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

                Column {
                    Text("عنوان درآمد", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(6.dp))
                    JoghdTextField(
                        value = title,
                        onValueChange = { if (it.length <= 80) title = it },
                        placeholder = "مثلاً حقوق ماهانه یا سهم صندوق مشترک",
                        modifier = Modifier.testTag("shared_income_title_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(GoodSoft)
                                    .clickable { title = preset }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = preset,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoodGreen
                                )
                            }
                        }
                    }
                }

                Column {
                    Text("مبلغ درآمد (تومان)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(6.dp))
                    JoghdTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        placeholder = "مثلاً ۲۰,۰۰۰,۰۰۰",
                        isLtr = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.testTag("shared_income_amount_input")
                    )
                    if (parsedAmount != null && parsedAmount > 0L) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "+ ${formatToman(parsedAmount)} تومان به درآمد مشترک اضافه می‌شود",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoodGreen
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("روز ماه", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(modifier = Modifier.height(6.dp))
                        JoghdTextField(
                            value = dayText,
                            onValueChange = { if (it.length <= 2) dayText = it },
                            placeholder = "۱ تا ۳۱",
                            isLtr = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                    Column(modifier = Modifier.weight(2f)) {
                        Text("یادداشت (اختیاری)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(modifier = Modifier.height(6.dp))
                        JoghdTextField(
                            value = note,
                            onValueChange = { if (it.length <= 240) note = it },
                            placeholder = "توضیح کوتاه"
                        )
                    }
                }

                Button(
                    onClick = {
                        if (!canSave) return@Button
                        onSave(title.trim(), parsedAmount!!, parsedDay, note.trim().ifEmpty { null })
                    },
                    enabled = canSave,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoodGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("shared_income_save_button")
                ) {
                    Text(
                        text = if (existing == null) "ثبت درآمد مشترک" else "ذخیره تغییرات",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                if (existing != null && onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BadBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = BadRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حذف این درآمد", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BadRed)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedExpenseFormDialog(
    existing: SharedExpense? = null,
    onClose: () -> Unit,
    onSave: (
        title: String,
        amount: Long,
        categoryEmoji: String,
        categoryLabel: String,
        paymentMethod: PaymentMethod,
        dayOfMonth: Int,
        note: String?
    ) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var amountText by remember {
        mutableStateOf(if (existing != null) toPersianDigits(existing.amount) else "")
    }
    var selectedCategory by remember {
        mutableStateOf(
            CATEGORY_EMOJI_CHOICES.firstOrNull { it.emoji == existing?.categoryEmoji }
                ?: CATEGORY_EMOJI_CHOICES[1]
        )
    }
    var paymentMethod by remember { mutableStateOf(existing?.paymentMethod ?: PaymentMethod.CARD) }
    var dayText by remember {
        mutableStateOf(toPersianDigits(existing?.dayOfMonth ?: getCurrentJalaliDay()))
    }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }

    val parsedAmount = parseAmountInput(amountText)
    val parsedDay = toEnglishDigits(dayText).filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 31) ?: getCurrentJalaliDay()
    val canSave = title.trim().isNotEmpty() && parsedAmount != null && parsedAmount > 0L

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = SurfaceWhite,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (existing == null) "ثبت هزینه مشترک" else "ویرایش هزینه مشترک",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink
                    )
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

                Column {
                    Text("عنوان هزینه", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(6.dp))
                    JoghdTextField(
                        value = title,
                        onValueChange = { if (it.length <= 80) title = it },
                        placeholder = "مثلاً خرید سوپرمارکت، اجاره، قبض برق",
                        modifier = Modifier.testTag("shared_expense_title_input")
                    )
                }

                Column {
                    Text("مبلغ هزینه (تومان)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(6.dp))
                    JoghdTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        placeholder = "مثلاً ۱,۲۵۰,۰۰۰",
                        isLtr = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.testTag("shared_expense_amount_input")
                    )
                    if (parsedAmount != null && parsedAmount > 0L) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${formatToman(parsedAmount)} تومان",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Violet
                        )
                    }
                }

                Column {
                    Text("دسته‌بندی هزینه", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CATEGORY_EMOJI_CHOICES.take(10).forEach { choice ->
                            val active = choice.emoji == selectedCategory.emoji
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) VioletTint else BgPage)
                                    .then(
                                        if (active) Modifier.border(1.5.dp, Violet, RoundedCornerShape(12.dp))
                                        else Modifier
                                    )
                                    .clickable { selectedCategory = choice }
                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(choice.emoji, fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = choice.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = Ink
                                )
                            }
                        }
                    }
                }

                Column {
                    Text("روش پرداخت", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(6.dp))
                    SegmentedTabs(
                        options = PaymentMethod.entries.map { it to it.label },
                        selected = paymentMethod,
                        onSelect = { paymentMethod = it }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("روز ماه", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(modifier = Modifier.height(6.dp))
                        JoghdTextField(
                            value = dayText,
                            onValueChange = { if (it.length <= 2) dayText = it },
                            placeholder = "۱ تا ۳۱",
                            isLtr = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                    Column(modifier = Modifier.weight(2f)) {
                        Text("یادداشت (اختیاری)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(modifier = Modifier.height(6.dp))
                        JoghdTextField(
                            value = note,
                            onValueChange = { if (it.length <= 240) note = it },
                            placeholder = "توضیح کوتاه"
                        )
                    }
                }

                Button(
                    onClick = {
                        if (!canSave) return@Button
                        onSave(
                            title.trim(),
                            parsedAmount!!,
                            selectedCategory.emoji,
                            selectedCategory.label,
                            paymentMethod,
                            parsedDay,
                            note.trim().ifEmpty { null }
                        )
                    },
                    enabled = canSave,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Violet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("shared_expense_save_button")
                ) {
                    Text(
                        text = if (existing == null) "ثبت هزینه مشترک" else "ذخیره تغییرات",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                if (existing != null && onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BadBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = BadRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حذف این هزینه", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BadRed)
                    }
                }
            }
        }
    }
}

@Composable
fun GroupBudgetCapDialog(
    currentCap: Long,
    onClose: () -> Unit,
    onSave: (Long) -> Unit
) {
    var capText by remember(currentCap) {
        mutableStateOf(if (currentCap > 0L) toPersianDigits(currentCap) else "")
    }
    val parsedCap = if (capText.trim().isEmpty()) 0L else parseAmountInput(capText)
    val invalid = parsedCap == null || parsedCap < 0L

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = SurfaceWhite,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "سقف مخارج ماهانه مشترک",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink
                    )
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

                Text(
                    text = "حداکثر مبلغ مجاز برای مخارج مشترک ماهانه این گروه را مشخص کن تا وضعیت مصرف و هشدار نزدیک شدن به سقف برای همه اعضا نمایش داده شود.",
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = InkSoft
                )

                Column {
                    Text("مبلغ سقف ماهانه (تومان)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(modifier = Modifier.height(6.dp))
                    JoghdTextField(
                        value = capText,
                        onValueChange = { capText = it },
                        placeholder = "مثلاً ۲۵,۰۰۰,۰۰۰",
                        isLtr = true,
                        isError = invalid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.testTag("group_budget_cap_input")
                    )
                    if (!invalid && (parsedCap ?: 0L) > 0L) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "سقف انتخابی: ${formatToman(parsedCap!!)} تومان در ماه",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Violet
                        )
                    } else if (invalid) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "لطفاً یک عدد معتبر وارد کن.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadRed
                        )
                    }
                }

                Button(
                    onClick = {
                        if (invalid) return@Button
                        onSave(parsedCap ?: 0L)
                    },
                    enabled = !invalid,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Violet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("group_budget_cap_save_button")
                ) {
                    Text("ذخیره سقف مخارج", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }

                if (currentCap > 0L) {
                    OutlinedButton(
                        onClick = { onSave(0L) },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BadBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("group_budget_cap_clear_button")
                    ) {
                        Text("حذف سقف مخارج", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BadRed)
                    }
                }
            }
        }
    }
}

@Composable
fun TransferGroupOwnerDialog(
    groupName: String,
    targetMemberName: String,
    targetAvatarId: Int,
    onClose: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = SurfaceWhite,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OwlAvatar(avatarId = targetAvatarId, size = OwlAvatarSize.LG)

                Text(
                    text = "انتقال مدیریت گروه به «$targetMemberName»؟",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "با انتقال مدیریت گروه «$groupName»، از این پس «$targetMemberName» مدیر گروه خواهد بود و دسترسی ویرایش تنظیمات، تعیین سقف مخارج ماهانه و حذف گروه را خواهد داشت. شما به‌عنوان عضو عادی در گروه باقی می‌مانید.",
                    fontSize = 13.sp,
                    lineHeight = 21.sp,
                    color = InkSoft,
                    textAlign = TextAlign.Center
                )

                Button(
                    onClick = onConfirm,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Violet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("confirm_transfer_owner_button")
                ) {
                    Text("بله، مدیریت منتقل شود", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }

                OutlinedButton(
                    onClick = onClose,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, LineColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("انصراف", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                }
            }
        }
    }
}

