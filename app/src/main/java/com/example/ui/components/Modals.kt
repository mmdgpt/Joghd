package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.CATEGORY_EMOJI_CHOICES
import com.example.model.Category
import com.example.model.CategoryTone
import com.example.model.Expense
import com.example.model.ExpenseType
import com.example.model.MonthSummary
import com.example.model.PaymentMethod
import com.example.model.SharedGroup
import com.example.ui.screens.EmojiPickerGrid
import com.example.ui.theme.BadRed
import com.example.ui.theme.BadSoft
import com.example.ui.theme.BgPage
import com.example.ui.theme.DividerSoft
import com.example.ui.theme.Ink
import com.example.ui.theme.InkBody
import com.example.ui.theme.InkSoft
import com.example.ui.theme.LavenderHeroEdge
import com.example.ui.theme.LineColor
import com.example.ui.theme.LineSoft
import com.example.ui.theme.SegmentedAuthBg
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.VazirmatnFontFamily
import com.example.ui.theme.Violet
import com.example.ui.theme.VioletIconAccent
import com.example.ui.theme.VioletTint
import com.example.util.formatToman
import com.example.util.getCurrentJalaliDay
import com.example.util.getMonthLabel
import com.example.util.parseAmountInput
import com.example.util.toPersianDigits
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/* =========================================================
   1. Add / Edit Expense Dialog
   ========================================================= */
@Composable
fun ExpenseFormDialog(
    categories: List<Category>,
    groups: List<SharedGroup>,
    defaultCategoryId: String,
    activeMonth: String,
    existing: Expense?,
    onClose: () -> Unit,
    onCreateGroup: () -> Unit,
    onSave: (
        id: String?,
        categoryId: String,
        groupId: String?,
        title: String,
        amount: Long,
        paymentMethod: PaymentMethod,
        expenseType: ExpenseType,
        note: String,
        dayOfMonth: Int
    ) -> Unit
) {
    var categoryId by remember(existing?.id) {
        mutableStateOf(existing?.categoryId ?: defaultCategoryId.ifEmpty { categories.firstOrNull()?.id.orEmpty() })
    }
    val inferredInitialGroupId = remember(existing?.id, groups) {
        existing?.groupId?.takeIf { id -> groups.any { it.id == id } }
            ?: existing?.note?.let { rawNote ->
                groups.firstOrNull { grp -> rawNote.contains("گروه ${grp.name}") }?.id
            }
            ?: groups.firstOrNull()?.id
    }
    var selectedGroupId by remember(existing?.id) {
        mutableStateOf(inferredInitialGroupId)
    }
    LaunchedEffect(groups) {
        if (selectedGroupId == null || groups.none { it.id == selectedGroupId }) {
            selectedGroupId = inferredInitialGroupId
        }
    }
    val initialCleanNote = remember(existing?.id) {
        var raw = existing?.note.orEmpty().trim()
        val matchedGroup = groups.firstOrNull { it.id == inferredInitialGroupId }
        if (matchedGroup != null) {
            val tag = "گروه ${matchedGroup.name}"
            raw = raw
                .replace(" · $tag · ", " · ")
                .replace(" · $tag", "")
                .replace("$tag · ", "")
                .let { if (it == tag) "" else it }
                .trim()
        }
        raw
    }
    var amountInput by remember(existing?.id) { mutableStateOf(existing?.amount?.toString() ?: "") }
    var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var paymentMethod by remember(existing?.id) { mutableStateOf(existing?.paymentMethod ?: PaymentMethod.CARD) }
    var expenseType by remember(existing?.id) { mutableStateOf(existing?.expenseType ?: ExpenseType.REGULAR) }
    var dayOfMonth by remember(existing?.id) { mutableIntStateOf(existing?.dayOfMonth ?: getCurrentJalaliDay()) }
    var note by remember(existing?.id) { mutableStateOf(initialCleanNote) }
    var error by remember { mutableStateOf("") }
    var catMenuExpanded by remember { mutableStateOf(false) }
    var dayMenuExpanded by remember { mutableStateOf(false) }

    val parsedAmount = parseAmountInput(amountInput)
    val selectedCategory = categories.firstOrNull { it.id == categoryId } ?: categories.firstOrNull()
    val selectedGroup = groups.firstOrNull { it.id == selectedGroupId } ?: groups.firstOrNull()
    val monthLabel = getMonthLabel(existing?.monthKey ?: activeMonth)

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = BgPage,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .imePadding()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(SurfaceWhite)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "بستن", tint = Ink)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (existing != null) "ویرایش خرج" else "خرج جدید",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink,
                        modifier = Modifier.weight(1f)
                    )
                    Box {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceWhite,
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { catMenuExpanded = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedCategory?.let { "${it.emoji} ${it.name}" } ?: "انتخاب دسته",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = InkSoft, modifier = Modifier.size(18.dp))
                            }
                        }
                        DropdownMenu(
                            expanded = catMenuExpanded,
                            onDismissRequest = { catMenuExpanded = false }
                        ) {
                            categories.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.emoji} ${c.name}", fontFamily = VazirmatnFontFamily) },
                                    onClick = {
                                        categoryId = c.id
                                        catMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Card 1: Amount & Title
                    Surface(shape = RoundedCornerShape(28.dp), color = SurfaceWhite) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column {
                                Text("مبلغ ($monthLabel)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                                Spacer(modifier = Modifier.height(6.dp))
                                JoghdAmountField(
                                    value = amountInput,
                                    onValueChange = {
                                        amountInput = it
                                        if (error.isNotEmpty()) error = ""
                                    },
                                    placeholder = "۰",
                                    textStyle = TextStyle(
                                        fontFamily = VazirmatnFontFamily,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Ink
                                    ),
                                    modifier = Modifier.testTag("expense_amount_input")
                                )
                            }

                            Column {
                                Text("عنوان خرج", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                                Spacer(modifier = Modifier.height(6.dp))
                                JoghdTextField(
                                    value = title,
                                    onValueChange = {
                                        if (it.length <= 120) {
                                            title = it
                                            if (error.isNotEmpty()) error = ""
                                        }
                                    },
                                    placeholder = "مثلاً خرید میوه، شام یا قبض اینترنت",
                                    modifier = Modifier.testTag("expense_title_input")
                                )
                            }
                        }
                    }

                    // Mandatory Group Selector Card (identical for both new & edited receipts)
                    Surface(shape = RoundedCornerShape(28.dp), color = SurfaceWhite) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "جز مخارج کدام گروه است؟",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Ink
                                )
                                Surface(shape = CircleShape, color = VioletTint) {
                                    Text(
                                        text = "اجباری",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Violet,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (groups.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = BadSoft,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "هنوز هیچ گروهی نساختی! ساخت گروه برای ثبت مخارج اجباری است.",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BadRed
                                        )
                                        Button(
                                            onClick = onCreateGroup,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Violet),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 44.dp)
                                                .testTag("expense_create_required_group_button")
                                        ) {
                                            Text("ساخت گروه جدید", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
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
                                        val active = selectedGroupId == grp.id
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (active) VioletTint else BgPage,
                                            border = BorderStroke(1.dp, if (active) Violet else LineColor),
                                            modifier = Modifier
                                                .heightIn(min = 44.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    selectedGroupId = grp.id
                                                    if (error.isNotEmpty()) error = ""
                                                }
                                                .testTag("expense_group_option_${grp.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(grp.emoji, fontSize = 16.sp)
                                                Text(
                                                    text = grp.name,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (active) Violet else Ink,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                                if (selectedGroup != null) {
                                    Text(
                                        text = "این خرج هم‌زمان در «هزینه‌های مشترک» گروه «${selectedGroup.name}» ثبت و محاسبه می‌شود.",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Violet
                                    )
                                }
                            }
                        }
                    }

                    // Card 2: Payment Method & Type
                    Surface(shape = RoundedCornerShape(28.dp), color = SurfaceWhite) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column {
                                Text("چطوری پرداخت کردی؟", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                                Spacer(modifier = Modifier.height(8.dp))
                                SegmentedTabs(
                                    options = listOf(
                                        PaymentMethod.CARD to PaymentMethod.CARD.label,
                                        PaymentMethod.ONLINE to PaymentMethod.ONLINE.label,
                                        PaymentMethod.CASH to PaymentMethod.CASH.label
                                    ),
                                    selected = paymentMethod,
                                    onSelect = { paymentMethod = it }
                                )
                            }
                            Column {
                                Text("نوع هزینه", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                                Spacer(modifier = Modifier.height(8.dp))
                                SegmentedTabs(
                                    options = listOf(
                                        ExpenseType.REGULAR to "خرج عادی روزمره",
                                        ExpenseType.RECURRING to "قسط / ثابت ماهانه"
                                    ),
                                    selected = expenseType,
                                    onSelect = { expenseType = it }
                                )
                            }
                        }
                    }

                    // Card 3: Day & Note
                    Surface(shape = RoundedCornerShape(28.dp), color = SurfaceWhite) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column {
                                Text("روزِ ماه ($monthLabel)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                                Spacer(modifier = Modifier.height(6.dp))
                                Box {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = BgPage,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { dayMenuExpanded = true }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "روز ${toPersianDigits(dayOfMonth)} $monthLabel",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Ink
                                            )
                                            Icon(Icons.Filled.ExpandMore, contentDescription = null, tint = InkSoft)
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = dayMenuExpanded,
                                        onDismissRequest = { dayMenuExpanded = false }
                                    ) {
                                        (1..31).forEach { d ->
                                            DropdownMenuItem(
                                                text = { Text("روز ${toPersianDigits(d)} $monthLabel", fontFamily = VazirmatnFontFamily) },
                                                onClick = {
                                                    dayOfMonth = d
                                                    dayMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Column {
                                Text("یادداشت (اختیاری)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                                Spacer(modifier = Modifier.height(6.dp))
                                JoghdTextField(
                                    value = note,
                                    onValueChange = { if (it.length <= 200) note = it },
                                    placeholder = "مثلاً شماره فاکتور یا توضیح کوتاه"
                                )
                            }
                        }
                    }

                    if (error.isNotEmpty()) {
                        Text(error, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadRed)
                    }
                }

                // Footer
                HorizontalDivider(color = LineSoft, thickness = 1.dp)
                Box(modifier = Modifier.padding(16.dp)) {
                    Button(
                        onClick = {
                            if (categoryId.isEmpty()) {
                                error = "ابتدا یک دسته‌بندی انتخاب کن."
                                return@Button
                            }
                            val chosenGroupId = selectedGroupId ?: groups.firstOrNull()?.id
                            if (chosenGroupId.isNullOrBlank()) {
                                error = "ابتدا یک گروه بساز و مشخص کن این خرج برای کدام گروه است."
                                return@Button
                            }
                            if (parsedAmount == null || parsedAmount <= 0L) {
                                error = "مبلغ را به تومان و با عدد صحیح بزرگ‌تر از صفر وارد کن."
                                return@Button
                            }
                            if (title.trim().isEmpty()) {
                                error = "عنوان خرج را وارد کن؛ مثلاً خرید میوه یا شام."
                                return@Button
                            }
                            error = ""
                            onSave(
                                existing?.id,
                                categoryId,
                                chosenGroupId,
                                title.trim(),
                                parsedAmount,
                                paymentMethod,
                                expenseType,
                                note.trim(),
                                dayOfMonth
                            )
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Violet),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("expense_save_button")
                    ) {
                        Text(
                            text = if (existing != null) "ذخیره تغییرات خرج" else "ثبت خرج",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

/* =========================================================
   2. Add Category Dialog
   ========================================================= */
@Composable
fun CategoryFormDialog(
    onClose: () -> Unit,
    onSave: (
        name: String,
        emoji: String,
        tone: CategoryTone,
        monthlyBudget: Long,
        description: String
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedChoice by remember { mutableStateOf(CATEGORY_EMOJI_CHOICES.first()) }
    var budgetText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = BgPage,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .imePadding()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(SurfaceWhite)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "بستن", tint = Ink)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("دسته جدید", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(shape = RoundedCornerShape(28.dp), color = SurfaceWhite) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(selectedChoice.tone.bgColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(selectedChoice.emoji, fontSize = 42.sp)
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text("نام دسته", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                                Spacer(modifier = Modifier.height(6.dp))
                                JoghdTextField(
                                    value = name,
                                    onValueChange = {
                                        if (it.length <= 60) {
                                            name = it
                                            if (error.isNotEmpty()) error = ""
                                        }
                                    },
                                    placeholder = "مثلاً ورزش و باشگاه",
                                    modifier = Modifier.testTag("category_name_input")
                                )
                            }
                        }
                    }

                    Surface(shape = RoundedCornerShape(28.dp), color = SurfaceWhite) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("یک آیکون انتخاب کن", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                            Spacer(modifier = Modifier.height(12.dp))
                            EmojiPickerGrid(
                                selectedEmoji = selectedChoice.emoji,
                                onSelect = { selectedChoice = it }
                            )
                        }
                    }

                    Surface(shape = RoundedCornerShape(28.dp), color = SurfaceWhite) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column {
                                Text("سقف بودجه ماهانه (تومان)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                                Spacer(modifier = Modifier.height(6.dp))
                                JoghdAmountField(
                                    value = budgetText,
                                    onValueChange = { budgetText = it },
                                    placeholder = "مثلاً ۲٬۰۰۰٬۰۰۰",
                                    modifier = Modifier.testTag("category_budget_input")
                                )
                            }
                            Column {
                                Text("توضیح (اختیاری)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Ink)
                                Spacer(modifier = Modifier.height(6.dp))
                                JoghdTextField(
                                    value = description,
                                    onValueChange = { if (it.length <= 200) description = it },
                                    placeholder = "مثلاً شهریه باشگاه و وسایل ورزشی"
                                )
                            }
                        }
                    }

                    if (error.isNotEmpty()) {
                        Text(error, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BadRed)
                    }
                }

                HorizontalDivider(color = LineSoft, thickness = 1.dp)
                Box(modifier = Modifier.padding(16.dp)) {
                    Button(
                        onClick = {
                            val parsedBudget = parseAmountInput(budgetText)
                            if (name.trim().isEmpty()) {
                                error = "نام دسته را وارد کن؛ مثلاً هدیه یا ورزش."
                                return@Button
                            }
                            if (parsedBudget == null || parsedBudget < 0L) {
                                error = "مبلغ بودجه ماهانه را با عدد معتبر وارد کن."
                                return@Button
                            }
                            error = ""
                            onSave(
                                name.trim(),
                                selectedChoice.emoji,
                                selectedChoice.tone,
                                parsedBudget,
                                description.trim()
                            )
                        },
                        enabled = name.trim().isNotEmpty(),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Violet),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("category_save_button")
                    ) {
                        Text("ساخت دسته", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

/* =========================================================
   3. Expense Detail Dialog
   ========================================================= */
@Composable
fun ExpenseDetailDialog(
    expense: Expense,
    category: Category?,
    group: SharedGroup? = null,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = BgPage,
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(SurfaceWhite)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "بستن", tint = Ink)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("جزئیات خرج", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                }

                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(shape = RoundedCornerShape(28.dp), color = SurfaceWhite) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "روز ${toPersianDigits(expense.dayOfMonth)} ${getMonthLabel(expense.monthKey)}",
                                fontSize = 12.sp,
                                color = InkSoft
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = expense.title,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = formatToman(expense.amount),
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Ink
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
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "${category?.emoji ?: "🧾"} ${category?.name ?: "سایر"} · ${expense.paymentMethod.label}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkBody
                            )
                        }
                    }

                    Surface(shape = RoundedCornerShape(28.dp), color = SurfaceWhite) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("نوع هزینه", fontSize = 14.sp, color = InkSoft)
                                Text(
                                    text = if (expense.expenseType == ExpenseType.RECURRING) "قسط / ثابت ماهانه" else "خرج عادی",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Ink
                                )
                            }
                            HorizontalDivider(color = DividerSoft, thickness = 1.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("روش پرداخت", fontSize = 14.sp, color = InkSoft)
                                Text(expense.paymentMethod.label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                            }
                            if (group != null) {
                                HorizontalDivider(color = DividerSoft, thickness = 1.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("گروه مشترک", fontSize = 14.sp, color = InkSoft)
                                    Text(
                                        text = "${group.emoji} ${group.name}",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Violet
                                    )
                                }
                            }
                            if (!expense.note.isNullOrBlank()) {
                                HorizontalDivider(color = DividerSoft, thickness = 1.dp)
                                Column(modifier = Modifier.padding(vertical = 10.dp)) {
                                    Text("یادداشت", fontSize = 13.sp, color = InkSoft)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(expense.note, fontSize = 13.sp, color = Ink, lineHeight = 20.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = LineSoft, thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onEdit,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Violet),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("expense_detail_edit_button")
                    ) {
                        Text("ویرایش", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Button(
                        onClick = { confirmDelete = true },
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BadSoft, contentColor = BadRed),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("expense_detail_delete_button")
                    ) {
                        Text("حذف", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        Dialog(onDismissRequest = { confirmDelete = false }) {
            Surface(shape = RoundedCornerShape(28.dp), color = SurfaceWhite) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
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
                    Text("این خرج پاک بشه؟", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "با حذف این خرج، بودجه باقی‌مانده و آمار ماهانه دوباره محاسبه می‌شه.",
                        fontSize = 13.sp,
                        color = InkSoft,
                        textAlign = TextAlign.Center,
                        lineHeight = 21.sp
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = {
                            confirmDelete = false
                            onDelete()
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
                        Text("بی‌خیال", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/* =========================================================
   4. Push Reminder Onboarding Dialog
   ========================================================= */
@Composable
fun PushIntroDialog(
    onEnable: () -> Unit,
    onSkip: () -> Unit
) {
    Dialog(
        onDismissRequest = onSkip,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = BgPage,
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(SurfaceWhite),
                    contentAlignment = Alignment.Center
                ) {
                    OwlMascotImage(
                        drawableRes = R.drawable.owl_notify,
                        contentDescription = "جغد با گوشی و اعلان",
                        radialFeather = false,
                        modifier = Modifier.size(168.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("جغد خبرت می‌کنه!", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Spacer(modifier = Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PushFeatureRow(
                        icon = Icons.Filled.Notifications,
                        text = "وقتی خرج یک دسته به ۸۰٪ سقف بودجه نزدیک شد، فوری بهت خبر می‌ده."
                    )
                    PushFeatureRow(
                        icon = Icons.Filled.CalendarMonth,
                        text = "زمان سررسید اجاره، قسط‌ها و قبوض ماهانه رو یادآوری می‌کنه."
                    )
                    PushFeatureRow(
                        icon = Icons.Filled.PieChart,
                        text = "آخر هر ماه رسید کامل دخل‌وخرج و میزان پس‌اندازت رو آماده می‌کنه."
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = onEnable,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Violet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                ) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("فعال‌کردن یادآورها", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("فعلاً نه", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InkSoft)
                }
            }
        }
    }
}

@Composable
private fun PushFeatureRow(icon: ImageVector, text: String) {
    Surface(shape = RoundedCornerShape(22.dp), color = SurfaceWhite) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(VioletTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = VioletIconAccent, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink, lineHeight = 20.sp)
        }
    }
}

/* =========================================================
   5. Monthly Receipt Dialog
   ========================================================= */
@Composable
fun MonthlyReceiptDialog(
    userName: String,
    summary: MonthSummary,
    onClose: () -> Unit,
    onCopied: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }
    val monthLabel = getMonthLabel(summary.monthKey)

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = SurfaceWhite,
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Drag Pill Indicator
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(LineColor)
                        .clickable(onClick = onClose)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .size(156.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(LavenderHeroEdge),
                    contentAlignment = Alignment.Center
                ) {
                    OwlMascotImage(
                        drawableRes = if (summary.remaining >= 0L) R.drawable.owl_settled else R.drawable.owl_overbudget,
                        contentDescription = "رسید ماهانه جغد",
                        radialFeather = true,
                        modifier = Modifier.size(150.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text("رسید ماهانه $monthLabel", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Spacer(modifier = Modifier.height(4.dp))
                Text("گزارش خلاصه دخل‌وخرج $userName", fontSize = 13.sp, color = InkBody)
                Text(
                    text = "تعداد کل تراکنش‌ها: ${toPersianDigits(summary.expenseCount)} مورد",
                    fontSize = 12.sp,
                    color = InkSoft
                )

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(BgPage)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = formatToman(summary.totalSpent),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "تومان خرج شده",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkSoft,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "بودجه کل: ${formatToman(summary.totalBudget)} تومان · ${
                            if (summary.remaining >= 0L) {
                                "مانده: ${formatToman(summary.remaining)} ت"
                            } else {
                                "اضافه خرج: ${formatToman(abs(summary.remaining))} ت"
                            }
                        }",
                        fontSize = 12.sp,
                        color = InkSoft,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = DividerSoft, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.CreditCard, contentDescription = null, tint = Violet, modifier = Modifier.size(16.dp))
                            Text("کارت", fontSize = 11.sp, color = InkBody)
                            Text(
                                text = formatToman(summary.paymentBreakdown[PaymentMethod.CARD] ?: 0L),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Ink
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("🌐", fontSize = 13.sp)
                            Text("آنلاین", fontSize = 11.sp, color = InkBody)
                            Text(
                                text = formatToman(summary.paymentBreakdown[PaymentMethod.ONLINE] ?: 0L),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Ink
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("💵", fontSize = 13.sp)
                            Text("نقدی", fontSize = 11.sp, color = InkBody)
                            Text(
                                text = formatToman(summary.paymentBreakdown[PaymentMethod.CASH] ?: 0L),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Ink
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val lines = listOf(
                                "🦉 رسید ماهانه جغد — $monthLabel",
                                "کاربر: $userName",
                                "سقف بودجه ماهانه: ${formatToman(summary.totalBudget)} تومان",
                                "جمع کل مخارج: ${formatToman(summary.totalSpent)} تومان (${toPersianDigits(summary.percentUsed)}٪)",
                                if (summary.remaining >= 0L) {
                                    "باقی‌مانده بودجه: ${formatToman(summary.remaining)} تومان"
                                } else {
                                    "اضافه خرج ماه: ${formatToman(abs(summary.remaining))} تومان"
                                },
                                "مخارج ثابت ماهانه: ${formatToman(summary.recurringTotal)} تومان"
                            )
                            clipboard.setText(AnnotatedString(lines.joinToString("\n")))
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
                    ) {
                        Icon(if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (copied) "کپی شد" else "کپی گزارش", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Button(
                        onClick = onClose,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SegmentedAuthBg, contentColor = Ink),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                    ) {
                        Text("بستن", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
