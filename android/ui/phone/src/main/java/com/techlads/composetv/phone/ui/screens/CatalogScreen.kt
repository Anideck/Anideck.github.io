package com.techlads.composetv.phone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import com.techlads.composetv.data.model.ShikimoriRateStatus
import com.techlads.composetv.features.catalog.CATALOG_DURATION_OPTIONS
import com.techlads.composetv.features.catalog.CATALOG_KIND_OPTIONS
import com.techlads.composetv.features.catalog.CATALOG_ORDER_OPTIONS
import com.techlads.composetv.features.catalog.CATALOG_RATING_OPTIONS
import com.techlads.composetv.features.catalog.CATALOG_STATUS_OPTIONS
import com.techlads.composetv.features.catalog.CatalogFilters
import com.techlads.composetv.features.catalog.CatalogViewModel
import com.techlads.composetv.features.catalog.MY_LIST_NONE
import com.techlads.composetv.features.catalog.MY_LIST_NONE_LABEL
import com.techlads.composetv.features.catalog.catalogYearOptions
import com.techlads.composetv.features.catalog.FilterOption
import com.techlads.composetv.features.catalog.recentSeasonOptions
import com.techlads.composetv.phone.theme.*
import com.techlads.composetv.phone.ui.components.ShikimoriGridAnimeCard
import com.techlads.composetv.ui.common.design.ADSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    onSeriesClick: (Int) -> Unit,
    viewModel: CatalogViewModel = hiltViewModel()
) {
    val items     by viewModel.items.collectAsState()
    val filters   by viewModel.filters.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val genres    by viewModel.genres.collectAsState()
    val studios   by viewModel.studios.collectAsState()

    val cols = when (rememberWindowWidthClass()) {
        WindowWidthClass.EXPANDED -> 5
        WindowWidthClass.MEDIUM   -> 4
        WindowWidthClass.COMPACT  -> 3
    }

    var showFilterSheet by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(PhoneBg)) {
        Column(modifier = Modifier.background(PhoneSurface)) {
            // Раньше заголовок и обе кнопки жили в одном ряду через SpaceBetween — на узком
            // экране "Фильтры" не помещалась и переносила текст ("Филь/тры"), кнопки визуально
            // наезжали друг на друга. Теперь заголовок и кнопки — отдельные строки.
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Каталог", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = PhoneTextPrimary)
                Text("${items.size} тайтлов", fontSize = 12.sp, color = PhoneTextHint, modifier = Modifier.padding(bottom = 10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Сортировка — раньше была внутри выпадающего фильтра, теперь отдельная
                    // кнопка на экране (искать её среди фильтров было неудобно).
                    Box(Modifier.weight(1f)) {
                        OutlinedButton(onClick = { showSortMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Sort, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                CATALOG_ORDER_OPTIONS.firstOrNull { it.value == filters.order }?.label ?: "Сортировка",
                                fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            CATALOG_ORDER_OPTIONS.forEach { opt ->
                                DropdownMenuItem(
                                    text = { Text(opt.label, color = if (opt.value == filters.order) PhoneGreen else PhoneTextPrimary) },
                                    onClick = {
                                        viewModel.applyFilters(filters.copy(order = opt.value))
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedButton(onClick = { showFilterSheet = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.FilterList, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (filters.activeCount > 0) "Фильтры (${filters.activeCount})" else "Фильтры",
                            fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Divider(color = PhoneSurface2)
        }

        if (isLoading && items.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PhoneGreen)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                contentPadding = PaddingValues(PhoneDim.ScreenPad),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(items, key = { it.id }) { anime ->
                    ShikimoriGridAnimeCard(anime = anime, onClick = { onSeriesClick(anime.id) })
                }
                if (isLoading) {
                    item {
                        Box(Modifier.fillMaxWidth().height(PhoneDim.GridCardH), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = PhoneGreen, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        }
                    }
                }
                if (!isLoading && items.isNotEmpty()) {
                    item { LaunchedEffect(items.size) { viewModel.loadMore() } }
                }
            }
        }
    }

    if (showFilterSheet) {
        CatalogFilterSheet(
            current = filters,
            genreOptions = genres.map { FilterOption(it.id.toString(), it.russian.ifBlank { it.name }) },
            studioOptions = studios.map { FilterOption(it.id.toString(), it.name) },
            onApply = { viewModel.applyFilters(it); showFilterSheet = false },
            onDismiss = { showFilterSheet = false }
        )
    }
}

// ═══════════════════════════════ Экран фильтров ════════════════════════════════

/**
 * Редизайн по спеке: жанры/студии/сезон — подменю с поиском+галками+счётчиком выбранного;
 * статус/тип/рейтинг/длительность/мой статус — инлайн 2-колоночная сетка с галками;
 * оценка — отдельное поле, клик открывает диапазон "от-до"; кнопки Применить/Сбросить
 * прилипают к низу листа, видны всегда при скролле остального контента.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogFilterSheet(
    current: CatalogFilters,
    genreOptions: List<FilterOption>,
    studioOptions: List<FilterOption>,
    onApply: (CatalogFilters) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf(current) }
    var openSubmenu by remember { mutableStateOf<SubmenuTarget?>(null) }
    var showScoreDialog by remember { mutableStateOf(false) }

    ADSheet(onDismiss = onDismiss, containerColor = PhoneSurface) {
        Column(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.92f)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Фильтры", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PhoneTextPrimary)
            }
            Divider(color = PhoneSurface2)

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 12.dp)
            ) {
                SubmenuField(
                    title = "Жанры",
                    selectedCount = draft.genreIds.size,
                    onClick = { openSubmenu = SubmenuTarget.GENRES }
                )
                SubmenuField(
                    title = "Студии",
                    selectedCount = draft.studioIds.size,
                    onClick = { openSubmenu = SubmenuTarget.STUDIOS }
                )
                SubmenuField(
                    title = "Сезон",
                    selectedCount = draft.seasonIds.size,
                    onClick = { openSubmenu = SubmenuTarget.SEASON }
                )
                SubmenuField(
                    title = "Год",
                    selectedCount = draft.yearIds.size,
                    onClick = { openSubmenu = SubmenuTarget.YEAR }
                )

                CheckboxGrid2Col(
                    title = "Статус",
                    options = CATALOG_STATUS_OPTIONS,
                    selected = draft.statusIds,
                    onToggle = { v -> draft = draft.copy(statusIds = draft.statusIds.toggle(v)) }
                )
                CheckboxGrid2Col(
                    title = "Тип",
                    options = CATALOG_KIND_OPTIONS,
                    selected = draft.kindIds,
                    onToggle = { v -> draft = draft.copy(kindIds = draft.kindIds.toggle(v)) }
                )

                ScoreRangeField(
                    scoreMin = draft.scoreMin,
                    scoreMax = draft.scoreMax,
                    onClick = { showScoreDialog = true }
                )

                CheckboxGrid2Col(
                    title = "Возрастной рейтинг",
                    options = CATALOG_RATING_OPTIONS,
                    selected = draft.ratingIds,
                    onToggle = { v -> draft = draft.copy(ratingIds = draft.ratingIds.toggle(v)) }
                )
                CheckboxGrid2Col(
                    title = "Длительность серии",
                    options = CATALOG_DURATION_OPTIONS,
                    selected = draft.durationIds,
                    onToggle = { v -> draft = draft.copy(durationIds = draft.durationIds.toggle(v)) }
                )
                CheckboxGrid2Col(
                    title = "Мой статус",
                    options = listOf(FilterOption(MY_LIST_NONE, MY_LIST_NONE_LABEL)) +
                        ShikimoriRateStatus.entries.map { FilterOption(it.apiValue, it.title) },
                    selected = draft.myListStatusIds,
                    onToggle = { v -> draft = draft.copy(myListStatusIds = draft.myListStatusIds.toggle(v)) }
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Контент 18+", fontSize = 14.sp, color = PhoneTextPrimary, modifier = Modifier.weight(1f))
                    Switch(checked = !draft.censored, onCheckedChange = { draft = draft.copy(censored = !it) })
                }
            }

            // Sticky-футер: применить/сбросить — двумя цветами, видны всегда, не уезжают
            // при скролле длинного списка фильтров.
            Divider(color = PhoneSurface2)
            Row(
                modifier = Modifier.fillMaxWidth().background(PhoneSurface).padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { draft = CatalogFilters() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PhoneRed),
                    border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(PhoneRed))
                ) { Text("Сбросить") }
                Button(
                    onClick = { onApply(draft) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PhoneGreen)
                ) { Text("Применить") }
            }
        }
    }

    when (openSubmenu) {
        SubmenuTarget.GENRES -> SearchableChecklistDialog(
            title = "Жанры",
            options = genreOptions,
            selected = draft.genreIds.map { it.toString() }.toSet(),
            onToggle = { v -> draft = draft.copy(genreIds = draft.genreIds.toggleInt(v.toInt())) },
            onDismiss = { openSubmenu = null }
        )
        SubmenuTarget.STUDIOS -> SearchableChecklistDialog(
            title = "Студии",
            options = studioOptions,
            selected = draft.studioIds.map { it.toString() }.toSet(),
            onToggle = { v -> draft = draft.copy(studioIds = draft.studioIds.toggleInt(v.toInt())) },
            onDismiss = { openSubmenu = null }
        )
        SubmenuTarget.SEASON -> SearchableChecklistDialog(
            title = "Сезон",
            options = recentSeasonOptions(20),
            selected = draft.seasonIds,
            // Сезон и год взаимоисключаются: параметр season у Shikimori один.
            onToggle = { v -> draft = draft.copy(seasonIds = draft.seasonIds.toggle(v), yearIds = emptySet()) },
            onDismiss = { openSubmenu = null }
        )
        SubmenuTarget.YEAR -> SearchableChecklistDialog(
            title = "Год",
            options = catalogYearOptions(40),
            selected = draft.yearIds,
            onToggle = { v -> draft = draft.copy(yearIds = draft.yearIds.toggle(v), seasonIds = emptySet()) },
            onDismiss = { openSubmenu = null }
        )
        null -> {}
    }

    if (showScoreDialog) {
        ScoreRangeDialog(
            scoreMin = draft.scoreMin,
            scoreMax = draft.scoreMax,
            onApply = { min, max -> draft = draft.copy(scoreMin = min, scoreMax = max); showScoreDialog = false },
            onDismiss = { showScoreDialog = false }
        )
    }
}

private enum class SubmenuTarget { GENRES, STUDIOS, SEASON, YEAR }

private fun Set<String>.toggle(value: String): Set<String> = if (value in this) this - value else this + value
private fun Set<Int>.toggleInt(value: Int): Set<Int> = if (value in this) this - value else this + value

// ─── Строка-подменю (жанры/студии/сезон) — с счётчиком выбранного справа ──────

@Composable
private fun SubmenuField(title: String, selectedCount: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 14.sp, color = PhoneTextPrimary, modifier = Modifier.weight(1f))
        if (selectedCount > 0) {
            Box(
                modifier = Modifier.background(PhoneGreenBg, RoundedCornerShape(999.dp)).padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(selectedCount.toString(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PhoneGreen)
            }
            Spacer(Modifier.width(6.dp))
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = PhoneTextHint, modifier = Modifier.size(18.dp))
    }
    Divider(color = PhoneSurface2, modifier = Modifier.padding(horizontal = 16.dp))
}

/** Полноэкранное подменю: поиск сверху + список с галками — для Жанров/Студий/Сезона. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchableChecklistDialog(
    title: String,
    options: List<FilterOption>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, options) {
        if (query.isBlank()) options else options.filter { it.label.contains(query, ignoreCase = true) }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(modifier = Modifier.fillMaxSize().background(PhoneBg)) {
            Row(
                modifier = Modifier.fillMaxWidth().background(PhoneSurface).padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.ArrowBack, null, tint = PhoneTextSecondary) }
                Text(
                    if (selected.isNotEmpty()) "$title (${selected.size})" else title,
                    fontSize = 17.sp, fontWeight = FontWeight.Bold, color = PhoneTextPrimary
                )
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                placeholder = { Text("Поиск…") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, null) }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
            // Checkbox из Material3 по умолчанию тянет за собой минимальный тап-таргет ~48dp —
            // с padding(vertical=13dp) поверх это давало ~70+dp на строку. На списке студий
            // (сотни записей) эти "невидимые" отступы складывались в ощутимо длинный список
            // с явно избыточными пробелами между пунктами (см. допрос про этот баг).
            CompositionLocalProvider(LocalMinimumInteractiveComponentEnforcement provides false) {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(filtered, key = { it.value }) { opt ->
                        val isSelected = opt.value in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggle(opt.value) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isSelected, onCheckedChange = { onToggle(opt.value) },
                                colors = CheckboxDefaults.colors(checkedColor = PhoneGreen),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(opt.label, fontSize = 14.sp, color = PhoneTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (filtered.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text("Ничего не найдено", color = PhoneTextHint, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
            Divider(color = PhoneSurface2)
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PhoneGreen)
            ) { Text("Готово") }
        }
    }
}

// ─── 2-колоночная сетка с галками — Статус/Тип/Рейтинг/Длительность/Мой статус ─

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckboxGrid2Col(
    title: String,
    options: List<FilterOption>,
    selected: Set<String>,
    onToggle: (String) -> Unit
) {
    Column(modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)) {
        Text(
            title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PhoneTextHint,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp)
        )
        CompositionLocalProvider(LocalMinimumInteractiveComponentEnforcement provides false) {
            Column(modifier = Modifier.padding(horizontal = 10.dp)) {
                options.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { opt ->
                            val isSelected = opt.value in selected
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onToggle(opt.value) }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected, onCheckedChange = { onToggle(opt.value) },
                                    colors = CheckboxDefaults.colors(checkedColor = PhoneGreen),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(opt.label, fontSize = 12.5.sp, color = PhoneTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (row.size < 2) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

// ─── Оценка: отдельное поле + диапазон от-до ───────────────────────────────────

@Composable
private fun ScoreRangeField(scoreMin: Int?, scoreMax: Int?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Оценка", fontSize = 14.sp, color = PhoneTextPrimary, modifier = Modifier.weight(1f))
        val label = when {
            scoreMin != null && scoreMax != null -> "$scoreMin–$scoreMax"
            scoreMin != null -> "от $scoreMin"
            scoreMax != null -> "до $scoreMax"
            else -> "Любая"
        }
        Text(label, fontSize = 13.sp, color = PhoneTextHint)
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = PhoneTextHint, modifier = Modifier.size(18.dp))
    }
    Divider(color = PhoneSurface2, modifier = Modifier.padding(horizontal = 16.dp))
}

@Composable
private fun ScoreRangeDialog(
    scoreMin: Int?,
    scoreMax: Int?,
    onApply: (Int?, Int?) -> Unit,
    onDismiss: () -> Unit
) {
    var min by remember { mutableStateOf((scoreMin ?: 1).toFloat()) }
    var max by remember { mutableStateOf((scoreMax ?: 10).toFloat()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = PhoneSurface) {
            Column(Modifier.padding(22.dp)) {
                Text("Оценка от и до", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PhoneTextPrimary)
                Spacer(Modifier.height(18.dp))

                Text("От: ${min.toInt()}", fontSize = 13.sp, color = PhoneTextSecondary)
                Slider(
                    value = min, onValueChange = { if (it <= max) min = it },
                    valueRange = 1f..10f, steps = 8,
                    colors = SliderDefaults.colors(thumbColor = PhoneGreen, activeTrackColor = PhoneGreen)
                )
                Spacer(Modifier.height(10.dp))
                Text("До: ${max.toInt()}", fontSize = 13.sp, color = PhoneTextSecondary)
                Slider(
                    value = max, onValueChange = { if (it >= min) max = it },
                    valueRange = 1f..10f, steps = 8,
                    colors = SliderDefaults.colors(thumbColor = PhoneGreen, activeTrackColor = PhoneGreen)
                )

                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { onApply(null, null) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Любая") }
                    Button(
                        onClick = {
                            val lo = min.toInt().takeIf { it > 1 }
                            val hi = max.toInt().takeIf { it < 10 }
                            onApply(lo, hi)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = PhoneGreen)
                    ) { Text("Готово") }
                }
            }
        }
    }
}
