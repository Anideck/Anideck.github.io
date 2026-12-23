package com.techlads.composetv.ui.common.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.techlads.composetv.ui.common.AppPalette

/**
 * Плашка «Просмотрено 35 из 70» с тонкой полоской прогресса — как на ПК. Стоит в шапке карточки тайтла
 * (ТВ, телефон, планшет). Серии не просмотрены вовсе — плашки нет. Если всего серий не знаем, пишем «Просмотрено N».
 * Рассчитана на тёмную шапку (белый текст на полупрозрачной подложке).
 */
@Composable
fun ADWatchedChip(
    watched: Int,
    total: Int,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    barWidth: Dp = 44.dp,
) {
    if (watched <= 0) return
    val shown = if (total > 0) watched.coerceAtMost(total) else watched
    val label = if (total > 0) "Просмотрено $shown из $total" else "Просмотрено $shown"
    val fraction = if (total > 0) (shown.toFloat() / total).coerceIn(0f, 1f) else 0f
    Row(
        modifier.clip(RoundedCornerShape(6.dp)).background(Color(0x26FFFFFF)).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Check, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(14.dp))
        Text(
            label, color = Color.White, style = textStyle, fontWeight = FontWeight.SemiBold,
            maxLines = 1, modifier = Modifier.padding(start = 6.dp),
        )
        if (total > 0) {
            Box(
                Modifier.padding(start = 8.dp).width(barWidth).height(4.dp).clip(CircleShape).background(Color(0x40FFFFFF)),
            ) {
                Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(AppPalette.greenBright))
            }
        }
    }
}
