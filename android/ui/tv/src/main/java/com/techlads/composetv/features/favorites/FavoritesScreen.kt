@file:OptIn(ExperimentalTvMaterial3Api::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.techlads.composetv.features.favorites

import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import com.techlads.composetv.widgets.ADFillSurface
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.tv.foundation.PivotOffsets
import com.techlads.composetv.widgets.RegisterSection
import kotlinx.coroutines.launch
import com.techlads.composetv.widgets.animateToStart
import com.techlads.composetv.widgets.rememberTabAutoSwitch
import com.techlads.composetv.widgets.ADSegmented
import com.techlads.composetv.widgets.SegItem
import com.techlads.composetv.widgets.rememberTabFade
import com.techlads.composetv.widgets.tabFade
import com.techlads.composetv.widgets.ADDialog
import com.techlads.composetv.widgets.ADDialogButton
import com.techlads.composetv.widgets.ADDialogCard
import com.techlads.composetv.widgets.ADDialogRow
import com.techlads.composetv.widgets.ADOpener
import com.techlads.composetv.widgets.ADPanel
import androidx.activity.compose.BackHandler
import androidx.compose.ui.draw.clipToBounds
import com.techlads.composetv.widgets.adInitialFocus
import com.techlads.composetv.widgets.adOpener
import com.techlads.composetv.widgets.rememberADOpener
import com.techlads.composetv.widgets.ADPosterSurface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.foundation.lazy.list.TvLazyRow
import androidx.tv.foundation.lazy.list.items
import androidx.tv.foundation.lazy.list.itemsIndexed
import androidx.tv.foundation.lazy.list.rememberTvLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.activity.ComponentActivity
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import com.techlads.composetv.data.download.DlStatus
import com.techlads.composetv.data.network.label
import com.techlads.composetv.features.downloads.ConfirmDeleteDialog
import com.techlads.composetv.features.downloads.DOWNLOADS_TAB
import com.techlads.composetv.features.downloads.DownloadedEpisodesDialog
import com.techlads.composetv.features.downloads.downloadsTabItems
import com.techlads.composetv.features.player.DownloadedPlayback
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.*
import coil.compose.AsyncImage
import com.techlads.composetv.data.model.ShikimoriHistoryEntry
import com.techlads.composetv.preview.previewEntry
import com.techlads.composetv.preview.previewGenres
import com.techlads.composetv.preview.previewStudios
import com.techlads.composetv.data.model.ShikimoriGenre
import com.techlads.composetv.data.model.ShikimoriStudio
import com.techlads.composetv.data.download.DownloadEntity
import com.techlads.composetv.data.download.StorageInfo
import com.techlads.composetv.data.model.ShikimoriRateStatus
import com.techlads.composetv.data.model.ShikimoriUserRateEntry
import com.techlads.composetv.theme.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.Icon
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.tv.foundation.lazy.grid.TvGridCells
import androidx.tv.foundation.lazy.grid.itemsIndexed
import androidx.tv.foundation.lazy.grid.TvGridItemSpan
import androidx.tv.foundation.lazy.grid.TvLazyVerticalGrid
import androidx.tv.foundation.lazy.grid.rememberTvLazyGridState
import com.techlads.composetv.features.catalog.ADSelect
import com.techlads.composetv.features.catalog.FOpt
import com.techlads.composetv.features.catalog.FSection
import com.techlads.composetv.features.catalog.FocusItem
import com.techlads.composetv.features.catalog.CatalogFiltersPanel
import com.techlads.composetv.features.home.SkeletonAnimeRow
import com.techlads.composetv.ui.common.design.AD
import com.techlads.composetv.ui.common.design.ADButton
import com.techlads.composetv.ui.common.design.ADButtonKind
import com.techlads.composetv.ui.common.design.ADButtonSize
import com.techlads.composetv.ui.common.design.ADPosterBody
import com.techlads.composetv.ui.common.design.ADPosterFrame
import com.techlads.composetv.ui.common.design.LocalMissingFeatureHandler
import com.techlads.composetv.ui.common.design.MissingFeature
import com.techlads.composetv.utils.FocusMemory
import com.techlads.composetv.utils.FocusRestore
import com.techlads.composetv.utils.focusRestoreTarget
import com.techlads.composetv.utils.rememberFocusRestore

// Ключи для возврата фокуса на карточку после экрана деталей (см. utils/FocusRestore.kt).
// Секция статуса = имя статуса (ShikimoriRateStatus.name), плюс отдельная секция истории.
private const val FOCUS_SCREEN = "favorites"
private const val FOCUS_HISTORY = "history"

// Сколько колонок общей сетки занимает открытая панель фильтров (как в каталоге, см. CatalogPanelCols).
private const val MyListPanelCols = 2
/**
 * «Мои списки» по макету (more.py → lists()): p32, шапка h1 30 + подпись 14 и переключатель вида,
 * табы статусов (h36 + счётчик 12) с border-b, панель (поиск/сортировка/«Фильтры»), «Найдено: N / M»,
 * largeGrid minmax(210) gap 20/28. История вынесена в отдельный экран (в макете — своя страница).
 */
@Composable
fun FavoritesScreen(
    onSeriesClick: (Int) -> Unit,
    onPlayDownloaded: () -> Unit = {},
    viewModel: FavoritesViewModel = hiltViewModel(),
    // Общий с карточкой тайтла (Activity-область): очередь и «Скачано» не перечитываются при смене экрана.
    downloads: DownloadsViewModel = hiltViewModel(LocalContext.current as ComponentActivity),
) {
    val panels by viewModel.shikimoriPanels.collectAsState()
    val totalCounts by viewModel.totalCounts.collectAsState()
    val panelOrder by viewModel.panelOrder.collectAsState()
    val sort by viewModel.sort.collectAsState()
    val filters by viewModel.listFilters.collectAsState()
    val nickname by viewModel.nickname.collectAsState()
    val genres by viewModel.genres.collectAsState()
    val studios by viewModel.studios.collectAsState()
    val hasDownloads by downloads.hasAny.collectAsState()
    val dlQueue by downloads.queue.collectAsState()
    val dlTitles by downloads.titles.collectAsState()
    val dlStorage by downloads.storage.collectAsState()
    val offline by viewModel.offline.collectAsState()
    val dataMode by viewModel.dataMode.collectAsState()
    val lastSync by viewModel.lastSync.collectAsState()
    val pendingSync by viewModel.pendingSync.collectAsState()
    FavoritesContent(
        panels = panels, totalCounts = totalCounts, panelOrder = panelOrder, sort = sort, filters = filters,
        nickname = nickname, genres = genres, studios = studios, offline = offline,
        offlineLabel = dataMode.label(lastSync, pendingSync),
        hasDownloads = hasDownloads, dlQueue = dlQueue, dlTitles = dlTitles, dlStorage = dlStorage,
        onSeriesClick = onSeriesClick, onPlayDownloaded = onPlayDownloaded,
        actions = FavoritesActions(
            loadAll = viewModel::loadAllShikimoriStatuses,
            refreshOrder = viewModel::refreshPanelOrder,
            loadRefData = viewModel::loadFilterReferenceData,
            setActiveTab = viewModel::setActiveTab,
            setSort = viewModel::setSort,
            retryFilterIds = viewModel::retryFilterIds,
            loadStatus = viewModel::loadShikimoriStatus,
            loadMore = viewModel::loadMoreShikimoriStatus,
            setFilters = viewModel::setListFilters,
            updateStatus = viewModel::updateShikimoriStatus,
            updateScore = viewModel::updateShikimoriScore,
            removeEntry = viewModel::removeShikimoriEntry,
            dlDeleteTitle = { downloads.deleteTitle(it) },
            dlRetry = { downloads.retry(it) },
            dlPause = { downloads.pause(it) },
            dlDelete = { downloads.delete(it) },
            dlPrepare = { e ->
                // Цепочка скачанных серий тайтла: следующая/предыдущая и очередь в плеере работают без сети.
                DownloadedPlayback.prepare(
                    downloads.repository, e, onWatched = { downloads.markWatched(e) },
                    siblings = downloads.titles.value.firstOrNull { it.shikimoriId == e.shikimoriId }?.episodes.orEmpty(),
                    markWatched = downloads::markWatched,
                )
            },
        ),
    )
}

/** Действия экрана «Мои списки» одним набором: в приложении ведут во ViewModel, в @Preview — пустые. */
internal class FavoritesActions(
    val loadAll: () -> Unit = {},
    val refreshOrder: () -> Unit = {},
    val loadRefData: () -> Unit = {},
    val setActiveTab: (ShikimoriRateStatus) -> Unit = {},
    val setSort: (MyListSort) -> Unit = {},
    val retryFilterIds: () -> Unit = {},
    val loadStatus: (ShikimoriRateStatus) -> Unit = {},
    val loadMore: (ShikimoriRateStatus) -> Unit = {},
    val setFilters: (MyListFilters) -> Unit = {},
    val updateStatus: (Int?, Int, ShikimoriRateStatus) -> Unit = { _, _, _ -> },
    val updateScore: (Int?, Int, Int) -> Unit = { _, _, _ -> },
    val removeEntry: (Int) -> Unit = {},
    val dlDeleteTitle: (DownloadedTitle) -> Unit = {},
    val dlRetry: (Long) -> Unit = {},
    val dlPause: (Long) -> Unit = {},
    val dlDelete: (Long) -> Unit = {},
    val dlPrepare: (DownloadEntity) -> Boolean = { false },
)

/** Тот же экран без ViewModel: данные и действия приходят параметрами (нужно для @Preview, вид не менялся). */
@Composable
internal fun FavoritesContent(
    panels: Map<ShikimoriRateStatus, ShikimoriStatusPanel>,
    totalCounts: Map<ShikimoriRateStatus, Int>,
    panelOrder: List<ShikimoriRateStatus>,
    sort: MyListSort,
    filters: MyListFilters,
    nickname: String,
    genres: List<ShikimoriGenre>,
    studios: List<ShikimoriStudio>,
    offline: Boolean,
    /** Подпись плашки «Офлайн · данные от … · не отправлено: N»; null — просто «Офлайн». */
    offlineLabel: String? = null,
    hasDownloads: Boolean,
    dlQueue: List<DownloadEntity>,
    dlTitles: List<DownloadedTitle>,
    dlStorage: StorageInfo,
    onSeriesClick: (Int) -> Unit,
    onPlayDownloaded: () -> Unit,
    actions: FavoritesActions,
    /** Только для @Preview: открыть панель фильтров сразу. В приложении всегда false. */
    initialPanelOpen: Boolean = false,
) {
    val missing = LocalMissingFeatureHandler.current
    val context = LocalContext.current
    val dlOpener = rememberADOpener()
    var dlOpenId by remember { mutableStateOf<Long?>(null) }
    var dlFocusId by remember { mutableStateOf<Long?>(null) } // постер, на который вернуть фокус после подтверждения удаления
    var confirmDl by remember { mutableStateOf<PendingDl?>(null) }

    // Статусы-вкладки с автопереключением: отметка сразу по фокусу, содержимое через 250 мс. Пустая строка — первая вкладка.
    // Все статусы грузятся заранее (loadAllShikimoriStatuses), поэтому смена вкладки идёт из уже загруженных данных.
    val tabs = rememberTabAutoSwitch("", { it }, { it })
    val tabName = tabs.content
    val tabReq = remember { HashMap<String, FocusRequester>() }
    val firstContentReq = remember { FocusRequester() }
    val tabsScope = rememberCoroutineScope()
    var panelOpen by remember { mutableStateOf(initialPanelOpen) }
    val filtersOpener = rememberADOpener()
    val panelFocus = remember { FocusRequester() }
    // Открыватель окна карточки: вешается только на ту карточку, которую открыли (одно окно за раз).
    val itemOpener = rememberADOpener()
    var openItem by remember { mutableStateOf<OpenListItem?>(null) }

    val restore = rememberFocusRestore(FOCUS_SCREEN)
    val gridState = rememberTvLazyGridState()

    LaunchedEffect(Unit) {
        actions.loadAll()
        actions.refreshOrder()
        actions.loadRefData()
    }

    // Вернулись с экрана деталей — открываем ту вкладку, где стояла карточка.
    LaunchedEffect(restore.section) {
        val s = restore.section
        if (tabName.isEmpty() && s != null && panelOrder.any { it.name == s }) tabs.set(s)
    }

    val status = panelOrder.firstOrNull { it.name == tabName } ?: panelOrder.firstOrNull() ?: ShikimoriRateStatus.WATCHING
    val markStatus = panelOrder.firstOrNull { it.name == tabs.mark } ?: status
    // «Скачано» — первая вкладка; пока выбрана она, `status` остаётся первым статусом Shikimori только как запасной.
    val inDownloads = hasDownloads && tabName == DOWNLOADS_TAB
    val markKey = if (hasDownloads && tabs.mark == DOWNLOADS_TAB) DOWNLOADS_TAB else markStatus.name
    // Нет сети (и списки Shikimori не загрузились): сразу открываем «Скачано», как и в телефонной версии.
    val noNetwork = offline || (panels.isNotEmpty() && panels.values.all { it.error != null && it.items.isEmpty() })
    LaunchedEffect(noNetwork, hasDownloads) { if (noNetwork && hasDownloads) tabs.set(DOWNLOADS_TAB) }
    // Всё скачанное удалено — вкладка исчезает, возвращаемся к спискам.
    LaunchedEffect(hasDownloads) {
        if (!hasDownloads && tabs.content == DOWNLOADS_TAB) panelOrder.firstOrNull()?.let { tabs.set(it.name) }
    }
    val tabFade = rememberTabFade(status)
    val panel = panels[status]
    // Фильтры панели запрашиваются у сервера только для вкладки, которая сейчас на экране.
    LaunchedEffect(status) { actions.setActiveTab(status) }
    val shown = panel?.items.orEmpty()
    // «Пересматриваю» входит в «Смотрю», поэтому считаем только вкладки, которые есть на экране.
    val totalAll = panelOrder.sumOf { totalCounts[it] ?: 0 }
    val filterActive = filters.serverActive || filters.kindIds.isNotEmpty() || filters.scoreValues.isNotEmpty()
    // Сводка на кнопке — в том же виде, что в каталоге: «Фильтры · Жанры, Год +1 · 7».
    val filterGroups = filters.panel.activeGroups.filter { it.first != "Без 18+" && it.first != "Мой список" } +
        listOfNotNull(("Моя оценка" to filters.scoreValues.size).takeIf { it.second > 0 })
    val filtersLabel = if (filterGroups.isEmpty()) "Фильтры"
        else "Фильтры · " + filterGroups.take(2).joinToString(", ") { it.first } +
            (if (filterGroups.size > 2) " +${filterGroups.size - 2}" else "") + " · ${filterGroups.sumOf { it.second }}"
    val restoreId = restore.targetIn(status.name)

    LaunchedEffect(shown, restoreId, restore.done) {
        if (restoreId == null || restore.done) return@LaunchedEffect
        val index = shown.indexOfFirst { it.id == restoreId }
        if (index >= 0 && gridState.layoutInfo.visibleItemsInfo.none { it.index == index + 1 }) gridState.scrollToItem(index + 1)
    }

    // «Вправо» из меню и повторое OK на «Мой список» (наверх за 220 мс) ведут на активную вкладку статуса.
    RegisterSection(
        enter = { runCatching { tabReq.getOrPut(markKey) { FocusRequester() }.requestFocus() } },
        top = {
            gridState.animateToStart()
            androidx.compose.runtime.withFrameNanos { }
            runCatching { tabReq.getOrPut(markKey) { FocusRequester() }.requestFocus() }
        },
    )

    // Открыли панель — фокус на её первый заголовок (панель появляется через кадр-два, пробуем несколько раз).
    LaunchedEffect(panelOpen) {
        if (!panelOpen) return@LaunchedEffect
        repeat(10) {
            androidx.compose.runtime.withFrameNanos { }
            if (runCatching { panelFocus.requestFocus() }.isSuccess) return@LaunchedEffect
        }
    }
    // Back закрывает панель, выбранное остаётся, фокус на кнопку «Фильтры».
    BackHandler(enabled = panelOpen) {
        panelOpen = false
        tabsScope.launch {
            gridState.animateToStart()
            androidx.compose.runtime.withFrameNanos { }
            filtersOpener.restoreFocus()
        }
    }
    // Панель внутри окна (как в каталоге): ширина анимируется, размер карточки не меняется, лишние колонки уходят.
    BoxWithConstraints(Modifier.fillMaxSize().background(AppBg)) {
    val pad = Tv.Shell.PagePad
    val gx = Tv.Grid.Gx
    // Размер карточки считаем от полной ширины окна (без панели), как на остальных экранах.
    val cardW = (maxWidth - pad * 2 - gx * (Tv.Grid.Columns - 1)) / Tv.Grid.Columns
    // Панель занимает целое число колонок сетки: остаток ширины (slack) в открытом состоянии равен нулю.
    val panelFullW = (cardW + gx) * MyListPanelCols
    val panelW by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (panelOpen) panelFullW else 0.dp,
        animationSpec = androidx.compose.animation.core.tween(AD.MOTION_PANEL_INLINE_MS, easing = androidx.compose.animation.core.LinearOutSlowInEasing),
        label = "myListPanelW",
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
                Column(Modifier.fillMaxWidth()) {
                    // шапка: h1 + подпись · переключатель вида
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                        Column {
                            Text("Мои списки", color = AppTextPrimary, style = TvText.Title, fontWeight = FontWeight.Bold)
                            Text(if (nickname.isBlank()) "$totalAll тайтлов" else "$totalAll тайтлов · $nickname", color = AppTextHint, style = TvText.Meta, modifier = Modifier.padding(top = Tv.Space.Xs))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(Tv.Space.Xs), verticalAlignment = Alignment.CenterVertically) {
                            // Сортировка и фильтры живут здесь, рядом с переключателем вида (раньше были отдельной панелью ниже).
                            if (!inDownloads) Row(horizontalArrangement = Arrangement.spacedBy(Tv.Space.Sm), verticalAlignment = Alignment.CenterVertically) {
                                // Вниз из сортировки и «Фильтров» — на вкладки «Мои списки», а не сразу на карточки.
                                val toTabs = Modifier.focusProperties { down = tabReq.getOrPut(markKey) { FocusRequester() } }
                                ADSelect(MY_LIST_SORT_OPTIONS, sort, toTabs) { actions.setSort(it) }
                                ADButton(
                                    text = filtersLabel, onClick = { panelOpen = true },
                                    kind = ADButtonKind.Outline, size = ADButtonSize.Sm, tvFocus = true,
                                    modifier = toTabs.adOpener(filtersOpener), selected = panelOpen,
                                    leading = { Icon(Icons.Outlined.Tune, null, Modifier.size(14.dp)) },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))

                    // переключатель статусов (общий ADSegmented, как на Главной)
                    ADSegmented(
                        items = buildList {
                            if (hasDownloads) add(SegItem(DOWNLOADS_TAB, "Скачано", "${dlTitles.sumOf { it.episodes.size }}"))
                            panelOrder.forEach { st -> add(SegItem(st.name, st.title, "${totalCounts[st] ?: panels[st]?.items?.size ?: 0}")) }
                        },
                        mark = markKey,
                        requester = { tabReq.getOrPut(it) { FocusRequester() } },
                        onFocus = { tabs.onFocus(it) },
                        onClick = { tabs.set(it) },
                        modifier = Modifier.padding(bottom = Tv.Space.Lg),
                        itemModifier = {
                            Modifier
                                .focusProperties { down = firstContentReq }
                                .onPreviewKeyEvent { e ->
                                    if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionDown && tabs.pending) {
                                        tabs.commit()
                                        tabsScope.launch {
                                            repeat(10) {
                                                androidx.compose.runtime.withFrameNanos { }
                                                if (runCatching { firstContentReq.requestFocus() }.isSuccess) return@launch
                                            }
                                        }
                                        true
                                    } else false
                                }
                        },
                    )
                    // Дальше сразу карточки: их от разделителя отделяет только зазор сетки (Tv.Grid.Gy).
                    // Строки «Найдено: N / M» нет, счётчики живут в шапке и на вкладках.
                    Box(Modifier.fillMaxWidth().height(1.dp).background(AppLine))
                }
            }

            when {
                inDownloads -> downloadsTabItems(
                    queue = dlQueue, titles = dlTitles, storage = dlStorage, offline = noNetwork,
                    offlineLabel = offlineLabel ?: "Офлайн",
                    firstContentReq = firstContentReq, openerId = dlOpenId ?: dlFocusId, opener = dlOpener,
                    onOpenTitle = { dlOpenId = it.shikimoriId },
                    onDeleteTitle = { t -> dlFocusId = t.shikimoriId; confirmDl = PendingDl("Удалить «${t.title}» с устройства?") { actions.dlDeleteTitle(t) } },
                    onQueueClick = { e ->
                        if (e.status == DlStatus.PAUSED || e.status == DlStatus.FAILED) actions.dlRetry(e.id) else actions.dlPause(e.id)
                    },
                    onQueueRemove = { e -> confirmDl = PendingDl("Убрать из загрузок серию ${e.episode}?") { actions.dlDelete(e.id) } },
                )
                // Ждём id по фильтрам панели: скелет вместо неполного списка.
                panel != null && panel.isFiltering -> item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") {
                    SkeletonAnimeRow()
                }
                panel != null && panel.filterError != null -> item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") {
                    Column(Modifier.fillMaxWidth().height(240.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(panel.filterError ?: "", color = AppTextHint, style = TvText.Meta)
                        Spacer(Modifier.height(Tv.Space.Md))
                        ADButton("Повторить", onClick = { actions.retryFilterIds() }, kind = ADButtonKind.Outline, tvFocus = true)
                    }
                }
                panel == null || (panel.isLoading && panel.items.isEmpty()) -> item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") {
                    Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = GreenPrimary)
                    }
                }
                panel.error != null && panel.items.isEmpty() -> item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") {
                    Column(Modifier.fillMaxWidth().height(240.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(panel.error ?: "", color = AppTextHint, style = TvText.Meta)
                        Spacer(Modifier.height(Tv.Space.Md))
                        ADButton("Повторить", onClick = { actions.loadStatus(status) }, kind = ADButtonKind.Outline, tvFocus = true)
                    }
                }
                shown.isEmpty() -> item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") {
                    Box(Modifier.fillMaxWidth().height(240.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (filterActive) "Ничего не найдено по фильтру" else "Список пуст",
                            color = AppTextHint, style = TvText.Meta,
                        )
                    }
                }
                else -> {
                    itemsIndexed(shown, key = { _, e -> "${status.name}_${e.id}" }, contentType = { _, _ -> "poster" }) { index, entry ->
                        if (index >= shown.size - 12) LaunchedEffect(entry.id) { actions.loadMore(status) }
                        MyListGridCard(
                            entry = entry,
                            onClick = {
                                FocusMemory.save(FOCUS_SCREEN, status.name, entry.id)
                                entry.anime?.id?.let(onSeriesClick)
                            },
                            onLongClick = { openItem = OpenListItem.FromRate(entry) },
                            modifier = Modifier.fillMaxWidth().tabFade(tabFade)
                                .then(if (index == 0) Modifier.focusRequester(firstContentReq) else Modifier)
                                .focusRestoreTarget(entry.id == restoreId, restore)
                                .then(if (openItem?.focusId == entry.id) Modifier.adOpener(itemOpener) else Modifier),
                        )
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
                    filters = filters.panel,
                    genres = genres,
                    studios = studios,
                    onChange = { actions.setFilters(filters.copy(panel = it)) },
                    onClose = { panelOpen = false },
                    modifier = Modifier.fillMaxSize(),
                    initialFocus = panelFocus,
                    forMyList = true,
                    onTableView = { missing.onMissing(MissingFeature.TABLE_VIEW) },
                    // «Моя оценка» есть только у записи списка, поэтому отбирается локально.
                    extraSections = listOf(
                        FSection("myscore", "Моя оценка", MY_LIST_SCORE_OPTIONS.map { (v, label) ->
                            FOpt(label, v in filters.scoreValues) {
                                actions.setFilters(filters.copy(scoreValues = if (v in filters.scoreValues) filters.scoreValues - v else filters.scoreValues + v))
                            }
                        }),
                    ),
                    onReset = { actions.setFilters(MyListFilters()) },
                )
            }
        }
    }
    }

        val dlOpen = dlTitles.firstOrNull { it.shikimoriId == dlOpenId }
        LaunchedEffect(dlOpen == null, confirmDl == null) { if (dlOpen == null && confirmDl == null) { dlOpenId = null; dlFocusId = null } }
        if (inDownloads && dlOpen != null) {
            DownloadedEpisodesDialog(
                title = dlOpen,
                onPlay = { e ->
                    // Файл и субтитры готовит общий DownloadedPlayback; «просмотрено» уйдёт в Shikimori, когда сеть есть.
                    if (actions.dlPrepare(e)) onPlayDownloaded()
                    else Toast.makeText(context, "Файл не найден на устройстве", Toast.LENGTH_LONG).show()
                },
                onDeleteEpisode = { e -> actions.dlDelete(e.id) },
                onDeleteTitle = { actions.dlDeleteTitle(dlOpen); dlOpenId = null },
                onDismiss = { dlOpenId = null },
                opener = dlOpener,
            )
        }
        confirmDl?.let { c ->
            ConfirmDeleteDialog(
                text = c.text,
                onConfirm = { c.action(); confirmDl = null },
                onDismiss = { confirmDl = null },
                opener = dlOpener,
            )
        }

        openItem?.let { item ->
            ItemDetailDialog(
                item = item,
                onOpenSeries = { animeId ->
                    FocusMemory.save(FOCUS_SCREEN, status.name, item.focusId)
                    openItem = null
                    onSeriesClick(animeId)
                },
                onStatusSelected = { st ->
                    actions.updateStatus(item.rateId, item.animeId, st)
                    if (item is OpenListItem.FromRate) restore.request(st.name, item.focusId)
                    openItem = null
                },
                onScoreSelected = { score ->
                    actions.updateScore(item.rateId, item.animeId, score)
                    if (item is OpenListItem.FromRate) restore.request(status.name, item.focusId)
                    openItem = null
                },
                onRemove = { item.rateId?.let(actions.removeEntry); openItem = null },
                onDismiss = { openItem = null },
                opener = itemOpener,
            )
        }
    }
}

/** Карточка списка: постер по макету, значок «просмотрено/всего», моя оценка, полоса прогресса. */
@Composable
private fun MyListGridCard(
    entry: ShikimoriUserRateEntry,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val anime = entry.anime ?: return
    val shape = RoundedCornerShape(Tv.Radius.Md)
    ADPosterSurface(onClick = onClick, onLongClick = onLongClick, shape = shape, modifier = modifier) {
        val total = anime.episodes
        ADPosterBody(
            badge = if (total > 0) "${entry.episodes}/$total" else if (entry.episodes > 0) "${entry.episodes}" else null,
            score = if (entry.score > 0) "${entry.score}" else null,
            progress = if (total > 0 && entry.episodes > 0) entry.episodes.toFloat() / total else null,
            title = anime.displayName,
        ) {
            PosterImage(
                url = anime.image.previewUrl, contentDescription = anime.displayName,
                fallbackLabel = anime.displayName, modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Общая "точка входа" в окно деталей — карточка могла прийти из статусной секции или из истории,
 *  у которых разная форма исходных данных (ShikimoriUserRateEntry vs ShikimoriHistoryEntry). */
private sealed class OpenListItem {
    abstract val animeId: Int
    abstract val title: String
    abstract val imageUrl: String
    abstract val totalEpisodes: Int
    abstract val watchedEpisodes: Int
    abstract val rateId: Int?
    abstract val status: ShikimoriRateStatus?
    abstract val score: Int
    /** id карточки в её ряду (id записи списка / id записи истории) — для возврата фокуса. */
    abstract val focusId: Int

    data class FromRate(val entry: ShikimoriUserRateEntry) : OpenListItem() {
        private val anime = entry.anime
        override val animeId get() = anime?.id ?: 0
        override val title get() = anime?.displayName ?: ""
        override val imageUrl get() = anime?.image?.previewUrl ?: ""
        override val totalEpisodes get() = anime?.episodes ?: 0
        override val watchedEpisodes get() = entry.episodes
        override val rateId get() = entry.id
        override val status get() = ShikimoriRateStatus.fromApiValue(entry.status)
        override val score get() = entry.score
        override val focusId get() = entry.id
    }

    data class FromHistory(val entry: ShikimoriHistoryEntry) : OpenListItem() {
        private val anime = entry.target
        override val animeId get() = anime?.id ?: 0
        override val title get() = anime?.displayName ?: ""
        override val imageUrl get() = anime?.image?.previewUrl ?: ""
        override val totalEpisodes get() = anime?.episodes ?: 0
        override val watchedEpisodes get() = anime?.userRate?.episodes ?: 0
        override val rateId get() = anime?.userRate?.id
        override val status get() = anime?.userRate?.status?.let(ShikimoriRateStatus::fromApiValue)
        override val score get() = anime?.userRate?.score ?: 0
        override val focusId get() = entry.id
    }
}

private fun statusColorOf(status: ShikimoriRateStatus): Color = when (status) {
    ShikimoriRateStatus.WATCHING   -> StatusWatch
    ShikimoriRateStatus.REWATCHING -> StatusWatch
    ShikimoriRateStatus.COMPLETED  -> StatusDone
    ShikimoriRateStatus.PLANNED    -> StatusPlan
    ShikimoriRateStatus.ON_HOLD    -> StatusHold
    ShikimoriRateStatus.DROPPED    -> StatusDrop
}

@Composable
private fun StatusSection(
    status: ShikimoriRateStatus,
    panel: ShikimoriStatusPanel,
    totalCount: Int,
    filterActive: Boolean,
    onResetFilters: () -> Unit,
    restore: FocusRestore,
    onItemClick: (ShikimoriUserRateEntry) -> Unit,
    onItemLongClick: (ShikimoriUserRateEntry) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit
) {
    val statusColor = statusColorOf(status)
    val rowState = rememberTvLazyListState()
    val restoreId = restore.targetIn(status.name)

    // Возврат с экрана деталей: подскролливаем ряд к нужной карточке (фокус ставит сама карточка).
    LaunchedEffect(panel.items, restoreId, restore.done) {
        if (restoreId == null || restore.done) return@LaunchedEffect
        val index = panel.items.indexOfFirst { it.id == restoreId }
        if (index >= 0 && rowState.layoutInfo.visibleItemsInfo.none { it.index == index }) {
            rowState.scrollToItem(index)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = Tv.Shell.PagePad, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tv.Space.Md)
        ) {
            Box(Modifier.width(4.dp).height(24.dp).background(statusColor, RoundedCornerShape(2.dp)))
            Text(text = status.title, color = AppTextPrimary, style = TvText.Title, fontWeight = FontWeight.Bold)
            // Реальный тотал по статусу (из профиля), а не panel.items.size — раньше показывал
            // "сколько уже подгрузилось" (50 после честной пагинации), а не сколько тайтлов
            // реально в статусе.
            if (totalCount > 0) {
                Box(Modifier.background(statusColor, CircleShape).padding(horizontal = Tv.Space.Sm, vertical = Tv.Space.Xxs)) {
                    Text(text = totalCount.toString(), color = Color.White, style = TvText.Caption, fontWeight = FontWeight.Bold)
                }
            }
        }

        when {
            panel.isLoading && panel.items.isEmpty() -> Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = GreenPrimary) }
            panel.error != null -> ADFillSurface(onClick = onRetry, modifier = Modifier.fillMaxWidth().height(80.dp).padding(horizontal = Tv.Shell.PagePad), shape = RoundedCornerShape(Tv.Radius.Xl), containerColor = AppSurfaceVar) {
                val errorMessage = panel.error
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(errorMessage ?: "Ошибка", color = AppTextSecondary, style = TvText.Meta)
                    Text("Нажмите OK, чтобы повторить", color = GreenPrimary, style = TvText.Caption, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = Tv.Space.Xs))
                }
            }
            panel.items.isEmpty() && filterActive -> {
                // Фильтр действует на уже загруженные тайтлы. Если в первой пачке ничего не подошло, а в статусе
                // есть ещё — дозагружаем по странице, пока не найдём подходящее или тайтлы не кончатся.
                if (panel.hasMore && !panel.isLoadingMore) {
                    LaunchedEffect(panel.isLoadingMore, panel.items.size) { onLoadMore() }
                }
                Row(
                    modifier = Modifier.padding(horizontal = Tv.Shell.PagePad, vertical = Tv.Space.Md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Tv.Space.Lg)
                ) {
                    Text(
                        text = if (panel.hasMore) "Ищем по фильтру…" else "Ничего не найдено по фильтру",
                        color = AppTextSecondary,
                        style = TvText.Body
                    )
                    ResetFiltersChip(active = true, label = "Сбросить фильтры", onClick = onResetFilters)
                }
            }
            else -> TvLazyRow(
                state = rowState,
                contentPadding = PaddingValues(horizontal = Tv.Shell.PagePad, vertical = Tv.Grid.RowPadV),
                horizontalArrangement = Arrangement.spacedBy(Tv.Space.Md)
            ) {
                // Постраничная подгрузка — 50 карточек за раз, а не весь статус разом (при
                // 600+ тайтлах это была одна гигантская мутация списка, в которую словил
                // гонку фокус-поиск TV при быстрой навигации пультом — см. допрос).
                itemsIndexed(panel.items, key = { _, it -> it.id }) { index, entry ->
                    if (index >= panel.items.size - 5 && !panel.isLoadingMore && panel.hasMore) {
                        LaunchedEffect(panel.items.size) { onLoadMore() }
                    }
                    entry.anime?.let {
                        MyListCard(
                            entry = entry,
                            onClick = { onItemClick(entry) },
                            onLongClick = { onItemLongClick(entry) },
                            modifier = Modifier.focusRestoreTarget(entry.id == restoreId, restore)
                        )
                    }
                }
                if (panel.isLoadingMore) {
                    item {
                        Box(Modifier.width(80.dp).height(AppDim.CardH), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = GreenPrimary, modifier = Modifier.size(28.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MyListCard(
    entry: ShikimoriUserRateEntry,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val anime = entry.anime ?: return
    ADPosterSurface(onClick = onClick, onLongClick = onLongClick, modifier = modifier.width(AppDim.CardW), shape = RoundedCornerShape(Tv.Radius.Xl)) {
        Column {
            Box(Modifier.width(AppDim.CardW).height(AppDim.CardImgH)) {
                ADPosterFrame(RoundedCornerShape(Tv.Radius.Xl), Modifier.fillMaxSize()) {
                    PosterImage(url = anime.image.previewUrl, contentDescription = anime.displayName, fallbackLabel = anime.displayName, modifier = Modifier.fillMaxSize())
                    if (entry.score > 0) {
                        Box(
                            modifier = Modifier.padding(6.dp).align(Alignment.TopEnd).background(Color(0xCC000000), RoundedCornerShape(Tv.Radius.Pill)).padding(horizontal = 6.dp, vertical = Tv.Space.Xxs)
                        ) {
                            Text(text = "★ ${entry.score}", color = Color(0xFFFFD700), style = TvText.Caption, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = Tv.Space.Xs, vertical = 6.dp)) {
                Text(text = anime.displayName, color = AppTextPrimary, style = TvText.CardTitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (anime.episodes > 0) {
                    Column {
                        Text(text = "${entry.episodes}/${anime.episodes}", color = AppTextHint, style = TvText.Caption, modifier = Modifier.padding(top = 1.dp))
                        val progress = (entry.episodes.toFloat() / anime.episodes).coerceIn(0f, 1f)
                        if (progress > 0f) {
                            Box(Modifier.fillMaxWidth().padding(top = 3.dp).height(3.dp).clip(RoundedCornerShape(Tv.Radius.Pill)).background(AppSurfaceVar)) {
                                Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(GreenPrimary, RoundedCornerShape(Tv.Radius.Pill)))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─── История — всегда видна, карточками (не список сверху вниз) ────────────────

private fun parseHistoryTime(iso: String): java.time.OffsetDateTime? = runCatching { java.time.OffsetDateTime.parse(iso) }.getOrNull()

private fun isWithinLast24h(createdAt: String): Boolean {
    val then = parseHistoryTime(createdAt) ?: return true
    return java.time.Duration.between(then, java.time.OffsetDateTime.now()).toHours() < 24
}

private fun relativeTimeLabel(createdAt: String): String {
    val then = parseHistoryTime(createdAt) ?: return ""
    val minutes = java.time.Duration.between(then, java.time.OffsetDateTime.now()).toMinutes()
    return when {
        minutes < 1  -> "только что"
        minutes < 60 -> "$minutes мин. назад"
        minutes < 60 * 24 -> "${minutes / 60} ч. назад"
        else -> "${minutes / (60 * 24)} дн. назад"
    }
}

@Composable
private fun HistorySection(
    history: List<ShikimoriHistoryEntry>,
    restore: FocusRestore,
    onItemClick: (ShikimoriHistoryEntry) -> Unit,
    onItemLongClick: (ShikimoriHistoryEntry) -> Unit
) {
    val rowState = rememberTvLazyListState()
    val restoreId = restore.targetIn(FOCUS_HISTORY)

    // Возврат с экрана деталей: подскролливаем ряд к нужной карточке (фокус ставит сама карточка).
    LaunchedEffect(history, restoreId, restore.done) {
        if (restoreId == null || restore.done) return@LaunchedEffect
        val index = history.indexOfFirst { it.id == restoreId }
        if (index >= 0 && rowState.layoutInfo.visibleItemsInfo.none { it.index == index }) {
            rowState.scrollToItem(index)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = Tv.Shell.PagePad, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tv.Space.Md)
        ) {
            Box(Modifier.width(4.dp).height(24.dp).background(AppTextHint, RoundedCornerShape(2.dp)))
            Text(text = "История", color = AppTextPrimary, style = TvText.Title, fontWeight = FontWeight.Bold)
            Box(Modifier.background(AppSurfaceVar, RoundedCornerShape(Tv.Radius.Pill)).padding(horizontal = 10.dp, vertical = 3.dp)) {
                Text("ЗА 24Ч", color = AppTextHint, style = TvText.Caption, fontWeight = FontWeight.Bold)
            }
        }

        if (history.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(120.dp).padding(horizontal = Tv.Shell.PagePad), contentAlignment = Alignment.CenterStart) {
                Text("История пуста", color = AppTextHint, style = TvText.Meta)
            }
        } else {
            TvLazyRow(
                state = rowState,
                contentPadding = PaddingValues(horizontal = Tv.Shell.PagePad, vertical = Tv.Grid.RowPadV),
                horizontalArrangement = Arrangement.spacedBy(Tv.Space.Md)
            ) {
                items(history, key = { it.id }) { entry ->
                    HistoryCard(
                        entry = entry,
                        onClick = { onItemClick(entry) },
                        onLongClick = { onItemLongClick(entry) },
                        modifier = Modifier.focusRestoreTarget(entry.id == restoreId, restore)
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(
    entry: ShikimoriHistoryEntry,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val target = entry.target
    ADPosterSurface(onClick = onClick, onLongClick = onLongClick, modifier = modifier.width(AppDim.CardW), shape = RoundedCornerShape(Tv.Radius.Xl)) {
        Column {
            Box(Modifier.width(AppDim.CardW).height(AppDim.CardImgH)) {
                ADPosterFrame(RoundedCornerShape(Tv.Radius.Xl), Modifier.fillMaxSize()) {
                    if (target != null) {
                        PosterImage(url = target.image.previewUrl, contentDescription = target.displayName, fallbackLabel = target.displayName, modifier = Modifier.fillMaxSize())
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = Tv.Space.Xs, vertical = 6.dp)) {
                Text(text = target?.displayName ?: "—", color = AppTextPrimary, style = TvText.CardTitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(text = entry.description, color = AppTextHint, style = TvText.Caption, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 1.dp))
                Text(text = relativeTimeLabel(entry.createdAt), color = AppTextHint, style = TvText.Caption, modifier = Modifier.padding(top = 1.dp))
            }
        }
    }
}

// ─── Окно деталей элемента списка — общее для статусных карточек и истории ─────

@Composable
private fun ItemDetailDialog(
    item: OpenListItem,
    onOpenSeries: (Int) -> Unit,
    onStatusSelected: (ShikimoriRateStatus) -> Unit,
    onScoreSelected: (Int) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
    opener: ADOpener? = null
) {
    var showStatusPicker by remember { mutableStateOf(false) }
    var showScorePicker by remember { mutableStateOf(false) }
    val statusChipOpener = rememberADOpener()
    val scoreChipOpener = rememberADOpener()
    // Окно открывается долгим нажатием OK на карточке: пока OK ещё зажат, окно уже на экране.
    // Отпускание той кнопки не должно нажимать «Открыть» — ждём настоящее новое нажатие.
    var enterDownSeen by remember { mutableStateOf(false) }

    ADDialog(onDismiss = onDismiss, opener = opener) {
        Box(
            Modifier.onPreviewKeyEvent { ev ->
                val isEnter = ev.key == Key.DirectionCenter || ev.key == Key.Enter || ev.key == Key.NumPadEnter
                when {
                    isEnter && ev.type == KeyEventType.KeyDown && ev.nativeKeyEvent.repeatCount == 0 -> { enterDownSeen = true; false }
                    isEnter && !enterDownSeen -> true
                    else -> false
                }
            }
        ) {
            ADDialogCard(
                title = null, width = Tv.Dialog.WidthL,
                actions = { ADDialogButton("Удалить из списка", onRemove, Modifier.weight(1f), danger = true) },
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(Tv.Space.Lg)) {
                    Box(Modifier.width(72.dp).height(102.dp).clip(RoundedCornerShape(Tv.Radius.Lg)).background(AppSurfaceVar)) {
                        PosterImage(url = item.imageUrl, contentDescription = null, fallbackLabel = item.title, modifier = Modifier.fillMaxSize())
                    }
                    Column(Modifier.weight(1f)) {
                        Text(item.title, color = AppTextPrimary, style = TvText.Body, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        if (item.totalEpisodes > 0) {
                            Text("${item.watchedEpisodes} / ${item.totalEpisodes} эп.", color = AppTextHint, style = TvText.Caption, modifier = Modifier.padding(top = Tv.Space.Xs))
                        }
                    }
                }

                if (item.totalEpisodes > 0) {
                    Spacer(Modifier.height(Tv.Space.Md))
                    val progress = (item.watchedEpisodes.toFloat() / item.totalEpisodes).coerceIn(0f, 1f)
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(Tv.Radius.Pill)).background(AppSurfaceVar)) {
                        Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(GreenPrimary, RoundedCornerShape(Tv.Radius.Pill)))
                    }
                }

                Spacer(Modifier.height(Tv.Space.Lg))
                Row(horizontalArrangement = Arrangement.spacedBy(Tv.Space.Sm)) {
                    DialogActionChip("▶ Открыть", accentColor = GreenPrimary, filled = true, modifier = Modifier.adInitialFocus(), onClick = { onOpenSeries(item.animeId) })
                    val statusLabel = item.status?.title ?: "В список"
                    val statusColor = item.status?.let(::statusColorOf) ?: AppTextSecondary
                    DialogActionChip("● $statusLabel ▾", accentColor = statusColor, modifier = Modifier.adOpener(statusChipOpener), selected = showStatusPicker, onClick = { showStatusPicker = true })
                    val amber = Color(0xFFF57F17)
                    DialogActionChip(if (item.score > 0) "★ ${item.score}/10 ▾" else "★ Оценить ▾", accentColor = amber, modifier = Modifier.adOpener(scoreChipOpener), selected = showScorePicker, onClick = { showScorePicker = true })
                }
            }
        }
    }

    if (showStatusPicker) {
        StatusPickerDialog(
            currentStatus = item.status,
            onStatusSelected = { status -> showStatusPicker = false; onStatusSelected(status) },
            onDismiss = { showStatusPicker = false },
            opener = statusChipOpener,
        )
    }

    if (showScorePicker) {
        ScorePickerDialog(
            currentScore = item.score.takeIf { it > 0 },
            onScoreSelected = { score -> showScorePicker = false; onScoreSelected(score) },
            onDismiss = { showScorePicker = false },
            opener = scoreChipOpener,
        )
    }
}

@Composable
private fun DialogActionChip(label: String, accentColor: Color, filled: Boolean = false, modifier: Modifier = Modifier, selected: Boolean = false, onClick: () -> Unit) {
    // selected — пока открыт дочерний диалог выбора, кнопка держит светлую заливку.
    ADFillSurface(onClick = onClick, modifier = modifier.then(if (selected) Modifier.background(com.techlads.composetv.ui.common.design.ADColors.focusFill, RoundedCornerShape(Tv.Radius.Pill)) else Modifier), shape = RoundedCornerShape(Tv.Radius.Pill), containerColor = if (filled) accentColor else accentColor.copy(alpha = 0.12f)) {
        Text(label, color = if (filled) Color.White else accentColor, style = TvText.Meta, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = Tv.Space.Md, vertical = Tv.Space.Sm))
    }
}

@Composable
private fun StatusPickerDialog(currentStatus: ShikimoriRateStatus?, onStatusSelected: (ShikimoriRateStatus) -> Unit, onDismiss: () -> Unit, opener: ADOpener? = null) {
    ADDialog(onDismiss = onDismiss, opener = opener) {
        ADDialogCard(
            title = "Статус в списке", width = Tv.Dialog.WidthM,
            actions = { ADDialogButton("Закрыть", onDismiss, Modifier.weight(1f)) },
        ) {
            ShikimoriRateStatus.entries.forEach { status ->
                ADDialogRow(
                    status.title, { onStatusSelected(status) },
                    selected = status == currentStatus, accent = statusColorOf(status),
                    initialFocus = status == currentStatus || (currentStatus == null && status == ShikimoriRateStatus.entries.first()),
                )
            }
        }
    }
}

/** Список оценок 10…1: без нижней строки действий, чтобы в видимую область влезало больше строк; Back закрывает. */
@Composable
private fun ScorePickerDialog(currentScore: Int?, onScoreSelected: (Int) -> Unit, onDismiss: () -> Unit, opener: ADOpener? = null) {
    val amber = Color(0xFFF57F17)
    ADDialog(onDismiss = onDismiss, opener = opener) {
        ADDialogCard(title = "Моя оценка", width = Tv.Dialog.WidthM) {
            (10 downTo 1).forEach { score ->
                ADDialogRow(
                    "$score / 10", { onScoreSelected(score) },
                    selected = score == currentScore, accent = amber,
                    initialFocus = score == currentScore || (currentScore == null && score == 10),
                )
            }
        }
    }
}

// ─── Кнопки-выпадашки в шапке (Сортировка / Тип / Оценка) — стиль как в Каталоге ────────

private val MY_LIST_SORT_OPTIONS = listOf(
    MyListSort.PROGRESS to "По прогрессу",
    MyListSort.RATING to "По рейтингу",
    MyListSort.TITLE to "По алфавиту",
    MyListSort.AIRED to "По дате выхода",
    MyListSort.RELEASED to "По дате завершения",
    MyListSort.EPISODES to "По числу серий",
    MyListSort.RANDOM to "Случайно",
    MyListSort.ID to "По ID",
    MyListSort.PERSONAL_SCORE to "По моей оценке",
    MyListSort.ADDED to "По дате добавления",
    MyListSort.UPDATED_AT to "По дате изменения",
    MyListSort.STATUS to "По статусу",
    MyListSort.KIND to "По типу",
    MyListSort.YEAR to "По году",
)
private val MY_LIST_SCORE_OPTIONS = (1..10).map { it to it.toString() }

@Composable
private fun HeaderDropdownButton(label: String, onClick: () -> Unit) {
    ADFillSurface(onClick = onClick, shape = RoundedCornerShape(Tv.Radius.Pill), containerColor = AppSurface) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = Tv.Space.Lg, vertical = 9.dp)) {
            Text(label, color = AppTextPrimary, style = TvText.Meta, fontWeight = FontWeight.Medium)
            Text(" ▾", color = AppTextHint, style = TvText.Meta, fontWeight = FontWeight.Medium)
        }
    }
}

/** Кнопка сброса фильтров. [active] = false — тусклая и ничего не делает, но остаётся на месте и фокусируется. */
@Composable
private fun ResetFiltersChip(active: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, label: String = "✕ Сбросить") {
    ADFillSurface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(Tv.Radius.Pill), containerColor = AppSurface) {
        Text(
            text = label,
            color = if (active) GreenPrimary else AppTextHint,
            style = TvText.Meta,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = Tv.Space.Lg, vertical = 9.dp)
        )
    }
}

@Composable
private fun <T> DropdownListDialog(title: String, options: List<Pair<T, String>>, isSelected: (T) -> Boolean, onSelect: (T) -> Unit, onDismiss: () -> Unit, opener: ADOpener? = null) {
    val initialIdx = options.indexOfFirst { isSelected(it.first) }.coerceAtLeast(0)
    ADDialog(onDismiss = onDismiss, opener = opener) {
        ADDialogCard(title = title, width = Tv.Dialog.WidthM) {
            options.forEachIndexed { index, (value, label) ->
                ADDialogRow(label, { onSelect(value) }, selected = isSelected(value), initialFocus = index == initialIdx)
            }
        }
    }
}

@Composable
private fun <T> MultiSelectDropdownDialog(title: String, options: List<Pair<T, String>>, selected: Set<T>, onToggle: (T) -> Unit, onDismiss: () -> Unit, opener: ADOpener? = null) {
    ADDialog(onDismiss = onDismiss, opener = opener) {
        ADDialogCard(
            title = title, subtitle = "Можно несколько", width = Tv.Dialog.WidthM,
            actions = { ADDialogButton("Готово", onDismiss, Modifier.weight(1f)) },
        ) {
            options.forEachIndexed { index, (value, label) ->
                ADDialogRow(label, { onToggle(value) }, selected = value in selected, initialFocus = index == 0)
            }
        }
    }
}

/** Ожидающее подтверждения удаление в сетке «Скачано» (тайтл целиком или строка очереди). */
private class PendingDl(val text: String, val action: () -> Unit)


// ─── Превью для Android Studio (Split → Build & Refresh), без эмулятора и сборки APK ──────────────

@Composable
private fun FavoritesPreviewBody(
    open: Boolean = false,
    watching: List<ShikimoriUserRateEntry> = List(10) { previewEntry(it, "watching", episodes = (it * 3) % 12, score = if (it % 3 == 0) 8 else 0) },
    filters: MyListFilters = MyListFilters(),
) {
    com.techlads.composetv.ui.common.UiScaleState.scale = 1.0f
    val order = listOf(ShikimoriRateStatus.WATCHING, ShikimoriRateStatus.PLANNED, ShikimoriRateStatus.COMPLETED, ShikimoriRateStatus.ON_HOLD, ShikimoriRateStatus.DROPPED)
    val panels = mapOf(
        ShikimoriRateStatus.WATCHING to ShikimoriStatusPanel(ShikimoriRateStatus.WATCHING, items = watching),
        ShikimoriRateStatus.PLANNED to ShikimoriStatusPanel(ShikimoriRateStatus.PLANNED, items = List(6) { previewEntry(it + 3, "planned", 0) }),
        ShikimoriRateStatus.COMPLETED to ShikimoriStatusPanel(ShikimoriRateStatus.COMPLETED, items = List(9) { previewEntry(it + 5, "completed", 12, 9) }),
    )
    // В приложении «Мои списки» лежат внутри каркаса с боковой рейкой: ширина экрана = окно минус рейка (56 dp).
    com.techlads.composetv.preview.PreviewShell(com.techlads.composetv.features.home.navigation.NestedScreens.Favorites.title) {
        FavoritesContent(
            panels = panels,
            totalCounts = mapOf(
                ShikimoriRateStatus.WATCHING to watching.size, ShikimoriRateStatus.PLANNED to 6, ShikimoriRateStatus.COMPLETED to 9,
                ShikimoriRateStatus.ON_HOLD to 2, ShikimoriRateStatus.DROPPED to 1,
            ),
            panelOrder = order, sort = MyListSort.PROGRESS, filters = filters, nickname = "nickname",
            genres = previewGenres(), studios = previewStudios(), offline = false,
            hasDownloads = false, dlQueue = emptyList(), dlTitles = emptyList(), dlStorage = StorageInfo(0L, 0L),
            onSeriesClick = {}, onPlayDownloaded = {}, actions = FavoritesActions(), initialPanelOpen = open,
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Мои списки", device = com.techlads.composetv.preview.TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun FavoritesPreview() = FavoritesPreviewBody()

@androidx.compose.ui.tooling.preview.Preview(name = "Мои списки · панель фильтров", device = com.techlads.composetv.preview.TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun FavoritesFiltersPreview() = FavoritesPreviewBody(open = true)

@androidx.compose.ui.tooling.preview.Preview(name = "Мои списки · пустой список", device = com.techlads.composetv.preview.TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun FavoritesEmptyPreview() = FavoritesPreviewBody(watching = emptyList())
