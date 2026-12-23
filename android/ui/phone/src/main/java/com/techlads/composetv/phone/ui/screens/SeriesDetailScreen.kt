@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)

package com.techlads.composetv.phone.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import com.techlads.composetv.data.model.EpisodeWithTranslations
import com.techlads.composetv.data.model.ShikimoriAnime
import com.techlads.composetv.data.model.ShikimoriCharacterAnimeAppearance
import com.techlads.composetv.data.model.ShikimoriCharacterDetail
import com.techlads.composetv.data.model.ShikimoriCharacterRole
import com.techlads.composetv.data.model.ShikimoriPersonDetail
import com.techlads.composetv.data.model.ShikimoriRateStatus
import com.techlads.composetv.data.model.ShikimoriRelated
import com.techlads.composetv.data.model.ShikimoriScreenshot
import com.techlads.composetv.data.model.TranslationType
import com.techlads.composetv.features.details.CardWatchAction
import com.techlads.composetv.features.details.CardWatchButton
import com.techlads.composetv.features.details.DetailState
import com.techlads.composetv.features.details.FreeSourcesViewModel
import com.techlads.composetv.features.details.SeriesDetailViewModel
import com.techlads.composetv.features.details.cardWatchButton
import com.techlads.composetv.features.details.formatNextEpisode
import com.techlads.composetv.features.episodes.EpisodesViewModel
import com.techlads.composetv.features.episodes.FreePlaybackViewModel
import com.techlads.composetv.sources.model.SourceId
import com.techlads.composetv.utils.AppPreferences
import com.techlads.composetv.utils.VideoMode
import com.techlads.composetv.phone.theme.*
import com.techlads.composetv.ui.common.AppPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.techlads.composetv.ui.common.design.adClickable
import com.techlads.composetv.ui.common.design.ADSheet
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput

fun String.removeBbCodePhone(): String = replace(Regex("\\[.*?]"), "")

/** ★9.25 → "Великолепно" и т.п. — та же словесная шкала, что на TV. */
private fun scoreWordPhone(score: Double): String = when {
    score >= 8.0 -> "Великолепно"
    score >= 7.0 -> "Хорошо"
    score >= 6.0 -> "Неплохо"
    score >= 5.0 -> "Средне"
    score > 0.0  -> "Плохо"
    else         -> ""
}

/** Диапазон серий в чипе — как на ТВ (EpisodeStrip.RANGE_SIZE). */
private const val RANGE_SIZE = 100

private fun typeShortPhone(t: TranslationType): String = when (t) {
    TranslationType.VOICE_RU -> "Озвучка RU"
    TranslationType.SUB_RU   -> "Сабы RU"
    TranslationType.VOICE_UA -> "Озвучка UA"
    TranslationType.SUB_UA   -> "Сабы UA"
    TranslationType.VOICE_EN -> "English Dub"
    TranslationType.SUB_EN   -> "English Subs"
    TranslationType.SUB_JP   -> "Japanese Subs"
    TranslationType.RAW      -> "Оригинал"
}

@Composable
private fun statusStylePhone(status: ShikimoriRateStatus): Pair<String, Color> = when (status) {
    ShikimoriRateStatus.WATCHING   -> "Смотрю"        to StatusWatch
    ShikimoriRateStatus.REWATCHING -> "Пересматриваю" to StatusWatch
    ShikimoriRateStatus.COMPLETED  -> "Просмотрено"   to StatusDone
    ShikimoriRateStatus.PLANNED    -> "В планах"      to StatusPlan
    ShikimoriRateStatus.ON_HOLD    -> "Отложено"      to StatusHold
    ShikimoriRateStatus.DROPPED    -> "Брошено"       to StatusDrop
}

// ─── Экран ────────────────────────────────────────────────────────────────────
// Логика кнопки «Продолжить», ожидания данных и запуска серий — копия ТВ-карточки
// (ui/tv/.../details/SeriesDetailScreen.kt), на общем коде из feature:details и feature:episodes.

@Composable
fun SeriesDetailScreen(
    seriesId: Int,
    onBack: () -> Unit,
    /** Старое окно «Серии» — запасной путь с ручным выбором команды (долгое нажатие на зелёную кнопку). */
    onWatchClick: (seriesId: Int, title: String, total: Int, watched: Int) -> Unit,
    onRelatedClick: (Int) -> Unit,
    onStudioClick: (Int) -> Unit = {},
    onVideoReady: (String) -> Unit = {},
    viewModel: SeriesDetailViewModel = hiltViewModel(),
    episodesViewModel: EpisodesViewModel = hiltViewModel(),
    freeViewModel: FreeSourcesViewModel = hiltViewModel(),
    freePlaybackViewModel: FreePlaybackViewModel = hiltViewModel()
) {
    LaunchedEffect(seriesId) { viewModel.load(seriesId) }
    val rawState by viewModel.state.collectAsState()
    val epState by episodesViewModel.state.collectAsState()
    val characterDetailById by viewModel.characterDetailById.collectAsState()
    val personDetailById by viewModel.personDetailById.collectAsState()
    val context = LocalContext.current

    // Режим видео: FREE — серии берутся из бесплатных источников (AniLiberty/AnimeVost), а не из Anime365.
    // Чтобы кнопка «Смотреть», ворота и список серий работали без переписывания, в FREE подменяем в состоянии
    // поля Anime365 их аналогами из источников («есть откуда смотреть» / «поиск закончен» / «последняя серия»).
    val freeMode = remember { AppPreferences(context).videoMode == VideoMode.FREE }
    val freeState by freeViewModel.state.collectAsState()
    val state: DetailState = run {
        val raw = rawState
        if (freeMode && raw is DetailState.Success) {
            raw.copy(
                anime365SeriesId = if (freeState.selected != null) raw.anime.id else null,
                anime365Resolved = raw.anime365Resolved && freeState.resolved,
                latestEpisode = freeState.episodes.maxOfOrNull { it.number },
                latestEpisodeChecked = freeState.resolved,
            )
        } else raw
    }
    val episodes = if (freeMode) freeState.episodes else epState.episodes
    val episodesLoading = if (freeMode) !freeState.resolved else epState.isLoading

    // Клик до окончания загрузки → оверлей «Ищем серию…», дальше продолжаем сами. Назад отменяет.
    var pendingWatch by remember { mutableStateOf(false) }
    BackHandler(enabled = pendingWatch) { pendingWatch = false }

    // Ошибка запуска серии (нет перевода, сеть) — тостом, а не молча.
    LaunchedEffect(epState.playError) {
        epState.playError?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            episodesViewModel.clearPlayError()
        }
    }

    when (val s = state) {
        is DetailState.Loading -> {
            Box(Modifier.fillMaxSize().background(PhoneBg), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PhoneGreen)
            }
        }
        is DetailState.Error -> {
            Column(
                Modifier.fillMaxSize().background(PhoneBg),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
            ) {
                Text(s.message, color = PhoneTextSecondary, fontSize = 14.sp)
                TextButton(onClick = onBack) { Text("Назад", color = PhoneGreen) }
            }
        }
        is DetailState.Success -> {
            val animeTitle = s.anime.displayName
            if (freeMode) LaunchedEffect(s.anime.id) { freeViewModel.load(s.anime) }
            // Список серий (с кэшем и фоновым обновлением) грузим сразу, как только известен id на Anime365.
            LaunchedEffect(s.anime365SeriesId) {
                s.anime365SeriesId?.let {
                    episodesViewModel.load(it, animeTitle, s.anime.episodes, s.anime.userRate?.episodes ?: 0)
                }
            }

            val effectiveWatched = maxOf(s.anime.userRate?.episodes ?: 0, epState.lastWatchedEpisode.coerceAtLeast(0))
            val episodesReady = !episodesLoading && episodes.isNotEmpty()
            val latest = (if (episodesReady) episodes.maxOf { it.number } else null) ?: s.latestEpisode
            val nextAtText = remember(s.nextEpisodeAt) { formatNextEpisode(s.nextEpisodeAt) }
            val watch = s.cardWatchButton(effectiveWatched, latest, nextAtText)

            fun play(ep: EpisodeWithTranslations) {
                if (freeMode) {
                    val source = freeState.selected
                    val series = freeState.series
                    if (source == null || series == null) {
                        Toast.makeText(context, "В бесплатных источниках ничего нет", Toast.LENGTH_SHORT).show()
                        return
                    }
                    freePlaybackViewModel.play(
                        animeTitle = animeTitle,
                        source = source,
                        series = series,
                        episodes = freeState.sourceEpisodes,
                        number = ep.number,
                        onVideoUrl = onVideoReady,
                        onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() },
                        shikimoriId = s.anime.id,
                        totalEpisodes = s.anime.episodes,
                    )
                    return
                }
                episodesViewModel.smartPlay(
                    episode = ep,
                    onVideoUrl = onVideoReady,
                    onNoTranslations = {
                        Toast.makeText(context, "Для серии ${ep.number} пока нет ни озвучки, ни субтитров", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            fun onMainClick() {
                when (watch.action) {
                    CardWatchAction.NONE ->
                        Toast.makeText(context, if (freeMode) "В бесплатных источниках ничего нет" else "На Anime365 пока нечего смотреть", Toast.LENGTH_SHORT).show()
                    CardWatchAction.WAIT ->
                        Toast.makeText(
                            context,
                            if (nextAtText != null && latest != null) "Серия ${latest + 1} выйдет $nextAtText" else "Новой серии пока нет",
                            Toast.LENGTH_LONG
                        ).show()
                    CardWatchAction.PENDING -> pendingWatch = true
                    CardWatchAction.PLAY_NEXT, CardWatchAction.REWATCH -> {
                        if (!episodesReady) { pendingWatch = true; return }
                        val ep = if (watch.action == CardWatchAction.REWATCH) episodes.firstOrNull()
                                 else episodes.firstOrNull { it.number > effectiveWatched }
                        if (ep != null) play(ep)
                        else Toast.makeText(context, "Серия не найдена", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            val currentMainClick by rememberUpdatedState(::onMainClick)

            // Ждали данные — как только они готовы (или загрузка кончилась ошибкой), продолжаем сами.
            val loadFinished = !episodesLoading
            LaunchedEffect(pendingWatch, watch.action, episodesReady, loadFinished) {
                if (!pendingWatch) return@LaunchedEffect
                val needsEpisodes = watch.action == CardWatchAction.PLAY_NEXT || watch.action == CardWatchAction.REWATCH
                when {
                    watch.action == CardWatchAction.PENDING && s.anime365Resolved && s.anime365SeriesId != null && loadFinished && !episodesReady -> {
                        pendingWatch = false
                        Toast.makeText(context, "Не удалось загрузить серии", Toast.LENGTH_SHORT).show()
                    }
                    watch.action == CardWatchAction.PENDING -> Unit
                    needsEpisodes && !episodesReady && loadFinished -> {
                        pendingWatch = false
                        Toast.makeText(context, "Не удалось загрузить серии", Toast.LENGTH_SHORT).show()
                    }
                    needsEpisodes && !episodesReady -> Unit
                    else -> { pendingWatch = false; currentMainClick() }
                }
            }

            // Ворота, как на ТВ: карточка не показывается, пока не готовы серии и свежий прогресс (иначе текст кнопки
            // перескакивает «Продолжить · 4» → «Продолжить · 5» уже на глазах). Страховка: через 10 с открываем в любом случае.
            var gateTimedOut by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { delay(10_000); gateTimedOut = true }
            val gateOpen = gateTimedOut ||
                (s.anime365Resolved && s.userRateChecked && (s.anime365SeriesId == null || !episodesLoading))

            Box(Modifier.fillMaxSize()) {
                if (!gateOpen) {
                    CardGate(posterUrl = s.anime.image.originalUrl, title = animeTitle, onBack = onBack)
                } else {
                    Box(Modifier.fillMaxSize().then(if (pendingWatch) Modifier.blur(16.dp) else Modifier)) {
                        DetailBody(
                            s = s,
                            watch = watch,
                            episodes = episodes,
                            episodesLoading = episodesLoading,
                            watched = effectiveWatched,
                            translationType = if (!freeMode && s.anime365SeriesId != null && epState.episodes.isNotEmpty()) epState.selectedType else null,
                            availableTypes = TranslationType.entries.filter { (epState.typeCounts[it] ?: 0) > 0 },
                            onBack = onBack,
                            onWatchClick = { onMainClick() },
                            onWatchLongClick = {
                                // Старое окно «Серии» (типы перевода, студии) — только у Anime365.
                                if (!freeMode) s.anime365SeriesId?.let { onWatchClick(it, animeTitle, s.anime.episodes, effectiveWatched) }
                            },
                            onPlayEpisode = { play(it) },
                            onTypeSelected = episodesViewModel::selectType,
                            onRelatedClick = onRelatedClick,
                            onStudioClick = onStudioClick,
                            onStatusSelected = viewModel::updateStatus,
                            onScoreSelected = viewModel::updateScore,
                            onRemoveFromList = viewModel::removeFromList,
                            onMarkWatched = viewModel::setWatchedEpisodes,
                            characterDetailById = characterDetailById,
                            onCharacterVisible = viewModel::loadCharacterDetail,
                            personDetailById = personDetailById,
                            onPersonClick = viewModel::loadPersonDetail,
                            sources = if (freeMode) freeState.readySources else emptyList(),
                            selectedSource = freeState.selected,
                            onSourceSelected = freeViewModel::select,
                            noSeriesText = if (freeMode) "Нет в бесплатных источниках" else "На Anime365 этого тайтла пока нет"
                        )
                    }
                }
                if (pendingWatch) {
                    Box(
                        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = Color.White)
                            Spacer(Modifier.height(14.dp))
                            Text("Ищем серию…", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/** Экран ожидания, пока готовятся серии: постер, название и индикатор (телефонная версия EpisodesGate с ТВ). */
@Composable
private fun CardGate(posterUrl: String?, title: String, onBack: () -> Unit) {
    Box(Modifier.fillMaxSize().background(PhoneBg)) {
        IconButton(onClick = onBack, modifier = Modifier.padding(4.dp).size(48.dp)) {
            Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = PhoneTextSecondary)
        }
        Column(Modifier.align(Alignment.Center).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.width(120.dp).height(172.dp).clip(RoundedCornerShape(PhoneDim.RadiusCard)).background(PhoneSurface2)) {
                PhonePosterImage(url = posterUrl, contentDescription = title, fallbackLabel = title, contentScale = ContentScale.Crop)
            }
            Spacer(Modifier.height(16.dp))
            Text(
                title, color = PhoneTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(14.dp))
            CircularProgressIndicator(color = PhoneGreen, modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
        }
    }
}

// ─── Тело карточки: герой + закреплённые вкладки «Серии | Подробнее» ─────────────

@Composable
private fun DetailBody(
    s: DetailState.Success,
    watch: CardWatchButton,
    episodes: List<EpisodeWithTranslations>,
    episodesLoading: Boolean,
    watched: Int,
    translationType: TranslationType?,
    availableTypes: List<TranslationType>,
    onBack: () -> Unit,
    onWatchClick: () -> Unit,
    onWatchLongClick: () -> Unit,
    onPlayEpisode: (EpisodeWithTranslations) -> Unit,
    onTypeSelected: (TranslationType) -> Unit,
    onRelatedClick: (Int) -> Unit,
    onStudioClick: (Int) -> Unit,
    onStatusSelected: (ShikimoriRateStatus) -> Unit,
    onScoreSelected: (Int) -> Unit,
    onRemoveFromList: () -> Unit,
    characterDetailById: Map<Int, ShikimoriCharacterDetail?>,
    onCharacterVisible: (Int) -> Unit,
    personDetailById: Map<Int, ShikimoriPersonDetail?>,
    onPersonClick: (Int) -> Unit,
    /** FREE: готовые источники; чип «Источник» показывается, только если их больше одного. */
    sources: List<SourceId> = emptyList(),
    selectedSource: SourceId? = null,
    onSourceSelected: (SourceId) -> Unit = {},
    noSeriesText: String = "На Anime365 этого тайтла пока нет",
    /** Прогресс на Shikimori: просмотрено N серий (меню серии по долгому нажатию). */
    onMarkWatched: (Int) -> Unit = {}
) {
    val anime = s.anime
    val userRate = anime.userRate
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var tab by rememberSaveable { mutableStateOf(0) }            // 0 — Серии, 1 — Подробнее
    // Меню серии (долгое нажатие на строке): «Отметить просмотренной», «Отметить все до этой», «Скачать», «Выбрать перевод».
    var menuEpisode by remember { mutableStateOf<EpisodeWithTranslations?>(null) }
    val menuContext = LocalContext.current
    var showTypeSheet by remember { mutableStateOf(false) }
    var showSourceSheet by remember { mutableStateOf(false) }
    var showStatusSheet by remember { mutableStateOf(false) }
    var showScoreSheet by remember { mutableStateOf(false) }
    var openCharacterId by remember { mutableStateOf<Int?>(null) }
    var openPersonId by remember { mutableStateOf<Int?>(null) }

    val authors = s.roles.filter { it.person != null }
    val characters = s.roles.filter { it.character != null }

    // ── Диапазоны серий: та же логика, что в EpisodeStrip на ТВ ──
    // Границы чипа — по реально существующим номерам (1101–1182, а не 1101–1200).
    val bounds = remember(episodes) {
        episodes.groupBy { (it.number - 1).coerceAtLeast(0) / RANGE_SIZE }
            .mapValues { (_, list) -> list.minOf { it.number } to list.maxOf { it.number } }
    }
    val ranges = remember(bounds) { bounds.keys.sorted() }
    // Следующая к просмотру серия — по ней выбираем стартовый диапазон.
    val nextNumber = remember(episodes.size, watched) { episodes.firstOrNull { it.number > watched }?.number }
    val initialRange = ((nextNumber ?: watched).coerceAtLeast(1) - 1) / RANGE_SIZE
    var selectedRange by remember { mutableStateOf<Int?>(null) }
    val activeRange = if (ranges.isEmpty()) 0
        else (selectedRange ?: initialRange).let { if (it in ranges) it else ranges.last() }
    val visibleEpisodes = remember(episodes, activeRange) {
        episodes.filter { (it.number - 1).coerceAtLeast(0) / RANGE_SIZE == activeRange }
    }

    val widthClass = rememberWindowWidthClass()
    // В компакте герой — первый элемент списка (индексы серий сдвинуты на 1), на планшете он вне списка.
    val heroOffset = if (widthClass == WindowWidthClass.COMPACT) 1 else 0

    val hero: @Composable () -> Unit = {
        CardHero(
            s = s, watch = watch,
            translationType = translationType,
            sourceLabel = selectedSource?.displayName?.let { if (sources.size > 1) "$it ▾" else it },
            onBack = onBack,
            onWatchClick = onWatchClick, onWatchLongClick = onWatchLongClick,
            onTypeClick = { showTypeSheet = true },
            onSourceClick = { if (sources.size > 1) showSourceSheet = true },
            onStatusClick = { showStatusSheet = true },
            onScoreClick = { showScoreSheet = true },
            onStudioClick = onStudioClick
        )
    }

    // Сколько элементов в списке до первой серии (нужно, чтобы по тапу на «Серии» прыгнуть к месту, где остановился).
    val tabs: LazyListScope.() -> Unit = {
        stickyHeader(key = "tabs") {
            CardTabsBar(
                selected = tab,
                episodesCount = episodes.size,
                onSelect = { index ->
                    val same = index == tab
                    tab = index
                    if (index == 0 && same) {
                        // Повторный тап по «Серии» — к серии, на которой остановился.
                        val pos = visibleEpisodes.indexOfFirst { it.number == nextNumber }.coerceAtLeast(0)
                        val chipsItems = if (ranges.size > 1) 1 else 0
                        scope.launch { listState.animateScrollToItem(index = heroOffset + 1 + chipsItems + (pos - 1).coerceAtLeast(0)) }
                    }
                }
            )
        }
        if (tab == 0) {
            if (ranges.size > 1) {
                item(key = "ranges") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = PhoneDim.ScreenPad, vertical = 10.dp)
                    ) {
                        items(ranges, key = { it }) { r ->
                            val (from, to) = bounds[r] ?: (r * RANGE_SIZE + 1 to (r + 1) * RANGE_SIZE)
                            RangeChip(label = "$from–$to", selected = r == activeRange) {
                                selectedRange = r
                                scope.launch { listState.animateScrollToItem(heroOffset + 1 + 1) }
                            }
                        }
                    }
                }
            }
            when {
                s.anime365SeriesId == null -> item(key = "no-series") {
                    CardEmptyNote(noSeriesText)
                }
                episodes.isEmpty() && episodesLoading -> items(4, key = { "sk$it" }) { CardEpisodeSkeleton() }
                episodes.isEmpty() -> item(key = "no-eps") { CardEmptyNote("Серий пока нет") }
                else -> items(visibleEpisodes, key = { it.episodeId }) { ep ->
                    CardEpisodeRow(
                        number = ep.number,
                        watched = ep.number <= watched,
                        isNext = ep.number == nextNumber,
                        onClick = { onPlayEpisode(ep) },
                        onLongClick = { menuEpisode = ep }
                    )
                }
            }
        } else {
            // Те же блоки и в том же порядке, что и на ТВ (DetailsPane): кадры, создатели, персонажи, связанные, похожие.
            if (s.screenshots.isNotEmpty()) {
                item(key = "shots-l") { SectionLbl("Кадры") }
                item(key = "shots") { ScreenshotsRow(s.screenshots) }
            }
            if (authors.isNotEmpty()) {
                item(key = "authors-l") { SectionLbl("Создатели") }
                item(key = "authors") { AuthorsRow(authors) { id -> onPersonClick(id); openPersonId = id } }
            }
            if (characters.isNotEmpty()) {
                item(key = "chars-l") { SectionLbl("Персонажи") }
                item(key = "chars") { CharactersRow(characters, characterDetailById, onCharacterVisible, onCharacterClick = { openCharacterId = it }) }
            }
            if (s.related.isNotEmpty()) {
                item(key = "rel-l") { SectionLbl("Связанные тайтлы") }
                item(key = "rel") { RelatedRow(s.related, onRelatedClick) }
            }
            if (s.similar.isNotEmpty()) {
                item(key = "sim-l") { SectionLbl("Похожие") }
                item(key = "sim") { SimilarRow(s.similar, onRelatedClick) }
            }
            if (s.screenshots.isEmpty() && authors.isEmpty() && characters.isEmpty() && s.related.isEmpty() && s.similar.isEmpty()) {
                item(key = "empty-details") { CardEmptyNote("Подробностей пока нет") }
            }
        }
    }

    menuEpisode?.let { ep ->
        val n = ep.number
        val close = { menuEpisode = null }
        CardSheet(title = "Серия $n", subtitle = null, onDismiss = close) {
            CardSheetRow("Отметить просмотренной", selected = false, accent = PhoneGreen) {
                when {
                    n <= watched -> Toast.makeText(menuContext, "Серия $n уже отмечена", Toast.LENGTH_SHORT).show()
                    n == watched + 1 -> {
                        onMarkWatched(n)
                        Toast.makeText(menuContext, "Серия $n отмечена просмотренной", Toast.LENGTH_SHORT).show()
                    }
                    // Прогресс хранится числом (как в Shikimori): одну серию в середине отметить нельзя.
                    else -> Toast.makeText(menuContext, "Прогресс идёт по порядку — выберите «Отметить все до этой»", Toast.LENGTH_LONG).show()
                }
                close()
            }
            CardSheetRow("Отметить все до этой", selected = false, accent = PhoneGreen) {
                if (n > watched) {
                    onMarkWatched(n)
                    Toast.makeText(menuContext, "Отмечены серии до $n", Toast.LENGTH_SHORT).show()
                } else Toast.makeText(menuContext, "Серии до $n уже отмечены", Toast.LENGTH_SHORT).show()
                close()
            }
            CardSheetRow("Скачать", selected = false, accent = PhoneGreen) {
                Toast.makeText(menuContext, "Скачивание серий пока недоступно", Toast.LENGTH_SHORT).show()
                close()
            }
            CardSheetRow("Выбрать перевод для серии", selected = false, accent = PhoneGreen) {
                close()
                onWatchLongClick()
            }
        }
    }

    // Компакт (телефон) — единый вертикальный скролл: герой первым элементом, под ним закреплённые вкладки.
    // Медиум/расширенный (планшет) — герой фиксированной ширины слева, вкладки и контент справа своим списком.
    when (widthClass) {
        WindowWidthClass.COMPACT -> {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize().background(PhoneBg).tabSwipe(tab) { tab = it }, contentPadding = PaddingValues(bottom = 32.dp)) {
                item(key = "hero") { hero() }
                tabs()
            }
        }
        else -> {
            Row(modifier = Modifier.fillMaxSize().background(PhoneBg)) {
                Column(
                    modifier = Modifier.width(360.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)
                ) { hero() }
                Box(Modifier.width(1.dp).fillMaxHeight().background(PhoneSurface3))
                LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxHeight().tabSwipe(tab) { tab = it }, contentPadding = PaddingValues(bottom = 32.dp)) {
                    tabs()
                }
            }
        }
    }

    // ── Шторки ──
    if (showSourceSheet && selectedSource != null) {
        CardSheet(title = "Источник", subtitle = "Озвучка у источников разная, выбор запоминается для тайтла", onDismiss = { showSourceSheet = false }) {
            sources.forEach { source ->
                CardSheetRow(
                    label = source.displayName, selected = source == selectedSource, accent = PhoneGreen,
                    onClick = { showSourceSheet = false; onSourceSelected(source) }
                )
            }
        }
    }

    if (showTypeSheet && translationType != null) {
        CardSheet(title = "Озвучка / субтитры", subtitle = "Конкретную команду озвучки выбирайте в плеере", onDismiss = { showTypeSheet = false }) {
            val options = availableTypes.ifEmpty { listOf(translationType) }
            options.forEach { type ->
                CardSheetRow(
                    label = type.label, selected = type == translationType, accent = PhoneGreen,
                    onClick = { showTypeSheet = false; onTypeSelected(type) }
                )
            }
        }
    }

    if (showStatusSheet) {
        val current = userRate?.status?.let { ShikimoriRateStatus.fromApiValue(it) }
        CardSheet(
            title = if (current != null) "Изменить статус" else "Добавить в список",
            subtitle = current?.let { "Сейчас: ${statusStylePhone(it).first}" },
            onDismiss = { showStatusSheet = false }
        ) {
            ShikimoriRateStatus.entries.forEach { status ->
                val (label, color) = statusStylePhone(status)
                CardSheetRow(
                    label = label, selected = status == current, accent = color,
                    onClick = { showStatusSheet = false; onStatusSelected(status) }
                )
            }
            if (userRate != null) {
                Spacer(Modifier.height(8.dp))
                CardSheetRow(
                    label = "Удалить из списка", selected = false, accent = PhoneRed, labelColor = PhoneRed,
                    onClick = { showStatusSheet = false; onRemoveFromList() }
                )
            }
        }
    }

    if (showScoreSheet) {
        ADSheet(onDismiss = { showScoreSheet = false }, containerColor = PhoneSurface) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp).padding(bottom = 24.dp)) {
                Text("Моя оценка", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PhoneTextPrimary)
                Spacer(Modifier.height(14.dp))
                PhoneScoreGrid(
                    currentScore = userRate?.score ?: 0,
                    onScoreSelected = { score -> showScoreSheet = false; onScoreSelected(score) }
                )
            }
        }
    }

    val personId = openPersonId
    if (personId != null) {
        val role = authors.firstOrNull { it.person?.id == personId }
        if (role?.person != null) {
            PersonDialogPhone(
                person = role.person!!,
                roleLabel = role.primaryRole,
                detail = personDetailById[personId],
                onAnimeClick = { onRelatedClick(it); openPersonId = null },
                onDismiss = { openPersonId = null }
            )
        }
    }

    val characterId = openCharacterId
    if (characterId != null) {
        val role = characters.firstOrNull { it.character?.id == characterId }
        if (role?.character != null) {
            CharacterDialogPhone(
                character = role.character!!,
                roleLabel = role.primaryRole,
                detail = characterDetailById[characterId],
                onAnimeClick = { onRelatedClick(it); openCharacterId = null },
                onDismiss = { openCharacterId = null }
            )
        }
    }
}

// ─── Закреплённая панель вкладок ──────────────────────────────────────────────

/** Свайп по пустому месту страницы переключает вкладки «Серии» и «Подробнее»; горизонтальные ряды внутри скроллятся сами. */
private fun Modifier.tabSwipe(tab: Int, onTab: (Int) -> Unit): Modifier = pointerInput(tab) {
    var total = 0f
    detectHorizontalDragGestures(
        onDragStart = { total = 0f },
        onDragEnd = {
            if (total < -120f && tab == 0) onTab(1) else if (total > 120f && tab == 1) onTab(0)
        },
        onHorizontalDrag = { _, dx -> total += dx },
    )
}

@Composable
private fun CardTabsBar(selected: Int, episodesCount: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().background(PhoneBg)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = PhoneDim.ScreenPad)) {
            val labels = listOf(if (episodesCount > 0) "Серии · $episodesCount" else "Серии", "Подробнее")
            labels.forEachIndexed { index, label ->
                val isSel = index == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clickable { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        label,
                        fontSize = 15.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSel) PhoneGreen else PhoneTextHint,
                        maxLines = 1
                    )
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier
                            .fillMaxWidth(0.6f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                            .background(if (isSel) PhoneGreen else Color.Transparent)
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(PhoneSurface3))
    }
}

@Composable
private fun RangeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) PhoneGreen else PhoneSurface)
            .border(1.dp, if (selected) PhoneGreen else PhoneSurface3, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (selected) Color.White else PhoneTextPrimary, maxLines = 1)
    }
}

// ─── Строка серии: плитка с номером (как на ТВ), без команды озвучки, длительности и «X из Y» ──

@Composable
private fun CardEpisodeRow(number: Int, watched: Boolean, isNext: Boolean, onClick: () -> Unit, onLongClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            // Строка во всю ширину не сжимается при нажатии (pressedScale = 1f), ripple остаётся.
            .adClickable(pressedScale = 1f, onLongClick = onLongClick, onClick = onClick)
            .padding(horizontal = PhoneDim.ScreenPad, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    when {
                        isNext  -> PhoneGreen
                        watched -> PhoneGreenBg
                        else    -> PhoneSurface2
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                number.toString(),
                fontSize = if (number > 999) 13.sp else 15.sp,
                fontWeight = FontWeight.Black,
                color = when {
                    isNext  -> Color.White
                    watched -> PhoneGreen
                    else    -> PhoneTextPrimary
                },
                maxLines = 1
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("Серия $number", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = PhoneTextPrimary, maxLines = 1)
            if (isNext) Text("Следующая", fontSize = 12.sp, color = PhoneGreen, fontWeight = FontWeight.Medium)
        }
        if (watched) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = "Просмотрено", tint = PhoneGreen, modifier = Modifier.size(22.dp))
        } else {
            Icon(Icons.Rounded.PlayArrow, contentDescription = "Смотреть", tint = PhoneTextHint, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun CardEpisodeSkeleton() {
    Row(
        modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = PhoneDim.ScreenPad, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(PhoneSurface2))
        Spacer(Modifier.width(14.dp))
        Box(Modifier.width(110.dp).height(14.dp).clip(RoundedCornerShape(7.dp)).background(PhoneSurface2))
    }
}

@Composable
private fun CardEmptyNote(text: String) {
    Text(
        text, color = PhoneTextHint, fontSize = 14.sp, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = PhoneDim.ScreenPad, vertical = 32.dp)
    )
}

// ─── Шторка выбора (тип перевода / статус) ───────────────────────────────────

@Composable
private fun CardSheet(title: String, subtitle: String?, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ADSheet(onDismiss = onDismiss, containerColor = PhoneSurface) {
        Column(modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = PhoneTextPrimary)
            if (subtitle != null) {
                Text(subtitle, fontSize = 13.sp, color = PhoneTextHint, modifier = Modifier.padding(top = 3.dp))
            }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun CardSheetRow(
    label: String,
    selected: Boolean,
    accent: Color,
    labelColor: Color? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent.copy(alpha = 0.14f) else PhoneSurface2)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label, fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = labelColor ?: if (selected) accent else PhoneTextPrimary
        )
        if (selected) Box(Modifier.size(9.dp).background(accent, CircleShape))
    }
}

// ─── Hero: постер, название, оценка, студия, мета, жанры, описание, кнопка и три чипа ─────────
// Один в один по составу с ТВ-карточкой: зелёная кнопка с динамическим текстом + чипы «тип перевода / статус / оценка».

@Composable
private fun CardHero(
    s: DetailState.Success,
    watch: CardWatchButton,
    translationType: TranslationType?,
    /** FREE: имя выбранного источника; null — чип не показываем (источник один или режим Anime365). */
    sourceLabel: String?,
    onBack: () -> Unit,
    onWatchClick: () -> Unit,
    onWatchLongClick: () -> Unit,
    onTypeClick: () -> Unit,
    onSourceClick: () -> Unit,
    onStatusClick: () -> Unit,
    onScoreClick: () -> Unit,
    onStudioClick: (Int) -> Unit
) {
    val anime = s.anime
    val userRate = anime.userRate
    val studio = anime.studios.firstOrNull()
    val score = anime.scoreValue ?: 0.0
    var descExpanded by remember { mutableStateOf(false) }
    val desc = anime.description?.removeBbCodePhone().orEmpty().trim()

    Column {
        IconButton(onClick = onBack, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp).size(48.dp)) {
            Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = PhoneTextPrimary)
        }

        Row(modifier = Modifier.padding(horizontal = PhoneDim.ScreenPad), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(modifier = Modifier.width(116.dp).height(168.dp).clip(RoundedCornerShape(PhoneDim.RadiusCard)).background(PhoneSurface2)) {
                PhonePosterImage(url = anime.image.originalUrl, contentDescription = anime.displayName, fallbackLabel = anime.displayName, contentScale = ContentScale.Crop)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    anime.displayName, fontSize = 18.sp, fontWeight = FontWeight.Black, color = PhoneTextPrimary,
                    lineHeight = 23.sp, maxLines = 3, overflow = TextOverflow.Ellipsis
                )
                if (anime.name.isNotBlank() && anime.name != anime.russian) {
                    Text(
                        anime.name, fontSize = 12.sp, color = PhoneTextHint, modifier = Modifier.padding(top = 2.dp),
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                if (score > 0.0) {
                    Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 10.dp)) {
                        Text(
                            text = String.format(java.util.Locale.ROOT, "%.2f", score), color = PhoneAmber,
                            fontSize = 24.sp, fontWeight = FontWeight.Black, lineHeight = 24.sp
                        )
                        Text(text = " / 10", color = PhoneTextHint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(text = scoreWordPhone(score), color = PhoneTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                if (studio != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PhoneSurface2)
                            .clickable { onStudioClick(studio.id) }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Box(Modifier.size(26.dp).clip(RoundedCornerShape(7.dp)).background(PhoneTextPrimary), contentAlignment = Alignment.Center) {
                            Text(studio.name.take(1).uppercase(), color = PhoneSurface, fontWeight = FontWeight.Black, fontSize = 12.sp)
                        }
                        Column {
                            Text(studio.name, color = PhoneTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Все тайтлы →", color = PhoneGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Статус тайтла + год + число серий
        FlowRow(
            modifier = Modifier.padding(horizontal = PhoneDim.ScreenPad).padding(top = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            maxItemsInEachRow = 4
        ) {
            val statusLabel = when (anime.status) { "ongoing" -> "Онгоинг"; "released" -> "Завершено"; "anons" -> "Анонс"; else -> null }
            if (statusLabel != null) {
                val ongoing = anime.status == "ongoing"
                Text(
                    statusLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    color = if (ongoing) PhoneGreen else PhoneTextSecondary,
                    modifier = Modifier
                        .background(if (ongoing) PhoneGreenBg else PhoneSurface2, RoundedCornerShape(PhoneDim.RadiusBadge))
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
            val metaParts = buildList {
                anime.airedOn?.take(4)?.let { add(it) }
                if (anime.episodes > 0) add("${anime.episodesAired}/${anime.episodes} эп.") else add("— эп.")
            }
            Text(
                metaParts.joinToString("  ·  "), color = PhoneTextHint, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(vertical = 5.dp)
            )
        }

        if (anime.genres.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(horizontal = PhoneDim.ScreenPad).padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                anime.genres.take(5).forEach { genre ->
                    Text(
                        genre.russian.ifBlank { genre.name }, fontSize = 12.sp, color = PhoneTextSecondary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.background(PhoneSurface3, RoundedCornerShape(PhoneDim.RadiusBadge)).padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
        }

        if (desc.isNotBlank()) {
            Column(modifier = Modifier.padding(horizontal = PhoneDim.ScreenPad).padding(top = 12.dp)) {
                Text(
                    desc, fontSize = 14.sp, color = PhoneTextSecondary, lineHeight = 21.sp,
                    maxLines = if (descExpanded) Int.MAX_VALUE else 4, overflow = TextOverflow.Ellipsis
                )
                if (desc.length > 220) {
                    Text(
                        if (descExpanded) "Свернуть" else "Читать далее",
                        fontSize = 13.sp, color = PhoneGreen, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.heightIn(min = 40.dp).clickable { descExpanded = !descExpanded }.padding(top = 10.dp)
                    )
                }
            }
        }

        // ── Главная кнопка: меняется только текст (логика cardWatchButton — общая с ТВ) ──
        val btnBg: Color
        val btnFg: Color
        when (watch.action) {
            CardWatchAction.WAIT -> { btnBg = AppPalette.warmSoft; btnFg = AppPalette.warmInk }
            CardWatchAction.NONE -> { btnBg = PhoneSurface2; btnFg = PhoneTextHint }
            else                 -> { btnBg = PhoneGreen; btnFg = Color.White }
        }
        Row(
            modifier = Modifier
                .padding(horizontal = PhoneDim.ScreenPad)
                .padding(top = 16.dp)
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(btnBg)
                // Долгое нажатие — запасной путь: старое окно серий с ручным выбором команды (как на ТВ).
                .combinedClickable(onClick = onWatchClick, onLongClick = onWatchLongClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (watch.action != CardWatchAction.WAIT && watch.action != CardWatchAction.NONE) {
                Icon(Icons.Rounded.PlayArrow, null, tint = btnFg, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                watch.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = btnFg,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }

        // ── Три чипа: тип перевода / статус в списке / оценка ──
        Row(
            modifier = Modifier.padding(horizontal = PhoneDim.ScreenPad).padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (translationType != null) {
                HeroChip(text = "${typeShortPhone(translationType)} ▾", color = PhoneGreen, bg = PhoneSurface2, modifier = Modifier.weight(1f), onClick = onTypeClick)
            }
            if (sourceLabel != null) {
                HeroChip(text = sourceLabel, color = PhoneGreen, bg = PhoneSurface2, modifier = Modifier.weight(1f), onClick = onSourceClick)
            }
            val statusText: String
            val statusColor: Color
            val status = userRate?.status?.let { ShikimoriRateStatus.fromApiValue(it) }
            if (status != null) {
                val (label, c) = statusStylePhone(status)
                statusText = "● $label ▾"; statusColor = c
            } else {
                statusText = "+ В список"; statusColor = PhoneGreen
            }
            HeroChip(text = statusText, color = statusColor, bg = PhoneSurface2, modifier = Modifier.weight(1f), onClick = onStatusClick)
            val userScore = userRate?.score ?: 0
            HeroChip(
                text = if (userScore > 0) "★ $userScore/10" else "★ —",
                color = AppPalette.warmInk, bg = AppPalette.warmSoft,
                modifier = Modifier.widthIn(min = 84.dp), onClick = onScoreClick
            )
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun HeroChip(text: String, color: Color, bg: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = color, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ─── Модалка персонажа ─────────────────────────────────────────────────────────

@Composable
private fun CharacterDialogPhone(
    character: com.techlads.composetv.data.model.ShikimoriPerson,
    roleLabel: String,
    detail: ShikimoriCharacterDetail?,
    onAnimeClick: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PhoneSurface,
                modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp)
            ) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(22.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.size(76.dp).clip(RoundedCornerShape(16.dp)).background(PhoneSurface2)) {
                            AsyncImage(model = character.image.originalUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                        Column {
                            Text(character.displayName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PhoneTextPrimary)
                            if (roleLabel.isNotBlank()) {
                                Text(roleLabel.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PhoneTextHint, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    when {
                        detail == null -> Text("Загрузка…", color = PhoneTextHint, fontSize = 13.sp)
                        else -> {
                            val d = detail.description?.removeBbCodePhone().orEmpty()
                            if (d.isNotBlank()) {
                                Text(d, color = PhoneTextSecondary, fontSize = 12.5.sp, lineHeight = 20.sp)
                                Spacer(Modifier.height(18.dp))
                            }
                            if (detail.animes.isNotEmpty()) {
                                Text("ПОЯВЛЯЕТСЯ В АНИМЕ", color = PhoneTextHint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(detail.animes, key = { it.id }) { appearance: ShikimoriCharacterAnimeAppearance ->
                                        AnimeRefCardPhone(
                                            title = appearance.displayName,
                                            imageUrl = appearance.image.previewUrl,
                                            badge = appearance.roles.firstOrNull(),
                                            width = 84.dp,
                                            onClick = { onAnimeClick(appearance.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = PhoneSurface2, contentColor = PhoneTextSecondary)
                    ) { Text("Закрыть") }
                }
            }
        }
    }
}

// ─── Авторы ─────────────────────────────────────────────────────────────────────

@Composable
private fun AuthorsRow(authors: List<ShikimoriCharacterRole>, onPersonClick: (Int) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = PhoneDim.ScreenPad, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items(authors, key = { it.person!!.id }) { role ->
            val person = role.person!!
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(72.dp).clip(RoundedCornerShape(8.dp)).clickable { onPersonClick(person.id) }
            ) {
                AvatarPhone(person.image.previewUrl, person.displayName, Modifier.size(52.dp).clip(CircleShape))
                Spacer(Modifier.height(6.dp))
                Text(person.displayName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = PhoneTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Text(role.primaryRole, fontSize = 11.sp, color = PhoneTextHint, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Фото человека; если фото нет или оно не загрузилось — фон с первой буквой имени (как AvatarImage на ТВ), а не пустой круг. */
@Composable
private fun AvatarPhone(url: String, name: String, modifier: Modifier = Modifier, letterSize: androidx.compose.ui.unit.TextUnit = 20.sp) {
    var failed by remember(url) { mutableStateOf(false) }
    val usable = url.isUsablePosterUrlPhone() && !failed
    Box(modifier.background(PhoneSurface2), contentAlignment = Alignment.Center) {
        if (usable) {
            AsyncImage(
                model = url, contentDescription = name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                onState = { if (it is AsyncImagePainter.State.Error) failed = true }
            )
        } else {
            Text(name.trim().take(1).uppercase(), color = PhoneTextHint, fontSize = letterSize, fontWeight = FontWeight.Black)
        }
    }
}

private val RU_MONTHS_GEN_PHONE = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря"
)

private fun formatBirthPhone(d: com.techlads.composetv.data.model.ShikimoriDateParts?): String? {
    d ?: return null
    val day = d.day?.takeIf { it in 1..31 }
    val month = d.month?.takeIf { it in 1..12 }
    val year = d.year?.takeIf { it > 0 }
    return when {
        day != null && month != null && year != null -> "$day ${RU_MONTHS_GEN_PHONE[month - 1]} $year"
        day != null && month != null -> "$day ${RU_MONTHS_GEN_PHONE[month - 1]}"
        year != null -> "$year г."
        else -> null
    }
}

private fun worksLabelPhone(n: Int): String {
    val m10 = n % 10; val m100 = n % 100
    val w = when { m100 in 11..14 -> "работ"; m10 == 1 -> "работа"; m10 in 2..4 -> "работы"; else -> "работ" }
    return "$n $w"
}

/** Строка информации: зелёная точка + текст. */
@Composable
private fun InfoBulletPhone(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(6.dp).background(PhoneGreen, CircleShape))
        Text(text, color = PhoneTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Окно создателя — то же содержимое, что PersonDetailDialog на ТВ: фото, имя, должность, дата рождения,
 *  «чем занимался» (топ-3 роли с числом работ) и работы с ролями. */
@Composable
private fun PersonDialogPhone(
    person: com.techlads.composetv.data.model.ShikimoriPerson,
    roleLabel: String,
    detail: ShikimoriPersonDetail?,
    onAnimeClick: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    // Одно аниме может встречаться с несколькими ролями — склеиваем (это же защищает ключи ряда от дублей).
    val works = remember(detail) {
        detail?.works.orEmpty().filter { it.anime != null }
            .groupBy { it.anime!!.id }
            .map { (_, list) -> list.first().anime!! to list.map { it.role.trim() }.filter { it.isNotBlank() }.distinct().joinToString(", ") }
    }
    val topRoles = remember(detail) {
        detail?.works.orEmpty()
            .flatMap { it.role.split(",").map { r -> r.trim() }.filter { r -> r.isNotBlank() } }
            .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(3)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = PhoneSurface,
                modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp)
            ) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(22.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        AvatarPhone(
                            url = (detail?.image ?: person.image).let { it.originalUrl.ifBlank { person.image.previewUrl } },
                            name = person.displayName,
                            modifier = Modifier.width(84.dp).aspectRatio(3f / 4f).clip(RoundedCornerShape(16.dp)),
                            letterSize = 32.sp
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(person.displayName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PhoneTextPrimary)
                            detail?.japanese?.takeIf { it.isNotBlank() }?.let {
                                Text(it, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = PhoneTextHint)
                            }
                            Spacer(Modifier.height(2.dp))
                            val job = detail?.jobTitle?.ifBlank { roleLabel } ?: roleLabel
                            if (job.isNotBlank()) InfoBulletPhone(job)
                            formatBirthPhone(detail?.birthOn)?.let { InfoBulletPhone("Родился: $it") }
                            topRoles.forEach { (role, n) -> InfoBulletPhone("$role — ${worksLabelPhone(n)}") }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    when {
                        detail == null -> Text("Загрузка…", color = PhoneTextHint, fontSize = 13.sp)
                        works.isEmpty() -> Text("Нет данных о работах", color = PhoneTextHint, fontSize = 13.sp)
                        else -> {
                            Text("РАБОТЫ", color = PhoneTextHint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(works, key = { it.first.id }) { (anime, role) ->
                                    PersonWorkCardPhone(
                                        title = anime.displayName,
                                        imageUrl = anime.image.previewUrl,
                                        role = role,
                                        onClick = { onAnimeClick(anime.id) }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = PhoneSurface2, contentColor = PhoneTextSecondary)
                    ) { Text("Закрыть") }
                }
            }
        }
    }
}

/** Работа создателя: постер, название и его роль («Аранжировка гл. муз. темы») — роль целиком под названием. */
@Composable
private fun PersonWorkCardPhone(title: String, imageUrl: String, role: String, onClick: () -> Unit) {
    Column(modifier = Modifier.width(96.dp).adClickable(shape = RoundedCornerShape(8.dp), onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp)).background(PhoneSurface2)) {
            PhonePosterImage(url = imageUrl, contentDescription = title, fallbackLabel = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(4.dp))
        Text(title, fontSize = 11.5.sp, color = PhoneTextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 14.sp, modifier = Modifier.padding(horizontal = 2.dp))
        if (role.isNotBlank()) {
            Text(role, fontSize = 10.5.sp, color = PhoneGreen, fontWeight = FontWeight.Medium, maxLines = 3, overflow = TextOverflow.Ellipsis, lineHeight = 13.sp, modifier = Modifier.padding(horizontal = 2.dp))
        }
    }
}

// ─── Скриншоты ───────────────────────────────────────────────────────────────

@Composable
private fun ScreenshotsRow(screenshots: List<ShikimoriScreenshot>) {
    var galleryIndex by remember { mutableStateOf<Int?>(null) }
    LazyRow(contentPadding = PaddingValues(horizontal = PhoneDim.ScreenPad, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(screenshots) { index, shot ->
            Box(
                modifier = Modifier.width(220.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(PhoneDim.RadiusCard))
                    .background(PhoneSurface2).clickable { galleryIndex = index }
            ) {
                AsyncImage(model = shot.previewUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
    }
    galleryIndex?.let { idx ->
        ScreenshotGalleryDialogPhone(screenshots, idx) { galleryIndex = null }
    }
}

@Composable
private fun ScreenshotGalleryDialogPhone(screenshots: List<ShikimoriScreenshot>, initialIndex: Int, onDismiss: () -> Unit) {
    var index by remember { mutableStateOf(initialIndex) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black).clickable(onClick = onDismiss)) {
            AsyncImage(model = screenshots[index].originalUrl, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            Text(
                "${index + 1} / ${screenshots.size}", color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp)
            )
            Row(modifier = Modifier.align(Alignment.CenterStart).padding(8.dp)) {
                if (index > 0) TextButton(onClick = { index-- }) { Text("◀", color = Color.White) }
            }
            Row(modifier = Modifier.align(Alignment.CenterEnd).padding(8.dp)) {
                if (index < screenshots.size - 1) TextButton(onClick = { index++ }) { Text("▶", color = Color.White) }
            }
        }
    }
}

// ─── Персонажи ───────────────────────────────────────────────────────────────

@Composable
private fun CharactersRow(
    roles: List<ShikimoriCharacterRole>,
    characterDetailById: Map<Int, ShikimoriCharacterDetail?>,
    onCharacterVisible: (Int) -> Unit,
    onCharacterClick: (Int) -> Unit
) {
    LazyRow(contentPadding = PaddingValues(horizontal = PhoneDim.ScreenPad, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items(roles, key = { it.character!!.id }) { role ->
            val character = role.character!!
            LaunchedEffect(character.id) { onCharacterVisible(character.id) }
            val detail = characterDetailById[character.id]
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(84.dp).clickable { onCharacterClick(character.id) }
            ) {
                Box(Modifier.size(72.dp).clip(CircleShape).background(PhoneSurface2)) {
                    AsyncImage(model = character.image.originalUrl, contentDescription = character.displayName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                Spacer(Modifier.height(6.dp))
                Text(character.displayName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = PhoneTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(detail?.japaneseSeyu?.displayName ?: "…", fontSize = 11.sp, color = PhoneTextHint, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// ─── Связанные / похожие ──────────────────────────────────────────────────────

@Composable
private fun RelatedRow(related: List<ShikimoriRelated>, onClick: (Int) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = PhoneDim.ScreenPad, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(related.filter { it.anime != null }, key = { it.anime!!.id }) { item ->
            val ref = item.anime!!
            AnimeRefCardPhone(title = ref.displayName, imageUrl = ref.image.previewUrl, badge = item.displayRelation, onClick = { onClick(ref.id) })
        }
    }
}

@Composable
private fun SimilarRow(similar: List<ShikimoriAnime>, onClick: (Int) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = PhoneDim.ScreenPad, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(similar, key = { it.id }) { anime ->
            AnimeRefCardPhone(
                title = anime.displayName, imageUrl = anime.image.previewUrl,
                badge = anime.scoreValue?.takeIf { it > 0 }?.let { "★ $it" }, onClick = { onClick(anime.id) }
            )
        }
    }
}

// Ширина подобрана так, чтобы на телефонном экране помещалось примерно 3 карточки за раз
// (было 90dp — слишком мелко, название не читалось), см. допрос 29 авг.
@Composable
private fun AnimeRefCardPhone(title: String, imageUrl: String, badge: String?, width: androidx.compose.ui.unit.Dp = 112.dp, onClick: () -> Unit) {
    Column(modifier = Modifier.width(width).adClickable(shape = RoundedCornerShape(8.dp), onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp)).background(PhoneSurface2)) {
            PhonePosterImage(url = imageUrl, contentDescription = title, fallbackLabel = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (badge != null) {
                Text(
                    badge, fontSize = 11.sp, color = Color.White,
                    modifier = Modifier.align(Alignment.TopStart).padding(4.dp).background(Color(0xCC000000), RoundedCornerShape(3.dp)).padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            title, fontSize = 11.5.sp, color = PhoneTextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis,
            lineHeight = 14.sp, modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)
        )
    }
}

// ─── Shared private composables ──────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SectionLbl(title: String) {
    Row(
        modifier = Modifier.padding(start = PhoneDim.ScreenPad, end = PhoneDim.ScreenPad, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(3.dp).height(16.dp).background(PhoneGreen, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(8.dp))
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PhoneTextPrimary)
    }
}
