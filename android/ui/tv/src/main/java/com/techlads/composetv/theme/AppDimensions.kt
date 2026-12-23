package com.techlads.composetv.theme

import androidx.compose.ui.unit.dp

object AppDim {
    // ─── Карточки ─────────────────────────────────────────────────────────────
    val CardW    = 150.dp   // 2:3 постер
    val CardImgH = 195.dp   // изображение постерной карточки
    val CardH    = 255.dp   // CardImgH + полоска с названием
    val EpW      = 240.dp   // 16:9 «Continue watching»
    val EpH      = 135.dp   // изображение эпизодной карточки
    val EpCardH  = 179.dp   // EpH + полоска с названием

    // ─── Отступы ──────────────────────────────────────────────────────────────
    val ScreenPad  = 48.dp
    val SectionGap = 24.dp
    val CardGap    = 12.dp

    // ─── Навигация ────────────────────────────────────────────────────────────
    val NavHeight = 54.dp

    // ─── Скругления ───────────────────────────────────────────────────────────
    val RadiusCard    = 12.dp
    val RadiusBadge   = 99.dp
    val RadiusButton  = 99.dp
    val RadiusSurface = 14.dp
    val RadiusSmall   = 8.dp

    // ─── Фокусная рамка ───────────────────────────────────────────────────────
    val FocusBorderWidth = 3.dp
    val FocusOuterWidth  = 3.dp
    val FocusInnerWidth  = 3.dp
}
