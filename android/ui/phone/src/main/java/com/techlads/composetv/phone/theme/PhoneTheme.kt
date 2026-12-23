package com.techlads.composetv.phone.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.ui.common.ThemeState
import androidx.compose.ui.unit.dp

object PhoneDim {
    val ScreenPad   = 16.dp
    val CardW       = 120.dp
    val CardH       = 176.dp
    val CardGap     = 10.dp
    val RadiusCard  = 16.dp
    val RadiusBadge = 8.dp
    val RadiusChip  = 999.dp
    val RadiusPanel = 20.dp
    val CwCardW     = 200.dp
    val CwCardH     = 110.dp
    val GridCardH   = 180.dp
}

/** Схема Material3 собирается из общей палитры (ui:common) и пересобирается при смене темы. */
@Composable
fun PhoneTheme(content: @Composable () -> Unit) {
    val dark = ThemeState.dark
    val scheme = remember(dark) {
        val p = AppPalette
        val base = if (dark) darkColorScheme() else lightColorScheme()
        base.copy(
            primary            = p.greenPrimary,
            onPrimary          = Color.White,
            primaryContainer   = p.greenTint,
            onPrimaryContainer = p.textPrimary,
            secondary          = p.textSecondary,
            onSecondary        = Color.White,
            secondaryContainer = p.greenTint,
            onSecondaryContainer = p.textPrimary,
            background         = p.bg,
            onBackground       = p.textPrimary,
            surface            = p.surface,
            onSurface          = p.textPrimary,
            surfaceVariant     = p.surfaceVar,
            onSurfaceVariant   = p.textSecondary,
            surfaceTint        = p.greenPrimary,
            inverseSurface     = p.textPrimary,
            inverseOnSurface   = p.bg,
            error              = p.red,
            onError            = Color.White,
            outline            = p.textHint,
            outlineVariant     = p.line,
        )
    }
    MaterialTheme(
        colorScheme = scheme,
        typography  = PhoneTypography,
        content     = content
    )
}
