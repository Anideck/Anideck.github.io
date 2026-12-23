package com.techlads.composetv.phone.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.techlads.composetv.data.update.UpdateManager
import com.techlads.composetv.phone.theme.PhoneGreen
import com.techlads.composetv.phone.theme.PhoneSurface
import com.techlads.composetv.phone.theme.PhoneSurface2
import com.techlads.composetv.phone.theme.PhoneTextHint
import com.techlads.composetv.phone.theme.PhoneTextPrimary
import com.techlads.composetv.phone.theme.PhoneTextSecondary
import java.util.Locale

/**
 * Окно обновления поверх приложения (телефон). Подписано на UpdateManager.state: доступна версия, загрузка,
 * нужно разрешение на установку, подтверждение установки, ошибка. Обязательное обновление закрыть нельзя.
 */
@Composable
fun PhoneUpdateDialogHost() {
    val state by UpdateManager.state.collectAsState()
    when (val s = state) {
        UpdateManager.State.Idle, UpdateManager.State.Checking -> Unit

        is UpdateManager.State.Available -> UDialog(
            title = "Доступна версия ${s.info.version}",
            dismissible = !s.info.mandatory,
            onDismiss = { UpdateManager.dismiss() },
            confirm = "Обновить" to { UpdateManager.startDownload() },
            dismissAction = if (s.info.mandatory) null else "Позже" to { UpdateManager.dismiss() },
        ) {
            Text(
                "Размер: ${sizeText(s.info.sizeBytes)}" + if (s.info.mandatory) ". Обновление обязательное." else "",
                fontSize = 13.sp, color = PhoneTextSecondary,
            )
            if (s.info.notes.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(s.info.notes.take(6).joinToString("\n") { "• $it" }, fontSize = 14.sp, color = PhoneTextPrimary)
            }
            if (!s.info.mandatory) {
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = { UpdateManager.skipVersion() }) { Text("Пропустить эту версию", color = PhoneTextHint, fontSize = 13.sp) }
            }
        }

        is UpdateManager.State.Downloading -> UDialog(
            title = "Загрузка обновления",
            dismissible = false,
            onDismiss = {},
            confirm = "Отмена" to { UpdateManager.cancel() },
        ) {
            if (s.progress < 0f) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = PhoneGreen, trackColor = PhoneSurface2)
            else LinearProgressIndicator(progress = s.progress, modifier = Modifier.fillMaxWidth(), color = PhoneGreen, trackColor = PhoneSurface2)
            Spacer(Modifier.height(8.dp))
            Text(
                if (s.progress < 0f) "Скачиваем…" else "${(s.progress * 100).toInt()}% из ${sizeText(s.info.sizeBytes)}",
                fontSize = 13.sp, color = PhoneTextSecondary,
            )
        }

        is UpdateManager.State.NeedInstallPermission -> UDialog(
            title = "Нужно разрешение",
            dismissible = true,
            onDismiss = { UpdateManager.dismiss() },
            confirm = "Открыть настройки" to { UpdateManager.openInstallPermissionSettings() },
            dismissAction = "Отмена" to { UpdateManager.dismiss() },
        ) {
            Text(
                "Android просит разрешить установку из этого приложения. Включите разрешение в настройках, вернитесь сюда и нажмите «Продолжить».",
                fontSize = 14.sp, color = PhoneTextSecondary,
            )
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = { UpdateManager.startDownload() }) { Text("Продолжить", color = PhoneGreen, fontWeight = FontWeight.SemiBold) }
        }

        is UpdateManager.State.Installing -> UDialog(
            title = "Подтвердите установку",
            dismissible = true,
            onDismiss = { UpdateManager.dismiss() },
            confirm = "Закрыть" to { UpdateManager.dismiss() },
        ) {
            Text("Откроется системное окно установки. Подтвердите его, после установки приложение перезапустится.", fontSize = 14.sp, color = PhoneTextSecondary)
        }

        is UpdateManager.State.UpToDate -> UDialog(
            title = "Обновлений нет",
            dismissible = true,
            onDismiss = { UpdateManager.dismiss() },
            confirm = "OK" to { UpdateManager.dismiss() },
        ) {
            Text("Установлена последняя версия ${s.versionName}.", fontSize = 14.sp, color = PhoneTextSecondary)
        }

        is UpdateManager.State.Failed -> UDialog(
            title = "Не получилось",
            dismissible = true,
            onDismiss = { UpdateManager.dismiss() },
            confirm = "Повторить" to { if (s.info != null) UpdateManager.startDownload() else UpdateManager.checkNow() },
            dismissAction = "Закрыть" to { UpdateManager.dismiss() },
        ) {
            Text(s.message, fontSize = 14.sp, color = PhoneTextSecondary)
        }
    }
}

private fun sizeText(bytes: Long): String = String.format(Locale.getDefault(), "%.1f МБ", bytes / 1048576.0)

@Composable
private fun UDialog(
    title: String,
    dismissible: Boolean,
    onDismiss: () -> Unit,
    confirm: Pair<String, () -> Unit>,
    dismissAction: Pair<String, () -> Unit>? = null,
    body: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = dismissible, dismissOnClickOutside = false),
        containerColor = PhoneSurface,
        title = { Text(title, fontWeight = FontWeight.Bold, color = PhoneTextPrimary, style = MaterialTheme.typography.titleMedium) },
        text = { Column { body() } },
        confirmButton = { TextButton(onClick = confirm.second) { Text(confirm.first, color = PhoneGreen, fontWeight = FontWeight.Bold) } },
        dismissButton = dismissAction?.let { a -> { TextButton(onClick = a.second) { Text(a.first, color = PhoneTextHint) } } },
    )
}
