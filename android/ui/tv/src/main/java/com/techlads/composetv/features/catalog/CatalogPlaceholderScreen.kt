@file:OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)

package com.techlads.composetv.features.catalog

import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.foundation.lazy.grid.TvGridCells
import androidx.tv.foundation.lazy.grid.TvGridItemSpan
import androidx.tv.foundation.lazy.grid.TvLazyVerticalGrid
import androidx.tv.foundation.lazy.grid.itemsIndexed
import androidx.tv.foundation.lazy.grid.rememberTvLazyGridState
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.techlads.composetv.features.home.ShikimoriAnimeCard
import com.techlads.composetv.data.model.ShikimoriAnime
import com.techlads.composetv.data.model.ShikimoriGenre
import com.techlads.composetv.data.model.ShikimoriRateStatus
import com.techlads.composetv.data.model.ShikimoriStudio
import com.techlads.composetv.theme.AppBg
import com.techlads.composetv.theme.AppLine
import com.techlads.composetv.theme.AppSurface
import com.techlads.composetv.theme.AppTextHint
import com.techlads.composetv.theme.AppTextPrimary
import com.techlads.composetv.theme.GreenPrimary
import com.techlads.composetv.theme.GreenTint
import com.techlads.composetv.ui.common.design.AD
import com.techlads.composetv.ui.common.design.ADColors
import com.techlads.composetv.ui.common.design.adFocusFill
import com.techlads.composetv.ui.common.design.ADButton
import com.techlads.composetv.ui.common.design.ADButtonKind
import com.techlads.composetv.ui.common.design.ADButtonSize
import com.techlads.composetv.widgets.ADPanel
import com.techlads.composetv.widgets.adOpener
import com.techlads.composetv.ui.common.design.LocalMissingFeatureHandler
import com.techlads.composetv.ui.common.design.MissingFeature
import androidx.tv.foundation.PivotOffsets
import com.techlads.composetv.widgets.RegisterSection
import com.techlads.composetv.widgets.animateToStart
import com.techlads.composetv.utils.FocusMemory
import com.techlads.composetv.utils.focusRestoreTarget
import com.techlads.composetv.utils.rememberFocusRestore
import kotlinx.coroutines.delay
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.Check
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import kotlinx.coroutines.launch

// Промежуток между карточками по горизонтали в каталоге: на 20% уже общего Tv.Grid.Gx (вертикальный Gy не менялся).
private val CatalogGx: Dp get() = Tv.Grid.Gx * 0.8f

// Сколько колонок общей сетки (из Tv.Grid.Columns) занимает открытая панель фильтров. Ширина панели = столько колонок + зазоры,
// поэтому на оставшиеся колонки карточки встают впритык, без пустой полосы между сеткой и панелью.
private const val CatalogPanelCols = 2

// Ключи для возврата фокуса на карточку после экрана деталей (см. utils/FocusRestore.kt)
private const val FOCUS_SCREEN = "catalog"
private const val FOCUS_GRID = "grid"

/**
 * Каталог: заголовок, шапка из двух остановок («Сортировка», «Фильтры» со сводкой), сетка dense minmax(180) gap 16/20.
 * Панель фильтров не лежит поверх, а раскрывается внутри окна справа (как боковое меню, только с другой стороны):
 * сетка сужается и перестраивает колонки, анимация AD.MOTION_PANEL_INLINE_MS. Поиска в каталоге нет (он на отдельном экране).
 * Размер карточки не меняется, а панель шириной в [CatalogPanelCols] колонок сетки: карточки встают впритык к ней, без пустой полосы.
 */
@Composable
fun CatalogPlaceholderScreen(
    onSeriesClick: (Int) -> Unit = {},
    viewModel: CatalogViewModel = hiltViewModel()
) {
    val items by viewModel.items.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val hasMore by viewModel.hasMore.collectAsState()
    val failed by viewModel.failed.collectAsState()
    val filters by viewModel.filters.collectAsState()
    val genres by viewModel.genres.collectAsState()
    val studios by viewModel.studios.collectAsState()
    CatalogPlaceholderContent(
        items = items, isLoading = isLoading, hasMore = hasMore, failed = failed,
        filters = filters, genres = genres, studios = studios,
        onSeriesClick = onSeriesClick,
        onApplyFilters = viewModel::applyFilters,
        onApplyFiltersDebounced = viewModel::applyFiltersDebounced,
        onLoadMore = viewModel::loadMore,
    )
}

/** Тот же экран без ViewModel: все данные и действия приходят параметрами (нужно для @Preview, вид не менялся). */
@Composable
internal fun CatalogPlaceholderContent(
    items: List<ShikimoriAnime>,
    isLoading: Boolean,
    hasMore: Boolean,
    failed: Boolean,
    filters: CatalogFilters,
    genres: List<ShikimoriGenre>,
    studios: List<ShikimoriStudio>,
    onSeriesClick: (Int) -> Unit,
    onApplyFilters: (CatalogFilters) -> Unit,
    onApplyFiltersDebounced: (CatalogFilters) -> Unit,
    onLoadMore: () -> Unit,
    /** Только для @Preview: открыть панель фильтров сразу. В приложении всегда false. */
    initialPanelOpen: Boolean = false,
) {
    val missing = LocalMissingFeatureHandler.current
    val scope = rememberCoroutineScope()

    var panelOpen by remember { mutableStateOf(initialPanelOpen) }
    val filtersOpener = com.techlads.composetv.widgets.rememberADOpener()
    val panelFocus = remember { FocusRequester() }

    val gridState = rememberTvLazyGridState()
    val restore = rememberFocusRestore(FOCUS_SCREEN)
    val restoreId = restore.targetIn(FOCUS_GRID)

    // Первая остановка шапки — кнопка сортировки. «Вправо» из меню и повторное OK на «Каталоге» (сетка наверх за 220 мс) ведут на неё.
    val sortReq = remember { FocusRequester() }
    val filtersReq = remember { FocusRequester() }
    val chips = remember(filters, genres, studios) { activeChips(filters, genres, studios) }
    RegisterSection(
        enter = { runCatching { sortReq.requestFocus() } },
        top = {
            gridState.animateToStart()
            androidx.compose.runtime.withFrameNanos { }
            runCatching { sortReq.requestFocus() }
        },
    )

    // Открыли панель — фокус на её первый заголовок (панель появляется через кадр-два, пробуем несколько раз).
    LaunchedEffect(panelOpen) {
        if (!panelOpen) return@LaunchedEffect
        repeat(10) {
            withFrameNanos { }
            if (runCatching { panelFocus.requestFocus() }.isSuccess) return@LaunchedEffect
        }
    }
    // Back закрывает панель, выбранное остаётся, фокус на кнопку «Фильтры» (сетку возвращаем наверх: кнопка в её шапке).
    BackHandler(enabled = panelOpen) {
        panelOpen = false
        scope.launch {
            gridState.animateToStart()
            withFrameNanos { }
            filtersOpener.restoreFocus()
        }
    }

    // Возврат с экрана деталей: подскролливаем сетку к нужной карточке (фокус ставит сама карточка).
    LaunchedEffect(items, restoreId, restore.done) {
        if (restoreId == null || restore.done) return@LaunchedEffect
        val index = items.indexOfFirst { it.id == restoreId }
        if (index >= 0 && gridState.layoutInfo.visibleItemsInfo.none { it.index == index + 1 }) {
            gridState.scrollToItem(index + 1)
        }
    }

    // Размер карточки считаем от полной ширины окна (без панели): карточки одного размера и с панелью, и без неё,
    // как на остальных экранах. Открытая панель сужает окно, лишние колонки уходят.
    BoxWithConstraints(Modifier.fillMaxSize().background(AppBg)) {
    val pad = Tv.Shell.PagePad
    val gx = CatalogGx
    val fullW = maxWidth
    val cardW = (fullW - pad * 2 - gx * (Tv.Grid.Columns - 1)) / Tv.Grid.Columns
    // Панель занимает целое число колонок сетки: остаток ширины (slack) в открытом состоянии равен нулю.
    val panelFullW = (cardW + gx) * CatalogPanelCols
    val panelW by animateDpAsState(
        targetValue = if (panelOpen) panelFullW else 0.dp,
        animationSpec = tween(AD.MOTION_PANEL_INLINE_MS, easing = LinearOutSlowInEasing),
        label = "catalogPanelW",
    )

    Row(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
            val cols = (((maxWidth - pad * 2 + gx) / (cardW + gx)) + 0.01f).toInt().coerceIn(1, Tv.Grid.Columns)
            // На время анимации панели остаток может быть > 0: он не растягивает карточки, а уходит в правое поле.
            val slack = (maxWidth - pad * 2 - cardW * cols - gx * (cols - 1)).coerceAtLeast(0.dp)

            TvLazyVerticalGrid(
                state = gridState,
                columns = TvGridCells.Fixed(cols),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = pad, end = pad + slack, top = pad, bottom = pad),
                horizontalArrangement = Arrangement.spacedBy(gx),
                verticalArrangement = Arrangement.spacedBy(Tv.Grid.Gy),
                // Ряд с фокусом встаёт примерно на трети высоты от верха.
                pivotOffsets = PivotOffsets(parentFraction = AD.SCROLL_FOCUS_FRACTION),
            ) {
                item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") {
                    CatalogHeader(
                        filters = filters,
                        filtersOpener = filtersOpener,
                        filtersOpen = panelOpen,
                        sortModifier = Modifier.focusRequester(sortReq),
                        filtersModifier = Modifier.focusRequester(filtersReq),
                        chips = chips,
                        onSort = { onApplyFilters(filters.copy(order = it)) },
                        onToggleFilters = { panelOpen = !panelOpen },
                        // Чип пропадает вместе с фокусом: возвращаем его на «Фильтры», чтобы пульт не терял место.
                        onRemoveChip = { without ->
                            onApplyFilters(without)
                            scope.launch { withFrameNanos { }; runCatching { filtersReq.requestFocus() } }
                        },
                    )
                }

                if (items.isEmpty() && isLoading) {
                    item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") {
                        Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = GreenPrimary)
                        }
                    }
                } else if (items.isEmpty()) {
                    item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") {
                        // Пусто — всегда с причиной и действием: фильтр не должен молча скрывать каталог.
                        Column(
                            Modifier.fillMaxWidth().height(240.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                        ) {
                            when {
                                failed -> {
                                    Text("Не удалось загрузить каталог", color = AppTextHint, style = TvText.Meta)
                                    Spacer(Modifier.height(Tv.Space.Md))
                                    ADButton("Повторить", onClick = { onLoadMore() }, kind = ADButtonKind.Secondary, tvFocus = true)
                                }
                                filters.activeCount > 0 -> {
                                    Text("Ничего не нашлось по выбранным фильтрам", color = AppTextHint, style = TvText.Meta)
                                    Spacer(Modifier.height(Tv.Space.Md))
                                    ADButton(
                                        "Сбросить фильтры",
                                        onClick = { onApplyFilters(CatalogFilters(order = filters.order)) },
                                        kind = ADButtonKind.Secondary, tvFocus = true,
                                    )
                                }
                                else -> Text("Ничего не нашлось", color = AppTextHint, style = TvText.Meta)
                            }
                        }
                    }
                } else {
                    itemsIndexed(items, key = { _, it -> it.id }, contentType = { _, _ -> "poster" }) { index, anime ->
                        if (index >= items.size - 12 && !isLoading) {
                            LaunchedEffect(anime.id) { onLoadMore() }
                        }
                        ShikimoriAnimeCard(
                            anime = anime,
                            onClick = {
                                FocusMemory.save(FOCUS_SCREEN, FOCUS_GRID, anime.id)
                                onSeriesClick(anime.id)
                            },
                            modifier = Modifier.fillMaxWidth().focusRestoreTarget(anime.id == restoreId, restore),
                        )
                    }
                    if (isLoading) {
                        item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") {
                            Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = GreenPrimary, modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                }
            }
        }

        // Панель внутри окна: ширина анимируется, содержимое имеет полную ширину и обрезается по краю (не сжимается).
        if (panelW > 0.dp || panelOpen) {
            Box(Modifier.width(panelW).fillMaxHeight().clipToBounds()) {
                Box(
                    Modifier.requiredWidth(panelFullW).fillMaxHeight()
                        .padding(top = Tv.Space.Lg, bottom = Tv.Space.Lg, end = Tv.Space.Lg),
                ) {
                    CatalogFiltersPanel(
                        filters = filters,
                        genres = genres,
                        studios = studios,
                        onChange = { onApplyFiltersDebounced(it) },
                        onClose = { panelOpen = false },
                        modifier = Modifier.fillMaxSize(),
                        // «Показать N» — когда каталог загружен до конца; пока есть что подгружать, число ещё не точное.
                        footerButton = when {
                            items.isEmpty() && isLoading -> "Загрузка…"
                            hasMore -> "Показать ${items.size}+"
                            else -> "Показать ${items.size}"
                        },
                        footerButtonEnabled = !(items.isEmpty() && isLoading),
                        onFooterButton = {
                            panelOpen = false
                            scope.launch {
                                gridState.animateToStart()
                                withFrameNanos { }
                                filtersOpener.restoreFocus()
                            }
                        },
                        initialFocus = panelFocus,
                        onTableView = { missing.onMissing(MissingFeature.TABLE_VIEW) },
                    )
                }
            }
        }
    }
    }
}

// ─── Шапка: заголовок и две остановки (сортировка, «Фильтры» со сводкой) ──────────

@Composable
private fun CatalogHeader(
    filters: CatalogFilters,
    filtersOpener: com.techlads.composetv.widgets.ADOpener,
    filtersOpen: Boolean,
    sortModifier: Modifier,
    filtersModifier: Modifier,
    chips: List<ActiveChip>,
    onSort: (String) -> Unit,
    onToggleFilters: () -> Unit,
    onRemoveChip: (CatalogFilters) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Text("Каталог", color = AppTextPrimary, style = TvText.Title, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(20.dp))

        // panel: gap 8, mb 16, pb 12, border-b
        Row(
            Modifier.fillMaxWidth().padding(bottom = Tv.Space.Md),
            horizontalArrangement = Arrangement.spacedBy(Tv.Space.Sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SortSelect(order = filters.order, onSort = onSort, modifier = sortModifier)
            ADButton(
                text = "Фильтры", onClick = onToggleFilters,
                kind = ADButtonKind.Outline, size = ADButtonSize.Sm, tvFocus = true,
                modifier = filtersModifier.adOpener(filtersOpener), selected = filtersOpen,
                leading = { Icon(Icons.Outlined.Tune, null, Modifier.size(14.dp)) },
                // Счётчик активных фильтров: число в зелёной пилюле (столько же, сколько чипов ниже).
                trailing = if (chips.isEmpty()) null else {
                    {
                        Box(
                            Modifier.defaultMinSize(Tv.Space.Lg, Tv.Space.Lg)
                                .background(GreenPrimary, RoundedCornerShape(Tv.Radius.Pill))
                                .padding(horizontal = Tv.Space.Xs),
                            contentAlignment = Alignment.Center,
                        ) { Text("${chips.size}", color = Color.White, style = TvText.Caption, fontWeight = FontWeight.Bold) }
                    }
                },
            )
        }
        // Чипы активных фильтров: видно, что включено, не открывая панель. OK на чипе снимает фильтр.
        if (chips.isNotEmpty()) {
            androidx.tv.foundation.lazy.list.TvLazyRow(
                Modifier.fillMaxWidth().padding(bottom = Tv.Space.Md),
                horizontalArrangement = Arrangement.spacedBy(Tv.Space.Sm),
            ) {
                items(chips.size, key = { chips[it].key }) { i ->
                    val chip = chips[i]
                    ADButton(
                        text = chip.label, onClick = { onRemoveChip(chip.without) },
                        kind = ADButtonKind.SuccessTint, size = ADButtonSize.Sm, tvFocus = true,
                        trailing = { Icon(Icons.Outlined.Close, null, Modifier.size(14.dp)) },
                    )
                }
            }
        }
        // Ниже линии своего отступа нет: до первого ряда карточек остаётся только зазор сетки (Gy).
        Box(Modifier.fillMaxWidth().height(1.dp).background(AppLine))
    }
}

/** Чип активного фильтра: [label] на экране, [without] — фильтры без этого значения. */
internal class ActiveChip(val key: String, val label: String, val without: CatalogFilters)

/** По одному чипу на каждое выбранное значение (их число = число на кнопке «Фильтры»). Исключённые значения — «Без: …». */
internal fun activeChips(f: CatalogFilters, genres: List<ShikimoriGenre>, studios: List<ShikimoriStudio>): List<ActiveChip> = buildList {
    fun opt(list: List<FilterOption>, v: String) = list.firstOrNull { it.value == v }?.label ?: v
    fun genre(id: Int) = genres.firstOrNull { it.id == id }?.let { it.russian.ifBlank { it.name } } ?: "Жанр"
    fun studio(id: Int) = studios.firstOrNull { it.id == id }?.name ?: "Студия"
    fun <T> group(tag: String, inc: Set<T>, exc: Set<T>, label: (T) -> String, drop: (CatalogFilters, T, Boolean) -> CatalogFilters) {
        inc.forEach { v -> add(ActiveChip("$tag+$v", label(v), drop(f, v, false))) }
        exc.forEach { v -> add(ActiveChip("$tag-$v", "Без: ${label(v)}", drop(f, v, true))) }
    }
    group("st", f.statusIds, f.statusEx, { opt(CATALOG_STATUS_OPTIONS, it) }) { c, v, ex -> if (ex) c.copy(statusEx = c.statusEx - v) else c.copy(statusIds = c.statusIds - v) }
    group("kd", f.kindIds, f.kindEx, { opt(CATALOG_KIND_OPTIONS, it) }) { c, v, ex -> if (ex) c.copy(kindEx = c.kindEx - v) else c.copy(kindIds = c.kindIds - v) }
    group("gn", f.genreIds, f.genreEx, { genre(it) }) { c, v, ex -> if (ex) c.copy(genreEx = c.genreEx - v) else c.copy(genreIds = c.genreIds - v) }
    group("yr", f.yearIds, f.yearEx, { yearLabel(it) }) { c, v, ex -> if (ex) c.copy(yearEx = c.yearEx - v) else c.copy(yearIds = c.yearIds - v) }
    group("sn", f.seasonIds, emptySet<String>(), { v -> recentSeasonOptions().firstOrNull { it.value == v }?.label ?: v }) { c, v, _ -> c.copy(seasonIds = c.seasonIds - v) }
    if (f.scoreMin != null || f.scoreMax != null) {
        val label = when {
            f.scoreMin != null && f.scoreMax != null -> "Оценка ${f.scoreMin}–${f.scoreMax}"
            f.scoreMin != null -> "Оценка от ${f.scoreMin}"
            else -> "Оценка до ${f.scoreMax}"
        }
        add(ActiveChip("score", label, f.copy(scoreMin = null, scoreMax = null)))
    }
    group("sd", f.studioIds, f.studioEx, { studio(it) }) { c, v, ex -> if (ex) c.copy(studioEx = c.studioEx - v) else c.copy(studioIds = c.studioIds - v) }
    group("rt", f.ratingIds, f.ratingEx, { opt(CATALOG_RATING_OPTIONS, it) }) { c, v, ex -> if (ex) c.copy(ratingEx = c.ratingEx - v) else c.copy(ratingIds = c.ratingIds - v) }
    group("du", f.durationIds, f.durationEx, { opt(CATALOG_DURATION_OPTIONS, it) }) { c, v, ex -> if (ex) c.copy(durationEx = c.durationEx - v) else c.copy(durationIds = c.durationIds - v) }
    group("or", f.originIds, f.originEx, { opt(CATALOG_ORIGIN_OPTIONS, it) }) { c, v, ex -> if (ex) c.copy(originEx = c.originEx - v) else c.copy(originIds = c.originIds - v) }
    group("ml", f.myListStatusIds, emptySet<String>(), { v -> if (v == MY_LIST_NONE) MY_LIST_NONE_LABEL else ShikimoriRateStatus.fromApiValue(v)?.title ?: v }) { c, v, _ -> c.copy(myListStatusIds = c.myListStatusIds - v) }
    if (!f.censored) add(ActiveChip("adult", "Показывать 18+", f.copy(censored = true)))
}

/** Поиск: inp h32, текст 12, иконка 14, px10; фокус — кольцо 3dp. Применяется с задержкой 400 мс. */
@Composable
internal fun SearchField(initial: String, onSearch: (String) -> Unit, modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf(initial) }
    val src = remember { MutableInteractionSource() }
    LaunchedEffect(query) {
        if (query == initial) return@LaunchedEffect
        delay(400)
        onSearch(query)
    }
    val shape = RoundedCornerShape(Tv.Radius.Md)
    Row(
        modifier
            .height(Tv.Space.Xxl)
            .clip(shape)
            .background(AppSurface, shape)
            .border(BorderStroke(1.dp, AppLine), shape)
            .adFocusFill(src, shape)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(Icons.Outlined.Search, null, Modifier.size(14.dp), tint = AppTextHint)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) Text("Поиск…", color = AppTextHint, style = TvText.Caption, maxLines = 1)
            BasicTextField(
                value = query, onValueChange = { query = it }, singleLine = true, interactionSource = src,
                textStyle = TextStyle(color = AppTextPrimary, fontSize = TvText.Meta.fontSize),
                cursorBrush = SolidColor(GreenPrimary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Select h32 min-w112 px10 text12, шеврон 14; список раскрывается под кнопкой. */
@Composable
internal fun <T> ADSelect(options: List<Pair<T, String>>, selected: T, modifier: Modifier = Modifier, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val label = options.firstOrNull { it.first == selected }?.second ?: options.first().second
    val shape = RoundedCornerShape(Tv.Radius.Md)
    val offsetY = with(LocalDensity.current) { (Tv.Space.Xxl + 4.dp).roundToPx() }
    Box {
        FocusItem(
            onClick = { open = true }, shape = shape, scaleOnFocus = true,
            background = AppSurface, border = AppLine,
            modifier = modifier.height(Tv.Space.Xxl).defaultMinSize(minWidth = 112.dp),
            padding = PaddingValues(horizontal = 10.dp),
        ) {
            Text(label, color = AppTextPrimary, style = TvText.Caption, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(Tv.Space.Sm))
            Icon(Icons.Outlined.ExpandMore, null, Modifier.size(14.dp), tint = AppTextHint)
        }
        if (open) {
            Popup(
                alignment = Alignment.TopStart, offset = IntOffset(0, offsetY),
                onDismissRequest = { open = false },
                properties = PopupProperties(focusable = true),
            ) {
                val first = remember { FocusRequester() }
                LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
                val popShape = RoundedCornerShape(Tv.Radius.Lg)
                // Раньше строки с fillMaxWidth растягивали список на весь экран: у Popup максимум ширины — экран.
                // Теперь ширина — по самой длинной подписи (не меньше SORT_POPUP_W), высота ограничена с прокруткой.
                val shown = remember { MutableTransitionState(false).apply { targetState = true } }
                AnimatedVisibility(
                    visibleState = shown,
                    enter = fadeIn(tween(AD.MOTION_DIALOG_IN_MS, easing = LinearOutSlowInEasing)) +
                        scaleIn(
                            initialScale = AD.MOTION_DIALOG_SCALE_FROM, transformOrigin = TransformOrigin(0f, 0f),
                            animationSpec = tween(AD.MOTION_DIALOG_IN_MS, easing = LinearOutSlowInEasing),
                        ),
                ) {
                    Column(
                        Modifier
                            .width(IntrinsicSize.Max)
                            .widthIn(min = Tv.Catalog.SortPopupWidth)
                            .heightIn(max = Tv.Catalog.SortPopupMaxHeight)
                            .shadow(Tv.Space.Lg, popShape, clip = false)
                            .background(AppSurface, popShape)
                            .border(BorderStroke(1.dp, AppLine), popShape)
                            .padding(Tv.Space.Xs)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        options.forEach { opt ->
                            val isSel = opt.first == selected
                            FocusItem(
                                onClick = { onSelect(opt.first); open = false },
                                shape = RoundedCornerShape(Tv.Radius.Md),
                                background = if (isSel) GreenTint else Color.Transparent,
                                modifier = Modifier.fillMaxWidth().let { if (isSel) it.focusRequester(first) else it },
                                padding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    opt.second, color = if (isSel) GreenPrimary else AppTextPrimary,
                                    style = TvText.Caption, fontWeight = if (isSel) FontWeight.Medium else FontWeight.Normal,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isSel) Icon(Icons.Outlined.Check, null, Modifier.size(14.dp), tint = GreenPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SortSelect(order: String, onSort: (String) -> Unit, modifier: Modifier = Modifier) =
    ADSelect(CATALOG_ORDER_OPTIONS.map { it.value to it.label }, order, modifier, onSort)

// ─── Общий фокусируемый элемент: стиль «В» — заливка фокуса, без рамки и зума ───

@Composable
internal fun FocusItem(
    onClick: () -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") scaleOnFocus: Boolean = false, // зум убран: фокус — стиль «В» (заливка)
    background: Color = Color.Transparent,
    border: Color? = null,
    padding: PaddingValues = PaddingValues(0.dp),
    center: Boolean = false,
    fillColor: Color = ADColors.focusFill,
    content: @Composable RowScope.() -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    Row(
        modifier
            .clip(shape)
            .background(background, shape)
            .let { if (border != null) it.border(BorderStroke(1.dp, border), shape) else it }
            .adFocusFill(src, shape, fillColor)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(padding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (center) Arrangement.Center else Arrangement.Start,
        content = content,
    )
}


// ─── Превью для Android Studio (Split → Build & Refresh), без эмулятора и сборки APK ──────────────

@androidx.compose.runtime.Composable
private fun CatalogPreviewBody(
    open: Boolean = false,
    items: List<ShikimoriAnime> = List(10) { com.techlads.composetv.preview.previewAnime(it) },
    isLoading: Boolean = false,
    filters: CatalogFilters = CatalogFilters(),
) {
    com.techlads.composetv.ui.common.UiScaleState.scale = 1.0f
    // В приложении «Каталог» лежит внутри каркаса с боковой рейкой: ширина экрана = окно минус рейка (56 dp).
    com.techlads.composetv.preview.PreviewShell("catalog") {
        CatalogPlaceholderContent(
            items = items, isLoading = isLoading, hasMore = false, failed = false,
            filters = filters,
            genres = com.techlads.composetv.preview.previewGenres(),
            studios = com.techlads.composetv.preview.previewStudios(),
            onSeriesClick = {}, onApplyFilters = {}, onApplyFiltersDebounced = {}, onLoadMore = {},
            initialPanelOpen = open,
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Каталог", device = com.techlads.composetv.preview.TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@androidx.compose.runtime.Composable
private fun CatalogPreview() = CatalogPreviewBody()

@androidx.compose.ui.tooling.preview.Preview(name = "Каталог · активные фильтры (счётчик и чипы)", device = com.techlads.composetv.preview.TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@androidx.compose.runtime.Composable
private fun CatalogActiveFiltersPreview() = CatalogPreviewBody(
    filters = CatalogFilters(genreIds = setOf(1, 3), genreEx = setOf(5), kindIds = setOf("tv"), scoreMin = 7, scoreMax = 8),
)

@androidx.compose.ui.tooling.preview.Preview(name = "Каталог · панель фильтров", device = com.techlads.composetv.preview.TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@androidx.compose.runtime.Composable
private fun CatalogFiltersPreview() = CatalogPreviewBody(
    open = true,
    filters = CatalogFilters(genreIds = setOf(1, 3), kindIds = setOf("tv"), scoreMin = 7),
)

@androidx.compose.ui.tooling.preview.Preview(name = "Каталог · пусто по фильтрам", device = com.techlads.composetv.preview.TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@androidx.compose.runtime.Composable
private fun CatalogEmptyPreview() = CatalogPreviewBody(items = emptyList(), filters = CatalogFilters(genreIds = setOf(1)))
