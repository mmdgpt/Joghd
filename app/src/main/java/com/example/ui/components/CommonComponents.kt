package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TabPage
import com.example.ui.theme.BadRed
import com.example.ui.theme.BadRedToast
import com.example.ui.theme.GoodGreenMint
import com.example.ui.theme.Ink
import com.example.ui.theme.InkFaint
import com.example.ui.theme.InkSoft
import com.example.ui.theme.InputBg
import com.example.ui.theme.LineColor
import com.example.ui.theme.SegmentedBg
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.VazirmatnFontFamily
import com.example.ui.theme.Violet
import com.example.util.numberToPersianTomanWords
import com.example.util.parseAmountInput
import com.example.util.sanitizeAmountDigits
import com.example.util.toEnglishDigits
import com.example.util.toPersianDigits
import com.example.viewmodel.ToastMessage

@Composable
fun JoghdBottomNav(
    activePage: TabPage,
    onSelectPage: (TabPage) -> Unit,
    modifier: Modifier = Modifier
) {
    data class NavEntry(
        val page: TabPage,
        val label: String,
        val selectedIcon: ImageVector,
        val unselectedIcon: ImageVector,
        val tag: String
    )

    val items = listOf(
        NavEntry(TabPage.HOME, "خانه", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
        NavEntry(TabPage.GROUPS, "گروه‌ها", Icons.Filled.Groups, Icons.Outlined.Groups, "nav_groups"),
        NavEntry(TabPage.CATEGORIES, "دسته‌ها", Icons.Filled.GridView, Icons.Outlined.GridView, "nav_categories"),
        NavEntry(TabPage.ACTIVITY, "فعالیت‌ها", Icons.Filled.Schedule, Icons.Outlined.Schedule, "nav_activity"),
        NavEntry(TabPage.PROFILE, "پروفایل", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = Color(0x221B2A4E),
                    spotColor = Color(0x221B2A4E)
                ),
            shape = CircleShape,
            color = SurfaceWhite
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items.forEach { entry ->
                    val isActive = activePage == entry.page
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .clip(CircleShape)
                            .background(if (isActive) Violet else Color.Transparent)
                            .clickable { onSelectPage(entry.page) }
                            .testTag(entry.tag)
                            .padding(vertical = 6.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isActive) entry.selectedIcon else entry.unselectedIcon,
                            contentDescription = entry.label,
                            tint = if (isActive) SurfaceWhite else InkSoft,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = entry.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isActive) SurfaceWhite else InkSoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun <T> SegmentedTabs(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = SegmentedBg
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(containerColor)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .then(
                        if (isSelected) {
                            Modifier
                                .shadow(2.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x1C1B2A4E))
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceWhite)
                        } else {
                            Modifier.clip(RoundedCornerShape(14.dp))
                        }
                    )
                    .clickable { onSelect(value) }
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                    color = if (isSelected) Ink else InkSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun JoghdTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isLtr: Boolean = false,
    isError: Boolean = false,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    textStyle: TextStyle = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        color = Ink
    )
) {
    val direction = if (isLtr) LayoutDirection.Ltr else LayoutDirection.Rtl
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier.fillMaxWidth(),
            readOnly = readOnly,
            singleLine = singleLine,
            minLines = minLines,
            isError = isError,
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            trailingIcon = trailingIcon,
            leadingIcon = leadingIcon,
            textStyle = textStyle.copy(
                textAlign = if (isLtr) TextAlign.Left else TextAlign.Right
            ),
            placeholder = {
                Text(
                    text = placeholder,
                    style = textStyle.copy(color = InkFaint, fontWeight = FontWeight.Normal),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = if (readOnly) Color(0xFFF4F5FA) else SurfaceWhite,
                unfocusedContainerColor = if (readOnly) Color(0xFFF4F5FA) else InputBg,
                errorContainerColor = SurfaceWhite,
                focusedBorderColor = Violet,
                unfocusedBorderColor = LineColor,
                errorBorderColor = BadRed,
                cursorColor = Violet
            )
        )
    }
}

/**
 * Formats a digit-only numeric string visually with Persian digits and thousand separators (٬)
 * while maintaining exact cursor & selection offset mapping in both directions.
 */
object ThousandSeparatorVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }
        val ascii = toEnglishDigits(raw)
        if (!ascii.all { it in '0'..'9' }) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val n = ascii.length
        val sb = StringBuilder(n + n / 3)
        val origToTrans = IntArray(n + 1)
        val transToOrigList = ArrayList<Int>(n + n / 3 + 1)

        for (i in 0 until n) {
            if (i > 0 && (n - i) % 3 == 0) {
                sb.append('٬')
                transToOrigList.add(i)
            }
            origToTrans[i] = sb.length
            sb.append(toPersianDigits(ascii[i].toString()))
            transToOrigList.add(i)
        }
        origToTrans[n] = sb.length
        transToOrigList.add(n)

        val transformed = sb.toString()
        val transLen = transformed.length

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                origToTrans[offset.coerceIn(0, n)]

            override fun transformedToOriginal(offset: Int): Int =
                transToOrigList[offset.coerceIn(0, transLen)]
        }

        return TransformedText(AnnotatedString(transformed), offsetMapping)
    }
}

@Composable
fun JoghdAmountField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    wordsColor: Color = Violet,
    wordsPrefix: String = "",
    wordsSuffix: String = "",
    errorText: String? = null,
    textStyle: TextStyle = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = Ink
    )
) {
    val parsed = parseAmountInput(value)
    Column(modifier = Modifier.fillMaxWidth()) {
        JoghdTextField(
            value = value,
            onValueChange = { raw -> onValueChange(sanitizeAmountDigits(raw)) },
            placeholder = placeholder,
            isLtr = true,
            isError = isError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            visualTransformation = ThousandSeparatorVisualTransformation,
            textStyle = textStyle,
            modifier = modifier
        )
        if (!errorText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = BadRed,
                lineHeight = 18.sp
            )
        } else if (parsed != null && parsed > 0L) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = buildString {
                    if (wordsPrefix.isNotEmpty()) append(wordsPrefix)
                    append(numberToPersianTomanWords(parsed))
                    if (wordsSuffix.isNotEmpty()) append(wordsSuffix)
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = wordsColor,
                lineHeight = 19.sp
            )
        }
    }
}

@Composable
fun ToastBanner(
    toast: ToastMessage?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = toast != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        toast?.let { msg ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (msg.isError) BadRedToast else Ink,
                shadowElevation = 10.dp,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (msg.isError) Icons.Filled.Error else Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = if (msg.isError) SurfaceWhite else GoodGreenMint,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = msg.message,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = SurfaceWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun ProgressBarRounded(
    percent: Int,
    barColor: Color,
    trackColor: Color = Color(0xFFECEEF5),
    heightDp: Int = 8,
    modifier: Modifier = Modifier
) {
    val fraction = (percent.coerceIn(0, 100)) / 100f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(heightDp.dp)
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
    }
}
