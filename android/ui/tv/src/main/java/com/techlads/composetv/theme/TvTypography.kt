@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.theme

import androidx.compose.ui.text.font.FontWeight
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Typography
import com.techlads.composetv.ui.common.design.TvText

/**
 * Typography для MaterialTheme на токенах [TvText]: все 15 слотов ≥ 12 sp, без масштабирования.
 * Подключена в Theme.kt (MaterialTheme.typography).
 */
val TvMaterialTypography = Typography(
    displayLarge = TvText.Hero,
    displayMedium = TvText.Title,
    displaySmall = TvText.Title,
    headlineLarge = TvText.Heading,
    headlineMedium = TvText.Heading,
    headlineSmall = TvText.Body.copy(fontWeight = FontWeight.Bold),
    titleLarge = TvText.Heading,
    titleMedium = TvText.Body.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = TvText.Meta.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = TvText.Body,
    bodyMedium = TvText.Meta,
    bodySmall = TvText.Caption,
    labelLarge = TvText.Button,
    labelMedium = TvText.Label,
    labelSmall = TvText.Label,
)
