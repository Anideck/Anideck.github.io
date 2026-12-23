@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.login

import androidx.compose.ui.unit.sp
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.techlads.composetv.features.login.phone.PhoneLinkController
import com.techlads.composetv.features.login.phone.ShikimoriPhoneLinkViewModel
import com.techlads.composetv.theme.AppBg
import com.techlads.composetv.theme.AppLine
import com.techlads.composetv.theme.AppSurface
import com.techlads.composetv.theme.AppTextHint
import com.techlads.composetv.theme.AppTextPrimary
import com.techlads.composetv.theme.AppTextSecondary
import com.techlads.composetv.theme.GreenPrimary
import com.techlads.composetv.theme.GreenTintFocus
import com.techlads.composetv.theme.RedDestructive
import com.techlads.composetv.ui.common.design.AD
import com.techlads.composetv.widgets.ADFillSurface
import kotlinx.coroutines.delay

/**
 * Вход, шаг 1 (Shikimori): QR-код сразу на экране (без кнопки) и короткий текстовый код.
 * Две вторичные кнопки — «Войти на этом экране» (WebView на ТВ) и «Только список по нику»; «Пропустить» — маленькой ссылкой внизу.
 * Фокус по умолчанию на «Войти на этом экране», а не на «Пропустить», чтобы не пропустить вход случайно.
 * Собрано на токенах приложения (AD, AppPalette).
 */
@Composable
fun ShikimoriQrLoginScreen(
    onLoginComplete: () -> Unit,
    onWeb: () -> Unit,
    onNick: () -> Unit,
    onSkip: () -> Unit,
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

    // Без этого заставка ТВ остановит экран, а вместе с ним и сервер входа.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val webFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        repeat(40) { if (runCatching { webFocus.requestFocus() }.isSuccess) return@LaunchedEffect; delay(50) }
    }

    Box(Modifier.fillMaxSize().background(AppBg), contentAlignment = Alignment.Center) {
        Row(horizontalArrangement = Arrangement.spacedBy(Tv.Space.Xxxl), verticalAlignment = Alignment.CenterVertically) {
            QrBox(state)

            Column(Modifier.width(420.dp)) {
                Text("Вход в Shikimori", color = AppTextPrimary, style = TvText.Title, fontWeight = FontWeight.Bold)
                Text(
                    "Наведите камеру телефона на код", color = AppTextSecondary, style = TvText.Body,
                    modifier = Modifier.padding(top = Tv.Space.Sm),
                )
                QrStateBlock(state, viewModel.controller::restart)

                Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(Tv.Space.Sm)) {
                    WideButton("Войти на этом экране", onWeb, Modifier.focusRequester(webFocus))
                    WideButton("Только список по нику", onNick)
                }
                ADFillSurface(
                    onClick = onSkip,
                    shape = RoundedCornerShape(Tv.Radius.Md),
                    modifier = Modifier.padding(top = Tv.Space.Md),
                ) {
                    Text(
                        "Пропустить", color = AppTextHint, style = TvText.Caption,
                        modifier = Modifier.padding(horizontal = Tv.Button.PadXs, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

/**
 * «Или откройте на телефоне адрес … и введите код:» и сам код крупно. Релей отдаёт подпись «адрес  ·  КОД»;
 * локальный сервер (запасной путь) — только ссылку без кода.
 */
@Composable
internal fun CodeBlock(label: String) {
    val parts = label.split("  ·  ", limit = 2)
    val host = parts[0]
    val code = parts.getOrNull(1)
    Text(
        if (code != null) "Или откройте на телефоне адрес $host и введите код:" else "Или откройте на телефоне адрес:",
        color = AppTextSecondary, style = TvText.Meta, modifier = Modifier.padding(top = Tv.Space.Lg),
    )
    Text(
        code ?: host, color = GreenPrimary,
        style = if (code != null) TvText.Hero else TvText.Meta,
        fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp, maxLines = if (code != null) 1 else 3,
        modifier = Modifier.padding(top = 6.dp),
    )
}

/** Вторичная кнопка на всю ширину колонки: белая с рамкой, при фокусе — заливка greenTintFocus. */
@Composable
internal fun WideButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(Tv.Radius.Md)
    ADFillSurface(
        onClick = onClick, shape = shape, containerColor = AppSurface, fillColor = GreenTintFocus,
        modifier = modifier.fillMaxWidth().border(BorderStroke(1.dp, AppLine), shape),
    ) {
        Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
            Text(text, color = AppTextPrimary, style = TvText.Meta, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

/** QR на белой подложке (иначе не читается в тёмной теме). Общий для входа в Shikimori и Anime365. */
@Composable
internal fun QrBox(state: PhoneLinkController.UiState) {
    Box(
        Modifier.size(220.dp).background(Color.White, RoundedCornerShape(Tv.Radius.Xl)).padding(Tv.Space.Md),
        contentAlignment = Alignment.Center,
    ) {
        when (state) {
            is PhoneLinkController.UiState.Ready -> Image(
                bitmap = state.qr.asImageBitmap(), contentDescription = "QR-код для входа", modifier = Modifier.fillMaxSize(),
            )
            PhoneLinkController.UiState.Starting -> CircularProgressIndicator(color = GreenPrimary)
            else -> Unit
        }
    }
}

/** Состояние входа под заголовком: код / «Запускаем…» / «Готово!» / ошибка с кнопкой «Повторить». Общий для обоих входов. */
@Composable
internal fun QrStateBlock(state: PhoneLinkController.UiState, onRetry: () -> Unit, retryModifier: Modifier = Modifier) {
    when (state) {
        is PhoneLinkController.UiState.Ready -> CodeBlock(state.label)
        PhoneLinkController.UiState.Starting ->
            Text("Запускаем…", color = AppTextHint, style = TvText.Meta, modifier = Modifier.padding(top = Tv.Space.Lg))
        PhoneLinkController.UiState.Success ->
            Text("Готово!", color = GreenPrimary, style = TvText.Heading, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = Tv.Space.Lg))
        is PhoneLinkController.UiState.Failed -> {
            Text(state.message, color = RedDestructive, style = TvText.Meta, modifier = Modifier.padding(top = Tv.Space.Lg))
            WideButton("Повторить", onRetry, retryModifier.padding(top = Tv.Space.Md))
        }
    }
}
