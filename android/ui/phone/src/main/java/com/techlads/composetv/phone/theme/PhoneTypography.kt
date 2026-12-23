package com.techlads.composetv.phone.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Шрифт — как на ТВ: системный (FontFamily.Default), без скачиваемых Manrope/Unbounded.
// Шкала размеров своя, телефонная; ниже 11sp на телефоне текст не опускаем (labelSmall), мелкий текст в экранах поднят до 11–12sp.
private val Font = FontFamily.Default

val PhoneTypography = Typography(
    displayLarge  = TextStyle(fontFamily = Font, fontWeight = FontWeight.Black,     fontSize = 32.sp, lineHeight = 40.sp),
    displayMedium = TextStyle(fontFamily = Font, fontWeight = FontWeight.Bold,      fontSize = 28.sp, lineHeight = 36.sp),
    displaySmall  = TextStyle(fontFamily = Font, fontWeight = FontWeight.Bold,      fontSize = 24.sp, lineHeight = 32.sp),
    headlineLarge = TextStyle(fontFamily = Font, fontWeight = FontWeight.Bold,      fontSize = 22.sp, lineHeight = 28.sp),
    headlineMedium= TextStyle(fontFamily = Font, fontWeight = FontWeight.Bold,      fontSize = 18.sp, lineHeight = 24.sp),
    headlineSmall = TextStyle(fontFamily = Font, fontWeight = FontWeight.SemiBold,  fontSize = 16.sp, lineHeight = 22.sp),
    titleLarge    = TextStyle(fontFamily = Font, fontWeight = FontWeight.Bold,      fontSize = 20.sp, lineHeight = 28.sp),
    titleMedium   = TextStyle(fontFamily = Font, fontWeight = FontWeight.SemiBold,  fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall    = TextStyle(fontFamily = Font, fontWeight = FontWeight.SemiBold,  fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge     = TextStyle(fontFamily = Font, fontWeight = FontWeight.Normal,    fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium    = TextStyle(fontFamily = Font, fontWeight = FontWeight.Normal,    fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall     = TextStyle(fontFamily = Font, fontWeight = FontWeight.Normal,    fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge    = TextStyle(fontFamily = Font, fontWeight = FontWeight.Medium,    fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium   = TextStyle(fontFamily = Font, fontWeight = FontWeight.Medium,    fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall    = TextStyle(fontFamily = Font, fontWeight = FontWeight.Medium,    fontSize = 11.sp, lineHeight = 15.sp),
)
