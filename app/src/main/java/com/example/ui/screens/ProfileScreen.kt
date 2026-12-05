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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.example.ui.theme.NavyCardSubtext
import com.example.ui.theme.SegmentedAuthBg
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Violet
import com.example.ui.theme.VioletIconAccent
import com.example.ui.theme.VioletTint
import com.example.ui.theme.WarnAmber
import com.example.ui.theme.WarnSoft
import com.example.util.detectIranBank
import com.example.util.formatCardNumber
import com.example.util.formatToman
import com.example.util.isValidLuhnCard
import com.example.util.normalizeCardNumber
import com.example.util.parseAmountInput
import com.example.util.toPersianDigits
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    profile: UserProfile,
    activeReminderCount: Int = 0,
    smsAutoDetectEnabled: Boolean = false,
    hasSmsPermission: Boolean = false,
    isIgnoringBatteryOptimizations: Boolean = true,
    pendingSmsCount: Int = 0,
    onSaveProfile: suspend (UserProfile) -> Boolean,
    onOpenReminders: () -> Unit,
    onOpenPushIntro: () -> Unit,
    onToggleSmsAutoDetect: (Boolean) -> Unit = {},
    onOpenTestBankSms: () -> Unit = {},
    onOpenPermissionsSetup: () -> Unit = {},
    onClearAllData: () -> Unit,
    onLogout: () -> Unit,
    onToast: (String, Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var name by remember(profile.name) { mutableStateOf(profile.name) }
    var avatarId by remember(profile.avatarId) { mutableStateOf(profile.avatarId) }
    var monthlyBudgetText by remember(profile.monthlyBudget) {
        mutableStateOf(if (profile.monthlyBudget > 0L) toPersianDigits(profile.monthlyBudget) else "")
    }
    var cardInput by remember(profile.card) {
        mutableStateOf(if (profile.card.isNotEmpty()) formatCardNumber(profile.card, true) else "")
    }
    var pushEnabled by remember(profile.pushEnabled) { mutableStateOf(profile.pushEnabled) }
    var savingProfile by remember { mutableStateOf(false) }
    var copiedCard by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    val normalizedCard = normalizeCardNumber(cardInput)
    val detectedBank = detectIranBank(normalizedCard)
    val savedBank = detectIranBank(profile.card)
    val cardInvalid = normalizedCard.length == 16 && !isValidLuhnCard(normalizedCard)
    val cardIncomplete = normalizedCard.isNotEmpty() && normalizedCard.length < 16

    val parsedBudget = if (monthlyBudgetText.trim().isEmpty()) 0L else parseAmountInput(monthlyBudgetText)
    val budgetInvalid = parsedBudget == null || parsedBudget < 0L

    val canSave = !savingProfile &&
        name.trim().isNotEmpty() &&
        !cardInvalid &&
        !cardIncomplete &&
        !budgetInvalid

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

            // Card 1: Identity & Cloud Sync status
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
                                Text(
                                    text = profile.name,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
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

            // Card 2: 9 Owl Avatars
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
                                                .clickable { avatarId = option.id }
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

            // Card 3: Profile Form + Monthly Budget + Bank Card + Push Switch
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
                        Column {
                            Text("اسمی که در برنامه و گروه‌ها دیده می‌شی", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                            Spacer(modifier = Modifier.height(6.dp))
                            JoghdTextField(
                                value = name,
                                onValueChange = { if (it.length <= 60) name = it },
                                placeholder = "نام تو",
                                modifier = Modifier.testTag("profile_name_input")
                            )
                        }

                        Column {
                            Text("سقف بودجه کل ماهانه (تومان)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                            Spacer(modifier = Modifier.height(6.dp))
                            JoghdTextField(
                                value = monthlyBudgetText,
                                onValueChange = { monthlyBudgetText = it },
                                placeholder = "مثلاً ۱۵,۰۰۰,۰۰۰",
                                isLtr = true,
                                isError = budgetInvalid,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.testTag("profile_budget_input")
                            )
                            if (!budgetInvalid && (parsedBudget ?: 0L) > 0L) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "معادل ${formatToman(parsedBudget!!)} تومان در ماه",
                                    fontSize = 11.sp,
                                    color = InkSoft
                                )
                            } else if (budgetInvalid) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "مبلغ بودجه را با عدد صحیح وارد کن.",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BadRed
                                )
                            }
                        }

                        Column {
                            Text("شماره کارت بانکی (اختیاری)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                            Spacer(modifier = Modifier.height(6.dp))
                            JoghdTextField(
                                value = cardInput,
                                onValueChange = { cardInput = formatCardNumber(it, true) },
                                placeholder = "۱۲۳۴ ۵۶۷۸ ۹۰۱۲ ۳۴۵۶",
                                isLtr = true,
                                isError = cardInvalid,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.testTag("profile_card_input")
                            )

                            if (normalizedCard.length >= 6) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(BgPage)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(detectedBank?.let { Color(it.bgHex) } ?: SurfaceWhite),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (detectedBank != null) {
                                            Text(
                                                text = detectedBank.shortName,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(detectedBank.colorHex),
                                                maxLines = 1
                                            )
                                        } else {
                                            Icon(Icons.Filled.CreditCard, contentDescription = null, tint = InkSoft, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = detectedBank?.name ?: "بانک شناسایی نشد",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Ink
                                        )
                                        Text(
                                            text = when {
                                                cardInvalid -> "ارقام شماره کارت معتبر نیست"
                                                cardIncomplete -> "شماره کارت باید ۱۶ رقم باشد"
                                                else -> "شماره کارت معتبر است"
                                            },
                                            fontSize = 11.sp,
                                            color = InkSoft
                                        )
                                    }
                                }
                            }

                            if (cardInvalid) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "شماره کارت معتبر نیست؛ ارقام را دوباره بررسی کن.",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BadRed
                                )
                            }
                        }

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
                                onCheckedChange = { pushEnabled = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = SurfaceWhite,
                                    checkedTrackColor = Violet,
                                    uncheckedThumbColor = SurfaceWhite,
                                    uncheckedTrackColor = InkFaint
                                ),
                                modifier = Modifier.testTag("profile_push_switch")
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

                        Button(
                            onClick = {
                                if (!canSave) return@Button
                                savingProfile = true
                                scope.launch {
                                    onSaveProfile(
                                        profile.copy(
                                            name = name.trim(),
                                            avatarId = avatarId,
                                            monthlyBudget = parsedBudget ?: 0L,
                                            card = normalizedCard,
                                            pushEnabled = pushEnabled
                                        )
                                    )
                                    savingProfile = false
                                }
                            },
                            enabled = canSave,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Violet),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("profile_save_button")
                        ) {
                            Text(
                                text = if (savingProfile) "در حال ذخیره…" else "ذخیره تغییرات",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // Card 3.5: Automatic Bank SMS Detection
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

                        OutlinedButton(
                            onClick = onOpenTestBankSms,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, LineColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("profile_test_bank_sms_button")
                        ) {
                            Icon(Icons.Filled.Sms, contentDescription = null, tint = Violet, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "آزمایش شناسایی پیامک بانکی",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink
                            )
                        }
                    }
                }
            }

            // Card 4: Saved Navy Bank Card
            if (profile.card.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = SurfaceWhite,
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp)) {
                            Text("کارت ثبت‌شده", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                            Spacer(modifier = Modifier.height(12.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 112.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Ink)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(SurfaceWhite),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = savedBank?.shortName ?: "بانک",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = savedBank?.let { Color(it.colorHex) } ?: Ink
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = savedBank?.name ?: "کارت بانکی",
                                        fontSize = 13.sp,
                                        color = NavyCardSubtext
                                    )
                                }
                                Spacer(modifier = Modifier.height(18.dp))
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = formatCardNumber(profile.card, true),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SurfaceWhite,
                                        letterSpacing = 2.sp,
                                        modifier = Modifier.fillMaxWidth(),
                                        textAlign = TextAlign.Left
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    clipboard.setText(AnnotatedString(profile.card))
                                    copiedCard = true
                                    onToast("شماره کارت کپی شد.", false)
                                    scope.launch {
                                        delay(2000L)
                                        copiedCard = false
                                    }
                                },
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Violet),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                            ) {
                                Icon(
                                    if (copiedCard) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (copiedCard) "شماره کارت کپی شد" else "کپی شماره کارت",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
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
