@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv

import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.widgets.TvButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.techlads.composetv.data.update.UpdateManager
import com.techlads.composetv.theme.AppSurface
import com.techlads.composetv.theme.AppSurfaceVar
import com.techlads.composetv.theme.AppTextPrimary
import com.techlads.composetv.theme.AppTextSecondary
import com.techlads.composetv.theme.GreenLight
import com.techlads.composetv.theme.GreenPrimary
import com.techlads.composetv.theme.GreenTint
import java.util.Locale

/**
 * Окно обновления поверх приложения. Подписано на UpdateManager.state и само показывается и скрывается:
 * доступна версия, загрузка, нужно разрешение на установку, подтверждение установки, ошибка.
 * Обязательное обновление нельзя закрыть кнопкой «Назад».
 */
@Composable
fun UpdateDialogHost() {
    val state by UpdateManager.state.collectAsState()
    when (val s = state) {
        UpdateManager.State.Idle, UpdateManager.State.Checking -> Unit

        is UpdateManager.State.Available -> UpdateFrame(
            title = "Доступна версия ${s.info.version}",
            dismissible = !s.info.mandatory,
            onDismiss = { UpdateManager.dismiss() },
            body = {
                Text(
                    text = "Размер: ${sizeText(s.info.sizeBytes)}" + if (s.info.mandatory) ". Обновление обязательное." else "",
                    color = AppTextSecondary, style = MaterialTheme.typography.bodyMedium,
                )
                if (s.info.notes.isNotEmpty()) {
                    Spacer(Modifier.height(Tv.Space.Md))
                    Text(
                        text = s.info.notes.take(6).joinToString("\n") { "• $it" },
                        color = AppTextPrimary, style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            buttons = { focus ->
                UBtn("Обновить", primary = true, focus = focus) { UpdateManager.startDownload() }
                if (!s.info.mandatory) {
                    UBtn("Позже", primary = false) { UpdateManager.dismiss() }
                    UBtn("Пропустить", primary = false) { UpdateManager.skipVersion() }
                }
            },
        )

        is UpdateManager.State.Downloading -> UpdateFrame(
            title = "Загрузка обновления",
            dismissible = false,
            onDismiss = {},
            body = {
                if (s.progress < 0f) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = GreenPrimary, trackColor = AppSurfaceVar)
                else LinearProgressIndicator(progress = s.progress, modifier = Modifier.fillMaxWidth(), color = GreenPrimary, trackColor = AppSurfaceVar)
                Spacer(Modifier.height(Tv.Space.Sm))
                Text(
                    text = if (s.progress < 0f) "Скачиваем…" else "${(s.progress * 100).toInt()}% из ${sizeText(s.info.sizeBytes)}",
                    color = AppTextSecondary, style = MaterialTheme.typography.bodyMedium,
                )
            },
            buttons = { focus -> UBtn("Отмена", primary = false, focus = focus) { UpdateManager.cancel() } },
        )

        is UpdateManager.State.NeedInstallPermission -> UpdateFrame(
            title = "Нужно разрешение",
            dismissible = true,
            onDismiss = { UpdateManager.dismiss() },
            body = {
                Text(
                    text = "Android просит разрешить установку из этого приложения. Нажмите «Открыть настройки», включите разрешение, " +
                        "вернитесь сюда и нажмите «Продолжить».",
                    color = AppTextSecondary, style = MaterialTheme.typography.bodyMedium,
                )
            },
            buttons = { focus ->
                UBtn("Открыть настройки", primary = true, focus = focus) { UpdateManager.openInstallPermissionSettings() }
                UBtn("Продолжить", primary = false) { UpdateManager.startDownload() }
                UBtn("Отмена", primary = false) { UpdateManager.dismiss() }
            },
        )

        is UpdateManager.State.Installing -> UpdateFrame(
            title = "Подтвердите установку",
            dismissible = true,
            onDismiss = { UpdateManager.dismiss() },
            body = {
                Text(
                    text = "Откроется системное окно установки. Подтвердите его, после установки приложение перезапустится.",
                    color = AppTextSecondary, style = MaterialTheme.typography.bodyMedium,
                )
            },
            buttons = { focus -> UBtn("Закрыть", primary = false, focus = focus) { UpdateManager.dismiss() } },
        )

        is UpdateManager.State.UpToDate -> UpdateFrame(
            title = "Обновлений нет",
            dismissible = true,
            onDismiss = { UpdateManager.dismiss() },
            body = { Text("Установлена последняя версия ${s.versionName}.", color = AppTextSecondary, style = MaterialTheme.typography.bodyMedium) },
            buttons = { focus -> UBtn("OK", primary = true, focus = focus) { UpdateManager.dismiss() } },
        )

        is UpdateManager.State.Failed -> UpdateFrame(
            title = "Не получилось",
            dismissible = true,
            onDismiss = { UpdateManager.dismiss() },
            body = { Text(s.message, color = AppTextSecondary, style = MaterialTheme.typography.bodyMedium) },
            buttons = { focus ->
                UBtn("Повторить", primary = true, focus = focus) { if (s.info != null) UpdateManager.startDownload() else UpdateManager.checkNow() }
                UBtn("Закрыть", primary = false) { UpdateManager.dismiss() }
            },
        )
    }
}

private fun sizeText(bytes: Long): String = String.format(Locale.getDefault(), "%.1f МБ", bytes / 1048576.0)

@Composable
private fun UpdateFrame(
    title: String,
    dismissible: Boolean,
    onDismiss: () -> Unit,
    body: @Composable ColumnScope.() -> Unit,
    buttons: @Composable RowScope.(FocusRequester) -> Unit,
) {
    val focus = remember(title) { FocusRequester() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = dismissible, dismissOnClickOutside = false),
    ) {
        Card(
            shape = RoundedCornerShape(Tv.Radius.Xxl),
            colors = CardDefaults.cardColors(containerColor = AppSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            modifier = Modifier.width(560.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 28.dp, vertical = Tv.Space.Xl)) {
                // Иконка и название берутся у приложения (манифест), а не зашиты в тексте.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(rememberAppLabel(), style = MaterialTheme.typography.titleMedium, color = GreenPrimary, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.height(14.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, color = AppTextPrimary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                body()
                Spacer(Modifier.height(Tv.Space.Xl))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Tv.Space.Md)) { buttons(focus) }
            }
        }
    }
    LaunchedEffect(title) { runCatching { focus.requestFocus() } }
}

@Composable
private fun RowScope.UBtn(text: String, primary: Boolean, focus: FocusRequester? = null, onClick: () -> Unit) {
    val mod = Modifier.weight(1f).let { if (focus != null) it.focusRequester(focus) else it }
    val label: @Composable RowScope.() -> Unit = { Text(text, fontWeight = if (primary) FontWeight.Bold else FontWeight.Medium) }
    if (primary) {
        TvButton(
            onClick = onClick,
            modifier = mod,
            colors = ButtonDefaults.colors(
                containerColor = GreenPrimary, focusedContainerColor = GreenLight, pressedContainerColor = GreenLight,
                contentColor = Color.White, focusedContentColor = Color.White,
            ),
            shape = ButtonDefaults.shape(shape = RoundedCornerShape(Tv.Radius.Lg)),
            content = label,
        )
    } else {
        TvButton(
            onClick = onClick,
            modifier = mod,
            colors = ButtonDefaults.colors(
                containerColor = Color.Transparent, focusedContainerColor = GreenTint, pressedContainerColor = GreenTint,
                contentColor = GreenPrimary, focusedContentColor = GreenPrimary,
            ),
            border = ButtonDefaults.border(
                border = Border(border = BorderStroke(1.5.dp, Color.Gray.copy(alpha = 0.5f))),
                focusedBorder = Border(border = BorderStroke(1.5.dp, Color.Gray.copy(alpha = 0.5f))),
            ),
            shape = ButtonDefaults.shape(shape = RoundedCornerShape(Tv.Radius.Lg)),
            content = label,
        )
    }
}
