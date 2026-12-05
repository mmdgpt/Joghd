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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.model.PaymentReminder
import com.example.model.REMINDER_QUICK_PRESETS
import com.example.model.ReminderScheduleType
import com.example.ui.theme.BadBorder
import com.example.ui.theme.BadRed
import com.example.ui.theme.BgPage
import com.example.ui.theme.Ink
import com.example.ui.theme.InkSoft
import com.example.ui.theme.LineColor
import com.example.ui.theme.SegmentedBg
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Violet
import com.example.ui.theme.VioletTint
import com.example.util.daysInJalaliMonth
import com.example.util.formatJalaliDateKey
import com.example.util.formatJalaliDateLabel
import com.example.util.formatReminderTime
import com.example.util.formatToman
import com.example.util.getCurrentJalaliDate
import com.example.util.getJalaliMonthNames
import com.example.util.parseAmountInput
import com.example.util.parseJalaliDateKey
import com.example.util.toPersianDigits

@Composable
fun ReminderFormDialog(
    categories: List<Category>,
    existing: PaymentReminder? = null,
    onClose: () -> Unit,
    onDelete: ((String) -> Unit)? = null,
    onSave: (
        existingId: String?,
        title: String,
        amount: Long,
        categoryId: String?,
        scheduleType: ReminderScheduleType,
        dayOfMonth: Int,
        specificDate: String?,
        hour: Int,
        minute: Int,
        enabled: Boolean,
        note: String?
    ) -> Unit
) {
    val todayJalali = remember { getCurrentJalaliDate() }
    val initialDateTriple = remember(existing) {
        parseJalaliDateKey(existing?.specificDate) ?: todayJalali
    }

    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var amountText by remember(existing) {
        mutableStateOf(
            if ((existing?.amount ?: 0L) > 0L) toPersianDigits(existing!!.amount) else ""
        )
    }
    var selectedCategoryId by remember(existing) { mutableStateOf(existing?.categoryId) }
    var scheduleType by remember(existing) {
        mutableStateOf(existing?.scheduleType ?: ReminderScheduleType.MONTHLY)
    }
    var monthlyDay by remember(existing) {
        mutableIntStateOf((existing?.dayOfMonth ?: todayJalali.third).coerceIn(1, 31))
    }
    var specificYear by remember(existing) { mutableIntStateOf(initialDateTriple.first) }
    var specificMonth by remember(existing) { mutableIntStateOf(initialDateTriple.second) }
    var specificDay by remember(existing) { mutableIntStateOf(initialDateTriple.third) }
    var hour by remember(existing) { mutableIntStateOf((existing?.hour ?: 9).coerceIn(0, 23)) }
    var minute by remember(existing) { mutableIntStateOf((existing?.minute ?: 0).coerceIn(0, 59)) }
    var note by remember(existing) { mutableStateOf(existing?.note.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val maxDaysInSpecificMonth = daysInJalaliMonth(specificYear, specificMonth)
    if (specificDay > maxDaysInSpecificMonth) {
        specificDay = maxDaysInSpecificMonth
    }
    val specificDateKey = formatJalaliDateKey(specificYear, specificMonth, specificDay)
    val parsedAmount = if (amountText.trim().isEmpty()) 0L else parseAmountInput(amountText)
    val monthNames = remember { getJalaliMonthNames() }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = SurfaceWhite,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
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
                    Text(
                        text = if (existing != null) "ویرایش یادآور پرداخت" else "یادآور پرداخت جدید",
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
                            .testTag("reminder_dialog_close")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "بستن", tint = Ink)
                    }
                }

                // Segmented Schedule Type Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(SegmentedBg)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ScheduleTypeSegment(
                        label = "ماهانه ثابت",
                        icon = Icons.Filled.Repeat,
                        selected = scheduleType == ReminderScheduleType.MONTHLY,
                        onClick = { scheduleType = ReminderScheduleType.MONTHLY },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reminder_type_monthly")
                    )
                    ScheduleTypeSegment(
                        label = "تاریخ مشخص",
                        icon = Icons.Filled.CalendarMonth,
                        selected = scheduleType == ReminderScheduleType.SPECIFIC_DATE,
                        onClick = { scheduleType = ReminderScheduleType.SPECIFIC_DATE },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reminder_type_specific")
                    )
                }

                // Title + quick presets
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("عنوان پرداخت یا هزینه ثابت", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    JoghdTextField(
                        value = title,
                        onValueChange = { if (it.length <= 80) title = it; errorMsg = null },
                        placeholder = "مثلاً اجاره خانه یا قسط وام",
                        modifier = Modifier.testTag("reminder_title_input")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        REMINDER_QUICK_PRESETS.forEach { preset ->
                            Surface(
                                shape = CircleShape,
                                color = if (title == preset) VioletTint else BgPage,
                                border = BorderStroke(1.dp, if (title == preset) Violet else LineColor),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { title = preset; errorMsg = null }
                            ) {
                                Text(
                                    text = preset,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (title == preset) Violet else InkSoft,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                // Amount (optional)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("مبلغ تقریبی یا ثابت (تومان - اختیاری)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    JoghdTextField(
                        value = amountText,
                        onValueChange = { amountText = it; errorMsg = null },
                        placeholder = "مثلاً ۵,۰۰۰,۰۰۰ (خالی برای مبلغ متغیر)",
                        isLtr = true,
                        isError = parsedAmount == null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.testTag("reminder_amount_input")
                    )
                    if (parsedAmount != null && parsedAmount > 0L) {
                        Text(
                            text = "معادل ${formatToman(parsedAmount)} تومان",
                            fontSize = 11.sp,
                            color = InkSoft
                        )
                    }
                }

                // Schedule Date Section
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = BgPage,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (scheduleType == ReminderScheduleType.MONTHLY) {
                            Text(
                                text = "روز یادآوری در هر ماه شمسی",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink
                            )
                            NumberStepperRow(
                                label = "هر ماه روز ${toPersianDigits(monthlyDay)} ام",
                                valueText = toPersianDigits(monthlyDay),
                                onDecrease = { monthlyDay = if (monthlyDay <= 1) 31 else monthlyDay - 1 },
                                onIncrease = { monthlyDay = if (monthlyDay >= 31) 1 else monthlyDay + 1 },
                                decreaseTag = "reminder_day_dec",
                                increaseTag = "reminder_day_inc"
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(1, 5, 10, 15, 20, 25, 28, 30).forEach { d ->
                                    val active = monthlyDay == d
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (active) Violet else SurfaceWhite,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { monthlyDay = d }
                                    ) {
                                        Text(
                                            text = "روز ${toPersianDigits(d)}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) SurfaceWhite else Ink,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "تاریخ دقیق یادآوری (شمسی)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink
                            )
                            Text(
                                text = "تاریخ انتخاب‌شده: ${formatJalaliDateLabel(specificDateKey)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Violet
                            )
                            NumberStepperRow(
                                label = "سال شمسی",
                                valueText = toPersianDigits(specificYear),
                                onDecrease = { if (specificYear > todayJalali.first - 1) specificYear -= 1 },
                                onIncrease = { if (specificYear < todayJalali.first + 5) specificYear += 1 },
                                decreaseTag = "reminder_year_dec",
                                increaseTag = "reminder_year_inc"
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                monthNames.forEachIndexed { index, mName ->
                                    val mNum = index + 1
                                    val active = specificMonth == mNum
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (active) Violet else SurfaceWhite,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { specificMonth = mNum }
                                    ) {
                                        Text(
                                            text = mName,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) SurfaceWhite else Ink,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                            NumberStepperRow(
                                label = "روز ماه",
                                valueText = toPersianDigits(specificDay),
                                onDecrease = { specificDay = if (specificDay <= 1) maxDaysInSpecificMonth else specificDay - 1 },
                                onIncrease = { specificDay = if (specificDay >= maxDaysInSpecificMonth) 1 else specificDay + 1 },
                                decreaseTag = "reminder_sday_dec",
                                increaseTag = "reminder_sday_inc"
                            )
                        }

                        // Time picker row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, tint = Violet, modifier = Modifier.size(18.dp))
                            Text(
                                text = "ساعت ارسال اعلان: ${formatReminderTime(hour, minute)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CompactStepper(
                                label = "ساعت",
                                valueText = toPersianDigits(String.format("%02d", hour)),
                                onDecrease = { hour = if (hour <= 0) 23 else hour - 1 },
                                onIncrease = { hour = if (hour >= 23) 0 else hour + 1 },
                                modifier = Modifier.weight(1f)
                            )
                            CompactStepper(
                                label = "دقیقه",
                                valueText = toPersianDigits(String.format("%02d", minute)),
                                onDecrease = { minute = if (minute < 5) 55 else (minute - 5) },
                                onIncrease = { minute = if (minute >= 55) 0 else (minute + 5) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple(9, 0, "۰۹:۰۰ صبح"),
                                Triple(12, 0, "۱۲:۰۰ ظهر"),
                                Triple(18, 0, "۱۸:۰۰ عصر"),
                                Triple(21, 0, "۲۱:۰۰ شب")
                            ).forEach { (h, m, lbl) ->
                                val active = hour == h && minute == m
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) VioletTint else SurfaceWhite,
                                    border = BorderStroke(1.dp, if (active) Violet else LineColor),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { hour = h; minute = m }
                                ) {
                                    Text(
                                        text = lbl,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Violet else InkSoft,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Linked Category (optional)
                if (categories.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("دسته مرتبط (برای ثبت سریع هزینه هنگام پرداخت)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selectedCategoryId == null) VioletTint else BgPage,
                                border = BorderStroke(1.dp, if (selectedCategoryId == null) Violet else LineColor),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedCategoryId = null }
                            ) {
                                Text(
                                    text = "بدون دسته",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedCategoryId == null) Violet else InkSoft,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                            categories.forEach { cat ->
                                val active = selectedCategoryId == cat.id
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) VioletTint else BgPage,
                                    border = BorderStroke(1.dp, if (active) Violet else LineColor),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedCategoryId = cat.id }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(cat.emoji, fontSize = 14.sp)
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

                // Note
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("یادداشت (اختیاری)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                    JoghdTextField(
                        value = note,
                        onValueChange = { if (it.length <= 200) note = it },
                        placeholder = "مثلاً شماره کارت مقصد یا شناسه قبض",
                        modifier = Modifier.testTag("reminder_note_input")
                    )
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadRed
                    )
                }

                // Primary Save Button
                Button(
                    onClick = {
                        val cleanTitle = title.trim()
                        if (cleanTitle.isEmpty()) {
                            errorMsg = "عنوان یادآور را وارد کن."
                            return@Button
                        }
                        if (parsedAmount == null) {
                            errorMsg = "مبلغ واردشده معتبر نیست."
                            return@Button
                        }
                        val finalDay = if (scheduleType == ReminderScheduleType.MONTHLY) monthlyDay else specificDay
                        val finalDate = if (scheduleType == ReminderScheduleType.SPECIFIC_DATE) specificDateKey else null
                        onSave(
                            existing?.id,
                            cleanTitle,
                            parsedAmount,
                            selectedCategoryId,
                            scheduleType,
                            finalDay,
                            finalDate,
                            hour,
                            minute,
                            existing?.enabled ?: true,
                            note.trim().ifEmpty { null }
                        )
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Violet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("reminder_save_button")
                ) {
                    Text(
                        text = if (existing != null) "ذخیره تغییرات یادآور" else "ثبت و زمان‌بندی اعلان",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                if (existing != null && onDelete != null) {
                    OutlinedButton(
                        onClick = { onDelete(existing.id) },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BadBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("reminder_delete_button")
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = BadRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حذف این یادآور", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BadRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleTypeSegment(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) SurfaceWhite else SegmentedBg)
            .then(
                if (selected) Modifier.border(1.dp, LineColor, RoundedCornerShape(14.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Violet else InkSoft,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (selected) Ink else InkSoft,
            maxLines = 1
        )
    }
}

@Composable
private fun NumberStepperRow(
    label: String,
    valueText: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    decreaseTag: String,
    increaseTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceWhite)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(
                onClick = onDecrease,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(BgPage)
                    .testTag(decreaseTag)
            ) {
                Icon(Icons.Filled.Remove, contentDescription = "کاهش", tint = Ink, modifier = Modifier.size(18.dp))
            }
            Text(
                text = valueText,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Violet
            )
            IconButton(
                onClick = onIncrease,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(VioletTint)
                    .testTag(increaseTag)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "افزایش", tint = Violet, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun CompactStepper(
    label: String,
    valueText: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceWhite)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = InkSoft)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onDecrease,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(BgPage)
            ) {
                Icon(Icons.Filled.Remove, contentDescription = "کاهش $label", tint = Ink, modifier = Modifier.size(16.dp))
            }
            Text(valueText, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
            IconButton(
                onClick = onIncrease,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(VioletTint)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "افزایش $label", tint = Violet, modifier = Modifier.size(16.dp))
            }
        }
    }
}
