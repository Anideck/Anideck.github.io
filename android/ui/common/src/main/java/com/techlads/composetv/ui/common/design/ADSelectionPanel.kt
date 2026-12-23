package com.techlads.composetv.ui.common.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.techlads.composetv.ui.common.AppPalette

/**
 * Панель «Выбрано: N» (ПК: rounded-lg border bg-card px12 py8 shadow-lg gap6).
 * Показывать снизу по центру, пока выбран хотя бы один эпизод.
 * Действия скачивания пока заглушки: onDownload/onDeleteDownloaded по умолчанию вызывают реестр MissingFeature.
 */
@Composable
fun ADSelectionPanel(
    count: Int,
    onAll: () -> Unit,
    onUnwatched: () -> Unit,
    onNotDownloaded: () -> Unit,
    onReset: () -> Unit,
    onDownload: () -> Unit,
    onDeleteDownloaded: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(Tv.Radius.Lg)
    Row(
        modifier = modifier
            .shadow(8.dp, shape)
            .background(AppPalette.surface, shape)
            .border(BorderStroke(1.dp, AppPalette.line), shape)
            .padding(horizontal = Tv.Selection.PadX, vertical = Tv.Selection.PadY),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Tv.Selection.Gap),
    ) {
        Text(
            "Выбрано: $count",
            color = AppPalette.textPrimary,
            style = TvText.Meta,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(end = Tv.Space.Xs),
        )
        ADButton("Все", onAll, kind = ADButtonKind.Ghost, size = ADButtonSize.Xs)
        ADButton("Непросмотренные", onUnwatched, kind = ADButtonKind.Ghost, size = ADButtonSize.Xs)
        ADButton("Нескачанные", onNotDownloaded, kind = ADButtonKind.Ghost, size = ADButtonSize.Xs)
        ADButton("Сбросить", onReset, kind = ADButtonKind.Ghost, size = ADButtonSize.Xs)
        ADButton("Скачать $count…", onDownload, size = ADButtonSize.Sm)
        ADButton("Удалить скачанные", onDeleteDownloaded, kind = ADButtonKind.Ghost, size = ADButtonSize.Sm)
        ADButton("Отмена", onCancel, kind = ADButtonKind.Ghost, size = ADButtonSize.Sm)
    }
}
