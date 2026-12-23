@file:OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)

package com.techlads.composetv.features.home

import com.techlads.composetv.widgets.ADPosterSurface
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.tv.foundation.PivotOffsets
import com.techlads.composetv.widgets.ADSegmented
import com.techlads.composetv.widgets.RegisterSection
import com.techlads.composetv.widgets.SegItem
import com.techlads.composetv.widgets.TabAutoSwitch
import com.techlads.composetv.widgets.animateToStart
import com.techlads.composetv.widgets.rememberTabAutoSwitch
import com.techlads.composetv.widgets.rememberTabFade
import com.techlads.composetv.widgets.tabFade
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.tv.foundation.lazy.grid.TvGridItemSpan
import androidx.tv.foundation.lazy.grid.TvLazyVerticalGrid
import androidx.tv.foundation.lazy.grid.TvGridCells
import androidx.tv.foundation.lazy.grid.items
import androidx.tv.foundation.lazy.grid.itemsIndexed
import androidx.tv.foundation.lazy.grid.rememberTvLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import com.techlads.composetv.ui.common.design.ADButton
import com.techlads.composetv.ui.common.design.ADButtonKind
import com.techlads.composetv.ui.common.design.LocalMissingFeatureHandler
import com.techlads.composetv.ui.common.design.MissingFeature
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.tooling.preview.Preview
import androidx.tv.material3.*
import com.techlads.composetv.data.model.ShikimoriAnime
import com.techlads.composetv.data.model.ShikimoriUserRateEntry
import com.techlads.composetv.data.model.TranslationType
import com.techlads.composetv.theme.*
import com.techlads.composetv.utils.ColdStartFocus
import com.techlads.composetv.utils.FocusMemory
import com.techlads.composetv.utils.FocusRestore
import com.techlads.composetv.utils.focusRestoreTarget
import com.techlads.composetv.utils.rememberFocusRestore
import com.techlads.composetv.ui.common.design.AD
import com.techlads.composetv.ui.common.design.ADPosterBody
import com.techlads.composetv.ui.common.design.LocalPosterFocus
import com.techlads.composetv.ui.common.design.adPosterRing
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText

// Ключи для возврата фокуса на карточку после экрана деталей (см. utils/FocusRestore.kt)
private const val FOCUS_SCREEN = "home"
private const val SEC_CONTINUE = "continue"
private const val SEC_ONGOINGS = "ongoings"
private const val SEC_NEW = "new"
private const val SEC_TOP = "top"
private const val SEC_SCHEDULE = "schedule"

// ─── Точка входа ─────────────────────────────────────────────────────────────

/** Вкладки раздела главной (Home.tsx): Онгоинги · Расписание · Топ рейтинга · Мои новые серии. */
private const val TAB_ONGOING = 0
private const val TAB_SCHEDULE = 1
private const val TAB_TOP = 2
private const val TAB_MY_NEW = 3

/** Обёртка: достаёт данные из ViewModel и отдаёт чистому экрану ниже (его и показывает @Preview). */
@Composable
fun CatalogScreen(
    onSeriesClick: (seriesId: Int) -> Unit,
    onMomentClick: (momentId: Int, title: String) -> Unit = { _, _ -> },
    viewModel: HomeViewModel = hiltViewModel(),
    scheduleViewModel: ScheduleViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val scheduleState by scheduleViewModel.state.collectAsState()
    val newEpisodeTypes by viewModel.newEpisodeTypes.collectAsState()

    CatalogScreenContent(
        state = state,
        scheduleState = scheduleState,
        newEpisodeTypes = newEpisodeTypes,
        onSeriesClick = onSeriesClick,
        onMomentClick = onMomentClick,
        onRefreshContinue = { viewModel.refreshContinueWatching() },
        onEnsureSchedule = { scheduleViewModel.ensureLoaded() },
        onLoadMoreTop = { viewModel.loadMoreTopRated() },
        onLoadMoreOngoings = { viewModel.loadMoreOngoings() },
    )
}

/** Сам экран «Главная»: без ViewModel и Hilt, только состояние и колбэки. */
@Composable
fun CatalogScreenContent(
    state: HomeState,
    scheduleState: ScheduleState,
    newEpisodeTypes: Map<Int, TranslationType>,
    onSeriesClick: (seriesId: Int) -> Unit,
    onMomentClick: (momentId: Int, title: String) -> Unit = { _, _ -> },
    onRefreshContinue: () -> Unit = {},
    onEnsureSchedule: () -> Unit = {},
    onLoadMoreTop: () -> Unit = {},
    onLoadMoreOngoings: () -> Unit = {},
) {

    // Заставка при запуске ждёт именно эту загрузку: ряды «Продолжить просмотр» и «Онгоинги».
    val homeLoaded = state.continueWatching !is SectionState.Loading && state.ongoings !is SectionState.Loading
    LaunchedEffect(homeLoaded) { if (homeLoaded) StartupSplash.markHomeReady() }

    // Вернулись на Главную (например, досмотрели серию): подтягиваем «Продолжить просмотр» заново.
    LaunchedEffect(Unit) { onRefreshContinue() }

    // Тайтлы, у которых вышла новая серия в нужном типе перевода (та же логика, что в уведомлениях).
    val restore = rememberFocusRestore(FOCUS_SCREEN)
    val gridState = rememberTvLazyGridState()

    // Вкладки с автопереключением (ADNav.kt): отметка ставится сразу по фокусу, содержимое меняется через 250 мс.
    // Все вкладки читаются из уже загруженного состояния HomeViewModel, отдельного кэша не вводим.
    val tabs = rememberTabAutoSwitch(TAB_ONGOING, { it.toString() }, { it.toIntOrNull() })
    val tab = tabs.content
    var showAllContinue by rememberSaveable { mutableStateOf(false) }
    val tabReq = remember { List(4) { FocusRequester() } }
    val firstContentReq = remember { FocusRequester() }
    val firstContinueReq = remember { FocusRequester() }
    val tabFade = rememberTabFade(tab)

    // Расписание грузим при первом открытии вкладки, а не на старте главной.
    LaunchedEffect(tab) { if (tab == TAB_SCHEDULE) onEnsureSchedule() }

    // Куда ведут «Вправо» из меню (активная вкладка) и повторное OK на «Главной» (наверх, «Продолжить» свёрнуть,
    // фокус на первый элемент верха: первая карточка «Продолжить просмотр», иначе активная вкладка).
    val enterScope = rememberCoroutineScope()
    RegisterSection(
        // «Вправо» из меню. Раньше сюда стоял запрос фокуса на вкладку, но вкладки — элемент ленивой сетки: пока он не собран
        // (лента ниже экрана), requestFocus кидает исключение, runCatching его глотал, и «Вправо» молча ничего не делало
        // (работал только OK через top). Теперь ведём туда же, куда OK: первая карточка «Продолжить просмотр», иначе вкладка;
        // если ни того ни другого в композиции нет — сначала к началу ленты и пробуем ещё несколько кадров.
        enter = {
            enterScope.launch {
                fun focusTop(): Boolean =
                    runCatching { firstContinueReq.requestFocus() }.isSuccess || runCatching { tabReq[tabs.mark].requestFocus() }.isSuccess
                if (!focusTop()) {
                    gridState.scrollToItem(0)
                    repeat(10) {
                        androidx.compose.runtime.withFrameNanos { }
                        if (focusTop()) return@launch
                    }
                }
            }
        },
        top = {
            showAllContinue = false
            gridState.animateToStart()
            androidx.compose.runtime.withFrameNanos { }
            if (runCatching { firstContinueReq.requestFocus() }.isFailure) runCatching { tabReq[tabs.mark].requestFocus() }
        },
    )

    // Холодный старт: выделяем первую карточку главной (см. ColdStartFocus / FocusRestore).
    val splashVisible by StartupSplash.visible.collectAsState()
    LaunchedEffect(state.continueWatching, state.ongoings, splashVisible) {
        if (!ColdStartFocus.pending || ColdStartFocus.cancelled) return@LaunchedEffect
        if (splashVisible) return@LaunchedEffect
        val cw = state.continueWatching
        if (cw is SectionState.Loading) return@LaunchedEffect
        val firstContinue = (cw as? SectionState.Success)?.items?.firstOrNull()
        if (firstContinue != null) {
            ColdStartFocus.pending = false
            if (restore.done) restore.request(SEC_CONTINUE, firstContinue.id, persistent = true)
            return@LaunchedEffect
        }
        val og = state.ongoings
        if (og is SectionState.Loading) return@LaunchedEffect
        ColdStartFocus.pending = false
        val firstOngoing = (og as? SectionState.Success)?.items?.firstOrNull()
        if (firstOngoing != null && restore.done) restore.request(SEC_ONGOINGS, firstOngoing.id, persistent = true)
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(AppBg)) {
        val pad = Tv.Shell.PagePad
        val gx = Tv.Grid.Gx
        val cols = Tv.Grid.Columns

        val continueItems = (state.continueWatching as? SectionState.Success)?.items.orEmpty()
        // Лимит из токенов (AD.CONTINUE_VISIBLE = 11): если тайтлов больше, 12-м элементом идёт плитка «Показать все · N».
        val continueLimit = AD.CONTINUE_VISIBLE
        val hasTile = continueItems.size > continueLimit
        val hiddenCount = continueItems.size - continueLimit
        val continueVisible = if (showAllContinue || !hasTile) continueItems else continueItems.take(continueLimit)
        val myNew = continueItems.filter { e -> e.anime?.id?.let { it in state.continueNew } == true }
        val tabState: SectionState<ShikimoriAnime>? = when (tab) {
            TAB_ONGOING -> state.ongoings
            TAB_TOP -> state.topRated
            else -> null
        }
        val tabAnime = (tabState as? SectionState.Success)?.items.orEmpty()

        // Возврат с экрана деталей: переключаем вкладку и подскролливаем сетку к карточке (фокус ставит сама карточка).
        val scheduleDays = (scheduleState as? ScheduleState.Success)?.days.orEmpty()
        LaunchedEffect(restore.done, continueItems.size, tabAnime.size, scheduleDays) {
            if (restore.done) return@LaunchedEffect
            val section = restore.section ?: return@LaunchedEffect
            val id = restore.targetIn(section) ?: return@LaunchedEffect
            val headCount = 1 + (if (continueVisible.isNotEmpty()) 1 else 0)
            when (section) {
                SEC_CONTINUE -> {
                    val idx = continueItems.indexOfFirst { it.id == id }
                    if (idx >= continueLimit) showAllContinue = true
                    if (idx >= 0) gridState.scrollToItem(headCount + idx)
                }
                SEC_SCHEDULE -> {
                    if (tab != TAB_SCHEDULE) { tabs.set(TAB_SCHEDULE); return@LaunchedEffect }
                    // вкладки + заголовок экрана расписания, дальше по дням: заголовок дня + его серии
                    var index = headCount + continueVisible.size + (if (hasTile) 1 else 0) + 2
                    for (day in scheduleDays) {
                        index++
                        val i = day.items.indexOfFirst { it.anime.id == id }
                        if (i >= 0) { gridState.scrollToItem(index + i); return@LaunchedEffect }
                        index += day.items.size
                    }
                }
                SEC_ONGOINGS, SEC_TOP -> {
                    val want = if (section == SEC_TOP) TAB_TOP else TAB_ONGOING
                    if (tab != want) { tabs.set(want); return@LaunchedEffect }
                    val idx = tabAnime.indexOfFirst { it.id == id }
                    if (idx >= 0) gridState.scrollToItem(headCount + continueVisible.size + (if (hasTile) 1 else 0) + 2 + idx)
                }
            }
        }

        TvLazyVerticalGrid(
            state = gridState,
            columns = TvGridCells.Fixed(cols),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = pad, vertical = pad),
            horizontalArrangement = Arrangement.spacedBy(gx),
            verticalArrangement = Arrangement.spacedBy(Tv.Grid.Gy),
            // Ряд с фокусом встаёт примерно на трети высоты от верха (заголовок виден, нижний ряд выглядывает).
            pivotOffsets = PivotOffsets(parentFraction = AD.SCROLL_FOCUS_FRACTION),
        ) {
            // h1
            item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") { HomeTitle() }

            // Продолжить просмотр (скрыт, если не залогинен / пусто)
            if (continueVisible.isNotEmpty()) {
                item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") { SectionHeader("Продолжить просмотр", bottomPad = 0.dp) }
                itemsIndexed(continueVisible, key = { _, it -> "c${it.id}" }, contentType = { _, _ -> "poster" }) { cIndex, entry ->
                    ContinueWatchingCard(
                        entry = entry,
                        isNew = entry.anime?.id?.let { it in state.continueNew } == true,
                        newEpisodeType = entry.anime?.id?.let { newEpisodeTypes[it] },
                        localCaption = entry.anime?.id?.let { state.continueCaptions[it] },
                        onClick = {
                            FocusMemory.save(FOCUS_SCREEN, SEC_CONTINUE, entry.id)
                            entry.anime?.id?.let(onSeriesClick)
                        },
                        modifier = Modifier.fillMaxWidth()
                            .then(if (cIndex == 0) Modifier.focusRequester(firstContinueReq) else Modifier)
                            .focusRestoreTarget(entry.id == restore.targetIn(SEC_CONTINUE), restore)
                    )
                }
                if (hasTile) {
                    item(key = "c_more", contentType = "poster") {
                        ShowAllTile(
                            hiddenCount = hiddenCount,
                            expanded = showAllContinue,
                            onClick = { showAllContinue = !showAllContinue },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else if (state.continueWatching is SectionState.Loading) {
                item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") { Column { SectionHeader("Продолжить просмотр"); SkeletonAnimeRow() } }
            }

            // Вкладки раздела
            item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") {
                HomeTabs(tabs = tabs, requesters = tabReq, firstContent = firstContentReq)
            }

            // Содержимое вкладки
            when {
                tab == TAB_MY_NEW -> {
                    item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") {
                        Box(Modifier.tabFade(tabFade)) { SectionHeader("Мои новые серии", right = "${myNew.size}", bottomPad = 0.dp) }
                    }
                    itemsIndexed(myNew, key = { _, it -> "n${it.id}" }, contentType = { _, _ -> "poster" }) { nIndex, entry ->
                        ContinueWatchingCard(
                            entry = entry,
                            isNew = true,
                            newEpisodeType = entry.anime?.id?.let { newEpisodeTypes[it] },
                            localCaption = entry.anime?.id?.let { state.continueCaptions[it] },
                            onClick = { entry.anime?.id?.let(onSeriesClick) },
                            modifier = Modifier.fillMaxWidth().tabFade(tabFade)
                                .then(if (nIndex == 0) Modifier.focusRequester(firstContentReq) else Modifier)
                        )
                    }
                }
                tab == TAB_SCHEDULE -> {
                    item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") {
                        Box(Modifier.tabFade(tabFade)) { SectionHeader("Расписание выхода серий", right = "Время ваше, локальное", bottomPad = 0.dp) }
                    }
                    when (val sch = scheduleState) {
                        is ScheduleState.Loading -> item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") { Box(Modifier.tabFade(tabFade)) { SkeletonAnimeRow() } }
                        is ScheduleState.Error -> item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") { Box(Modifier.tabFade(tabFade)) { SectionError(sch.message) } }
                        is ScheduleState.Success -> {
                            if (sch.days.isEmpty()) {
                                item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") {
                                    Box(Modifier.fillMaxWidth().height(Tv.Feedback.EmptyHeight).tabFade(tabFade), contentAlignment = Alignment.Center) {
                                        Text("Расписание пока пусто", color = AppTextHint, style = TvText.Body)
                                    }
                                }
                            }
                            sch.days.forEachIndexed { dayIndex, day ->
                                item(key = "sd${day.key}", span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") {
                                    Box(Modifier.tabFade(tabFade)) { SectionHeader(day.label, bottomPad = 0.dp) }
                                }
                                val list = day.items
                                items(list.size, key = { idx -> "s${day.key}_${list[idx].anime.id}" }, contentType = { "poster" }) { idx ->
                                    val entry = list[idx]
                                    ScheduleCard(
                                        item = entry,
                                        onClick = {
                                            FocusMemory.save(FOCUS_SCREEN, SEC_SCHEDULE, entry.anime.id)
                                            onSeriesClick(entry.anime.id)
                                        },
                                        modifier = Modifier.fillMaxWidth().tabFade(tabFade)
                                            .then(if (dayIndex == 0 && idx == 0) Modifier.focusRequester(firstContentReq) else Modifier)
                                            .focusRestoreTarget(entry.anime.id == restore.targetIn(SEC_SCHEDULE), restore)
                                    )
                                }
                            }
                        }
                    }
                }
                tabState is SectionState.Loading -> {
                    item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") { Box(Modifier.tabFade(tabFade)) { SkeletonAnimeRow() } }
                }
                tabState is SectionState.Error -> {
                    item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") { Box(Modifier.tabFade(tabFade)) { SectionError(tabState.message) } }
                }
                tabState is SectionState.Success -> {
                    val isTop = tab == TAB_TOP
                    val key = if (isTop) SEC_TOP else SEC_ONGOINGS
                    item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") {
                        Box(Modifier.tabFade(tabFade)) {
                            SectionHeader(if (isTop) "Топ по рейтингу" else "Идут сейчас", right = "${tabAnime.size}+ тайтлов", bottomPad = 0.dp)
                        }
                    }
                    itemsIndexed(tabAnime, key = { _, it -> "${key}${it.id}" }, contentType = { _, _ -> "poster" }) { index, anime ->
                        if (index >= tabAnime.size - 5 && !tabState.isLoadingMore && tabState.hasMore) {
                            LaunchedEffect(tabAnime.size, tab) { if (isTop) onLoadMoreTop() else onLoadMoreOngoings() }
                        }
                        ShikimoriAnimeCard(
                            anime = anime,
                            onClick = {
                                FocusMemory.save(FOCUS_SCREEN, key, anime.id)
                                onSeriesClick(anime.id)
                            },
                            modifier = Modifier.fillMaxWidth().tabFade(tabFade)
                                .then(if (index == 0) Modifier.focusRequester(firstContentReq) else Modifier)
                                .focusRestoreTarget(anime.id == restore.targetIn(key), restore)
                        )
                    }
                    if (tabState.isLoadingMore) item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") { LoadMoreSpinner() }
                }
            }
        }
    }
}

/**
 * Вкладки главной. Фокус на вкладке отмечает её сразу, содержимое меняется через 250 мс (см. TabAutoSwitch).
 * Вниз со вкладки — на первый элемент содержимого; вверх из первого ряда — на активную вкладку (enter группы).
 */
@Composable
private fun HomeTabs(
    tabs: TabAutoSwitch<Int>,
    requesters: List<FocusRequester>,
    firstContent: FocusRequester,
) {
    val scope = rememberCoroutineScope()
    val items = remember {
        listOf(
            SegItem(TAB_ONGOING, "Онгоинги"),
            SegItem(TAB_SCHEDULE, "Расписание"),
            SegItem(TAB_TOP, "Топ рейтинга"),
            SegItem(TAB_MY_NEW, "Мои новые серии"),
        )
    }
    ADSegmented(
        items = items,
        mark = tabs.mark,
        requester = { requesters[it] },
        onFocus = { tabs.onFocus(it) },
        // OK на вкладке ничего дополнительного не делает (только применяет отмеченную сразу).
        onClick = { tabs.set(it) },
        itemModifier = {
            Modifier
                .focusProperties { down = firstContent }
                .onPreviewKeyEvent { e ->
                    if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionDown && tabs.pending) {
                        // Вниз раньше, чем сменилось содержимое: применяем вкладку сразу и ставим фокус на первый элемент нового.
                        tabs.commit()
                        scope.launch {
                            repeat(10) {
                                androidx.compose.runtime.withFrameNanos { }
                                if (runCatching { firstContent.requestFocus() }.isSuccess) return@launch
                            }
                        }
                        true
                    } else false
                }
        },
    )
}

// ─── Плитка «Показать все · N» в «Продолжить просмотр» ────────────────────────

/**
 * Последняя карточка ряда (12-й слот): пунктирная рамка, стрелка и «Показать все · N», где N — сколько скрыто.
 * Развёрнуто — «Свернуть». Размер как у постера 2:3, фокус как у карточек тайтлов.
 */
@Composable
private fun ShowAllTile(
    hiddenCount: Int,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(Tv.Radius.Md)
    val dash = AppTextHint.copy(alpha = 0.6f)
    ADPosterSurface(onClick = onClick, shape = shape, modifier = modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                // Зелёная рамка фокуса, как у остальных карточек.
                .adPosterRing(LocalPosterFocus.current, shape)
                .clip(shape)
                .drawBehind {
                    val w = 2.dp.toPx()
                    drawRoundRect(
                        color = dash,
                        topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2),
                        size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                        cornerRadius = CornerRadius(Tv.Radius.Md.toPx()),
                        style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx()))),
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Tv.Space.Sm)) {
                Icon(
                    imageVector = Icons.Outlined.ArrowForward, contentDescription = null,
                    tint = AppTextPrimary, modifier = Modifier.size(Tv.Button.RoundIcon).graphicsLayer { rotationZ = if (expanded) -90f else 0f },
                )
                Text(
                    text = if (expanded) "Свернуть" else "Показать все · $hiddenCount",
                    color = AppTextPrimary, style = TvText.Button,
                    textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = Tv.Space.Sm),
                )
            }
        }
    }
}

// ─── Карточка аниме (портрет, Shikimori) ──────────────────────────────────────

@Composable
fun ShikimoriAnimeCard(
    anime:   ShikimoriAnime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(Tv.Radius.Md)
    val score = anime.scoreValue
    val metaText = when {
        anime.status == "ongoing" && anime.episodesAired > 0 -> "Вышло ${anime.episodesAired} эп."
        anime.episodes > 0                                    -> "${anime.episodes} эп."
        else                                                  -> null
    }
    ADPosterSurface(
        onClick = onClick, shape = shape,
        modifier = modifier
    ) {
        ADPosterBody(
            badge = if (anime.status == "ongoing") "Онгоинг" else null,
            score = if (score != null && score > 0) "$score" else null,
            title = anime.displayName,
            sub   = metaText,
        ) {
            PosterImage(
                url                = anime.image.previewUrl,
                contentDescription = anime.displayName,
                fallbackLabel      = anime.displayName,
                modifier           = Modifier.fillMaxSize()
            )
        }
    }
}

// ─── Карточка расписания (портрет + бейдж, серия и время выхода) ───────────────

@Composable
private fun ScheduleCard(item: ScheduleItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(Tv.Radius.Md)
    val anime = item.anime
    val score = anime.scoreValue
    ADPosterSurface(onClick = onClick, shape = shape, modifier = modifier) {
        ADPosterBody(
            badge = item.badge,
            score = if (score != null && score > 0) "$score" else null,
            title = anime.displayName,
            sub = item.meta.ifBlank { null },
            foot = item.foot,
        ) {
            PosterImage(
                url = anime.image.previewUrl,
                contentDescription = anime.displayName,
                fallbackLabel = anime.displayName,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

// ─── Карточка "Продолжить просмотр" (обычная афиша 2:3, как везде — не 16:9) ──

@Composable
fun ContinueWatchingCard(
    entry: ShikimoriUserRateEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Новая серия: на постере появляется метка «Новая серия» (с типом перевода, если он известен). */
    isNew: Boolean = false,
    /** Тип перевода новой серии (САБЫ/ОЗВУЧКА…), если серию нашёл источник. */
    newEpisodeType: TranslationType? = null,
    /** Подпись под названием по локальному просмотру: «Серия N · остановились на 12:34». */
    localCaption: String? = null,
) {
    val anime = entry.anime ?: return
    val shape = RoundedCornerShape(Tv.Radius.Md)
    val total = if (anime.episodes > 0) anime.episodes.toString() else "?"

    // «Новая серия · САБЫ RU» одной строкой, как .nt в макете (glass); без типа просто «Новая серия».
    val newNote = if (isNew || newEpisodeType != null) newEpisodeType?.let { "Новая серия · ${it.sidebarLabel}" } ?: "Новая серия" else null
    // На постере: «17/70» слева, оценка справа, полоса прогресса внизу; плашка «Новая серия» только когда серия правда новая.
    // Под названием, как на ПК: «TV · 1998», ниже «Серия 18 · остановились на 0:06» (номер серии не занимает вторую плашку на постере).
    val score = anime.scoreValue
    val progress = if (anime.episodes > 0 && entry.episodes > 0) entry.episodes.toFloat() / anime.episodes else null
    ADPosterSurface(onClick = onClick, shape = shape, modifier = modifier) {
        ADPosterBody(
            badge = "${entry.episodes}/$total",
            score = if (score != null && score > 0) "$score" else null,
            note  = newNote,
            progress = progress,
            title = anime.displayName,
            sub   = animeKindYear(anime),
            foot  = localCaption,
            footMaxLines = 2,
        ) {
            PosterImage(
                url                = anime.image.previewUrl,
                contentDescription = anime.displayName,
                fallbackLabel      = anime.displayName,
                modifier           = Modifier.fillMaxSize()
            )
        }
    }
}

/** «TV · 1998»: тип и год выхода (первые 4 цифры aired_on). Пусто, если неизвестно ни то ни другое. */
private fun animeKindYear(anime: ShikimoriAnime): String? {
    val kind = when (anime.kind) {
        "tv" -> "TV"
        "movie" -> "Фильм"
        "ova" -> "OVA"
        "ona" -> "ONA"
        "special" -> "Спешл"
        "tv_special" -> "TV-спешл"
        "music" -> "Клип"
        else -> anime.kind.uppercase().ifBlank { null }
    }
    val year = anime.airedOn?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) }
    return listOfNotNull(kind, year).joinToString(" · ").ifBlank { null }
}

// ─── Заголовок секции ─────────────────────────────────────────────────────────

@Composable
fun SectionHeader(
    title: String,
    right: String? = null,
    horizontalPad: Boolean = false,
    /** Отступ под заголовком. В сетке главной ставим 0: до карточек остаётся только зазор сетки Gy. */
    bottomPad: androidx.compose.ui.unit.Dp = Tv.Space.Md,
) {
    // Полоска слева 4 dp, отступ 12, заголовок TvText.Heading, снизу 12; справа мета TvText.Meta.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (horizontalPad) Tv.Shell.PagePad else 0.dp)
            .padding(bottom = bottomPad),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(Tv.Space.Xs).fillMaxHeight().background(GreenPrimary))
            Text(
                text     = title,
                color    = AppTextPrimary,
                style    = TvText.Heading,
                modifier = Modifier.padding(start = Tv.Space.Md),
            )
        }
        if (right != null) Text(right, color = AppTextHint, style = TvText.Meta)
    }
}

/** h1 «Смотреть сейчас» + справа «Shikimori · Anime365». */
@Composable
private fun HomeTitle() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text("Смотреть сейчас", color = AppTextPrimary, style = TvText.Title)
        Text("Shikimori · Anime365", color = AppTextHint, style = TvText.Meta)
    }
}

// ─── Вспомогательные ──────────────────────────────────────────────────────────

@Composable
private fun SectionError(message: String) {
    Box(
        modifier         = Modifier.fillMaxWidth().height(Tv.Feedback.EmptyHeight),
        contentAlignment = Alignment.Center
    ) {
        Text("Ошибка: $message", color = AppTextHint, style = TvText.Body)
    }
}

@Composable
fun LoadMoreSpinner() {
    Box(
        // Высота как у карточки сетки: постер 2:3 + полоска с названием.
        modifier         = Modifier.width(Tv.Feedback.SpinnerColumnWidth).height(Tv.Grid.LargeMin * 1.5f + Tv.Space.Xxxl),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            color    = GreenPrimary,
            modifier = Modifier.size(Tv.Feedback.Spinner)
        )
    }
}

// ─── Превью для Android Studio (Split → Build & Refresh), без эмулятора и сборки APK ──────────────

private fun fakeAnime(i: Int) = ShikimoriAnime(
    id = i,
    name = "Anime $i",
    russian = "Аниме номер $i",
    kind = "tv",
    airedOn = "${1998 + i}-04-01",
    score = "8.${i % 10}",
    status = "ongoing",
    episodes = 12,
    episodesAired = (i % 12) + 1,
)

// 960x540 dp: на столько dp система раскладывает ТВ-панель (720p/1080p/4K), см. комментарий в ComposeTvTheme.
// dpi=160 даёт 1 dp = 1 px, поэтому превью ровно 960x540 dp. Нужна чёткая картинка: "spec:width=3840px,height=2160px,dpi=640".
@Preview(
    name = "TV 960x540 dp (как на реальном)",
    device = "spec:width=960dp,height=540dp,dpi=160",
    showBackground = true,
    backgroundColor = 0xFF000000,
)
@Composable
private fun CatalogScreenPreview() {
    // «Масштаб интерфейса» из настроек на ТВ (1.0 по умолчанию). Подставь своё значение, если оно другое.
    com.techlads.composetv.ui.common.UiScaleState.scale = 1.0f
    ComposeTvTheme {
        CatalogScreenContent(
            state = HomeState(
                continueWatching = SectionState.Success(
                    List(6) { ShikimoriUserRateEntry(id = it, episodes = it + 1, anime = fakeAnime(it)) }
                ),
                continueCaptions = mapOf(0 to "Серия 18 · остановились на 0:06", 1 to "Серия 1180 · остановились на 0:01"),
                ongoings = SectionState.Success(List(18) { fakeAnime(it) }),
                topRated = SectionState.Success(List(18) { fakeAnime(it + 100) }),
            ),
            scheduleState = ScheduleState.Loading,
            newEpisodeTypes = emptyMap(),
            onSeriesClick = {},
        )
    }
}
