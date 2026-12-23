package com.techlads.composetv.phone.v2

import com.techlads.composetv.data.network.label
import androidx.activity.ComponentActivity
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.techlads.composetv.phone.theme.PhonePosterImage
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.techlads.composetv.data.model.ShikimoriUserRateEntry
import com.techlads.composetv.data.download.DownloadEntity
import com.techlads.composetv.features.favorites.DownloadedTitle
import com.techlads.composetv.features.favorites.DownloadsViewModel
import com.techlads.composetv.features.favorites.FavoritesViewModel
import com.techlads.composetv.features.player.DownloadedPlayback
import com.techlads.composetv.features.favorites.MyListFilters
import com.techlads.composetv.features.favorites.MyListSort
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.ui.common.design.ADSheet
import com.techlads.composetv.ui.common.design.adClickable

private val SORT_OPTIONS = listOf(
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

private val ToolbarHeight = 40.dp

/** Строка таблицы «Моих списков»: постер, название, тип и год, мой прогресс и оценка, рейтинг справа. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MyListRow(entry: ShikimoriUserRateEntry, onClick: () -> Unit, onLongClick: () -> Unit) {
    val anime = entry.anime ?: return
    val shape = RoundedCornerShape(Ph.RadiusLg)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(AppPalette.surface)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(Ph.Sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PhonePosterImage(
            url = anime.image.previewUrl, contentDescription = null, fallbackLabel = anime.displayName,
            modifier = Modifier.size(56.dp, 80.dp).clip(RoundedCornerShape(Ph.RadiusSm)),
        )
        Column(Modifier.weight(1f).padding(horizontal = Ph.Md)) {
            Text(anime.displayName, color = AppPalette.textPrimary, style = PhText.Body, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val meta = listOf(kindName(anime.kind), anime.airedOn?.take(4).orEmpty()).filter { it.isNotEmpty() }
            if (meta.isNotEmpty()) Text(meta.joinToString(" · "), color = AppPalette.textSecondary, style = PhText.Meta, modifier = Modifier.padding(top = Ph.Xs))
            val total = anime.episodes
            val mine = listOfNotNull(
                if (entry.episodes > 0) "Серий: ${entry.episodes}/${if (total > 0) total.toString() else "?"}" else null,
                if (entry.score > 0) "Моя оценка: ${entry.score}" else null,
            )
            if (mine.isNotEmpty()) Text(mine.joinToString(" · "), color = AppPalette.textSecondary, style = PhText.Meta, modifier = Modifier.padding(top = 2.dp))
        }
        if ((anime.scoreValue ?: 0.0) > 0.0) {
            Text("★ ${anime.score}", color = AppPalette.warmInk, style = PhText.Button, modifier = Modifier.padding(end = Ph.Sm))
        }
    }
}

/** Мои списки: вкладки статусов, поиск по названию, сортировка, фильтры и сетка постеров. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhMyListScreen(
    onSeriesClick: (Int) -> Unit,
    onPlayDownloaded: () -> Unit = {},
    viewModel: FavoritesViewModel = hiltViewModel(LocalContext.current as ComponentActivity),
    downloads: DownloadsViewModel = hiltViewModel(LocalContext.current as ComponentActivity),
) {
    val panels by viewModel.shikimoriPanels.collectAsState()
    val totals by viewModel.totalCounts.collectAsState()
    val statuses by viewModel.panelOrder.collectAsState()
    val sort by viewModel.sort.collectAsState()
    val filters by viewModel.listFilters.collectAsState()
    val nick by viewModel.nickname.collectAsState()

    // Вкладка «Скачано»: появляется, только когда есть скачанное или очередь; без сети открывается сама.
    val offline by viewModel.offline.collectAsState()
    val dataMode by viewModel.dataMode.collectAsState()
    val lastSync by viewModel.lastSync.collectAsState()
    val pendingSync by viewModel.pendingSync.collectAsState()
    val hasDownloads by downloads.hasAny.collectAsState()
    val dlQueue by downloads.queue.collectAsState()
    val dlTitles by downloads.titles.collectAsState()
    var inDownloads by rememberSaveable { mutableStateOf(false) }
    var openTitleId by rememberSaveable { mutableStateOf<Long?>(null) }
    var confirmDelete by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    val context = LocalContext.current

    var tab by rememberSaveable { mutableStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var menuEntry by remember { mutableStateOf<ShikimoriUserRateEntry?>(null) }
    var showFilters by remember { mutableStateOf(false) }
    // Планшет: переключатель «сетка / таблица»; таблица — строки в 1–2 колонки.
    val tablet = !rememberIsPhone()
    var asList by rememberSaveable { mutableStateOf(false) }
    val columns = rememberPosterColumns(if (tablet && showFilters) PhFiltersPanelWidth else 0.dp)
    val listColumns = if (columns >= 5) 2 else 1
    val genres by viewModel.genres.collectAsState()
    val studios by viewModel.studios.collectAsState()
    LaunchedEffect(showFilters) { if (showFilters) viewModel.loadFilterReferenceData() }

    val index = tab.coerceIn(0, (statuses.size - 1).coerceAtLeast(0))
    val status = statuses.getOrNull(index)

    LaunchedEffect(Unit) {
        viewModel.loadAllShikimoriStatuses()
        viewModel.refreshPanelOrder()
    }
    LaunchedEffect(status) { if (status != null) viewModel.setActiveTab(status) }

    val panel = status?.let { panels[it] }
    val error = panel?.error
    val noNetwork = offline || (error != null && panels.values.all { it.items.isEmpty() })
    LaunchedEffect(noNetwork, hasDownloads) { if (noNetwork && hasDownloads) inDownloads = true }
    LaunchedEffect(hasDownloads) { if (!hasDownloads) inDownloads = false }
    val filterError = panel?.filterError
    val source = panel?.items.orEmpty().filter { it.anime != null }
    val needle = query.trim()
    val shown = if (needle.isEmpty()) source else source.filter {
        val anime = it.anime!!
        anime.displayName.contains(needle, ignoreCase = true) || anime.name.contains(needle, ignoreCase = true)
    }
    val total = maxOf(status?.let { totals[it] } ?: 0, source.size)
    // Число включённых разделов панели. «Без 18+» и «Мой список» к спискам не относятся.
    val activeFilters = filters.panel.activeGroups.count { it.first != "Без 18+" && it.first != "Мой список" } +
        (if (filters.scoreValues.isNotEmpty()) 1 else 0)
    val allTitles = statuses.sumOf { totals[it] ?: 0 }

    Row(Modifier.fillMaxSize()) {
    Box(Modifier.weight(1f).fillMaxHeight()) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(if (asList) listColumns else columns),
        modifier = Modifier.fillMaxSize().background(AppPalette.bg),
        contentPadding = PaddingValues(Ph.Lg),
        verticalArrangement = Arrangement.spacedBy(if (asList) Ph.Sm else Ph.Xl),
        horizontalArrangement = Arrangement.spacedBy(Ph.Lg),
    ) {
        full {
            Column(verticalArrangement = Arrangement.spacedBy(Ph.Md)) {
                // Заголовок и счётчик в одной строке, чтобы до постеров не приходилось тянуться.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Ph.Sm)) {
                    Text("Мои списки", color = AppPalette.textPrimary, style = PhText.Title, modifier = Modifier.alignByBaseline())
                    val subtitle = listOfNotNull(titlesCount(allTitles).takeIf { allTitles > 0 }, nick.takeIf { it.isNotBlank() })
                    if (subtitle.isNotEmpty()) {
                        Text(
                            subtitle.joinToString(" · "), color = AppPalette.textSecondary, style = PhText.Meta,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.alignByBaseline(),
                        )
                    }
                    if (tablet) {
                        Spacer(Modifier.weight(1f))
                        CatViewToggle(asList, labeled = true) { asList = it }
                    }
                }
                // Разделы переносятся на вторую строку: «Отложено» и «Брошено» не прячутся за краем экрана.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Ph.Xs), verticalArrangement = Arrangement.spacedBy(Ph.Xs)) {
                    if (hasDownloads) {
                        StatusChip("Скачано", dlTitles.sumOf { it.episodes.size }.takeIf { it > 0 }?.toString(), selected = inDownloads) { inDownloads = true }
                    }
                    statuses.forEachIndexed { i, s ->
                        StatusChip(s.title, totals[s]?.toString(), selected = !inDownloads && i == index) { tab = i; inDownloads = false }
                    }
                }
                if (!inDownloads) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Ph.Sm), verticalAlignment = Alignment.CenterVertically) {
                    SearchField(query, { query = it }, if (tablet) Modifier.width(280.dp) else Modifier.weight(1f))
                    SortButton(sort, viewModel::setSort)
                    SquareButton(
                        icon = Icons.Rounded.Tune,
                        description = "Фильтры",
                        count = activeFilters,
                    ) { showFilters = true }
                }
                // «Найдено» нужно, только когда список сужен поиском или фильтрами.
                if ((needle.isNotEmpty() || activeFilters > 0) && panel != null && error == null && source.isNotEmpty()) {
                    Text(
                        buildAnnotatedString {
                            append("Найдено: ")
                            withStyle(SpanStyle(color = AppPalette.textPrimary)) { append("${shown.size}") }
                            append(" / $total")
                        },
                        color = AppPalette.textSecondary, style = PhText.Meta,
                    )
                }
            }
        }

        if (inDownloads && tablet) downloadsTabTwoColumn(
            queue = dlQueue, titles = dlTitles, offline = noNetwork, offlineLabel = dataMode.label(lastSync, pendingSync),
            openTitleId = openTitleId,
            onSelectTitle = { id -> openTitleId = id },
            onPlay = { e ->
                if (DownloadedPlayback.prepare(
                        downloads.repository, e, onWatched = { downloads.markWatched(e) },
                        siblings = downloads.titles.value.firstOrNull { it.shikimoriId == e.shikimoriId }?.episodes.orEmpty(),
                        markWatched = downloads::markWatched,
                    )
                ) onPlayDownloaded()
                else android.widget.Toast.makeText(context, "Файл серии не найден. Удалите её и скачайте заново", android.widget.Toast.LENGTH_LONG).show()
            },
            onPause = { id -> downloads.pause(id) },
            onRetry = { id -> downloads.retry(id) },
            onDeleteEpisode = { e -> confirmDelete = "Удалить серию ${e.episode}?" to { downloads.delete(e.id); Unit } },
            onDeleteTitle = { t -> confirmDelete = "Удалить «${t.title}» с устройства?" to { downloads.deleteTitle(t); Unit } },
        ) else if (inDownloads) downloadsTabItems(
            queue = dlQueue, titles = dlTitles, offline = noNetwork, offlineLabel = dataMode.label(lastSync, pendingSync),
            openTitleId = openTitleId,
            onToggleTitle = { id -> openTitleId = if (openTitleId == id) null else id },
            onPlay = { e ->
                if (DownloadedPlayback.prepare(
                        downloads.repository, e, onWatched = { downloads.markWatched(e) },
                        siblings = downloads.titles.value.firstOrNull { it.shikimoriId == e.shikimoriId }?.episodes.orEmpty(),
                        markWatched = downloads::markWatched,
                    )
                ) onPlayDownloaded()
                else android.widget.Toast.makeText(context, "Файл серии не найден. Удалите её и скачайте заново", android.widget.Toast.LENGTH_LONG).show()
            },
            onPause = { id -> downloads.pause(id) },
            onRetry = { id -> downloads.retry(id) },
            onDeleteEpisode = { e -> confirmDelete = "Удалить серию ${e.episode}?" to { downloads.delete(e.id); Unit } },
            onDeleteTitle = { t -> confirmDelete = "Удалить «${t.title}» с устройства?" to { downloads.deleteTitle(t); Unit } },
        ) else when {
            panel == null || ((panel.isLoading || panel.isFiltering) && panel.items.isEmpty()) -> full { Skeleton(columns) }
            error != null -> full { Retry(error) { status?.let(viewModel::loadShikimoriStatus) } }
            filterError != null -> full { Retry(filterError) { viewModel.retryFilterIds() } }
            shown.isEmpty() -> full {
                if (activeFilters == 0 && needle.isEmpty()) Placeholder("Список пуст", "Добавляйте аниме через карточку тайтла")
                else Placeholder("Ничего не найдено", "Измените поиск или фильтры")
            }
            else -> items(shown, key = { it.anime!!.id }) { entry ->
                val anime = entry.anime!!
                val episodes = anime.episodes
                if (asList) {
                    MyListRow(entry, onClick = { onSeriesClick(anime.id) }, onLongClick = { menuEntry = entry })
                } else PhPosterCard(
                    anime = anime,
                    onClick = { onSeriesClick(anime.id) },
                    onLongClick = { menuEntry = entry },
                    badge = if (entry.episodes > 0) "${entry.episodes}/${if (episodes > 0) episodes.toString() else "?"}" else null,
                    caption = if (entry.score > 0) "Моя оценка: ${entry.score}" else null,
                    progress = if (episodes > 0) entry.episodes.toFloat() / episodes else 0f,
                )
            }
        }
    }

    }
    if (showFilters) {
        CatFiltersDialog(
            filters = filters.panel,
            genres = genres,
            studios = studios,
            footer = when {
                panel == null || panel.isLoading || panel.isFiltering -> "Загрузка…"
                panel.filterError != null -> "Не удалось применить фильтры"
                else -> "Найдено: ${shown.size}"
            },
            onChange = { viewModel.setListFilters(filters.copy(panel = it)) },
            onReset = { viewModel.setListFilters(MyListFilters()) },
            onClose = { showFilters = false },
            myScores = filters.scoreValues,
            onMyScores = { viewModel.setListFilters(filters.copy(scoreValues = it)) },
            docked = tablet,
        )
    }
    }

    confirmDelete?.let { (text, action) ->
        ConfirmDeleteSheet(text, onConfirm = { action(); confirmDelete = null }, onDismiss = { confirmDelete = null })
    }

    menuEntry?.let { entry ->
        val anime = entry.anime ?: return@let
        ADSheet(onDismiss = { menuEntry = null }, containerColor = AppPalette.surface) {
            var score by remember(entry.id) { mutableStateOf(entry.score) }
            Column(Modifier.padding(horizontal = Ph.Lg).padding(bottom = Ph.Xl)) {
                Text(anime.displayName, color = AppPalette.textPrimary, style = PhText.Heading, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("Оценка", color = AppPalette.textSecondary, style = PhText.Meta, modifier = Modifier.padding(top = Ph.Lg, bottom = Ph.Sm))
                ScoreGrid(score) {
                    score = it
                    viewModel.updateShikimoriScore(entry.id.takeIf { id -> id != 0 }, anime.id, it)
                }
                Row(
                    Modifier.padding(top = Ph.Lg).fillMaxWidth().height(Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg))
                        .adClickable {
                            viewModel.removeShikimoriEntry(entry.id)
                            menuEntry = null
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Delete, null, tint = AppPalette.red, modifier = Modifier.size(20.dp))
                    Text("Удалить из списка", color = AppPalette.red, style = PhText.Body, modifier = Modifier.padding(start = Ph.Md))
                }
            }
        }
    }
}

private fun LazyGridScope.full(content: @Composable LazyGridItemScope.() -> Unit) =
    item(span = { GridItemSpan(maxLineSpan) }, content = content)

private fun titlesCount(n: Int): String {
    val word = when {
        n % 100 in 11..19 -> "тайтлов"
        n % 10 == 1 -> "тайтл"
        n % 10 in 2..4 -> "тайтла"
        else -> "тайтлов"
    }
    return "$n $word"
}

@Composable
private fun StatusChip(title: String, count: String?, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.height(Ph.ButtonHeight).clip(RoundedCornerShape(Ph.RadiusLg))
            .background(if (selected) AppPalette.greenTint else AppPalette.bg)
            .adClickable(onClick = onClick).padding(horizontal = Ph.Md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = AppPalette.textPrimary, style = PhText.Button, maxLines = 1)
        if (count != null) Text(count, color = AppPalette.textSecondary, style = PhText.Meta, modifier = Modifier.padding(start = Ph.Sm))
    }
}

@Composable
internal fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier, placeholder: String = "Поиск…") {
    val shape = RoundedCornerShape(Ph.RadiusLg)
    Row(
        modifier.height(ToolbarHeight).clip(shape).border(1.dp, AppPalette.line, shape).padding(start = Ph.Md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, null, tint = AppPalette.textSecondary, modifier = Modifier.size(16.dp))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = PhText.Body.copy(color = AppPalette.textPrimary),
            cursorBrush = SolidColor(AppPalette.greenPrimary),
            modifier = Modifier.weight(1f).padding(start = Ph.Sm),
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, color = AppPalette.textSecondary, style = PhText.Body)
                    field()
                }
            },
        )
        if (value.isNotEmpty()) {
            Box(Modifier.size(Ph.ButtonHeight).adClickable { onChange("") }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, "Очистить", tint = AppPalette.textSecondary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** Квадратная кнопка-значок в строке поиска; [count] > 0 — подсветка и число включённых фильтров. */
@Composable
private fun SquareButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    count: Int = 0,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(Ph.RadiusLg)
    Box(
        Modifier.size(ToolbarHeight).clip(shape)
            .background(if (count > 0) AppPalette.greenTint else Color.Transparent)
            .border(1.dp, AppPalette.line, shape)
            .adClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = AppPalette.textPrimary, modifier = Modifier.size(20.dp))
        if (count > 0) {
            Text(
                count.toString(), color = AppPalette.greenPrimary, style = PhText.Nav,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = Ph.Xs),
            )
        }
    }
}

@Composable
private fun SortButton(sort: MyListSort, onSort: (MyListSort) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        SquareButton(icon = Icons.Rounded.SwapVert, description = "Сортировка") { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SORT_OPTIONS.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label, style = PhText.Body) },
                    onClick = { open = false; onSort(value) },
                    trailingIcon = if (value == sort) {
                        { Icon(Icons.Rounded.Check, null, tint = AppPalette.greenPrimary) }
                    } else null,
                )
            }
        }
    }
}

@Composable
private fun Skeleton(columns: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(Ph.Lg)) {
        repeat(columns) {
            Box(Modifier.weight(1f).aspectRatio(2f / 3f).clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.surfaceVar))
        }
    }
}

@Composable
private fun Retry(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Ph.RadiusLg)).adClickable(onClick = onRetry).padding(Ph.Lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, color = AppPalette.textSecondary, style = PhText.Body, textAlign = TextAlign.Center)
        Text("Нажмите, чтобы повторить", color = AppPalette.greenPrimary, style = PhText.Button, modifier = Modifier.padding(top = Ph.Sm))
    }
}

@Composable
private fun Placeholder(title: String, hint: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = Ph.Xl), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Rounded.BookmarkBorder, null, tint = AppPalette.textSecondary, modifier = Modifier.size(48.dp))
        Text(title, color = AppPalette.textPrimary, style = PhText.Heading, modifier = Modifier.padding(top = Ph.Md))
        Text(hint, color = AppPalette.textSecondary, style = PhText.Meta, textAlign = TextAlign.Center, modifier = Modifier.padding(top = Ph.Xs))
    }
}

/** Оценка 1–10, повторное нажатие на выбранную снимает её (0 = без оценки). */
@Composable
private fun ScoreGrid(current: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Ph.Sm)) {
        (0..1).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Ph.Sm)) {
                (1..5).forEach { col ->
                    val value = row * 5 + col
                    val selected = value == current
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(Ph.RadiusXl))
                            .background(if (selected) AppPalette.greenPrimary else AppPalette.surfaceVar)
                            .adClickable { onSelect(if (selected) 0 else value) },
                        contentAlignment = Alignment.Center,
                    ) { Text(value.toString(), color = if (selected) Color.White else AppPalette.textPrimary, style = PhText.Heading) }
                }
            }
        }
    }
}
