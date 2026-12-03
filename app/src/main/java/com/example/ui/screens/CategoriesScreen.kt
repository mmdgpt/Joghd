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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.model.CategoryBudgetStatus
import com.example.model.CategorySummary
import com.example.ui.components.OwlMascotImage
import com.example.ui.components.ProgressBarRounded
import com.example.ui.theme.BadRed
import com.example.ui.theme.BgPage
import com.example.ui.theme.Ink
import com.example.ui.theme.InkBody
import com.example.ui.theme.InkSoft
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Violet
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.WarnBar
import com.example.util.formatToman
import com.example.util.getMonthLabel
import com.example.util.toPersianDigits
import kotlin.math.abs

@Composable
fun CategoriesScreen(
    activeMonth: String,
    summaries: List<CategorySummary>,
    totalBudget: Long,
    totalSpent: Long,
    onOpenCategory: (String) -> Unit,
    onAddCategory: () -> Unit
) {
    val monthLabel = getMonthLabel(activeMonth)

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "دسته‌ها",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink
                        )
                        Text(
                            text = "$monthLabel · ${formatToman(totalSpent)} از ${formatToman(totalBudget)} تومان",
                            fontSize = 12.sp,
                            color = InkSoft
                        )
                    }

                    Button(
                        onClick = onAddCategory,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Violet),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("categories_new_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("دسته جدید", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            if (summaries.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        OwlMascotImage(
                            drawableRes = R.drawable.owl_settled,
                            contentDescription = "هنوز دسته‌ای نداری",
                            radialFeather = true,
                            modifier = Modifier.size(200.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "هنوز دسته‌ای نداری",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "برای خوراک، اجاره، رفت‌وآمد یا تفریح دسته بساز و سقف بودجه هر کدوم رو مشخص کن.",
                            fontSize = 14.sp,
                            lineHeight = 24.sp,
                            color = InkBody,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(22.dp))
                        Button(
                            onClick = onAddCategory,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Violet),
                            modifier = Modifier
                                .heightIn(min = 54.dp)
                                .testTag("categories_empty_create_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ساخت دسته", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            } else {
                items(summaries, key = { it.category.id }) { item ->
                    val category = item.category
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = SurfaceWhite,
                        shadowElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { onOpenCategory(category.id) }
                            .testTag("category_card_${category.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 82.dp)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(17.dp))
                                    .background(category.tone.bgColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(category.emoji, fontSize = 27.sp)
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = category.name,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${toPersianDigits(item.count)} خرج · بودجه ${formatToman(item.budget)} ت",
                                    fontSize = 12.sp,
                                    color = InkSoft,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.budget > 0L) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    ProgressBarRounded(
                                        percent = item.percentUsed,
                                        barColor = when (item.status) {
                                            CategoryBudgetStatus.OVER -> BadRed
                                            CategoryBudgetStatus.NEAR -> WarnBar
                                            else -> Violet
                                        },
                                        heightDp = 6,
                                        modifier = Modifier.widthIn(max = 180.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = when (item.status) {
                                        CategoryBudgetStatus.EMPTY -> "بدون هزینه"
                                        CategoryBudgetStatus.OVER -> "${formatToman(abs(item.remaining))}−"
                                        else -> formatToman(item.remaining)
                                    },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = when (item.status) {
                                        CategoryBudgetStatus.OVER -> BadRed
                                        CategoryBudgetStatus.EMPTY -> InkSoft
                                        else -> VioletDeep
                                    }
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = when (item.status) {
                                        CategoryBudgetStatus.EMPTY -> "هنوز خرجی ثبت نشده"
                                        CategoryBudgetStatus.OVER -> "تومان اضافه خرج"
                                        else -> "${toPersianDigits(item.percentUsed)}٪ مصرف · مانده"
                                    },
                                    fontSize = 11.sp,
                                    color = InkSoft
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
