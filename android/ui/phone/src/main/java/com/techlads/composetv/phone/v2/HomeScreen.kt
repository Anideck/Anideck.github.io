package com.techlads.composetv.phone.v2

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.techlads.composetv.features.home.HomeViewModel
import com.techlads.composetv.features.home.ScheduleState
import com.techlads.composetv.features.home.ScheduleViewModel
import com.techlads.composetv.features.home.SectionState
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.utils.AppPreferences
import com.techlads.composetv.utils.VideoMode
import com.techlads.composetv.ui.common.design.adClickable

/** Сколько карточек «Продолжить просмотр» видно сразу; если тайтлов больше, остальные прячутся за «Все · N». */
private const val CONTINUE_VISIBLE = 9

private const val TAB_ONGOING = 0
private const val TAB_SCHEDULE = 1
private const val TAB_TOP = 2
private const val TAB_MY_NEW = 3

/** Вкладки как на ТВ и ПК: Онгоинги · Расписание · Топ рейтинга · Мои новые серии. */
private val TABS = listOf("Онгоинги", "Расписание", "Топ рейтинга", "Мои новые серии")

/** Главная: «Продолжить просмотр», ниже подборки по вкладкам. */
@Composable
fun PhHomeScreen(
    onSeriesClick: (Int) -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
    scheduleViewModel: ScheduleViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val scheduleState by scheduleViewModel.state.collectAsState()
    var tab by rememberSaveable { mutableStateOf(0) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val columns = rememberPosterColumns()

    // ViewModel переживает переключение вкладок, поэтому ряд обновляем при каждом заходе.
    LaunchedEffect(Unit) { viewModel.refreshContinueWatching() }
    // Расписание грузим при первом открытии вкладки, а не на старте главной (как на ТВ).
    LaunchedEffect(tab) { if (tab == TAB_SCHEDULE) scheduleViewModel.ensureLoaded() }

    val continueAll = (state.continueWatching as? SectionState.Success)?.items.orEmpty().filter { it.anime != null }
    val myNew = continueAll.filter { it.anime!!.id in state.continueNew }

    LazyColumn(Modifier.fillMaxSize().background(AppPalette.bg), contentPadding = PaddingValues(Ph.Lg)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                Text("Смотреть сейчас", color = AppPalette.textPrimary, style = PhText.Title, modifier = Modifier.weight(1f))
                // На планшете верхней панели нет, поэтому источник показываем здесь.
                if (!rememberIsPhone()) {
                    val free = AppPreferences(LocalContext.current).videoModeOrNull == VideoMode.FREE
                    Text(
                        "Shikimori · " + if (free) "Бесплатные источники" else "Anime365",
                        color = AppPalette.textSecondary, style = PhText.Meta,
                    )
                }
            }
        }

        when (val cw = state.continueWatching) {
            is SectionState.Loading -> {
                item { SectionTitle("Продолжить просмотр") }
                item { Skeleton(columns) }
            }
            is SectionState.Error -> {
                item { SectionTitle("Продолжить просмотр") }
                item { Text(cw.message, color = AppPalette.textSecondary, style = PhText.Body) }
            }
            is SectionState.Success -> {
                val all = continueAll
                if (all.isNotEmpty()) {
                    val limit = CONTINUE_VISIBLE
                    item {
                        SectionTitle(
                            "Продолжить просмотр",
                            action = when {
                                all.size <= limit -> null
                                expanded -> "Свернуть"
                                else -> "Все · ${all.size}"
                            },
                        ) { expanded = !expanded }
                    }
                    grid(if (expanded) all else all.take(limit), columns) { entry ->
                        val anime = entry.anime!!
                        PhPosterCard(
                            anime = anime,
                            onClick = { onSeriesClick(anime.id) },
                            badge = "${entry.episodes}/${if (anime.episodes > 0) anime.episodes.toString() else "?"}",
                            isNew = anime.id in state.continueNew,
                            caption = state.continueCaptions[anime.id],
                            progress = if (anime.episodes > 0) entry.episodes.toFloat() / anime.episodes else 0f,
                        )
                    }
                }
            }
        }

        item {
            // Все четыре вкладки всегда на экране: делят ширину, длинные подписи переносятся на вторую строку.
            Row(
                Modifier.fillMaxWidth().padding(top = Ph.Lg),
                horizontalArrangement = Arrangement.spacedBy(Ph.Xs),
            ) {
                TABS.forEachIndexed { index, label ->
                    Box(
                        // «Расписание» — одно длинное слово, ему чуть больше места, чтобы не разрывалось.
                        Modifier.weight(if (index == TAB_SCHEDULE) 1.15f else 1f).height(Ph.Touch)
                            .clip(RoundedCornerShape(Ph.RadiusLg))
                            .background(if (tab == index) AppPalette.greenTint else AppPalette.bg)
                            .adClickable { tab = index }.padding(horizontal = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label, color = AppPalette.textPrimary, maxLines = 2, textAlign = TextAlign.Center,
                            style = PhText.Button.copy(fontSize = 12.sp, lineHeight = 16.sp),
                        )
                    }
                }
            }
        }

        when (tab) {
            TAB_SCHEDULE -> scheduleTab(scheduleState, columns, onSeriesClick) { scheduleViewModel.load() }
            TAB_MY_NEW -> myNewTab(state.continueWatching, myNew, state.continueCaptions, columns, onSeriesClick)
            else -> {
                val isTop = tab == TAB_TOP
                val section = if (isTop) state.topRated else state.ongoings
                item {
                    val loaded = section as? SectionState.Success
                    SectionTitle(
                        if (isTop) "Топ по рейтингу" else "Идут сейчас",
                        note = loaded?.let { "${it.items.size}" + if (it.hasMore) "+" else "" },
                    )
                }
                when (section) {
                    is SectionState.Loading -> item { Skeleton(columns) }
                    is SectionState.Error -> item { Text(section.message, color = AppPalette.textSecondary, style = PhText.Body) }
                    is SectionState.Success -> {
                        grid(section.items, columns) { anime ->
                            PhPosterCard(anime = anime, onClick = { onSeriesClick(anime.id) })
                        }
                        if (section.hasMore) {
                            item {
                                MoreButton(section.isLoadingMore) {
                                    if (isTop) viewModel.loadMoreTopRated() else viewModel.loadMoreOngoings()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** «Расписание выхода серий»: дни по порядку, в каждом серии со временем выхода (локальное время). */
private fun LazyListScope.scheduleTab(
    state: ScheduleState,
    columns: Int,
    onSeriesClick: (Int) -> Unit,
    onRetry: () -> Unit,
) {
    item { SectionTitle("Расписание выхода серий", note = "локальное время") }
    when (state) {
        is ScheduleState.Loading -> item { Skeleton(columns) }
        is ScheduleState.Error -> item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(state.message, color = AppPalette.textSecondary, style = PhText.Body)
                Text(
                    "Повторить", color = AppPalette.greenPrimary, style = PhText.Button,
                    modifier = Modifier.adClickable(onClick = onRetry).padding(Ph.Md),
                )
            }
        }
        is ScheduleState.Success -> {
            if (state.days.isEmpty()) {
                item { Text("Расписание пока пусто", color = AppPalette.textSecondary, style = PhText.Body) }
            }
            state.days.forEach { day ->
                item(key = "sd${day.key}") {
                    Text(day.label, color = AppPalette.textPrimary, style = PhText.Heading, modifier = Modifier.padding(top = Ph.Sm, bottom = Ph.Md))
                }
                grid(day.items, columns) { entry ->
                    PhPosterCard(
                        anime = entry.anime,
                        onClick = { onSeriesClick(entry.anime.id) },
                        badge = entry.badge,
                        caption = entry.foot,
                    )
                }
            }
        }
    }
}

/** «Мои новые серии»: тайтлы из «Продолжить просмотр», у которых вышла новая серия. */
private fun LazyListScope.myNewTab(
    source: SectionState<com.techlads.composetv.data.model.ShikimoriUserRateEntry>,
    myNew: List<com.techlads.composetv.data.model.ShikimoriUserRateEntry>,
    captions: Map<Int, String>,
    columns: Int,
    onSeriesClick: (Int) -> Unit,
) {
    item { SectionTitle("Мои новые серии", note = if (source is SectionState.Success) "${myNew.size}" else null) }
    when {
        source is SectionState.Loading -> item { Skeleton(columns) }
        source is SectionState.Error -> item { Text(source.message, color = AppPalette.textSecondary, style = PhText.Body) }
        myNew.isEmpty() -> item { Text("Новых серий пока нет", color = AppPalette.textSecondary, style = PhText.Body) }
        else -> grid(myNew, columns) { entry ->
            val anime = entry.anime!!
            PhPosterCard(
                anime = anime,
                onClick = { onSeriesClick(anime.id) },
                badge = "${entry.episodes}/${if (anime.episodes > 0) anime.episodes.toString() else "?"}",
                isNew = true,
                caption = captions[anime.id],
                progress = if (anime.episodes > 0) entry.episodes.toFloat() / anime.episodes else 0f,
            )
        }
    }
}

/** Сетка построчно: каждая строка отдельный item, чтобы прокрутка не тормозила. */
private fun <T> LazyListScope.grid(items: List<T>, columns: Int, card: @Composable (T) -> Unit) {
    itemsIndexed(items.chunked(columns)) { _, row ->
        Row(Modifier.padding(bottom = Ph.Lg), horizontalArrangement = Arrangement.spacedBy(Ph.Md)) {
            row.forEach { Box(Modifier.weight(1f)) { card(it) } }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun SectionTitle(title: String, note: String? = null, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = Ph.Lg, bottom = Ph.Md), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(3.dp, 20.dp).background(AppPalette.greenPrimary))
        Text(title, color = AppPalette.textPrimary, style = PhText.Heading, modifier = Modifier.weight(1f).padding(start = Ph.Sm))
        if (note != null) Text(note, color = AppPalette.textSecondary, style = PhText.Meta)
        if (action != null) {
            Text(action, color = AppPalette.greenPrimary, style = PhText.Button, modifier = Modifier.adClickable(onClick = onAction).padding(Ph.Sm))
        }
    }
}

@Composable
private fun Skeleton(columns: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(Ph.Md)) {
        repeat(columns) {
            Box(Modifier.weight(1f).aspectRatio(2f / 3f).clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.surfaceVar))
        }
    }
}

@Composable
private fun MoreButton(loading: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.greenTint)
            .adClickable(enabled = !loading, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(20.dp), color = AppPalette.greenPrimary, strokeWidth = 2.dp)
        else Text("Показать ещё", color = AppPalette.textPrimary, style = PhText.Button)
    }
}
