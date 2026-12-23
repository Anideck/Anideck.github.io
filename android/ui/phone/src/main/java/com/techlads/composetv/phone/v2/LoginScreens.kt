package com.techlads.composetv.phone.v2

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.techlads.composetv.data.network.Anime365Hosts
import com.techlads.composetv.data.network.ShikimoriConfig
import com.techlads.composetv.feature.auth.*
import com.techlads.composetv.phone.ui.screens.ShikimoriWebViewContent
import com.techlads.composetv.phone.ui.screens.phoneLoginPost
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.ui.common.design.adClickable
import com.techlads.composetv.utils.AppPreferences
import com.techlads.composetv.utils.saveLoginState
import kotlinx.coroutines.launch

/** Вход в Shikimori: браузер (WebView, если браузера нет), ссылка или QR, список по нику или пропуск. */
@Composable
fun PhShikimoriScreen(
    onDone: () -> Unit,
    auth: ShikimoriAuthViewModel = hiltViewModel(),
    nickVm: ShikimoriNickViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by auth.state.collectAsState()
    val nickState by nickVm.state.collectAsState()
    var web by rememberSaveable { mutableStateOf(false) }
    var byNick by rememberSaveable { mutableStateOf(false) }
    var byLink by rememberSaveable { mutableStateOf(false) }
    val linkVm: LinkLoginViewModel = hiltViewModel()
    var waiting by rememberSaveable { mutableStateOf(false) }
    var nick by rememberSaveable { mutableStateOf("") }
    val firstRun = remember { AppPreferences(context).videoModeOrNull == null }

    LaunchedEffect(Unit) { auth.watchDeepLink(onDone) }
    BackHandler(enabled = web || byNick || byLink) {
        if (byLink) linkVm.stop()
        web = false; byNick = false; byLink = false
    }

    val error = (state as? ShikimoriAuthState.Error)?.message
    if (web && state is ShikimoriAuthState.LoggingIn) {
        Box(Modifier.fillMaxSize().background(AppPalette.bg).systemBarsPadding().imePadding()) {
            ShikimoriWebViewContent(viewModel = auth, onLoginComplete = onDone)
        }
        return
    }

    PhAuthCard(
        step = if (firstRun) "Шаг 1 из 2" else null,
        title = "Вход в Shikimori",
        subtitle = "Списки аниме, оценки и прогресс берутся с вашего аккаунта.",
    ) {
        when {
            state is ShikimoriAuthState.Exchanging -> PhButton("Входим…", loading = true) {}
            byLink -> PhLinkLogin(
                vm = linkVm,
                start = linkVm::startShikimori,
                hint = "Откройте ссылку в браузере, где вы уже вошли в Shikimori, и подтвердите доступ. " +
                    "Если страница попросит код, скопируйте его с Shikimori и вставьте на ней.",
                onDone = onDone,
                onBack = { byLink = false },
            )
            byNick -> {
                val checking = nickState is ShikimoriNickState.Checking
                val submit = { nickVm.submit(nick, onDone) }
                PhField(nick, "Ник на Shikimori", imeAction = ImeAction.Done, onDone = submit) {
                    nick = it; nickVm.clearError()
                }
                (nickState as? ShikimoriNickState.Error)?.let { PhError(it.message) }
                PhHint("Без входа список можно только смотреть: оценки и статусы не меняются.")
                PhButton("Показать список", loading = checking, onClick = submit)
                PhLink("Назад") { byNick = false }
            }
            else -> {
                if (error != null) PhError(error)
                PhHint(
                    if (waiting) "Разрешите доступ в браузере, и вы вернётесь в приложение."
                    else "Откроется сайт Shikimori: войдите там и разрешите доступ. Пароль приложению не передаётся."
                )
                PhButton("Войти через Shikimori") {
                    auth.retry()
                    val opened = runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ShikimoriConfig.authorizeUrl())))
                    }.isSuccess
                    if (opened) waiting = true else web = true
                }
                PhButton("Войти по ссылке или QR", outlined = true) { auth.retry(); byLink = true }
                PhLink("Только список по нику, без входа") { auth.retry(); byNick = true }
                Box(Modifier.fillMaxWidth().height(1.dp).background(AppPalette.line))
                PhLink("Пропустить", Modifier.align(Alignment.End)) { nickVm.skip(onDone) }
            }
        }
    }
}

/** Вход в Anime365 по почте и паролю. */
@Composable
fun PhLoginScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var byLink by rememberSaveable { mutableStateOf(false) }
    val linkVm: LinkLoginViewModel = hiltViewModel()
    BackHandler(enabled = byLink) { linkVm.stop(); byLink = false }
    val ready = email.isNotBlank() && password.isNotBlank()

    fun login() {
        if (!ready || loading) return
        loading = true
        error = null
        focus.clearFocus()
        scope.launch {
            phoneLoginPost(email.trim(), password)
                .onSuccess { saveLoginState(context, true); onDone() }
                .onFailure { error = it.message ?: "Не удалось войти. Проверьте интернет." }
            loading = false
        }
    }

    PhAuthCard(step = null, title = "Вход в Anime365", subtitle = Anime365Hosts.siteHost) {
        if (byLink) {
            PhLinkLogin(
                vm = linkVm,
                start = linkVm::startAnime365,
                hint = "Откройте ссылку в браузере и введите email и пароль от Anime365. " +
                    "Кнопка «Отправить на ТВ» передаст их в это приложение.",
                onDone = onDone,
                onBack = { byLink = false },
            )
            return@PhAuthCard
        }
        PhField(email, "Email", KeyboardType.Email, ImeAction.Next) { email = it }
        PhField(password, "Пароль", KeyboardType.Password, ImeAction.Done, onDone = ::login) { password = it }
        error?.let { PhError(it) }
        PhButton("Войти", enabled = ready, loading = loading, onClick = ::login)
        PhButton("Войти по ссылке или QR", outlined = true) { focus.clearFocus(); byLink = true }
    }
}

@Composable
private fun PhLinkLogin(
    vm: LinkLoginViewModel,
    start: () -> Unit,
    hint: String,
    onDone: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val view = LocalView.current
    val state by vm.state.collectAsState()
    var copied by remember { mutableStateOf(false) }
    var requested by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { start(); requested = true }
    // requested: не принимать за успех состояние, оставшееся от прошлой попытки.
    LaunchedEffect(state, requested) { if (requested && state == LinkState.Success) onDone() }
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    when (val s = state) {
        LinkState.Starting -> PhButton("Готовим ссылку…", loading = true) {}
        is LinkState.Ready -> {
            PhHint(hint)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Image(s.qr.asImageBitmap(), contentDescription = "QR-код для входа", modifier = Modifier.size(200.dp))
            }
            PhButton(if (copied) "Ссылка скопирована" else "Скопировать ссылку") {
                clipboard.setText(AnnotatedString(s.url))
                copied = true
            }
            PhButton("Открыть в браузере", outlined = true) {
                // Если браузера нет, ссылка остаётся доступна для копирования и по QR.
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(s.url))) }
            }
            PhHint("Потом вернитесь в приложение: вход завершится сам.")
        }
        LinkState.Success -> PhButton("Входим…", loading = true) {}
        is LinkState.Failed -> {
            PhError(s.message)
            PhButton("Новая ссылка") { copied = false; start() }
        }
    }
    PhLink("Назад") { vm.stop(); onBack() }
}

@Composable
private fun PhAuthCard(step: String?, title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    val logo: AnnotatedString = buildAnnotatedString {
        append("Ani")
        withStyle(SpanStyle(color = AppPalette.greenPrimary)) { append("deck") }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(AppPalette.bg).systemBarsPadding().imePadding()) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(Ph.Lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(logo, color = AppPalette.textPrimary, fontSize = 40.sp, fontWeight = FontWeight.Black)
            Column(
                Modifier.padding(top = Ph.Xl).widthIn(max = 420.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(Ph.Xl)).background(AppPalette.surface).padding(Ph.Lg),
                verticalArrangement = Arrangement.spacedBy(Ph.Md),
            ) {
                if (step != null) Text(step, color = AppPalette.textSecondary, style = PhText.Meta)
                Text(title, color = AppPalette.textPrimary, style = PhText.Title)
                Text(subtitle, color = AppPalette.textSecondary, style = PhText.Body.copy(fontWeight = FontWeight.Normal))
                content()
            }
        }
    }
}

@Composable
private fun PhButton(
    text: String,
    outlined: Boolean = false,
    enabled: Boolean = true,
    loading: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(Ph.RadiusLg)
    val ink = if (outlined) AppPalette.textPrimary else Color.White
    Box(
        Modifier.fillMaxWidth().height(Ph.Touch).alpha(if (enabled) 1f else 0.45f).clip(shape)
            .then(
                if (outlined) Modifier.border(1.dp, AppPalette.line, shape)
                else Modifier.background(AppPalette.greenPrimary)
            )
            .adClickable(enabled = enabled && !loading, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(20.dp), color = ink, strokeWidth = 2.dp)
        else Text(text, color = ink, style = PhText.Button.copy(fontSize = 14.sp))
    }
}

@Composable
private fun PhLink(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.heightIn(min = Ph.Touch).adClickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(text, color = AppPalette.textPrimary, style = PhText.Button, textAlign = TextAlign.Center)
    }
}

@Composable
private fun PhHint(text: String) = Text(text, color = AppPalette.textSecondary, style = PhText.Meta)

@Composable
private fun PhError(text: String) = Text(text, color = AppPalette.red, style = PhText.Meta)

@Composable
private fun PhField(
    value: String,
    label: String,
    type: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction,
    onDone: () -> Unit = {},
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Ph.RadiusLg),
        visualTransformation = if (type == KeyboardType.Password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = type, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = AppPalette.textPrimary,
            unfocusedTextColor = AppPalette.textPrimary,
            focusedBorderColor = AppPalette.greenPrimary,
            unfocusedBorderColor = AppPalette.line,
            focusedLabelColor = AppPalette.greenPrimary,
            unfocusedLabelColor = AppPalette.textSecondary,
            cursorColor = AppPalette.greenPrimary,
        ),
    )
}
