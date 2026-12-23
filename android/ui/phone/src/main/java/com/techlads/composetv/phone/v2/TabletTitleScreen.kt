package com.techlads.composetv.phone.v2

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GetApp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.techlads.composetv.data.model.EpisodeWithTranslations
import com.techlads.composetv.data.model.ShikimoriRateStatus
import com.techlads.composetv.data.model.TranslationType
import com.techlads.composetv.features.details.DetailState
import com.techlads.composetv.features.details.HeroAction
import com.techlads.composetv.features.details.HeroWatch
import com.techlads.composetv.features.details.SavedPosition
import com.techlads.composetv.features.player.TranslationChoice
import com.techlads.composetv.phone.theme.PhonePosterImage
import com.techlads.composetv.sources.model.SourceId
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.ui.common.design.ADDownloadState
import com.techlads.composetv.ui.common.design.ADEpisodeTileBody
import com.techlads.composetv.ui.common.design.LocalMissingFeatureHandler
import com.techlads.composetv.ui.common.design.MissingFeature
import com.techlads.composetv.ui.common.design.ADWatchedChip
import com.techlads.composetv.ui.common.design.adClickable
import kotlinx.coroutines.launch

/*
 * Карточка тайтла для ПЛАНШЕТА. Полностью отдельный экран (не подгонка телефонного): перенесена карточка ТВ —
 *   шапка (постер-подложка, «Назад», кнопки «Продолжить» · «Озвучка ▾» · «В списке ▾»),
 *   одна горизонтальная лента серий (плитки ТВ), блоки «О сериале» и «Ваша оценка», кнопка «Детали» → отдельное окно.
 * Управление сенсорное: тап — действие, долгое нажатие на плитке — меню серии, окна — по центру, закрываются тапом по фону.
 * Телефон этот файл не использует: [PhTitleScreen] выбирает экран по [rememberIsPhone].
 * Данные и логика запуска те же (приходят из PhTitleScreen), здесь только отображение и локальные окна.
 */

private val TileWidth = 264.dp
private val TileGap = 16.dp
private val PagePad = 32.dp

/** Подпись выбранного перевода («Озвучка · Shachiburi», «Рус. сабы · 4 команды»): шапка «Серии» и кнопка в герое. */
internal fun tabletTranslationCaption(
    type: TranslationType,
    hasEpisodes: Boolean,
    teamNames: Set<String>,
    teamKey: String?,
    teamsCount: Int,
): String {
    val label = type.segmentLabel()
    return when {
        type == TranslationType.RAW -> label
        !hasEpisodes -> "$label · серий нет"
        teamNames.size == 1 -> "$label · ${teamNames.first()}"
        !teamKey.isNullOrBlank() -> "$label · $teamKey"
        teamsCount > 0 -> "$label · ${tabletTeamsWord(teamsCount)}"
        else -> label
    }
}

private fun tabletTeamsWord(n: Int): String {
    val m10 = n % 10; val m100 = n % 100
    val w = when { m100 in 11..14 -> "команд"; m10 == 1 -> "команда"; m10 in 2..4 -> "команды"; else -> "команд" }
    return "$n $w"
}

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

private val SPOILER_RE = Regex("""\[spoiler(?:=[^\]]*)?](.*?)\[/spoiler]""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
private fun String.noBb(): String = replace(Regex("\\[.*?]"), "")

// ─────────────────────────────── Корень ───────────────────────────────

@OptIn(ExperimentalAnimationApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun TabletTitleBody(
    s: DetailState.Success,
    hero: HeroWatch,
    episodes: List<EpisodeWithTranslations>,
    poolNumbers: Set<Int>,
    totalCount: Int,
    episodesLoading: Boolean,
    watched: Int,
    saved: SavedPosition?,
    freeMode: Boolean,
    selectedType: TranslationType?,
    dubCaption: String?,
    teamNames: Set<String>,
    sources: List<SourceId>,
    selectedSource: SourceId?,
    downloadHost: DownloadHost,
    loggedIn: Boolean,
    characterDetails: Map<Int, com.techlads.composetv.data.model.ShikimoriCharacterDetail?>,
    personDetails: Map<Int, com.techlads.composetv.data.model.ShikimoriPersonDetail?>,
    onBack: () -> Unit,
    onWatchClick: () -> Unit,
    onPlayEpisode: (EpisodeWithTranslations) -> Unit,
    loadDubChoices: suspend (EpisodeWithTranslations) -> List<TranslationChoice>?,
    currentChoiceId: (List<TranslationChoice>) -> Int,
    onApplyChoice: (TranslationChoice) -> Unit,
    onSourceSelected: (SourceId) -> Unit,
    onStatusSelected: (ShikimoriRateStatus) -> Unit,
    onRemoveFromList: () -> Unit,
    onSetWatched: (Int) -> Unit,
    /** Удалить скачанную серию (вызывающий спрашивает подтверждение). */
    onDeleteDownloaded: (Int) -> Unit = {},
    /** «Скачать»: быстрый путь; второй параметр открывает окно выбора, если быстрый путь невозможен. */
    onQuickDownload: (EpisodeWithTranslations, () -> Unit) -> Unit = { _, open -> open() },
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
    val cardState = rememberLazyListState()
    val detailsState = rememberLazyListState()

    var showDetails by rememberSaveable { mutableStateOf(false) }
    var menuEpisode by remember { mutableStateOf<EpisodeWithTranslations?>(null) }
    var downloadFor by remember { mutableStateOf<List<EpisodeWithTranslations>?>(null) }
    var showStatus by remember { mutableStateOf(false) }
    var showScore by remember { mutableStateOf(false) }
    var showFullText by remember { mutableStateOf(false) }
    var showSources by remember { mutableStateOf(false) }
    var showPoster by remember { mutableStateOf(false) }
    var openPersonId by remember { mutableStateOf<Int?>(null) }
    var openCharacterId by remember { mutableStateOf<Int?>(null) }
    var galleryIndex by remember { mutableStateOf<Int?>(null) }

    // Озвучка: список переводов грузится при открытии окна (как на ТВ), выбор запоминается на тайтл.
    var showDub by remember { mutableStateOf(false) }
    var dubChoices by remember { mutableStateOf<List<TranslationChoice>?>(null) }
    var dubFailed by remember { mutableStateOf(false) }
    fun openDub() {
        val ep = episodes.firstOrNull { it.number == hero.targetNumber }
            ?: episodes.firstOrNull { it.number in poolNumbers }
            ?: episodes.firstOrNull() ?: return
        showDub = true; dubFailed = false; dubChoices = null
        scope.launch {
            val loaded = runCatching { loadDubChoices(ep) }.getOrNull()
            if (loaded == null) dubFailed = true else dubChoices = loaded
        }
    }

    // Режим выбора серий («Выбрать»): отметки на плитках и панель действий.
    var selectMode by rememberSaveable { mutableStateOf(false) }
    var selectedNumbers by rememberSaveable { mutableStateOf<List<Int>>(emptyList()) }
    val selectedSet = remember(selectedNumbers) { selectedNumbers.toSet() }
    fun exitSelect() { selectMode = false; selectedNumbers = emptyList() }
    BackHandler(enabled = selectMode) { exitSelect() }
    // Системная «Назад» из «Деталей» возвращает на карточку.
    BackHandler(enabled = showDetails) { showDetails = false }
    LaunchedEffect(showDetails) { if (showDetails) { exitSelect(); onLoadDetails() } }

    // Диапазоны по 100 серий — как на ТВ.
    val bounds = remember(episodes) {
        episodes.groupBy { (it.number - 1).coerceAtLeast(0) / 100 }
            .mapValues { (_, list) -> list.minOf { it.number } to list.maxOf { it.number } }
    }
    val ranges = remember(bounds) { bounds.keys.sorted() }
    val nextNumber = remember(episodes.size, watched, poolNumbers) {
        episodes.firstOrNull { it.number > watched && it.number in poolNumbers }?.number
    }
    val target = remember(episodes, watched, hero.focusNumber) {
        hero.focusNumber?.takeIf { n -> episodes.any { it.number == n } }
            ?: nextNumber ?: episodes.lastOrNull { it.number <= watched }?.number ?: episodes.firstOrNull()?.number ?: 1
    }
    var selectedRange by remember { mutableStateOf<Int?>(null) }
    val activeRange = if (ranges.isEmpty()) 0 else (selectedRange ?: ((target - 1).coerceAtLeast(0) / 100)).let { if (it in ranges) it else ranges.last() }
    val visible = remember(episodes, activeRange) { episodes.filter { (it.number - 1).coerceAtLeast(0) / 100 == activeRange } }

    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = showDetails,
            transitionSpec = {
                if (targetState) slideInVertically(tween(220)) { it } togetherWith slideOutVertically(tween(220)) { -it / 4 }
                else slideInVertically(tween(220)) { -it } togetherWith slideOutVertically(tween(220)) { it / 4 }
            },
            label = "tabletTitlePane",
        ) { details ->
            Box(Modifier.fillMaxSize().background(AppPalette.bg)) {
                if (details) {
                    TabletDetailsPane(
                        s = s, loggedIn = loggedIn, listState = detailsState, onClose = { showDetails = false },
                        onPerson = { id -> onLoadPerson(id); openPersonId = id },
                        onCharacter = { id -> onLoadCharacter(id); openCharacterId = id },
                        onShot = { galleryIndex = it }, onOpenTitle = onOpenTitle, onScore = onScore, onRetry = onLoadDetails,
                    )
                } else {
                    TabletCardPane(
                        s = s, hero = hero, listState = cardState,
                        episodes = visible, episodesLoading = episodesLoading, totalCount = totalCount,
                        ranges = ranges, bounds = bounds, activeRange = activeRange, onRange = { selectedRange = it },
                        watched = watched, nextNumber = nextNumber, target = target, saved = saved,
                        freeMode = freeMode, selectedType = selectedType, dubCaption = dubCaption,
                        sources = sources, selectedSource = selectedSource,
                        selectMode = selectMode, selected = selectedSet,
                        onBack = onBack, onWatchClick = onWatchClick,
                        onDubClick = { openDub() }, onStatusClick = { showStatus = true },
                        onSourceClick = { if (sources.size > 1) showSources = true },
                        onPosterClick = { showPoster = true },
                        onPlay = onPlayEpisode, onMenu = { menuEpisode = it },
                        onToggleSelectMode = { if (selectMode) exitSelect() else selectMode = true },
                        onToggleSelect = { ep -> selectedNumbers = if (ep.number in selectedSet) selectedNumbers - ep.number else selectedNumbers + ep.number },
                        onOpenFullText = { showFullText = true },
                        onOpenScore = { if (loggedIn) showScore = true else Toast.makeText(context, "Чтобы ставить оценки, войдите в Shikimori", Toast.LENGTH_SHORT).show() },
                        onOpenDetails = { showDetails = true },
                        bottomSpace = if (selectMode) 220.dp else Ph.Xl,
                    )
                }
            }
        }
        if (selectMode && !showDetails) {
            SelectionPanel(
                count = selectedSet.size,
                onAll = { selectedNumbers = visible.map { it.number } },
                onUnwatched = { selectedNumbers = visible.filter { it.number > watched }.map { it.number } },
                onReset = { selectedNumbers = emptyList() },
                onDownload = {
                    val picked = episodes.filter { it.number in selectedSet }.sortedBy { it.number }
                    if (picked.isNotEmpty()) downloadFor = picked
                },
                onCancel = { exitSelect() },
                modifier = Modifier.align(Alignment.BottomCenter).widthIn(max = 560.dp),
            )
        }
    }

    // ───────── Окна ─────────

    if (showStatus) {
        val current = anime.userRate?.status?.let { ShikimoriRateStatus.fromApiValue(it) }
        TabletDialog(title = if (current != null) "Изменить статус" else "Добавить в список", onDismiss = { showStatus = false }) {
            ShikimoriRateStatus.entries.forEach { status ->
                val (label, color) = rateStyle(status)
                SheetRow(label, selected = status == current, dot = color) { showStatus = false; onStatusSelected(status) }
            }
            if (anime.userRate != null) {
                SheetRow("Удалить из списка", icon = Icons.Rounded.Delete, danger = true) { showStatus = false; onRemoveFromList() }
            }
        }
    }

    if (showScore) {
        val current = anime.userRate?.score ?: 0
        TabletDialog(title = "Ваша оценка", onDismiss = { showScore = false }) {
            for (n in 10 downTo 1) {
                SheetRow("$n · ${scoreLabel(n)}", selected = n == current) { showScore = false; onScore(if (n == current) 0 else n) }
            }
            if (current > 0) SheetRow("Снять оценку", icon = Icons.Rounded.Close) { showScore = false; onScore(0) }
        }
    }

    if (showSources && selectedSource != null) {
        TabletDialog(title = "Источник", onDismiss = { showSources = false }) {
            sources.forEach { source ->
                SheetRow(source.displayName, selected = source == selectedSource) { showSources = false; onSourceSelected(source) }
            }
        }
    }

    if (showDub && !freeMode) {
        TabletDubDialog(
            choices = dubChoices, failed = dubFailed,
            currentId = dubChoices?.let { currentChoiceId(it) } ?: -1,
            onSelect = { choice -> onApplyChoice(choice); showDub = false },
            onDismiss = { showDub = false },
        )
    }

    if (showFullText) {
        TabletFullTextDialog(title = anime.displayName, description = anime.description, onDismiss = { showFullText = false })
    }

    menuEpisode?.let { ep ->
        TabletDialog(title = "Серия ${ep.number}", onDismiss = { menuEpisode = null }) {
            // Прогресс хранится числом (как в Shikimori): отметка идёт по порядку, поэтому строка одна и зависит от места серии.
            val n = ep.number
            val offlineCard = s.fromSnapshot
            val isDone = LocalDownloadStates.current[n] == ADDownloadState.DONE
            // Без сети отметки прогресса уйти не могут (Shikimori): остаётся только управление скачанным.
            if (!offlineCard) when {
                n <= watched -> SheetRow("Снять отметку", sub = "Серия $n и все после неё станут непросмотренными", icon = Icons.Rounded.Close) {
                    onSetWatched(n - 1)
                    Toast.makeText(context, "Отметка снята с серии $n", Toast.LENGTH_SHORT).show()
                    menuEpisode = null
                }
                n == watched + 1 -> SheetRow("Отметить просмотренной", icon = Icons.Rounded.Check) {
                    onSetWatched(n)
                    Toast.makeText(context, "Серия $n отмечена просмотренной", Toast.LENGTH_SHORT).show()
                    menuEpisode = null
                }
                else -> SheetRow("Отметить все до этой", sub = "Серии ${watched + 1}–$n будут отмечены просмотренными", icon = Icons.Rounded.DoneAll) {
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

// ─────────────────────────────── Окно «Карточка» ───────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TabletCardPane(
    s: DetailState.Success,
    hero: HeroWatch,
    listState: LazyListState,
    episodes: List<EpisodeWithTranslations>,
    episodesLoading: Boolean,
    totalCount: Int,
    ranges: List<Int>,
    bounds: Map<Int, Pair<Int, Int>>,
    activeRange: Int,
    onRange: (Int) -> Unit,
    watched: Int,
    nextNumber: Int?,
    target: Int,
    saved: SavedPosition?,
    freeMode: Boolean,
    selectedType: TranslationType?,
    dubCaption: String?,
    sources: List<SourceId>,
    selectedSource: SourceId?,
    selectMode: Boolean,
    selected: Set<Int>,
    onBack: () -> Unit,
    onWatchClick: () -> Unit,
    onDubClick: () -> Unit,
    onStatusClick: () -> Unit,
    onSourceClick: () -> Unit,
    onPosterClick: () -> Unit,
    onPlay: (EpisodeWithTranslations) -> Unit,
    onMenu: (EpisodeWithTranslations) -> Unit,
    onToggleSelectMode: () -> Unit,
    onToggleSelect: (EpisodeWithTranslations) -> Unit,
    onOpenFullText: () -> Unit,
    onOpenScore: () -> Unit,
    onOpenDetails: () -> Unit,
    bottomSpace: Dp,
) {
    val anime = s.anime
    val episodesAvailable = (s.anime365SeriesId != null || s.fromSnapshot) && episodes.isNotEmpty()
    LazyColumn(Modifier.fillMaxSize(), state = listState) {
        item(key = "hero") {
            TabletHero(
                s = s, hero = hero, watched = watched,
                dubLabel = if (!freeMode && episodesAvailable) dubCaption else null,
                sourceLabel = if (freeMode) selectedSource?.displayName?.let { it + if (sources.size > 1) " ▾" else "" } else null,
                onBack = onBack, onWatchClick = onWatchClick, onDubClick = onDubClick,
                onStatusClick = onStatusClick, onSourceClick = onSourceClick, onPosterClick = onPosterClick,
            )
        }
        item(key = "episodes") {
            Column(Modifier.fillMaxWidth().padding(top = Ph.Xl)) {
                when {
                    s.anime365SeriesId == null && !s.fromSnapshot -> Note(if (freeMode) "Нет в бесплатных источниках" else "На Anime365 этого тайтла пока нет")
                    else -> {
                        StripHeader(
                            totalCount = totalCount, studio = anime.studios.firstOrNull()?.name,
                            caption = if (freeMode) selectedSource?.displayName else dubCaption,
                            showSelect = episodes.isNotEmpty() && !s.fromSnapshot, selectMode = selectMode, onToggleSelectMode = onToggleSelectMode,
                            countSuffix = if (s.fromSnapshot) "на устройстве" else "в Anime365",
                        )
                        if (ranges.size > 1) RangeChips(ranges, bounds, activeRange, onRange)
                        when {
                            episodes.isEmpty() && episodesLoading -> SkeletonRow()
                            episodes.isEmpty() -> Text(
                                if (totalCount > 0) "Нет серий с этим типом перевода" else "Серий пока нет",
                                color = AppPalette.textHint, style = PhText.Body, modifier = Modifier.padding(horizontal = PagePad, vertical = Ph.Md),
                            )
                            else -> EpisodeStrip(
                                episodes = episodes, activeRange = activeRange, target = target, nextNumber = nextNumber,
                                watched = watched, saved = saved, selectedType = selectedType,
                                selectMode = selectMode, selected = selected,
                                onPlay = onPlay, onMenu = onMenu, onToggleSelect = onToggleSelect,
                            )
                        }
                    }
                }
            }
        }
        item(key = "about") {
            TabletAbout(anime = anime, onOpenFullText = onOpenFullText, onOpenScore = onOpenScore, onOpenDetails = onOpenDetails)
        }
        item(key = "end") { Spacer(Modifier.height(bottomSpace)) }
    }
}

// ─────────────────────────────── Шапка ───────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TabletHero(
    s: DetailState.Success,
    hero: HeroWatch,
    watched: Int,
    dubLabel: String?,
    sourceLabel: String?,
    onBack: () -> Unit,
    onWatchClick: () -> Unit,
    onDubClick: () -> Unit,
    onStatusClick: () -> Unit,
    onSourceClick: () -> Unit,
    onPosterClick: () -> Unit,
) {
    val anime = s.anime
    Box(Modifier.fillMaxWidth().background(HeroDark)) {
        // Подложка как на ТВ: постер с прозрачностью 0.35, слева и снизу градиенты (низ уходит в фон страницы).
        PhonePosterImage(
            url = anime.image.previewUrl, contentDescription = null, fallbackLabel = "",
            contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize().alpha(0.35f),
        )
        Box(
            Modifier.matchParentSize().background(
                Brush.horizontalGradient(0f to Color(0xEB0E160C), 0.42f to Color(0x800E160C), 0.85f to Color.Transparent)
            )
        )
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to AppPalette.bg)))

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val wide = maxWidth >= 860.dp
            Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = PagePad, end = PagePad, top = Ph.Sm, bottom = Ph.Xl)) {
                // «‹ Назад»
                Row(
                    Modifier.height(Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg)).adClickable(onClick = onBack).padding(end = Ph.Md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.ArrowBack, "Назад", tint = OnHero, modifier = Modifier.padding(horizontal = Ph.Sm).size(20.dp))
                    Text("Назад", color = OnHero, style = PhText.Body)
                }
                Row(Modifier.fillMaxWidth().padding(top = Ph.Sm), verticalAlignment = Alignment.Bottom) {
                    PhonePosterImage(
                        url = anime.image.originalUrl, contentDescription = anime.displayName, fallbackLabel = anime.displayName,
                        modifier = Modifier.size(width = 156.dp, height = 234.dp)
                            .clip(RoundedCornerShape(Ph.RadiusLg)).border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(Ph.RadiusLg))
                            .adClickable(onClick = onPosterClick),
                    )
                    Column(Modifier.weight(1f).padding(start = Ph.Xl)) {
                        // [TV] 2018 · Завершено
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
                            anime.displayName, color = OnHero,
                            style = PhText.Title.copy(fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.Black),
                            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Ph.Md),
                        )
                        if (anime.name.isNotBlank() && anime.name != anime.displayName) {
                            Text(anime.name, color = OnHeroMuted, style = PhText.Body, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Ph.Sm))
                        }
                        // ★ рейтинг + жанры
                        Row(Modifier.padding(top = Ph.Lg), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Ph.Md)) {
                            if ((anime.scoreValue ?: 0.0) > 0.0) {
                                Text(
                                    "★ ${anime.score}", color = Color.White, style = PhText.Button,
                                    modifier = Modifier.clip(RoundedCornerShape(Ph.RadiusSm)).background(AppPalette.warm).padding(horizontal = Ph.Sm, vertical = 2.dp),
                                )
                            }
                            val genres = anime.genres.take(5).joinToString(" · ") { it.russian.ifBlank { it.name } }
                            if (genres.isNotEmpty()) Text(genres, color = OnHeroMuted, style = PhText.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        // «Просмотрено 35 из 70» с полоской — как на ПК.
                        ADWatchedChip(watched, anime.episodes, PhText.Meta, Modifier.padding(top = Ph.Md))
                        if (wide) {
                            HeroButtons(hero, dubLabel, sourceLabel, anime.userRate?.status, onWatchClick, onDubClick, onStatusClick, onSourceClick, Modifier.padding(top = Ph.Xl))
                        }
                    }
                }
                if (!wide) {
                    HeroButtons(hero, dubLabel, sourceLabel, anime.userRate?.status, onWatchClick, onDubClick, onStatusClick, onSourceClick, Modifier.padding(top = Ph.Xl))
                }
            }
        }
    }
}

/** «Продолжить: Серия N» · «Озвучка · … ▾» (или «Источник ▾» в FREE) · «Смотрю ▾». */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroButtons(
    hero: HeroWatch,
    dubLabel: String?,
    sourceLabel: String?,
    rateApi: String?,
    onWatchClick: () -> Unit,
    onDubClick: () -> Unit,
    onStatusClick: () -> Unit,
    onSourceClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rate = rateApi?.let { ShikimoriRateStatus.fromApiValue(it) }
    val shape = RoundedCornerShape(Ph.RadiusLg)
    val muted = hero.secondary || hero.action == HeroAction.DISABLED
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(Ph.Sm), verticalArrangement = Arrangement.spacedBy(Ph.Sm)) {
        // Главная: зелёная, когда есть что смотреть; приглушённая — «Пересмотреть», «Ждём серию», «Нет серий».
        Row(
            Modifier.defaultMinSize(minWidth = 220.dp).height(Ph.Touch).clip(shape)
                .background(if (muted) Color(0x26FFFFFF) else AppPalette.greenPrimary).adClickable(onClick = onWatchClick).padding(horizontal = Ph.Lg),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hero.action == HeroAction.PLAY) Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.padding(end = Ph.Sm).size(22.dp))
            Text(hero.text, color = Color.White, style = PhText.Heading.copy(fontSize = 15.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val dropdown = dubLabel ?: sourceLabel
        if (dropdown != null) {
            Row(
                Modifier.height(Ph.Touch).clip(shape).background(Color(0x26FFFFFF))
                    .adClickable(onClick = if (dubLabel != null) onDubClick else onSourceClick).padding(start = Ph.Lg, end = Ph.Md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(dropdown.removeSuffix(" ▾"), color = Color.White, style = PhText.Button.copy(fontSize = 14.sp), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 260.dp))
                Icon(Icons.Rounded.ExpandMore, null, tint = Color.White, modifier = Modifier.padding(start = Ph.Xs).size(18.dp))
            }
        }
        // Статус в списке Shikimori.
        Row(
            Modifier.height(Ph.Touch).clip(shape).background(AppPalette.greenTint).adClickable(onClick = onStatusClick).padding(horizontal = Ph.Md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (rate != null) Icon(Icons.Rounded.Check, null, tint = AppPalette.greenPrimary, modifier = Modifier.size(18.dp))
            Text(
                rate?.let { rateStyle(it).first } ?: "Добавить в список", color = AppPalette.greenPrimary, style = PhText.Button.copy(fontSize = 14.sp),
                modifier = Modifier.padding(horizontal = Ph.Sm),
            )
            Icon(Icons.Rounded.ExpandMore, null, tint = AppPalette.greenPrimary, modifier = Modifier.size(18.dp))
        }
    }
}

// ─────────────────────────────── Серии ───────────────────────────────

/** Слева «Серии» с зелёной чертой и «N в Anime365 · студия»; справа подпись выбранного перевода и «Выбрать». */
@Composable
private fun StripHeader(
    totalCount: Int, studio: String?, caption: String?,
    showSelect: Boolean, selectMode: Boolean, onToggleSelectMode: () -> Unit,
    countSuffix: String = "в Anime365",
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = PagePad).padding(bottom = Ph.Md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(3.dp).height(24.dp).background(AppPalette.greenPrimary))
        Text("Серии", color = AppPalette.textPrimary, style = PhText.Title.copy(fontSize = 20.sp, lineHeight = 26.sp), modifier = Modifier.padding(start = Ph.Md))
        Text(
            buildString { append("$totalCount $countSuffix"); if (!studio.isNullOrBlank()) append(" · $studio") },
            color = AppPalette.textHint, style = PhText.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = Ph.Md),
        )
        if (!caption.isNullOrBlank()) {
            Text(caption, color = AppPalette.textHint, style = PhText.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 280.dp).padding(start = Ph.Md))
        }
        if (showSelect) {
            val shape = RoundedCornerShape(Ph.RadiusLg)
            Row(
                Modifier.padding(start = Ph.Md).height(Ph.ButtonHeight).clip(shape)
                    .background(if (selectMode) AppPalette.greenTint else AppPalette.surface)
                    .border(1.dp, AppPalette.line, shape).adClickable(onClick = onToggleSelectMode).padding(horizontal = Ph.Md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.DoneAll, null, tint = AppPalette.textSecondary, modifier = Modifier.size(16.dp))
                Text(if (selectMode) "Готово" else "Выбрать", color = AppPalette.textPrimary, style = PhText.Button, maxLines = 1, modifier = Modifier.padding(start = Ph.Sm))
            }
        }
    }
}

@Composable
private fun RangeChips(ranges: List<Int>, bounds: Map<Int, Pair<Int, Int>>, activeRange: Int, onRange: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = PagePad).padding(bottom = Ph.Sm),
        horizontalArrangement = Arrangement.spacedBy(Ph.Sm),
    ) {
        ranges.forEach { r ->
            val (from, to) = bounds[r] ?: (r * 100 + 1 to (r + 1) * 100)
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

@Composable
private fun SkeletonRow() {
    Row(Modifier.padding(horizontal = PagePad), horizontalArrangement = Arrangement.spacedBy(TileGap)) {
        repeat(4) {
            Box(Modifier.width(TileWidth).aspectRatio(16f / 9f).clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.surfaceVar))
        }
    }
}

/** Горизонтальная лента плиток ТВ ([ADEpisodeTileBody]): тап — смотреть, долгое нажатие — меню серии. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EpisodeStrip(
    episodes: List<EpisodeWithTranslations>,
    activeRange: Int,
    target: Int,
    nextNumber: Int?,
    watched: Int,
    saved: SavedPosition?,
    selectedType: TranslationType?,
    selectMode: Boolean,
    selected: Set<Int>,
    onPlay: (EpisodeWithTranslations) -> Unit,
    onMenu: (EpisodeWithTranslations) -> Unit,
    onToggleSelect: (EpisodeWithTranslations) -> Unit,
) {
    val anyTranslations = remember(episodes) { episodes.any { it.translationsByType.isNotEmpty() } }
    val rowState = rememberLazyListState()
    // Лента открывается на одну серию раньше «следующей», как на ТВ.
    LaunchedEffect(activeRange, episodes.size, target) {
        val idx = episodes.indexOfFirst { it.number == target }.takeIf { it >= 0 } ?: 0
        rowState.scrollToItem((idx - 1).coerceAtLeast(0))
    }
    LazyRow(
        state = rowState,
        horizontalArrangement = Arrangement.spacedBy(TileGap),
        contentPadding = PaddingValues(start = PagePad, end = PagePad, top = Ph.Sm, bottom = Ph.Lg),
    ) {
        items(episodes, key = { it.episodeId }) { ep ->
            val best = selectedType?.let { ep.bestFor(it) }
            val quality = if (selectedType != null && best != null) {
                selectedType.segmentLabel() + (if (best.height > 0) " · ${best.height}p" else "")
            } else null
            val progress = saved?.takeIf { it.episode == ep.number && !it.completed && it.durationMs > 0 }?.let { it.positionMs.toFloat() / it.durationMs }
            val sub = ep.titleEn.ifBlank { ep.titleJa }.takeIf { it.isNotBlank() }
            Box(
                Modifier.width(TileWidth).clip(RoundedCornerShape(Ph.RadiusLg)).combinedClickable(
                    onClick = { if (selectMode) onToggleSelect(ep) else onPlay(ep) },
                    onLongClick = { if (selectMode) onToggleSelect(ep) else onMenu(ep) },
                )
            ) {
                ADEpisodeTileBody(
                    number = ep.number,
                    isNext = ep.number == nextNumber,
                    quality = quality,
                    progress = progress,
                    watched = ep.number <= watched,
                    dim = anyTranslations && ep.translationsByType.isEmpty(),
                    selected = if (selectMode) ep.number in selected else null,
                    sub = sub,
                    download = LocalDownloadStates.current[ep.number] ?: ADDownloadState.NONE,
                )
            }
        }
    }
}

// ─────────────────────────────── «О сериале» и «Ваша оценка» ───────────────────────────────

/** Две области (описание 2:1 оценка) и кнопка «Детали». В портрете области встают друг под другом. */
@Composable
private fun TabletAbout(
    anime: com.techlads.composetv.data.model.ShikimoriAnime,
    onOpenFullText: () -> Unit,
    onOpenScore: () -> Unit,
    onOpenDetails: () -> Unit,
) {
    val text = remember(anime.description) { anime.description.orEmpty().replace(SPOILER_RE, "").noBb().trim() }
    val hasSpoilers = remember(anime.description) { SPOILER_RE.containsMatchIn(anime.description.orEmpty()) }
    val current = anime.userRate?.score ?: 0
    val shape = RoundedCornerShape(Ph.RadiusXl)

    Column(Modifier.fillMaxWidth().padding(horizontal = PagePad).padding(top = Ph.Xl)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(AppPalette.line))
        BoxWithConstraints(Modifier.fillMaxWidth().padding(top = Ph.Xl)) {
            val sideBySide = maxWidth >= 700.dp
            val about: @Composable (Modifier) -> Unit = { m ->
                Column(m.clip(shape).adClickable(enabled = text.isNotEmpty() || hasSpoilers, onClick = onOpenFullText).padding(Ph.Md)) {
                    Text("О сериале", color = AppPalette.textPrimary, style = PhText.Title.copy(fontSize = 20.sp, lineHeight = 26.sp), modifier = Modifier.padding(bottom = Ph.Md))
                    Text(
                        if (text.isNotEmpty()) text else if (hasSpoilers) "Описание содержит только спойлеры — нажмите, чтобы открыть" else "Описания пока нет",
                        color = AppPalette.textSecondary, style = PhText.Body.copy(fontSize = 15.sp, lineHeight = 24.sp),
                        maxLines = 5, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 768.dp),
                    )
                    if (text.length > 220 || hasSpoilers) {
                        Text("Читать полностью", color = AppPalette.greenPrimary, style = PhText.Button, modifier = Modifier.padding(top = Ph.Sm))
                    }
                }
            }
            val score: @Composable (Modifier) -> Unit = { m ->
                Column(m.clip(shape).adClickable(onClick = onOpenScore).padding(Ph.Md)) {
                    Text("Ваша оценка", color = AppPalette.textPrimary, style = PhText.Heading, modifier = Modifier.padding(bottom = Ph.Md))
                    Row(horizontalArrangement = Arrangement.spacedBy(Ph.Xs)) {
                        for (i in 1..10) {
                            // Цифра под звездой — не нужно считать звезды.
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    if (i <= current) Icons.Rounded.Star else Icons.Rounded.StarBorder, null,
                                    tint = if (i <= current) AppPalette.warm else AppPalette.textHint, modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    i.toString(),
                                    color = if (i == current) AppPalette.textPrimary else AppPalette.textHint,
                                    style = PhText.Meta,
                                    fontWeight = if (i == current) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }
                    Text(
                        if (current > 0) "$current · ${scoreLabel(current)}" else "Оценка не выставлена",
                        color = if (current > 0) AppPalette.textPrimary else AppPalette.textHint, style = PhText.Meta,
                        fontWeight = if (current > 0) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }
            if (sideBySide) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Ph.Xl)) {
                    about(Modifier.weight(2f))
                    score(Modifier.weight(1f))
                }
            } else {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Ph.Md)) {
                    about(Modifier.fillMaxWidth())
                    score(Modifier.fillMaxWidth())
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(top = Ph.Xl), contentAlignment = Alignment.Center) {
            val btn = RoundedCornerShape(Ph.RadiusLg)
            Row(
                Modifier.height(Ph.Touch).clip(btn).background(AppPalette.surface).border(1.dp, AppPalette.line, btn)
                    .adClickable(onClick = onOpenDetails).padding(horizontal = Ph.Xl),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.ExpandMore, null, tint = AppPalette.textPrimary, modifier = Modifier.padding(end = Ph.Sm).size(20.dp))
                Text("Детали", color = AppPalette.textPrimary, style = PhText.Heading.copy(fontSize = 15.sp))
            }
        }
    }
}

// ─────────────────────────────── Окно «Детали» ───────────────────────────────

/** Отдельное окно (как на ТВ): «Назад», название и блоки деталей; «О сериале» и оценка остались на карточке. */
@Composable
private fun TabletDetailsPane(
    s: DetailState.Success,
    loggedIn: Boolean,
    listState: LazyListState,
    onClose: () -> Unit,
    onPerson: (Int) -> Unit,
    onCharacter: (Int) -> Unit,
    onShot: (Int) -> Unit,
    onOpenTitle: (Int) -> Unit,
    onScore: (Int) -> Unit,
    onRetry: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val keys = detailsKeys(s, includeAbout = false)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(Modifier.fillMaxSize().widthIn(max = 1100.dp), state = listState) {
            item(key = "pane-header") {
                Column(Modifier.fillMaxWidth().statusBarsPadding()) {
                    Row(
                        Modifier.padding(horizontal = Ph.Sm).height(Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg)).adClickable(onClick = onClose).padding(horizontal = Ph.Md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.ArrowBack, "Назад", tint = AppPalette.textPrimary, modifier = Modifier.size(20.dp))
                        Text("Назад", color = AppPalette.textPrimary, style = PhText.Body, modifier = Modifier.padding(start = Ph.Sm))
                        Text("· ${s.anime.displayName}", color = AppPalette.textSecondary, style = PhText.Body, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = Ph.Sm))
                    }
                    Text(
                        s.anime.displayName, color = AppPalette.textPrimary, style = PhText.Title.copy(fontSize = 30.sp, lineHeight = 36.sp),
                        maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = Ph.Lg, vertical = Ph.Sm),
                    )
                }
            }
            detailsTab(
                s = s, loggedIn = loggedIn, includeAbout = false,
                actions = DetailsActions(
                    onPerson = onPerson, onCharacter = onCharacter, onShot = onShot, onOpenTitle = onOpenTitle,
                    onScore = onScore, onRetry = onRetry,
                    // Перед блоками стоит только шапка окна (1 элемент).
                    onJump = { key -> keys.indexOf(key).takeIf { it >= 0 }?.let { scope.launch { listState.animateScrollToItem(1 + it) } } },
                ),
            )
            item(key = "pane-end") { Spacer(Modifier.height(Ph.Xl)) }
        }
    }
}

// ─────────────────────────────── Окна ───────────────────────────────

/** Окно по центру: заголовок, прокручиваемое содержимое, «Закрыть». Закрывается тапом по фону и системной «Назад». */
@Composable
private fun TabletDialog(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(Ph.RadiusXl)
        Column(
            Modifier.widthIn(max = 440.dp).fillMaxWidth(0.92f).heightIn(max = 620.dp).clip(shape)
                .background(AppPalette.surface).border(1.dp, AppPalette.line, shape).padding(vertical = Ph.Md),
        ) {
            Text(title, color = AppPalette.textPrimary, style = PhText.Heading, modifier = Modifier.padding(horizontal = Ph.Lg, vertical = Ph.Sm))
            if (subtitle != null) Text(subtitle, color = AppPalette.greenPrimary, style = PhText.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = Ph.Lg))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(top = Ph.Xs)) { content() }
            Box(
                Modifier.padding(horizontal = Ph.Lg).padding(top = Ph.Sm).fillMaxWidth().height(Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg))
                    .background(AppPalette.surfaceVar).adClickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) { Text("Закрыть", color = AppPalette.textPrimary, style = PhText.Button) }
        }
    }
}

/** «Описание»: полный текст, спойлеры по кнопке (как на ТВ). */
@Composable
private fun TabletFullTextDialog(title: String, description: String?, onDismiss: () -> Unit) {
    val spoilers = remember(description) {
        SPOILER_RE.findAll(description.orEmpty()).map { it.groupValues[1].noBb().trim() }.filter { it.isNotEmpty() }.toList()
    }
    val text = remember(description) { description.orEmpty().replace(SPOILER_RE, "").noBb().trim() }
    var showSpoilers by remember { mutableStateOf(false) }
    TabletDialog(title = title, onDismiss = onDismiss) {
        Column(Modifier.padding(horizontal = Ph.Lg)) {
            if (text.isNotEmpty()) Text(text, color = AppPalette.textSecondary, style = PhText.Body.copy(fontSize = 15.sp, lineHeight = 24.sp))
            if (spoilers.isNotEmpty()) {
                Text(
                    if (showSpoilers) "Скрыть спойлер" else "Показать спойлер", color = AppPalette.textPrimary, style = PhText.Button,
                    modifier = Modifier.padding(top = Ph.Md).clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.greenTint)
                        .adClickable { showSpoilers = !showSpoilers }.padding(horizontal = Ph.Md, vertical = Ph.Sm),
                )
                if (showSpoilers) Text(spoilers.joinToString("\n\n"), color = AppPalette.textSecondary, style = PhText.Body.copy(fontSize = 15.sp, lineHeight = 24.sp), modifier = Modifier.padding(top = Ph.Sm))
            }
        }
    }
}

// ─────────────────────────────── Озвучка и субтитры ───────────────────────────────

private const val TOP_COUNT = 5

private fun typeLabel(t: TranslationType): String = when (t) {
    TranslationType.VOICE_RU -> "Озвучка RU"
    TranslationType.SUB_RU -> "Сабы RU"
    TranslationType.VOICE_UA -> "Озвучка UA"
    TranslationType.SUB_UA -> "Сабы UA"
    TranslationType.VOICE_EN -> "English Dub"
    TranslationType.SUB_EN -> "English Subs"
    TranslationType.SUB_JP -> "Japanese Subs"
    TranslationType.RAW -> "Оригинал"
}

private fun firstWord(s: String): String = s.trim().split(Regex("\\s+")).firstOrNull().orEmpty().ifBlank { s }

/** Порядок студий: группа с текущей первой, дальше по охвату, «Неизвестная группа» в самый низ; варианты одной команды подряд. */
private fun orderChoices(list: List<TranslationChoice>, currentId: Int): List<TranslationChoice> {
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

/** Выбор озвучки на карточке: типы перевода раскрываются, внутри студии; выбор запоминается на тайтл. */
@Composable
private fun TabletDubDialog(
    choices: List<TranslationChoice>?,
    failed: Boolean,
    currentId: Int,
    onSelect: (TranslationChoice) -> Unit,
    onDismiss: () -> Unit,
) {
    val current = choices?.firstOrNull { it.id == currentId }
    TabletDialog(title = "Озвучка и субтитры", subtitle = current?.let { "Сейчас: ${it.display}" }, onDismiss = onDismiss) {
        when {
            failed -> Text("Не удалось загрузить список переводов", color = AppPalette.textSecondary, style = PhText.Body, modifier = Modifier.padding(Ph.Lg))
            choices == null -> Row(Modifier.padding(Ph.Lg), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(18.dp), color = AppPalette.greenPrimary, strokeWidth = 2.dp)
                Text("Загружаем переводы…", color = AppPalette.textSecondary, style = PhText.Meta, modifier = Modifier.padding(start = Ph.Md))
            }
            choices.isEmpty() -> Text("Других переводов на этой серии нет", color = AppPalette.textSecondary, style = PhText.Body, modifier = Modifier.padding(Ph.Lg))
            else -> DubList(choices, currentId, onSelect)
        }
    }
}

@Composable
private fun DubList(choices: List<TranslationChoice>, currentId: Int, onSelect: (TranslationChoice) -> Unit) {
    val byType = remember(choices) { choices.groupBy { it.type } }
    val currentType = remember(choices, currentId) { choices.firstOrNull { it.id == currentId }?.type }
    val types = remember(byType, currentType) { byType.keys.sortedWith(compareByDescending<TranslationType> { it == currentType }.thenBy { it.ordinal }) }
    val single = types.size == 1
    var expandedType by remember(choices) { mutableStateOf<TranslationType?>(currentType ?: types.first()) }
    var showAllFor by remember(choices) { mutableStateOf(setOf<TranslationType>()) }

    Column(Modifier.padding(horizontal = Ph.Md), verticalArrangement = Arrangement.spacedBy(Ph.Xs)) {
        for (t in types) {
            val ordered = remember(choices, currentId, t) { orderChoices(byType[t].orEmpty(), currentId) }
            val open = single || expandedType == t
            if (!single) {
                val shape = RoundedCornerShape(Ph.RadiusLg)
                Row(
                    Modifier.fillMaxWidth().height(Ph.Touch).clip(shape).background(AppPalette.surface).border(1.dp, AppPalette.line, shape)
                        .adClickable(pressedScale = 1f) { expandedType = if (open) null else t }.padding(horizontal = Ph.Md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(typeLabel(t), color = if (t == currentType) AppPalette.greenPrimary else AppPalette.textPrimary, style = PhText.Body.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, modifier = Modifier.weight(1f))
                    Text(tabletTeamsWord(ordered.size), color = AppPalette.textHint, style = PhText.Meta, maxLines = 1)
                    Text(if (open) "⌄" else "›", color = AppPalette.textHint, style = PhText.Body, modifier = Modifier.padding(start = Ph.Sm))
                }
            }
            if (open) {
                val all = t in showAllFor
                (if (all) ordered else ordered.take(TOP_COUNT)).forEach { choice ->
                    val selected = choice.id == currentId
                    val tag = listOfNotNull(if (choice.isBd) "BD" else null, if (choice.height > 0) "${choice.height}p" else null).joinToString(" · ").ifBlank { null }
                    Row(
                        Modifier.fillMaxWidth().height(Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg))
                            .background(if (selected) AppPalette.greenTint else AppPalette.surfaceVar)
                            .adClickable(onClick = { onSelect(choice) }).padding(horizontal = Ph.Md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            choice.display, color = if (selected) AppPalette.greenPrimary else AppPalette.textPrimary, style = PhText.Body,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                        )
                        if (tag != null) Text(tag, color = AppPalette.textHint, style = PhText.Meta, maxLines = 1, modifier = Modifier.padding(start = Ph.Sm))
                        if (selected) Box(Modifier.padding(start = Ph.Sm).size(8.dp).background(AppPalette.greenPrimary, CircleShape))
                    }
                }
                if (ordered.size > TOP_COUNT) {
                    Box(
                        Modifier.fillMaxWidth().height(Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.surfaceVar)
                            .adClickable(pressedScale = 1f) { showAllFor = if (all) showAllFor - t else showAllFor + t },
                        contentAlignment = Alignment.Center,
                    ) { Text(if (all) "Свернуть" else "Показать все (${ordered.size})", color = AppPalette.textSecondary, style = PhText.Body, textAlign = TextAlign.Center) }
                }
            }
        }
    }
}
