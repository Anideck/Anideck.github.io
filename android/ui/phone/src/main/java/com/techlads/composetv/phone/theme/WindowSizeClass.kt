package com.techlads.composetv.phone.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration

/**
 * Три класса ширины экрана — телефон / маленький планшет (или телефон-раскладушка) / большой
 * планшет. Пороги 600/840dp — те же, что уже использовались по всему приложению копипастой
 * (PhoneNavigation.kt, HomeScreen.kt, CatalogScreen.kt, MyListScreen.kt, PhoneEpisodesScreen.kt) —
 * вынесены сюда в одно место, чтобы пороги не могли разъехаться между экранами.
 */
enum class WindowWidthClass { COMPACT, MEDIUM, EXPANDED }

@Composable
@ReadOnlyComposable
fun rememberWindowWidthClass(): WindowWidthClass {
    val w = LocalConfiguration.current.screenWidthDp
    return when {
        w >= 840 -> WindowWidthClass.EXPANDED
        w >= 600 -> WindowWidthClass.MEDIUM
        else -> WindowWidthClass.COMPACT
    }
}
