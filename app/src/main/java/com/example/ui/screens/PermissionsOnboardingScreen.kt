package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.OwlMascotImage
import com.example.ui.components.ProgressBarRounded
import com.example.ui.theme.BgPage
import com.example.ui.theme.GoodGreen
import com.example.ui.theme.GoodSoft
import com.example.ui.theme.Ink
import com.example.ui.theme.InkBody
import com.example.ui.theme.InkSoft
import com.example.ui.theme.LavenderHeroCenter
import com.example.ui.theme.LavenderHeroEdge
import com.example.ui.theme.LineColor
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Violet
import com.example.ui.theme.VioletTint
import com.example.ui.theme.WarnAmber
import com.example.ui.theme.WarnSoft
import com.example.util.toPersianDigits

object PermissionsOnboardingPrefs {
    private const val PREFS_NAME = "joghd_permissions_onboarding_prefs"
    private const val KEY_COMPLETED = "initial_permissions_setup_completed"

    fun isCompleted(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_COMPLETED, false)
    }

    fun markCompleted(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_COMPLETED, true).apply()
    }
}

@Composable
fun PermissionsOnboardingScreen(
    hasNotificationPermission: Boolean,
    hasSmsPermissions: Boolean,
    isIgnoringBatteryOptimizations: Boolean,
    isRevisitMode: Boolean = false,
    onRequestNotificationPermission: () -> Unit,
    onRequestSmsPermissions: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onRequestNextMissing: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onComplete: () -> Unit
) {
    if (isRevisitMode) {
        BackHandler(onBack = onComplete)
    }

    val grantedCount = listOf(
        hasNotificationPermission,
        hasSmsPermissions,
        isIgnoringBatteryOptimizations
    ).count { it }
    val allGranted = grantedCount == 3
    val progress = grantedCount / 3f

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
            if (isRevisitMode) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onComplete,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(SurfaceWhite)
                                .testTag("permissions_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "بازگشت",
                                tint = Ink
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "دسترسی‌های لازم جغد",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink
                            )
                            Text(
                                text = "بررسی و تکمیل دسترسی‌های پس‌زمینه و پیامک",
                                fontSize = 12.sp,
                                color = InkSoft
                            )
                        }
                    }
                }
            }

            // Hero Header Card
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = SurfaceWhite,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(LavenderHeroCenter, LavenderHeroEdge, SurfaceWhite)
                                )
                            )
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OwlMascotImage(
                            drawableRes = if (allGranted) R.drawable.owl_settled else R.drawable.owl_healthy,
                            contentDescription = "نماد جغد",
                            modifier = Modifier.size(86.dp)
                        )
                        Text(
                            text = if (allGranted) "همه دسترسی‌ها آماده است!" else "تنظیم دسترسی‌های لازم جغد",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "برای اینکه جغد حتی هنگام بسته بودن برنامه، پیامک‌های واریز و برداشت بانکی و یادآورهای پرداخت را بدون خطا شناسایی و اعلام کند، این ۳ دسترسی را فعال کن:",
                            fontSize = 13.sp,
                            color = InkBody,
                            lineHeight = 21.sp,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "پیشرفت راه‌اندازی",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkSoft
                            )
                            Text(
                                text = "${toPersianDigits(grantedCount)} از ۳ فعال شده",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (allGranted) GoodGreen else Violet
                            )
                        }
                        ProgressBarRounded(
                            percent = (progress * 100f).toInt(),
                            barColor = if (allGranted) GoodGreen else Violet,
                            heightDp = 9
                        )
                    }
                }
            }

            // Step 1: Notifications
            item {
                PermissionStepCard(
                    stepNumber = 1,
                    title = "دسترسی ارسال اعلان (Notification)",
                    description = "برای نمایش اعلان فوری هنگام آمدن پیامک واریز یا برداشت بانکی و اعلام یادآور مخارج ثابت سر وقت.",
                    icon = Icons.Filled.NotificationsActive,
                    isGranted = hasNotificationPermission,
                    actionLabel = "فعال‌سازی اعلان‌ها",
                    grantedLabel = "فعال شد",
                    buttonTestTag = "perm_step_notification_button",
                    onAction = onRequestNotificationPermission
                )
            }

            // Step 2: Bank SMS
            item {
                PermissionStepCard(
                    stepNumber = 2,
                    title = "دسترسی پیامک‌های بانکی (SMS)",
                    description = "برای خواندن و شناسایی خودکار نام بانک، مبلغ و نوع تراکنش؛ حتی پیامک‌هایی که وقتی برنامه بسته بوده دریافت شده‌اند.",
                    icon = Icons.Filled.Sms,
                    isGranted = hasSmsPermissions,
                    actionLabel = "اجازه دسترسی پیامک",
                    grantedLabel = "فعال شد",
                    buttonTestTag = "perm_step_sms_button",
                    onAction = onRequestSmsPermissions
                )
            }

            // Step 3: Battery Optimization Exemption
            item {
                PermissionStepCard(
                    stepNumber = 3,
                    title = "لغو محدودیت مصرف باتری در پس‌زمینه",
                    description = "مهم‌ترین مرحله برای عملکرد وقتی برنامه بسته است! با انتخاب «مجاز / بدون محدودیت»، سیستم اندروید جلوی شناسایی پیامک بانکی را نمی‌گیرد.",
                    icon = Icons.Filled.BatteryChargingFull,
                    isGranted = isIgnoringBatteryOptimizations,
                    actionLabel = "آزادسازی محدودیت باتری",
                    grantedLabel = "بدون محدودیت",
                    buttonTestTag = "perm_step_battery_button",
                    onAction = onRequestBatteryExemption
                )
            }

            // OEM Autostart / Background Tip Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, LineColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(WarnSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = WarnAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "نکته مهم برای شیائومی، سامسونگ و هواوی",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Ink
                                )
                                Text(
                                    text = "در این گوشی‌ها برای عملکرد ۱۰۰٪ هنگام بسته بودن برنامه، گزینه «شروع خودکار (Autostart)» و «اجازه فعالیت پس‌زمینه» را نیز در تنظیمات برنامه فعال کنید.",
                                    fontSize = 12.sp,
                                    color = InkSoft,
                                    lineHeight = 19.sp
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenAppSettings,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, LineColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("perm_open_app_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = null,
                                tint = Violet,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "باز کردن صفحه تنظیمات برنامه",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Ink
                            )
                        }
                    }
                }
            }

            // Bottom Primary Action Area
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!allGranted) {
                        Button(
                            onClick = onRequestNextMissing,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Violet),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("perm_grant_next_button")
                        ) {
                            Text(
                                text = "اعطای دسترسی‌های باقی‌مانده",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        TextButton(
                            onClick = onComplete,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("perm_skip_for_now_button")
                        ) {
                            Text(
                                text = if (isRevisitMode) "بازگشت به پروفایل" else "فعلاً رد کردن و ورود به برنامه",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkSoft
                            )
                        }
                    } else {
                        Button(
                            onClick = onComplete,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GoodGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("perm_continue_all_granted_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = SurfaceWhite,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isRevisitMode) "تکمیل شد · بازگشت به پروفایل" else "ادامه و شروع استفاده از جغد",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionStepCard(
    stepNumber: Int,
    title: String,
    description: String,
    icon: ImageVector,
    isGranted: Boolean,
    actionLabel: String,
    grantedLabel: String,
    buttonTestTag: String,
    onAction: () -> Unit
) {
    val accentBg: Color = if (isGranted) GoodSoft else VioletTint
    val accentFg: Color = if (isGranted) GoodGreen else Violet

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SurfaceWhite,
        border = BorderStroke(
            width = 1.dp,
            color = if (isGranted) GoodGreen.copy(alpha = 0.28f) else LineColor
        ),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(accentBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isGranted) Icons.Filled.CheckCircle else icon,
                        contentDescription = null,
                        tint = accentFg,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "مرحله ${toPersianDigits(stepNumber)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentFg
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (isGranted) GoodSoft else WarnSoft
                        ) {
                            Text(
                                text = if (isGranted) grantedLabel else "لازم",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isGranted) GoodGreen else WarnAmber,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink
                    )
                    Text(
                        text = description,
                        fontSize = 12.sp,
                        color = InkSoft,
                        lineHeight = 19.sp
                    )
                }
            }

            if (!isGranted) {
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Violet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(buttonTestTag)
                ) {
                    Text(
                        text = actionLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}
