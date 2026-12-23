@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.device

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.*
import com.techlads.composetv.utils.DeviceType

/**
 * Экран выбора типа устройства — показывается один раз при первом запуске.
 * Сохраняет выбор в SharedPreferences и передаёт его через [onDeviceSelected].
 */
@Composable
fun DeviceSelectScreen(onDeviceSelected: (DeviceType) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0A0F), Color(0xFF0D1F0D))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 80.dp, vertical = 60.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Заголовок
            Text(
                text = "Добро пожаловать",
                color = Color.White,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Выберите тип устройства",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 18.sp
            )

            Spacer(Modifier.height(60.dp))

            // Карточки выбора
            Row(
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DeviceCard(
                    emoji = "📺",
                    title = "Android TV",
                    subtitle = "Телевизор или\nTV-приставка",
                    onClick = { onDeviceSelected(DeviceType.TV) }
                )

                DeviceCard(
                    emoji = "📱",
                    title = "Телефон / Планшет",
                    subtitle = "Смартфон или\nпланшет",
                    onClick = { onDeviceSelected(DeviceType.MOBILE) }
                )
            }
        }
    }
}

@Composable
private fun DeviceCard(
    emoji: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(280.dp)
            .height(220.dp),
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(
            shape = RoundedCornerShape(16.dp)
        ),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.07f),
            focusedContainerColor = Color(0xFF86D992).copy(alpha = 0.25f),
            pressedContainerColor = Color(0xFF86D992).copy(alpha = 0.4f)
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = emoji,
                fontSize = 48.sp
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
        }
    }
}
