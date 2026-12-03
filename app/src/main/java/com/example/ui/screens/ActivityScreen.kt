package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ActivityIconType
import com.example.model.ActivityItem
import com.example.model.ActivityStatus
import com.example.model.Category
import com.example.ui.components.JoghdTextField
import com.example.ui.components.OwlMascotImage
import com.example.ui.components.SegmentedTabs
import com.example.ui.theme.BadRed
import com.example.ui.theme.BadSoft
import com.example.ui.theme.BgPage
import com.example.ui.theme.CategoryBlueBg
import com.example.ui.theme.CategoryBlueFg
import com.example.ui.theme.DividerSoft
import com.example.ui.theme.GoodGreen
import com.example.ui.theme.GoodIcon
import com.example.ui.theme.GoodSoft
import com.example.ui.theme.Ink
import com.example.ui.theme.InkBody
import com.example.ui.theme.InkFaint
import com.example.ui.theme.InkSoft
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Violet
import com.example.ui.theme.VioletTint
import com.example.util.formatRelativePersianDate
import com.example.util.getMonthLabel

private enum class ActivityFilter { ALL, EXPENSE, BUDGET }

@Composable
fun ActivityScreen(
    activities: List<ActivityItem>,
    categories: List<Category>,
    activeMonth: String,
    onOpenExpense: (String) -> Unit
) {
    var filter by remember { mutableStateOf(ActivityFilter.ALL) }
    var query by remember { mutableStateOf("") }

    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    val filtered = remember(activities, filter, query, categoryMap) {
        activities.filter { item ->
            if (filter == ActivityFilter.EXPENSE && item.icon != ActivityIconType.EXPENSE) return@filter false
            if (filter == ActivityFilter.BUDGET && item.icon == ActivityIconType.EXPENSE) return@filter false
            val q = query.trim().lowercase()
            if (q.isNotEmpty()) {
                val catName = item.categoryId?.let { categoryMap[it]?.name }.orEmpty()
                item.summary.lowercase().contains(q) ||
                    item.detail.lowercase().contains(q) ||
                    catName.lowercase().contains(q)
            } else {
                true
            }
        }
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
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "اخیراً چه خبر بوده؟",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "تاریخچه کامل مخارج و تغییرات بودجه · ${getMonthLabel(activeMonth)}",
                        fontSize = 12.sp,
                        color = InkSoft
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SegmentedTabs(
                        options = listOf(
                            ActivityFilter.ALL to "همه",
                            ActivityFilter.EXPENSE to "خرج‌ها",
                            ActivityFilter.BUDGET to "بودجه"
                        ),
                        selected = filter,
                        onSelect = { filter = it },
                        modifier = Modifier.testTag("activity_filter_tabs")
                    )

                    JoghdTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = "جستجو در عنوان یا دسته…",
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = InkFaint)
                        },
                        modifier = Modifier.testTag("activity_search_input")
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        OwlMascotImage(
                            drawableRes = R.drawable.owl_healthy,
                            contentDescription = "خبری نیست",
                            radialFeather = true,
                            modifier = Modifier.size(190.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "خبری نیست.. فعلاً!",
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "ساخت دسته، ثبت خرج جدید، ویرایش بودجه و گزارش‌های ماهانت رو اینجا می‌بینی.",
                            fontSize = 14.sp,
                            lineHeight = 24.sp,
                            color = InkBody,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = SurfaceWhite,
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            filtered.forEachIndexed { idx, item ->
                                if (idx > 0) {
                                    HorizontalDivider(color = DividerSoft, thickness = 1.dp)
                                }
                                val cat = item.categoryId?.let { categoryMap[it] }
                                val expenseId = item.expenseId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 76.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .then(
                                            if (expenseId != null) {
                                                Modifier.clickable { onOpenExpense(expenseId) }
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .padding(vertical = 12.dp, horizontal = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ActivityBadgeIcon(item.icon)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.summary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Ink
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = item.detail,
                                            fontSize = 12.sp,
                                            color = InkBody,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!item.financialLabel.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = item.financialLabel,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = when (item.status) {
                                                    ActivityStatus.CREDIT -> GoodGreen
                                                    ActivityStatus.DEBT -> BadRed
                                                    else -> Ink
                                                }
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${cat?.let { "${it.emoji} ${it.name}" } ?: "مدیریت بودجه"} · ${formatRelativePersianDate(item.createdAt)}",
                                            fontSize = 11.sp,
                                            color = InkSoft
                                        )
                                    }
                                    if (expenseId != null) {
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
        }
    }
}

@Composable
private fun ActivityBadgeIcon(type: ActivityIconType) {
    val (bg, tint, icon) = when (type) {
        ActivityIconType.CATEGORY -> Triple(CategoryBlueBg, CategoryBlueFg, Icons.Filled.CreateNewFolder)
        ActivityIconType.BUDGET -> Triple(GoodSoft, GoodIcon, Icons.Filled.AccountBalanceWallet)
        ActivityIconType.DELETE -> Triple(BadSoft, BadRed, Icons.Filled.DeleteOutline)
        ActivityIconType.EXPENSE -> Triple(VioletTint, Violet, Icons.Filled.ReceiptLong)
    }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}
