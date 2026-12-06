package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Sms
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.OWL_AVATARS
import com.example.model.UserProfile
import com.example.ui.components.JoghdTextField
import com.example.ui.components.OwlAvatar
import com.example.ui.components.OwlAvatarSize
import com.example.ui.theme.BadBorder
import com.example.ui.theme.BadRed
import com.example.ui.theme.BadSoft
import com.example.ui.theme.BgPage
import com.example.ui.theme.GoodGreen
import com.example.ui.theme.GoodSoft
import com.example.ui.theme.Ink
import com.example.ui.theme.InkFaint
import com.example.ui.theme.InkSoft
import com.example.ui.theme.LineColor
import com.example.ui.theme.SegmentedAuthBg
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Violet
import com.example.ui.theme.VioletIconAccent
import com.example.ui.theme.VioletTint
import com.example.ui.theme.WarnAmber
import com.example.ui.theme.WarnSoft
import com.example.util.formatNextEndOfMonthScheduleLabel
import com.example.util.toPersianDigits
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    profile: UserProfile,
    activeReminderCount: Int = 0,
    smsAutoDetectEnabled: Boolean = false,
    hasSmsPermission: Boolean = false,
    isIgnoringBatteryOptimizations: Boolean = true,
    pendingSmsCount: Int = 0,
    endOfMonthReportEnabled: Boolean = true,
    onSaveProfile: suspend (UserProfile) -> Boolean,
    onOpenReminders: () -> Unit,
    onOpenPushIntro: () -> Unit,
    onToggleEndOfMonthReport: (Boolean) -> Unit = {},
    onOpenMonthlyReport: () -> Unit = {},
    onToggleSmsAutoDetect: (Boolean) -> Unit = {},
    onOpenPermissionsSetup: () -> Unit = {},
    onClearAllData: () -> Unit,
    onLogout: () -> Unit,
    onToast: (String, Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()

    var avatarId by remember(profile.avatarId) { mutableStateOf(profile.avatarId) }
    var pushEnabled by remember(profile.pushEnabled) { mutableStateOf(profile.pushEnabled) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var editingNameInput by remember(profile.name) { mutableStateOf(profile.name) }
    var savingName by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "پروفایل",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Ink
                )
            }

            // Card 1: Identity & Inline Name Edit + Cloud Sync status
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = SurfaceWhite,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OwlAvatar(avatarId = avatarId, size = OwlAvatarSize.XL)
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = profile.name,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = {
                                            editingNameInput = profile.name
                                            showEditNameDialog = true
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("profile_edit_name_button")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(VioletTint),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = "ویرایش نام نمایشی",
                                                tint = Violet,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                if (profile.email.isNotBlank()) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = profile.email,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = InkSoft,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(GoodSoft)
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudDone,
                                        contentDescription = null,
                                        tint = GoodGreen,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "همگام‌سازی آنلاین فعال",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoodGreen
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Card 2: 9 Owl Avatars (auto-saves on selection)
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = SurfaceWhite,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp)) {
                        Text("آواتار", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "یه آواتار جغدی انتخاب کن تا در صفحه اصلی و گروه‌های مشترک باهاش دیده بشی.",
                            fontSize = 13.sp,
                            color = InkSoft
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Column(
                            modifier = Modifier
                                .widthIn(max = 270.dp)
                                .align(Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OWL_AVATARS.chunked(3).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { option ->
                                        val active = avatarId == option.id
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(if (active) VioletTint else BgPage)
                                                .then(
                                                    if (active) Modifier.border(2.dp, Ink, RoundedCornerShape(20.dp))
                                                    else Modifier
                                                )
                                                .clickable {
                                                    if (avatarId != option.id) {
                                                        avatarId = option.id
                                                        scope.launch {
                                                            onSaveProfile(profile.copy(avatarId = option.id))
                                                        }
                                                    }
                                                }
                                                .testTag("profile_avatar_${option.id}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            OwlAvatar(avatarId = option.id, size = OwlAvatarSize.LG)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Card 3: Smart Reminders & Notifications
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = SurfaceWhite,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Notification Switch Card
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(BgPage)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(VioletTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Notifications, contentDescription = null, tint = VioletIconAccent)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("یادآور هوشمند جغد", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                                Text(
                                    text = "هشدار نزدیکی به سقف بودجه و یادآوری قبض‌ها",
                                    fontSize = 12.sp,
                                    color = InkSoft
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = pushEnabled,
                                onCheckedChange = { checked ->
                                    pushEnabled = checked
                                    scope.launch {
                                        onSaveProfile(profile.copy(pushEnabled = checked))
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = SurfaceWhite,
                                    checkedTrackColor = Violet,
                                    uncheckedThumbColor = SurfaceWhite,
                                    uncheckedTrackColor = InkFaint
                                ),
                                modifier = Modifier.testTag("profile_push_switch")
                            )
                        }

                        // End-of-Month Smart Report Notification Switch
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(BgPage)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(VioletTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = VioletIconAccent)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("گزارش و اعلان پایان ماه", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                                Text(
                                    text = if (endOfMonthReportEnabled && pushEnabled) {
                                        "روز آخر ماه · نوبت بعدی: ${formatNextEndOfMonthScheduleLabel()}"
                                    } else {
                                        "ارسال تحلیل ولخرجی و گزارش کامل در روز آخر هر ماه"
                                    },
                                    fontSize = 12.sp,
                                    color = InkSoft,
                                    lineHeight = 18.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = endOfMonthReportEnabled && pushEnabled,
                                onCheckedChange = { checked ->
                                    if (checked && !pushEnabled) {
                                        pushEnabled = true
                                        scope.launch {
                                            onSaveProfile(profile.copy(pushEnabled = true))
                                        }
                                    }
                                    onToggleEndOfMonthReport(checked)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = SurfaceWhite,
                                    checkedTrackColor = Violet,
                                    uncheckedThumbColor = SurfaceWhite,
                                    uncheckedTrackColor = InkFaint
                                ),
                                modifier = Modifier.testTag("profile_end_of_month_report_switch")
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenMonthlyReport,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, LineColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("profile_open_monthly_report_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Violet, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "مشاهده گزارش و تحلیل ولخرجی این ماه",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenReminders,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, LineColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("profile_open_reminders_button")
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, tint = Violet, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (activeReminderCount > 0) {
                                    "مدیریت یادآورهای پرداخت (${toPersianDigits(activeReminderCount)} فعال)"
                                } else {
                                    "مدیریت یادآورهای پرداخت و مخارج ثابت"
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink
                            )
                        }

                        Text(
                            text = "مشاهده راهنمای یادآورهای جغد",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Violet,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier
                                .clickable(onClick = onOpenPushIntro)
                                .padding(vertical = 4.dp)
                                .testTag("profile_push_guide_button")
                        )
                    }
                }
            }

            // Card 4: Automatic Bank SMS Detection
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = SurfaceWhite,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(VioletTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Sms, contentDescription = null, tint = VioletIconAccent)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "تشخیص خودکار پیامک بانکی",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Ink
                                )
                                Text(
                                    text = "شناسایی نام بانک، مبلغ و واریز/برداشت با ارسال اعلان برای تعیین علت",
                                    fontSize = 12.sp,
                                    color = InkSoft,
                                    lineHeight = 18.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = smsAutoDetectEnabled && hasSmsPermission,
                                onCheckedChange = onToggleSmsAutoDetect,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = SurfaceWhite,
                                    checkedTrackColor = Violet,
                                    uncheckedThumbColor = SurfaceWhite,
                                    uncheckedTrackColor = InkFaint
                                ),
                                modifier = Modifier.testTag("profile_sms_auto_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (smsAutoDetectEnabled && hasSmsPermission) GoodSoft else WarnSoft
                            ) {
                                Text(
                                    text = if (smsAutoDetectEnabled && hasSmsPermission) {
                                        "دسترسی پیامک فعال"
                                    } else if (!hasSmsPermission) {
                                        "نیاز به دسترسی پیامک"
                                    } else {
                                        "غیرفعال"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (smsAutoDetectEnabled && hasSmsPermission) GoodGreen else WarnAmber,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (isIgnoringBatteryOptimizations) GoodSoft else WarnSoft
                            ) {
                                Text(
                                    text = if (isIgnoringBatteryOptimizations) "باتری آزاد" else "محدودیت باتری",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isIgnoringBatteryOptimizations) GoodGreen else WarnAmber,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            if (pendingSmsCount > 0) {
                                Surface(shape = CircleShape, color = VioletTint) {
                                    Text(
                                        text = "${toPersianDigits(pendingSmsCount)} در انتظار",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Violet,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenPermissionsSetup,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (isIgnoringBatteryOptimizations && hasSmsPermission) LineColor else WarnAmber.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("profile_permissions_setup_button")
                        ) {
                            Icon(
                                Icons.Filled.Notifications,
                                contentDescription = null,
                                tint = if (isIgnoringBatteryOptimizations && hasSmsPermission) Violet else WarnAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "بررسی و تنظیم دسترسی‌های پس‌زمینه و باتری",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink
                            )
                        }
                    }
                }
            }

            // Card 5: Account Management (Clear & Logout)
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = SurfaceWhite,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("حساب کاربری", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Ink)

                        OutlinedButton(
                            onClick = { confirmClear = true },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, BadBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("profile_clear_data_button")
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = BadRed, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("پاک‌سازی مخارج و دسته‌های شخصی", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BadRed)
                        }

                        Button(
                            onClick = onLogout,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BadSoft, contentColor = BadRed),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("profile_logout_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("خروج از حساب گوگل", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }

    // Edit Display Name Dialog
    if (showEditNameDialog) {
        val trimmedName = editingNameInput.trim()
        val canSaveName = !savingName && trimmedName.isNotEmpty()
        Dialog(onDismissRequest = { if (!savingName) showEditNameDialog = false }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = SurfaceWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ویرایش نام نمایشی",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink
                        )
                        IconButton(
                            onClick = { if (!savingName) showEditNameDialog = false },
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(BgPage)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "بستن", tint = Ink)
                        }
                    }

                    Text(
                        text = "این نام در برنامه و گروه‌های مشترک نمایش داده می‌شود.",
                        fontSize = 13.sp,
                        color = InkSoft
                    )

                    JoghdTextField(
                        value = editingNameInput,
                        onValueChange = { if (it.length <= 60) editingNameInput = it },
                        placeholder = "نام نمایشی تو",
                        modifier = Modifier.testTag("profile_edit_name_input")
                    )

                    if (trimmedName.isEmpty()) {
                        Text(
                            text = "نام نمایشی نمی‌تواند خالی باشد.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadRed
                        )
                    }

                    Button(
                        onClick = {
                            if (!canSaveName) return@Button
                            savingName = true
                            scope.launch {
                                val saved = onSaveProfile(profile.copy(name = trimmedName))
                                savingName = false
                                if (saved) {
                                    showEditNameDialog = false
                                }
                            }
                        },
                        enabled = canSaveName,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Violet),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("profile_save_name_button")
                    ) {
                        Text(
                            text = if (savingName) "در حال ذخیره…" else "ذخیره نام",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Button(
                        onClick = { if (!savingName) showEditNameDialog = false },
                        enabled = !savingName,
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

    if (confirmClear) {
        Dialog(onDismissRequest = { confirmClear = false }) {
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
                            onClick = { confirmClear = false },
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
                        text = "همه اطلاعات مالی شخصی پاک بشه؟",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "تمام دسته‌ها، مخارج و فعالیت‌های شخصی شما حذف می‌شوند (گروه‌های مشترک دست‌نخورده می‌مانند).",
                        fontSize = 13.sp,
                        color = InkSoft,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = {
                            confirmClear = false
                            onClearAllData()
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BadRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                    ) {
                        Text("بله، پاک کن", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { confirmClear = false },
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
