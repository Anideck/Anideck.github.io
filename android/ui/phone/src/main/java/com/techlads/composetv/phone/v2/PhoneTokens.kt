package com.techlads.composetv.phone.v2

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Телефон = наименьшая сторона меньше 600dp: поворот набок не превращает его в планшет. */
@Composable
fun rememberIsPhone(): Boolean = LocalConfiguration.current.smallestScreenWidthDp < 600

/** Ширина боковой панели планшета. */
val PhRailWidth = 64.dp

/** Ширина боковой панели фильтров на планшете. */
val PhFiltersPanelWidth = 360.dp

/**
 * Число колонок постеров по реальной ширине контента: телефон — 2, планшет в портрете — 3, в ландшафте — 5–6.
 * На планшете из ширины вычитается боковая панель.
 */
@Composable
fun rememberPosterColumns(reserved: Dp = 0.dp): Int {
    val cfg = LocalConfiguration.current
    val content = cfg.screenWidthDp - reserved.value.toInt() - if (cfg.smallestScreenWidthDp >= 600) PhRailWidth.value.toInt() else 0
    return ((content - 32) / 192).coerceIn(2, 6)
}

/** Размеры нового телефонного интерфейса. Система та же, что в TvTokens; цвета берём из AppPalette. */
object Ph {
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 12.dp
    val Lg = 16.dp
    val Xl = 24.dp

    val RadiusSm = 6.dp
    val RadiusLg = 8.dp
    val RadiusXl = 12.dp

    val TopBarHeight = 56.dp
    val BottomBarHeight = 64.dp
    val Touch = 48.dp
    val ButtonHeight = 36.dp
}

object PhText {
    val Title = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold)
    val Heading = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
    val Body = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
    val Meta = TextStyle(fontSize = 12.sp, lineHeight = 17.sp)
    val Button = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
    val Nav = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
}
