package com.techlads.composetv.phone.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techlads.composetv.phone.theme.PhoneBg
import com.techlads.composetv.phone.theme.PhoneGreen
import com.techlads.composetv.phone.theme.PhoneRed
import com.techlads.composetv.phone.theme.PhoneTextPrimary
import com.techlads.composetv.phone.theme.PhoneTextSecondary
import androidx.compose.ui.graphics.Color

/*
 * Шапка корневых экранов телефона (Главная, Каталог, Мои списки, История), как в макете:
 * слева источник («A Anime365»), справа поиск, колокольчик с точкой и аватар профиля.
 * Колокольчик и профиль живут здесь, а не в нижней панели; нижняя панель только из четырёх разделов.
 */
@Composable
fun PhoneTopBar(
    sourceName: String,
    hasUnread: Boolean,
    onSearch: () -> Unit,
    onNotifications: () -> Unit,
    onProfile: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(PhoneBg)
            .height(48.dp)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(24.dp).clip(RoundedCornerShape(6.dp)).background(PhoneGreen),
            contentAlignment = Alignment.Center,
        ) {
            Text("A", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        }
        Text(
            sourceName, color = PhoneTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 8.dp).weight(1f),
            maxLines = 1,
        )
        IconButton(onClick = onSearch, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Search, contentDescription = "Поиск", tint = PhoneTextPrimary)
        }
        IconButton(onClick = onNotifications, modifier = Modifier.size(48.dp)) {
            Box {
                Icon(Icons.Rounded.Notifications, contentDescription = "Уведомления", tint = PhoneTextPrimary)
                if (hasUnread) {
                    Box(
                        Modifier.align(Alignment.TopEnd).size(8.dp).clip(CircleShape).background(PhoneRed),
                    )
                }
            }
        }
        IconButton(onClick = onProfile, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.AccountCircle, contentDescription = "Профиль", tint = PhoneTextSecondary, modifier = Modifier.size(32.dp))
        }
    }
}
