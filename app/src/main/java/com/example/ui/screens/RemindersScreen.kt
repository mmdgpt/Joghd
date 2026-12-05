package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.Category
import com.example.model.PaymentReminder
import com.example.model.ReminderScheduleType
import com.example.ui.components.ReminderFormDialog
import com.example.ui.theme.BgPage
import com.example.ui.theme.GoodGreen
import com.example.ui.theme.GoodSoft
import com.example.ui.theme.Ink
import com.example.ui.theme.InkBody
import com.example.ui.theme.InkFaint
import com.example.ui.theme.InkSoft
import com.example.ui.theme.LavenderHeroCenter
import com.example.ui.theme.LavenderHeroEdge
import com.example.ui.theme.LineColor
import com.example.ui.theme.SegmentedAuthBg
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Violet
import com.example.ui.theme.VioletDark
import com.example.ui.theme.VioletTint
import com.example.ui.theme.WarnAmber
import com.example.ui.theme.WarnSoft
import com.example.util.computeNextReminderTriggerMillis
import com.example.util.formatJalaliDateLabel
import com.example.util.formatReminderCountdown
import com.example.util.formatReminderTime
import com.example.util.formatToman
import com.example.util.getCurrentJalaliMonthKey
import com.example.util.getMonthLabel
import com.example.util.toPersianDigits

private enum class ReminderFilter(val label: String) {
    ALL("همه"),
    MONTHLY("ماهانه ثابت"),
    SPECIFIC("تاریخ مشخص")
}

@Composable
fun RemindersScreen(
    reminders: List<PaymentReminder>,
    categories: List<Category>,
    pushEnabled: Boolean,
    hasNotificationPermission: Boolean,
    onBack: () -> Unit,
    onRequestPermission: () -> Unit,
    onEnablePushGlobal: () -> Unit,
    onSaveReminder: (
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
    ) -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit,
    onMarkPaid: (PaymentReminder, Boolean) -> Unit,
    onDeleteReminder: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedFilter by remember { mutableStateOf(ReminderFilter.ALL) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<PaymentReminder?>(null) }
    var confirmingPaidReminder by remember { mutableStateOf<PaymentReminder?>(null) }

    val currentMonthKey = remember { getCurrentJalaliMonthKey() }
    val currentMonthLabel = remember(currentMonthKey) { getMonthLabel(currentMonthKey) }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    val sortedReminders = remember(reminders) {
        reminders.sortedWith(
            compareByDescending<PaymentReminder> { it.enabled }
                .thenBy { computeNextReminderTriggerMillis(it) ?: Long.MAX_VALUE }
        )
    }

    val filteredReminders = remember(sortedReminders, selectedFilter) {
        when (selectedFilter) {
            ReminderFilter.ALL -> sortedReminders
            ReminderFilter.MONTHLY -> sortedReminders.filter { it.scheduleType == ReminderScheduleType.MONTHLY }
            ReminderFilter.SPECIFIC -> sortedReminders.filter { it.scheduleType == ReminderScheduleType.SPECIFIC_DATE }
        }
    }

    val activeCount = reminders.count { it.enabled }
    val monthlyFixedTotal = reminders
        .filter { it.enabled && it.scheduleType == ReminderScheduleType.MONTHLY }
        .sumOf { it.amount }
    val nextUpcoming = remember(sortedReminders) {
        sortedReminders.firstOrNull { it.enabled && computeNextReminderTriggerMillis(it) != null }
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(SurfaceWhite)
                            .testTag("reminders_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "بازگشت",
                            tint = Ink
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "یادآور پرداخت‌ها",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink
                        )
                        Text(
                            text = "اعلان مخارج ثابت ماهانه و تاریخ‌های مشخص",
                            fontSize = 12.sp,
                            color = InkSoft
                        )
                    }
                }
            }

            // Runtime Notification Permission Banner (Android 13+)
            if (!hasNotificationPermission) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = WarnSoft,
                        border = BorderStroke(1.dp, WarnAmber.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.NotificationsOff,
                                    contentDescription = null,
                                    tint = WarnAmber,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "دسترسی اعلان گوشی هنوز فعال نیست",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Ink
                                )
                            }
                            Text(
                                text = "برای اینکه جغد سر ساعت مشخص یادآور قبض‌ها، اقساط و پرداخت‌ها را به‌صورت نوتیفیکیشن نمایش دهد، اجازه ارسال اعلان را فعال کن.",
                                fontSize = 12.sp,
                                color = InkBody,
                                lineHeight = 19.sp
                            )
                            Button(
                                onClick = onRequestPermission,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Violet),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("reminders_request_permission_button")
                            ) {
                                Text("فعال‌سازی دسترسی اعلان‌ها", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            } else if (!pushEnabled) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, LineColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("اعلان‌های جغد خاموش است", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                                Text("برای دریافت نوتیفیکیشن سر موعد، اعلان را روشن کن.", fontSize = 12.sp, color = InkSoft)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onEnablePushGlobal,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Violet),
                                modifier = Modifier.heightIn(min = 44.dp)
                            ) {
                                Text("روشن کردن", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }

            // Summary Hero Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(LavenderHeroCenter, LavenderHeroEdge)
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = SurfaceWhite,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("یادآورهای فعال", fontSize = 11.sp, color = InkSoft)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${toPersianDigits(activeCount)} مورد",
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = VioletDark
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = SurfaceWhite,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("جمع ثابت ماهانه", fontSize = 11.sp, color = InkSoft)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (monthlyFixedTotal > 0L) "${formatToman(monthlyFixedTotal)} ت" else "تعیین‌نشده",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (nextUpcoming != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SurfaceWhite.copy(alpha = 0.85f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = Violet, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "نزدیک‌ترین سررسید: «${nextUpcoming.title}» (${formatReminderCountdown(nextUpcoming)})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { showCreateDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Violet),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("reminders_add_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("افزودن یادآور جدید", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            // Filter Pills
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReminderFilter.entries.forEach { filter ->
                        val active = selectedFilter == filter
                        Surface(
                            shape = CircleShape,
                            color = if (active) Violet else SurfaceWhite,
                            border = BorderStroke(1.dp, if (active) Violet else LineColor),
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .clip(CircleShape)
                                .clickable { selectedFilter = filter }
                                .testTag("reminders_filter_${filter.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = filter.label,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) SurfaceWhite else InkSoft
                                )
                            }
                        }
                    }
                }
            }

            // Empty State or Reminder Cards
            if (filteredReminders.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = SurfaceWhite,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 30.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(VioletTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    tint = Violet,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Text(
                                text = "هنوز یادآوری ثبت نکردی",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink
                            )
                            Text(
                                text = "برای اجاره، قسط وام، شارژ ساختمان یا پرداخت‌های تاریخ‌دار یادآور بساز تا جغد سر موعد با نوتیفیکیشن خبرت کنه.",
                                fontSize = 13.sp,
                                color = InkSoft,
                                textAlign = TextAlign.Center,
                                lineHeight = 21.sp
                            )
                        }
                    }
                }
            } else {
                items(filteredReminders, key = { it.id }) { reminder ->
                    val linkedCat = reminder.categoryId?.let { categoryMap[it] }
                    val isPaidThisMonth = reminder.lastPaidMonth == currentMonthKey
                    ReminderCard(
                        reminder = reminder,
                        linkedCategory = linkedCat,
                        isPaidThisMonth = isPaidThisMonth,
                        currentMonthLabel = currentMonthLabel,
                        onClick = { editingReminder = reminder },
                        onToggleEnabled = { checked -> onToggleEnabled(reminder.id, checked) },
                        onMarkPaidClick = { confirmingPaidReminder = reminder }
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        ReminderFormDialog(
            categories = categories,
            existing = null,
            onClose = { showCreateDialog = false },
            onSave = { existingId, title, amount, catId, type, day, date, hour, minute, enabled, note ->
                onSaveReminder(existingId, title, amount, catId, type, day, date, hour, minute, enabled, note)
                showCreateDialog = false
                if (!hasNotificationPermission) {
                    onRequestPermission()
                }
            }
        )
    }

    val editing = editingReminder
    if (editing != null) {
        ReminderFormDialog(
            categories = categories,
            existing = editing,
            onClose = { editingReminder = null },
            onDelete = { id ->
                onDeleteReminder(id)
                editingReminder = null
            },
            onSave = { existingId, title, amount, catId, type, day, date, hour, minute, enabled, note ->
                onSaveReminder(existingId, title, amount, catId, type, day, date, hour, minute, enabled, note)
                editingReminder = null
            }
        )
    }

    val paidTarget = confirmingPaidReminder
    if (paidTarget != null) {
        MarkReminderPaidDialog(
            reminder = paidTarget,
            canLogExpense = paidTarget.amount > 0L && categories.isNotEmpty(),
            linkedCategoryName = paidTarget.categoryId?.let { categoryMap[it]?.name } ?: categories.firstOrNull()?.name,
            onDismiss = { confirmingPaidReminder = null },
            onConfirm = { logExpense ->
                onMarkPaid(paidTarget, logExpense)
                confirmingPaidReminder = null
            }
        )
    }
}

@Composable
private fun ReminderCard(
    reminder: PaymentReminder,
    linkedCategory: Category?,
    isPaidThisMonth: Boolean,
    currentMonthLabel: String,
    onClick: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onMarkPaidClick: () -> Unit
) {
    val scheduleText = when (reminder.scheduleType) {
        ReminderScheduleType.MONTHLY ->
            "هر ماه روز ${toPersianDigits(reminder.dayOfMonth)} · ساعت ${formatReminderTime(reminder.hour, reminder.minute)}"
        ReminderScheduleType.SPECIFIC_DATE ->
            "${formatJalaliDateLabel(reminder.specificDate)} · ساعت ${formatReminderTime(reminder.hour, reminder.minute)}"
    }
    val countdownText = formatReminderCountdown(reminder)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SurfaceWhite,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("reminder_card_${reminder.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(linkedCategory?.tone?.bgColor ?: VioletTint),
                    contentAlignment = Alignment.Center
                ) {
                    if (linkedCategory != null) {
                        Text(linkedCategory.emoji, fontSize = 22.sp)
                    } else {
                        Icon(
                            imageVector = if (reminder.scheduleType == ReminderScheduleType.MONTHLY) {
                                Icons.Filled.Repeat
                            } else {
                                Icons.Filled.CalendarMonth
                            },
                            contentDescription = null,
                            tint = Violet,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = reminder.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (reminder.enabled) Ink else InkSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = scheduleText,
                        fontSize = 12.sp,
                        color = InkSoft
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Switch(
                    checked = reminder.enabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SurfaceWhite,
                        checkedTrackColor = Violet,
                        uncheckedThumbColor = SurfaceWhite,
                        uncheckedTrackColor = InkFaint
                    ),
                    modifier = Modifier.testTag("reminder_toggle_${reminder.id}")
                )
            }

            if (!reminder.note.isNullOrBlank()) {
                Text(
                    text = reminder.note,
                    fontSize = 12.sp,
                    color = InkBody,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isPaidThisMonth) GoodSoft else if (reminder.enabled) VioletTint else BgPage
                    ) {
                        Text(
                            text = if (isPaidThisMonth) "پرداخت‌شده در $currentMonthLabel" else countdownText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isPaidThisMonth) GoodGreen else if (reminder.enabled) VioletDark else InkSoft,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    if (reminder.amount > 0L) {
                        Text(
                            text = "${formatToman(reminder.amount)} ت",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink
                        )
                    }
                }

                if (!isPaidThisMonth) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GoodSoft,
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onMarkPaidClick)
                            .testTag("reminder_mark_paid_${reminder.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = "ثبت پرداخت",
                                tint = GoodGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "پرداخت شد",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = GoodGreen
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkReminderPaidDialog(
    reminder: PaymentReminder,
    canLogExpense: Boolean,
    linkedCategoryName: String?,
    onDismiss: () -> Unit,
    onConfirm: (logExpense: Boolean) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = SurfaceWhite,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(
                        onClick = onDismiss,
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
                        .background(GoodSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = GoodGreen, modifier = Modifier.size(30.dp))
                }

                Text(
                    text = "ثبت پرداخت «${reminder.title}»",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (canLogExpense) {
                        "می‌خوای مبلغ ${formatToman(reminder.amount)} تومان هم‌زمان به‌عنوان هزینه در دسته «${linkedCategoryName ?: "دسته"}» ثبت بشه؟"
                    } else {
                        "وضعیت این یادآور به‌عنوان پرداخت‌شده ثبت شود؟"
                    },
                    fontSize = 13.sp,
                    color = InkSoft,
                    textAlign = TextAlign.Center,
                    lineHeight = 21.sp
                )

                if (canLogExpense) {
                    Button(
                        onClick = { onConfirm(true) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Violet),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("reminder_paid_and_log_button")
                    ) {
                        Text("بله، در مخارج ماه هم ثبت کن", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                OutlinedButton(
                    onClick = { onConfirm(false) },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, LineColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("reminder_paid_only_button")
                ) {
                    Text(
                        text = if (canLogExpense) "فقط علامت پرداخت‌شده بزن" else "تأیید پرداخت",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SegmentedAuthBg, contentColor = Ink),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                ) {
                    Text("انصراف", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
