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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.ui.components.JoghdTextField
import com.example.ui.components.OwlMascotImage
import com.example.ui.components.SegmentedTabs
import com.example.ui.theme.BadRed
import com.example.ui.theme.BgPage
import com.example.ui.theme.Ink
import com.example.ui.theme.InkBody
import com.example.ui.theme.InkSoft
import com.example.ui.theme.LavenderSplashEdge
import com.example.ui.theme.SegmentedAuthBg
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Violet
import com.example.ui.theme.VioletBright
import com.example.util.getPasswordStrength
import kotlinx.coroutines.launch

private enum class AuthMode { LOGIN, SIGNUP }
private enum class LegalDoc { TERMS, PRIVACY }

@Composable
fun AuthScreen(
    onRegister: suspend (username: String, password: String, displayName: String) -> String?,
    onLogin: suspend (username: String, password: String) -> String?
) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(AuthMode.SIGNUP) }
    var displayName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var legalDoc by remember { mutableStateOf<LegalDoc?>(null) }

    val strength = remember(password) { getPasswordStrength(password) }

    fun switchMode(next: AuthMode) {
        mode = next
        error = ""
        password = ""
        confirmPassword = ""
    }

    fun submit() {
        if (busy) return
        val cleanUser = username.trim()
        if (mode == AuthMode.SIGNUP) {
            if (displayName.trim().length < 2) {
                error = "لطفاً نام نمایشی خودت رو (حداقل ۲ حرف) وارد کن."
                return
            }
            if (!Regex("^[a-zA-Z0-9._-]{3,30}$").matches(cleanUser)) {
                error = "نام کاربری باید ۳ تا ۳۰ کاراکتر انگلیسی، عدد، نقطه یا خط تیره باشد."
                return
            }
            if (password.length < 6) {
                error = "رمز عبور باید حداقل ۶ کاراکتر باشد."
                return
            }
            if (password != confirmPassword) {
                error = "رمز عبور و تکرار آن یکسان نیستند."
                return
            }
        } else {
            if (cleanUser.isEmpty() || password.isEmpty()) {
                error = "نام کاربری و رمز عبور را وارد کن."
                return
            }
        }

        busy = true
        error = ""
        scope.launch {
            val errMsg = if (mode == AuthMode.SIGNUP) {
                onRegister(cleanUser, password, displayName.trim())
            } else {
                onLogin(cleanUser, password)
            }
            if (errMsg != null) {
                error = errMsg
            }
            busy = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPage)
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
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
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                SegmentedTabs(
                    options = listOf(AuthMode.LOGIN to "ورود", AuthMode.SIGNUP to "ثبت‌نام"),
                    selected = mode,
                    onSelect = ::switchMode,
                    containerColor = SegmentedAuthBg,
                    modifier = Modifier.testTag("auth_mode_tabs")
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Heading & Owl Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (mode == AuthMode.SIGNUP) "به جغد خوش اومدی" else "برگشتت مبارک!",
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (mode == AuthMode.SIGNUP) {
                                "حساب شخصی خودت رو بساز تا مخارج ماهانه‌ت همیشه مرتب و امن بمونه."
                            } else {
                                "نام کاربری و رمز عبورت رو بزن تا وارد حساب دخل‌وخرجت بشی."
                            },
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = InkSoft
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(LavenderSplashEdge),
                        contentAlignment = Alignment.Center
                    ) {
                        OwlMascotImage(
                            drawableRes = R.drawable.owl_splash,
                            contentDescription = "جغد",
                            radialFeather = true,
                            modifier = Modifier.size(62.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (mode == AuthMode.SIGNUP) {
                    Text(
                        text = "نام نمایشی",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    JoghdTextField(
                        value = displayName,
                        onValueChange = {
                            if (it.length <= 60) {
                                displayName = it
                                if (error.isNotEmpty()) error = ""
                            }
                        },
                        placeholder = "مثلاً علی یا سارا",
                        modifier = Modifier.testTag("auth_display_name_input")
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                Text(
                    text = "نام کاربری",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )
                Spacer(modifier = Modifier.height(6.dp))
                JoghdTextField(
                    value = username,
                    onValueChange = {
                        if (it.length <= 30) {
                            username = it
                            if (error.isNotEmpty()) error = ""
                        }
                    },
                    placeholder = "username",
                    isLtr = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    modifier = Modifier.testTag("auth_username_input")
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "رمز عبور",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )
                Spacer(modifier = Modifier.height(6.dp))
                JoghdTextField(
                    value = password,
                    onValueChange = {
                        if (it.length <= 128) {
                            password = it
                            if (error.isNotEmpty()) error = ""
                        }
                    },
                    placeholder = "••••••••",
                    isLtr = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showPassword) "مخفی کردن رمز عبور" else "نمایش رمز عبور",
                                tint = InkSoft
                            )
                        }
                    },
                    modifier = Modifier.testTag("auth_password_input")
                )

                if (mode == AuthMode.SIGNUP && password.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            (1..3).forEach { idx ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (strength.level >= idx) Color(strength.colorHex)
                                            else Color(0xFFE6E9F2)
                                        )
                                )
                            }
                        }
                        Text(
                            text = "امنیت: ${strength.label}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(strength.colorHex)
                        )
                    }
                }

                if (mode == AuthMode.SIGNUP) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "تکرار رمز عبور",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    JoghdTextField(
                        value = confirmPassword,
                        onValueChange = {
                            if (it.length <= 128) {
                                confirmPassword = it
                                if (error.isNotEmpty()) error = ""
                            }
                        },
                        placeholder = "••••••••",
                        isLtr = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier.testTag("auth_confirm_password_input")
                    )
                }

                if (error.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = error,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadRed,
                        lineHeight = 20.sp
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = ::submit,
                    enabled = !busy,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VioletBright,
                        contentColor = SurfaceWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("auth_submit_button")
                ) {
                    Text(
                        text = when {
                            busy && mode == AuthMode.SIGNUP -> "در حال ساخت حساب…"
                            busy -> "در حال ورود…"
                            mode == AuthMode.SIGNUP -> "ساخت حساب کاربری"
                            else -> "ورود به حساب"
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (mode == AuthMode.SIGNUP) "قبلاً حساب ساختی؟ " else "هنوز حساب نداری؟ ",
                        fontSize = 13.sp,
                        color = InkSoft
                    )
                    Text(
                        text = if (mode == AuthMode.SIGNUP) "ورود به حساب" else "ساخت حساب جدید",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Violet,
                        modifier = Modifier
                            .clickable {
                                switchMode(if (mode == AuthMode.SIGNUP) AuthMode.LOGIN else AuthMode.SIGNUP)
                            }
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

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
                    Text(text = " جغد رو می‌پذیری. مبارکه!", fontSize = 11.sp, color = InkSoft)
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
                            "جغد یک ابزار شخصی برای مدیریت مخارج ماهانه، بودجه‌بندی و ثبت هزینه‌های روزمره است. تمام اطلاعات ثبت‌شده مختص حساب کاربری شماست و هر زمان می‌توانید از آن‌ها پشتیبان بگیرید یا پاک کنید."
                        } else {
                            "رمز عبور شما به‌صورت رمزنگاری‌شده ذخیره می‌شود و داده‌های مالی هر کاربر کاملاً ایزوله و فقط با نشست معتبر همان کاربر در دسترس است."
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
