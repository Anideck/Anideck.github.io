package com.techlads.composetv.phone.v2

import com.techlads.composetv.features.episodes.QuickDownload
import com.techlads.composetv.features.episodes.DownloadWindowViewModel
import androidx.compose.runtime.rememberCoroutineScope
import com.techlads.composetv.features.player.DownloadedPlayback
import com.techlads.composetv.features.favorites.DownloadsViewModel
import com.techlads.composetv.features.details.offlineHeroWatch
import com.techlads.composetv.features.details.offlineEpisodeStubs
import androidx.activity.ComponentActivity
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GetApp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.techlads.composetv.data.model.EpisodeWithTranslations
import com.techlads.composetv.data.model.ShikimoriRateStatus
import com.techlads.composetv.data.model.TranslationType
import com.techlads.composetv.features.details.freeHeroWatch
import com.techlads.composetv.features.details.DetailState
import com.techlads.composetv.features.details.FreeSourcesViewModel
import com.techlads.composetv.features.details.HeroAction
import com.techlads.composetv.features.details.HeroInput
import com.techlads.composetv.features.details.HeroWatch
import com.techlads.composetv.features.details.SavedPosition
import com.techlads.composetv.features.details.SeriesDetailViewModel
import com.techlads.composetv.features.details.formatNextEpisode
import com.techlads.composetv.features.details.heroWatch
import com.techlads.composetv.features.details.nextEpisodeEta
import com.techlads.composetv.features.details.poolFor
import com.techlads.composetv.features.details.resumeStartMs
import com.techlads.composetv.features.episodes.EpisodesViewModel
import com.techlads.composetv.features.episodes.FreePlaybackViewModel
import com.techlads.composetv.phone.theme.PhonePosterImage
import com.techlads.composetv.sources.model.SourceId
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.ui.common.design.ADColors
import com.techlads.composetv.ui.common.design.ADDownloadState
import com.techlads.composetv.ui.common.design.ADSheet
import com.techlads.composetv.ui.common.design.LocalMissingFeatureHandler
import com.techlads.composetv.ui.common.design.MissingFeature
import com.techlads.composetv.ui.common.design.ADWatchedChip
import com.techlads.composetv.ui.common.design.adClickable
import com.techlads.composetv.utils.AppPreferences
import com.techlads.composetv.utils.VideoMode
import com.techlads.composetv.features.player.VideoPlayback
import com.techlads.composetv.utils.PendingResume
import com.techlads.composetv.utils.WatchHistoryStore
import com.techlads.composetv.utils.getLoginState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Номера больше 100 режем на диапазоны (чипы над списком), как на ТВ. */
private const val RANGE_SIZE = 100

internal val HeroDark = Color(0xFF0D120E)
private val HeroLift = Color(0xFF1C2A1E)
internal val OnHero = Color.White
internal val OnHeroMuted = Color(0xB3FFFFFF)

/** Подписи типа перевода как в макете: «Озвучка / Рус. сабы / Eng. озвучка …». */
internal fun TranslationType.segmentLabel(): String = when (this) {
    TranslationType.VOICE_RU -> "Озвучка"
    TranslationType.SUB_RU -> "Рус. сабы"
    TranslationType.VOICE_UA -> "Укр. озвучка"
    TranslationType.SUB_UA -> "Укр. сабы"
    TranslationType.VOICE_EN -> "Eng. озвучка"
    TranslationType.SUB_EN -> "Eng. сабы"
    TranslationType.SUB_JP -> "Яп. сабы"
    TranslationType.RAW -> "RAW"
}

/** Что покажем под названием серии: [label], [warn] — выбранного типа/переводчика нет и это запасной вариант. */
private data class EpisodeDub(val label: String, val warn: Boolean, val height: Int)

/** Тот же порядок, что при запуске: команда выбранного типа → лучший перевод типа → цепочка отката по типам. */
private fun episodeDub(ep: EpisodeWithTranslations, type: TranslationType, teamNames: Set<String>): EpisodeDub? {
    val inType = ep.translationsFor(type)
    if (inType.isNotEmpty()) {
        val team = if (teamNames.isNotEmpty()) inType.firstOrNull { it.authors in teamNames } else null
        val pick = team ?: inType.first()
        return EpisodeDub(pick.authors.ifBlank { type.segmentLabel() }, warn = teamNames.isNotEmpty() && team == null, height = pick.height)
    }
    val fallbackType = type.fallbackChain().firstOrNull { ep.bestFor(it) != null } ?: return null
    val other = ep.bestFor(fallbackType) ?: return null
    return EpisodeDub("Только: ${fallbackType.segmentLabel()}", warn = true, height = other.height)
}

internal fun statusLabel(status: String): String = when (status) {
    "anons" -> "Анонс"
    "ongoing" -> "Онгоинг"
    "released" -> "Завершено"
    else -> ""
}

internal fun rateStyle(status: ShikimoriRateStatus): Pair<String, Color> = when (status) {
    ShikimoriRateStatus.WATCHING -> "Смотрю" to AppPalette.statusWatch
    ShikimoriRateStatus.REWATCHING -> "Пересматриваю" to AppPalette.statusWatch
    ShikimoriRateStatus.COMPLETED -> "Просмотрено" to AppPalette.statusDone
    ShikimoriRateStatus.PLANNED -> "В планах" to AppPalette.statusPlan
    ShikimoriRateStatus.ON_HOLD -> "Отложено" to AppPalette.statusHold
    ShikimoriRateStatus.DROPPED -> "Брошено" to AppPalette.statusDrop
}

/**
 * Тайтл: шапка (постер, название, кнопка «Смотреть», статус в списке) и вкладки «Серии | Подробнее».
 * Вкладка «Серии» — список серий с выбором озвучки; «Подробнее» пока короткая (отдельное окно).
 * Логика запуска серий, «ворота» ожидания и кнопка «Продолжить» — те же, что на ТВ (общий код feature:details/episodes).
 */
@Composable
fun PhTitleScreen(
    seriesId: Int,
    backLabel: String?,
    onBack: () -> Unit,
    onVideoReady: (String) -> Unit,
    onRelatedClick: (Int) -> Unit,
    viewModel: SeriesDetailViewModel = hiltViewModel(),
    episodesViewModel: EpisodesViewModel = hiltViewModel(),
    freeViewModel: FreeSourcesViewModel = hiltViewModel(),
    freePlaybackViewModel: FreePlaybackViewModel = hiltViewModel(),
) {
    // Лёгкая карточка: шапка + серии. Роли, кадры, связанные и похожие грузятся только в окне «Подробнее».
    LaunchedEffect(seriesId) { viewModel.load(seriesId, lazyDetails = true) }
    val rawState by viewModel.state.collectAsState()
    val epState by episodesViewModel.state.collectAsState()
    val characterDetails by viewModel.characterDetailById.collectAsState()
    val personDetails by viewModel.personDetailById.collectAsState()
    val context = LocalContext.current
    val loggedIn = remember { getLoginState(context) }

    // Офлайн-карточка: тайтл поднят из снимка без сети. Серии и кнопка строятся из скачанного (общая модель в feature:details).
    val offlineCard = (rawState as? DetailState.Success)?.fromSnapshot == true
    val dlViewModel: DownloadsViewModel = hiltViewModel(LocalContext.current as ComponentActivity)
    val doneEpisodes by remember(seriesId) { dlViewModel.doneEpisodesOf(seriesId) }.collectAsState(emptyList())
    val watchedOverride by remember(seriesId) { dlViewModel.watchedOverride(seriesId) }.collectAsState(0)
    val offlineStubs = remember(doneEpisodes) { offlineEpisodeStubs(doneEpisodes.map { it.episode }) }
    var deleteDownloadedFor by remember { mutableStateOf<Int?>(null) }
    val dlWindowVm: DownloadWindowViewModel = hiltViewModel()
    val dlScope = rememberCoroutineScope()

    // FREE: серии берутся из бесплатных источников; поля Anime365 подменяем их аналогами, чтобы кнопка и список работали те же.
    val freeModePref = remember { AppPreferences(context).videoMode == VideoMode.FREE }
    val freeMode = freeModePref && !offlineCard // без сети бесплатные источники недоступны: ведём себя как обычная карточка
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
    val episodes = if (offlineCard) offlineStubs else if (freeMode) freeState.episodes else epState.episodes
    val episodesLoading = if (offlineCard) false else if (freeMode) !freeState.resolved else epState.isLoading

    // Клик до окончания загрузки: оверлей «Ищем серию…», дальше запускаем сами. Назад отменяет ожидание.
    var pendingWatch by remember { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(enabled = pendingWatch) { pendingWatch = false }

    // Ошибка запуска серии (нет перевода, сеть) — тостом, а не молча.
    LaunchedEffect(epState.playError) {
        epState.playError?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            episodesViewModel.clearPlayError()
        }
    }

    Box(Modifier.fillMaxSize().background(AppPalette.bg)) {
        when (val s = state) {
            is DetailState.Loading -> TitleGate(null, "", backLabel, onBack)
            is DetailState.Error -> Column(
                Modifier.fillMaxSize().statusBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Text(s.message, color = AppPalette.textSecondary, style = PhText.Body, textAlign = TextAlign.Center, modifier = Modifier.padding(Ph.Xl))
                SolidButton("Назад", onClick = onBack, modifier = Modifier.width(160.dp))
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
                // Свежий номер последней серии (кнопка/уведомление) обогнал список из кэша — подтягиваем список с сети.
                LaunchedEffect(s.latestEpisode, episodesLoading, epState.episodes.size) {
                    val known = s.latestEpisode
                    if (!freeMode && !offlineCard && known != null && !episodesLoading) episodesViewModel.refreshIfBehind(known)
                }

                val effectiveWatched = maxOf(s.anime.userRate?.episodes ?: 0, epState.lastWatchedEpisode.coerceAtLeast(0),
        // Локальный просмотр что-то значит только для тайтла, которого нет на Shikimori; иначе прогресс — только оттуда.
        if ((s.anime.userRate?.id ?: 0) <= 0) watchedOverride else 0)
                val episodesReady = !episodesLoading && episodes.isNotEmpty()
                val latest = (if (episodesReady) episodes.maxOf { it.number } else null) ?: s.latestEpisode
                val nextAtText = remember(s.nextEpisodeAt) { formatNextEpisode(s.nextEpisodeAt) }

                // Пул серий выбранного типа перевода: из него строятся список, кнопка и запуск (как на ПК).
                val pool = if (offlineCard) offlineStubs else if (freeMode) episodes else remember(epState.episodes, epState.selectedType, epState.translationsComplete) {
                    poolFor(epState.episodes, epState.selectedType, epState.translationsComplete)
                }
                // Серии, где нужного типа нет, но есть другой перевод, остаются в списке с подписью «Только: …»:
                // не надо открывать серию, чтобы узнать, что сабов нет. Запуск такой серии идёт по цепочке отката.
                val listEpisodes = if (freeMode || offlineCard) pool else remember(epState.episodes, pool) {
                    val inPool = pool.mapTo(HashSet()) { it.number }
                    epState.episodes.filter { ep ->
                        ep.number in inPool || ep.translationsByType.values.any { l -> l.any { t -> t.isActive == 1 } }
                    }
                }
                // Позиция из локальной истории: на тайтл хранится одна запись — последняя открытая серия.
                val saved = remember(s.anime.id, epState.lastWatchedEpisode) {
                    WatchHistoryStore.get(context).list().firstOrNull { it.animeId == s.anime.id }
                        ?.let { SavedPosition(it.episode, it.positionMs, it.durationMs, it.completed) }
                }
                val hero: HeroWatch = if (offlineCard) {
                    offlineHeroWatch(s, offlineStubs.map { it.number }, effectiveWatched, saved)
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
                    onVideoReady("")
                    return true
                }

                // Быстрое скачивание: текущая озвучка карточки и лучшее качество, без окна. Окно открываем, когда честно по-другому нельзя.
                fun quickDownload(ep: EpisodeWithTranslations, openDialog: (EpisodeWithTranslations) -> Unit) {
                    if (freeMode) { openDialog(ep); return }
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
                                openDialog(ep)
                            }
                        }
                    }
                }

                fun play(ep: EpisodeWithTranslations, startMs: Long? = null) {
                    // Локальная история: любой запуск серии с этой страницы (кнопка, строка, «Продолжить» из истории) пишется на этот тайтл.
                    VideoPlayback.historyAnimeId = s.anime.id
                    VideoPlayback.historyTitle = animeTitle
                    VideoPlayback.historyPosterUrl = s.anime.image.previewUrl
                    // Скачанное играем, только когда сети нет. Пока сеть есть — онлайн как обычно: Shikimori единственный источник правды.
                    if (offlineCard) {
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
                        onNoTranslations = { Toast.makeText(context, "У этой серии нет перевода", Toast.LENGTH_SHORT).show() },
                        // Серия запускается с сохранённого места, если оно больше 5 сек и до конца больше 10 (одинаково для кнопки и строки).
                        startPositionMs = startMs ?: resumeStartMs(saved, ep.number),
                        onTranslationsFailed = { Toast.makeText(context, "Не удалось получить переводы серии", Toast.LENGTH_SHORT).show() },
                    )
                }

                fun onMainClick() {
                    when (hero.action) {
                        HeroAction.DISABLED -> Toast.makeText(context, hero.message ?: "Нечего смотреть", Toast.LENGTH_SHORT).show()
                        HeroAction.PENDING -> pendingWatch = true
                        HeroAction.PLAY -> {
                            if (!episodesReady) { pendingWatch = true; return }
                            // Номер серии считается в момент запуска (hero пересчитан по свежим данным), а не фиксируется на клике.
                            val ep = pool.firstOrNull { it.number == hero.targetNumber }
                                ?: episodes.firstOrNull { it.number == hero.targetNumber }
                            if (ep != null) play(ep, hero.startPositionMs)
                            else Toast.makeText(context, "Серия не найдена", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                val currentMainClick by rememberUpdatedState(::onMainClick)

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
                                // Чуть раньше места остановки, чтобы вспомнить контекст.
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

                // Ворота: карточка не показывается, пока не готовы серии и свежий прогресс (иначе текст кнопки перескакивает
                // «Продолжить: 4» → «Продолжить: 5» на глазах). Страховка: через 10 с открываем в любом случае.
                var gateTimedOut by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { delay(10_000); gateTimedOut = true }
                val gateOpen = gateTimedOut ||
                    (s.anime365Resolved && s.userRateChecked && (s.anime365SeriesId == null || !episodesLoading))

                if (!gateOpen) {
                    TitleGate(s.anime.image.originalUrl, animeTitle, backLabel, onBack)
                } else {
                    Box(Modifier.fillMaxSize().then(if (pendingWatch) Modifier.blur(16.dp) else Modifier)) {
                        // Планшет — отдельный экран карточки (как на ТВ, сенсорное управление); телефон — прежний.
                        if (rememberIsPhone()) {
                        CompositionLocalProvider(LocalDownloadStates provides rememberDownloadStates(s.anime.id)) {
TitleBody(
                            s = s,
                            hero = hero,
                            backLabel = backLabel,
                            episodes = listEpisodes,
                            poolNumbers = pool.mapTo(HashSet()) { it.number },
                            totalCount = episodes.size,
                            episodesLoading = episodesLoading,
                            watched = effectiveWatched,
                            saved = saved,
                            freeMode = freeMode,
                            selectedType = if (!freeMode) epState.selectedType else null,
                            availableTypes = TranslationType.entries.filter { (epState.typeCounts[it] ?: 0) > 0 },
                            teamCaption = if (freeMode) null else (epState.selectedTeam ?: "Лучший доступный"),
                            teamGroups = if (freeMode) emptyList() else epState.availableTeamGroups,
                            selectedTeam = epState.selectedTeam,
                            sources = if (freeMode) freeState.readySources else emptyList(),
                            selectedSource = freeState.selected,
                            downloadHost = DownloadHost(
                                shikimoriId = s.anime.id, title = animeTitle, posterUrl = s.anime.image.originalUrl,
                                freeMode = freeMode, source = freeState.selected, series = freeState.series,
                                sourceEpisodes = freeState.sourceEpisodes,
                                loadChoices = { ep -> episodesViewModel.loadCardChoices(ep) },
                                currentChoiceId = { episodesViewModel.currentChoiceId(it) },
                            ),
                            onBack = onBack,
                            onWatchClick = { onMainClick() },
                            onPlayEpisode = { play(it) },
                            onTypeSelected = episodesViewModel::selectType,
                            onTeamSelected = episodesViewModel::selectGroup,
                            onSourceSelected = freeViewModel::select,
                            onStatusSelected = viewModel::updateStatus,
                            onRemoveFromList = viewModel::removeFromList,
                            onSetWatched = viewModel::setWatchedEpisodes,
                            onDeleteDownloaded = { deleteDownloadedFor = it },
                            onQuickDownload = { ep, open -> quickDownload(ep) { open() } },
                            loggedIn = loggedIn,
                            characterDetails = characterDetails,
                            personDetails = personDetails,
                            onScore = viewModel::updateScore,
                            onLoadDetails = viewModel::loadDetails,
                            onLoadCharacter = viewModel::loadCharacterDetail,
                            onLoadPerson = viewModel::loadPersonDetail,
                            onOpenTitle = onRelatedClick,
                        )
}
                        } else {
                        CompositionLocalProvider(LocalDownloadStates provides rememberDownloadStates(s.anime.id)) {
TabletTitleBody(
                            s = s,
                            hero = hero,
                            episodes = listEpisodes,
                            poolNumbers = pool.mapTo(HashSet()) { it.number },
                            totalCount = episodes.size,
                            episodesLoading = episodesLoading,
                            watched = effectiveWatched,
                            saved = saved,
                            freeMode = freeMode,
                            selectedType = if (!freeMode) epState.selectedType else null,
                            dubCaption = if (freeMode || episodesLoading) null else tabletTranslationCaption(
                                type = epState.selectedType, hasEpisodes = pool.isNotEmpty(),
                                teamNames = epState.selectedTeamNames, teamKey = epState.selectedTeam,
                                teamsCount = epState.availableTeamGroups.sumOf { it.members.size },
                            ),
                            teamNames = epState.selectedTeamNames,
                            sources = if (freeMode) freeState.readySources else emptyList(),
                            selectedSource = freeState.selected,
                            downloadHost = DownloadHost(
                                shikimoriId = s.anime.id, title = animeTitle, posterUrl = s.anime.image.originalUrl,
                                freeMode = freeMode, source = freeState.selected, series = freeState.series,
                                sourceEpisodes = freeState.sourceEpisodes,
                                loadChoices = { ep -> episodesViewModel.loadCardChoices(ep) },
                                currentChoiceId = { episodesViewModel.currentChoiceId(it) },
                            ),
                            loggedIn = loggedIn,
                            characterDetails = characterDetails,
                            personDetails = personDetails,
                            onBack = onBack,
                            onWatchClick = { onMainClick() },
                            onPlayEpisode = { play(it) },
                            loadDubChoices = { ep -> episodesViewModel.loadCardChoices(ep) },
                            currentChoiceId = { episodesViewModel.currentChoiceId(it) },
                            onApplyChoice = { episodesViewModel.applyCardChoice(it) },
                            onSourceSelected = freeViewModel::select,
                            onStatusSelected = viewModel::updateStatus,
                            onRemoveFromList = viewModel::removeFromList,
                            onSetWatched = viewModel::setWatchedEpisodes,
                            onDeleteDownloaded = { deleteDownloadedFor = it },
                            onQuickDownload = { ep, open -> quickDownload(ep) { open() } },
                            onScore = viewModel::updateScore,
                            onLoadDetails = viewModel::loadDetails,
                            onLoadCharacter = viewModel::loadCharacterDetail,
                            onLoadPerson = viewModel::loadPersonDetail,
                            onOpenTitle = onRelatedClick,
                        )
}
                        }
                    }
                    deleteDownloadedFor?.let { n ->
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = { deleteDownloadedFor = null },
                            title = { Text("Удалить серию $n с устройства?") },
                            text = { Text("Файлы удалятся безвозвратно") },
                            confirmButton = {
                                androidx.compose.material3.TextButton(onClick = {
                                    doneEpisodes.filter { it.episode == n }.forEach { dlViewModel.delete(it.id) }
                                    deleteDownloadedFor = null
                                }) { Text("Удалить") }
                            },
                            dismissButton = { androidx.compose.material3.TextButton(onClick = { deleteDownloadedFor = null }) { Text("Отмена") } },
                        )
                    }
                    if (pendingWatch) {
                        Box(
                            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).adClickable(pressedScale = 1f) { pendingWatch = false },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = Color.White)
                                Text("Ищем серию…", color = Color.White, style = PhText.Heading, modifier = Modifier.padding(top = Ph.Lg))
                                Text("Нажмите, чтобы отменить", color = OnHeroMuted, style = PhText.Meta, modifier = Modifier.padding(top = Ph.Xs))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Экран ожидания, пока готовятся серии: постер, название и индикатор. */
@Composable
private fun TitleGate(posterUrl: String?, title: String, backLabel: String?, onBack: () -> Unit) {
    Box(Modifier.fillMaxSize().background(HeroDark)) {
        BackRow(backLabel, onBack, Modifier.statusBarsPadding())
        Column(Modifier.align(Alignment.Center).padding(Ph.Xl), horizontalAlignment = Alignment.CenterHorizontally) {
            if (posterUrl != null || title.isNotEmpty()) {
                PhonePosterImage(
                    url = posterUrl, contentDescription = title, fallbackLabel = title,
                    modifier = Modifier.size(120.dp, 170.dp).clip(RoundedCornerShape(Ph.RadiusLg)),
                )
                Text(title, color = OnHero, style = PhText.Heading, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Ph.Lg))
            }
            CircularProgressIndicator(Modifier.padding(top = Ph.Lg).size(28.dp), color = AppPalette.greenBright, strokeWidth = 3.dp)
        }
    }
}

// ─────────────────────────────── Тело: шапка + вкладки ───────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TitleBody(
    s: DetailState.Success,
    hero: HeroWatch,
    backLabel: String?,
    episodes: List<EpisodeWithTranslations>,
    poolNumbers: Set<Int>,
    totalCount: Int,
    episodesLoading: Boolean,
    watched: Int,
    saved: SavedPosition?,
    freeMode: Boolean,
    selectedType: TranslationType?,
    availableTypes: List<TranslationType>,
    teamCaption: String?,
    teamGroups: List<com.techlads.composetv.features.episodes.TeamGroup>,
    selectedTeam: String?,
    sources: List<SourceId>,
    selectedSource: SourceId?,
    downloadHost: DownloadHost,
    onBack: () -> Unit,
    onWatchClick: () -> Unit,
    onPlayEpisode: (EpisodeWithTranslations) -> Unit,
    onTypeSelected: (TranslationType) -> Unit,
    onTeamSelected: (String?, Set<String>) -> Unit,
    onSourceSelected: (SourceId) -> Unit,
    onStatusSelected: (ShikimoriRateStatus) -> Unit,
    onRemoveFromList: () -> Unit,
    onSetWatched: (Int) -> Unit,
    /** Удалить скачанную серию (вызывающий спрашивает подтверждение). */
    onDeleteDownloaded: (Int) -> Unit = {},
    /** «Скачать»: быстрый путь; второй параметр открывает окно выбора, если быстрый путь невозможен. */
    onQuickDownload: (EpisodeWithTranslations, () -> Unit) -> Unit = { _, open -> open() },
    loggedIn: Boolean,
    characterDetails: Map<Int, com.techlads.composetv.data.model.ShikimoriCharacterDetail?>,
    personDetails: Map<Int, com.techlads.composetv.data.model.ShikimoriPersonDetail?>,
    onScore: (Int) -> Unit,
    onLoadDetails: () -> Unit,
    onLoadCharacter: (Int) -> Unit,
    onLoadPerson: (Int) -> Unit,
    onOpenTitle: (Int) -> Unit,
) {
    val anime = s.anime
    val context = LocalContext.current
    val missing = LocalMissingFeatureHandler.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    // Планшет: серии плитками в несколько колонок (с учётом боковой панели), телефон — строки.
    val cfg = LocalConfiguration.current
    val tileColumns = if (cfg.smallestScreenWidthDp >= 600) ((cfg.screenWidthDp - PhRailWidth.value.toInt() - 32) / 240).coerceIn(2, 5) else 1

    var tab by rememberSaveable { mutableStateOf(0) } // 0 — Серии, 1 — Подробнее
    var menuEpisode by remember { mutableStateOf<EpisodeWithTranslations?>(null) }
    var downloadFor by remember { mutableStateOf<List<EpisodeWithTranslations>?>(null) }
    var showStatus by remember { mutableStateOf(false) }
    var showTeams by remember { mutableStateOf(false) }
    var showSources by remember { mutableStateOf(false) }
    var openPersonId by remember { mutableStateOf<Int?>(null) }
    var openCharacterId by remember { mutableStateOf<Int?>(null) }
    var galleryIndex by remember { mutableStateOf<Int?>(null) }
    var showPoster by remember { mutableStateOf(false) }
    // Режим выбора серий («Выбрать» → отметки на плитках и панель действий); номера выбранных серий.
    var selectMode by rememberSaveable { mutableStateOf(false) }
    var selectedNumbers by rememberSaveable { mutableStateOf<List<Int>>(emptyList()) }
    val selectedSet = remember(selectedNumbers) { selectedNumbers.toSet() }
    fun exitSelect() { selectMode = false; selectedNumbers = emptyList() }
    // «Назад» сначала выходит из выбора, потом (на «Подробнее») возвращает на «Серии».
    androidx.activity.compose.BackHandler(enabled = selectMode) { exitSelect() }

    // С «Подробнее» системная «Назад» возвращает на «Серии», а не уходит с экрана.
    androidx.activity.compose.BackHandler(enabled = tab == 1) { tab = 0 }
    // Вкладка открывается сверху; детали (роли, кадры, связанные, похожие) грузятся только при первом входе.
    LaunchedEffect(tab) {
        if (tab != 0) exitSelect()
        listState.scrollToItem(0)
        if (tab == 1) onLoadDetails()
    }

    // Диапазоны по 100 серий: границы по реально существующим номерам (1101–1182, а не 1101–1200).
    val bounds = remember(episodes) {
        episodes.groupBy { (it.number - 1).coerceAtLeast(0) / RANGE_SIZE }
            .mapValues { (_, list) -> list.minOf { it.number } to list.maxOf { it.number } }
    }
    val ranges = remember(bounds) { bounds.keys.sorted() }
    // «Следующая» — по пулу выбранного типа, как и кнопка «Дальше»; серии с запасным переводом её не занимают.
    val nextNumber = remember(episodes.size, watched, poolNumbers) {
        episodes.firstOrNull { it.number > watched && it.number in poolNumbers }?.number
    }
    val teamNames = remember(teamGroups, selectedTeam) {
        teamGroups.firstOrNull { it.key == selectedTeam }?.memberNames.orEmpty()
    }
    val target = remember(episodes, watched, hero.focusNumber) {
        hero.focusNumber?.takeIf { n -> episodes.any { it.number == n } }
            ?: nextNumber ?: episodes.lastOrNull { it.number <= watched }?.number ?: episodes.firstOrNull()?.number ?: 1
    }
    var selectedRange by remember { mutableStateOf<Int?>(null) }
    val activeRange = if (ranges.isEmpty()) 0 else (selectedRange ?: ((target - 1).coerceAtLeast(0) / RANGE_SIZE)).let { if (it in ranges) it else ranges.last() }
    val visible = remember(episodes, activeRange) { episodes.filter { (it.number - 1).coerceAtLeast(0) / RANGE_SIZE == activeRange } }
    val anyTranslations = remember(episodes) { episodes.any { it.translationsByType.isNotEmpty() } }

    Box(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize(), state = listState) {
        item(key = "hero") {
            if (tab == 0) {
                TitleHero(
                    s = s, hero = hero, watched = watched, backLabel = backLabel,
                    onBack = onBack, onWatchClick = onWatchClick, onStatusClick = { showStatus = true },
                    onPosterClick = { showPoster = true },
                )
            } else {
                // На «Подробнее» шапка сворачивается: только «Назад · название» и заголовок.
                CompactHeader(anime.displayName, onBack = { tab = 0 })
            }
        }
        stickyHeader(key = "tabs") {
            TitleTabs(selected = tab, episodesCount = totalCount) { index ->
                val same = index == tab
                tab = index
                if (index == 0 && same) {
                    // Повторный тап по «Серии» — к серии, на которой остановился.
                    val pos = visible.indexOfFirst { it.number == nextNumber }.coerceAtLeast(0)
                    val head = 1 + (if (ranges.size > 1) 1 else 0) + (if (availableTypes.isNotEmpty() || sources.size > 1) 1 else 0)
                    scope.launch { listState.animateScrollToItem(index = 1 + head + pos) }
                }
            }
        }

        if (tab == 0) {
            episodesTab(
                s = s, freeMode = freeMode, episodes = visible, episodesLoading = episodesLoading, totalCount = totalCount,
                ranges = ranges, bounds = bounds, activeRange = activeRange, onRange = { selectedRange = it },
                watched = watched, nextNumber = nextNumber, saved = saved, selectedType = selectedType,
                anyTranslations = anyTranslations, availableTypes = availableTypes, teamCaption = teamCaption,
                teamNames = teamNames, hasTeams = teamGroups.isNotEmpty(), sources = sources, selectedSource = selectedSource,
                onTypeSelected = onTypeSelected, onTeams = { showTeams = true }, onSources = { showSources = true },
                onPlay = onPlayEpisode, onMenu = { menuEpisode = it },
                selectMode = selectMode, selected = selectedSet,
                tileColumns = tileColumns,
                onToggleSelectMode = { if (selectMode) exitSelect() else selectMode = true },
                onToggleSelect = { ep -> selectedNumbers = if (ep.number in selectedSet) selectedNumbers - ep.number else selectedNumbers + ep.number },
            )
        } else {
            val keys = detailsKeys(s)
            detailsTab(
                s = s, loggedIn = loggedIn,
                actions = DetailsActions(
                    onPerson = { id -> onLoadPerson(id); openPersonId = id },
                    onCharacter = { id -> onLoadCharacter(id); openCharacterId = id },
                    onShot = { galleryIndex = it },
                    onOpenTitle = onOpenTitle,
                    onScore = onScore,
                    onRetry = onLoadDetails,
                    // До блока: герой/шапка (0) и вкладки (1) стоят перед ним.
                    onJump = { key -> keys.indexOf(key).takeIf { it >= 0 }?.let { scope.launch { listState.animateScrollToItem(2 + it) } } },
                ),
            )
        }
        // В режиме выбора внизу остаётся место под панель, чтобы она не закрывала последние серии.
        item(key = "end") { Spacer(Modifier.height(if (selectMode) 220.dp else Ph.Xl)) }
    }
    if (selectMode && tab == 0) {
        SelectionPanel(
            count = selectedSet.size,
            onAll = { selectedNumbers = episodes.map { it.number } },
            onUnwatched = { selectedNumbers = episodes.filter { it.number > watched }.map { it.number } },
            onReset = { selectedNumbers = emptyList() },
            onDownload = {
                val picked = episodes.filter { it.number in selectedSet }.sortedBy { it.number }
                if (picked.isNotEmpty()) downloadFor = picked
            },
            onCancel = { exitSelect() },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
    }

    if (showStatus) {
        ADSheet(onDismiss = { showStatus = false }, containerColor = AppPalette.surface) {
            val current = anime.userRate?.status?.let { ShikimoriRateStatus.fromApiValue(it) }
            Column(Modifier.padding(bottom = Ph.Xl)) {
                Text(
                    if (current != null) "Изменить статус" else "Добавить в список",
                    color = AppPalette.textPrimary, style = PhText.Heading, modifier = Modifier.padding(horizontal = Ph.Lg, vertical = Ph.Sm),
                )
                ShikimoriRateStatus.entries.forEach { status ->
                    val (label, color) = rateStyle(status)
                    SheetRow(label, selected = status == current, dot = color) { showStatus = false; onStatusSelected(status) }
                }
                if (anime.userRate != null) {
                    SheetRow("Удалить из списка", icon = Icons.Rounded.Delete, danger = true) { showStatus = false; onRemoveFromList() }
                }
            }
        }
    }

    if (showTeams) {
        ADSheet(onDismiss = { showTeams = false }, containerColor = AppPalette.surface) {
            val total = totalCount
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = Ph.Xl)) {
                Text("Переводчик", color = AppPalette.textPrimary, style = PhText.Heading, modifier = Modifier.padding(horizontal = Ph.Lg, vertical = Ph.Sm))
                SheetRow("Лучший доступный", selected = selectedTeam == null) { showTeams = false; onTeamSelected(null, emptySet()) }
                teamGroups.forEach { group ->
                    val label = if (group.isGroup) "${group.key} (${group.members.size})" else group.key
                    val coverage = group.bestCoverage
                    val sub = if (coverage != com.techlads.composetv.features.episodes.EpisodesViewModel.UNKNOWN_COVERAGE && total > 0 && coverage < total) "$coverage/$total серий" else null
                    SheetRow(label, sub = sub, selected = selectedTeam == group.key) { showTeams = false; onTeamSelected(group.key, group.memberNames) }
                }
            }
        }
    }

    if (showSources) {
        ADSheet(onDismiss = { showSources = false }, containerColor = AppPalette.surface) {
            Column(Modifier.padding(bottom = Ph.Xl)) {
                Text("Источник", color = AppPalette.textPrimary, style = PhText.Heading, modifier = Modifier.padding(horizontal = Ph.Lg, vertical = Ph.Sm))
                sources.forEach { source ->
                    SheetRow(source.displayName, selected = source == selectedSource) { showSources = false; onSourceSelected(source) }
                }
            }
        }
    }

    menuEpisode?.let { ep ->
        ADSheet(onDismiss = { menuEpisode = null }, containerColor = AppPalette.surface) {
            Column(Modifier.padding(bottom = Ph.Xl)) {
                Text("Серия ${ep.number}", color = AppPalette.textPrimary, style = PhText.Heading, modifier = Modifier.padding(horizontal = Ph.Lg, vertical = Ph.Sm))
                // Прогресс хранится числом (как в Shikimori): отметка идёт по порядку, поэтому строка одна и зависит от места серии.
                val n = ep.number
                val nextAfterWatched = watched + 1
                val offlineCard = s.fromSnapshot
                val isDone = LocalDownloadStates.current[n] == ADDownloadState.DONE
                // Без сети отметки прогресса уйти не могут (Shikimori): остаётся только управление скачанным.
                if (!offlineCard) when {
                    n <= watched -> SheetRow(
                        "Снять отметку", sub = "Серия $n и все после неё станут непросмотренными", icon = Icons.Rounded.Close,
                    ) {
                        onSetWatched(n - 1)
                        Toast.makeText(context, "Отметка снята с серии $n", Toast.LENGTH_SHORT).show()
                        menuEpisode = null
                    }
                    n == watched + 1 -> SheetRow("Отметить просмотренной", icon = Icons.Rounded.Check) {
                        onSetWatched(n)
                        Toast.makeText(context, "Серия $n отмечена просмотренной", Toast.LENGTH_SHORT).show()
                        menuEpisode = null
                    }
                    else -> SheetRow(
                        "Отметить все до этой", sub = "Серии $nextAfterWatched–$n будут отмечены просмотренными", icon = Icons.Rounded.DoneAll,
                    ) {
                        onSetWatched(n)
                        Toast.makeText(context, "Отмечены серии до $n", Toast.LENGTH_SHORT).show()
                        menuEpisode = null
                    }
                }
                if (isDone) SheetRow("Удалить с устройства", icon = Icons.Rounded.Close) {
                    menuEpisode = null
                    onDeleteDownloaded(n)
                } else if (!offlineCard) {
                    SheetRow("Скачать", icon = Icons.Rounded.GetApp) {
                        menuEpisode = null
                        onQuickDownload(ep) { downloadFor = listOf(ep) }
                    }
                    SheetRow("Скачать с выбором озвучки…", icon = Icons.Rounded.GetApp) {
                        menuEpisode = null
                        downloadFor = listOf(ep)
                    }
                }
                if (!offlineCard) {
                    val states = LocalDownloadStates.current
                    fun notYet(e: EpisodeWithTranslations) = states[e.number].let { it == null || it == ADDownloadState.NONE || it == ADDownloadState.ERROR }
                    val bulkNext = episodes.filter { it.number >= n && notYet(it) }.sortedBy { it.number }.take(5)
                    val bulkUnwatched = episodes.filter { it.number > watched && notYet(it) }.sortedBy { it.number }
                    if (bulkNext.size > 1) SheetRow("Скачать эту и следующие ${bulkNext.size}", icon = Icons.Rounded.GetApp) {
                        menuEpisode = null
                        downloadFor = bulkNext
                    }
                    if (bulkUnwatched.size > 1) SheetRow("Скачать все непросмотренные (${bulkUnwatched.size})", icon = Icons.Rounded.GetApp) {
                        menuEpisode = null
                        downloadFor = bulkUnwatched
                    }
                }
            }
        }
    }

    downloadFor?.let { list ->
        DownloadSheet(episodes = list, host = downloadHost, onDismiss = { downloadFor = null; exitSelect() })
    }

    openPersonId?.let { id ->
        val role = s.roles.firstOrNull { it.person?.id == id }
        if (role?.person != null) {
            PersonDialog(
                person = role.person!!, roleLabel = role.primaryRole, detail = personDetails[id],
                onOpenTitle = { openPersonId = null; onOpenTitle(it) }, onDismiss = { openPersonId = null },
            )
        }
    }
    openCharacterId?.let { id ->
        val role = s.roles.firstOrNull { it.character?.id == id }
        if (role?.character != null) {
            CharacterDialog(
                character = role.character!!, roleLabel = role.primaryRole, detail = characterDetails[id],
                onOpenTitle = { openCharacterId = null; onOpenTitle(it) }, onDismiss = { openCharacterId = null },
            )
        }
    }
    galleryIndex?.let { i -> ScreenshotGallery(s.screenshots, i) { galleryIndex = null } }
    if (showPoster) PosterViewer(anime.image.originalUrl, anime.displayName) { showPoster = false }
}

// ─────────────────────────────── Шапка ───────────────────────────────

@Composable
private fun BackRow(
    backLabel: String?, onBack: () -> Unit, modifier: Modifier = Modifier,
    ink: Color = OnHero, muted: Color = OnHeroMuted,
) {
    Row(
        modifier.height(Ph.Touch).adClickable(onClick = onBack).padding(horizontal = Ph.Md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.ArrowBack, "Назад", tint = ink, modifier = Modifier.size(20.dp))
        Text("Назад", color = ink, style = PhText.Body, modifier = Modifier.padding(start = Ph.Sm))
        if (!backLabel.isNullOrBlank()) Text("· $backLabel", color = muted, style = PhText.Body, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = Ph.Sm))
    }
}

/** Свёрнутая шапка вкладки «Подробнее»: «‹ Назад · название» и крупный заголовок на светлом фоне. */
@Composable
private fun CompactHeader(title: String, onBack: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(AppPalette.bg).statusBarsPadding()) {
        BackRow(title, onBack, ink = AppPalette.textPrimary, muted = AppPalette.textSecondary)
        Text(
            title, color = AppPalette.textPrimary, style = PhText.Title,
            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = Ph.Lg, vertical = Ph.Sm),
        )
    }
}

@Composable
private fun TitleHero(
    s: DetailState.Success,
    hero: HeroWatch,
    watched: Int,
    backLabel: String?,
    onBack: () -> Unit,
    onWatchClick: () -> Unit,
    onStatusClick: () -> Unit,
    onPosterClick: () -> Unit,
) {
    val anime = s.anime
    val tablet = !rememberIsPhone()
    Box(Modifier.fillMaxWidth().background(HeroDark)) {
        // Размытый постер под тёмной вуалью: на API < 31 blur не действует, остаётся просто затемнённая картинка.
        PhonePosterImage(
            url = anime.image.originalUrl, contentDescription = null, fallbackLabel = "",
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize().blur(28.dp).alpha(0.4f),
        )
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(HeroLift.copy(alpha = 0.55f), HeroDark))))

        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(bottom = Ph.Lg)) {
            BackRow(backLabel, onBack)
            Row(Modifier.fillMaxWidth().padding(horizontal = Ph.Lg, vertical = Ph.Sm)) {
                PhonePosterImage(
                    url = anime.image.originalUrl, contentDescription = anime.displayName, fallbackLabel = anime.displayName,
                    modifier = Modifier.size(if (tablet) 150.dp else 112.dp, if (tablet) 216.dp else 160.dp).clip(RoundedCornerShape(Ph.RadiusLg)).border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(Ph.RadiusLg)).adClickable(onClick = onPosterClick),
                )
                Column(Modifier.weight(1f).padding(start = Ph.Lg)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val kind = kindName(anime.kind)
                        if (kind.isNotEmpty()) {
                            Text(
                                kind, color = OnHero, style = PhText.Meta,
                                modifier = Modifier.border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(Ph.RadiusSm)).padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                        val meta = listOf(anime.airedOn?.take(4).orEmpty(), statusLabel(anime.status)).filter { it.isNotEmpty() }
                        if (meta.isNotEmpty()) Text(meta.joinToString(" · "), color = OnHero, style = PhText.Meta, modifier = Modifier.padding(start = Ph.Sm))
                    }
                    Text(
                        anime.displayName, color = OnHero, style = PhText.Title.copy(fontSize = if (tablet) 30.sp else 22.sp, lineHeight = if (tablet) 36.sp else 28.sp),
                        maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Ph.Sm),
                    )
                    if (anime.name.isNotBlank() && anime.name != anime.displayName) {
                        Text(anime.name, color = OnHeroMuted, style = PhText.Meta, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Ph.Xs))
                    }
                    if ((anime.scoreValue ?: 0.0) > 0.0) {
                        Text(
                            "★ ${anime.score}", color = Color.White, style = PhText.Button,
                            modifier = Modifier.padding(top = Ph.Md).clip(RoundedCornerShape(Ph.RadiusSm)).background(AppPalette.warm).padding(horizontal = Ph.Sm, vertical = 2.dp),
                        )
                    }
                    // «Просмотрено 35 из 70» с полоской — как на ПК.
                    ADWatchedChip(watched, anime.episodes, PhText.Meta, Modifier.padding(top = Ph.Sm))
                }
            }
            val genres = anime.genres.joinToString(" · ") { it.russian.ifBlank { it.name } }
            if (genres.isNotEmpty()) {
                Text(genres, color = OnHeroMuted, style = PhText.Meta, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = Ph.Lg, vertical = Ph.Sm))
            }

            // Главная кнопка: зелёная, когда есть что смотреть; приглушённая — «Пересмотреть», «Ждём серию», «Нет серий».
            val muted = hero.secondary || hero.action == HeroAction.DISABLED
            val mainButton: @Composable (Modifier) -> Unit = { m ->
                Row(
                    m.clip(RoundedCornerShape(Ph.RadiusLg))
                        .background(if (muted) Color(0x26FFFFFF) else AppPalette.greenPrimary)
                        .adClickable(onClick = onWatchClick),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (hero.action == HeroAction.PLAY) Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(20.dp).padding(end = 0.dp))
                    Text(hero.text, color = Color.White, style = PhText.Heading.copy(fontSize = 15.sp), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = if (hero.action == HeroAction.PLAY) Ph.Sm else 0.dp, end = if (tablet) Ph.Md else 0.dp))
                }
            }

            // Статус в списке Shikimori.
            val rate = anime.userRate?.status?.let { ShikimoriRateStatus.fromApiValue(it) }
            val statusButton: @Composable (Modifier) -> Unit = { m ->
                Row(
                    m.clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.greenTint).adClickable(onClick = onStatusClick),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (rate != null) Icon(Icons.Rounded.Check, null, tint = AppPalette.greenPrimary, modifier = Modifier.size(18.dp))
                    Text(
                        rate?.let { rateStyle(it).first } ?: "Добавить в список", color = AppPalette.greenPrimary, style = PhText.Button.copy(fontSize = 14.sp),
                        modifier = Modifier.padding(horizontal = Ph.Sm),
                    )
                    Icon(Icons.Rounded.ExpandMore, null, tint = AppPalette.greenPrimary, modifier = Modifier.size(18.dp))
                }
            }
            if (tablet) {
                // Планшет: кнопки рядом и не на всю ширину.
                Row(Modifier.padding(horizontal = Ph.Lg, vertical = Ph.Sm), horizontalArrangement = Arrangement.spacedBy(Ph.Sm)) {
                    mainButton(Modifier.widthIn(min = 220.dp).height(Ph.Touch))
                    statusButton(Modifier.widthIn(min = 180.dp).height(Ph.Touch).padding(horizontal = Ph.Md))
                }
            } else {
                mainButton(Modifier.padding(horizontal = Ph.Lg, vertical = Ph.Sm).fillMaxWidth().height(Ph.Touch))
                statusButton(Modifier.padding(horizontal = Ph.Lg).fillMaxWidth().height(Ph.Touch))
            }
        }
    }
}

@Composable
private fun TitleTabs(selected: Int, episodesCount: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().background(AppPalette.bg)) {
        Row(Modifier.fillMaxWidth()) {
            listOf(if (episodesCount > 0) "Серии · $episodesCount" else "Серии", "Подробнее").forEachIndexed { i, label ->
                val on = i == selected
                Column(Modifier.weight(1f).height(Ph.Touch).adClickable(pressedScale = 1f) { onSelect(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(label, color = if (on) AppPalette.greenPrimary else AppPalette.textPrimary, style = PhText.Heading.copy(fontSize = 15.sp))
                    }
                    Box(Modifier.fillMaxWidth().height(2.dp).background(if (on) AppPalette.greenPrimary else Color.Transparent))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(AppPalette.line))
    }
}

// ─────────────────────────────── Вкладка «Серии» ───────────────────────────────

private fun LazyListScope.episodesTab(
    s: DetailState.Success,
    freeMode: Boolean,
    episodes: List<EpisodeWithTranslations>,
    episodesLoading: Boolean,
    totalCount: Int,
    ranges: List<Int>,
    bounds: Map<Int, Pair<Int, Int>>,
    activeRange: Int,
    onRange: (Int) -> Unit,
    watched: Int,
    nextNumber: Int?,
    saved: SavedPosition?,
    selectedType: TranslationType?,
    anyTranslations: Boolean,
    availableTypes: List<TranslationType>,
    teamCaption: String?,
    teamNames: Set<String>,
    hasTeams: Boolean,
    sources: List<SourceId>,
    selectedSource: SourceId?,
    onTypeSelected: (TranslationType) -> Unit,
    onTeams: () -> Unit,
    onSources: () -> Unit,
    onPlay: (EpisodeWithTranslations) -> Unit,
    onMenu: (EpisodeWithTranslations) -> Unit,
    selectMode: Boolean,
    selected: Set<Int>,
    onToggleSelectMode: () -> Unit,
    onToggleSelect: (EpisodeWithTranslations) -> Unit,
    tileColumns: Int = 1,
) {
    if (s.anime365SeriesId == null && !s.fromSnapshot) {
        item(key = "no-series") { Note(if (freeMode) "Нет в бесплатных источниках" else "На Anime365 этого тайтла пока нет") }
        return
    }

    // Озвучка / сабы (Anime365) или источник (бесплатные): один ряд над списком.
    if (availableTypes.isNotEmpty() || sources.size > 1 || episodes.isNotEmpty()) {
        item(key = "filters") {
            Column(Modifier.fillMaxWidth().widthIn(max = if (tileColumns > 1) 640.dp else Dp.Unspecified).padding(horizontal = Ph.Lg).padding(top = Ph.Md), verticalArrangement = Arrangement.spacedBy(Ph.Sm)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Ph.Sm)) {
                if (availableTypes.isNotEmpty() && selectedType != null) {
                    // Тип перевода выпадающим меню: сегмент со всеми типами в ряд не помещался в ширину телефона.
                    var typeMenu by remember { mutableStateOf(false) }
                    Box(Modifier.weight(1f)) {
                        PickerChip("Перевод: ${selectedType.segmentLabel()}", { typeMenu = true }, Modifier.fillMaxWidth(), fill = true)
                        DropdownMenu(expanded = typeMenu, onDismissRequest = { typeMenu = false }) {
                            availableTypes.forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(type.segmentLabel(), style = PhText.Body) },
                                    onClick = { typeMenu = false; onTypeSelected(type) },
                                    trailingIcon = if (type == selectedType) {
                                        { Icon(Icons.Rounded.Check, null, tint = AppPalette.greenPrimary) }
                                    } else null,
                                )
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (episodes.isNotEmpty() && !s.fromSnapshot) {
                    val shape = RoundedCornerShape(Ph.RadiusLg)
                    Row(
                        Modifier.height(Ph.ButtonHeight).clip(shape)
                            .background(if (selectMode) AppPalette.greenTint else AppPalette.surface)
                            .border(1.dp, AppPalette.line, shape)
                            .adClickable(onClick = onToggleSelectMode).padding(horizontal = Ph.Md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.DoneAll, null, tint = AppPalette.textSecondary, modifier = Modifier.size(16.dp))
                        Text(if (selectMode) "Готово" else "Выбрать", color = AppPalette.textPrimary, style = PhText.Button, maxLines = 1, modifier = Modifier.padding(start = Ph.Sm))
                    }
                }
              }
                if (hasTeams && teamCaption != null) {
                    PickerChip("Переводчик: $teamCaption", onTeams)
                }
                if (sources.size > 1) {
                    PickerChip("Источник: ${selectedSource?.displayName ?: "—"}", onSources)
                }
            }
        }
    }

    if (ranges.size > 1) {
        item(key = "ranges") {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Ph.Lg, vertical = Ph.Md),
                horizontalArrangement = Arrangement.spacedBy(Ph.Sm),
            ) {
                ranges.forEach { r ->
                    val (from, to) = bounds[r] ?: (r * RANGE_SIZE + 1 to (r + 1) * RANGE_SIZE)
                    val on = r == activeRange
                    Box(
                        Modifier.height(Ph.ButtonHeight).clip(RoundedCornerShape(Ph.RadiusLg))
                            .background(if (on) AppPalette.greenTint else AppPalette.surface)
                            .border(1.dp, AppPalette.line, RoundedCornerShape(Ph.RadiusLg))
                            .adClickable(pressedScale = 1f) { onRange(r) }.padding(horizontal = Ph.Lg),
                        contentAlignment = Alignment.Center,
                    ) { Text("$from–$to", color = AppPalette.textPrimary, style = PhText.Button) }
                }
            }
        }
    }

    when {
        episodes.isEmpty() && episodesLoading -> items(4, key = { "sk$it" }) { EpisodeSkeleton() }
        episodes.isEmpty() -> item(key = "no-eps") {
            Note(if (totalCount > 0) "Нет серий с этим типом перевода" else "Серий пока нет")
        }
        else -> {
            // Одна серия: плитка с подписью (планшет) или строка (телефон).
            val episodeView: @Composable (EpisodeWithTranslations) -> Unit = { ep ->
                val dub = selectedType?.let { episodeDub(ep, it, teamNames) }
                val quality = dub?.height?.takeIf { it > 0 }?.let { "${it}p" }
                val progress = saved?.takeIf { it.episode == ep.number && !it.completed && it.durationMs > 0 }
                    ?.let { it.positionMs.toFloat() / it.durationMs }
                val common = EpisodeView(
                    watched = ep.number <= watched, isNext = ep.number == nextNumber, quality = quality, dub = dub, progress = progress,
                    dim = anyTranslations && ep.translationsByType.isEmpty(), selectMode = selectMode, selected = ep.number in selected,
                )
                val click = { if (selectMode) onToggleSelect(ep) else onPlay(ep) }
                val menu = { if (selectMode) onToggleSelect(ep) else onMenu(ep) }
                if (tileColumns > 1) EpisodeTile(ep, common, click, menu)
                else EpisodeRow(ep, common.watched, common.isNext, common.quality, common.dub, common.progress, common.dim, common.selectMode, common.selected, click, menu)
            }
            if (tileColumns > 1) {
                items(episodes.chunked(tileColumns), key = { it.first().episodeId }) { rowEpisodes ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = Ph.Lg, vertical = Ph.Sm), horizontalArrangement = Arrangement.spacedBy(Ph.Md)) {
                        rowEpisodes.forEach { ep -> Box(Modifier.weight(1f)) { episodeView(ep) } }
                        repeat(tileColumns - rowEpisodes.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            } else {
                items(episodes, key = { it.episodeId }) { ep -> episodeView(ep) }
            }
        }
    }
}

@Composable
private fun PickerChip(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, fill: Boolean = false) {
    val shape = RoundedCornerShape(Ph.RadiusLg)
    Row(
        modifier.clip(shape).background(AppPalette.surface).border(1.dp, AppPalette.line, shape)
            .adClickable(onClick = onClick).padding(start = Ph.Md, end = Ph.Sm).height(Ph.ButtonHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = AppPalette.textPrimary, style = PhText.Button, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = fill))
        Icon(Icons.Rounded.ExpandMore, null, tint = AppPalette.textSecondary, modifier = Modifier.padding(start = Ph.Xs).size(18.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EpisodeRow(
    ep: EpisodeWithTranslations,
    watched: Boolean,
    isNext: Boolean,
    quality: String?,
    dub: EpisodeDub?,
    progress: Float?,
    dim: Boolean,
    selectMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onMenu: () -> Unit,
) {
    val tile = RoundedCornerShape(Ph.RadiusSm)
    Row(
        Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onMenu).padding(horizontal = Ph.Lg, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.width(128.dp).aspectRatio(16f / 9f).alpha(if (dim) 0.6f else if (watched) 0.7f else 1f).clip(tile)
                .background(Brush.linearGradient(listOf(ADColors.epTileFrom, ADColors.epTileTo))),
        ) {
            Text(
                "${ep.number}".padStart(2, '0'), color = ADColors.epTileInk,
                style = PhText.Title.copy(fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold),
                modifier = Modifier.align(Alignment.Center), maxLines = 1,
            )
            if (selectMode) {
                // Отметка выбора в углу плитки: зелёная с галочкой или пустая рамка.
                Box(
                    Modifier.align(Alignment.TopStart).padding(Ph.Sm).size(22.dp).clip(RoundedCornerShape(Ph.Xs))
                        .background(if (selected) AppPalette.greenPrimary else Color(0x66FFFFFF))
                        .border(1.5.dp, if (selected) AppPalette.greenPrimary else Color.White, RoundedCornerShape(Ph.Xs)),
                    contentAlignment = Alignment.Center,
                ) { if (selected) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
            } else if (isNext) {
                Text(
                    "Следующая", color = AppPalette.statusDone, style = PhText.Nav, maxLines = 1,
                    modifier = Modifier.align(Alignment.TopStart).padding(Ph.Sm).clip(RoundedCornerShape(Ph.Xs)).background(AppPalette.greenTint).padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            // Просмотренную серию видно сразу: зелёный значок в углу плитки и приглушённая плитка.
            // Непросмотренные без значка, чтобы список не выглядел «всё просмотрено».
            if (watched && !selectMode) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(Ph.Xs).size(18.dp).clip(CircleShape).background(AppPalette.greenPrimary),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(12.dp)) }
            }
            // Состояние загрузки: левее значка «просмотрено», чтобы не перекрывать его.
            DownloadBadge(
                LocalDownloadStates.current[ep.number] ?: ADDownloadState.NONE,
                Modifier.align(Alignment.TopEnd).padding(top = Ph.Xs, end = if (watched && !selectMode) 26.dp else Ph.Xs),
            )
            if (quality != null) {
                Text(
                    quality, color = Color.White, style = PhText.Nav, maxLines = 1,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = Ph.Xs, bottom = 7.dp).clip(RoundedCornerShape(Ph.Xs)).background(ADColors.glass).padding(horizontal = 4.dp, vertical = 1.dp),
                )
            }
            val pr = if (watched) 1f else progress
            if (pr != null && pr > 0f) {
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color(0x33FFFFFF))) {
                    Box(Modifier.fillMaxWidth(pr.coerceIn(0f, 1f)).fillMaxHeight().background(AppPalette.greenPrimary))
                }
            }
            Box(Modifier.matchParentSize().border(1.dp, AppPalette.line, tile))
        }
        Column(Modifier.weight(1f).padding(horizontal = Ph.Md)) {
            Text("Серия ${ep.number}", color = AppPalette.textPrimary, style = PhText.Body.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
            // Озвучка/переводчик этой серии; оранжевым — если выбранного нет и показан запасной вариант.
            if (dub != null) Text(
                dub.label, color = if (dub.warn) AppPalette.warmInk else AppPalette.textSecondary,
                style = PhText.Meta.copy(fontWeight = if (dub.warn) FontWeight.SemiBold else FontWeight.Normal),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            val sub = ep.titleEn.ifBlank { ep.titleJa }
            if (sub.isNotBlank()) Text(sub, color = AppPalette.textSecondary, style = PhText.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val state = when {
                watched -> "Просмотрено"
                (progress ?: 0f) > 0f -> "Недосмотрено"
                dim -> "Нет перевода"
                else -> ""
            }
            if (state.isNotEmpty()) Text(state, color = if (watched) AppPalette.statusDone else AppPalette.textHint, style = PhText.Meta, maxLines = 1, softWrap = false)
        }
        // В режиме выбора кнопки справа убираем: строка целиком переключает отметку.
        if (!selectMode) {
            Box(Modifier.size(Ph.Touch).adClickable(onClick = onMenu), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.MoreVert, "Меню серии", tint = AppPalette.textSecondary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** Состояние серии для отображения (общее для строки и плитки). */
private class EpisodeView(
    val watched: Boolean, val isNext: Boolean, val quality: String?, val dub: EpisodeDub?, val progress: Float?,
    val dim: Boolean, val selectMode: Boolean, val selected: Boolean,
)

/** Плитка серии для планшета: превью с номером, значки поверх, подпись снизу. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EpisodeTile(
    ep: EpisodeWithTranslations,
    v: EpisodeView,
    onClick: () -> Unit,
    onMenu: () -> Unit,
) {
    val tile = RoundedCornerShape(Ph.RadiusLg)
    Column(Modifier.fillMaxWidth().clip(tile).combinedClickable(onClick = onClick, onLongClick = onMenu)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(16f / 9f).alpha(if (v.dim) 0.6f else if (v.watched) 0.7f else 1f).clip(tile)
                .background(Brush.linearGradient(listOf(ADColors.epTileFrom, ADColors.epTileTo))),
        ) {
            Text(
                "${ep.number}".padStart(2, '0'), color = ADColors.epTileInk,
                style = PhText.Title.copy(fontSize = 56.sp, lineHeight = 60.sp, fontWeight = FontWeight.Bold),
                modifier = Modifier.align(Alignment.Center), maxLines = 1,
            )
            if (v.selectMode) {
                Box(
                    Modifier.align(Alignment.TopStart).padding(Ph.Sm).size(22.dp).clip(RoundedCornerShape(Ph.Xs))
                        .background(if (v.selected) AppPalette.greenPrimary else Color(0x66FFFFFF))
                        .border(1.5.dp, if (v.selected) AppPalette.greenPrimary else Color.White, RoundedCornerShape(Ph.Xs)),
                    contentAlignment = Alignment.Center,
                ) { if (v.selected) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
            } else {
                if (v.isNext) {
                    Text(
                        "Следующая", color = AppPalette.statusDone, style = PhText.Nav, maxLines = 1,
                        modifier = Modifier.align(Alignment.TopStart).padding(Ph.Sm).clip(RoundedCornerShape(Ph.Xs)).background(AppPalette.greenTint).padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Row(Modifier.align(Alignment.TopEnd).padding(Ph.Sm), horizontalArrangement = Arrangement.spacedBy(Ph.Xs)) {
                    // Просмотренная серия — зелёный значок; непросмотренные без значка. Отметка — через долгое нажатие / меню.
                    DownloadBadge(LocalDownloadStates.current[ep.number] ?: ADDownloadState.NONE, size = 28.dp)
                    if (v.watched) Box(
                        Modifier.size(28.dp).clip(CircleShape).background(AppPalette.greenPrimary),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.Check, "Просмотрено", tint = Color.White, modifier = Modifier.size(16.dp)) }
                    Box(Modifier.size(28.dp).clip(CircleShape).background(ADColors.glass).adClickable(onClick = onMenu), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.MoreVert, "Меню серии", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
            if (v.quality != null) {
                Text(
                    v.quality, color = Color.White, style = PhText.Nav, maxLines = 1,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(Ph.Sm).clip(RoundedCornerShape(Ph.Xs)).background(ADColors.glass).padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            val pr = if (v.watched) 1f else v.progress
            if (pr != null && pr > 0f) {
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color(0x33FFFFFF))) {
                    Box(Modifier.fillMaxWidth(pr.coerceIn(0f, 1f)).fillMaxHeight().background(AppPalette.greenPrimary))
                }
            }
            Box(Modifier.matchParentSize().border(1.dp, AppPalette.line, tile))
        }
        Row(Modifier.padding(top = Ph.Sm), verticalAlignment = Alignment.CenterVertically) {
            Text("Серия ${ep.number}", color = AppPalette.textPrimary, style = PhText.Body.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, modifier = Modifier.weight(1f))
            val state = when {
                v.watched -> "Просмотрено"
                (v.progress ?: 0f) > 0f -> "Недосмотрено"
                v.dim -> "Нет перевода"
                else -> ""
            }
            if (state.isNotEmpty()) Text(state, color = if (v.watched) AppPalette.statusDone else AppPalette.textHint, style = PhText.Meta, maxLines = 1, softWrap = false)
        }
        // Озвучка/переводчик серии; оранжевым — выбранного нет, показан запасной вариант.
        if (v.dub != null) Text(
            v.dub.label, color = if (v.dub.warn) AppPalette.warmInk else AppPalette.textSecondary,
            style = PhText.Meta.copy(fontWeight = if (v.dub.warn) FontWeight.SemiBold else FontWeight.Normal),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        val sub = ep.titleEn.ifBlank { ep.titleJa }
        if (sub.isNotBlank()) Text(sub, color = AppPalette.textSecondary, style = PhText.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun EpisodeSkeleton() {
    Row(Modifier.fillMaxWidth().padding(horizontal = Ph.Lg, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(128.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(Ph.RadiusSm)).background(AppPalette.surfaceVar))
        Column(Modifier.padding(start = Ph.Md), verticalArrangement = Arrangement.spacedBy(Ph.Sm)) {
            Box(Modifier.size(80.dp, 14.dp).clip(RoundedCornerShape(Ph.Xs)).background(AppPalette.surfaceVar))
            Box(Modifier.size(56.dp, 10.dp).clip(RoundedCornerShape(Ph.Xs)).background(AppPalette.surfaceVar))
        }
    }
}

@Composable
internal fun Note(text: String) {
    Text(text, color = AppPalette.textSecondary, style = PhText.Body, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(Ph.Xl))
}

/**
 * Панель режима выбора. Сверху «Выбрано: N» и справа «Сбросить» (снимает выбор, поэтому стоит рядом со счётчиком),
 * ниже быстрый выбор («Все», «Непросмотренные»), внизу «Скачать N…» и «Отмена». Все кнопки одной высоты.
 */
@Composable
internal fun SelectionPanel(
    count: Int,
    onAll: () -> Unit,
    onUnwatched: () -> Unit,
    onReset: () -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(Ph.RadiusXl)
    Column(
        modifier.fillMaxWidth().padding(Ph.Md).clip(shape).background(AppPalette.surface)
            .border(1.dp, AppPalette.line, shape).adClickable(pressedScale = 1f) {}.padding(Ph.Md),
        verticalArrangement = Arrangement.spacedBy(Ph.Sm),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Выбрано: $count", color = AppPalette.textPrimary, style = PhText.Heading.copy(fontSize = 15.sp), modifier = Modifier.weight(1f))
            Box(
                Modifier.height(Ph.ButtonHeight).clip(RoundedCornerShape(Ph.RadiusLg)).adClickable(enabled = count > 0, onClick = onReset).padding(horizontal = Ph.Md),
                contentAlignment = Alignment.Center,
            ) { Text("Сбросить", color = if (count > 0) AppPalette.greenPrimary else AppPalette.textHint, style = PhText.Button, maxLines = 1) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Ph.Sm)) {
            PanelButton("Все", onAll, Modifier.weight(1f))
            PanelButton("Непросмотренные", onUnwatched, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Ph.Sm)) {
            Box(
                Modifier.weight(1f).height(Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg))
                    .background(if (count > 0) AppPalette.greenPrimary else AppPalette.surfaceVar)
                    .adClickable(enabled = count > 0, onClick = onDownload),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (count > 0) "Скачать $count…" else "Скачать", color = if (count > 0) Color.White else AppPalette.textHint,
                    style = PhText.Button.copy(fontSize = 14.sp), maxLines = 1,
                )
            }
            PanelButton("Отмена", onCancel, Modifier.weight(1f))
        }
    }
}

/** Кнопка с рамкой для панели выбора. */
@Composable
private fun PanelButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(Ph.RadiusLg)
    Box(
        modifier.height(Ph.Touch).clip(shape).border(1.dp, AppPalette.line, shape).adClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = AppPalette.textPrimary, style = PhText.Button, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = Ph.Sm)) }
}

// ─────────────────────────────── Мелочи ───────────────────────────────

@Composable
private fun SolidButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.greenPrimary).adClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = Color.White, style = PhText.Button.copy(fontSize = 14.sp)) }
}

/** Строка списка в нижнем листе: [dot] — цветная точка, [icon] — значок слева, галочка справа у выбранной. */
@Composable
internal fun SheetRow(
    label: String,
    modifier: Modifier = Modifier,
    sub: String? = null,
    selected: Boolean = false,
    dot: Color? = null,
    icon: ImageVector? = null,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val ink = if (danger) AppPalette.red else AppPalette.textPrimary
    Row(
        modifier.fillMaxWidth().defaultMinSize(minHeight = Ph.Touch).adClickable(onClick = onClick).padding(horizontal = Ph.Lg, vertical = Ph.Sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot != null) Box(Modifier.padding(end = Ph.Md).size(10.dp).clip(CircleShape).background(dot))
        if (icon != null) Icon(icon, null, tint = if (danger) AppPalette.red else AppPalette.textSecondary, modifier = Modifier.padding(end = Ph.Md).size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = ink, style = PhText.Body)
            if (sub != null) Text(sub, color = AppPalette.textSecondary, style = PhText.Meta)
        }
        if (selected) Icon(Icons.Rounded.Check, null, tint = AppPalette.greenPrimary, modifier = Modifier.size(20.dp))
    }
}
