@file:OptIn(ExperimentalTvMaterial3Api::class, ExperimentalLayoutApi::class)

package com.techlads.composetv.features.player

import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.foundation.lazy.list.items as tvItems
import androidx.tv.foundation.lazy.list.rememberTvLazyListState
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.techlads.composetv.ui.common.design.ADPlayerButton
import com.techlads.composetv.ui.common.design.ADPlayerHeader
import com.techlads.composetv.ui.common.design.ADPlayerPopover
import com.techlads.composetv.ui.common.design.ADPlayerStepper
import com.techlads.composetv.ui.common.design.ADPlayerTwoLineRow
import com.techlads.composetv.widgets.adInitialFocus

/** Серий в одном блоке очереди. Блоки режут уже загруженный список (подгрузки нет). */
private const val BLOCK_SIZE = 25

/** Ширина панели и поля до краёв. Ширины хватает на ряд «Автопереход · Повтор · Непросмотренные» шрифтом TvText.Meta. */
/** Ширина панели. Уже прежних 336: на ТВ панель не должна наползать на длинное название в «крошке» сверху. */
internal val QUEUE_W = Tv.Player.PopWidth
private val QUEUE_PAD = Tv.Space.Sm

private val Muted = com.techlads.composetv.ui.common.design.PlayerTv.Muted

private fun blockLabel(block: List<QueueItem>): String {
    val a = block.first().number
    val b = block.last().number
    return if (a == b) "$a" else "$a–$b"
}

/**
 * Содержимое панели «Очередь» (внутри ADPanel; панель сама рисует подложку-поповер).
 *
 * Сверху вниз: три переключателя в ряд на всю ширину панели («Автопереход», «Повтор», «Непросмотренные»; панель не закрывают),
 * строка блоков «‹ 1150–1179 ›» (влево/вправо листают блоки по 25 серий, OK открывает сетку всех блоков),
 * затем список серий блока. Фокус при открытии на текущей серии; OK на другой серии вызывает [onPick] (плеер переключает серию
 * и закрывает панель). Счётчик «9 / 28» следит за фокусом.
 *
 * [items] должен быть стабильным на всё время показа панели (плеер читает его один раз при открытии).
 */
@Composable
fun PlayerQueuePanel(
    items: List<QueueItem>,
    currentNumber: Int,
    autoNext: Boolean,
    onAutoNext: (Boolean) -> Unit,
    repeat: Boolean,
    onRepeat: (Boolean) -> Unit,
    onPick: (Int) -> Unit,
    maxHeight: Dp,
) {
    // Текущая серия фиксируется на момент открытия: при смене серии панель уже закрывается.
    val current = remember { currentNumber }

    var onlyUnwatched by remember { mutableStateOf(false) }
    val shown = remember(items, onlyUnwatched) {
        if (onlyUnwatched) items.filter { !it.watched || it.number == current } else items
    }
    val blocks = remember(shown) { shown.chunked(BLOCK_SIZE) }
    var blockIndex by remember(blocks) {
        mutableStateOf(blocks.indexOfFirst { b -> b.any { it.number == current } }.coerceAtLeast(0))
    }
    val block = blocks.getOrNull(blockIndex).orEmpty()

    val positionOf = remember(items) { items.withIndex().associate { it.value.number to it.index + 1 } }
    var focusedPos by remember { mutableStateOf(positionOf[current] ?: 1) }

    var showGrid by remember { mutableStateOf(false) }

    val autoReq = remember { FocusRequester() }
    val repeatReq = remember { FocusRequester() }
    val stepperReq = remember { FocusRequester() }
    val toggleReq = remember { FocusRequester() }
    val firstRowReq = remember { FocusRequester() }

    // Куда поставить фокус, когда содержимое сменится (после сетки блоков). Строки ленивые — пробуем по кадрам.
    var pending by remember { mutableStateOf<FocusRequester?>(null) }
    LaunchedEffect(pending, showGrid) {
        val target = pending ?: return@LaunchedEffect
        if (showGrid) return@LaunchedEffect
        repeat(20) {
            withFrameNanos { }
            if (runCatching { target.requestFocus() }.isSuccess) {
                pending = null
                return@LaunchedEffect
            }
        }
        pending = null
    }

    // Back в сетке закрывает только сетку (регистрируется при открытии, поэтому приоритетнее Back панели) и возвращает фокус на строку блоков.
    if (showGrid) BackHandler {
        showGrid = false
        pending = stepperReq
    }

    // Панель по ширине ряда переключателей + минимальные поля; высота — на всё доступное место.
    ADPlayerPopover(
        width = QUEUE_W,
        padding = QUEUE_PAD,
        // Сайдбар как на ПК: от верха экрана до нижней панели, без скруглений и рамки.
        shape = androidx.compose.ui.graphics.RectangleShape,
        bordered = false,
        modifier = Modifier.height(maxHeight),
    ) {
        if (showGrid) {
            BlocksGrid(
                blocks = blocks,
                selected = blockIndex,
                onPickBlock = { i ->
                    blockIndex = i
                    showGrid = false
                    pending = firstRowReq
                },
            )
        } else {
            ADPlayerHeader("Очередь", first = true)
            Text(
                "$focusedPos / ${items.size}", color = Muted, style = TvText.Caption,
                modifier = Modifier.padding(start = 3.dp, bottom = 6.dp),
            )
            // Три переключателя в одну строку по центру: «Автопереход», «Повтор», «Непросмотренные». Панель не закрывают.
            // Две строки: «Автопереход» и «Повтор» делят ширину, «Непросмотренные» на всю ширину (в одну строку не влезало и обрезалось).
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ADPlayerButton(
                    text = "Автопереход", active = autoNext, onClick = { onAutoNext(!autoNext) }, center = true,
                    modifier = Modifier.weight(1f).focusRequester(autoReq).focusProperties { down = toggleReq },
                )
                ADPlayerButton(
                    text = "Повтор", active = repeat, onClick = { onRepeat(!repeat) }, center = true,
                    modifier = Modifier.weight(1f).focusRequester(repeatReq).focusProperties { down = toggleReq },
                )
            }
            Spacer(Modifier.height(5.dp))
            ADPlayerButton(
                text = "Непросмотренные", active = onlyUnwatched, center = true,
                onClick = { onlyUnwatched = !onlyUnwatched },
                modifier = Modifier.fillMaxWidth().focusRequester(toggleReq).focusProperties { down = stepperReq; up = autoReq },
            )
            Spacer(Modifier.height(5.dp))
            // Блоки по 25 серий: «‹ 1–25 ›», OK открывает сетку блоков.
            ADPlayerStepper(
                value = if (block.isEmpty()) "—" else blockLabel(block),
                canDec = blockIndex > 0,
                canInc = blockIndex < blocks.lastIndex,
                onStep = { dir, rep ->
                    // Удержание: не чаще каждого третьего повтора, иначе блоки пролетают мгновенно.
                    if (rep > 0 && rep % 3 != 0) return@ADPlayerStepper true
                    val next = blockIndex + dir
                    if (next in blocks.indices) blockIndex = next
                    true
                },
                modifier = Modifier.fillMaxWidth().focusRequester(stepperReq).focusProperties { up = toggleReq },
                onClick = { showGrid = true },
            )
            Spacer(Modifier.height(5.dp))

            // Список блока. key() сбрасывает прокрутку при смене блока/фильтра; при показе блока с текущей серией
            // список стартует рядом с ней, чтобы стартовый фокус (текущая серия) уже был скомпонован.
            key(blockIndex, onlyUnwatched) {
                val startIdx = block.indexOfFirst { it.number == current }
                    .let { if (it < 0) 0 else (it - 2).coerceAtLeast(0) }
                val listState = rememberTvLazyListState(initialFirstVisibleItemIndex = startIdx)
                TvLazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    // Между строками серий воздух побольше, иначе непросмотренные (без подписи) слипаются.
                    verticalArrangement = Arrangement.spacedBy(Tv.Space.Xs),
                    contentPadding = PaddingValues(vertical = Tv.Space.Xs),
                ) {
                    tvItems(block, key = { it.number }) { item ->
                        val isCurrent = item.number == current
                        val isFirst = item.number == block.first().number
                        ADPlayerTwoLineRow(
                            title = "Серия ${item.number}",
                            subtitle = when {
                                isCurrent -> "Идёт сейчас"
                                item.watched -> "Просмотрено"
                                else -> null
                            },
                            current = isCurrent,
                            onClick = { onPick(item.number) },
                            onFocused = { focusedPos = positionOf[item.number] ?: focusedPos },
                            modifier = Modifier
                                .adInitialFocus(isCurrent)
                                .then(if (isFirst) Modifier.focusRequester(firstRowReq).focusProperties { up = stepperReq } else Modifier),
                        )
                    }
                }
            }
        }
    }
}

/** Компактная сетка всех блоков очереди. Выбор блока закрывает сетку (фокус уйдёт на первую серию блока). */
@Composable
private fun ColumnScope.BlocksGrid(
    blocks: List<List<QueueItem>>,
    selected: Int,
    onPickBlock: (Int) -> Unit,
) {
    val initial = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        repeat(20) {
            withFrameNanos { }
            if (runCatching { initial.requestFocus() }.isSuccess) return@LaunchedEffect
        }
    }
    ADPlayerHeader("Блоки очереди", first = true)
    // Блоков у длинных тайтлов десятки: сетка прокручивается, фокус сам подкручивает видимую область.
    val gridScroll = rememberScrollState()
    androidx.compose.foundation.layout.Column(Modifier.weight(1f, fill = false).verticalScroll(gridScroll)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            blocks.forEachIndexed { i, b ->
                ADPlayerButton(
                    text = blockLabel(b),
                    active = i == selected,
                    onClick = { onPickBlock(i) },
                    modifier = if (i == selected) Modifier.focusRequester(initial) else Modifier,
                )
            }
        }
    }
}
