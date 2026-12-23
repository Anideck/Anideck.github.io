@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.login

import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import com.techlads.composetv.widgets.TvButton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.techlads.composetv.data.network.ShikimoriConfig
import com.techlads.composetv.feature.auth.ShikimoriAuthState
import com.techlads.composetv.feature.auth.ShikimoriAuthViewModel
import com.techlads.composetv.theme.AppBg
import com.techlads.composetv.theme.AppTextPrimary
import com.techlads.composetv.theme.AppTextSecondary
import com.techlads.composetv.theme.GreenPrimary
import com.techlads.composetv.theme.RedDestructive

/**
 * Обязательный вход через Shikimori — без него приложение дальше не пускает.
 *
 * История (см. допрос 1 сент): пробовали открывать системный браузер через Intent.ACTION_VIEW
 * (redirect_uri зарегистрирован как настоящий intent-filter, см. MainActivity.
 * handleShikimoriRedirectIntent) — на реальном сертифицированном Android TV (Realme, проверено
 * живьём) браузер по этому Intent просто не открывается, даже при установленном Chrome. Без
 * рабочей альтернативы откатились обратно на встроенный WebView (тот же LoginWebViewScreen,
 * что и раньше для этого экрана, и что сейчас используется для регистрации на Anime365) —
 * с виртуальным D-pad-курсором, известная особенность (грубая точность на пульте), но хотя бы
 * гарантированно открывается.
 */
@Composable
fun ShikimoriAuthScreen(
    onLoginComplete: () -> Unit,
    viewModel: ShikimoriAuthViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    when (val s = state) {
        is ShikimoriAuthState.Error -> ShikimoriAuthErrorContent(message = s.message, onRetry = viewModel::retry)
        is ShikimoriAuthState.Exchanging -> ShikimoriStatusContent("Входим…")
        else -> LoginWebViewScreen(
            loginUrl = ShikimoriConfig.authorizeUrl(),
            onLoginSuccess = {}, // не используется в этом пути — успех ловится через interceptUrlPrefix ниже
            interceptUrlPrefix = ShikimoriConfig.REDIRECT_URI,
            onInterceptedUrl = { url -> viewModel.handleRedirect(url, onLoginComplete) }
        )
    }
}

@Composable
private fun ShikimoriStatusContent(message: String) {
    Box(Modifier.fillMaxSize().background(AppBg), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = GreenPrimary)
            Spacer(Modifier.height(Tv.Space.Lg))
            Text(message, color = AppTextSecondary, style = TvText.Body, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ShikimoriAuthErrorContent(message: String, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize().background(AppBg), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Не удалось войти через Shikimori",
                color = AppTextPrimary,
                style = TvText.Heading, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(Tv.Space.Md))
            Text(
                text = message,
                color = RedDestructive,
                style = TvText.Meta,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 480.dp)
            )
            Spacer(Modifier.height(Tv.Space.Xl))
            TvButton(onClick = onRetry) { Text("Повторить") }
        }
    }
}
