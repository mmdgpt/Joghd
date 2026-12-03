package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.CATEGORY_EMOJI_CHOICES
import com.example.model.CategoryBudgetStatus
import com.example.model.CategorySummary
import com.example.model.CategoryTone
import com.example.model.Expense
import com.example.model.ExpenseType
import com.example.model.PaymentMethod
import com.example.ui.components.JoghdTextField
import com.example.ui.components.ProgressBarRounded
import com.example.ui.components.SegmentedTabs
import com.example.ui.theme.BadRed
import com.example.ui.theme.BadSoft
import com.example.ui.theme.BgPage
import com.example.ui.theme.DividerSoft
import com.example.ui.theme.Ink
import com.example.ui.theme.InkFaint
import com.example.ui.theme.InkSoft
import com.example.ui.theme.LineSoft
import com.example.ui.theme.SegmentedAuthBg
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Violet
import com.example.ui.theme.VioletTint
import com.example.ui.theme.WarnBar
import com.example.util.formatRelativePersianDate
import com.example.util.formatToman
import com.example.util.getMonthLabel
import com.example.util.parseAmountInput
import com.example.util.toPersianDigits
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private enum class DetailTab { EXPENSES, REPORT, SETTINGS }

@Composable
fun CategoryDetailScreen(
    summary: CategorySummary,
    expenses: List<Expense>,
    activeMonth: String,
    onBack: () -> Unit,
    onAddExpense: () -> Unit,
    onOpenExpense: (String) -> Unit,
    onUpdateCategory: (
        categoryId: String,
        name: String,
        emoji: String,
        tone: CategoryTone,
        monthlyBudget: Long,
        description: String
    ) -> Unit,
    onDeleteCategory: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val category = summary.category
    var tab by remember(category.id) { mutableStateOf(DetailTab.EXPENSES) }
    var confirmDelete by remember { mutableStateOf(false) }

    // Settings state synced with category
    var editName by remember(category.id, category.name) { mutableStateOf(category.name) }
    var editEmoji by remember(category.id, category.emoji) { mutableStateOf(category.emoji) }
    var editTone by remember(category.id, category.tone) { mutableStateOf(category.tone) }
    var editBudget by remember(category.id, category.monthlyBudget) {
        mutableStateOf(toPersianDigits(category.monthlyBudget))
    }
    var editDesc by remember(category.id, category.description) {
        mutableStateOf(category.description.orEmpty())
    }
    var settingsError by remember { mutableStateOf("") }

    val monthLabel = getMonthLabel(activeMonth)
    val largestExpense = expenses.maxByOrNull { it.amount }
    val recurringAmount = expenses.filter { it.expenseType == ExpenseType.RECURRING }.sumOf { it.amount }
    val methodTotals = mapOf(
        PaymentMethod.CARD to expenses.filter { it.paymentMethod == PaymentMethod.CARD }.sumOf { it.amount },
        PaymentMethod.ONLINE to expenses.filter { it.paymentMethod == PaymentMethod.ONLINE }.sumOf { it.amount },
        PaymentMethod.CASH to expenses.filter { it.paymentMethod == PaymentMethod.CASH }.sumOf { it.amount }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPage)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(SurfaceWhite)
                                .testTag("category_detail_back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "بازگشت",
                                tint = Ink
                            )
                        }

                        Text(
                            text = "${category.emoji} ${category.name}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        )

                        IconButton(
                            onClick = { confirmDelete = true },
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(SurfaceWhite)
                                .testTag("category_detail_delete_button")
                        ) {
                            Icon(
                                Icons.Filled.DeleteOutline,
                                contentDescription = "حذف دسته ${category.name}",
                                tint = BadRed
                            )
                        }
                    }
                }

                if (!category.description.isNullOrBlank()) {
                    item {
                        Text(
                            text = category.description,
                            fontSize = 13.sp,
                            color = InkSoft,
                            lineHeight = 21.sp,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }

                // Balance Card
                item {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = SurfaceWhite,
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "وضعیت بودجه $monthLabel:",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Ink
                                )
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(category.tone.bgColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(category.emoji, fontSize = 19.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (summary.count == 0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = InkSoft)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "هنوز هزینه‌ای ثبت نشده",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = InkSoft
                                    )
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (summary.remaining < 0L) {
                                            "−${formatToman(abs(summary.remaining))}"
                                        } else {
                                            formatToman(summary.remaining)
                                        },
                                        fontSize = 34.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (summary.remaining < 0L) BadRed else Ink
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "تومان",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = InkSoft,
                                        modifier = Modifier.padding(bottom = 5.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = when (summary.status) {
                                        CategoryBudgetStatus.OVER -> "بیش از سقف بودجه"
                                        CategoryBudgetStatus.NEAR -> "نزدیک سقف بودجه"
                                        CategoryBudgetStatus.EMPTY -> "بودجه ماهانه: ${formatToman(summary.budget)} تومان"
                                        CategoryBudgetStatus.GOOD -> "در محدوده بودجه"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Ink
                                )
                                Text(
                                    text = "خرج‌شده: ${formatToman(summary.spent)} از ${formatToman(summary.budget)} ت (${toPersianDigits(summary.percentUsed)}٪)",
                                    fontSize = 11.sp,
                                    color = InkSoft
                                )
                            }

                            if (summary.budget > 0L) {
                                Spacer(modifier = Modifier.height(10.dp))
                                ProgressBarRounded(
                                    percent = summary.percentUsed,
                                    barColor = when (summary.status) {
                                        CategoryBudgetStatus.OVER -> BadRed
                                        CategoryBudgetStatus.NEAR -> WarnBar
                                        else -> Violet
                                    },
                                    heightDp = 8
                                )
                            }
                        }
                    }
                }

                // 3-Tab Segmented Control
                item {
                    SegmentedTabs(
                        options = listOf(
                            DetailTab.EXPENSES to "خرج‌ها",
                            DetailTab.REPORT to "گزارش",
                            DetailTab.SETTINGS to "تنظیمات"
                        ),
                        selected = tab,
                        onSelect = { tab = it },
                        modifier = Modifier.testTag("category_detail_tabs")
                    )
                }

                // Tab Content
                when (tab) {
                    DetailTab.EXPENSES -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = SurfaceWhite,
                                shadowElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (expenses.isEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 32.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(VioletTint),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = Violet)
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = "هنوز خرجی تو این دسته ثبت نشده",
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Ink
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "اولین خرج دسته «${category.name}» رو ثبت کن :)",
                                            fontSize = 13.sp,
                                            color = InkSoft
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Button(
                                            onClick = onAddExpense,
                                            shape = RoundedCornerShape(16.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Violet),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("ثبت اولین خرج", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                } else {
                                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                        expenses.forEachIndexed { idx, exp ->
                                            if (idx > 0) {
                                                HorizontalDivider(color = DividerSoft, thickness = 1.dp)
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 70.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { onOpenExpense(exp.id) }
                                                    .padding(vertical = 10.dp, horizontal = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = exp.title,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Ink,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text(
                                                        text = "${exp.paymentMethod.label} · ${
                                                            if (exp.expenseType == ExpenseType.RECURRING) "ثابت ماهانه" else "خرج عادی"
                                                        } · ${formatRelativePersianDate(exp.createdAt)}",
                                                        fontSize = 12.sp,
                                                        color = InkSoft,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(
                                                        text = formatToman(exp.amount),
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Ink
                                                    )
                                                    Text("تومان", fontSize = 11.sp, color = InkSoft)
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

                    DetailTab.REPORT -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = SurfaceWhite,
                                shadowElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(18.dp)
                                ) {
                                    Text(
                                        text = "خلاصه عملکرد $monthLabel",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Ink
                                    )

                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            ReportStatTile(
                                                label = "تعداد خرج‌ها",
                                                value = "${toPersianDigits(summary.count)} مورد",
                                                valueColor = Ink,
                                                modifier = Modifier.weight(1f)
                                            )
                                            ReportStatTile(
                                                label = "میانگین هر خرج",
                                                value = if (summary.count > 0) {
                                                    "${formatToman((summary.spent.toDouble() / summary.count).roundToLong())} ت"
                                                } else {
                                                    "۰ ت"
                                                },
                                                valueColor = Ink,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            ReportStatTile(
                                                label = "مخارج ثابت ماهانه",
                                                value = "${formatToman(recurringAmount)} ت",
                                                valueColor = Violet,
                                                modifier = Modifier.weight(1f)
                                            )
                                            ReportStatTile(
                                                label = "بزرگ‌ترین خرج",
                                                value = largestExpense?.let { "${formatToman(it.amount)} ت" } ?: "—",
                                                valueColor = BadRed,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }

                                    Column {
                                        Text(
                                            text = "تفکیک روش پرداخت",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Ink
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        listOf(PaymentMethod.CARD, PaymentMethod.ONLINE, PaymentMethod.CASH)
                                            .forEachIndexed { idx, method ->
                                                if (idx > 0) {
                                                    HorizontalDivider(color = DividerSoft, thickness = 1.dp)
                                                }
                                                val total = methodTotals[method] ?: 0L
                                                val share = if (summary.spent > 0L) {
                                                    ((total.toDouble() / summary.spent) * 100.0).roundToInt()
                                                } else {
                                                    0
                                                }
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(method.label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                                                    Text(
                                                        text = "${formatToman(total)} تومان · ${toPersianDigits(share)}٪",
                                                        fontSize = 13.sp,
                                                        color = InkSoft
                                                    )
                                                }
                                            }
                                    }
                                }
                            }
                        }
                    }

                    DetailTab.SETTINGS -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = SurfaceWhite,
                                shadowElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = "ویرایش دسته و سقف بودجه",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Ink
                                    )

                                    Column {
                                        Text("نام دسته", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        JoghdTextField(
                                            value = editName,
                                            onValueChange = { if (it.length <= 60) editName = it },
                                            placeholder = "نام دسته"
                                        )
                                    }

                                    Column {
                                        Text("آیکون دسته", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        EmojiPickerGrid(
                                            selectedEmoji = editEmoji,
                                            onSelect = { choice ->
                                                editEmoji = choice.emoji
                                                editTone = choice.tone
                                            }
                                        )
                                    }

                                    Column {
                                        Text("سقف بودجه ماهانه (تومان)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        JoghdTextField(
                                            value = editBudget,
                                            onValueChange = { editBudget = it },
                                            placeholder = "۰",
                                            isLtr = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                        )
                                    }

                                    Column {
                                        Text("توضیح (اختیاری)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        JoghdTextField(
                                            value = editDesc,
                                            onValueChange = { if (it.length <= 200) editDesc = it },
                                            placeholder = "توضیح کوتاه"
                                        )
                                    }

                                    if (settingsError.isNotEmpty()) {
                                        Text(settingsError, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadRed)
                                    }

                                    Button(
                                        onClick = {
                                            val parsedBudget = parseAmountInput(editBudget)
                                            if (editName.trim().isEmpty()) {
                                                settingsError = "نام دسته نمی‌تواند خالی باشد."
                                                return@Button
                                            }
                                            if (parsedBudget == null || parsedBudget < 0L) {
                                                settingsError = "مبلغ بودجه معتبر وارد کن."
                                                return@Button
                                            }
                                            settingsError = ""
                                            onUpdateCategory(
                                                category.id,
                                                editName.trim(),
                                                editEmoji,
                                                editTone,
                                                parsedBudget,
                                                editDesc.trim()
                                            )
                                        },
                                        shape = RoundedCornerShape(18.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Violet),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag("category_settings_save_button")
                                    ) {
                                        Text("ذخیره تغییرات دسته", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Footer CTA
        Surface(
            color = BgPage.copy(alpha = 0.96f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HorizontalDivider(color = LineSoft, thickness = 1.dp)
                Box(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = onAddExpense,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Violet),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("category_detail_add_expense_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ثبت خرج جدید در «${category.name}»",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        Dialog(onDismissRequest = { confirmDelete = false }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = SurfaceWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        IconButton(
                            onClick = { confirmDelete = false },
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(BgPage)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "بستن", tint = Ink)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(BadSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = BadRed, modifier = Modifier.size(28.dp))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "دسته «${category.name}» حذف بشه؟",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "تمام خرج‌های ثبت‌شده در این دسته هم پاک می‌شن و این عملیات قابل بازگشت نیست.",
                        fontSize = 13.sp,
                        color = InkSoft,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = {
                            confirmDelete = false
                            onDeleteCategory(category.id)
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BadRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                    ) {
                        Text("آره حذف کن", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { confirmDelete = false },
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
private fun ReportStatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(BgPage)
            .padding(14.dp)
    ) {
        Text(label, fontSize = 12.sp, color = InkSoft)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EmojiPickerGrid(
    selectedEmoji: String,
    onSelect: (com.example.model.CategoryEmojiChoice) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CATEGORY_EMOJI_CHOICES.chunked(6).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { choice ->
                    val active = choice.emoji == selectedEmoji
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) VioletTint else BgPage)
                            .then(
                                if (active) Modifier.border(2.dp, Ink, RoundedCornerShape(14.dp))
                                else Modifier
                            )
                            .clickable { onSelect(choice) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(choice.emoji, fontSize = 22.sp)
                    }
                }
            }
        }
    }
}
