package com.techlads.composetv.phone.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Единая сетка выбора оценки 1-10 — раньше на телефоне было два разных виджета (узкий ряд точек
 * в "Моих списках", и своей оценки на экране деталей не было вообще). Теперь один компонент
 * переиспользуется в обоих местах: ItemDetailDialog в MyListScreen.kt и score bottom sheet
 * в SeriesDetailScreen.kt. Повторный тап на уже выбранную оценку снимает её (0 = не оценено).
 */
@Composable
fun PhoneScoreGrid(
    currentScore: Int,
    onScoreSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (0..1).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (1..5).forEach { col ->
                    val value = row * 5 + col
                    val selected = value == currentScore
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) PhoneGreen else PhoneSurface2)
                            .clickable { onScoreSelected(if (selected) 0 else value) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = value.toString(),
                            color = if (selected) Color.White else PhoneTextSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}
