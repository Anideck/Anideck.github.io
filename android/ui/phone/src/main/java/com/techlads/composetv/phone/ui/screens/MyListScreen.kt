package com.techlads.composetv.phone.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.techlads.composetv.data.model.ShikimoriHistoryEntry
import com.techlads.composetv.data.model.ShikimoriUserRateEntry
import com.techlads.composetv.features.favorites.FavoritesViewModel
import com.techlads.composetv.features.favorites.MyListFilters
import com.techlads.composetv.features.favorites.MyListSort
import com.techlads.composetv.features.favorites.ShikimoriStatusPanel
import com.techlads.composetv.phone.theme.*
import kotlinx.coroutines.launch
import com.techlads.composetv.ui.common.design.adClickable
import com.techlads.composetv.ui.common.design.ADSheet

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MyListScreen(
    onSeriesClick: (Int) -> Unit,
    viewModel: FavoritesViewModel = hiltViewModel(LocalContext.current as ComponentActivity)
) {
    val panels by viewModel.shikimoriPanels.collectAsState()
    val totalCounts by viewModel.totalCounts.collectAsState()
    val statuses by viewModel.panelOrder.collectAsState()
    val sort by viewModel.sort.collectAsState()
    val filters by viewModel.listFilters.collectAsState()
    val history by viewModel.history.collectAsState()

    // 2 на компакте — как везде в приложении (Главная, Каталог), а не отдельное число.
    val cols = when (rememberWindowWidthClass()) {
        WindowWidthClass.EXPANDED -> 5
        WindowWidthClass.MEDIUM   -> 4
        WindowWidthClass.COMPACT  -> 2
    }

    val pagerState = rememberPagerState { statuses.size }
    val coroutineScope = rememberCoroutineScope()

    var actionEntry by remember { mutableStateOf<ShikimoriUserRateEntry?>(null) }
    var showHistory by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadAllShikimoriStatuses()
        viewModel.refreshPanelOrder()
    }
    LaunchedEffect(showHistory) { if (showHistory) viewModel.loadHistory(reset = true) }

    Column(modifier = Modifier.fillMaxSize().background(PhoneBg)) {
        Row(
            modifier = Modifier.background(PhoneSurface).fillMaxWidth().padding(start = PhoneDim.ScreenPad, end = 4.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Мой список", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = PhoneTextPrimary)
            Row {
                IconButton(onClick = { showHistory = !showHistory }) {
                    Icon(Icons.Rounded.History, contentDescription = "История", tint = if (showHistory) PhoneGreen else PhoneTextSecondary)
                }
                if (!showHistory) {
                    IconButton(onClick = { showControls = true }) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Сортировка/фильтры", tint = PhoneTextSecondary)
                    }
                }
            }
        }

        if (showHistory) {
            HistoryList(history)
        } else {
            ScrollableTabRow(
                selectedTabIndex = pagerState.currentPage, containerColor = PhoneSurface, contentColor = PhoneGreen,
                edgePadding = PhoneDim.ScreenPad, divider = { Divider(color = PhoneSurface2) }
            ) {
                statuses.forEachIndexed { idx, status ->
                    val count = totalCounts[status] ?: 0
                    Tab(
                        selected = pagerState.currentPage == idx,
                        onClick = { coroutineScope.launch { pagerState.animateScrollToPage(idx) } },
                        text = { Text(if (count > 0) "${status.title} ($count)" else status.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        selectedContentColor = PhoneGreen, unselectedContentColor = PhoneTextHint
                    )
                }
            }

            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                val status = statuses[page]
                val panel = panels[status]

                when {
                    panel == null || panel.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = PhoneGreen) }
                    panel.error != null -> Column(
                        modifier = Modifier.fillMaxSize().clickable { viewModel.loadShikimoriStatus(status) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(panel.error ?: "Ошибка", color = PhoneTextSecondary, fontSize = 13.sp)
                        Text("Нажмите, чтобы повторить", color = PhoneGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
                    }
                    panel.items.isEmpty() -> EmptyListState()
                    else -> LazyVerticalGrid(
                        columns = GridCells.Fixed(cols),
                        contentPadding = PaddingValues(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(panel.items, key = { _, it -> it.id }) { index, entry ->
                            // Та же догрузка по мере доскролливания, что и на TV — без неё
                            // список молча обрывался на первых 50 записях статуса.
                            if (index >= panel.items.size - cols * 3 && !panel.isLoadingMore && panel.hasMore) {
                                LaunchedEffect(panel.items.size) { viewModel.loadMoreShikimoriStatus(status) }
                            }
                            entry.anime?.let { anime ->
                                ListTileCard(entry = entry, onClick = { onSeriesClick(anime.id) }, onLongClick = { actionEntry = entry })
                            }
                        }
                        if (panel.isLoadingMore) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = PhoneGreen, modifier = Modifier.size(24.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val entry = actionEntry
    if (entry != null && entry.anime != null) {
        ADSheet(onDismiss = { actionEntry = null }, containerColor = PhoneSurface) {
            Text(
                entry.anime!!.displayName, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = PhoneTextPrimary,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Divider(color = PhoneSurface2)

            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Оценка", fontSize = 12.sp, color = PhoneTextHint, modifier = Modifier.padding(bottom = 8.dp))
                var pendingScore by remember { mutableStateOf(entry.score) }
                PhoneScoreGrid(
                    currentScore = pendingScore,
                    onScoreSelected = { score ->
                        pendingScore = score
                        viewModel.updateShikimoriScore(entry.id.takeIf { it != 0 }, entry.anime!!.id, score)
                    }
                )
            }
            Divider(color = PhoneSurface2)

            Row(
                modifier = Modifier.fillMaxWidth().clickable {
                    viewModel.removeShikimoriEntry(entry.id)
                    actionEntry = null
                }.padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                Text("Удалить из списка", fontSize = 14.sp, color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showControls) {
        ADSheet(onDismiss = { showControls = false }, containerColor = PhoneSurface) {
            MyListControlsSheet(
                currentSort = sort, currentFilters = filters,
                onApply = { s, f -> viewModel.setSort(s); viewModel.setListFilters(f); showControls = false }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun MyListControlsSheet(currentSort: MyListSort, currentFilters: MyListFilters, onApply: (MyListSort, MyListFilters) -> Unit) {
    var sort by remember { mutableStateOf(currentSort) }
    var filters by remember { mutableStateOf(currentFilters) }

    Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Text("Сортировка и фильтры", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PhoneTextPrimary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        Divider(color = PhoneSurface2)

        Text("Сортировка", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PhoneTextHint, modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp))
        FlowRow(modifier = Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(MyListSort.UPDATED_AT to "По дате", MyListSort.TITLE to "По названию", MyListSort.PERSONAL_SCORE to "По моей оценке").forEach { (value, label) ->
                FilterChip(selected = sort == value, onClick = { sort = value }, label = { Text(label, fontSize = 12.sp) })
            }
        }

        Text("Тип", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PhoneTextHint, modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp))
        FlowRow(modifier = Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("tv" to "Сериал", "movie" to "Фильм", "ova" to "OVA", "ona" to "ONA", "special" to "Спешл", "music" to "Клип").forEach { (value, label) ->
                FilterChip(
                    selected = value in filters.kindIds,
                    onClick = { filters = filters.copy(kindIds = if (value in filters.kindIds) filters.kindIds - value else filters.kindIds + value) },
                    label = { Text(label, fontSize = 12.sp) }
                )
            }
        }

        Text("Моя оценка", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PhoneTextHint, modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp))
        FlowRow(modifier = Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..10).forEach { value ->
                FilterChip(
                    selected = value in filters.scoreValues,
                    onClick = { filters = filters.copy(scoreValues = if (value in filters.scoreValues) filters.scoreValues - value else filters.scoreValues + value) },
                    label = { Text(value.toString(), fontSize = 12.sp) }
                )
            }
        }

        Button(onClick = { onApply(sort, filters) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)) { Text("Применить") }
    }
}

// ─── История ─────────────────────────────────────────────────────────────────

@Composable
private fun HistoryList(history: List<ShikimoriHistoryEntry>) {
    if (history.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("История пуста", color = PhoneTextHint, fontSize = 14.sp) }
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = PhoneDim.ScreenPad, vertical = 8.dp)) {
        items(history, key = { it.id }) { entry ->
            val target = entry.target
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (target != null) {
                    Box(Modifier.width(40.dp).height(56.dp).clip(RoundedCornerShape(6.dp)).background(PhoneSurface2)) {
                        PhonePosterImage(url = target.image.previewUrl, contentDescription = null, fallbackLabel = target.displayName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(target?.displayName ?: "—", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PhoneTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(entry.description, fontSize = 11.sp, color = PhoneTextHint, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
    }
}

// ─── Карточка ────────────────────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListTileCard(
    entry: ShikimoriUserRateEntry,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val anime = entry.anime ?: return
    val total = anime.episodes
    val progress = if (total > 0) entry.episodes.toFloat() / total else 0f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(2f / 3f)
            .adClickable(shape = RoundedCornerShape(PhoneDim.RadiusCard), onClick = onClick, onLongClick = onLongClick)
            .background(PhoneSurface2)
    ) {
        PhonePosterImage(url = anime.image.previewUrl, contentDescription = anime.displayName, fallbackLabel = anime.displayName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())

        Box(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.55f).align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD000000))))
        )

        if (entry.episodes > 0) {
            Box(
                modifier = Modifier.padding(5.dp).align(Alignment.TopStart).background(PhoneGreen.copy(alpha = .9f), RoundedCornerShape(PhoneDim.RadiusBadge)).padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(text = "${entry.episodes}/${if (total > 0) total else "?"}", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        if (entry.score > 0) {
            Row(
                modifier = Modifier.padding(5.dp).align(Alignment.TopEnd).background(PhoneSurface.copy(alpha = 0.92f), RoundedCornerShape(PhoneDim.RadiusBadge)).padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("★", color = PhoneAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(2.dp))
                Text(entry.score.toString(), fontSize = 11.sp, color = PhoneTextPrimary, fontWeight = FontWeight.Bold)
            }
        }

        Column(modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(horizontal = 6.dp, vertical = 6.dp)) {
            Text(text = anime.displayName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 13.sp)
            if (progress > 0f) {
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = progress, modifier = Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(1.dp)),
                    color = PhoneGreen, trackColor = Color.White.copy(alpha = .3f)
                )
            }
        }
    }
}

@Composable
private fun EmptyListState() {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Rounded.BookmarkBorder, null, tint = PhoneTextHint, modifier = Modifier.size(52.dp))
        Spacer(Modifier.height(12.dp))
        Text("Список пуст", fontSize = 15.sp, color = PhoneTextHint)
        Text("Добавляйте аниме через карточку", fontSize = 12.sp, color = PhoneTextHint, modifier = Modifier.padding(top = 4.dp))
    }
}
