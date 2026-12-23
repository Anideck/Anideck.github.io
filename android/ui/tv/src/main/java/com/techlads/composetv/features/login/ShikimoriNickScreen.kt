@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.login

import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.techlads.composetv.feature.auth.ShikimoriNickState
import com.techlads.composetv.feature.auth.ShikimoriNickViewModel
import com.techlads.composetv.theme.AppBg
import com.techlads.composetv.theme.AppLine
import com.techlads.composetv.theme.AppSurfaceVar
import com.techlads.composetv.theme.AppTextHint
import com.techlads.composetv.theme.AppTextPrimary
import com.techlads.composetv.theme.AppTextSecondary
import com.techlads.composetv.theme.GreenPrimary
import com.techlads.composetv.theme.RedDestructive
import com.techlads.composetv.ui.common.design.AD

/**
 * Вход, «Только список по нику»: вводим ник Shikimori, подтягиваем публичный профиль и список.
 * Без входа оценки и статусы менять нельзя, пока не выполнен полный вход (QR или «Войти на этом экране»).
 * OK на поле открывает системную клавиатуру Android TV, «Назад» возвращает на QR.
 */
@Composable
fun ShikimoriNickScreen(
    onDone: () -> Unit,
    onBack: () -> Unit,
    viewModel: ShikimoriNickViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var nick by remember { mutableStateOf("") }
    val fieldFocus = remember { FocusRequester() }
    val checking = state is ShikimoriNickState.Checking

    BackHandler(onBack = onBack)
    LaunchedEffect(Unit) { runCatching { fieldFocus.requestFocus() } }

    Box(Modifier.fillMaxSize().background(AppBg), contentAlignment = Alignment.Center) {
        Column(Modifier.width(420.dp)) {
            Text("Список по нику", color = AppTextPrimary, style = TvText.Title, fontWeight = FontWeight.Bold)
            Text(
                "Введите ник на Shikimori. Пароль не нужен, но оценки и статусы менять не получится.",
                color = AppTextSecondary, style = TvText.Body, modifier = Modifier.padding(top = Tv.Space.Sm),
            )

            OutlinedTextField(
                value = nick,
                onValueChange = { nick = it; viewModel.clearError() },
                label = { Text("Ник Shikimori", color = AppTextHint) },
                singleLine = true,
                enabled = !checking,
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp).focusRequester(fieldFocus),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { viewModel.submit(nick, onDone) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = AppTextPrimary,
                    unfocusedTextColor = AppTextPrimary,
                    focusedBorderColor = AppTextPrimary,
                    unfocusedBorderColor = AppLine,
                    cursorColor = GreenPrimary,
                    focusedLabelColor = GreenPrimary,
                    focusedContainerColor = AppSurfaceVar,
                    unfocusedContainerColor = AppSurfaceVar,
                ),
            )

            (state as? ShikimoriNickState.Error)?.let {
                Text(it.message, color = RedDestructive, style = TvText.Meta, modifier = Modifier.padding(top = 10.dp))
            }

            Column(Modifier.padding(top = 20.dp)) {
                WideButton(if (checking) "Ищем…" else "Показать список", { if (!checking) viewModel.submit(nick, onDone) })
                WideButton("Назад", onBack, Modifier.padding(top = Tv.Space.Sm))
            }
        }
    }
}
