package com.techlads.composetv.ui.common

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Состояние темы. Один флаг на всё приложение: его выставляет Activity при старте (из AppPreferences)
 * и экран «Настройки» при переключении. Это snapshot-состояние: любой @Composable, прочитавший цвет
 * из [AppPalette], сам перерисуется при смене темы, поэтому места вызова (`GreenPrimary`, `PhoneBg`…) менять не нужно.
 */
object ThemeState {
    var dark: Boolean by mutableStateOf(false)
}

/**
 * Масштаб ТВ-интерфейса: один множитель на всё приложение (dp и sp). Его выставляет Activity при старте (из AppPreferences)
 * и «Настройки → Внешний вид → Масштаб интерфейса» при смене; применяется в ComposeTvTheme через LocalDensity, поэтому
 * все размеры из TvTokens уменьшаются/растут вместе и экраны менять не нужно. 1.0 — размеры токенов как есть.
 * Число колонок сетки постеров от него не зависит (карточка тянется по колонке).
 */
object UiScaleState {
    const val DEFAULT = 1.0f
    const val MIN = 0.6f
    const val MAX = 1.2f
    var scale: Float by mutableStateOf(DEFAULT)
}

/**
 * Единая палитра для телефона и ТВ (светлая — палитра ТВ/прототипа, тёмная — расширение под неё).
 * Читать ТОЛЬКО из композиции (или из кода, который выполняется в ней): значение зависит от [ThemeState.dark].
 * Нельзя класть в top-level `val X = …` и в `remember {}` без ключа: значение застынет на старой теме.
 */
object AppPalette {
    private fun pick(light: Long, dark: Long): Color = Color(if (ThemeState.dark) dark else light)

    // ── Поверхности ──
    val bg: Color get() = pick(0xFFEEF2EF, 0xFF0D100A)
    val surface: Color get() = pick(0xFFFFFFFF, 0xFF161C13)
    /** Вторичная поверхность: кнопки-чипы, плейсхолдеры, строки списков. Должна отличаться от [bg]. */
    val surfaceVar: Color get() = pick(0xFFDCEBDC, 0xFF1F271C)
    val line: Color get() = pick(0xFFDCE3DC, 0xFF2A3326)

    // ── Зелёный ──
    /** Заливка кнопок и акцент. В тёмной теме чуть светлее, чтобы читалась как текст на тёмном фоне и держала белый текст на кнопке. */
    val greenPrimary: Color get() = pick(0xFF2E7D32, 0xFF3A963F)
    val greenLight: Color get() = pick(0xFF43A047, 0xFF4CAF50)
    val greenBright: Color get() = pick(0xFF66BB6A, 0xFF81C784)
    val greenTint: Color get() = pick(0xFFDCEBDC, 0xFF1E3A22)
    /** Заливка фокуса. Была 0xFFC6E0C8 / 0xFF275030, на ТВ читалась слишком «зелёной»: убрана насыщенность (чуть серее и светлее). */
    val greenTintFocus: Color get() = pick(0xFFD3E0D5, 0xFF2B4431)

    // ── Тёплый акцент (оценка, звезда) ──
    val warm: Color get() = pick(0xFFE9820C, 0xFFF2A03D)
    val warmSoft: Color get() = pick(0xFFFCE9D2, 0xFF3A2A14)
    val warmSoftFocus: Color get() = pick(0xFFF8D9B0, 0xFF4A3418)
    val warmInk: Color get() = pick(0xFFB2600A, 0xFFF2B467)

    // ── Текст ──
    val textPrimary: Color get() = pick(0xFF16201A, 0xFFE2E8D6)
    val textSecondary: Color get() = pick(0xFF3F4B42, 0xFFB9C3A9)
    val textHint: Color get() = pick(0xFF65705F, 0xFF8D9680)

    // ── Служебные ──
    val red: Color get() = pick(0xFFB71C1C, 0xFFEF5350)
    val blue: Color get() = pick(0xFF1565C0, 0xFF64B5F6)

    // ── Статусы в списке ──
    val statusWatch: Color get() = pick(0xFF1565C0, 0xFF64B5F6)
    val statusDone: Color get() = pick(0xFF2E7D32, 0xFF66BB6A)
    val statusPlan: Color get() = pick(0xFF4E342E, 0xFFA1887F)
    val statusHold: Color get() = pick(0xFFE65100, 0xFFFFA726)
    val statusDrop: Color get() = pick(0xFFB71C1C, 0xFFEF5350)

    // ── Полупрозрачные подложки поверх постеров/видео (не зависят от темы) ──
    val scrim: Color = Color(0xCC000000)
    val onScrim: Color = Color.White
}
