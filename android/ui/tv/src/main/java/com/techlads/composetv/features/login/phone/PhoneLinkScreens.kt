@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.login.phone

import androidx.compose.ui.unit.dp
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.runtime.remember
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.techlads.composetv.theme.AppBg
import com.techlads.composetv.theme.AppTextHint
import com.techlads.composetv.theme.AppTextPrimary
import com.techlads.composetv.theme.AppTextSecondary
import com.techlads.composetv.features.login.QrBox
import com.techlads.composetv.features.login.QrStateBlock
import com.techlads.composetv.features.login.WideButton
import com.techlads.composetv.ui.common.design.AD
import kotlinx.coroutines.delay

@Composable
fun PhoneLoginShikimoriScreen(
    onLoginComplete: () -> Unit,
    onFallback: () -> Unit,
    viewModel: ShikimoriPhoneLinkViewModel = hiltViewModel(),
) {
    val state by viewModel.controller.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.controller.start() }
    LaunchedEffect(state) {
        if (state is PhoneLinkController.UiState.Success) {
            delay(800)
            onLoginComplete()
        }
    }
    PhoneLinkScreen(
        title = "Вход в Shikimori",
        steps = listOf(
            "Наведите камеру телефона на QR-код и откройте ссылку.",
            "На странице нажмите «Открыть Shikimori», войдите и подтвердите доступ.",
            "Вернитесь к телевизору. Если страница просит код, скопируйте его, вставьте и нажмите «Отправить на ТВ».",
        ),
        note = "Пароль на телевизор не передаётся.",
        state = state,
        onRetry = viewModel.controller::restart,
        onFallback = onFallback,
    )
}

@Composable
fun PhoneLoginAnime365Screen(
    onLoginSuccess: () -> Unit,
    onFallback: () -> Unit,
    viewModel: Anime365PhoneLinkViewModel = hiltViewModel(),
) {
    val state by viewModel.controller.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.controller.start() }
    LaunchedEffect(state) {
        if (state is PhoneLinkController.UiState.Success) {
            delay(800)
            onLoginSuccess()
        }
    }
    PhoneLinkScreen(
        title = "Вход в Anime365",
        steps = listOf(
            "Наведите камеру телефона на QR-код и откройте ссылку.",
            "Введите email и пароль от Anime365 на телефоне.",
            "Нажмите «Отправить на ТВ».",
        ),
        note = "Пароль нигде не сохраняется.",
        state = state,
        onRetry = viewModel.controller::restart,
        onFallback = onFallback,
    )
}

/**
 * Экран входа по QR (Anime365). Раскладка и размеры один в один как у входа в Shikimori
 * ([com.techlads.composetv.features.login.ShikimoriQrLoginScreen]): QR 220 слева, колонка 420 справа,
 * заголовок 3XL, подзаголовок LG-2, код крупно зелёным, кнопка во всю ширину колонки. Всё на токенах AD.
 * Первый шаг — подзаголовок, остальные шаги — строки поменьше.
 */
@Composable
fun PhoneLinkScreen(
    title: String,
    steps: List<String>,
    note: String,
    state: PhoneLinkController.UiState,
    onRetry: () -> Unit,
    onFallback: () -> Unit,
) {
    // Без этого заставка ТВ остановит экран, а вместе с ним и сервер входа.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    val focus = remember { FocusRequester() }
    val failed = state is PhoneLinkController.UiState.Failed
    LaunchedEffect(state) { runCatching { focus.requestFocus() } }

    Box(Modifier.fillMaxSize().background(AppBg), contentAlignment = Alignment.Center) {
        Row(horizontalArrangement = Arrangement.spacedBy(Tv.Space.Xxxl), verticalAlignment = Alignment.CenterVertically) {
            QrBox(state)

            Column(Modifier.width(420.dp)) {
                Text(title, color = AppTextPrimary, style = TvText.Title, fontWeight = FontWeight.Bold)
                steps.firstOrNull()?.let {
                    Text(
                        it, color = AppTextSecondary, style = TvText.Body,
                        modifier = Modifier.padding(top = Tv.Space.Sm),
                    )
                }
                steps.drop(1).forEach {
                    Text(
                        it, color = AppTextSecondary, style = TvText.Meta,
                        modifier = Modifier.padding(top = Tv.Space.Xs),
                    )
                }
                QrStateBlock(state, onRetry, if (failed) Modifier.focusRequester(focus) else Modifier)
                if (state is PhoneLinkController.UiState.Ready) {
                    val hint = listOf(state.hint, note).filter { it.isNotBlank() }.joinToString(" ")
                    if (hint.isNotEmpty()) {
                        Text(hint, color = AppTextHint, style = TvText.Caption, modifier = Modifier.padding(top = Tv.Space.Sm))
                    }
                }
                Column(Modifier.padding(top = 20.dp)) {
                    WideButton(
                        "Ввести пультом (запасной способ)", onFallback,
                        if (failed) Modifier else Modifier.focusRequester(focus),
                    )
                }
            }
        }
    }
}
