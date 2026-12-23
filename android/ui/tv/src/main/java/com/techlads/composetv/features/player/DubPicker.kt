@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.player

import com.techlads.composetv.ui.common.design.collectIsRemoteFocusedAsState
import com.techlads.composetv.ui.common.design.adPlayerFocus
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import com.techlads.composetv.ui.common.design.adFocusFill
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.foundation.lazy.list.items as tvItems
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.techlads.composetv.data.model.TranslationType

// Панель лежит поверх видео, поэтому фон тёмный в обеих темах; акцент берём из палитры (а не лаймовый литерал).
private val Accent: Color get() = com.techlads.composetv.ui.common.AppPalette.greenBright
private val PanelBg = Color(0xFF14181A)

/** Сколько студий показываем сразу в раскрытом типе; остальные — по кнопке «Весь список». У старых тайтлов их 10–20+. */
internal const val TOP_COUNT = 5

internal fun typeLabel(t: TranslationType): String = when (t) {
    TranslationType.VOICE_RU -> "Озвучка RU"
    TranslationType.SUB_RU   -> "Сабы RU"
    TranslationType.VOICE_UA -> "Озвучка UA"
    TranslationType.SUB_UA   -> "Сабы UA"
    TranslationType.VOICE_EN -> "English Dub"
    TranslationType.SUB_EN   -> "English Subs"
    TranslationType.SUB_JP   -> "Japanese Subs"
    TranslationType.RAW      -> "Оригинал"
}

internal fun teamsLabel(n: Int): String {
    val m10 = n % 10; val m100 = n % 100
    val w = when { m100 in 11..14 -> "команд"; m10 == 1 -> "команда"; m10 in 2..4 -> "команды"; else -> "команд" }
    return "$n $w"
}

private fun firstWord(s: String): String = s.trim().split(Regex("\\s+")).firstOrNull().orEmpty().ifBlank { s }

/**
 * Порядок студий: группа с текущей первой, дальше по охвату, «Неизвестная группа» в самый низ.
 * Варианты одной команды (AniLibria 1/2) идут подряд — их объединяет первое слово.
 */
internal fun orderChoices(list: List<TranslationChoice>, currentId: Int): List<TranslationChoice> {
    val groups = list.groupBy { firstWord(it.display) }
    return groups.entries
        .sortedWith(
            compareByDescending<Map.Entry<String, List<TranslationChoice>>> { e -> e.value.any { it.id == currentId } }
                .thenBy { e -> e.key == "Неизвестная" }
                .thenByDescending { e -> e.value.maxOf { it.coverage } }
                .thenByDescending { e -> e.value.maxOf { it.height } }
                .thenBy { e -> e.key.lowercase() }
        )
        .flatMap { e -> e.value.sortedWith(compareByDescending<TranslationChoice> { it.coverage }.thenByDescending { it.height }) }
}

/** Строки вертикального списка панели: заголовок типа → его студии → «Весь список». */
private sealed class PickerItem(val key: String) {
    class Header(val type: TranslationType, val count: Int, val expanded: Boolean, val hasCurrent: Boolean) : PickerItem("h-${type.ordinal}")
    class Studio(val choice: TranslationChoice) : PickerItem("s-${choice.id}")
    class More(val type: TranslationType, val totalCount: Int, val showingAll: Boolean) : PickerItem("m-${type.ordinal}")
}

/**
 * Правая панель выбора студии озвучки в плеере. Один вертикальный список:
 * типы озвучки заголовками, текущий тип раскрыт сразу (первые [TOP_COUNT] студий, фокус на текущей),
 * остальные типы раскрываются по OK, а полный список студий — по кнопке «Весь список».
 * [choices] == null — список ещё грузится; [failed] — загрузка не удалась.
 */
@Composable
fun DubPicker(
    choices: List<TranslationChoice>?,
    failed: Boolean,
    currentId: Int,
    totalEpisodes: Int,
    onSelect: (TranslationChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    com.techlads.composetv.ui.common.design.ADPlayerPopover(
        width = com.techlads.composetv.ui.common.design.Tv.Player.PopTracksWidth,
        modifier = modifier.heightIn(max = 393.dp),
    ) {
        com.techlads.composetv.ui.common.design.ADPlayerHeader("Озвучка и субтитры", first = true)
        when {
            failed -> Text("Не удалось загрузить список переводов", color = Color.White.copy(alpha = 0.7f), style = TvText.Meta)
            choices == null -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(14.dp), color = Accent)
                Text("Загружаем переводы…", color = Color.White.copy(alpha = 0.7f), style = TvText.Meta)
            }
            choices.isEmpty() -> Text("Других переводов на этой серии нет", color = Color.White.copy(alpha = 0.7f), style = TvText.Meta)
            else -> DubPickerContent(choices, currentId, totalEpisodes, onSelect)
        }
    }
}

@Composable
private fun ColumnScope.DubPickerContent(
    choices: List<TranslationChoice>,
    currentId: Int,
    total: Int,
    onSelect: (TranslationChoice) -> Unit,
) {
    val byType = remember(choices) { choices.groupBy { it.type } }
    val usualHeight = remember(choices) {
        choices.filter { it.height > 0 }.groupingBy { it.height }.eachCount().maxByOrNull { it.value }?.key ?: 0
    }
    val currentType = remember(choices, currentId) { choices.firstOrNull { it.id == currentId }?.type }
    // Текущий тип — первым (он же раскрыт), остальные по порядку.
    val types = remember(byType, currentType) {
        byType.keys.sortedWith(compareByDescending<TranslationType> { it == currentType }.thenBy { it.ordinal })
    }
    val single = types.size == 1

    var expandedType by remember(choices) { mutableStateOf<TranslationType?>(currentType ?: types.first()) }
    var showAllFor by remember(choices) { mutableStateOf(setOf<TranslationType>()) }
    var pendingFocusId by remember { mutableStateOf<Int?>(null) }
    val pendingRequester = remember { FocusRequester() }
    // Стартовый фокус — requester каркаса окна (общая точка входа ADPanel), своего запасного нет вне окна.
    val fallbackRequester = remember { FocusRequester() }
    val initialRequester = com.techlads.composetv.widgets.LocalADWindow.current?.initial ?: fallbackRequester

    val items = remember(choices, currentId, expandedType, showAllFor) {
        buildList<PickerItem> {
            for (t in types) {
                val ordered = orderChoices(byType[t].orEmpty(), currentId)
                val open = single || expandedType == t
                if (!single) add(PickerItem.Header(t, ordered.size, open, t == currentType))
                if (open) {
                    val all = t in showAllFor
                    (if (all) ordered else ordered.take(TOP_COUNT)).forEach { add(PickerItem.Studio(it)) }
                    if (ordered.size > TOP_COUNT) add(PickerItem.More(t, ordered.size, all))
                }
            }
        }
    }

    // Стартовый фокус: текущая студия → первая студия → первый заголовок. Строки лениво компонуются,
    // поэтому запрос повторяем по кадрам, пока requester не прицепится (раньше один запрос уходил «в пустоту»).
    val initialKey = remember(choices) {
        (items.firstOrNull { it is PickerItem.Studio && it.choice.id == currentId }
            ?: items.firstOrNull { it is PickerItem.Studio }
            ?: items.first()).key
    }
    LaunchedEffect(choices) {
        repeat(20) {
            withFrameNanos { }
            if (runCatching { initialRequester.requestFocus() }.isSuccess) return@LaunchedEffect
        }
    }
    // После «Весь список» фокус уходит на первую новую студию (кнопка остаётся в конце как «Свернуть»).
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

    val dubListState = androidx.tv.foundation.lazy.list.rememberTvLazyListState()
    TvLazyColumn(
        state = dubListState,
        modifier = Modifier.weight(1f).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Tv.Space.Xxs),
        contentPadding = PaddingValues(vertical = Tv.Space.Xs)
    ) {
        tvItems(items, key = { it.key }) { item ->
            when (item) {
                is PickerItem.Header -> TypeHeaderRow(
                    item = item,
                    focusRequester = if (item.key == initialKey) initialRequester else null,
                    onClick = { expandedType = if (item.expanded) null else item.type }
                )
                is PickerItem.Studio -> DubRow(
                    choice = item.choice,
                    isCurrent = item.choice.id == currentId,
                    total = total,
                    usualHeight = usualHeight,
                    focusRequester = when {
                        item.key == initialKey -> initialRequester
                        item.choice.id == pendingFocusId -> pendingRequester
                        else -> null
                    },
                    onClick = { onSelect(item.choice) }
                )
                is PickerItem.More -> MoreRow(item) {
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

/** Заголовок типа (.aacc): padding 8/10, r10, 13px 600, фон #1b2017, справа «N команд ›/⌄». */
@Composable
private fun TypeHeaderRow(item: PickerItem.Header, focusRequester: FocusRequester?, onClick: () -> Unit) {
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val focused by src.collectIsRemoteFocusedAsState()
    val tv = com.techlads.composetv.ui.common.design.PlayerTv
    val shape = RoundedCornerShape(Tv.Player.ButtonRadius)
    Row(
        Modifier.fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .background(tv.Row, shape)
            .adPlayerFocus(src, shape)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(horizontal = Tv.Space.Sm, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            typeLabel(item.type),
            color = if (item.hasCurrent) tv.Accent else tv.Ink,
            style = TvText.Meta, fontWeight = FontWeight.SemiBold, maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        Text(teamsLabel(item.count), color = tv.Muted, style = TvText.Caption, maxLines = 1)
        Text(if (item.expanded) "⌄" else "›", color = tv.Muted, style = TvText.Meta)
    }
}

@Composable
private fun DubRow(
    choice: TranslationChoice,
    isCurrent: Boolean,
    total: Int,
    usualHeight: Int,
    focusRequester: FocusRequester?,
    onClick: () -> Unit,
) {
    val tag = listOfNotNull(if (choice.isBd) "BD" else null, if (choice.height > 0 && choice.height != usualHeight) "${choice.height}p" else null).joinToString(" · ").ifBlank { null }
    com.techlads.composetv.ui.common.design.ADPlayerRow(
        text = choice.display,
        selected = isCurrent,
        tag = tag,
        modifier = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier,
        onClick = onClick,
    )
}

@Composable
private fun MoreRow(item: PickerItem.More, onClick: () -> Unit) {
    com.techlads.composetv.ui.common.design.ADPlayerRow(
        text = if (item.showingAll) "Свернуть" else "Показать все (${item.totalCount})",
        onClick = onClick,
    )
}
