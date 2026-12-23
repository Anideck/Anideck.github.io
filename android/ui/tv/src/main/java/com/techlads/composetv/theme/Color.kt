package com.techlads.composetv.theme

import androidx.compose.ui.graphics.Color
import com.techlads.composetv.ui.common.AppPalette

// ─── Светлая тема (MD baseline, используется LightColors в Theme.kt) ─────────

val md_theme_light_primary            = Color(0xFF2E7D32)
val md_theme_light_onPrimary          = Color(0xFFFFFFFF)
val md_theme_light_primaryContainer   = Color(0xFFC8E6C9)
val md_theme_light_onPrimaryContainer = Color(0xFF002105)
val md_theme_light_secondary          = Color(0xFF43A047)
val md_theme_light_onSecondary        = Color(0xFFFFFFFF)
val md_theme_light_secondaryContainer = Color(0xFFDCEDC8)
val md_theme_light_onSecondaryContainer = Color(0xFF0D2010)
val md_theme_light_tertiary           = Color(0xFF00897B)
val md_theme_light_onTertiary         = Color(0xFFFFFFFF)
val md_theme_light_tertiaryContainer  = Color(0xFFB2DFDB)
val md_theme_light_onTertiaryContainer = Color(0xFF00201C)
val md_theme_light_error              = Color(0xFFB71C1C)
val md_theme_light_errorContainer     = Color(0xFFFFDAD6)
val md_theme_light_onError            = Color(0xFFFFFFFF)
val md_theme_light_onErrorContainer   = Color(0xFF410002)
val md_theme_light_background         = Color(0xFFEEF2EF)
val md_theme_light_onBackground       = Color(0xFF16201A)
val md_theme_light_surface            = Color(0xFFFFFFFF)
val md_theme_light_onSurface          = Color(0xFF16201A)
val md_theme_light_surfaceVariant     = Color(0xFFDCEBDC)
val md_theme_light_onSurfaceVariant   = Color(0xFF65705F)
val md_theme_light_outline            = Color(0xFF757575)
val md_theme_light_inverseOnSurface   = Color(0xFFF0F2F0)
val md_theme_light_inverseSurface     = Color(0xFF2E3228)
val md_theme_light_inversePrimary     = Color(0xFF66BB6A)
val md_theme_light_shadow             = Color(0xFF000000)
val md_theme_light_surfaceTint        = Color(0xFF2E7D32)
val md_theme_light_outlineVariant     = Color(0xFFE0E0E0)
val md_theme_light_scrim              = Color(0xFF000000)

// ─── Тёмная тема (включается переключателем в настройках, см. ThemeState) ─────

val md_theme_dark_primary            = Color(0xFF66BB6A)
val md_theme_dark_onPrimary          = Color(0xFF003909)
val md_theme_dark_primaryContainer   = Color(0xFF1B5E20)
val md_theme_dark_onPrimaryContainer = Color(0xFFC8E6C9)
val md_theme_dark_secondary          = Color(0xFF81C784)
val md_theme_dark_onSecondary        = Color(0xFF1B4020)
val md_theme_dark_secondaryContainer = Color(0xFF2E7D32)
val md_theme_dark_onSecondaryContainer = Color(0xFFDCEDC8)
val md_theme_dark_tertiary           = Color(0xFF80CBC4)
val md_theme_dark_onTertiary         = Color(0xFF00332F)
val md_theme_dark_tertiaryContainer  = Color(0xFF00695C)
val md_theme_dark_onTertiaryContainer = Color(0xFFB2DFDB)
val md_theme_dark_error              = Color(0xFFFFB4AB)
val md_theme_dark_errorContainer     = Color(0xFF93000A)
val md_theme_dark_onError            = Color(0xFF690005)
val md_theme_dark_onErrorContainer   = Color(0xFFFFDAD6)
val md_theme_dark_background         = Color(0xFF0D100A)
val md_theme_dark_onBackground       = Color(0xFFE2E8D6)
val md_theme_dark_surface            = Color(0xFF0D100A)
val md_theme_dark_onSurface          = Color(0xFFE2E8D6)
val md_theme_dark_surfaceVariant     = Color(0xFF141A0E)
val md_theme_dark_onSurfaceVariant   = Color(0xFFC3CCB1)
val md_theme_dark_outline            = Color(0xFF8D9680)
val md_theme_dark_inverseOnSurface   = Color(0xFF191D14)
val md_theme_dark_inverseSurface     = Color(0xFFE2E8D6)
val md_theme_dark_inversePrimary     = Color(0xFF2E7D32)
val md_theme_dark_shadow             = Color(0xFF000000)
val md_theme_dark_surfaceTint        = Color(0xFF66BB6A)
val md_theme_dark_outlineVariant     = Color(0xFF43493A)
val md_theme_dark_scrim              = Color(0xFF000000)

// ─── App-токены. Значения живут в ui:common/AppPalette (светлая + тёмная), здесь только имена для экранов ТВ.
// Это геттеры: они читают ThemeState, поэтому тема меняется без правок экранов. Не кладите их в top-level val / remember без ключа.

// Раньше AppBg (0xFFF0F2F0) на реальной ТВ-панели (43", проверено живьём) читался как серая
// муть. Первая попытка (0xFFDDE2DC) ушла НЕ в ту сторону — сделала фон темнее/заметнее серым,
// а юзеру нужно ровно наоборот: без ощущения серости вообще, ближе к чистому белому, как на
// телефоне, где фон почти не считывается отдельным полотном (см. допрос 29 авг). Тёмная тема теперь
// есть: токены App* стали динамическими (ui:common/AppPalette), экраны менять не пришлось.
// ─── Палитра из HTML-прототипа «Ван-Пис / карточка Android TV v4» (--bg/--sf/--ink/--mu/--ac/--as/--wm/--ln) ───
// ВНИМАНИЕ: --bg прототипа (EEF2EF) почти совпадает с F0F2F0, который 29 авг на живой ТВ-панели читался как «серая муть»
// (см. комментарий выше). Если на телевизоре снова будет серо — вся смена фона = эта одна константа AppBg.
/** Фон приложения (--bg прототипа) */
val AppBg: Color get() = AppPalette.bg
/** Поверхность карточек — белый (--sf) */
val AppSurface: Color get() = AppPalette.surface
/** Вторичная поверхность — мягкий зелёный (--as): кнопки, плейсхолдеры, строки списков. Должна отличаться от AppBg. */
val AppSurfaceVar: Color get() = AppPalette.surfaceVar
/** Основной зелёный — кнопки, акцент, рамка фокуса */
val GreenPrimary: Color get() = AppPalette.greenPrimary
/** Зелёный светлее — hover / focused */
val GreenLight: Color get() = AppPalette.greenLight
/** Яркий зелёный — бейджи, индикаторы */
val GreenBright: Color get() = AppPalette.greenBright
/** Тинт зелёного — фон выбранного элемента */
val GreenTint: Color get() = AppPalette.greenTint
/** Мягкий зелёный в фокусе — чуть насыщеннее GreenTint, чтобы фокус читался и без рамки */
val GreenTintFocus: Color get() = AppPalette.greenTintFocus
/** Тёплый акцент прототипа (--wm): плашка оценки, звезда */
val AppWarm: Color get() = AppPalette.warm
/** Тёплая кнопка (.btn.warm): фон / текст / фон в фокусе */
val AppWarmSoft: Color get() = AppPalette.warmSoft
val AppWarmSoftFocus: Color get() = AppPalette.warmSoftFocus
val AppWarmInk: Color get() = AppPalette.warmInk
/** Основной текст */
val AppTextPrimary: Color get() = AppPalette.textPrimary
/** Вторичный текст (между --ink и --mu) */
val AppTextSecondary: Color get() = AppPalette.textSecondary
/** Подсказки, метаданные, описание (--mu) */
val AppTextHint: Color get() = AppPalette.textHint
/** Разделитель */
val AppDivider: Color get() = AppPalette.line
/** Рамка / граница карточек и чипов (--ln) */
val AppLine: Color get() = AppPalette.line
/** Деструктивный красный — кнопка выхода */
val RedDestructive: Color get() = AppPalette.red
// Статусы
val StatusWatch: Color get() = AppPalette.statusWatch
val StatusDone: Color get() = AppPalette.statusDone
val StatusPlan: Color get() = AppPalette.statusPlan
val StatusHold: Color get() = AppPalette.statusHold
val StatusDrop: Color get() = AppPalette.statusDrop