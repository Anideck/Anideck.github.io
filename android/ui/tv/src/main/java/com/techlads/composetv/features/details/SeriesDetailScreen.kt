@file:OptIn(ExperimentalTvMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.techlads.composetv.features.details

import com.techlads.composetv.ui.common.design.ADDownloadState
import com.techlads.composetv.features.episodes.QuickDownload
import com.techlads.composetv.features.episodes.DownloadWindowViewModel
import androidx.compose.runtime.rememberCoroutineScope
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import com.techlads.composetv.widgets.TvButton
import com.techlads.composetv.ui.common.design.adFocusFill
import com.techlads.composetv.ui.common.design.ADColors
import com.techlads.composetv.widgets.ADTileSurface
import com.techlads.composetv.widgets.ADFillSurface
import com.techlads.composetv.widgets.ADDialog
import com.techlads.composetv.widgets.ADDialogButton
import com.techlads.composetv.widgets.ADDialogCard
import com.techlads.composetv.widgets.ADDialogRow
import com.techlads.composetv.widgets.ADOpener
import com.techlads.composetv.features.player.TranslationChoice
import com.techlads.composetv.utils.WatchHistoryStore
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import com.techlads.composetv.widgets.adInitialFocus
import com.techlads.composetv.widgets.LocalADWindow
import com.techlads.composetv.ui.common.design.AD
import com.techlads.composetv.widgets.adOpener
import com.techlads.composetv.widgets.rememberADOpener
import com.techlads.composetv.widgets.ADPosterSurface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.StarBorder
import com.techlads.composetv.ui.common.AppPalette
import androidx.compose.foundation.layout.*
import androidx.tv.foundation.lazy.list.TvLazyRow
import androidx.tv.foundation.lazy.list.items as tvItems
import androidx.tv.foundation.lazy.list.itemsIndexed as tvItemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.foundation.lazy.list.TvLazyListState
import androidx.tv.foundation.lazy.list.rememberTvLazyListState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import com.techlads.composetv.data.model.EpisodeWithTranslations
import com.techlads.composetv.sources.model.SourceId
import com.techlads.composetv.features.player.VideoPlayback
import androidx.activity.ComponentActivity
import com.techlads.composetv.features.downloads.ConfirmDeleteDialog
import com.techlads.composetv.features.downloads.TvDownloadDialog
import com.techlads.composetv.features.downloads.TvDownloadHost
import com.techlads.composetv.features.downloads.rememberTvDownloadStates
import com.techlads.composetv.features.favorites.DownloadsViewModel
import com.techlads.composetv.features.player.DownloadedPlayback
import com.techlads.composetv.utils.AppPreferences
import com.techlads.composetv.utils.PendingResume
import com.techlads.composetv.utils.VideoMode
import com.techlads.composetv.features.episodes.EpisodesViewModel
import com.techlads.composetv.features.episodes.FreePlaybackViewModel
import androidx.tv.material3.*
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.focusGroup
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.style.TextOverflow
import com.techlads.composetv.data.model.ShikimoriAnime
import com.techlads.composetv.data.model.ShikimoriStudio
import com.techlads.composetv.data.model.TranslationType
import com.techlads.composetv.data.model.ShikimoriCharacterRole
import com.techlads.composetv.data.model.ShikimoriCharacterDetail
import com.techlads.composetv.data.model.ShikimoriPersonDetail
import com.techlads.composetv.data.model.ShikimoriRateStatus
import com.techlads.composetv.data.model.ShikimoriRelated
import com.techlads.composetv.data.model.ShikimoriScreenshot
import com.techlads.composetv.theme.*

fun String.removeBbCode(): String = replace(Regex("\\[.*?]"), "")

/** Описание Shikimori: основной текст без BB-кодов и отдельно спойлеры ([spoiler=…]…[/spoiler]) — на странице их нет. */
class ParsedText(val text: String, val spoilers: List<String>)

private val SPOILER_RE = Regex("""\[spoiler(?:=[^\]]*)?](.*?)\[/spoiler]""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

fun parseDescription(raw: String?): ParsedText {
    if (raw.isNullOrBlank()) return ParsedText("", emptyList())
    val spoilers = SPOILER_RE.findAll(raw).map { it.groupValues[1].removeBbCode().trim() }.filter { it.isNotBlank() }.toList()
    return ParsedText(SPOILER_RE.replace(raw, "").removeBbCode().trim(), spoilers)
}

@Composable
fun SeriesDetailScreen(
    seriesId: Int,
    onBackPressed: () -> Unit,
    /** Старое окно «Серии» — пока единственный способ выбрать озвучку до плеера (долгое нажатие на кнопку). */
    onWatchClick: (seriesId: Int, seriesTitle: String, totalEpisodes: Int, episodesWatched: Int) -> Unit,
    onVideoReady: (url: String) -> Unit = {},
    onRelatedClick: (Int) -> Unit = {},
    onStudioClick: (Int) -> Unit = {},
    viewModel: SeriesDetailViewModel = hiltViewModel(),
    episodesViewModel: EpisodesViewModel = hiltViewModel(),
    freeViewModel: FreeSourcesViewModel = hiltViewModel(),
    freePlaybackViewModel: FreePlaybackViewModel = hiltViewModel()
) {
    // Переход на страницу тайтла и обратно: 200 мс, проявление и сдвиг содержимого на 16 dp (вперёд справа налево,
    // назад слева направо). Фон (AppBg) не анимируется, анимируется только слой содержимого.
    val screenIn = remember { androidx.compose.animation.core.Animatable(0f) }
    val screenScope = rememberCoroutineScope()
    var leaving by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        screenIn.animateTo(1f, androidx.compose.animation.core.tween(com.techlads.composetv.ui.common.design.AD.MOTION_SCREEN_MS, easing = androidx.compose.animation.core.LinearOutSlowInEasing))
    }
    val leave: () -> Unit = {
        if (!leaving) {
            leaving = true
            screenScope.launch {
                screenIn.animateTo(0f, androidx.compose.animation.core.tween(com.techlads.composetv.ui.common.design.AD.MOTION_SCREEN_MS, easing = androidx.compose.animation.core.LinearOutSlowInEasing))
                onBackPressed()
            }
        }
    }
    BackHandler(onBack = leave)
    // TV: грузим лёгкую карточку; роли/кадры/связанные/похожие — лениво, при уходе вниз в «Детали».
    LaunchedEffect(seriesId) { viewModel.load(seriesId, lazyDetails = true) }
    val rawState by viewModel.state.collectAsState()
    val epState by episodesViewModel.state.collectAsState()
    // Карты деталей НЕ разворачиваем через `by`: чтение .value на уровне экрана перерисовывало бы весь экран при каждом
    // фокусе на персонаже (подгрузка сейю). State передаём вниз и читаем .value только внутри нужной карточки/диалога.
    val characterDetailById = viewModel.characterDetailById.collectAsState()
    val personDetailById = viewModel.personDetailById.collectAsState()
    val context = LocalContext.current

    // Режим видео: FREE — серии берутся из бесплатных источников (AniLiberty/AnimeVost), а не из Anime365.
    // Чтобы кнопка «Смотреть», ворота и лента работали без переписывания, в FREE подменяем в состоянии
    // поля Anime365 их аналогами из источников («есть откуда смотреть» / «поиск закончен» / «последняя серия»).
    val freeMode = remember { AppPreferences(context).videoMode == VideoMode.FREE }
    val freeState by freeViewModel.state.collectAsState()
    val state: DetailState = run {
        val raw = rawState
        if (freeMode && raw is DetailState.Success && !raw.fromSnapshot) {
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

    // Клик по кнопке до окончания загрузки: не блокируем её заранее, а показываем оверлей
    // «Ищем серию…» и продолжаем сами, как только данные готовы. Назад отменяет ожидание.
    var pendingWatch by remember { mutableStateOf(false) }
    BackHandler(enabled = pendingWatch) { pendingWatch = false }

    // Два «окна» одного экрана: карточка (Hero + серии) и детали (авторы, персонажи, кадры, связанные, похожие).
    // Вниз с серий → детали, вверх с верхней секции деталей или Назад → снова карточка.
    var showDetails by rememberSaveable { mutableStateOf(false) }
    // Меню серии (долгое OK на плитке): «Отметить просмотренной», «Отметить все до этой», «Скачать».
    var menuEpisode by remember { mutableStateOf<EpisodeWithTranslations?>(null) }
    val menuOpener = rememberADOpener()
    // Скачанные серии тайтла: значки на плитках, офлайн-карточка и удаление. ViewModel общий с «Мои списки» (область Activity).
    val dlViewModel: DownloadsViewModel = hiltViewModel(LocalContext.current as ComponentActivity)
    val downloadStates = rememberTvDownloadStates(seriesId)
    val dlWindowVm: DownloadWindowViewModel = hiltViewModel()
    val dlScope = rememberCoroutineScope()
    val doneEpisodes by remember(seriesId) { dlViewModel.doneEpisodesOf(seriesId) }.collectAsState(emptyList())
    val watchedOverride by remember(seriesId) { dlViewModel.watchedOverride(seriesId) }.collectAsState(0)
    var downloadFor by remember { mutableStateOf<List<EpisodeWithTranslations>?>(null) }
    var deleteDownloadedFor by remember { mutableStateOf<Int?>(null) }
    // true после возврата из деталей: фокус кладём на плитку серии, а не на «Смотреть».
    var cameFromDetails by remember { mutableStateOf(false) }
    val closeDetails = { showDetails = false; cameFromDetails = true }
    // Регистрируется позже общего BackHandler → имеет приоритет: Назад в деталях сначала возвращает в карточку.
    BackHandler(enabled = showDetails) { closeDetails() }
    val isSuccess = state is DetailState.Success
    LaunchedEffect(showDetails, isSuccess) { if (showDetails && isSuccess) viewModel.loadDetails() }

    // Ошибка запуска серии (нет перевода, сеть) — тостом, а не молча.
    LaunchedEffect(epState.playError) {
        epState.playError?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            episodesViewModel.clearPlayError()
        }
    }

    Box(Modifier.fillMaxSize().background(AppBg)) {
      val shiftPx = with(androidx.compose.ui.platform.LocalDensity.current) { com.techlads.composetv.ui.common.design.AD.MOTION_SCREEN_SHIFT_DP.dp.toPx() }
      Box(
        Modifier.fillMaxSize().graphicsLayer {
            alpha = screenIn.value
            translationX = (1f - screenIn.value) * shiftPx
        }
      ) {
        when (val s = state) {
            is DetailState.Loading -> CircularProgressIndicator(color = GreenPrimary, modifier = Modifier.align(Alignment.Center))
            is DetailState.Error   -> ErrorView(s.message, leave)
            is DetailState.Success -> {
                val animeTitle = s.anime.displayName
                if (freeMode && !s.fromSnapshot) LaunchedEffect(s.anime.id) { freeViewModel.load(s.anime) }
                // Список серий (с кэшем и фоновым обновлением) грузим сразу, как только известен id на Anime365.
                LaunchedEffect(s.anime365SeriesId) {
                    s.anime365SeriesId?.let {
                        episodesViewModel.load(it, animeTitle, s.anime.episodes, s.anime.userRate?.episodes ?: 0)
                    }
                }

                // Детали подгружаем в фоне, когда карточка уже показана и серии готовы: «вниз» открывает их мгновенно,
                // а сама карточка при этом не грузит ни одного лишнего запроса.
                LaunchedEffect(s.anime.id, episodesLoading) {
                    if (s.anime365SeriesId == null || !episodesLoading) {
                        delay(1200)
                        viewModel.loadDetails()
                    }
                }

                // Свежий номер последней серии (кнопка/уведомление) обогнал список из кэша — подтягиваем список с сети.
                LaunchedEffect(s.latestEpisode, episodesLoading, epState.episodes.size) {
                    val known = s.latestEpisode
                    if (!freeMode && known != null && !episodesLoading) episodesViewModel.refreshIfBehind(known)
                }

                val effectiveWatched = maxOf(s.anime.userRate?.episodes ?: 0, epState.lastWatchedEpisode.coerceAtLeast(0),
        // Локальный просмотр что-то значит только для тайтла, которого нет на Shikimori; иначе прогресс — только оттуда.
        if ((s.anime.userRate?.id ?: 0) <= 0) watchedOverride else 0)
                val episodesReady = !episodesLoading && episodes.isNotEmpty()
                val latest = (if (episodesReady) episodes.maxOf { it.number } else null) ?: s.latestEpisode
                val nextAtText = remember(s.nextEpisodeAt) { formatNextEpisode(s.nextEpisodeAt) }

                // Пул серий выбранного типа перевода: из него строятся лента, кнопка и запуск (как на ПК).
                val pool = if (freeMode) episodes else remember(epState.episodes, epState.selectedType, epState.translationsComplete) {
                    poolFor(epState.episodes, epState.selectedType, epState.translationsComplete)
                }
                // Позиция из локальной истории: на тайтл хранится одна запись — последняя открытая серия.
                val saved = remember(s.anime.id, epState.lastWatchedEpisode) {
                    WatchHistoryStore.get(context).list().firstOrNull { it.animeId == s.anime.id }
                        ?.let { SavedPosition(it.episode, it.positionMs, it.durationMs, it.completed) }
                }
                // Офлайн-карточка (снимок без сети): серии и кнопка строятся из скачанного, сеть не нужна.
                val offline = s.fromSnapshot
                val offlineEpisodes = remember(doneEpisodes) { offlineEpisodeStubs(doneEpisodes.map { it.episode }) }
                val hero: HeroWatch = if (offline) {
                    offlineHeroWatch(s, offlineEpisodes.map { it.number }, effectiveWatched, saved)
                } else if (freeMode) {
                    s.freeHeroWatch(episodes.map { it.number }, effectiveWatched, latest, nextAtText, saved)
                } else {
                    heroWatch(
                        HeroInput(
                            resolved = s.anime365Resolved, hasSeries = s.anime365SeriesId != null,
                            episodesReady = !episodesLoading, failed = epState.error != null,
                            pool = pool.map { it.number }, watched = effectiveWatched, saved = saved,
                            total = s.anime.episodes, status = s.anime.status, episodesAired = s.anime.episodesAired,
                            eta = nextEpisodeEta(s.nextEpisodeAt),
                        )
                    )
                }

                // Скачанная серия идёт первой, даже когда сеть есть: старт мгновенный, трафик не тратится. Файла нет — играем онлайн.
                fun playLocal(number: Int, startMs: Long?): Boolean {
                    val e = doneEpisodes.firstOrNull { it.episode == number } ?: return false
                    val ok = DownloadedPlayback.prepare(
                        dlViewModel.repository, e, onWatched = { dlViewModel.markWatched(e) },
                        siblings = doneEpisodes, markWatched = dlViewModel::markWatched, watchedUpTo = effectiveWatched,
                    )
                    if (!ok) return false
                    VideoPlayback.startPositionMs = startMs ?: resumeStartMs(saved, number)
                    onVideoReady("downloaded")
                    return true
                }

                // Быстрое скачивание: текущая озвучка карточки и лучшее качество, без окна. Окно открываем, когда честно по-другому нельзя.
                fun quickDownload(ep: EpisodeWithTranslations) {
                    if (freeMode) { downloadFor = listOf(ep); return }
                    dlScope.launch {
                        when (val r = dlWindowVm.quickEnqueue(
                            s.anime.id, animeTitle, s.anime.image.originalUrl, listOf(ep),
                            loadChoices = { e -> episodesViewModel.loadCardChoices(e) },
                            currentChoiceId = { episodesViewModel.currentChoiceId(it) },
                        )) {
                            is QuickDownload.Queued -> Toast.makeText(
                                context,
                                if (r.skipped > 0) "У серии ${ep.number} нет озвучки «${r.label}»" else "Серия ${ep.number} в очереди · ${r.label}",
                                Toast.LENGTH_LONG,
                            ).show()
                            is QuickDownload.NeedsDialog -> {
                                r.reason?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
                                downloadFor = listOf(ep)
                            }
                        }
                    }
                }

                fun play(ep: EpisodeWithTranslations, startMs: Long? = null) {
                    if (offline) {
                        if (!playLocal(ep.number, startMs)) Toast.makeText(context, "Файл не найден на устройстве", Toast.LENGTH_LONG).show()
                        return
                    }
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
                            startPositionMs = startMs ?: resumeStartMs(saved, ep.number),
                        )
                        return
                    }
                    episodesViewModel.smartPlay(
                        episode = ep,
                        onVideoUrl = onVideoReady,
                        onNoTranslations = {
                            Toast.makeText(context, "У этой серии нет перевода", Toast.LENGTH_SHORT).show()
                        },
                        // Серия запускается с сохранённого места, если оно больше 5 сек и до конца больше 10 (одинаково для кнопки и плитки).
                        startPositionMs = startMs ?: resumeStartMs(saved, ep.number),
                        onTranslationsFailed = {
                            Toast.makeText(context, "Не удалось получить переводы серии", Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                fun onMainClick() {
                    when (hero.action) {
                        HeroAction.DISABLED ->
                            Toast.makeText(context, hero.message ?: "Нечего смотреть", Toast.LENGTH_SHORT).show()
                        HeroAction.PENDING -> pendingWatch = true
                        HeroAction.PLAY -> {
                            if (!offline && !episodesReady) { pendingWatch = true; return }
                            // Номер серии считается в момент запуска (hero пересчитан по свежим данным), а не фиксируется на клике.
                            val ep = pool.firstOrNull { it.number == hero.targetNumber }
                                ?: episodes.firstOrNull { it.number == hero.targetNumber }
                                ?: offlineEpisodes.firstOrNull { it.number == hero.targetNumber }
                            if (ep != null) play(ep, hero.startPositionMs)
                            else Toast.makeText(context, "Серия не найдена", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                val currentMainClick by rememberUpdatedState(::onMainClick)

                // Локальная история: любой запуск серии с этой страницы (кнопка, плитка, окно «Серии») пишется на этот тайтл.
                // Моменты и прочие входы в плеер сбрасывают это в AppNavigation.
                LaunchedEffect(s.anime.id) {
                    VideoPlayback.historyAnimeId = s.anime.id
                    VideoPlayback.historyTitle = animeTitle
                    VideoPlayback.historyPosterUrl = s.anime.image.previewUrl
                }

                // Продолжение из «Истории → В приложении»: ждём серии и сами запускаем нужную с сохранённого места.
                val resumeRequest = remember(s.anime.id) { PendingResume.take(s.anime.id) }
                var resumeHandled by remember(s.anime.id) { mutableStateOf(resumeRequest == null) }
                LaunchedEffect(resumeRequest, episodesReady, episodesLoading) {
                    val r = resumeRequest ?: return@LaunchedEffect
                    if (resumeHandled) return@LaunchedEffect
                    when {
                        episodesReady -> {
                            resumeHandled = true
                            val exact = episodes.firstOrNull { it.number == r.episode }
                            // Серия досмотрена — открываем следующую; если следующей ещё нет, остаёмся на ней с начала.
                            val ep = if (r.completed) episodes.firstOrNull { it.number > r.episode } ?: exact else exact
                            if (ep == null) {
                                Toast.makeText(context, "Серия ${r.episode} не найдена", Toast.LENGTH_SHORT).show()
                            } else {
                                // Чуть раньше места остановки, чтобы вспомнить контекст. Позиция уходит аргументом в запуск серии, а не
                                // кладётся в VideoPlayback заранее: иначе при неудачном запуске она оставалась висеть и ломала следующий.
                                val resumeMs = if (r.completed || ep.number != r.episode) 0L else (r.positionMs - 3_000L).coerceAtLeast(0L)
                                play(ep, resumeMs)
                            }
                        }
                        !episodesLoading -> {
                            resumeHandled = true
                            Toast.makeText(context, "Не удалось загрузить серии", Toast.LENGTH_SHORT).show()
                        }
                    }
                }

                // Ждали данные — как только они готовы (или загрузка кончилась ошибкой), продолжаем сами.
                // Ошибка за время ожидания снимает его с тостом; нет сериала — тост «В Anime365 этого тайтла нет» (через DISABLED).
                val loadFinished = !episodesLoading
                LaunchedEffect(pendingWatch, hero.action, episodesReady, loadFinished) {
                    if (!pendingWatch) return@LaunchedEffect
                    when {
                        hero.action == HeroAction.PENDING -> {
                            if (s.anime365Resolved && s.anime365SeriesId != null && loadFinished && !episodesReady) {
                                pendingWatch = false
                                Toast.makeText(context, "Не удалось загрузить серии", Toast.LENGTH_SHORT).show()
                            }
                        }
                        hero.action == HeroAction.PLAY && !episodesReady -> {
                            if (loadFinished) {
                                pendingWatch = false
                                Toast.makeText(context, "Не удалось загрузить серии", Toast.LENGTH_SHORT).show()
                            }
                        }
                        else -> { pendingWatch = false; currentMainClick() }
                    }
                }

                val episodesFocus = remember { FocusRequester() }
                val episodesAvailable = if (offline) offlineEpisodes.isNotEmpty() else s.anime365SeriesId != null && episodes.isNotEmpty()

                // Подпись выбранного перевода (шапка «Серии» и кнопка «Озвучка · … ▾» в герое).
                val stripCaption = if (freeMode || episodesLoading || offline) null else translationCaption(
                    type = epState.selectedType, hasEpisodes = pool.isNotEmpty(),
                    teamNames = epState.selectedTeamNames, teamKey = epState.selectedTeam,
                    teamsCount = epState.availableTeamGroups.sumOf { it.members.size },
                )
                // Панель «Озвучка и субтитры» — та же, что в плеере; выбор запоминается на тайтл.
                var showDub by remember { mutableStateOf(false) }
                var dubChoices by remember { mutableStateOf<List<TranslationChoice>?>(null) }
                var dubFailed by remember { mutableStateOf(false) }
                val dubOpener = rememberADOpener()
                val dubScope = rememberCoroutineScope()
                fun openDub() {
                    val ep = epState.episodes.firstOrNull { it.number == hero.targetNumber }
                        ?: pool.firstOrNull() ?: epState.episodes.firstOrNull() ?: return
                    showDub = true; dubFailed = false; dubChoices = null
                    dubScope.launch {
                        val loaded = runCatching { episodesViewModel.loadCardChoices(ep) }.getOrNull()
                        if (loaded == null) dubFailed = true else dubChoices = loaded
                    }
                }

                // Ворота: карточка не показывается, пока не готовы серии (или заведомо нечего ждать), — вместо неё экран
                // ожидания. Из кэша серии приходят за доли секунды, холодный заход ждёт сеть. Страховка: через 10 с
                // открываем карточку в любом случае (серии дозагрузятся скелетоном).
                var gateTimedOut by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { delay(10_000); gateTimedOut = true }
                // userRateChecked — свежий прогресс просмотра из Shikimori: без него текст кнопки мог один раз перескочить
                // («Продолжить · 4» → «Продолжить · 5») уже после показа карточки.
                val gateOpen = gateTimedOut ||
                    (s.anime365Resolved && s.userRateChecked && (s.anime365SeriesId == null || !episodesLoading))

                if (!gateOpen) {
                    EpisodesGate(posterUrl = s.anime.image.originalUrl, title = animeTitle)
                } else Box(Modifier.fillMaxSize().then(if (pendingWatch) Modifier.blur(16.dp) else Modifier)) {
                    // Только слайд, без fade: fade полноэкранных слоёв = offscreen-композиция, на слабых ТВ-боксах это и был фриз.
                    // Панели непрозрачные (AppBg), чтобы уезжающая не просвечивала сквозь приезжающую.
                    AnimatedContent(
                        targetState = showDetails,
                        transitionSpec = {
                            if (targetState) {
                                slideInVertically(tween(220)) { it } togetherWith slideOutVertically(tween(220)) { -it / 4 }
                            } else {
                                slideInVertically(tween(220)) { -it } togetherWith slideOutVertically(tween(220)) { it / 4 }
                            }
                        },
                        label = "detailPane"
                    ) { details ->
                      Box(Modifier.fillMaxSize().background(AppBg)) {
                        if (details) {
                            DetailsPane(
                                state = s,
                                characterDetailById = characterDetailById,
                                personDetailById = personDetailById,
                                onRelatedClick = onRelatedClick,
                                onCharacterFocused = viewModel::loadCharacterDetail,
                                onPersonClicked = viewModel::loadPersonDetail,
                                onStudioClick = onStudioClick,
                                onClose = closeDetails,
                                onRetry = viewModel::loadDetails
                            )
                        } else {
                            CardPane(
                                state = s,
                                watch = hero,
                                watchedEpisodes = effectiveWatched,
                                onWatchClick = { onMainClick() },
                                onWatchLongClick = {
                                    // Старое окно «Серии» (типы перевода, студии) — только у Anime365.
                                    if (!freeMode) s.anime365SeriesId?.let { onWatchClick(it, animeTitle, s.anime.episodes, effectiveWatched) }
                                },
                                episodesBlock = {
                                    if (offline) {
                                        EpisodeStrip(
                                            episodes = offlineEpisodes,
                                            watched = effectiveWatched,
                                            loading = false,
                                            onPlay = { ep -> play(ep) },
                                            focusTileRequester = episodesFocus,
                                            focusNumber = hero.focusNumber,
                                            selectedType = null,
                                            totalCount = offlineEpisodes.size,
                                            studio = null,
                                            caption = "Без сети",
                                            emptyText = "Нет скачанных серий",
                                            onEpisodeMenu = { menuEpisode = it },
                                            menuEpisodeId = menuEpisode?.episodeId,
                                            menuOpener = menuOpener,
                                            downloadStates = downloadStates,
                                            countSuffix = "на устройстве",
                                        )
                                    } else if (s.anime365SeriesId != null) {
                                        EpisodeStrip(
                                            episodes = pool,
                                            watched = effectiveWatched,
                                            loading = episodesLoading,
                                            onPlay = { ep -> play(ep) },
                                            focusTileRequester = episodesFocus,
                                            focusNumber = hero.focusNumber,
                                            selectedType = if (!freeMode) epState.selectedType else null,
                                            totalCount = episodes.size,
                                            studio = s.anime.studios.firstOrNull()?.name,
                                            caption = stripCaption,
                                            emptyText = "Нет серий с этим типом перевода",
                                            onEpisodeMenu = { menuEpisode = it },
                                            menuEpisodeId = menuEpisode?.episodeId,
                                            menuOpener = menuOpener,
                                            downloadStates = downloadStates,
                                        )
                                    } else if (freeMode && freeState.resolved) {
                                        Text(
                                            "Нет в бесплатных источниках",
                                            color = AppTextHint, style = TvText.Body,
                                            modifier = Modifier.padding(horizontal = Tv.Shell.PagePad, vertical = Tv.Space.Md)
                                        )
                                    }
                                },
                                focusEpisodesOnEnter = cameFromDetails && episodesAvailable,
                                episodesFocus = episodesFocus,
                                onOpenDetails = { showDetails = true },
                                onStatusSelected = viewModel::updateStatus,
                                onDeleteFromList = viewModel::removeFromList,
                                onScoreSelected = viewModel::updateScore,
                                dubLabel = if (!freeMode && episodesAvailable) stripCaption?.let { "$it ▾" } else null,
                                dubOpen = showDub,
                                dubOpener = dubOpener,
                                onDubClick = { openDub() },
                                sources = if (freeMode) freeState.readySources else emptyList(),
                                selectedSource = freeState.selected,
                                onSourceSelected = freeViewModel::select,
                                onBack = leave
                            )
                        }
                      }
                    }
                }
                // Озвучка на карточке — светлое окно в стиле остальных меню карточки (CardDubDialog).
                // Меню озвучки в плеере (DubPicker) остаётся тёмной панелью и не затронуто.
                if (!freeMode && showDub) {
                    CardDubDialog(
                        choices = dubChoices,
                        failed = dubFailed,
                        currentId = dubChoices?.let { episodesViewModel.currentChoiceId(it) } ?: -1,
                        onSelect = { choice -> episodesViewModel.applyCardChoice(choice); showDub = false },
                        onDismiss = { showDub = false },
                        opener = dubOpener,
                    )
                }
                menuEpisode?.let { ep ->
                    // Что ещё не скачано: «эта и следующие 5» и «все непросмотренные». Готовые/в очереди не повторяем.
                    fun notYet(e: EpisodeWithTranslations) = downloadStates[e.number].let { it == null || it == ADDownloadState.NONE || it == ADDownloadState.ERROR }
                    val bulkNext = pool.filter { it.number >= ep.number && notYet(it) }.sortedBy { it.number }.take(5)
                    val bulkUnwatched = pool.filter { it.number > effectiveWatched && notYet(it) }.sortedBy { it.number }
                    EpisodeMenuDialog(
                        number = ep.number,
                        onQuickDownload = { menuEpisode = null; quickDownload(ep) },
                        bulkNextCount = bulkNext.size,
                        onBulkNext = { menuEpisode = null; downloadFor = bulkNext },
                        bulkUnwatchedCount = bulkUnwatched.size,
                        onBulkUnwatched = { menuEpisode = null; downloadFor = bulkUnwatched },
                        offline = offline,
                        downloaded = doneEpisodes.any { it.episode == ep.number },
                        onDeleteDownloaded = { deleteDownloadedFor = ep.number; menuEpisode = null },
                        onMarkOne = {
                            val n = ep.number
                            when {
                                n <= effectiveWatched -> Toast.makeText(context, "Серия $n уже отмечена", Toast.LENGTH_SHORT).show()
                                n == effectiveWatched + 1 -> {
                                    viewModel.setWatchedEpisodes(n)
                                    Toast.makeText(context, "Серия $n отмечена просмотренной", Toast.LENGTH_SHORT).show()
                                }
                                // Прогресс хранится числом (как в Shikimori): одну серию в середине отметить нельзя.
                                else -> Toast.makeText(context, "Прогресс идёт по порядку — выберите «Отметить все до этой»", Toast.LENGTH_LONG).show()
                            }
                            menuEpisode = null
                        },
                        onMarkUpTo = {
                            val n = ep.number
                            if (n > effectiveWatched) {
                                viewModel.setWatchedEpisodes(n)
                                Toast.makeText(context, "Отмечены серии до $n", Toast.LENGTH_SHORT).show()
                            } else Toast.makeText(context, "Серии до $n уже отмечены", Toast.LENGTH_SHORT).show()
                            menuEpisode = null
                        },
                        onDownload = {
                            downloadFor = listOf(ep)
                            menuEpisode = null
                        },
                        onDismiss = { menuEpisode = null },
                        opener = menuOpener,
                    )
                }
                downloadFor?.let { list ->
                    TvDownloadDialog(
                        episodes = list,
                        host = TvDownloadHost(
                            shikimoriId = s.anime.id, title = animeTitle, posterUrl = s.anime.image.originalUrl,
                            freeMode = freeMode, source = freeState.selected, series = freeState.series,
                            sourceEpisodes = freeState.sourceEpisodes,
                            loadChoices = { ep -> episodesViewModel.loadCardChoices(ep) },
                            currentChoiceId = { episodesViewModel.currentChoiceId(it) },
                        ),
                        onDismiss = { downloadFor = null },
                        opener = menuOpener,
                    )
                }
                deleteDownloadedFor?.let { n ->
                    ConfirmDeleteDialog(
                        text = "Удалить серию $n с устройства?",
                        onConfirm = {
                            doneEpisodes.filter { it.episode == n }.forEach { dlViewModel.delete(it.id) }
                            deleteDownloadedFor = null
                        },
                        onDismiss = { deleteDownloadedFor = null },
                        opener = menuOpener,
                    )
                }
                if (pendingWatch) {
                    // «Ищем серию…»: Отмена, Back (Esc) и тап по фону отменяют ожидание; фокус заперт на кнопке «Отмена».
                    val cancelFocus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { withFrameNanos { }; runCatching { cancelFocus.requestFocus() } }
                    Box(
                        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))
                            .pointerInput(Unit) { detectTapGestures { pendingWatch = false } }
                            .onPreviewKeyEvent { e ->
                                e.type == KeyEventType.KeyDown &&
                                    (e.key == Key.DirectionUp || e.key == Key.DirectionDown || e.key == Key.DirectionLeft || e.key == Key.DirectionRight)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = GreenPrimary)
                            Spacer(Modifier.height(Tv.Space.Lg))
                            Text("Ищем серию…", color = Color.White, style = TvText.Body, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(Tv.Space.Lg))
                            com.techlads.composetv.ui.common.design.ADButton(
                                text = "Отмена", onClick = { pendingWatch = false },
                                kind = com.techlads.composetv.ui.common.design.ADButtonKind.Secondary,
                                size = com.techlads.composetv.ui.common.design.ADButtonSize.Default, tvFocus = true,
                                modifier = Modifier.focusRequester(cancelFocus),
                            )
                        }
                    }
                }
            }
        }
      }
    }
}

/**
 * Окно «Карточка»: только Hero + серии. Всё тяжёлое (авторы, персонажи, кадры, связанные, похожие)
 * живёт в [DetailsPane] и не грузится и не композится, пока зритель не ушёл вниз.
 */
@Composable
private fun CardPane(
    state: DetailState.Success,
    watch: HeroWatch,
    watchedEpisodes: Int,
    onWatchClick: () -> Unit,
    onWatchLongClick: () -> Unit,
    episodesBlock: @Composable () -> Unit,
    focusEpisodesOnEnter: Boolean,
    episodesFocus: FocusRequester,
    onOpenDetails: () -> Unit,
    onStatusSelected: (ShikimoriRateStatus) -> Unit,
    onDeleteFromList: () -> Unit,
    onScoreSelected: (Int) -> Unit,
    dubLabel: String?,
    dubOpen: Boolean,
    dubOpener: ADOpener,
    onDubClick: () -> Unit,
    sources: List<SourceId> = emptyList(),
    selectedSource: SourceId? = null,
    onSourceSelected: (SourceId) -> Unit = {},
    onBack: () -> Unit = {}
) {
    val lazyListState = rememberTvLazyListState()
    val focusManager = LocalFocusManager.current

    // Вернулись из деталей: прокручиваем к сериям и ставим фокус на «следующую» плитку.
    // Плитка может появиться не сразу (LazyRow сам подкручивает диапазон) — пробуем несколько кадров.
    LaunchedEffect(focusEpisodesOnEnter) {
        if (!focusEpisodesOnEnter) return@LaunchedEffect
        lazyListState.scrollToItem(1)
        repeat(20) {
            withFrameNanos { }
            if (runCatching { episodesFocus.requestFocus() }.isSuccess) return@LaunchedEffect
        }
    }

    TvLazyColumn(
        state = lazyListState,
        // Фокус на «Смотреть» не должен подкручивать список: раньше при пивоте 30% шапка уезжала вверх и постер обрезался.
        pivotOffsets = androidx.tv.foundation.PivotOffsets(parentFraction = 0.5f),
        modifier = Modifier
            .fillMaxSize()
            // «Вниз» там, где ниже фокусироваться уже нечему (последняя строка плиток серий) — открываем детали.
            .onPreviewKeyEvent { event ->
                if (event.key == Key.DirectionDown && event.type == KeyEventType.KeyDown) {
                    if (!focusManager.moveFocus(FocusDirection.Down)) onOpenDetails()
                    true
                } else false
            },
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            HeroSection(
                state, watch, onWatchClick, onWatchLongClick, lazyListState,
                onStatusSelected, onDeleteFromList, onScoreSelected,
                watchedEpisodes = watchedEpisodes,
                autoFocusWatch = !focusEpisodesOnEnter,
                dubLabel = dubLabel,
                dubOpen = dubOpen,
                dubOpener = dubOpener,
                onDubClick = onDubClick,
                sources = sources,
                selectedSource = selectedSource,
                onSourceSelected = onSourceSelected,
                onBack = onBack
            )
        }
        item {
            Column {
                Spacer(Modifier.height(Tv.Space.Md))
                episodesBlock()
                AboutBlock(state.anime, onScoreSelected, onOpenDetails)
            }
        }
    }
}

/**
 * Окно «Детали»: данные грузит [SeriesDetailViewModel.loadDetails] при первом входе (дальше из кэша).
 * «Вверх» с верхней секции (выше фокусироваться нечему) возвращает в карточку.
 */
@Composable
private fun DetailsPane(
    state: DetailState.Success,
    characterDetailById: State<Map<Int, ShikimoriCharacterDetail?>>,
    personDetailById: State<Map<Int, ShikimoriPersonDetail?>>,
    onRelatedClick: (Int) -> Unit,
    onCharacterFocused: (Int) -> Unit,
    onPersonClicked: (Int) -> Unit,
    onStudioClick: (Int) -> Unit,
    onClose: () -> Unit,
    onRetry: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val listState = rememberTvLazyListState()
    val navScope = rememberCoroutineScope()
    val contentFocus = remember { FocusRequester() }
    val placeholderFocus = remember { FocusRequester() }
    // Явная цель входа в детали: «Назад». Раньше просили фокус у всей focusGroup, и Compose сам выбирал потомка.
    val backFocus = remember { FocusRequester() }
    // Какую карточку «Связанного»/«Похожего» открывали: после Back фокус возвращается на неё, а не в начало экрана.
    var lastOpened by rememberSaveable { mutableStateOf<String?>(null) }
    val openTitle: (String, Int) -> Unit = { tag, id -> lastOpened = tag; onRelatedClick(id) }
    val hasContent = state.roles.isNotEmpty() || state.screenshots.isNotEmpty() ||
        state.related.isNotEmpty() || state.similar.isNotEmpty() || state.anime.studios.isNotEmpty() ||
        state.franchise.size > 1
    // 0 — контент, 1 — ошибка загрузки, 2 — данных нет, 3 — грузится
    val mode = when {
        state.detailsLoaded && hasContent -> 0
        state.detailsLoaded -> 2
        state.detailsFailed -> 1
        else -> 3
    }

    // Фокус нужен всегда (иначе «Вверх» не дойдёт до обработчика): на контент либо на заглушку.
    LaunchedEffect(mode) {
        withFrameNanos { }
        withFrameNanos { }
        // Вернулись со страницы тайтла — фокус вернёт сам ряд (см. restoreTag), общий не трогаем.
        if (mode == 0 && lastOpened != null) return@LaunchedEffect
        runCatching { if (mode == 0) backFocus.requestFocus() else placeholderFocus.requestFocus() }
    }

    Box(
        Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionUp -> {
                        if (!focusManager.moveFocus(FocusDirection.Up)) onClose()
                        true
                    }
                    // Ленивая колонка не композит строки за экраном, и фокус «вниз» их не находил (так не выбиралось
                    // «Похожие»). Если ниже фокусироваться нечему — подкручиваем к следующей строке и повторяем.
                    Key.DirectionDown -> {
                        if (mode != 0) return@onPreviewKeyEvent false
                        if (!focusManager.moveFocus(FocusDirection.Down)) {
                            val info = listState.layoutInfo
                            val next = (info.visibleItemsInfo.lastOrNull()?.index ?: -1) + 1
                            if (next < info.totalItemsCount) {
                                navScope.launch {
                                    listState.animateScrollToItem(next)
                                    withFrameNanos { }
                                    withFrameNanos { }
                                    focusManager.moveFocus(FocusDirection.Down)
                                }
                            }
                        }
                        true
                    }
                    else -> false
                }
            }
    ) {
        when (mode) {
            0 -> {
              // Индексы секций (для полосы быстрых ссылок): 0 заголовок, 1 полоса, 2 «Детали», дальше секции по порядку.
              // Порядок как в ПК-клиенте: Детали → Студия и создатели → Персонажи → Порядок просмотра → Кадры → Связанное → Похожее.
              var idx = 3
              val hasChars = state.roles.any { it.character != null }
              val hasOrder = state.franchise.count { isWatchOrderKind(it.kind) } > 1
              val hasRelated = state.related.any { it.anime != null }
              val links = buildList<Pair<String, Int>> {
                  add("Студия и создатели" to idx++)
                  if (hasChars) add("Персонажи" to idx++)
                  if (hasOrder) add("Порядок просмотра" to idx++)
                  add("Кадры" to idx++)
                  if (hasRelated) add("Связанное" to idx++)
                  add("Похожее" to idx++)
              }
              // Текущая секция подсвечивается по мере прокрутки; у самого низа — последняя.
              val activeLink by remember(links) {
                  derivedStateOf {
                      val first = listState.firstVisibleItemIndex
                      if (links.isEmpty()) -1
                      else if (!listState.canScrollForward) links.lastIndex
                      else links.indexOfLast { it.second <= first }.coerceAtLeast(0)
                  }
              }
              TvLazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().focusRequester(contentFocus).focusGroup(),
                contentPadding = PaddingValues(bottom = 40.dp)
              ) {
                item { DetailsHeader(state.anime.displayName, onClose, Modifier.focusRequester(backFocus)) }
                item { DetailsNav(links.map { it.first }, activeLink) }
                item { DetailsInfo(state.anime) }
                item { AuthorsSection(state.anime.displayName, state.anime.studios, state.roles, personDetailById, onPersonClicked, onRelatedClick) }
                if (hasChars) {
                    item { CharactersSection(state.anime.displayName, state.roles, characterDetailById, onCharacterFocused, onRelatedClick) }
                }
                if (hasOrder) {
                    item { WatchOrderSection(state.franchise, state.anime.id) { id -> openTitle("order-$id", id) } }
                }
                item { ScreenshotsSection(state.screenshots) }
                if (hasRelated) {
                    item { RelatedSection(state.related, { tag, id -> openTitle(tag, id) }, lastOpened) { lastOpened = null } }
                }
                item { SimilarSection(state.similar, { tag, id -> openTitle(tag, id) }, lastOpened) { lastOpened = null } }
              }
            }
            1 -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Не удалось загрузить детали", color = AppTextSecondary, style = TvText.Body, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(Tv.Space.Lg))
                ADFillSurface(onClick = onRetry, modifier = Modifier.focusRequester(placeholderFocus), shape = RoundedCornerShape(Tv.Radius.Pill), containerColor = AppSurfaceVar) {
                    Text("Повторить", color = AppTextPrimary, fontWeight = FontWeight.Bold, style = TvText.Body,
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = Tv.Space.Md))
                }
            }
            2 -> Box(Modifier.align(Alignment.Center).focusRequester(placeholderFocus).focusable()) {
                Text("Дополнительных данных нет", color = AppTextHint, style = TvText.Body)
            }
            else -> Column(
                Modifier.align(Alignment.Center).focusRequester(placeholderFocus).focusable(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = GreenPrimary)
                Spacer(Modifier.height(Tv.Space.Lg))
                Text("Загружаем детали…", color = AppTextSecondary, style = TvText.Meta)
            }
        }
    }
}

@Composable
private fun DetailsHeader(title: String, onBack: () -> Unit, backModifier: Modifier = Modifier) {
    Column(Modifier.fillMaxWidth().padding(start = 40.dp, end = 40.dp, top = Tv.Space.Sm)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = Tv.Space.Xs)) {
            com.techlads.composetv.ui.common.design.ADButton(
                text = "Назад", onClick = onBack, modifier = backModifier,
                kind = com.techlads.composetv.ui.common.design.ADButtonKind.Ghost,
                size = com.techlads.composetv.ui.common.design.ADButtonSize.Xs, tvFocus = true,
                leading = { androidx.compose.material3.Icon(Icons.Outlined.ChevronLeft, null, tint = AppTextPrimary, modifier = Modifier.size(Tv.Space.Lg)) },
            )
            Text("· $title", color = AppTextHint, style = TvText.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(title, color = AppTextPrimary, style = TvText.HeroTitle, fontWeight = FontWeight.Bold)
    }
}

/**
 * «Разделы тайтла»: полоса быстрых ссылок без фокуса (ни стрелок «↓», ни OK) — просто подписи;
 * текущая секция подсвечивается по мере прокрутки. gap-x 16, border-b, pb 8.
 */
@Composable
private fun DetailsNav(labels: List<String>, activeIndex: Int) {
    Column(Modifier.fillMaxWidth().padding(start = 40.dp, end = 40.dp, top = Tv.Space.Xs)) {
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), modifier = Modifier.padding(bottom = Tv.Space.Xs)) {
            labels.forEachIndexed { i, label ->
                val active = i == activeIndex
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        label, style = TvText.Meta,
                        color = if (active) AppPalette.statusDone else AppTextHint,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    )
                    Box(Modifier.padding(top = Tv.Space.Xs).width(Tv.Space.Xl).height(Tv.Space.Xxs)
                        .background(if (active) AppPalette.statusDone else Color.Transparent))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(AppLine))
    }
}

/**
 * Блок «Детали» (первый): 4 колонки — Студия, Год выпуска, Формат (TV · 24 мин), Жанры. Только информация, не кликабельно.
 * Пустое значение показывается как «—», колонки не пропадают.
 */
@Composable
private fun DetailsInfo(anime: ShikimoriAnime) {
    val format = buildList {
        if (anime.kind.isNotBlank()) add(anime.kind.uppercase())
        if (anime.duration > 0) add("${anime.duration} мин")
    }.joinToString(" · ")
    val cells = listOf(
        "Студия" to anime.studios.firstOrNull()?.name.orEmpty(),
        "Год выпуска" to ((anime.airedOn ?: anime.releasedOn)?.take(4).orEmpty()),
        "Формат" to format,
        "Жанры" to anime.genres.joinToString(", ") { it.russian.ifBlank { it.name } },
    )
    Column(Modifier.fillMaxWidth().padding(start = 40.dp, end = 40.dp, top = Tv.Space.Sm)) {
        Text("Детали", color = AppTextPrimary, style = TvText.Heading, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = Tv.Space.Xs))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Tv.Space.Lg)) {
            cells.forEach { (k, v) ->
                Column(Modifier.weight(1f)) {
                    Text(k, color = AppTextHint, style = TvText.Caption, modifier = Modifier.padding(bottom = Tv.Space.Xs))
                    Text(v.ifBlank { "—" }, color = AppTextPrimary, style = TvText.Meta)
                }
            }
        }
    }
}

// ─── Герой ───────────────────────────────────────────────────────────────────

/** ★9.25 → "Великолепно" и т.п. — те же словесные пороги, что в прототипе. */
private fun originLabel(origin: String?): String? = when (origin) {
    "manga"            -> "Манга"
    "web_manga"        -> "Веб-манга"
    "four_koma_manga"  -> "4-кома манга"
    "novel"             -> "Ранобэ"
    "light_novel"      -> "Лайт-новелла"
    "web_novel"        -> "Веб-новелла"
    "visual_novel"     -> "Визуальная новелла"
    "game"             -> "Игра"
    "card_game"        -> "Карточная игра"
    "original"         -> "Оригинал"
    else               -> null
}

private fun ratingLabel(rating: String): String = when (rating) {
    "g"      -> "G"
    "pg"     -> "PG"
    "pg_13"  -> "PG-13"
    "r"      -> "R"
    "r_plus" -> "R+"
    "rx"     -> "Rx"
    else     -> ""
}

@Composable
private fun HeroSection(
    state: DetailState.Success,
    watch: HeroWatch,
    onWatchClick: () -> Unit,
    onWatchLongClick: () -> Unit,
    lazyListState: TvLazyListState? = null,
    onStatusSelected: (ShikimoriRateStatus) -> Unit,
    onDeleteFromList: () -> Unit,
    onScoreSelected: (Int) -> Unit,
    /** Сколько серий просмотрено (Shikimori + локальный просмотр): плашка «Просмотрено N из M». */
    watchedEpisodes: Int = 0,
    /** false — когда возвращаемся из «Деталей»: фокус ставит сама карточка (на плитку серии). */
    autoFocusWatch: Boolean = true,
    /** «Озвучка · Shachiburi ▾» — кнопка между «Продолжить» и «В списке»; null — не показывать (FREE, серий нет). */
    dubLabel: String? = null,
    dubOpen: Boolean = false,
    dubOpener: ADOpener? = null,
    onDubClick: () -> Unit = {},
    /** FREE: готовые источники; кнопка «Источник» показывается, только если их больше одного. */
    sources: List<SourceId> = emptyList(),
    selectedSource: SourceId? = null,
    onSourceSelected: (SourceId) -> Unit = {},
    onBack: () -> Unit = {}
) {
    val anime = state.anime
    val scope = rememberCoroutineScope()
    var showListDialog by remember { mutableStateOf(false) }
    var showSourceDialog by remember { mutableStateOf(false) }
    val listOpener = rememberADOpener()
    val sourceOpener = rememberADOpener()
    val watchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (autoFocusWatch) watchFocusRequester.requestFocus() }
    val white60 = Color.White.copy(alpha = 0.6f)
    val white80 = Color.White.copy(alpha = 0.8f)

    // .hero: тёмный фон, постер как подложка + градиенты слева и снизу (в макете: 90deg .92→.5@42%→0@85%, снизу в --bg)
    // База — цвет страницы, а не тёмный: если нижняя строка пикселей не закрыта градиентами, шва не будет.
    Box(Modifier.fillMaxWidth().background(AppBg)) {
        Box(Modifier.matchParentSize().background(Color(0xFF14170F)))
        // Подложка — previewUrl: эта же картинка уже загружена карточкой в каталоге (кэш), поэтому подложка появляется сразу,
        // а не через 3–4 с после загрузки originalUrl (оригинал тянулся целиком ради картинки с альфой 0.35 под скримом).
        AsyncImage(
            model = anime.image.previewUrl, contentDescription = null, contentScale = ContentScale.Crop,
            alpha = 0.35f, modifier = Modifier.matchParentSize()
        )
        Box(
            Modifier.matchParentSize().background(
                androidx.compose.ui.graphics.Brush.horizontalGradient(
                    0f to Color(0xEB0E160C), 0.42f to Color(0x800E160C), 0.85f to Color.Transparent
                )
            )
        )
        Box(
            Modifier.matchParentSize().background(
                androidx.compose.ui.graphics.Brush.verticalGradient(0.35f to AppBg.copy(alpha = 0f), 0.95f to AppBg)
            )
        )
        Row(
            Modifier.fillMaxWidth().padding(start = 40.dp, end = 40.dp, top = 12.dp, bottom = Tv.Space.Md),
            horizontalArrangement = Arrangement.spacedBy(Tv.Space.Xl),
            verticalAlignment = Alignment.Bottom
        ) {
            // Постер w144, 2:3, r6, кольцо и тень
            Box(
                Modifier.width(144.dp).aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(Tv.Radius.Md))
                    .background(AppSurfaceVar)
                    .border(androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)), RoundedCornerShape(Tv.Radius.Md))
            ) {
                AsyncImage(model = anime.image.originalUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }

            Column(Modifier.weight(1f)) {
                // «‹ Назад»
                com.techlads.composetv.ui.common.design.ADButton(
                    text = "Назад", onClick = onBack,
                    kind = com.techlads.composetv.ui.common.design.ADButtonKind.Ghost,
                    size = com.techlads.composetv.ui.common.design.ADButtonSize.Xs, tvFocus = true,
                    contentColor = Color.White,
                    leading = { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.ChevronLeft, null, tint = Color.White, modifier = Modifier.size(Tv.Space.Lg)) },
                )
                Spacer(Modifier.height(Tv.Space.Xs))

                // метки: [TV] 2018 · Завершено  (12 medium)
                Row(horizontalArrangement = Arrangement.spacedBy(Tv.Space.Sm), verticalAlignment = Alignment.CenterVertically) {
                    if (anime.kind.isNotBlank()) {
                        Text(
                            anime.kind.uppercase(), color = white80, style = TvText.Caption, fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .border(androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)), RoundedCornerShape(Tv.Space.Xs))
                                .padding(horizontal = 6.dp, vertical = Tv.Space.Xxs)
                        )
                    }
                    val year = (anime.airedOn ?: anime.releasedOn)?.take(4).orEmpty()
                    val statusText = when (anime.status) { "ongoing" -> "Онгоинг"; "released" -> "Завершено"; "anons" -> "Анонс"; else -> "" }
                    val parts = listOf(year, statusText).filter { it.isNotBlank() }
                    if (parts.isNotEmpty()) Text(parts.joinToString("  ·  "), color = white80, style = TvText.Caption, fontWeight = FontWeight.Medium)
                }

                // h1 36 bold белый
                Text(
                    anime.displayName, color = Color.White, style = TvText.HeroTitle, fontWeight = FontWeight.Bold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = Tv.Space.Md)
                )
                if (anime.name.isNotBlank() && anime.name != anime.displayName) {
                    Text(anime.name, color = white60, style = TvText.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Tv.Space.Sm))
                }

                // рейтинг-чип + «Просмотрено N из M» с полоской (как на ПК), ниже жанры
                Row(
                    Modifier.padding(top = Tv.Space.Lg),
                    horizontalArrangement = Arrangement.spacedBy(Tv.Space.Md), verticalAlignment = Alignment.CenterVertically
                ) {
                    val score = anime.scoreValue
                    if (score != null && score > 0) {
                        Text(
                            "★ " + String.format(java.util.Locale.ROOT, "%.2f", score),
                            color = Color.White, style = TvText.Caption, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.background(AppWarm, RoundedCornerShape(Tv.Space.Xs)).padding(horizontal = Tv.Space.Sm, vertical = Tv.Space.Xs)
                        )
                    }
                    com.techlads.composetv.ui.common.design.ADWatchedChip(
                        watched = watchedEpisodes, total = anime.episodes, textStyle = TvText.Caption, barWidth = 64.dp,
                    )
                }
                if (anime.genres.isNotEmpty()) {
                    Text(
                        anime.genres.take(5).joinToString("  ·  ") { it.russian.ifBlank { it.name } },
                        color = white80, style = TvText.Caption, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = Tv.Space.Md)
                    )
                }

                // кнопки: «Продолжить: Серия N» (Hero, ring) + статус в списке (SuccessTint)
                Row(Modifier.padding(top = Tv.Space.Lg), horizontalArrangement = Arrangement.spacedBy(Tv.Space.Sm)) {
                    com.techlads.composetv.ui.common.design.ADButton(
                        text = watch.text, onClick = onWatchClick, onLongClick = onWatchLongClick,
                        kind = if (watch.secondary) com.techlads.composetv.ui.common.design.ADButtonKind.Secondary else com.techlads.composetv.ui.common.design.ADButtonKind.Primary,
                        size = com.techlads.composetv.ui.common.design.ADButtonSize.Hero, tvFocus = true,
                        leading = { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(Tv.Space.Lg)) },
                        modifier = Modifier
                            .focusRequester(watchFocusRequester)
                            .onPreviewKeyEvent { event ->
                                if (event.key == Key.DirectionUp && event.type == KeyEventType.KeyDown &&
                                    lazyListState != null &&
                                    (lazyListState.firstVisibleItemIndex > 0 || lazyListState.firstVisibleItemScrollOffset > 0)
                                ) {
                                    scope.launch { lazyListState.animateScrollToItem(0) }
                                    true
                                } else false
                            },
                    )
                    if (dubLabel != null) {
                        com.techlads.composetv.ui.common.design.ADButton(
                            text = dubLabel, onClick = onDubClick,
                            modifier = Modifier.adOpener(dubOpener), selected = dubOpen,
                            kind = com.techlads.composetv.ui.common.design.ADButtonKind.Secondary,
                            size = com.techlads.composetv.ui.common.design.ADButtonSize.Hero, tvFocus = true,
                        )
                    }
                    val checkIcon: @Composable () -> Unit = {
                        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.Check, null, tint = AppPalette.statusDone, modifier = Modifier.size(Tv.Space.Lg))
                    }
                    val listText = anime.userRate?.let {
                        val st = ShikimoriRateStatus.fromApiValue(it.status) ?: ShikimoriRateStatus.WATCHING
                        statusStyle(st).first + " ▾"
                    } ?: "+ В список"
                    com.techlads.composetv.ui.common.design.ADButton(
                        text = listText, onClick = { showListDialog = true },
                        modifier = Modifier.adOpener(listOpener), selected = showListDialog,
                        kind = com.techlads.composetv.ui.common.design.ADButtonKind.SuccessTint,
                        size = com.techlads.composetv.ui.common.design.ADButtonSize.Hero, tvFocus = true,
                        leading = if (anime.userRate != null) checkIcon else null,
                    )
                    if (selectedSource != null) {
                        com.techlads.composetv.ui.common.design.ADButton(
                            text = selectedSource.displayName + if (sources.size > 1) " ▾" else "",
                            onClick = { if (sources.size > 1) showSourceDialog = true },
                            modifier = Modifier.adOpener(sourceOpener), selected = showSourceDialog,
                            kind = com.techlads.composetv.ui.common.design.ADButtonKind.Secondary,
                            size = com.techlads.composetv.ui.common.design.ADButtonSize.Hero, tvFocus = true,
                        )
                    }
                }
            }
        }
    }

    if (showSourceDialog && selectedSource != null) {
        SourcePickerDialog(
            current = selectedSource,
            sources = sources,
            onSelected = { showSourceDialog = false; onSourceSelected(it) },
            onDismiss = { showSourceDialog = false },
            opener = sourceOpener,
        )
    }

    if (showListDialog) {
        AnimeListStatusDialog(
            currentStatus = anime.userRate?.status?.let { ShikimoriRateStatus.fromApiValue(it) },
            showDelete = anime.userRate != null,
            onStatusSelected = { status -> showListDialog = false; onStatusSelected(status) },
            onDelete = { showListDialog = false; onDeleteFromList() },
            onDismiss = { showListDialog = false },
            opener = listOpener,
        )
    }
}

/**
 * Блок «О сериале» + «Ваша оценка» + кнопка «Детали»: граница сверху, mx40, pt32.
 * Слева описание (до 5 строк), справа текущая оценка звёздами. Каждая половина — ОДНА фокусная область целиком:
 *  • «О сериале» — OK по области открывает весь текст (со спойлерами);
 *  • «Ваша оценка» — OK по области открывает окно оценки ([ScoreDialog]).
 * Заливка фокуса общая (adFocusFill). Стрелка «вниз» с серий попадает на «О сериале», «вправо» — на «Ваша оценка».
 */
@Composable
private fun AboutBlock(
    anime: ShikimoriAnime,
    onScoreSelected: (Int) -> Unit,
    onOpenDetails: () -> Unit,
) {
    val parsed = remember(anime.description) { parseDescription(anime.description) }
    var showFullDesc by remember { mutableStateOf(false) }
    var showScore by remember { mutableStateOf(false) }
    val descOpener = rememberADOpener()
    val scoreOpener = rememberADOpener()
    val current = anime.userRate?.score ?: 0
    val areaShape = RoundedCornerShape(Tv.Radius.Xl)
    val inner = Tv.Space.Md
    // Внутренний отступ области компенсируем внешним, чтобы текст остался на прежних 40.
    Column(
        Modifier.fillMaxWidth().padding(start = 40.dp - inner, end = 40.dp - inner, top = Tv.Space.Xxl)
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = inner).height(1.dp).background(AppLine))
        Spacer(Modifier.height(Tv.Space.Xl))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            // ── О сериале ──
            val hasText = parsed.text.isNotBlank()
            ADFillSurface(
                onClick = { showFullDesc = true }, enabled = hasText, shape = areaShape,
                modifier = Modifier.weight(2f).adOpener(descOpener),
            ) {
                Column(Modifier.fillMaxWidth().padding(inner)) {
                    Text("О сериале", color = AppTextPrimary, style = TvText.Heading, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = Tv.Space.Md))
                    if (hasText) {
                        Text(
                            parsed.text, color = AppTextHint, style = TvText.Meta,
                            maxLines = 5, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 768.dp)
                        )
                    } else {
                        Text("Описания пока нет", color = AppTextHint, style = TvText.Meta)
                    }
                }
            }
            // ── Ваша оценка ──
            ADFillSurface(
                onClick = { showScore = true }, shape = areaShape,
                modifier = Modifier.weight(1f).adOpener(scoreOpener),
            ) {
                Column(Modifier.fillMaxWidth().padding(inner)) {
                    Text("Ваша оценка", color = AppTextPrimary, style = TvText.Body, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = Tv.Space.Md))
                    Row(horizontalArrangement = Arrangement.spacedBy(Tv.Space.Xs)) {
                        for (i in 1..10) {
                            // Цифра под звездой — не нужно считать звезды.
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                androidx.compose.material3.Icon(
                                    if (i <= current) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    null, tint = if (i <= current) AppWarm else AppTextHint, modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    i.toString(),
                                    color = if (i == current) AppTextPrimary else AppTextHint,
                                    style = TvText.Meta, fontSize = 12.sp,
                                    fontWeight = if (i == current) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                    Text(
                        if (current > 0) "$current · ${scoreLabel(current)}" else "Оценка не выставлена",
                        color = if (current > 0) AppTextPrimary else AppTextHint,
                        style = TvText.Meta, fontWeight = if (current > 0) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(top = 28.dp), contentAlignment = Alignment.Center) {
            com.techlads.composetv.ui.common.design.ADButton(
                text = "Детали", onClick = onOpenDetails,
                kind = com.techlads.composetv.ui.common.design.ADButtonKind.Outline,
                size = com.techlads.composetv.ui.common.design.ADButtonSize.Lg, tvFocus = true,
                leading = { androidx.compose.material3.Icon(Icons.Outlined.KeyboardArrowDown, null, tint = AppTextPrimary, modifier = Modifier.size(Tv.Space.Lg)) },
            )
        }
    }
    if (showFullDesc) FullTextScreen(title = anime.displayName, parsed = parsed, onDismiss = { showFullDesc = false }, opener = descOpener)
    if (showScore) ScoreDialog(
        currentScore = current.takeIf { it > 0 },
        onScoreSelected = { onScoreSelected(it); showScore = false },
        onDismiss = { showScore = false },
        opener = scoreOpener,
    )
}

/** Подписи оценок Shikimori. */
private fun scoreLabel(score: Int): String = when (score) {
    1 -> "Ужасно"
    2 -> "Очень плохо"
    3 -> "Плохо"
    4 -> "Более-менее"
    5 -> "Нормально"
    6 -> "Хорошо"
    7 -> "Весьма хорошо"
    8 -> "Отлично"
    9 -> "Великолепно"
    10 -> "Эпик вин"
    else -> ""
}

private fun Modifier.androidxClickable(src: androidx.compose.foundation.interaction.MutableInteractionSource, onClick: () -> Unit): Modifier =
    this.then(Modifier.clickable(interactionSource = src, indication = null, onClick = onClick))

/** Меню серии (долгое OK на плитке): три пункта в едином виде диалогов. */
@Composable
private fun EpisodeMenuDialog(
    number: Int,
    onMarkOne: () -> Unit,
    onMarkUpTo: () -> Unit,
    onDownload: () -> Unit,
    onDismiss: () -> Unit,
    opener: ADOpener? = null,
    /** «Скачать»: текущая озвучка и лучшее качество без окна; [onDownload] открывает окно с выбором. */
    onQuickDownload: () -> Unit = {},
    bulkNextCount: Int = 0,
    onBulkNext: () -> Unit = {},
    bulkUnwatchedCount: Int = 0,
    onBulkUnwatched: () -> Unit = {},
    /** Скачано ли уже: вместо «Скачать» — «Удалить с устройства». */
    downloaded: Boolean = false,
    onDeleteDownloaded: () -> Unit = {},
    /** Без сети отметки прогресса недоступны (их уходит в Shikimori): остаётся только удаление скачанного. */
    offline: Boolean = false,
) {
    ADDialog(onDismiss = onDismiss, opener = opener) {
        ADDialogCard(
            title = "Серия $number", width = Tv.Dialog.WidthM,
            actions = { ADDialogButton("Закрыть", onDismiss, Modifier.weight(1f)) },
        ) {
            if (!offline) {
                ADDialogRow("Отметить просмотренной", onMarkOne, initialFocus = true)
                ADDialogRow("Отметить все до этой", onMarkUpTo)
            }
            if (downloaded) ADDialogRow("Удалить с устройства", onDeleteDownloaded, initialFocus = offline)
            else {
                ADDialogRow("Скачать", onQuickDownload)
                ADDialogRow("Скачать с выбором озвучки…", onDownload)
            }
            if (!offline && bulkNextCount > 1) ADDialogRow("Скачать эту и следующие $bulkNextCount", onBulkNext)
            if (!offline && bulkUnwatchedCount > 1) ADDialogRow("Скачать все непросмотренные ($bulkUnwatchedCount)", onBulkUnwatched)
        }
    }
}

/**
 * Окно «Ваша оценка»: 10 звёзд в ряд (влево/вправо — выбор, OK — поставить), под ними «8 · Отлично»
 * (подпись следует за фокусом), «Убрать оценку» (если оценка уже стоит) и «Закрыть» в одной строке.
 */
@Composable
private fun ScoreDialog(
    currentScore: Int?,
    onScoreSelected: (Int) -> Unit,
    onDismiss: () -> Unit, opener: ADOpener? = null
) {
    var focused by remember { mutableStateOf<Int?>(null) }
    val shown = focused ?: currentScore ?: 0
    val startStar = currentScore ?: 8
    ADDialog(onDismiss = onDismiss, opener = opener) {
        ADDialogCard(
            title = "Ваша оценка", width = Tv.Dialog.WidthL,
            actions = {
                ADDialogButton("Закрыть", onDismiss, Modifier.weight(1f))
                if (currentScore != null) ADDialogButton("Убрать оценку", { onScoreSelected(0) }, Modifier.weight(1f), danger = true)
            },
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Tv.Space.Xs, Alignment.CenterHorizontally)) {
                for (i in 1..10) {
                    ADFillSurface(
                        onClick = { onScoreSelected(i) },
                        shape = RoundedCornerShape(Tv.Radius.Lg),
                        modifier = Modifier.adInitialFocus(i == startStar)
                            .onFocusChanged { if (it.isFocused) focused = i }
                            .pointerInput(i) {
                                awaitPointerEventScope {
                                    while (true) {
                                        if (awaitPointerEvent().type == androidx.compose.ui.input.pointer.PointerEventType.Enter) focused = i
                                    }
                                }
                            },
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(Tv.Space.Xs)) {
                            androidx.compose.material3.Icon(
                                Icons.Filled.Star, null,
                                tint = if (i <= shown) AppWarm else AppLine,
                                modifier = Modifier.size(32.dp),
                            )
                            Text(
                                i.toString(),
                                color = if (i == shown) AppTextPrimary else AppTextHint,
                                style = TvText.Meta,
                                fontWeight = if (i == shown) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(Tv.Space.Md))
            Text(
                if (shown > 0) "$shown · ${scoreLabel(shown)}" else "Оценка не выставлена",
                color = AppTextPrimary, style = TvText.Body, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun typeShort(t: TranslationType): String = when (t) {
    TranslationType.VOICE_RU -> "Озвучка RU"
    TranslationType.SUB_RU   -> "Сабы RU"
    TranslationType.VOICE_UA -> "Озвучка UA"
    TranslationType.SUB_UA   -> "Сабы UA"
    TranslationType.VOICE_EN -> "English Dub"
    TranslationType.SUB_EN   -> "English Subs"
    TranslationType.SUB_JP   -> "Japanese Subs"
    TranslationType.RAW      -> "Оригинал"
}

/** Выбор типа перевода для тайтла (озвучка / сабы / ...). Команда озвучки выбирается отдельно — на серию. */
@Composable
private fun TranslationTypeDialog(
    current: TranslationType,
    types: List<TranslationType>,
    onSelected: (TranslationType) -> Unit,
    onDismiss: () -> Unit, opener: ADOpener? = null
) {
    val options = types.ifEmpty { listOf(current) }
    ADDialog(onDismiss = onDismiss, opener = opener) {
        ADDialogCard(
            title = "Озвучка / субтитры", width = Tv.Dialog.WidthCompact, compact = true,
            actions = { ADDialogButton("Закрыть", onDismiss, Modifier.weight(1f)) },
        ) {
            options.forEach { type ->
                ADDialogRow(type.label, { onSelected(type) }, selected = type == current, initialFocus = type == current)
            }
        }
    }
}

/** Выбор бесплатного источника для тайтла (озвучка у AniLiberty и AnimeVost разная). Запоминается на тайтл. */
@Composable
private fun SourcePickerDialog(
    current: SourceId,
    sources: List<SourceId>,
    onSelected: (SourceId) -> Unit,
    onDismiss: () -> Unit, opener: ADOpener? = null
) {
    ADDialog(onDismiss = onDismiss, opener = opener) {
        ADDialogCard(
            title = "Источник", width = Tv.Dialog.WidthCompact, compact = true,
            actions = { ADDialogButton("Закрыть", onDismiss, Modifier.weight(1f)) },
        ) {
            sources.forEach { source ->
                ADDialogRow(source.displayName, { onSelected(source) }, selected = source == current, initialFocus = source == current)
            }
        }
    }
}

/** Статус в списке Shikimori: 6 строк по 44 dp, «Закрыть» и «Удалить из списка» в одной закреплённой строке (~458 dp из 486). */
@Composable
private fun AnimeListStatusDialog(
    currentStatus: ShikimoriRateStatus?,
    showDelete: Boolean = false,
    onStatusSelected: (ShikimoriRateStatus) -> Unit,
    onDelete: () -> Unit = {},
    onDismiss: () -> Unit, opener: ADOpener? = null
) {
    val subtitle = currentStatus?.let { "Сейчас: " + statusStyle(it).first }
    val subtitleColor = currentStatus?.let { statusStyle(it).second } ?: AppTextSecondary
    ADDialog(onDismiss = onDismiss, opener = opener) {
        ADDialogCard(
            title = if (currentStatus != null) "Изменить статус" else "Добавить в список",
            subtitle = subtitle, subtitleColor = subtitleColor,
            width = Tv.Dialog.WidthCompact, compact = true,
            actions = {
                ADDialogButton("Закрыть", onDismiss, Modifier.weight(1f))
                if (showDelete) ADDialogButton("Удалить из списка", onDelete, Modifier.weight(1f), danger = true)
            },
        ) {
            ShikimoriRateStatus.entries.forEach { status ->
                val (label, color) = statusStyle(status)
                ADDialogRow(
                    label, { onStatusSelected(status) },
                    selected = status == currentStatus, accent = color,
                    initialFocus = status == currentStatus || (currentStatus == null && status == ShikimoriRateStatus.entries.first()),
                )
            }
        }
    }
}

/** Спойлеры отдельным блоком: кнопка «Показать спойлер» / «Скрыть спойлер» и текст под ней. Кнопка остаётся на месте — фокус не теряется. */
@Composable
private fun SpoilerBlock(spoilers: List<String>) {
    var shown by remember { mutableStateOf(false) }
    Column {
        com.techlads.composetv.ui.common.design.ADButton(
            text = if (shown) "Скрыть спойлер" else "Показать спойлер", onClick = { shown = !shown },
            kind = com.techlads.composetv.ui.common.design.ADButtonKind.Outline,
            size = com.techlads.composetv.ui.common.design.ADButtonSize.Sm, tvFocus = true,
        )
        if (shown) {
            Spacer(Modifier.height(Tv.Space.Md))
            Text(spoilers.joinToString("\n\n"), color = AppTextSecondary, style = TvText.Body)
        }
    }
}

/**
 * Полный текст на весь экран (токены приложения: AppBg, TvText). Стрелки вверх/вниз прокручивают текст,
 * в конце фокус уходит на «Показать спойлер» (если он есть). Back закрывает и возвращает фокус на кнопку «Читать полностью».
 */
@Composable
private fun FullTextScreen(title: String, parsed: ParsedText, onDismiss: () -> Unit, opener: ADOpener? = null) {
    ADDialog(onDismiss = onDismiss, opener = opener, scrim = AppBg) {
        val scrollState = rememberScrollState()
        val scope = rememberCoroutineScope()
        val stepPx = with(androidx.compose.ui.platform.LocalDensity.current) { 400.dp.toPx() }
        Column(Modifier.fillMaxSize().background(AppBg).padding(horizontal = 40.dp, vertical = Tv.Space.Xl)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                com.techlads.composetv.ui.common.design.ADButton(
                    text = "Назад", onClick = onDismiss,
                    kind = com.techlads.composetv.ui.common.design.ADButtonKind.Ghost,
                    size = com.techlads.composetv.ui.common.design.ADButtonSize.Xs, tvFocus = true,
                    leading = { androidx.compose.material3.Icon(Icons.Outlined.ChevronLeft, null, tint = AppTextPrimary, modifier = Modifier.size(Tv.Space.Lg)) },
                )
                Text("· $title", color = AppTextHint, style = TvText.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(Tv.Space.Lg))
            Text("О сериале", color = AppTextPrimary, style = TvText.Heading, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(Tv.Space.Md))
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scrollState)) {
                // Фокус на самом тексте: стрелки пульта крутят его вручную, пока есть куда; в конце/начале событие не глотаем.
                Box(
                    Modifier.widthIn(max = 900.dp).adInitialFocus().focusable()
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (event.key) {
                                Key.DirectionDown -> if (scrollState.value < scrollState.maxValue) {
                                    scope.launch { scrollState.scrollBy(stepPx) }; true
                                } else false
                                Key.DirectionUp -> if (scrollState.value > 0) {
                                    scope.launch { scrollState.scrollBy(-stepPx) }; true
                                } else false
                                else -> false
                            }
                        }
                ) {
                    Text(parsed.text, color = AppTextSecondary, style = TvText.Body)
                }
                if (parsed.spoilers.isNotEmpty()) {
                    Spacer(Modifier.height(Tv.Space.Xl))
                    SpoilerBlock(parsed.spoilers)
                }
                Spacer(Modifier.height(Tv.Space.Xl))
            }
        }
    }
}

@Composable
fun TagChip(text: String) {
    Box(Modifier.background(AppSurfaceVar, CircleShape).padding(horizontal = Tv.Space.Md, vertical = Tv.Space.Xs)) {
        Text(text = text, color = AppTextSecondary, style = TvText.Caption, fontWeight = FontWeight.Bold)
    }
}

private fun statusStyle(status: ShikimoriRateStatus): Pair<String, Color> = when (status) {
    ShikimoriRateStatus.WATCHING    -> "Смотрю"        to StatusWatch
    ShikimoriRateStatus.REWATCHING  -> "Пересматриваю" to StatusWatch
    ShikimoriRateStatus.COMPLETED   -> "Просмотрено"   to StatusDone
    ShikimoriRateStatus.PLANNED     -> "В планах"      to StatusPlan
    ShikimoriRateStatus.ON_HOLD     -> "Отложено"      to StatusHold
    ShikimoriRateStatus.DROPPED     -> "Брошено"       to StatusDrop
}

// ─── Скриншоты ───────────────────────────────────────────────────────────────

@Composable
private fun ScreenshotsSection(screenshots: List<ShikimoriScreenshot>) {
    var galleryIndex by remember { mutableStateOf<Int?>(null) }
    val galleryOpener = rememberADOpener()

    SectionHeader("Кадры")
    if (screenshots.isEmpty()) EmptyNote("Кадров нет")
    else TvLazyRow(contentPadding = PaddingValues(horizontal = 40.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(Tv.Space.Md)) {
        tvItemsIndexed(screenshots, key = { i, _ -> i }) { index, shot ->
            ADTileSurface(onClick = { galleryIndex = index }, modifier = Modifier.width(320.dp).aspectRatio(16f / 9f).then(if (galleryIndex == index) Modifier.adOpener(galleryOpener) else Modifier), shape = RoundedCornerShape(Tv.Radius.Xl)) {
                AsyncImage(model = shot.previewUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
    }

    galleryIndex?.let { idx ->
        ScreenshotGalleryDialog(screenshots = screenshots, initialIndex = idx, onDismiss = { galleryIndex = null }, opener = galleryOpener)
    }
}

@Composable
private fun ScreenshotGalleryDialog(screenshots: List<ShikimoriScreenshot>, initialIndex: Int, onDismiss: () -> Unit, opener: ADOpener? = null) {
    var index by remember { mutableStateOf(initialIndex) }
    ADDialog(onDismiss = onDismiss, opener = opener, scrim = Color.Black) {
        // Тот же баг фокуса, что и в остальных диалогах этого экрана: без .focusable() +
        // requestFocus() внутри диалога стрелки на пульте до onPreviewKeyEvent не долетали
        // вообще (фокус оставался на карточке кадра позади диалога) — паджинация молча не
        // работала. Плюс к пульту — видимые кнопки ◀ ▶, как на телефоне.
        Box(
            Modifier.fillMaxSize().background(Color.Black)
                .adInitialFocus()
                .focusable()
                .onPreviewKeyEvent {
                    when {
                        it.type != KeyEventType.KeyDown -> false
                        it.key == Key.Back -> { onDismiss(); true }
                        it.key == Key.DirectionRight -> { if (index < screenshots.size - 1) index++; true }
                        it.key == Key.DirectionLeft  -> { if (index > 0) index--; true }
                        else -> false
                    }
                }
        ) {
            AsyncImage(model = screenshots[index].originalUrl, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())

            if (index > 0) {
                GalleryNavButton(symbol = "◀", modifier = Modifier.align(Alignment.CenterStart).padding(20.dp)) { index-- }
            }
            if (index < screenshots.size - 1) {
                GalleryNavButton(symbol = "▶", modifier = Modifier.align(Alignment.CenterEnd).padding(20.dp)) { index++ }
            }

            Text(
                "${index + 1} / ${screenshots.size}", color = Color.White.copy(alpha = 0.6f), style = TvText.Meta,
                modifier = Modifier.align(Alignment.BottomCenter).padding(Tv.Space.Xl)
            )
        }
    }
}

@Composable
private fun GalleryNavButton(symbol: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    ADFillSurface(onClick = onClick, modifier = modifier.size(56.dp), shape = CircleShape, containerColor = Color(0x66000000), fillColor = ADColors.focusFillOnDark) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(symbol, color = Color.White, style = TvText.Heading, fontWeight = FontWeight.Bold)
        }
    }
}

// ─── Авторы (staff): стилизовано и ведёт себя как "Персонажи" ниже (см. допрос 29 авг) ──────

@Composable
private fun AuthorsSection(
    animeTitle: String,
    studios: List<ShikimoriStudio>,
    roles: List<ShikimoriCharacterRole>,
    personDetailById: State<Map<Int, ShikimoriPersonDetail?>>,
    onPersonClicked: (Int) -> Unit,
    onAnimeClick: (Int) -> Unit
) {
    // Лента вправо, до 14 позиций: сначала студия (не кликабельна, своей страницы нет), дальше люди с ролями.
    val authors = remember(roles, studios) { roles.filter { it.person != null }.take((AUTHORS_LIMIT - studios.size).coerceAtLeast(0)) }
    var openPersonId by remember { mutableStateOf<Int?>(null) }
    val personOpener = rememberADOpener()

    SectionHeader("Студия и создатели")
    if (studios.isEmpty() && authors.isEmpty()) {
        EmptyNote("Нет данных")
    } else {
        TvLazyRow(contentPadding = PaddingValues(horizontal = 40.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(Tv.Space.Xs)) {
            tvItems(studios.take(AUTHORS_LIMIT), key = { "studio-${it.id}" }) { studio ->
                // Студия — просто подпись без фокуса и клика.
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(104.dp).padding(4.dp)) {
                    val icon = studio.image?.takeIf { it.isNotBlank() }
                        ?.let { if (it.startsWith("http")) it else "https://${com.techlads.composetv.data.network.ShikimoriHosts.current}$it" } ?: ""
                    AvatarImage(icon, studio.name, Modifier.size(88.dp).clip(CircleShape), letterSize = TvText.Hero.fontSize)
                    Spacer(Modifier.height(Tv.Space.Sm))
                    Text(studio.name, color = AppTextPrimary, style = TvText.Caption, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    Text("Студия", color = AppTextHint, style = TvText.Caption, maxLines = 1, textAlign = TextAlign.Center)
                }
            }
            tvItems(authors, key = { it.person!!.id }) { role ->
                val person = role.person!!
                ADTileSurface(onClick = { onPersonClicked(person.id); openPersonId = person.id }, modifier = Modifier.width(104.dp).then(if (openPersonId == person.id) Modifier.adOpener(personOpener) else Modifier), shape = RoundedCornerShape(Tv.Space.Md)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(4.dp)) {
                        AvatarImage(person.image.previewUrl, person.displayName, Modifier.size(88.dp).clip(CircleShape))
                        Spacer(Modifier.height(Tv.Space.Sm))
                        Text(person.displayName, color = AppTextPrimary, style = TvText.Caption, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                        Text(role.primaryRole.removeSuffix(" роль"), color = AppTextHint, style = TvText.Caption, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }

    val openId = openPersonId
    if (openId != null) {
        val openRole = authors.firstOrNull { it.person!!.id == openId }
        if (openRole != null) {
            PersonDetailDialog(
                person = openRole.person!!,
                roleLabel = openRole.primaryRole,
                animeTitle = animeTitle,
                detail = personDetailById.value[openId],
                onAnimeClick = { animeId -> openPersonId = null; onAnimeClick(animeId) },
                onDismiss = { openPersonId = null },
                opener = personOpener
            )
        }
    }
}

/** Максимум позиций в ленте «Студия и создатели» (студия + люди). */
private const val AUTHORS_LIMIT = 14

/** Серый текст-заглушка пустого раздела («Нет данных», «Кадров нет», …). */
@Composable
private fun EmptyNote(text: String) {
    Text(text, color = AppTextHint, style = TvText.Meta, modifier = Modifier.padding(start = 40.dp, top = 6.dp, bottom = 10.dp))
}

private val RU_MONTHS_GEN = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря"
)

private fun formatBirth(d: com.techlads.composetv.data.model.ShikimoriDateParts?): String? {
    d ?: return null
    val day = d.day?.takeIf { it in 1..31 }
    val month = d.month?.takeIf { it in 1..12 }
    val year = d.year?.takeIf { it > 0 }
    return when {
        day != null && month != null && year != null -> "$day ${RU_MONTHS_GEN[month - 1]} $year"
        day != null && month != null -> "$day ${RU_MONTHS_GEN[month - 1]}"
        year != null -> "$year г."
        else -> null
    }
}

/** Верхняя строка окон человека и персонажа: «‹ Назад · Детали: тайтл». */
@Composable
private fun PageBackRow(animeTitle: String, onBack: () -> Unit, backModifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        com.techlads.composetv.ui.common.design.ADButton(
            text = "Назад", onClick = onBack,
            modifier = backModifier,
            kind = com.techlads.composetv.ui.common.design.ADButtonKind.Ghost,
            size = com.techlads.composetv.ui.common.design.ADButtonSize.Xs, tvFocus = true,
            leading = { androidx.compose.material3.Icon(Icons.Outlined.ChevronLeft, null, tint = AppTextPrimary, modifier = Modifier.size(Tv.Space.Lg)) },
        )
        Text("· Детали: $animeTitle", color = AppTextHint, style = TvText.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Шапка окон человека и персонажа: круглое фото слева, справа имя и подпись. */
@Composable
private fun PageHeader(imageUrl: String, name: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tv.Space.Xl)) {
        AvatarImage(url = imageUrl, name = name, modifier = Modifier.size(100.dp).clip(CircleShape), letterSize = TvText.Hero.fontSize)
        Column(verticalArrangement = Arrangement.spacedBy(Tv.Space.Xs)) {
            Text(name, color = AppTextPrimary, style = TvText.Title, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) Text(subtitle, color = AppTextSecondary, style = TvText.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Подпись раздела окна человека: зелёная полоса слева + название (+ счётчик серым), как «Аниме 30» на ПК. */
@Composable
private fun PageSectionTitle(title: String, count: Int? = null) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(3.dp).fillMaxHeight().background(GreenPrimary))
        Text(title, color = AppTextPrimary, style = TvText.Heading, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = Tv.Space.Md))
        if (count != null) Text("$count", color = AppTextHint, style = TvText.Heading, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, modifier = Modifier.padding(start = Tv.Space.Sm))
    }
}

/** Поле раздела «Информация»: мелкая серая подпись и значение под ней. */
@Composable
private fun PageInfoField(label: String, value: String) {
    Column(Modifier.padding(bottom = 10.dp)) {
        Text(label, color = AppTextSecondary, style = TvText.Meta)
        Text(value, color = AppTextPrimary, style = TvText.Heading, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, modifier = Modifier.padding(top = Tv.Space.Xxs))
    }
}

/**
 * Окно человека (как на ПК): «‹ Назад · Детали: <тайтл>», шапка (круглое фото, имя, роль), раздел «Информация»
 * (по-английски / по-японски / дата рождения / деятельность) и раздел «Аниме N» — лента карточек с ролью зелёным.
 * Стартовый фокус — на первой карточке аниме (пока работы грузятся — на «Назад», потом переезжает на карточку).
 */
@Composable
private fun PersonDetailDialog(
    person: com.techlads.composetv.data.model.ShikimoriPerson,
    roleLabel: String,
    animeTitle: String,
    detail: ShikimoriPersonDetail?,
    onAnimeClick: (Int) -> Unit,
    onDismiss: () -> Unit, opener: ADOpener? = null
) {
    val scrollState = rememberScrollState()

    // Одно и то же аниме может встречаться с несколькими ролями — склеиваем (и это же защищает ключи ленивого ряда от дублей).
    val works = remember(detail) {
        detail?.works.orEmpty().filter { it.anime != null }
            .groupBy { it.anime!!.id }
            .map { (_, list) -> list.first().anime!! to list.map { it.role.trim() }.filter { it.isNotBlank() }.distinct().joinToString(", ") }
    }
    // Запасной вариант «Деятельности» — самые частые роли по всем работам.
    val topRoles = remember(detail) {
        detail?.works.orEmpty()
            .flatMap { it.role.split(",").map { r -> r.trim() }.filter { r -> r.isNotBlank() } }
            .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(3).map { it.key }
    }

    ADDialog(onDismiss = onDismiss, opener = opener, scrim = Color.Black.copy(alpha = 0.7f)) {
        val hasWorks = works.isNotEmpty()

        // Работы приходят позже окна: как только появились — переносим стартовый фокус на первую карточку.
        val initial = LocalADWindow.current?.initial
        LaunchedEffect(hasWorks) {
            if (!hasWorks || initial == null) return@LaunchedEffect
            repeat(20) {
                withFrameNanos { }
                if (runCatching { initial.requestFocus() }.isSuccess) return@LaunchedEffect
            }
        }

        val englishName = (detail?.name ?: person.name).takeIf { it.isNotBlank() && it != person.displayName }
        val japaneseName = detail?.japanese?.takeIf { it.isNotBlank() }
        val birth = formatBirth(detail?.birthOn)
        val activity = detail?.jobTitle?.takeIf { it.isNotBlank() } ?: topRoles.joinToString(", ").ifBlank { null }
        val headerRole = roleLabel.ifBlank { detail?.jobTitle.orEmpty() }

        // Отдельный экран, как на ПК: во весь экран, «Назад» сверху, Back возвращает на то же место.
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RectangleShape,
            colors = NonInteractiveSurfaceDefaults.colors(containerColor = AppBg)
        ) {
            Column(Modifier.fillMaxSize().padding(horizontal = Tv.Shell.PagePad, vertical = Tv.Space.Xl).verticalScroll(scrollState)) {
                PageBackRow(animeTitle, onDismiss, Modifier.adInitialFocus(!hasWorks))
                Spacer(Modifier.height(Tv.Space.Lg))

                // Шапка: круглое фото, имя и роль.
                PageHeader(
                    imageUrl = (detail?.image ?: person.image).let { it.originalUrl.ifBlank { person.image.previewUrl } },
                    name = person.displayName, subtitle = headerRole,
                )
                Spacer(Modifier.height(20.dp))

                // Информация.
                if (englishName != null || japaneseName != null || birth != null || activity != null) {
                    PageSectionTitle("Информация")
                    Spacer(Modifier.height(10.dp))
                    englishName?.let { PageInfoField("По-английски:", it) }
                    japaneseName?.let { PageInfoField("По-японски:", it) }
                    birth?.let { PageInfoField("Дата рождения:", it) }
                    activity?.let { PageInfoField("Деятельность:", it) }
                    Spacer(Modifier.height(Tv.Space.Sm))
                }

                // Аниме.
                PageSectionTitle("Аниме", works.size.takeIf { it > 0 })
                Spacer(Modifier.height(6.dp))
                when {
                    detail == null -> Text("Загрузка…", color = AppTextHint, style = TvText.Meta)
                    works.isEmpty() -> Text("Нет данных о работах", color = AppTextHint, style = TvText.Meta)
                    else -> {
                        val firstId = works.first().first.id
                        TvLazyRow(
                            horizontalArrangement = Arrangement.spacedBy(Tv.Grid.DenseGx),
                            contentPadding = PaddingValues(horizontal = Tv.Space.Sm, vertical = Tv.Grid.RowPadV)
                        ) {
                            tvItems(works, key = { it.first.id }) { (anime, role) ->
                                PersonWorkCard(
                                    anime = anime, role = role,
                                    modifier = if (anime.id == firstId) Modifier.adInitialFocus() else Modifier,
                                    onClick = { onAnimeClick(anime.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Работа человека — обычная афиша каталога: рейтинг справа сверху, «тип · год», роль зелёным под ними. */
@Composable
private fun PersonWorkCard(
    anime: com.techlads.composetv.data.model.ShikimoriCharacterAnimeAppearance,
    role: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val year = anime.airedOn?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) }
    val sub = listOfNotNull(anime.kind.takeIf { it.isNotBlank() }?.let(::watchKindLabel), year).joinToString(" · ").ifBlank { null }
    val score = anime.score.takeIf { (it.toDoubleOrNull() ?: 0.0) > 0.0 }
    val badge = when (anime.status) { "ongoing" -> "Онгоинг"; "anons" -> "Анонс"; else -> null }
    ADPosterSurface(
        onClick = onClick,
        modifier = modifier.width(Tv.Grid.LargeMin),
        shape = RoundedCornerShape(Tv.Radius.Md)
    ) {
        com.techlads.composetv.ui.common.design.ADPosterBody(
            badge = badge, score = score,
            title = anime.displayName, sub = sub,
            foot = role.ifBlank { null }, footColor = GreenPrimary, footMaxLines = 2,
        ) {
            PosterImage(url = anime.image.previewUrl, contentDescription = null, fallbackLabel = anime.displayName, modifier = Modifier.fillMaxSize())
        }
    }
}

/** Экран ожидания вместо карточки, пока грузятся серии: постер, название и индикатор. Назад работает как обычно. */
@Composable
private fun EpisodesGate(posterUrl: String, title: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Tv.Space.Lg)) {
            AvatarImage(
                url = posterUrl, name = title,
                modifier = Modifier.width(140.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(Tv.Radius.Xl))
            )
            Text(
                title, color = AppTextPrimary, style = TvText.Title, fontWeight = FontWeight.Black,
                maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 520.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tv.Space.Md)) {
                CircularProgressIndicator(color = GreenPrimary, modifier = Modifier.size(22.dp))
                Text("Загружаем серии…", color = AppTextSecondary, style = TvText.Meta, fontWeight = FontWeight.Medium)
            }
        }
    }
}

/** Фото человека/персонажа; если фото нет или оно не загрузилось — серый фон с инициалом (а не пустой круг). */
@Composable
private fun AvatarImage(url: String, name: String, modifier: Modifier = Modifier, letterSize: androidx.compose.ui.unit.TextUnit = TvText.Hero.fontSize) {
    var failed by remember(url) { mutableStateOf(false) }
    val usable = url.isUsablePosterUrl() && !failed
    Box(modifier.background(AppSurfaceVar), contentAlignment = Alignment.Center) {
        if (usable) {
            AsyncImage(
                model = url, contentDescription = name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                onState = { if (it is AsyncImagePainter.State.Error) failed = true }
            )
        } else {
            Text(name.trim().take(1).uppercase(), color = AppTextHint, fontSize = letterSize, fontWeight = FontWeight.Black)
        }
    }
}

// ─── Персонажи: ленивая подгрузка по фокусу, клик открывает отдельное окно ─────

@Composable
private fun CharactersSection(
    animeTitle: String,
    roles: List<ShikimoriCharacterRole>,
    characterDetailById: State<Map<Int, ShikimoriCharacterDetail?>>,
    onCharacterFocused: (Int) -> Unit,
    onAnimeClick: (Int) -> Unit
) {
    val characters = roles.filter { it.character != null }
    var openCharacterId by remember { mutableStateOf<Int?>(null) }
    val characterOpener = rememberADOpener()

    SectionHeader("Персонажи")
    TvLazyRow(contentPadding = PaddingValues(horizontal = 40.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(Tv.Space.Xs)) {
        tvItems(characters, key = { it.character!!.id }) { role ->
            val character = role.character!!
            val detail = characterDetailById.value[character.id]
            ADTileSurface(onClick = { onCharacterFocused(character.id); openCharacterId = character.id }, modifier = Modifier.width(104.dp).then(if (openCharacterId == character.id) Modifier.adOpener(characterOpener) else Modifier).onFocusChanged { if (it.isFocused) onCharacterFocused(character.id) }, shape = RoundedCornerShape(Tv.Space.Md)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(4.dp)) {
                    AvatarImage(character.image.previewUrl, character.displayName, Modifier.size(88.dp).clip(CircleShape))
                    Spacer(Modifier.height(Tv.Space.Sm))
                    Text(character.displayName, color = AppTextPrimary, style = TvText.Caption, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    Text(
                        text = role.primaryRole.removeSuffix(" роль"),
                        color = AppTextHint, style = TvText.Caption, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    val openId = openCharacterId
    if (openId != null) {
        val openRole = characters.firstOrNull { it.character!!.id == openId }
        if (openRole != null) {
            CharacterDetailDialog(
                character = openRole.character!!,
                animeTitle = animeTitle,
                detail = characterDetailById.value[openId],
                onAnimeClick = { animeId -> openCharacterId = null; onAnimeClick(animeId) },
                onDismiss = { openCharacterId = null },
                opener = characterOpener
            )
        }
    }
}

/** Окно персонажа (как на ПК): «Назад · Детали», шапка, «Информация», «Описание» + «Читать полностью», «Озвучивают», «В каких аниме есть». */
@Composable
private fun CharacterDetailDialog(
    character: com.techlads.composetv.data.model.ShikimoriPerson,
    animeTitle: String,
    detail: ShikimoriCharacterDetail?,
    onAnimeClick: (Int) -> Unit,
    onDismiss: () -> Unit, opener: ADOpener? = null
) {
    val scrollState = rememberScrollState()
    val blocks = remember(detail) { parseDescBlocks(detail?.description) }
    val preview = remember(blocks) { descPreview(blocks) }
    val appearances = remember(detail) { detail?.animes.orEmpty().distinctBy { it.id } }
    val seyu = remember(detail) { detail?.seyu.orEmpty().distinctBy { it.id } }
    var showFull by remember { mutableStateOf(false) }
    val fullOpener = rememberADOpener()

    ADDialog(onDismiss = onDismiss, opener = opener, scrim = Color.Black.copy(alpha = 0.7f)) {
        val hasDesc = blocks.isNotEmpty()
        val hasAnimes = appearances.isNotEmpty()

        // Стартовый фокус — на «Читать полностью», нет описания — на первой карточке аниме, иначе на «Назад».
        // Данные приходят позже окна: когда появились, переносим фокус на нужный элемент.
        val initialTarget = when { hasDesc -> 1; hasAnimes -> 2; else -> 0 }
        val initial = LocalADWindow.current?.initial
        LaunchedEffect(initialTarget) {
            if (initialTarget == 0 || initial == null) return@LaunchedEffect
            repeat(20) {
                withFrameNanos { }
                if (runCatching { initial.requestFocus() }.isSuccess) return@LaunchedEffect
            }
        }

        val english = (detail?.name ?: character.name).takeIf { it.isNotBlank() && it != character.displayName }
        val japanese = detail?.japanese?.takeIf { it.isNotBlank() }
        val other = detail?.altname?.takeIf { it.isNotBlank() }

        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RectangleShape,
            colors = NonInteractiveSurfaceDefaults.colors(containerColor = AppBg)
        ) {
            Column(Modifier.fillMaxSize().padding(horizontal = Tv.Shell.PagePad, vertical = Tv.Space.Xl).verticalScroll(scrollState)) {
                PageBackRow(animeTitle, onDismiss, Modifier.adInitialFocus(initialTarget == 0))
                Spacer(Modifier.height(Tv.Space.Lg))

                PageHeader(
                    imageUrl = (detail?.image ?: character.image).let { it.originalUrl.ifBlank { character.image.previewUrl } },
                    name = character.displayName, subtitle = "Персонаж",
                )
                Spacer(Modifier.height(20.dp))

                // Информация: три колонки (на ПК так же), пустые остаются пустыми.
                if (english != null || japanese != null || other != null) {
                    PageSectionTitle("Информация")
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Tv.Space.Xl)) {
                        Box(Modifier.weight(1f)) { english?.let { PageInfoField("По-английски", it) } }
                        Box(Modifier.weight(1f)) { japanese?.let { PageInfoField("По-японски", it) } }
                        Box(Modifier.weight(1f)) { other?.let { PageInfoField("Другое имя", it) } }
                    }
                    Spacer(Modifier.height(Tv.Space.Sm))
                }

                // Описание: первые строки и кнопка, полный текст со спойлерами — в отдельном окне.
                if (detail == null) {
                    PageSectionTitle("Описание")
                    Spacer(Modifier.height(10.dp))
                    Text("Загрузка…", color = AppTextHint, style = TvText.Meta)
                } else if (hasDesc) {
                    PageSectionTitle("Описание")
                    Spacer(Modifier.height(10.dp))
                    if (preview.isNotBlank()) {
                        Text(
                            preview, color = AppTextPrimary, style = TvText.Body,
                            maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 900.dp)
                        )
                        Spacer(Modifier.height(Tv.Space.Md))
                    }
                    // Обёртка с группой фокуса: на неё встаёт стартовый фокус, а сама кнопка остаётся открывателем окна.
                    Box(Modifier.adInitialFocus(initialTarget == 1).focusGroup()) {
                        com.techlads.composetv.ui.common.design.ADButton(
                            text = "Читать полностью", onClick = { showFull = true },
                            modifier = Modifier.adOpener(fullOpener),
                            kind = com.techlads.composetv.ui.common.design.ADButtonKind.SuccessTint,
                            size = com.techlads.composetv.ui.common.design.ADButtonSize.Default, tvFocus = true,
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                }

                // Озвучивают.
                if (seyu.isNotEmpty()) {
                    PageSectionTitle("Озвучивают")
                    Spacer(Modifier.height(Tv.Space.Md))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Tv.Space.Md), verticalArrangement = Arrangement.spacedBy(Tv.Space.Md)) {
                        seyu.forEach { who ->
                            Column(Modifier.width(104.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                AvatarImage(who.image.previewUrl, who.displayName, Modifier.size(72.dp).clip(CircleShape))
                                Spacer(Modifier.height(6.dp))
                                Text(who.displayName, color = AppTextPrimary, style = TvText.Caption, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }

                // В каких аниме есть.
                if (hasAnimes) {
                    PageSectionTitle("В каких аниме есть", appearances.size)
                    Spacer(Modifier.height(6.dp))
                    val firstId = appearances.first().id
                    TvLazyRow(
                        horizontalArrangement = Arrangement.spacedBy(Tv.Grid.DenseGx),
                        contentPadding = PaddingValues(horizontal = Tv.Space.Sm, vertical = Tv.Grid.RowPadV)
                    ) {
                        tvItems(appearances, key = { it.id }) { appearance ->
                            PersonWorkCard(
                                anime = appearance,
                                role = appearance.roles.map(::characterRoleLabel).distinct().joinToString(", "),
                                modifier = if (initialTarget == 2 && appearance.id == firstId) Modifier.adInitialFocus() else Modifier,
                                onClick = { onAnimeClick(appearance.id) }
                            )
                        }
                    }
                }
            }
        }

        if (showFull) {
            CharacterDescriptionDialog(title = character.displayName, blocks = blocks, onDismiss = { showFull = false }, opener = fullOpener)
        }
    }
}

/** Роль персонажа в аниме по-русски (Shikimori отдаёт «Main»/«Supporting»). */
private fun characterRoleLabel(role: String): String = when (role.trim().lowercase()) {
    "main" -> "Главная роль"
    "supporting" -> "Второстепенная роль"
    else -> role.trim()
}

// ─── Описание персонажа: абзацы, блочные и строчные спойлеры (как на ПК) ───────────────────────

/** Кусок описания: абзац (внутри могут быть строчные спойлеры) или блочный спойлер с подписью. */
private sealed interface DescBlock {
    class Paragraph(val inlines: List<DescInline>) : DescBlock
    class Spoiler(val label: String, val body: List<DescBlock>) : DescBlock
}

private sealed interface DescInline {
    class Plain(val text: String) : DescInline
    class Hidden(val text: String) : DescInline
}

/** Блочный: [spoiler=подпись]…[/spoiler], а также _block и _v1. */
private val BLOCK_SPOILER_RE = Regex("""\[(spoiler(?:_block|_v1)?)(?:=([^\]]*))?](.*?)\[/\1]""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
/** Строчный: ||текст||. */
private val INLINE_SPOILER_RE = Regex("""\|\|(.+?)\|\|""", RegexOption.DOT_MATCHES_ALL)
private val PARAGRAPH_SPLIT_RE = Regex("""\n\s*\n""")
private val WORD_RE = Regex("""\S+\s*""")

/** Описание → блоки: обычный текст и спойлеры. Нет спойлеров — получится просто список абзацев. */
private fun parseDescBlocks(raw: String?): List<DescBlock> {
    if (raw.isNullOrBlank()) return emptyList()
    val out = ArrayList<DescBlock>()
    var last = 0
    for (m in BLOCK_SPOILER_RE.findAll(raw)) {
        out.addAll(parseParagraphs(raw.substring(last, m.range.first)))
        val label = m.groupValues[2].removeBbCode().trim().ifBlank { "спойлер" }
        out.add(DescBlock.Spoiler(label, parseParagraphs(m.groupValues[3])))
        last = m.range.last + 1
    }
    out.addAll(parseParagraphs(raw.substring(last)))
    return out
}

private fun parseParagraphs(text: String): List<DescBlock> =
    text.replace("\r", "").removeBbCode().split(PARAGRAPH_SPLIT_RE)
        .map { it.trim() }.filter { it.isNotEmpty() }
        .map { DescBlock.Paragraph(parseInlines(it)) }

private fun parseInlines(p: String): List<DescInline> {
    val out = ArrayList<DescInline>()
    var last = 0
    for (m in INLINE_SPOILER_RE.findAll(p)) {
        if (m.range.first > last) out.add(DescInline.Plain(p.substring(last, m.range.first)))
        out.add(DescInline.Hidden(m.groupValues[1].trim()))
        last = m.range.last + 1
    }
    if (last < p.length) out.add(DescInline.Plain(p.substring(last)))
    return out
}

/** Текст для превью на странице: абзацы без блочных спойлеров, строчные спойлеры скрыты многоточием. */
private fun descPreview(blocks: List<DescBlock>): String =
    blocks.filterIsInstance<DescBlock.Paragraph>().joinToString("\n") { p ->
        p.inlines.joinToString("") { if (it is DescInline.Plain) it.text else "…" }
    }

/** Отдельное окно с полным описанием (светлая карточка по центру): абзацы, плашки блочных спойлеров, строчные спойлеры. */
@Composable
private fun CharacterDescriptionDialog(title: String, blocks: List<DescBlock>, onDismiss: () -> Unit, opener: ADOpener? = null) {
    ADDialog(onDismiss = onDismiss, opener = opener) {
        Surface(
            modifier = Modifier.width(860.dp),
            shape = RoundedCornerShape(Tv.Space.Xl),
            colors = NonInteractiveSurfaceDefaults.colors(containerColor = AppSurface),
        ) {
            Column(Modifier.padding(Tv.Space.Xxl)) {
                // Якорь стартового фокуса — заголовок: дальше «Вниз» идёт по абзацам и плашкам, окно подскролливается само.
                Box(Modifier.adInitialFocus().focusable()) {
                    Text(title, color = AppTextPrimary, style = TvText.Title, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(14.dp))
                Column(Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState())) {
                    DescBlocks(blocks, AppTextPrimary)
                }
            }
        }
    }
}

@Composable
private fun DescBlocks(blocks: List<DescBlock>, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(Tv.Space.Md)) {
        blocks.forEach { b ->
            when (b) {
                is DescBlock.Paragraph -> DescParagraph(b.inlines, color)
                is DescBlock.Spoiler -> DescSpoilerPlaque(b.label, b.body)
            }
        }
    }
}

/** Абзац. Без строчных спойлеров — цельный текст; со спойлерами — слова и плашки в переносимой строке. */
@Composable
private fun DescParagraph(inlines: List<DescInline>, color: Color) {
    val fs = TvText.Body.fontSize
    val lh = TvText.Body.lineHeight
    if (inlines.none { it is DescInline.Hidden }) {
        val text = inlines.joinToString("") { (it as DescInline.Plain).text }
        // focusable — чтобы пультом можно было дойти до абзаца и окно подскроллилось к нему.
        Box(Modifier.focusable()) { Text(text, color = color, fontSize = fs, lineHeight = lh) }
    } else {
        FlowRow {
            inlines.forEach { part ->
                when (part) {
                    is DescInline.Plain -> WORD_RE.findAll(part.text).forEach { w -> Text(w.value, color = color, fontSize = fs, lineHeight = lh) }
                    is DescInline.Hidden -> InlineSpoiler(part.text, color, fs, lh)
                }
            }
        }
    }
}

/** Строчный спойлер ||текст||: серая плашка с прозрачным текстом; OK/Enter/Пробел показывает, повторно — закрашивает обратно. */
@Composable
private fun InlineSpoiler(text: String, color: Color, fs: androidx.compose.ui.unit.TextUnit, lh: androidx.compose.ui.unit.TextUnit) {
    var shown by remember { mutableStateOf(false) }
    ADFillSurface(
        onClick = { shown = !shown },
        modifier = Modifier.onPreviewKeyEvent { e ->
            if (e.key == Key.Spacebar && e.type == KeyEventType.KeyDown) { shown = !shown; true } else false
        },
        shape = RoundedCornerShape(Tv.Space.Xs),
        containerColor = if (shown) GreenTint else AppSurfaceVar,
    ) {
        Text(text, color = if (shown) color else Color.Transparent, fontSize = fs, lineHeight = lh, modifier = Modifier.padding(horizontal = Tv.Space.Xs))
    }
}

/** Блочный спойлер: плашка «▸ подпись», клик раскрывает текст под ней (стрелка поворачивается), повторный — сворачивает. */
@Composable
private fun DescSpoilerPlaque(label: String, body: List<DescBlock>) {
    var open by remember { mutableStateOf(false) }
    val angle by animateFloatAsState(if (open) 90f else 0f)
    Column {
        ADFillSurface(
            onClick = { open = !open },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            containerColor = GreenTint,
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = Tv.Space.Md), verticalAlignment = Alignment.CenterVertically) {
                Text("▸", color = AppTextPrimary, style = TvText.Meta, modifier = Modifier.rotate(angle))
                Text(label, color = AppTextPrimary, style = TvText.Meta, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 10.dp))
            }
        }
        if (open) {
            Column(Modifier.padding(start = 14.dp, top = 10.dp)) { DescBlocks(body, AppTextSecondary) }
        }
    }
}

// ─── Связанные / похожие ──────────────────────────────────────────────────────

/**
 * Ряд карточек тайтлов: OK открывает страницу тайтла ([onOpen] получает метку карточки), Back с неё возвращает
 * на ту же карточку ряда: [restoreTag] — метка последней открытой, после возврата фокуса сообщаем [onRestored].
 */
/**
 * Сетка карточек тайтлов (Связанное / Похожее): колонки подбираются так, чтобы карточка была 180–220 dp (с масштабом).
 * После возврата со страницы тайтла фокус встаёт на карточку, которую открывали ([restoreTag]).
 */
@Composable
private fun TitleGrid(
    section: String,
    items: List<Triple<Int, String, Pair<String, String?>>>, // id, заголовок, (картинка, подпись)
    onOpen: (String, Int) -> Unit,
    restoreTag: String?,
    onRestored: () -> Unit,
) {
    val restore = remember { FocusRequester() }
    val restoreIndex = items.indexOfFirst { restoreTag == "$section-${it.first}" }
    LaunchedEffect(restoreTag) {
        if (restoreIndex < 0) return@LaunchedEffect
        repeat(30) {
            withFrameNanos { }
            if (runCatching { restore.requestFocus() }.isSuccess) { onRestored(); return@LaunchedEffect }
        }
        onRestored()
    }
    val gap = Tv.Space.Md
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 14.dp)) {
        val minW = 180.dp
        val maxW = 220.dp
        val cols = (((maxWidth + gap) / (minW + gap)).toInt()).coerceAtLeast(1)
        val cardW = ((maxWidth - gap * (cols - 1)) / cols).coerceIn(minW, maxW)
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            items.chunked(cols).forEachIndexed { rowIdx, rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    rowItems.forEachIndexed { colIdx, (id, title, pic) ->
                        val index = rowIdx * cols + colIdx
                        AnimeRefCard(
                            title = title, imageUrl = pic.first, badge = pic.second, width = cardW,
                            modifier = if (index == restoreIndex) Modifier.focusRequester(restore) else Modifier,
                            onClick = { onOpen("$section-$id", id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RelatedSection(related: List<ShikimoriRelated>, onOpen: (String, Int) -> Unit, restoreTag: String?, onRestored: () -> Unit) {
    // Подпись под карточкой — тип связи (сиквел и т.п.). Раздел скрыт, если связанных нет (решает DetailsPane).
    SectionHeader("Связанное")
    val items = remember(related) {
        related.filter { it.anime != null }.map { Triple(it.anime!!.id, it.anime!!.displayName, it.anime!!.image.previewUrl to it.displayRelation) }
    }
    TitleGrid("related", items, onOpen, restoreTag, onRestored)
}

/** «Похожее»: не больше 10 карточек; пусто — «Похожих тайтлов нет». */
@Composable
private fun SimilarSection(similar: List<ShikimoriAnime>, onOpen: (String, Int) -> Unit, restoreTag: String?, onRestored: () -> Unit) {
    SectionHeader("Похожее")
    val items = remember(similar) {
        similar.take(10).map { Triple(it.id, it.displayName, it.image.previewUrl to it.scoreValue?.takeIf { v -> v > 0 }?.let { v -> "★ $v" }) }
    }
    if (items.isEmpty()) EmptyNote("Похожих тайтлов нет") else TitleGrid("similar", items, onOpen, restoreTag, onRestored)
}

/** «Порядок просмотра»: вся франшиза по дате выхода лентой кнопок через «›». Текущий тайтл обведён рамкой; раздела нет, если тайтл в франшизе один. */
@Composable
private fun WatchOrderSection(franchise: List<com.techlads.composetv.data.model.ShikimoriFranchiseNode>, currentId: Int, onOpen: (Int) -> Unit) {
    val nodes = remember(franchise) {
        franchise.filter { isWatchOrderKind(it.kind) }
            .sortedWith(compareBy({ if (it.year > 0) it.year else Int.MAX_VALUE }, { it.id }))
    }
    if (nodes.size < 2) return
    SectionHeader("Порядок просмотра")
    TvLazyRow(
        contentPadding = PaddingValues(horizontal = 40.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(Tv.Space.Sm),
    ) {
        tvItemsIndexed(nodes, key = { _, n -> n.id }) { index, node ->
            val current = node.id == currentId
            val shape = RoundedCornerShape(Tv.Radius.Md)
            // «›» и кнопка — один элемент ленты (в Lazy-списке несколько детей item накладываются, поэтому Row).
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tv.Space.Sm)) {
                if (index > 0) Text("›", color = AppTextHint, style = TvText.Heading, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal)
                ADFillSurface(
                    onClick = { if (!current) onOpen(node.id) }, shape = shape, containerColor = AppSurfaceVar,
                    modifier = Modifier.widthIn(max = 280.dp)
                        .then(if (current) Modifier.border(androidx.compose.foundation.BorderStroke(2.dp, GreenPrimary), shape) else Modifier),
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = Tv.Space.Sm)) {
                        Text(
                            listOfNotNull(watchKindLabel(node.kind), node.year.takeIf { it > 0 }?.toString()).joinToString(" · "),
                            color = AppTextHint, style = TvText.Caption, maxLines = 1,
                        )
                        Text(node.name, color = AppTextPrimary, style = TvText.Meta, fontWeight = if (current) FontWeight.Bold else FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** Из «Порядка просмотра» убираем только рекламу, клипы и PV; всё остальное (в том числе неожиданный регистр или новый тип) показываем. */
private val WATCH_ORDER_SKIP = setOf("music", "pv", "cm", "promo", "ad")
private fun isWatchOrderKind(kind: String): Boolean = kind.trim().lowercase() !in WATCH_ORDER_SKIP

private fun watchKindLabel(kind: String): String = when (kind) {
    "tv" -> "TV"
    "movie" -> "Фильм"
    "ova" -> "OVA"
    "ona" -> "ONA"
    "special" -> "Спешл"
    "tv_special" -> "ТВ-спешл"
    "music" -> "Клип"
    else -> kind.uppercase()
}

@Composable
private fun AnimeRefCard(title: String, imageUrl: String, badge: String?, onClick: () -> Unit, modifier: Modifier = Modifier, width: androidx.compose.ui.unit.Dp = 180.dp) {
    val shape = RoundedCornerShape(Tv.Radius.Md)
    ADPosterSurface(onClick = onClick, shape = shape, modifier = modifier.width(width)) {
        com.techlads.composetv.ui.common.design.ADPosterBody(title = title, sub = badge) {
            PosterImage(url = imageUrl, contentDescription = null, fallbackLabel = title, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    // .sh t18 semibold: border-left 3 primary, pl 12; секция mt 12, заголовок mb 8
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 40.dp, top = Tv.Space.Sm, bottom = Tv.Space.Xs).height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(3.dp).fillMaxHeight().background(GreenPrimary))
        Text(title, color = AppTextPrimary, style = TvText.Heading, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = Tv.Space.Md))
    }
}

// ─── Ошибка ───────────────────────────────────────────────────────────────────

@Composable
private fun ErrorView(message: String, onBack: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Ошибка: $message", color = AppTextPrimary)
            Spacer(Modifier.height(Tv.Space.Lg))
            TvButton(onClick = onBack) { Text("Назад") }
        }
    }
}


// ─── Превью для Android Studio (Split → Build & Refresh), без эмулятора и сборки APK ──────────────
// Карточка и «Детали» — те же CardPane / DetailsPane, что в приложении, только с фейковыми данными.

@Composable
private fun TitleCardPreviewBody(state: DetailState.Success, watch: HeroWatch, watched: Int) {
    com.techlads.composetv.ui.common.UiScaleState.scale = 1.0f
    val episodes = com.techlads.composetv.preview.previewEpisodes(24)
    val opener = rememberADOpener()
    com.techlads.composetv.theme.ComposeTvTheme {
        Box(Modifier.fillMaxSize().background(AppBg)) {
            CardPane(
                state = state, watch = watch, watchedEpisodes = watched,
                onWatchClick = {}, onWatchLongClick = {},
                episodesBlock = {
                    EpisodeStrip(
                        episodes = episodes, watched = watched, loading = false, onPlay = {},
                        focusNumber = watch.focusNumber, totalCount = 70,
                        studio = state.anime.studios.firstOrNull()?.name, caption = "Озвучка · AniLibria",
                    )
                },
                focusEpisodesOnEnter = false, episodesFocus = remember { FocusRequester() },
                onOpenDetails = {}, onStatusSelected = {}, onDeleteFromList = {}, onScoreSelected = {},
                dubLabel = "Озвучка · AniLibria ▾", dubOpen = false, dubOpener = opener, onDubClick = {},
            )
        }
    }
}

private fun previewDetailState(withUserRate: Boolean = true) = DetailState.Success(
    anime = com.techlads.composetv.preview.previewAnimeFull().let { if (withUserRate) it else it.copy(userRate = null) },
    anime365SeriesId = 1, anime365Resolved = true, latestEpisode = 70, latestEpisodeChecked = true, userRateChecked = true,
    related = com.techlads.composetv.preview.previewRelated(),
    similar = List(8) { com.techlads.composetv.preview.previewAnime(it + 1) },
    roles = com.techlads.composetv.preview.previewRoles(),
)

@androidx.compose.ui.tooling.preview.Preview(name = "Карточка тайтла · смотрю (17/70)", device = com.techlads.composetv.preview.TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun TitleCardWatchingPreview() = TitleCardPreviewBody(
    previewDetailState(), HeroWatch(text = "Продолжить · Серия 18", action = HeroAction.PLAY, targetNumber = 18, focusNumber = 18), watched = 17,
)

@androidx.compose.ui.tooling.preview.Preview(name = "Карточка тайтла · не в списке", device = com.techlads.composetv.preview.TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun TitleCardNewPreview() = TitleCardPreviewBody(
    previewDetailState(withUserRate = false), HeroWatch(text = "Смотреть · Серия 1", action = HeroAction.PLAY, targetNumber = 1, focusNumber = 1), watched = 0,
)

@Composable
private fun DetailsPreviewBody(state: DetailState.Success) {
    com.techlads.composetv.ui.common.UiScaleState.scale = 1.0f
    val chars = remember { mutableStateOf(emptyMap<Int, ShikimoriCharacterDetail?>()) }
    val persons = remember { mutableStateOf(emptyMap<Int, ShikimoriPersonDetail?>()) }
    com.techlads.composetv.theme.ComposeTvTheme {
        Box(Modifier.fillMaxSize().background(AppBg)) {
            DetailsPane(
                state = state, characterDetailById = chars, personDetailById = persons,
                onRelatedClick = {}, onCharacterFocused = {}, onPersonClicked = {}, onStudioClick = {},
                onClose = {}, onRetry = {},
            )
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Детали", device = com.techlads.composetv.preview.TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun DetailsPreview() = DetailsPreviewBody(previewDetailState())

@androidx.compose.ui.tooling.preview.Preview(name = "Детали · загрузка", device = com.techlads.composetv.preview.TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun DetailsLoadingPreview() = DetailsPreviewBody(previewDetailState().copy(detailsLoaded = false, roles = emptyList(), similar = emptyList(), related = emptyList()))
