@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.episodes

import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import com.techlads.composetv.widgets.TvButton
import com.techlads.composetv.ui.common.design.ADColors
import com.techlads.composetv.widgets.ADFillSurface
import com.techlads.composetv.widgets.ADDialog
import com.techlads.composetv.widgets.ADDialogButton
import com.techlads.composetv.widgets.ADDialogCard
import com.techlads.composetv.widgets.ADOpener
import com.techlads.composetv.widgets.adInitialFocus
import com.techlads.composetv.widgets.adOpener
import com.techlads.composetv.widgets.rememberADOpener
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.*
import com.techlads.composetv.data.model.EpisodeWithTranslations
import com.techlads.composetv.data.model.Translation
import com.techlads.composetv.data.model.TranslationType
import com.techlads.composetv.features.episodes.EpisodesViewModel.Companion.UNKNOWN_COVERAGE
import com.techlads.composetv.theme.*

@Composable
fun EpisodesScreen(
    seriesId: Int,
    seriesTitle: String = "",
    episodesWatched: Int = 0,
    totalEpisodes: Int = -1,
    onBackPressed: () -> Unit,
    onVideoReady: (url: String) -> Unit,
    viewModel: EpisodesViewModel = hiltViewModel()
) {
    BackHandler(onBack = onBackPressed)
    LaunchedEffect(seriesId) { viewModel.load(seriesId, seriesTitle, episodesWatchedIn = episodesWatched) }

    val state by viewModel.state.collectAsState()
    val modalOpener = rememberADOpener()

    Box(Modifier.fillMaxSize().background(AppBg)) {
        when {
            state.isLoading -> LoadingView()
            state.error != null -> ErrorView(state.error!!, onBackPressed)
            else -> EpisodesContent(
                state = state,
                watchTotal = totalEpisodes,
                onBack = onBackPressed,
                onSelectType = { viewModel.selectType(it) },
                onSelectGroup = { key, names -> viewModel.selectGroup(key, names) },
                onSmartPlay = { ep ->
                    viewModel.smartPlay(
                        episode = ep,
                        onVideoUrl = onVideoReady,
                        onNoTranslations = { }
                    )
                },
                onLongPress = { ep -> viewModel.openTeamModal(ep) },
                modalEpisodeId = state.modalEpisode?.episodeId,
                modalOpener = modalOpener,
            )
        }

        if (state.playingEpisodeId != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = GreenPrimary)
                    Spacer(Modifier.height(Tv.Space.Md))
                    Text("Загрузка видео...", color = AppTextSecondary, style = TvText.Meta)
                }
            }
        }

        val playError = state.playError
        if (playError != null) {
            LaunchedEffect(playError) {
                kotlinx.coroutines.delay(3000)
                viewModel.clearPlayError()
            }
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = Tv.Space.Xxl)
            ) {
                Box(
                    Modifier
                        .background(Color(0xDD1A1A1A), RoundedCornerShape(Tv.Radius.Xl))
                        .padding(horizontal = Tv.Space.Xl, vertical = 14.dp)
                ) {
                    Text(
                        text = playError,
                        color = Color.White,
                        style = TvText.Body,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }

    if (state.modalEpisode != null) {
        TeamSelectionModal(
            episode = state.modalEpisode!!,
            translations = state.modalTranslations,
            selectedType = state.selectedType,
            onPlay = { translation ->
                viewModel.playTranslation(
                    translation = translation,
                    onVideoUrl = onVideoReady,
                    onError = { }
                )
            },
            onDismiss = { viewModel.closeTeamModal() },
            opener = modalOpener
        )
    }
}

@Composable
private fun EpisodesContent(
    state: EpisodesUiState,
    watchTotal: Int = -1,
    onBack: () -> Unit,
    onSelectType: (TranslationType) -> Unit,
    onSelectGroup: (String?, Set<String>) -> Unit,
    onSmartPlay: (EpisodeWithTranslations) -> Unit,
    onLongPress: (EpisodeWithTranslations) -> Unit,
    modalEpisodeId: Int? = null,
    modalOpener: ADOpener? = null,
) {
    Column(Modifier.fillMaxSize()) {
        TopHeader(seriesTitle = state.seriesTitle, onBack = onBack)

        Box(Modifier.fillMaxWidth().height(1.dp).background(AppDivider))

        Row(Modifier.weight(1f).fillMaxWidth()) {
            EpisodeList(
                episodes            = state.filteredEpisodes,
                selectedType        = state.selectedType,
                selectedTeamNames   = state.selectedTeamNames,
                onSmartPlay         = onSmartPlay,
                onLongPress         = onLongPress,
                modalEpisodeId      = modalEpisodeId,
                modalOpener         = modalOpener,
                lastWatchedEpisode  = state.lastWatchedEpisode,
                totalEpisodes       = watchTotal,
                modifier            = Modifier.weight(1f)
            )

            Box(Modifier.width(1.dp).fillMaxHeight().background(AppDivider))

            TypeSidebar(
                selectedType        = state.selectedType,
                typeCounts          = state.typeCounts,
                selectedTeam        = state.selectedTeam,
                availableTeamGroups = state.availableTeamGroups,
                totalEpisodes       = state.episodes.size,
                teamsLoading        = state.teamsLoading,
                onSelectType        = onSelectType,
                onSelectGroup       = onSelectGroup
            )
        }
    }
}

@Composable
private fun TopHeader(seriesTitle: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppSurface)
            .padding(horizontal = 28.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Tv.Space.Lg)
    ) {
        ADFillSurface(onClick = onBack, shape = RoundedCornerShape(Tv.Radius.Lg), containerColor = AppSurfaceVar) {
            Text(
                "← К ОПИСАНИЮ",
                color = AppTextSecondary,
                style = TvText.Caption,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        if (seriesTitle.isNotBlank()) {
            val cleanTitle = remember(seriesTitle) { seriesTitle.replace("+", " ").trim() }
            Text(
                text = cleanTitle,
                color = AppTextPrimary,
                style = TvText.Title,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        } else {
            Spacer(Modifier.weight(1f))
        }

        Text(
            text = "OK — смотреть  ·  удержать — выбор команды",
            color = AppTextHint,
            style = TvText.Caption
        )
    }
}

@Composable
private fun TypeSidebar(
    selectedType: TranslationType,
    typeCounts: Map<TranslationType, Int>,
    selectedTeam: String?,
    availableTeamGroups: List<TeamGroup>,
    totalEpisodes: Int,
    teamsLoading: Boolean,
    onSelectType: (TranslationType) -> Unit,
    onSelectGroup: (String?, Set<String>) -> Unit
) {
    val anyLoaded = typeCounts.values.any { it > 0 }

    val fullGroups = remember(availableTeamGroups, totalEpisodes) {
        availableTeamGroups.filter { group ->
            group.bestCoverage == UNKNOWN_COVERAGE ||
            (totalEpisodes > 0 && group.bestCoverage >= totalEpisodes)
        }
    }
    val partialGroups = remember(availableTeamGroups, totalEpisodes) {
        availableTeamGroups.filter { group ->
            group.bestCoverage != UNKNOWN_COVERAGE &&
            (totalEpisodes == 0 || group.bestCoverage < totalEpisodes)
        }
    }
    var showAllPartial by remember(selectedType) { mutableStateOf(false) }
    val PARTIAL_VISIBLE = 5

    var expandedType by remember { mutableStateOf<TranslationType?>(selectedType) }
    LaunchedEffect(selectedType) { if (expandedType == null) expandedType = selectedType }

    val allButtonFocusRequester = remember { FocusRequester() }
    var skipInitialFocus by remember { mutableStateOf(true) }
    LaunchedEffect(selectedType) {
        if (skipInitialFocus) { skipInitialFocus = false; return@LaunchedEffect }
        kotlinx.coroutines.delay(150)
        try { allButtonFocusRequester.requestFocus() } catch (_: Exception) {}
    }

    LazyColumn(
        modifier = Modifier
            .width(240.dp)
            .fillMaxHeight()
            .background(AppSurfaceVar),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = Tv.Space.Lg),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            Text(
                "ТИП ПЕРЕВОДА",
                color = AppTextHint,
                style = TvText.Caption,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = Tv.Space.Xs)
            )
        }

        TranslationType.entries.forEach { type ->
            val count = typeCounts[type] ?: 0
            val isSelected = type == selectedType
            if (!anyLoaded || count > 0 || isSelected) {
                item(key = type.name) {
                    TypeButton(
                        type       = type,
                        count      = count,
                        isSelected = isSelected,
                        isExpanded = expandedType == type,
                        hasTeams   = isSelected && (teamsLoading || availableTeamGroups.isNotEmpty()),
                        onClick    = {
                            if (type == selectedType && expandedType == type) {
                                expandedType = null
                            } else {
                                expandedType = type
                                if (type != selectedType) onSelectType(type)
                            }
                        }
                    )
                }
                if (expandedType == type && isSelected) {
                    if (teamsLoading) {
                        item(key = "teams_loading") {
                            Box(
                                Modifier.fillMaxWidth().padding(start = 10.dp, top = Tv.Space.Xxs, bottom = Tv.Space.Xxs),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                CircularProgressIndicator(color = GreenPrimary, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            }
                        }
                    } else {
                        item(key = "team_all") {
                            TeamButton(
                                label = "Все",
                                isSelected = selectedTeam == null,
                                indent = true,
                                modifier = Modifier.focusRequester(allButtonFocusRequester),
                                onClick = { onSelectGroup(null, emptySet()) }
                            )
                        }
                        // ── Полные ──
                        if (fullGroups.isNotEmpty()) {
                            item(key = "section_full") {
                                Text(
                                    "ПОЛНЫЕ", color = AppTextHint, style = TvText.Caption, letterSpacing = 1.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 10.dp, top = Tv.Space.Xs, bottom = Tv.Space.Xxs)
                                )
                            }
                            items(fullGroups, key = { "full_${it.key}" }) { group ->
                                TeamGroupButton(
                                    group         = group,
                                    totalEpisodes = totalEpisodes,
                                    isSelected    = group.key == selectedTeam,
                                    indent        = true,
                                    onClick       = { onSelectGroup(group.key, group.memberNames) }
                                )
                            }
                        }
                        // ── Частичные ──
                        if (partialGroups.isNotEmpty()) {
                            item(key = "section_partial") {
                                Text(
                                    "ЧАСТИЧНЫЕ", color = AppTextHint, style = TvText.Caption, letterSpacing = 1.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 10.dp, top = Tv.Space.Xs, bottom = Tv.Space.Xxs)
                                )
                            }
                            val visiblePartial = if (showAllPartial) partialGroups else partialGroups.take(PARTIAL_VISIBLE)
                            items(visiblePartial, key = { "partial_${it.key}" }) { group ->
                                TeamGroupButton(
                                    group         = group,
                                    totalEpisodes = totalEpisodes,
                                    isSelected    = group.key == selectedTeam,
                                    indent        = true,
                                    onClick       = { onSelectGroup(group.key, group.memberNames) }
                                )
                            }
                            if (partialGroups.size > PARTIAL_VISIBLE) {
                                item(key = "partial_toggle") {
                                    ADFillSurface(onClick = { showAllPartial = !showAllPartial }, modifier = Modifier.fillMaxWidth().padding(start = 10.dp), shape = RoundedCornerShape(10.dp), containerColor = AppSurface) {
                                        Text(
                                            text = if (showAllPartial) "▲ Свернуть" else "▼ Ещё ${partialGroups.size - PARTIAL_VISIBLE}",
                                            color = GreenPrimary,
                                            style = TvText.Caption,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = Tv.Space.Sm)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TypeButton(
    type: TranslationType,
    count: Int,
    isSelected: Boolean,
    isExpanded: Boolean = false,
    hasTeams: Boolean = false,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    val bgColor = when {
        isSelected -> GreenPrimary
        isFocused  -> GreenTint
        else       -> AppSurface
    }

    ADFillSurface(onClick = onClick, modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { isFocused = it.isFocused }, shape = RoundedCornerShape(10.dp), containerColor = bgColor) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = Tv.Space.Md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val textColor = if (isSelected) Color.White else AppTextPrimary
            Text(
                text = type.label,
                color = textColor,
                style = TvText.Meta,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (count > 0) "$count ${teamsWord(count)}" else "—",
                    color = textColor.copy(alpha = 0.7f),
                    style = TvText.Caption
                )
                if (isSelected && hasTeams) {
                    Text(text = if (isExpanded) "▲" else "▼", color = textColor.copy(alpha = 0.7f), style = TvText.Caption)
                }
            }
        }
    }
}

/** Кнопка группы: показывает имя группы + кол-во вариантов если группа, и лучший охват. */
@Composable
private fun TeamGroupButton(
    group: TeamGroup,
    totalEpisodes: Int,
    isSelected: Boolean,
    indent: Boolean = false,
    onClick: () -> Unit
) {
    val label = if (group.isGroup) "${group.key} (${group.members.size})" else group.key
    val coverage = when {
        group.bestCoverage == UNKNOWN_COVERAGE -> null
        totalEpisodes > 0 -> "${group.bestCoverage}/$totalEpisodes"
        else -> null
    }
    TeamButton(label = label, isSelected = isSelected, indent = indent, coverage = coverage, hasBD = group.hasBD, onClick = onClick)
}

@Composable
private fun TeamButton(
    label: String,
    isSelected: Boolean,
    indent: Boolean = false,
    coverage: String? = null,
    hasBD: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    val bgColor = when {
        isSelected -> GreenPrimary
        isFocused  -> GreenTint
        else       -> AppSurface
    }

    ADFillSurface(onClick = onClick, modifier = modifier
            .fillMaxWidth()
            .then(if (indent) Modifier.padding(start = 10.dp) else Modifier)
            .onFocusChanged { isFocused = it.isFocused }, shape = RoundedCornerShape(10.dp), containerColor = bgColor) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val textColor = if (isSelected) Color.White else AppTextPrimary
            Text(
                text = label,
                color = textColor,
                style = TvText.Caption,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (hasBD) {
                Box(
                    Modifier
                        .padding(start = 5.dp)
                        .background(Color(0xFF1565C0), RoundedCornerShape(Tv.Radius.Sm))
                        .padding(horizontal = 5.dp, vertical = Tv.Space.Xxs)
                ) {
                    Text("BD", color = Color.White, style = TvText.Caption, fontWeight = FontWeight.Bold)
                }
            }
            if (coverage != null) {
                Text(
                    text = coverage,
                    color = textColor.copy(alpha = 0.65f),
                    style = TvText.Caption,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
    }
}

private fun teamsWord(n: Int): String = when {
    n % 100 in 11..19 -> "команд"
    n % 10 == 1       -> "команда"
    n % 10 in 2..4    -> "команды"
    else               -> "команд"
}

// ─── Список эпизодов ─────────────────────────────────────────────────────────

@Composable
private fun EpisodeList(
    episodes: List<EpisodeWithTranslations>,
    selectedType: TranslationType,
    selectedTeamNames: Set<String>,
    onSmartPlay: (EpisodeWithTranslations) -> Unit,
    onLongPress: (EpisodeWithTranslations) -> Unit,
    modalEpisodeId: Int? = null,
    modalOpener: ADOpener? = null,
    lastWatchedEpisode: Int = -1,
    totalEpisodes: Int = -1,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val highlightFocusRequester = remember { FocusRequester() }

    // Очень длинные сериалы (от 300 серий, например One Piece): не прыгаем к далёкой серии,
    // показываем список с первой — на слабых ТВ прыжок по сотням серий сильно тормозит.
    val longSeries = episodes.size > 300

    // Всё просмотрено — фокус на первой серии (пересмотр обычно начинают сначала, а не с последней).
    val highlightedNumber: Int? = remember(episodes, lastWatchedEpisode) {
        when {
            episodes.isEmpty() -> null
            lastWatchedEpisode < 0 || longSeries -> episodes.firstOrNull()?.number
            else -> episodes.firstOrNull { it.number > lastWatchedEpisode }?.number
                // Новых серий нет, но тайтл не досмотрен до конца (онгоинг): встаём на последнюю
                // просмотренную. Полностью досмотренный — по-прежнему с первой (пересмотр).
                ?: (if (lastWatchedEpisode > 0 && !(totalEpisodes > 0 && lastWatchedEpisode >= totalEpisodes))
                        episodes.lastOrNull { it.number <= lastWatchedEpisode }?.number else null)
                ?: episodes.firstOrNull()?.number
        }
    }

    LaunchedEffect(episodes, lastWatchedEpisode) {
        if (episodes.isNotEmpty()) {
            val idx = if (lastWatchedEpisode > 0 && !longSeries)
                episodes.indexOfFirst { it.number == highlightedNumber }.coerceAtLeast(0)
            else 0
            if (idx >= 0) {
                listState.scrollToItem(idx)
                kotlinx.coroutines.delay(150)
                try { highlightFocusRequester.requestFocus() } catch (_: Exception) {}
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(Tv.Space.Xs),
        contentPadding = PaddingValues(top = Tv.Space.Sm, bottom = Tv.Space.Xxl)
    ) {
        items(episodes, key = { it.episodeId }) { episode ->
            val isHighlighted = episode.number == highlightedNumber
            EpisodeRow(
                episode           = episode,
                selectedType      = selectedType,
                selectedTeamNames = selectedTeamNames,
                isWatched         = episode.number <= lastWatchedEpisode,
                isHighlighted     = isHighlighted,
                focusRequester    = if (isHighlighted) highlightFocusRequester else null,
                onSmartPlay       = { onSmartPlay(episode) },
                onLongPress       = { onLongPress(episode) },
                opener            = if (modalEpisodeId == episode.episodeId) modalOpener else null
            )
        }
    }
}

@Composable
private fun EpisodeRow(
    episode: EpisodeWithTranslations,
    selectedType: TranslationType,
    selectedTeamNames: Set<String>,
    isWatched: Boolean,
    isHighlighted: Boolean,
    focusRequester: FocusRequester? = null,
    onSmartPlay: () -> Unit,
    onLongPress: () -> Unit,
    opener: ADOpener? = null
) {
    var isFocused by remember { mutableStateOf(false) }

    val best = episode.bestFor(selectedType)
    val hasTranslation = best != null

    val numBoxBg = if (isFocused) GreenPrimary else GreenTint
    val numBoxText = if (isFocused) Color.White else GreenPrimary

    // Показываем имя команды из выбранной группы если у эпизода есть такой перевод
    val displayTeam = if (selectedTeamNames.isNotEmpty()) {
        episode.translationsByType[selectedType]
            ?.firstOrNull { it.isActive == 1 && it.authors in selectedTeamNames }
            ?.authors
            ?: best?.authors?.takeIf { it.isNotBlank() }
    } else {
        best?.authors?.takeIf { it.isNotBlank() }
    }

    val subtitle = buildString {
        displayTeam?.let { append(it) }
        val typeLabel = selectedType.label
        if (isNotEmpty()) append(" · $typeLabel") else append(typeLabel)
        if (episode.airedDate.isNotBlank()) append(" · ${episode.airedDate}")
    }

    ADFillSurface(onClick = onSmartPlay, onLongClick = onLongPress, modifier = Modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .adOpener(opener)
            .onFocusChanged { isFocused = it.isFocused }, shape = RoundedCornerShape(10.dp), containerColor = AppSurface) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Tv.Space.Md, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Tv.Space.Md)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(numBoxBg, RoundedCornerShape(Tv.Radius.Lg)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = episode.number.toString(),
                    color = numBoxText,
                    style = TvText.Meta,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = episode.titleEn.ifBlank { "Серия ${episode.number}" },
                    color = if (isWatched) GreenPrimary else AppTextPrimary,
                    style = TvText.Body,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(Tv.Space.Xxs))
                Text(
                    text = subtitle,
                    color = if (hasTranslation) AppTextSecondary else AppTextHint,
                    style = TvText.Caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isWatched) {
                Text(
                    text = "✓",
                    color = GreenPrimary,
                    style = TvText.Body,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// ─── Team Selection Modal ─────────────────────────────────────────────────────

@Composable
private fun TeamSelectionModal(
    episode: EpisodeWithTranslations,
    translations: List<Translation>,
    selectedType: TranslationType,
    onPlay: (Translation) -> Unit,
    onDismiss: () -> Unit,
    opener: ADOpener? = null
) {
    ADDialog(onDismiss = onDismiss, opener = opener) {
        ADDialogCard(
            title = "Серия ${episode.number}: выбор команды",
            subtitle = "Перевод · ${selectedType.label}",
            width = Tv.Dialog.WidthL,
            actions = { ADDialogButton("Закрыть", onDismiss, Modifier.weight(1f)) },
        ) {
            if (translations.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(vertical = Tv.Space.Xl), contentAlignment = Alignment.Center) {
                    Text(
                        "Нет доступных переводов для «${selectedType.label}»",
                        color = AppTextSecondary, style = TvText.Body, textAlign = TextAlign.Center,
                    )
                }
            } else {
                translations.forEachIndexed { index, t ->
                    TeamItem(translation = t, onClick = { onPlay(t) }, modifier = Modifier.adInitialFocus(index == 0))
                }
            }
        }
    }
}

@Composable
private fun TeamItem(translation: Translation, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ADFillSurface(
        onClick = onClick,
        modifier = modifier.padding(vertical = Tv.Dialog.RowGap / 2).fillMaxWidth().height(Tv.Dialog.RowHeight),
        shape = RoundedCornerShape(Tv.Radius.Md), containerColor = AppSurfaceVar,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Tv.Dialog.RowPadX),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = translation.authors.ifBlank { "Неизвестная команда" },
                color = AppTextPrimary,
                style = TvText.Body,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (translation.qualityType == "bd") {
                    Box(
                        Modifier
                            .background(Color(0xFF1565C0), RoundedCornerShape(Tv.Radius.Sm))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text("BD", color = Color.White, style = TvText.Caption, fontWeight = FontWeight.Bold)
                    }
                }
                val qualityText = if (translation.height > 0) "${translation.height}p" else "—"
                Box(
                    Modifier
                        .background(GreenTint, RoundedCornerShape(Tv.Radius.Md))
                        .padding(horizontal = 10.dp, vertical = Tv.Space.Xs)
                ) {
                    Text(
                        text = qualityText,
                        color = GreenPrimary,
                        style = TvText.Caption,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ─── Loading / Error ──────────────────────────────────────────────────────────

@Composable
private fun LoadingView() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = GreenPrimary)
    }
}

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
