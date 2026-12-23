@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.details

import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.foundation.lazy.list.items as tvItems
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.NonInteractiveSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.techlads.composetv.data.model.TranslationType
import com.techlads.composetv.features.player.TOP_COUNT
import com.techlads.composetv.features.player.TranslationChoice
import com.techlads.composetv.features.player.orderChoices
import com.techlads.composetv.features.player.teamsLabel
import com.techlads.composetv.features.player.typeLabel
import com.techlads.composetv.theme.AppDivider
import com.techlads.composetv.theme.AppLine
import com.techlads.composetv.theme.AppSurface
import com.techlads.composetv.theme.AppSurfaceVar
import com.techlads.composetv.theme.AppTextHint
import com.techlads.composetv.theme.AppTextPrimary
import com.techlads.composetv.theme.AppTextSecondary
import com.techlads.composetv.theme.GreenPrimary
import com.techlads.composetv.theme.GreenTint
import com.techlads.composetv.ui.common.design.AD
import com.techlads.composetv.widgets.ADDialog
import com.techlads.composetv.widgets.ADDialogButton
import com.techlads.composetv.widgets.ADDialogCard
import com.techlads.composetv.widgets.ADFillSurface
import com.techlads.composetv.widgets.ADOpener
import com.techlads.composetv.widgets.LocalADWindow
import com.techlads.composetv.widgets.adInitialFocus

/**
 * Выбор озвучки на КАРТОЧКЕ тайтла. Светлое окно в том же стиле, что «Мои списки» / «Моя оценка» / меню серии:
 * непрозрачная белая поверхность, строки на AppSurfaceVar, заливка фокуса из общей палитры.
 *
 * Меню озвучки в ПЛЕЕРЕ — это по-прежнему тёмная панель [com.techlads.composetv.features.player.DubPicker];
 * этот файл её не затрагивает. Логика (группировка по типам, порядок студий, «Показать все») та же, что в плеере.
 *
 * [choices] == null — список грузится; [failed] — загрузка не удалась.
 */
@Composable
fun CardDubDialog(
    choices: List<TranslationChoice>?,
    failed: Boolean,
    currentId: Int,
    onSelect: (TranslationChoice) -> Unit,
    onDismiss: () -> Unit,
    opener: ADOpener? = null,
) {
    val hasList = !failed && !choices.isNullOrEmpty()
    val current = choices?.firstOrNull { it.id == currentId }
    ADDialog(onDismiss = onDismiss, opener = opener) {
        ADDialogCard(
            title = "Озвучка и субтитры",
            subtitle = current?.let { "Сейчас: ${it.display}" },
            subtitleColor = GreenPrimary,
            width = Tv.Dialog.WidthCompactWide, compact = true, scrollable = false,
            actions = {
                // Пока списка нет (загрузка/ошибка/пусто), стартовый фокус — на «Закрыть».
                ADDialogButton("Закрыть", onDismiss, Modifier.weight(1f), initialFocus = !hasList)
            },
        ) {
            when {
                failed -> Hint("Не удалось загрузить список переводов")
                choices == null -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tv.Space.Md)) {
                    androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(18.dp), color = GreenPrimary, strokeWidth = Tv.Space.Xxs)
                    Text("Загружаем переводы…", color = AppTextSecondary, style = TvText.Meta)
                }
                choices.isEmpty() -> Hint("Других переводов на этой серии нет")
                else -> CardDubList(choices, currentId, onSelect)
            }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, color = AppTextSecondary, style = TvText.Meta)
}

private sealed class CardDubItem(val key: String) {
    class Header(val type: TranslationType, val count: Int, val expanded: Boolean, val hasCurrent: Boolean) : CardDubItem("h-${type.ordinal}")
    class Studio(val choice: TranslationChoice) : CardDubItem("s-${choice.id}")
    class More(val type: TranslationType, val total: Int, val showingAll: Boolean) : CardDubItem("m-${type.ordinal}")
}

/**
 * [currentId] задаёт порядок и стартовый фокус (текущая студия идёт первой). [pickedId] — какая строка отмечена точкой;
 * по умолчанию та же. Окно «Скачать серию» отмечает выбор, не переставляя строки, поэтому передаёт их раздельно.
 */
@Composable
internal fun CardDubList(
    choices: List<TranslationChoice>, currentId: Int, onSelect: (TranslationChoice) -> Unit,
    pickedId: Int = currentId,
) {
    val byType = remember(choices) { choices.groupBy { it.type } }
    val currentType = remember(choices, currentId) { choices.firstOrNull { it.id == currentId }?.type }
    val types = remember(byType, currentType) {
        byType.keys.sortedWith(compareByDescending<TranslationType> { it == currentType }.thenBy { it.ordinal })
    }
    val single = types.size == 1

    var expandedType by remember(choices) { mutableStateOf<TranslationType?>(currentType ?: types.first()) }
    var showAllFor by remember(choices) { mutableStateOf(setOf<TranslationType>()) }
    var pendingFocusId by remember { mutableStateOf<Int?>(null) }
    val pendingRequester = remember { FocusRequester() }
    val fallbackRequester = remember { FocusRequester() }
    val initialRequester = LocalADWindow.current?.initial ?: fallbackRequester

    val items = remember(choices, currentId, expandedType, showAllFor) {
        buildList<CardDubItem> {
            for (t in types) {
                val ordered = orderChoices(byType[t].orEmpty(), currentId)
                val open = single || expandedType == t
                if (!single) add(CardDubItem.Header(t, ordered.size, open, t == currentType))
                if (open) {
                    val all = t in showAllFor
                    (if (all) ordered else ordered.take(TOP_COUNT)).forEach { add(CardDubItem.Studio(it)) }
                    if (ordered.size > TOP_COUNT) add(CardDubItem.More(t, ordered.size, all))
                }
            }
        }
    }
    // Стартовый фокус: текущая студия → первая студия → первый заголовок (как в плеере).
    val initialKey = remember(choices) {
        (items.firstOrNull { it is CardDubItem.Studio && it.choice.id == currentId }
            ?: items.firstOrNull { it is CardDubItem.Studio }
            ?: items.first()).key
    }
    LaunchedEffect(choices) {
        repeat(20) {
            withFrameNanos { }
            if (runCatching { initialRequester.requestFocus() }.isSuccess) return@LaunchedEffect
        }
    }
    LaunchedEffect(pendingFocusId) {
        if (pendingFocusId == null) return@LaunchedEffect
        repeat(20) {
            withFrameNanos { }
            if (runCatching { pendingRequester.requestFocus() }.isSuccess) {
                pendingFocusId = null
                return@LaunchedEffect
            }
        }
        pendingFocusId = null
    }

    TvLazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Tv.Space.Xs),
        contentPadding = PaddingValues(vertical = Tv.Space.Xxs),
    ) {
        tvItems(items, key = { it.key }) { item ->
            when (item) {
                is CardDubItem.Header -> TypeRow(
                    item,
                    if (item.key == initialKey) Modifier.focusRequester(initialRequester) else Modifier,
                ) { expandedType = if (item.expanded) null else item.type }
                is CardDubItem.Studio -> StudioRow(
                    item.choice, item.choice.id == pickedId,
                    when {
                        item.key == initialKey -> Modifier.focusRequester(initialRequester)
                        item.choice.id == pendingFocusId -> Modifier.focusRequester(pendingRequester)
                        else -> Modifier
                    },
                ) { onSelect(item.choice) }
                is CardDubItem.More -> MoreRow(item) {
                    if (item.showingAll) {
                        showAllFor = showAllFor - item.type
                    } else {
                        showAllFor = showAllFor + item.type
                        pendingFocusId = orderChoices(byType[item.type].orEmpty(), currentId).getOrNull(TOP_COUNT)?.id
                    }
                }
            }
        }
    }
}

/** Заголовок типа: белая плашка с рамкой (как карточки выбора источника), справа «N команд ›/⌄». */
@Composable
private fun TypeRow(item: CardDubItem.Header, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(Tv.Space.Md)
    ADFillSurface(
        onClick = onClick, shape = shape, containerColor = AppSurface,
        modifier = modifier.fillMaxWidth().height(Tv.Dialog.CompactRowHeight).border(BorderStroke(1.dp, AppLine), shape),
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = Tv.Space.Md),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tv.Space.Sm),
        ) {
            Text(
                typeLabel(item.type), color = if (item.hasCurrent) GreenPrimary else AppTextPrimary,
                style = TvText.Meta, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f),
            )
            Text(teamsLabel(item.count), color = AppTextHint, style = TvText.Caption, maxLines = 1)
            Text(if (item.expanded) "⌄" else "›", color = AppTextHint, style = TvText.Meta)
        }
    }
}

/** Студия: строка на AppSurfaceVar, выбранная — зелёный тинт + точка (как строки «Мои списки»). */
@Composable
private fun StudioRow(choice: TranslationChoice, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val tag = listOfNotNull(if (choice.isBd) "BD" else null, if (choice.height > 0) "${choice.height}p" else null).joinToString(" · ").ifBlank { null }
    ADFillSurface(
        onClick = onClick, shape = RoundedCornerShape(Tv.Space.Md),
        containerColor = if (selected) GreenTint else AppSurfaceVar,
        modifier = modifier.fillMaxWidth().height(Tv.Dialog.CompactRowHeight),
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = Tv.Space.Md),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tv.Space.Sm),
        ) {
            Text(
                choice.display, color = if (selected) GreenPrimary else AppTextPrimary, style = TvText.Meta,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            if (tag != null) Text(tag, color = AppTextHint, style = TvText.Caption, maxLines = 1)
            if (selected) Box(Modifier.size(Tv.Space.Sm).background(GreenPrimary, CircleShape))
        }
    }
}

@Composable
private fun MoreRow(item: CardDubItem.More, onClick: () -> Unit) {
    ADFillSurface(
        onClick = onClick, shape = RoundedCornerShape(Tv.Space.Md), containerColor = AppSurfaceVar,
        modifier = Modifier.fillMaxWidth().height(Tv.Dialog.CompactRowHeight),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                if (item.showingAll) "Свернуть" else "Показать все (${item.total})",
                color = AppTextSecondary, style = TvText.Meta, textAlign = TextAlign.Center,
            )
        }
    }
}
