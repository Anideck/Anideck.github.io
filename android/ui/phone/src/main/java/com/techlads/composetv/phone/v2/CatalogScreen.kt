package com.techlads.composetv.phone.v2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import com.techlads.composetv.data.model.ShikimoriAnime
import com.techlads.composetv.data.model.ShikimoriGenre
import com.techlads.composetv.data.model.ShikimoriRateStatus
import com.techlads.composetv.data.model.ShikimoriStudio
import com.techlads.composetv.features.catalog.CATALOG_DURATION_OPTIONS
import com.techlads.composetv.features.catalog.CATALOG_KIND_OPTIONS
import com.techlads.composetv.features.catalog.CATALOG_ORDER_OPTIONS
import com.techlads.composetv.features.catalog.CATALOG_ORIGIN_OPTIONS
import com.techlads.composetv.features.catalog.CATALOG_RATING_OPTIONS
import com.techlads.composetv.features.catalog.CATALOG_STATUS_OPTIONS
import com.techlads.composetv.features.catalog.CatalogFilters
import com.techlads.composetv.features.catalog.CatalogViewModel
import com.techlads.composetv.features.catalog.MY_LIST_NONE
import com.techlads.composetv.features.catalog.MY_LIST_NONE_LABEL
import com.techlads.composetv.features.catalog.catalogYearOptions
import com.techlads.composetv.features.catalog.recentSeasonOptions
import com.techlads.composetv.features.catalog.yearLabel
import com.techlads.composetv.phone.theme.PhonePosterImage
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.ui.common.design.adClickable
import kotlinx.coroutines.delay

/** Пауза после последнего символа в строке поиска перед перезагрузкой каталога. */
private const val SEARCH_DELAY_MS = 400L

/** Каталог: поиск, сортировка, кнопка фильтров, переключатель «сетка / список» и бесконечная прокрутка. */
@Composable
fun PhCatalogScreen(
    onSeriesClick: (Int) -> Unit,
    viewModel: CatalogViewModel = hiltViewModel(),
) {
    val items by viewModel.items.collectAsState()
    val filters by viewModel.filters.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val hasMore by viewModel.hasMore.collectAsState()
    val failed by viewModel.failed.collectAsState()
    val genres by viewModel.genres.collectAsState()
    val studios by viewModel.studios.collectAsState()
    var showFilters by rememberSaveable { mutableStateOf(false) }
    val docked = !rememberIsPhone()
    val columns = rememberPosterColumns(if (docked && showFilters) PhFiltersPanelWidth else 0.dp)
    var asList by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf(filters.search) }

    // Поиск уходит на сервер не на каждую букву, а когда пользователь перестал печатать.
    LaunchedEffect(query) {
        if (query.trim() == viewModel.filters.value.search) return@LaunchedEffect
        delay(SEARCH_DELAY_MS)
        viewModel.setSearch(query.trim())
    }

    val shown = remember(items) { items.distinctBy { it.id } }
    val countText = when {
        shown.isEmpty() -> ""
        hasMore -> "Загружено: ${shown.size}+"
        else -> "Найдено: ${shown.size}"
    }

    Row(Modifier.fillMaxSize()) {
    Box(Modifier.weight(1f).fillMaxHeight()) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(if (asList) 1 else columns),
        modifier = Modifier.fillMaxSize().background(AppPalette.bg),
        contentPadding = PaddingValues(Ph.Lg),
        verticalArrangement = Arrangement.spacedBy(if (asList) Ph.Sm else Ph.Xl),
        horizontalArrangement = Arrangement.spacedBy(Ph.Lg),
    ) {
        catFull {
            Column(verticalArrangement = Arrangement.spacedBy(Ph.Lg)) {
                Text("Каталог", color = AppPalette.textPrimary, style = PhText.Title)
                // Планшет: поиск, сортировка и фильтры в одной строке (как в макете), телефон — фильтры ниже.
                val tablet = !rememberIsPhone()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Ph.Sm)) {
                    CatSearchField(query, { query = it }, if (tablet) Modifier.width(280.dp) else Modifier.weight(1f))
                    CatSortButton(filters.order) { viewModel.applyFilters(filters.copy(order = it)) }
                    if (tablet) {
                        CatOutlineButton(
                            label = filters.summary,
                            icon = Icons.Rounded.Tune,
                            highlighted = filters.activeCount > 0,
                            modifier = Modifier.widthIn(max = 360.dp),
                        ) { showFilters = true }
                    }
                }
                if (!tablet) {
                    CatOutlineButton(
                        label = filters.summary,
                        icon = Icons.Rounded.Tune,
                        highlighted = filters.activeCount > 0,
                        modifier = Modifier.widthIn(max = 360.dp),
                    ) { showFilters = true }
                }
                CatLine()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(countText, color = AppPalette.textSecondary, style = PhText.Meta, modifier = Modifier.weight(1f))
                    CatViewToggle(asList) { asList = it }
                }
            }
        }

        when {
            shown.isEmpty() && failed -> catFull { CatMessage("Не удалось загрузить каталог", "Нажмите, чтобы повторить") { viewModel.loadMore() } }
            shown.isEmpty() && (isLoading || hasMore) -> catFull {
                // Если страница пришла пустой после клиентского отбора, а страницы ещё есть — берём следующую.
                LaunchedEffect(isLoading) { if (!isLoading) viewModel.loadMore() }
                CatSkeleton(columns)
            }
            shown.isEmpty() -> catFull {
                CatMessage(
                    title = "Ничего не найдено",
                    hint = if (filters.activeCount > 0) "Нажмите, чтобы сбросить фильтры" else "Измените запрос",
                ) {
                    if (filters.activeCount > 0) viewModel.applyFilters(CatalogFilters(order = filters.order, search = filters.search))
                }
            }
            else -> {
                items(shown, key = { it.id }) { anime ->
                    if (asList) CatListRow(anime) { onSeriesClick(anime.id) }
                    else PhPosterCard(
                        anime = anime,
                        onClick = { onSeriesClick(anime.id) },
                        badge = catBadge(anime),
                        progress = catProgress(anime),
                    )
                }
                when {
                    failed -> catFull { CatMessage("Не удалось загрузить ещё", "Нажмите, чтобы повторить") { viewModel.loadMore() } }
                    hasMore -> catFull {
                        // Сентинел в конце сетки: как только он попал на экран, просим следующую страницу.
                        LaunchedEffect(shown.size) { viewModel.loadMore() }
                        Box(Modifier.fillMaxWidth().height(Ph.Touch), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(24.dp), color = AppPalette.greenPrimary, strokeWidth = 2.dp)
                        }
                    }
                }
            }
        }
    }

    }
    if (showFilters) {
        CatFiltersDialog(
            filters = filters,
            genres = genres,
            studios = studios,
            footer = countText,
            onChange = viewModel::applyFiltersDebounced,
            onReset = { viewModel.applyFilters(CatalogFilters(order = filters.order, search = filters.search)) },
            onClose = { showFilters = false },
            docked = docked,
        )
    }
    }
}

private fun LazyGridScope.catFull(content: @Composable LazyGridItemScope.() -> Unit) =
    item(span = { GridItemSpan(maxLineSpan) }, content = content)

/** Метка в углу постера: ход выхода серий («8/12»), «Анонс» или «Завершено». */
private fun catBadge(a: ShikimoriAnime): String? = when (a.status) {
    "anons" -> "Анонс"
    "ongoing" -> if (a.episodesAired > 0) "${a.episodesAired}/${if (a.episodes > 0) a.episodes.toString() else "?"}" else null
    "released" -> if (a.episodes > 0) "${a.episodes}/${a.episodes}" else "Завершено"
    else -> null
}

/** Полоска на постере: сколько серий уже просмотрено, если тайтл есть в списке пользователя. */
private fun catProgress(a: ShikimoriAnime): Float {
    val rate = a.userRate ?: return 0f
    return if (a.episodes > 0 && rate.episodes > 0) rate.episodes.toFloat() / a.episodes else 0f
}

// ─────────────────────────────── Элементы экрана ───────────────────────────────

@Composable
private fun CatLine() = Box(Modifier.fillMaxWidth().height(1.dp).background(AppPalette.line))

@Composable
private fun CatSearchField(value: String, onChange: (String) -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(Ph.RadiusLg)
    Row(
        modifier.height(Ph.ButtonHeight).clip(shape).background(AppPalette.surface).border(1.dp, AppPalette.line, shape).padding(start = Ph.Md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, null, tint = AppPalette.textSecondary, modifier = Modifier.size(16.dp))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = PhText.Body.copy(color = AppPalette.textPrimary),
            cursorBrush = SolidColor(AppPalette.greenPrimary),
            modifier = Modifier.weight(1f).padding(start = Ph.Sm),
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text("Поиск…", color = AppPalette.textSecondary, style = PhText.Body)
                    field()
                }
            },
        )
        if (value.isNotEmpty()) {
            Box(Modifier.size(Ph.ButtonHeight).adClickable { onChange("") }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, "Очистить", tint = AppPalette.textSecondary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun CatOutlineButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    trailing: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(Ph.RadiusLg)
    Row(
        modifier.height(Ph.ButtonHeight).clip(shape)
            .background(if (highlighted) AppPalette.greenTint else AppPalette.surface)
            .border(1.dp, AppPalette.line, shape)
            .adClickable(onClick = onClick).padding(horizontal = Ph.Md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (trailing) {
            Text(label, color = AppPalette.textPrimary, style = PhText.Button, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Icon(icon, null, tint = AppPalette.textSecondary, modifier = Modifier.size(16.dp))
        } else {
            Icon(icon, null, tint = AppPalette.textSecondary, modifier = Modifier.size(16.dp))
            Text(label, color = AppPalette.textPrimary, style = PhText.Button, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = Ph.Sm))
        }
    }
}

@Composable
private fun CatSortButton(order: String, onOrder: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.width(148.dp)) {
        CatOutlineButton(
            label = CATALOG_ORDER_OPTIONS.firstOrNull { it.value == order }?.label ?: "Сортировка",
            icon = Icons.Rounded.ExpandMore,
            modifier = Modifier.fillMaxWidth(),
            trailing = true,
        ) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            CATALOG_ORDER_OPTIONS.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt.label, style = PhText.Body) },
                    onClick = { open = false; onOrder(opt.value) },
                    trailingIcon = if (opt.value == order) {
                        { Icon(Icons.Rounded.Check, null, tint = AppPalette.greenPrimary) }
                    } else null,
                )
            }
        }
    }
}

@Composable
internal fun CatViewToggle(asList: Boolean, labeled: Boolean = false, onChange: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(Ph.RadiusLg)
    Row(Modifier.clip(shape).background(AppPalette.surfaceVar)) {
        listOf(false to Icons.Rounded.GridView, true to Icons.Rounded.ViewList).forEach { (list, icon) ->
            val selected = list == asList
            val tint = if (selected) AppPalette.greenPrimary else AppPalette.textSecondary
            Row(
                Modifier.height(Ph.ButtonHeight).then(if (labeled) Modifier else Modifier.width(Ph.ButtonHeight)).clip(shape)
                    .background(if (selected) AppPalette.greenTint else Color.Transparent)
                    .adClickable { onChange(list) }.padding(horizontal = if (labeled) Ph.Md else 0.dp),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, if (list) "Список" else "Сетка", tint = tint, modifier = Modifier.size(18.dp))
                if (labeled) Text(if (list) "Таблица" else "Крупная сетка", color = tint, style = PhText.Button, maxLines = 1, modifier = Modifier.padding(start = Ph.Sm))
            }
        }
    }
}

@Composable
private fun CatListRow(anime: ShikimoriAnime, onClick: () -> Unit) {
    val shape = RoundedCornerShape(Ph.RadiusLg)
    Row(
        Modifier.fillMaxWidth().adClickable(shape = shape, onClick = onClick)
            .clip(shape).background(AppPalette.surface).padding(Ph.Sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PhonePosterImage(
            url = anime.image.previewUrl, contentDescription = null, fallbackLabel = anime.displayName,
            modifier = Modifier.size(56.dp, 80.dp).clip(RoundedCornerShape(Ph.RadiusSm)),
        )
        Column(Modifier.weight(1f).padding(horizontal = Ph.Md)) {
            Text(anime.displayName, color = AppPalette.textPrimary, style = PhText.Body, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val meta = listOf(kindName(anime.kind), anime.airedOn?.take(4).orEmpty(), catBadge(anime).orEmpty()).filter { it.isNotEmpty() }
            if (meta.isNotEmpty()) Text(meta.joinToString(" · "), color = AppPalette.textSecondary, style = PhText.Meta, modifier = Modifier.padding(top = Ph.Xs))
        }
        if ((anime.scoreValue ?: 0.0) > 0.0) {
            Text("★ ${anime.score}", color = AppPalette.warmInk, style = PhText.Button, modifier = Modifier.padding(end = Ph.Sm))
        }
    }
}

@Composable
private fun CatSkeleton(columns: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(Ph.Lg)) {
        repeat(columns) {
            Box(Modifier.weight(1f).aspectRatio(2f / 3f).clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.surfaceVar))
        }
    }
}

@Composable
private fun CatMessage(title: String, hint: String, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Ph.RadiusLg)).adClickable(onClick = onClick).padding(Ph.Xl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, color = AppPalette.textPrimary, style = PhText.Heading, textAlign = TextAlign.Center)
        Text(hint, color = AppPalette.greenPrimary, style = PhText.Button, textAlign = TextAlign.Center, modifier = Modifier.padding(top = Ph.Sm))
    }
}

// ─────────────────────────────── Панель фильтров ───────────────────────────────

/** Строка раздела. [excluded] — «минус» (в запросе !значение), [round] — одиночный выбор, [onStep] — строка со стрелками «‹ 7 ›». */
private class CatOpt(
    val label: String,
    val checked: Boolean,
    val toggle: () -> Unit,
    val excluded: Boolean = false,
    val round: Boolean = false,
    val value: String? = null,
    val onStep: ((Int) -> Unit)? = null,
)

private class CatSection(val key: String, val title: String, val opts: List<CatOpt>, val searchable: Boolean = false)

/** Трёхпозиционный переключатель, как на ТВ и ПК: включить → исключить → снять. */
private fun <T> cycle(include: Set<T>, exclude: Set<T>, v: T): Pair<Set<T>, Set<T>> = when {
    v in include -> (include - v) to (exclude + v)
    v in exclude -> include to (exclude - v)
    else -> (include + v) to exclude
}

private const val STUDIOS_MAX = 80

/** Шаг границы оценки: 1..10, шаг ниже единицы снимает границу (null). */
private fun stepScore(cur: Int?, d: Int): Int? {
    val n = (cur ?: 0) + d
    return when {
        n < 1 -> null
        n > 10 -> 10
        else -> n
    }
}

/** Пресеты оценки как на ТВ и ПК: подпись, нижняя и верхняя граница. */
private val SCORE_PRESETS = listOf(
    Triple("Лучшее (от 8)", 8, null as Int?),
    Triple("Хорошее (7–8)", 7, 8),
    Triple("Средние (6–7)", 6, 7),
    Triple("Слабые (до 6)", null as Int?, 6),
)

/**
 * Панель фильтров: общая для каталога и «Моих списков». [myScores] != null — режим списка (как на ТВ): без разделов
 * «Мой список» и «Контент», зато с «Моей оценкой» в конце.
 */
@Composable
internal fun CatFiltersDialog(
    filters: CatalogFilters,
    genres: List<ShikimoriGenre>,
    studios: List<ShikimoriStudio>,
    footer: String,
    onChange: (CatalogFilters) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
    myScores: Set<Int>? = null,
    onMyScores: (Set<Int>) -> Unit = {},
    docked: Boolean = false,
) {
    var openKey by rememberSaveable { mutableStateOf<String?>(null) }
    var studioQuery by rememberSaveable { mutableStateOf("") }

    val sections = catSections(filters, genres, studios, studioQuery, onChange, myScores, onMyScores)

    val body: @Composable ColumnScope.() -> Unit = {
        Row(
            Modifier.fillMaxWidth().padding(start = Ph.Lg, end = Ph.Sm).height(Ph.TopBarHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Фильтры", color = AppPalette.textPrimary, style = PhText.Heading, modifier = Modifier.weight(1f))
            Box(
                Modifier.height(Ph.ButtonHeight).clip(RoundedCornerShape(Ph.RadiusLg)).adClickable(onClick = onReset)
                    .padding(horizontal = Ph.Md),
                contentAlignment = Alignment.Center,
            ) { Text("Сбросить", color = AppPalette.textPrimary, style = PhText.Button) }
            Box(Modifier.size(Ph.Touch).adClickable(onClick = onClose), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, "Закрыть", tint = AppPalette.textSecondary, modifier = Modifier.size(20.dp))
            }
        }
        CatLine()
        Text(
            "Повторное нажатие исключает значение, третье снимает его",
            color = AppPalette.textHint, style = PhText.Meta,
            modifier = Modifier.padding(horizontal = Ph.Lg, vertical = Ph.Sm),
        )
        CatLine()

        LazyColumn(Modifier.weight(1f)) {
            sections.forEach { sec ->
                val open = openKey == sec.key
                item(key = "h_${sec.key}") {
                    Row(
                        Modifier.fillMaxWidth().defaultMinSize(minHeight = Ph.Touch)
                            .adClickable { openKey = if (open) null else sec.key }
                            .padding(horizontal = Ph.Lg, vertical = Ph.Sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(sec.title, color = AppPalette.textPrimary, style = PhText.Button, modifier = Modifier.weight(1f))
                        val picked = sec.opts.count { it.checked || it.excluded }
                        if (picked > 0 && !open) {
                            Text(picked.toString(), color = AppPalette.greenPrimary, style = PhText.Button, modifier = Modifier.padding(end = Ph.Sm))
                        }
                        Icon(
                            if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null,
                            tint = AppPalette.textSecondary, modifier = Modifier.size(20.dp),
                        )
                    }
                }
                if (open) {
                    if (sec.searchable) item(key = "q_${sec.key}") {
                        CatSearchField(studioQuery, { studioQuery = it }, Modifier.fillMaxWidth().padding(horizontal = Ph.Lg, vertical = Ph.Sm))
                    }
                    items(sec.opts.size, key = { "o_${sec.key}_$it" }) { i -> CatOptRow(sec.opts[i]) }
                    item(key = "s_${sec.key}") { Spacer(Modifier.height(Ph.Sm)) }
                }
                item(key = "d_${sec.key}") { CatLine() }
            }
        }

        CatLine()
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Ph.Lg, vertical = Ph.Md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(footer, color = AppPalette.textHint, style = PhText.Meta, modifier = Modifier.weight(1f))
            Box(
                Modifier.height(Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.greenPrimary)
                    .adClickable(onClick = onClose).padding(horizontal = Ph.Xl),
                contentAlignment = Alignment.Center,
            ) { Text("Готово", color = Color.White, style = PhText.Button) }
        }
    }

    if (docked) {
        // Планшет: панель встроена в экран справа, содержимое рядом сужается и не перекрывается.
        Row(Modifier.fillMaxHeight()) {
            Box(Modifier.width(1.dp).fillMaxHeight().background(AppPalette.line))
            Column(Modifier.width(PhFiltersPanelWidth).fillMaxHeight().background(AppPalette.surface)) { body() }
        }
    } else {
        Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            val shape = RoundedCornerShape(Ph.RadiusXl)
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose)
                    .padding(horizontal = Ph.Lg, vertical = Ph.Xl),
            ) {
                Column(
                    Modifier.fillMaxSize().clip(shape).background(AppPalette.surface).border(1.dp, AppPalette.line, shape)
                        // Клики внутри панели не должны проваливаться на затемнение и закрывать её.
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
                ) { body() }
            }
        }
    }
}

@Composable
private fun CatOptRow(o: CatOpt) {
    val step = o.onStep
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp)
            .let { if (step == null) it.adClickable(onClick = o.toggle) else it }
            .padding(horizontal = Ph.Lg, vertical = Ph.Xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (step == null) {
            CatCheck(o.checked, o.excluded, o.round)
            Text(o.label, color = AppPalette.textPrimary, style = PhText.Body, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = Ph.Md))
        } else {
            Text(o.label, color = AppPalette.textPrimary, style = PhText.Body, modifier = Modifier.weight(1f))
            Box(Modifier.size(Ph.Touch).adClickable { step(-1) }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.ChevronLeft, "Меньше", tint = AppPalette.textSecondary)
            }
            Text(o.value ?: "—", color = AppPalette.textPrimary, style = PhText.Heading, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 28.dp))
            Box(Modifier.size(Ph.Touch).adClickable { step(1) }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.ChevronRight, "Больше", tint = AppPalette.textSecondary)
            }
        }
    }
}

/** Чекбокс 20: включён — зелёный с галочкой, исключён — красный с минусом, [round] — кружок (одиночный выбор). */
@Composable
private fun CatCheck(on: Boolean, excluded: Boolean, round: Boolean) {
    val shape: Shape = if (round) CircleShape else RoundedCornerShape(Ph.RadiusSm)
    val accent = if (excluded) AppPalette.red else AppPalette.greenPrimary
    val filled = on || excluded
    Box(
        Modifier.size(20.dp).clip(shape).background(if (filled) accent else Color.Transparent)
            .border(1.5.dp, if (filled) accent else AppPalette.textHint, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (excluded) Icon(Icons.Rounded.Remove, null, Modifier.size(14.dp), tint = Color.White)
        else if (on) Icon(Icons.Rounded.Check, null, Modifier.size(14.dp), tint = Color.White)
    }
}

/** Разделы панели: те же, что на ТВ (по ПК), кроме «Вида» — его заменяет переключатель на экране. */
private fun catSections(
    filters: CatalogFilters,
    genres: List<ShikimoriGenre>,
    studios: List<ShikimoriStudio>,
    studioQuery: String,
    onChange: (CatalogFilters) -> Unit,
    myScores: Set<Int>?,
    onMyScores: (Set<Int>) -> Unit,
): List<CatSection> {
    val themeGenres = genres.filter { it.kind.equals("theme", true) }
    val demoGenres = genres.filter { it.kind.equals("demographic", true) }
    val plainGenres = genres.filter { !it.kind.equals("theme", true) && !it.kind.equals("demographic", true) }
    fun label(g: ShikimoriGenre) = g.russian.ifBlank { g.name }
    fun genreOpts(list: List<ShikimoriGenre>) = list.map { g ->
        CatOpt(label(g), g.id in filters.genreIds, {
            val (i, e) = cycle(filters.genreIds, filters.genreEx, g.id)
            onChange(filters.copy(genreIds = i, genreEx = e))
        }, excluded = g.id in filters.genreEx)
    }

    return buildList {
        if (myScores == null) add(CatSection("mylist", "Мой список",
            listOf(CatOpt(MY_LIST_NONE_LABEL, MY_LIST_NONE in filters.myListStatusIds, {
                onChange(filters.copy(myListStatusIds = filters.myListStatusIds.let { if (MY_LIST_NONE in it) it - MY_LIST_NONE else it + MY_LIST_NONE }))
            })) + ShikimoriRateStatus.entries.map { st ->
                CatOpt(st.title, st.apiValue in filters.myListStatusIds, {
                    onChange(filters.copy(myListStatusIds = filters.myListStatusIds.let { if (st.apiValue in it) it - st.apiValue else it + st.apiValue }))
                })
            }))
        add(CatSection("status", "Статус", CATALOG_STATUS_OPTIONS.map { o ->
            CatOpt(o.label, o.value in filters.statusIds, {
                val (i, e) = cycle(filters.statusIds, filters.statusEx, o.value); onChange(filters.copy(statusIds = i, statusEx = e))
            }, excluded = o.value in filters.statusEx)
        }))
        add(CatSection("kind", "Тип", CATALOG_KIND_OPTIONS.map { o ->
            CatOpt(o.label, o.value in filters.kindIds, {
                val (i, e) = cycle(filters.kindIds, filters.kindEx, o.value); onChange(filters.copy(kindIds = i, kindEx = e))
            }, excluded = o.value in filters.kindEx)
        }))
        if (plainGenres.isNotEmpty()) add(CatSection("genres", "Жанры", genreOpts(plainGenres)))
        if (demoGenres.isNotEmpty()) add(CatSection("demography", "Демография", genreOpts(demoGenres)))
        if (themeGenres.isNotEmpty()) add(CatSection("themes", "Темы", genreOpts(themeGenres)))
        add(CatSection("year", "Год", catalogYearOptions().map { o ->
            // Год и сезон взаимоисключаются: параметр season у Shikimori один.
            CatOpt(yearLabel(o.value), o.value in filters.yearIds, {
                val (i, e) = cycle(filters.yearIds, filters.yearEx, o.value)
                onChange(filters.copy(yearIds = i, yearEx = e, seasonIds = emptySet()))
            }, excluded = o.value in filters.yearEx)
        }))
        add(CatSection("season", "Сезон", recentSeasonOptions().map { o ->
            CatOpt(o.label, o.value in filters.seasonIds, {
                onChange(filters.copy(
                    seasonIds = filters.seasonIds.let { if (o.value in it) it - o.value else it + o.value },
                    yearIds = emptySet(), yearEx = emptySet(),
                ))
            })
        }))
        add(CatSection("duration", "Длительность серии", CATALOG_DURATION_OPTIONS.map { o ->
            CatOpt(o.label, o.value in filters.durationIds, {
                val (i, e) = cycle(filters.durationIds, filters.durationEx, o.value); onChange(filters.copy(durationIds = i, durationEx = e))
            }, excluded = o.value in filters.durationEx)
        }))
        add(CatSection("rating", "Возрастной рейтинг", CATALOG_RATING_OPTIONS.map { o ->
            CatOpt(o.label, o.value in filters.ratingIds, {
                val (i, e) = cycle(filters.ratingIds, filters.ratingEx, o.value); onChange(filters.copy(ratingIds = i, ratingEx = e))
            }, excluded = o.value in filters.ratingEx)
        }))
        add(CatSection("origin", "Первоисточник", CATALOG_ORIGIN_OPTIONS.map { o ->
            CatOpt(o.label, o.value in filters.originIds, {
                val (i, e) = cycle(filters.originIds, filters.originEx, o.value); onChange(filters.copy(originIds = i, originEx = e))
            }, excluded = o.value in filters.originEx)
        }))

        // Студий больше тысячи: выбранные всегда наверху, остальные по запросу и по алфавиту, всего не больше STUDIOS_MAX.
        val picked = studios.filter { it.id in filters.studioIds || it.id in filters.studioEx }
        val rest = studios.filter { it !in picked && (studioQuery.isBlank() || it.name.contains(studioQuery.trim(), ignoreCase = true)) }
        val shown = picked + rest.take((STUDIOS_MAX - picked.size).coerceAtLeast(0))
        add(CatSection("studios", "Студия", shown.map { s ->
            CatOpt(s.name, s.id in filters.studioIds, {
                val (i, e) = cycle(filters.studioIds, filters.studioEx, s.id); onChange(filters.copy(studioIds = i, studioEx = e))
            }, excluded = s.id in filters.studioEx)
        }, searchable = true))

        // Границы «от» и «до» целыми 1–10 (сервер принимает только целый минимум); перепутанные границы меняются местами.
        fun withScore(min: Int?, max: Int?): CatalogFilters =
            if (min != null && max != null && min > max) filters.copy(scoreMin = max, scoreMax = min)
            else filters.copy(scoreMin = min, scoreMax = max)
        add(CatSection("score", "Оценка",
            SCORE_PRESETS.map { (title, min, max) ->
                val on = filters.scoreMin == min && filters.scoreMax == max
                CatOpt(title, on, {
                    onChange(if (on) filters.copy(scoreMin = null, scoreMax = null) else filters.copy(scoreMin = min, scoreMax = max))
                }, round = true)
            } + listOf(
                CatOpt("От", false, {}, value = filters.scoreMin?.toString() ?: "—",
                    onStep = { d -> onChange(withScore(stepScore(filters.scoreMin, d), filters.scoreMax)) }),
                CatOpt("До", false, {}, value = filters.scoreMax?.toString() ?: "—",
                    onStep = { d -> onChange(withScore(filters.scoreMin, stepScore(filters.scoreMax, d))) }),
            )))
        if (myScores == null) {
            add(CatSection("adult", "Контент", listOf(
                CatOpt("Показывать 18+", !filters.censored, { onChange(filters.copy(censored = !filters.censored)) })
            )))
        } else {
            // «Моя оценка» есть только у записи списка, поэтому отбирается локально.
            add(CatSection("myscore", "Моя оценка", (1..10).map { v ->
                CatOpt(v.toString(), v in myScores, { onMyScores(if (v in myScores) myScores - v else myScores + v) })
            }))
        }
    }
}
