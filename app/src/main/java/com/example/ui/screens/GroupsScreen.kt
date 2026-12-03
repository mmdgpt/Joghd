package com.example.ui.screens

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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.SharedGroup
import com.example.model.buildGroupInviteLink
import com.example.ui.components.OwlAvatar
import com.example.ui.components.OwlAvatarSize
import com.example.ui.components.OwlMascotImage
import com.example.ui.theme.BadRed
import com.example.ui.theme.BadSoft
import com.example.ui.theme.BgPage
import com.example.ui.theme.GoodGreen
import com.example.ui.theme.GoodSoft
import com.example.ui.theme.Ink
import com.example.ui.theme.InkSoft
import com.example.ui.theme.LavenderSplashEdge
import com.example.ui.theme.LineColor
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.Violet
import com.example.ui.theme.VioletTint
import com.example.util.formatToman
import com.example.util.getMonthLabel
import com.example.util.toPersianDigits

@Composable
fun GroupsScreen(
    groups: List<SharedGroup>,
    currentUserId: String,
    onOpenGroup: (String) -> Unit,
    onCreateGroup: () -> Unit,
    onJoinGroup: () -> Unit,
    onCopyInviteLink: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current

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
                        text = "گروه‌های مشترک",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "درآمد و مخارج مشترک رو به‌صورت آنلاین با اعضای گروه مدیریت کن.",
                        fontSize = 13.sp,
                        color = InkSoft
                    )
                }
            }

            // Action Buttons: Create Group & Join via Invite Link
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onCreateGroup,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Violet),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("groups_create_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ساخت گروه", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }

                    OutlinedButton(
                        onClick = onJoinGroup,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.2.dp, Violet),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = SurfaceWhite,
                            contentColor = Violet
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("groups_join_button")
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("عضویت با لینک", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            if (groups.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = SurfaceWhite,
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp, vertical = 30.dp),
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
                                    drawableRes = R.drawable.owl_healthy,
                                    contentDescription = "گروه مشترک جغد",
                                    radialFeather = true,
                                    modifier = Modifier.size(106.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "هنوز عضو گروه مشترکی نیستی!",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "یه گروه جدید برای خانواده، هم‌اتاقی‌ها یا سفر بساز، لینک دعوتش رو بفرست تا همه درآمد و هزینه‌های مشترک رو لحظه‌ای ببینن.",
                                fontSize = 13.sp,
                                lineHeight = 22.sp,
                                color = InkSoft,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(groups, key = { it.id }) { group ->
                    SharedGroupCard(
                        group = group,
                        isOwner = group.ownerId == currentUserId,
                        onOpen = { onOpenGroup(group.id) },
                        onCopyInvite = {
                            val link = buildGroupInviteLink(group.inviteCode)
                            clipboard.setText(AnnotatedString(link))
                            onCopyInviteLink(group.name)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SharedGroupCard(
    group: SharedGroup,
    isOwner: Boolean,
    onOpen: () -> Unit,
    onCopyInvite: () -> Unit
) {
    val balancePositive = group.latestBalance >= 0L

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = SurfaceWhite,
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("group_card_${group.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(group.tone.bgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(group.emoji, fontSize = 26.sp)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = group.name,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isOwner) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(VioletTint)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "مدیر",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Violet
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = null,
                            tint = InkSoft,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${toPersianDigits(group.memberCount)} عضو · ${getMonthLabel(group.latestMonthKey)}",
                            fontSize = 12.sp,
                            color = InkSoft
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(BgPage)
                        .clickable(onClick = onCopyInvite)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "کپی لینک دعوت",
                        tint = Violet,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "لینک دعوت",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Violet
                    )
                }
            }

            if (!group.description.isNullOrBlank()) {
                Text(
                    text = group.description,
                    fontSize = 12.sp,
                    color = InkSoft,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Shared Income / Shared Expense / Balance strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(BgPage)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("درآمد مشترک", fontSize = 11.sp, color = InkSoft)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${formatToman(group.latestIncomeTotal)} ت",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GoodGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("مخارج مشترک", fontSize = 11.sp, color = InkSoft)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${formatToman(group.latestExpenseTotal)} ت",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text("مانده ماه", fontSize = 11.sp, color = InkSoft)
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (balancePositive) GoodSoft else BadSoft)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${formatToman(group.latestBalance)} ت",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (balancePositive) GoodGreen else BadRed,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Member avatars preview
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                group.memberUids.take(5).forEach { uid ->
                    val avatarId = group.memberAvatars[uid] ?: 1
                    OwlAvatar(avatarId = avatarId, size = OwlAvatarSize.SM)
                }
                if (group.memberUids.size > 5) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(LineColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+${toPersianDigits(group.memberUids.size - 5)}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Ink
                        )
                    }
                }
            }
        }
    }
}
