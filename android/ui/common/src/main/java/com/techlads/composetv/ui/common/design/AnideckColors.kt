package com.techlads.composetv.ui.common.design

import androidx.compose.ui.graphics.Color
import com.techlads.composetv.ui.common.AppPalette

/** Цвета дизайна, которых нет в AppPalette. Остальное брать из AppPalette (оно уже совпадает с макетом). */
object ADColors {
    /**
     * Градиент плитки серии 125deg. Светлая тема: #86d7b8 → #56b8c1, текст #113f35.
     * Тёмная тема: приглушённый тёмный зелёно-бирюзовый градиент, номер светлый.
     */
    val epTileFrom: Color get() = if (com.techlads.composetv.ui.common.ThemeState.dark) Color(0xFF1E3A2E) else Color(0xFF86D7B8)
    val epTileTo: Color get() = if (com.techlads.composetv.ui.common.ThemeState.dark) Color(0xFF1B3A40) else Color(0xFF56B8C1)
    val epTileInk: Color get() = if (com.techlads.composetv.ui.common.ThemeState.dark) Color(0xFFB7E4D0) else Color(0xFF113F35)

    // Плеер всегда тёмный
    val playerPopBg = Color(0xEB181E14)
    val playerDrawerBg = Color(0xFF151A12)
    val playerActive = Color(0xFF2B4A33)
    val playerActiveInk = Color(0xFFC4F3CF)
    val playerAcc = Color(0xFF1B2017)
    val playerLine = Color(0xFF2A3124)

    /** «Стекло» для значков поверх постера. */
    val glass = Color(0x99000000)

    /**
     * Заливка фокуса (стиль «В»): в тёмной теме белый слой α≈0.14, в светлой — greenTintFocus из палитры.
     * В плеере (всегда тёмном) использовать [focusFillOnDark].
     */
    val focusFill: Color get() = if (com.techlads.composetv.ui.common.ThemeState.dark) Color(0x24FFFFFF) else AppPalette.greenTintFocus
    val focusFillOnDark = Color(0x24FFFFFF)

    val primary get() = AppPalette.greenPrimary
    val success get() = AppPalette.statusDone
}
