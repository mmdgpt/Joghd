package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.ui.components.OwlMascotImage
import com.example.ui.theme.BadRed
import com.example.ui.theme.BadSoft
import com.example.ui.theme.BgPage
import com.example.ui.theme.Ink
import com.example.ui.theme.InkBody
import com.example.ui.theme.InkSoft
import com.example.ui.theme.LavenderSplashEdge
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Violet
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletTint

private enum class LegalDoc { TERMS, PRIVACY }

@Composable
fun AuthScreen(
    isLoading: Boolean,
    errorMessage: String?,
    pendingInviteCode: String?,
    onGoogleSignInClick: () -> Unit
) {
    var legalDoc by remember { mutableStateOf<LegalDoc?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPage)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = SurfaceWhite,
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(RoundedCornerShape(30.dp))
                        .background(LavenderSplashEdge),
                    contentAlignment = Alignment.Center
                ) {
                    OwlMascotImage(
                        drawableRes = R.drawable.owl_splash,
                        contentDescription = "کاراکتر جغد",
                        radialFeather = true,
                        modifier = Modifier.size(110.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "به جغد خوش اومدی",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    color = Ink,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "با حساب گوگل وارد شو تا مخارج شخصی و گروه‌های مشترکت به‌صورت آنلاین و لحظه‌ای همگام‌سازی بشن.",
                    fontSize = 13.sp,
                    lineHeight = 22.sp,
                    color = InkSoft,
                    textAlign = TextAlign.Center
                )

                if (!pendingInviteCode.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(VioletTint)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Link,
                            contentDescription = null,
                            tint = Violet,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "دعوت‌نامه گروه مشترک آماده است! بعد از ورود، مستقیم عضو گروه می‌شی.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Violet,
                            lineHeight = 19.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AuthFeatureRow(
                        icon = Icons.Filled.CloudDone,
                        title = "همگام‌سازی آنلاین و امن",
                        subtitle = "اطلاعاتت همیشه در فضای ابری ذخیره و در دسترسه"
                    )
                    AuthFeatureRow(
                        icon = Icons.Filled.Groups,
                        title = "گروه‌های مشترک با درآمد و مخارج هم‌زمان",
                        subtitle = "گروه بساز و با لینک دعوت، خانواده یا دوستانت رو اضافه کن"
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(BadSoft)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = errorMessage,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BadRed,
                            lineHeight = 20.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = onGoogleSignInClick,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VioletBright,
                        contentColor = SurfaceWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = SurfaceWhite,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "در حال ورود با گوگل…",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.AccountCircle,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "ورود با حساب گوگل",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "با ورودت ", fontSize = 11.sp, color = InkSoft)
                    Text(
                        text = "قوانین",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clickable { legalDoc = LegalDoc.TERMS }
                            .padding(horizontal = 2.dp, vertical = 4.dp)
                    )
                    Text(text = " و ", fontSize = 11.sp, color = InkSoft)
                    Text(
                        text = "حریم خصوصی",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clickable { legalDoc = LegalDoc.PRIVACY }
                            .padding(horizontal = 2.dp, vertical = 4.dp)
                    )
                    Text(text = " جغد رو می‌پذیری.", fontSize = 11.sp, color = InkSoft)
                }
            }
        }
    }

    legalDoc?.let { doc ->
        Dialog(onDismissRequest = { legalDoc = null }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = SurfaceWhite,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (doc == LegalDoc.TERMS) "قوانین استفاده از جغد" else "حریم خصوصی جغد",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink
                        )
                        IconButton(
                            onClick = { legalDoc = null },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(BgPage)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "بستن", tint = Ink)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (doc == LegalDoc.TERMS) {
                            "جغد یک ابزار آنلاین برای مدیریت بودجه و مخارج ماهانه شخصی و گروهی است. می‌توانید گروه‌های مشترک بسازید و با لینک دعوت، درآمد و هزینه‌ها را با اعضای گروه به‌صورت لحظه‌ای مدیریت کنید."
                        } else {
                            "ورود شما از طریق احراز هویت امن گوگل انجام می‌شود. اطلاعات مالی شخصی شما کاملاً خصوصی است و اطلاعات هر گروه مشترک فقط برای اعضای تاییدشده همان گروه قابل مشاهده است."
                        },
                        fontSize = 13.sp,
                        lineHeight = 24.sp,
                        color = InkBody
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = { legalDoc = null },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Violet),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("متوجه شدم", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(BgPage)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(VioletTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Violet,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Ink
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = InkSoft,
                lineHeight = 18.sp
            )
        }
    }
}
