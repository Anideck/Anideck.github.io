package com.techlads.composetv.ui.common.design

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/*
 * Единая точка входа для нижних листов телефона и планшета в портрете (перевод серии, переводчик, оценка,
 * фильтры каталога, действия над записью). Сейчас это тонкая обёртка над ModalBottomSheet без изменения
 * вида; общий вход нужен, чтобы позже в одном месте менять поведение (например, на планшете в ландшафте
 * показывать этот же контент боковой панелью ADSidePanel).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ADSheet(
    onDismiss: () -> Unit,
    containerColor: Color,
    /** true — лист сразу раскрыт на всю доступную высоту (длинное содержимое с кнопкой внизу). */
    skipPartiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartiallyExpanded)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state, containerColor = containerColor, content = content)
}
