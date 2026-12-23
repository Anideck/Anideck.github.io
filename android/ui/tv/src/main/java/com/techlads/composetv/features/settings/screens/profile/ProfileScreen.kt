@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.settings.screens.profile

import androidx.compose.ui.unit.sp
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.techlads.composetv.features.settings.AccountsUiState
import com.techlads.composetv.features.settings.AccountsViewModel
import com.techlads.composetv.theme.AppBg
import com.techlads.composetv.theme.AppLine
import com.techlads.composetv.theme.AppSurface
import com.techlads.composetv.theme.AppTextHint
import com.techlads.composetv.theme.AppTextPrimary
import com.techlads.composetv.theme.GreenTintFocus
import com.techlads.composetv.ui.common.design.AD
import com.techlads.composetv.widgets.ADFillSurface
import com.techlads.composetv.widgets.RegisterSection
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester

/**
 * Профиль — обычная страница на токенах приложения: два аккаунта (Shikimori, Anime365), у каждого одна кнопка.
 * Вошли — «Выйти», не вошли — «Войти». Никакого «Управления» и статистики.
 *
 * Обычный раздел рейки: «Вправо» из меню ведёт на первую кнопку (Shikimori), повторное OK на пункте меню делает то же самое,
 * Back уходит в меню. Окон и ловушек фокуса нет.
 * [onLoginShikimori] / [onLoginAnime365] открывают экраны входа; после выхода из Shikimori тоже зовётся
 * [onLoginShikimori] — без него приложение не работает (списки, прогресс), поэтому ведём на вход.
 */
@Composable
fun ProfileScreen(
    onLoginShikimori: () -> Unit = {},
    onLoginAnime365: () -> Unit = {},
    viewModel: AccountsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    ProfileContent(
        state = state,
        onLoginShikimori = onLoginShikimori, onLoginAnime365 = onLoginAnime365,
        onLogoutShikimori = viewModel::logoutShikimori, onLogoutAnime365 = viewModel::logoutAnime365,
    )
}

/** Тот же экран без ViewModel: состояние и действия приходят параметрами (нужно для @Preview, вид не менялся). */
@Composable
internal fun ProfileContent(
    state: AccountsUiState,
    onLoginShikimori: () -> Unit = {},
    onLoginAnime365: () -> Unit = {},
    onLogoutShikimori: () -> Unit = {},
    onLogoutAnime365: () -> Unit = {},
) {
    val pad = Tv.Shell.PagePad
    val firstButton = remember { FocusRequester() }
    val secondButton = remember { FocusRequester() }
    RegisterSection(
        enter = { runCatching { firstButton.requestFocus() } },
        top = { runCatching { firstButton.requestFocus() } },
    )

    Column(Modifier.fillMaxSize().background(AppBg).padding(top = pad, start = pad, end = pad)) {
        Text("Профиль", color = AppTextPrimary, style = TvText.Title, fontWeight = FontWeight.Bold)
        Box(Modifier.padding(top = Tv.Space.Xl))

        SectionLabel("SHIKIMORI")
        AccountCard(
            name = state.shikimoriNick.ifBlank { "Shikimori" },
            sub = if (state.shikimoriLoggedIn) {
                listOfNotNull("Вход выполнен", state.shikimoriTitles?.let { "$it ${titlesWord(it)} в списке" }).joinToString(" · ")
            } else "Вход не выполнен",
            loggedIn = state.shikimoriLoggedIn,
            buttonModifier = Modifier.focusRequester(firstButton),
            onLogin = onLoginShikimori,
            onLogout = { onLogoutShikimori(); onLoginShikimori() },
        )

        Box(Modifier.padding(top = Tv.Space.Xl))
        SectionLabel("ANIME365")
        AccountCard(
            name = "Anime365",
            sub = if (state.anime365LoggedIn) "Вы вошли" else "Вход не выполнен",
            loggedIn = state.anime365LoggedIn,
            buttonModifier = Modifier.focusRequester(secondButton),
            onLogin = onLoginAnime365,
            onLogout = onLogoutAnime365,
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text, color = AppTextHint, style = TvText.Caption, fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp, modifier = Modifier.padding(bottom = Tv.Space.Sm),
    )
}

@Composable
private fun AccountCard(
    name: String, sub: String, loggedIn: Boolean, onLogin: () -> Unit, onLogout: () -> Unit,
    buttonModifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(Tv.Radius.Lg)
    Row(
        Modifier.widthIn(max = 900.dp).fillMaxWidth().background(AppSurface, shape).padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            name.first().uppercaseChar().toString(), color = AppTextPrimary, style = TvText.Heading, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(end = Tv.Space.Xxxl),
        )
        Column(Modifier.weight(1f)) {
            Text(name, color = AppTextPrimary, style = TvText.Heading, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(sub, color = AppTextHint, style = TvText.Caption, maxLines = 1, modifier = Modifier.padding(top = Tv.Space.Xs))
        }
        AccountButton(if (loggedIn) "Выйти" else "Войти", buttonModifier, if (loggedIn) onLogout else onLogin)
    }
}

@Composable
private fun AccountButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(Tv.Radius.Md)
    ADFillSurface(
        onClick = onClick, shape = shape, containerColor = AppSurface, fillColor = GreenTintFocus,
        modifier = modifier.border(BorderStroke(1.dp, AppLine), shape),
    ) {
        Text(
            text, color = AppTextPrimary, style = TvText.Caption, fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = Tv.Button.Pad, vertical = 10.dp),
        )
    }
}

private fun titlesWord(n: Int): String {
    val m100 = n % 100
    val m10 = n % 10
    return when {
        m100 in 11..14 -> "тайтлов"
        m10 == 1 -> "тайтл"
        m10 in 2..4 -> "тайтла"
        else -> "тайтлов"
    }
}
