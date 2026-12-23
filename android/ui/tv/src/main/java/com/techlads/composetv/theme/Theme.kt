@file:OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)

package com.techlads.composetv.theme

import com.techlads.composetv.ui.common.ThemeState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.techlads.composetv.ui.common.UiScaleState
import kotlin.math.roundToInt
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import androidx.tv.material3.lightColorScheme

private val LightColors = lightColorScheme(
    primary             = md_theme_light_primary,
    onPrimary           = md_theme_light_onPrimary,
    primaryContainer    = md_theme_light_primaryContainer,
    onPrimaryContainer  = md_theme_light_onPrimaryContainer,
    secondary           = md_theme_light_secondary,
    onSecondary         = md_theme_light_onSecondary,
    secondaryContainer  = md_theme_light_secondaryContainer,
    onSecondaryContainer = md_theme_light_onSecondaryContainer,
    tertiary            = md_theme_light_tertiary,
    onTertiary          = md_theme_light_onTertiary,
    tertiaryContainer   = md_theme_light_tertiaryContainer,
    onTertiaryContainer = md_theme_light_onTertiaryContainer,
    error               = md_theme_light_error,
    errorContainer      = md_theme_light_errorContainer,
    onError             = md_theme_light_onError,
    onErrorContainer    = md_theme_light_onErrorContainer,
    background          = md_theme_light_background,
    onBackground        = md_theme_light_onBackground,
    surface             = md_theme_light_surface,
    onSurface           = md_theme_light_onSurface,
    surfaceVariant      = md_theme_light_surfaceVariant,
    onSurfaceVariant    = md_theme_light_onSurfaceVariant,
    inverseOnSurface    = md_theme_light_inverseOnSurface,
    inverseSurface      = md_theme_light_inverseSurface,
    inversePrimary      = md_theme_light_inversePrimary,
    surfaceTint         = md_theme_light_surfaceTint,
    scrim               = md_theme_light_scrim,
)

private val DarkColors = darkColorScheme(
    primary             = md_theme_dark_primary,
    onPrimary           = md_theme_dark_onPrimary,
    primaryContainer    = md_theme_dark_primaryContainer,
    onPrimaryContainer  = md_theme_dark_onPrimaryContainer,
    secondary           = md_theme_dark_secondary,
    onSecondary         = md_theme_dark_onSecondary,
    secondaryContainer  = md_theme_dark_secondaryContainer,
    onSecondaryContainer = md_theme_dark_onSecondaryContainer,
    tertiary            = md_theme_dark_tertiary,
    onTertiary          = md_theme_dark_onTertiary,
    tertiaryContainer   = md_theme_dark_tertiaryContainer,
    onTertiaryContainer = md_theme_dark_onTertiaryContainer,
    error               = md_theme_dark_error,
    errorContainer      = md_theme_dark_errorContainer,
    onError             = md_theme_dark_onError,
    onErrorContainer    = md_theme_dark_onErrorContainer,
    background          = md_theme_dark_background,
    onBackground        = md_theme_dark_onBackground,
    surface             = md_theme_dark_surface,
    onSurface           = md_theme_dark_onSurface,
    surfaceVariant      = md_theme_dark_surfaceVariant,
    onSurfaceVariant    = md_theme_dark_onSurfaceVariant,
    inverseOnSurface    = md_theme_dark_inverseOnSurface,
    inverseSurface      = md_theme_dark_inverseSurface,
    inversePrimary      = md_theme_dark_inversePrimary,
    surfaceTint         = md_theme_dark_surfaceTint,
    scrim               = md_theme_dark_scrim,
)

/**
 * Тема ТВ + масштаб интерфейса. Масштаб — один фиксированный множитель [UiScaleState.scale] на плотность (dp и sp сразу),
 * не зависящий от ширины экрана. Размер шрифта системы (fontScale) не трогаем. screenWidthDp/screenHeightDp в
 * LocalConfiguration пересчитываем под множитель, иначе плеер и настройки считали бы доступное место по старой плотности.
 */
@Composable
fun ComposeTvTheme(
    useDarkTheme: Boolean = ThemeState.dark,
    content: @Composable () -> Unit,
) {
    val baseDensity = LocalDensity.current
    val baseConfig = LocalConfiguration.current
    val uiScale = UiScaleState.scale.coerceIn(UiScaleState.MIN, UiScaleState.MAX)
    val scaledDensity = androidx.compose.runtime.remember(baseDensity, uiScale) {
        Density(density = baseDensity.density * uiScale, fontScale = baseDensity.fontScale)
    }
    val scaledConfig = androidx.compose.runtime.remember(baseConfig, uiScale) {
        Configuration(baseConfig).apply {
            screenWidthDp = (baseConfig.screenWidthDp / uiScale).roundToInt()
            screenHeightDp = (baseConfig.screenHeightDp / uiScale).roundToInt()
        }
    }
    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalConfiguration provides scaledConfig,
    ) {
        ComposeTvThemeContent(useDarkTheme, content)
    }
}

@Composable
private fun ComposeTvThemeContent(
    useDarkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val colors = if (useDarkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colors,
        typography  = TvMaterialTypography,
        shapes      = Shapes,
        content     = {
            // Размеры — в обычных dp/sp из TvTokens: плотность выбирает система под панель (720p/1080p/4K → ~960×540 dp),
            // а общий множитель «Масштаб интерфейса» накладывается выше, в ComposeTvTheme.
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val missingHandler = androidx.compose.runtime.remember(ctx) {
                com.techlads.composetv.ui.common.design.MissingFeatureHandler { f ->
                    android.widget.Toast.makeText(ctx, "${f.title}: скоро", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
            CompositionLocalProvider(
                LocalContentColor provides colors.onSurface,
                com.techlads.composetv.ui.common.design.LocalMissingFeatureHandler provides missingHandler,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AppBg)
                        .semantics { testTagsAsResourceId = true }
                ) {
                    content()
                }
            }
        },
    )
}
