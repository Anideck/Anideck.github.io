package com.techlads.composetv.phone.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.techlads.composetv.data.model.EpisodeWithTranslations
import com.techlads.composetv.data.model.Translation
import com.techlads.composetv.data.model.TranslationType
import com.techlads.composetv.features.episodes.EpisodesUiState
import com.techlads.composetv.features.episodes.EpisodesViewModel
import com.techlads.composetv.phone.theme.*
import kotlinx.coroutines.launch
import com.techlads.composetv.ui.common.design.ADSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneEpisodesScreen(
    seriesId: Int,
    seriesTitle: String = "",
    totalEpisodes: Int = -1,
    episodesWatched: Int = 0,
    onBack: () -> Unit,
    onVideoReady: (url: String) -> Unit,
    viewModel: EpisodesViewModel = hiltViewModel()
) {
    BackHandler(onBack = onBack)
    LaunchedEffect(seriesId) { viewModel.load(seriesId, seriesTitle, totalEpisodes, episodesWatched) }

    val state by viewModel.state.collectAsState()
    var showTeamSheet    by remember { mutableStateOf(false) }
    var showAllPartial   by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(PhoneBg)) {
        when {
            state.isLoading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PhoneGreen)
                }
            }
            state.error != null -> {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(state.error!!, color = PhoneTextSecondary, fontSize = 14.sp)
                    TextButton(onClick = onBack) { Text("Назад", color = PhoneGreen) }
                }
            }
            else -> {
                EpisodesContent(
                    state          = state,
                    onBack         = onBack,
                    onSelectType   = { viewModel.selectType(it) },
                    onShowTeamSheet = { showTeamSheet = true },
                    onEpisodeClick  = { ep ->
                        viewModel.smartPlay(ep, onVideoUrl = onVideoReady, onNoTranslations = {})
                    },
                    onEpisodeLongPress = { ep -> viewModel.openTeamModal(ep) }
                )
            }
        }

        // Loading overlay while fetching video
        if (state.playingEpisodeId != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = PhoneGreen)
                    Spacer(Modifier.height(12.dp))
                    Text("Загрузка видео…", color = Color.White, fontSize = 14.sp)
                }
            }
        }

        // Error toast
        val playError = state.playError
        if (playError != null) {
            LaunchedEffect(playError) {
                kotlinx.coroutines.delay(3000)
                viewModel.clearPlayError()
            }
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
            ) {
                Box(
                    Modifier
                        .background(Color(0xDD1A1A1A), RoundedCornerShape(12.dp))
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Text(playError, color = Color.White, fontSize = 14.sp)
                }
            }
        }
    }

    // Global team selection sheet
    if (showTeamSheet) {
        val total = state.episodes.size
        val fullGroups = remember(state.availableTeamGroups, total) {
            state.availableTeamGroups.filter { group ->
                group.bestCoverage == EpisodesViewModel.UNKNOWN_COVERAGE ||
                (total > 0 && group.bestCoverage >= total)
            }
        }
        val partialGroups = remember(state.availableTeamGroups, total) {
            state.availableTeamGroups.filter { group ->
                group.bestCoverage != EpisodesViewModel.UNKNOWN_COVERAGE &&
                (total == 0 || group.bestCoverage < total)
            }
        }
        val visiblePartial = if (showAllPartial || partialGroups.size <= PARTIAL_VISIBLE)
            partialGroups else partialGroups.take(PARTIAL_VISIBLE)

        ADSheet(
            onDismiss = { showTeamSheet = false; showAllPartial = false },
            containerColor   = PhoneSurface
        ) {
            Text(
                "Переводчик",
                fontSize   = 16.sp,
                fontWeight = FontWeight.Bold,
                color      = PhoneTextPrimary,
                modifier   = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 10.dp)
            )
            Divider(color = PhoneSurface2)

            TeamItem(
                name     = "Лучший доступный",
                isActive = state.selectedTeam == null,
                onClick  = { viewModel.selectGroup(null, emptySet()); showTeamSheet = false; showAllPartial = false }
            )

            if (fullGroups.isNotEmpty()) {
                TeamSectionLabel("ПОЛНЫЕ")
                fullGroups.forEach { group ->
                    val groupLabel = if (group.isGroup) "${group.key} (${group.members.size})" else group.key
                    TeamItem(
                        name     = groupLabel,
                        isActive = state.selectedTeam == group.key,
                        hasBD    = group.hasBD,
                        onClick  = { viewModel.selectGroup(group.key, group.memberNames); showTeamSheet = false; showAllPartial = false }
                    )
                }
            }

            if (partialGroups.isNotEmpty()) {
                TeamSectionLabel("ЧАСТИЧНЫЕ")
                visiblePartial.forEach { group ->
                    val groupLabel = if (group.isGroup) "${group.key} (${group.members.size})" else group.key
                    TeamItem(
                        name     = groupLabel,
                        subtitle = "${group.bestCoverage}/$total эп.",
                        isActive = state.selectedTeam == group.key,
                        hasBD    = group.hasBD,
                        onClick  = { viewModel.selectGroup(group.key, group.memberNames); showTeamSheet = false; showAllPartial = false }
                    )
                }
                if (!showAllPartial && partialGroups.size > PARTIAL_VISIBLE) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAllPartial = true }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = PhoneGreen, modifier = Modifier.size(18.dp))
                        Text(
                            "Показать ещё (${partialGroups.size - PARTIAL_VISIBLE})",
                            fontSize = 13.sp,
                            color    = PhoneGreen,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Divider(color = PhoneSurface2)
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    // Per-episode translation modal (long press)
    val modalEp = state.modalEpisode
    if (modalEp != null) {
        ADSheet(
            onDismiss = { viewModel.closeTeamModal() },
            containerColor   = PhoneSurface
        ) {
            Text(
                "Серия ${modalEp.number}: выбор перевода",
                fontSize   = 16.sp,
                fontWeight = FontWeight.Bold,
                color      = PhoneTextPrimary,
                modifier   = Modifier.padding(start = 16.dp, top = 4.dp)
            )
            Text(
                state.selectedType.label,
                fontSize = 12.sp,
                color    = PhoneTextHint,
                modifier = Modifier.padding(start = 16.dp, top = 2.dp, bottom = 12.dp)
            )
            Divider(color = PhoneSurface2)
            if (state.modalTranslations.isEmpty()) {
                Box(
                    Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Нет доступных переводов", color = PhoneTextHint, fontSize = 13.sp)
                }
            } else {
                state.modalTranslations.forEach { t ->
                    TranslationItem(
                        translation = t,
                        onClick = {
                            viewModel.playTranslation(t, onVideoUrl = onVideoReady, onError = {})
                        }
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EpisodesContent(
    state: EpisodesUiState,
    onBack: () -> Unit,
    onSelectType: (TranslationType) -> Unit,
    onShowTeamSheet: () -> Unit,
    onEpisodeClick: (EpisodeWithTranslations) -> Unit,
    onEpisodeLongPress: (EpisodeWithTranslations) -> Unit
) {
    val listState      = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val episodes       = state.filteredEpisodes

    // Scroll to first unwatched (or last watched as fallback)
    LaunchedEffect(episodes, state.lastWatchedEpisode) {
        if (episodes.isEmpty()) return@LaunchedEffect
        val nextIdx = episodes.indexOfFirst { it.number > state.lastWatchedEpisode }
        val targetIdx = when {
            nextIdx >= 0                 -> nextIdx
            state.lastWatchedEpisode > 0 -> episodes.indexOfFirst { it.number == state.lastWatchedEpisode }.coerceAtLeast(0)
            else                         -> -1
        }
        if (targetIdx >= 0) {
            coroutineScope.launch { listState.scrollToItem(targetIdx.coerceAtLeast(0)) }
        }
    }

    // Show all types when typeCounts not loaded (mirrors TV TypeSidebar behavior)
    val anyLoaded = state.typeCounts.values.any { it > 0 }
    val visibleTypes = if (anyLoaded)
        TranslationType.entries.filter { (state.typeCounts[it] ?: 0) > 0 }
            .ifEmpty { TranslationType.entries }
    else
        TranslationType.entries

    Column(Modifier.fillMaxSize()) {
        // ── Top bar ────────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PhoneSurface)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = PhoneTextPrimary)
            }
            Text(
                text = state.seriesTitle.ifBlank { "Серии" },
                fontSize   = 16.sp,
                fontWeight = FontWeight.Bold,
                color      = PhoneTextPrimary,
                maxLines   = 1,
                overflow   = TextOverflow.Ellipsis,
                modifier   = Modifier.weight(1f)
            )
        }

        // ── Translation type chips ─────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PhoneSurface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            visibleTypes.forEach { type ->
                val selected = state.selectedType == type
                val count = state.typeCounts[type] ?: 0
                FilterChip(
                    selected = selected,
                    onClick  = { onSelectType(type) },
                    label    = {
                        Text(
                            if (anyLoaded && count > 0) "${type.label} ($count)" else type.label,
                            fontSize = 12.sp
                        )
                    },
                    colors   = FilterChipDefaults.filterChipColors(
                        selectedContainerColor  = PhoneGreen,
                        selectedLabelColor      = Color.White,
                        containerColor          = PhoneSurface2,
                        labelColor              = PhoneTextSecondary
                    )
                )
            }
        }

        // ── Team selector ──────────────────────────────────────────────────────
        if (state.availableTeamGroups.size > 1 || state.selectedTeam != null || state.teamsLoading) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PhoneSurface)
                    .clickable(onClick = onShowTeamSheet)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Переводчик", fontSize = 11.sp, color = PhoneTextHint, fontWeight = FontWeight.Medium)
                    Text(
                        text = state.selectedTeam ?: "Лучший доступный",
                        fontSize   = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color      = PhoneTextPrimary
                    )
                }
                if (state.teamsLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = PhoneGreen, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = PhoneTextHint)
                }
            }
            Divider(color = PhoneSurface2)
        }

        Divider(color = PhoneSurface2)

        // ── Episode list ───────────────────────────────────────────────────────
        if (episodes.isEmpty() && !state.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Нет доступных серий", color = PhoneTextHint, fontSize = 13.sp)
            }
        } else {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                items(episodes, key = { it.episodeId }) { ep ->
                    val isWatched = ep.number < state.lastWatchedEpisode ||
                                    (ep.number == state.lastWatchedEpisode && state.lastWatchedEpisode > 0)
                    EpisodeCard(
                        episode     = ep,
                        isWatched   = isWatched,
                        onClick     = { onEpisodeClick(ep) },
                        onLongClick = { onEpisodeLongPress(ep) }
                    )
                    Divider(color = PhoneSurface2, thickness = 1.dp)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EpisodeCard(
    episode: EpisodeWithTranslations,
    isWatched: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val isWide = rememberWindowWidthClass() != WindowWidthClass.COMPACT

    val cleanDisplayTitle    = episode.displayTitle.replace("+", " ").trim()
    val isTitleAutoGenerated = cleanDisplayTitle.lowercase().endsWith("${episode.number} серия")

    if (isWide) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PhoneSurface)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EpNumberBox(episode.number, isWatched, size = 36)
            Text(
                "Серия ${episode.number}",
                fontSize   = 11.sp,
                color      = if (isWatched) PhoneGreen else PhoneTextHint,
                fontWeight = FontWeight.SemiBold,
                modifier   = Modifier.width(80.dp)
            )
            if (!isTitleAutoGenerated && cleanDisplayTitle.isNotBlank()) {
                Text(
                    text = cleanDisplayTitle,
                    fontSize   = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color      = if (isWatched) PhoneTextSecondary else PhoneTextPrimary,
                    maxLines   = 1,
                    overflow   = TextOverflow.Ellipsis,
                    modifier   = Modifier.weight(1f)
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            if (episode.airedDate.isNotBlank()) {
                Text(episode.airedDate, fontSize = 11.sp, color = PhoneTextHint, modifier = Modifier.width(80.dp))
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PhoneSurface)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EpNumberBox(episode.number, isWatched, size = 44)

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Серия ${episode.number}",
                    fontSize   = 11.sp,
                    color      = if (isWatched) PhoneGreen else PhoneTextHint,
                    fontWeight = FontWeight.SemiBold
                )
                if (!isTitleAutoGenerated && cleanDisplayTitle.isNotBlank()) {
                    Text(
                        text = cleanDisplayTitle,
                        fontSize   = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color      = if (isWatched) PhoneTextSecondary else PhoneTextPrimary,
                        maxLines   = 2,
                        overflow   = TextOverflow.Ellipsis,
                        modifier   = Modifier.padding(top = 2.dp)
                    )
                }
                if (episode.airedDate.isNotBlank()) {
                    Text(episode.airedDate, fontSize = 11.sp, color = PhoneTextHint, modifier = Modifier.padding(top = 2.dp))
                }
            }

            if (isWatched) {
                Icon(Icons.Rounded.Check, null, tint = PhoneGreen, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun EpNumberBox(number: Int, isWatched: Boolean, size: Int) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isWatched) PhoneGreenBg else PhoneSurface2),
        contentAlignment = Alignment.Center
    ) {
        if (isWatched) {
            Icon(Icons.Rounded.Check, null, tint = PhoneGreen, modifier = Modifier.size((size * 0.45f).dp))
        } else {
            Text(number.toString(), fontSize = (size * 0.3f).sp, fontWeight = FontWeight.Bold, color = PhoneTextSecondary)
        }
    }
}

@Composable
private fun TranslationItem(translation: Translation, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = translation.authors.ifBlank { "Неизвестная команда" },
            fontSize   = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color      = PhoneTextPrimary,
            modifier   = Modifier.weight(1f),
            maxLines   = 1,
            overflow   = TextOverflow.Ellipsis
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (translation.qualityType == "bd") {
                Box(
                    Modifier
                        .background(Color(0xFF1565C0), RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text("BD", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (translation.height > 0) {
                Box(
                    Modifier
                        .background(PhoneGreenBg, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("${translation.height}p", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PhoneGreen)
                }
            }
        }
    }
    Divider(color = PhoneSurface2)
}

private const val PARTIAL_VISIBLE = 5

@Composable
private fun TeamSectionLabel(label: String) {
    Text(
        text     = label,
        fontSize = 11.sp,
        fontWeight   = FontWeight.SemiBold,
        color        = PhoneTextHint,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 2.dp)
    )
}

@Composable
private fun TeamItem(
    name: String,
    subtitle: String? = null,
    isActive: Boolean,
    hasBD: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isActive) PhoneGreenBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = if (subtitle != null) 10.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text       = name,
                    fontSize   = 14.sp,
                    color      = if (isActive) PhoneGreen else PhoneTextPrimary,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines   = 1,
                    overflow   = TextOverflow.Ellipsis,
                    modifier   = Modifier.weight(1f, fill = false)
                )
                if (hasBD) {
                    Box(
                        Modifier
                            .background(Color(0xFF1565C0), RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text("BD", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (subtitle != null) {
                Text(
                    text     = subtitle,
                    fontSize = 11.sp,
                    color    = PhoneTextHint,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
        }
        if (isActive) {
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Rounded.Check, contentDescription = null, tint = PhoneGreen, modifier = Modifier.size(18.dp))
        }
    }
    Divider(color = PhoneSurface2)
}
