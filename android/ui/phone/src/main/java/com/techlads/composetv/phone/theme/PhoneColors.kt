package com.techlads.composetv.phone.theme

import androidx.compose.ui.graphics.Color
import com.techlads.composetv.ui.common.AppPalette

// Имена остаются прежними (их используют все экраны телефона), значения теперь общие с ТВ
// и зависят от темы: см. ui:common/AppPalette. Это геттеры — не кладите их в top-level val / remember без ключа.

// ─── Background ───────────────────────────────────────────────────────────────
val PhoneBg: Color       get() = AppPalette.bg
val PhoneSurface: Color  get() = AppPalette.surface
val PhoneSurface2: Color get() = AppPalette.surfaceVar
val PhoneSurface3: Color get() = AppPalette.line

// ─── Brand ────────────────────────────────────────────────────────────────────
val PhoneGreen: Color      get() = AppPalette.greenPrimary
val PhoneGreenLight: Color get() = AppPalette.greenBright
val PhoneGreenBg: Color    get() = AppPalette.greenTint

// ─── Accent ──────────────────────────────────────────────────────────────────
val PhoneAmber: Color get() = AppPalette.warm
val PhoneBlue: Color  get() = AppPalette.blue
val PhoneRed: Color   get() = AppPalette.red

// ─── Text ─────────────────────────────────────────────────────────────────────
val PhoneTextPrimary: Color   get() = AppPalette.textPrimary
val PhoneTextSecondary: Color get() = AppPalette.textSecondary
val PhoneTextHint: Color      get() = AppPalette.textHint

// ─── Status ──────────────────────────────────────────────────────────────────
val StatusWatch: Color get() = AppPalette.statusWatch
val StatusDone: Color  get() = AppPalette.statusDone
val StatusPlan: Color  get() = AppPalette.statusPlan
val StatusHold: Color  get() = AppPalette.statusHold
val StatusDrop: Color  get() = AppPalette.statusDrop
