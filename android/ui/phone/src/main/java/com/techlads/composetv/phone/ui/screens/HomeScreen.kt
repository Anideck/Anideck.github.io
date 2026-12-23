@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.techlads.composetv.phone.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.techlads.composetv.data.model.ShikimoriAnime
import com.techlads.composetv.features.home.HomeViewModel
import com.techlads.composetv.features.home.SectionState
import com.techlads.composetv.phone.theme.*
import com.techlads.composetv.phone.ui.components.*
import com.techlads.composetv.ui.common.design.adClickable
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.KeyboardArrowUp

@Composable
fun HomeScreen(
    onSeriesClick: (Int) -> Unit,
    onSearchClick: () -> Unit = {},
    onMomentClick: (momentId: Int, title: String) -> Unit = { _, _ -> },
    onVideoReady: (String) -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    // ViewModel живёт activity-scope через saveState/restoreState нижней навигации, поэтому
    // init{} не перезапустится при повторном заходе — обновляем "Продолжить просмотр" вручную.
    LaunchedEffect(Unit) { viewModel.refreshContinueWatching() }
    val columns = when (rememberWindowWidthClass()) {
        WindowWidthClass.EXPANDED -> 5
        WindowWidthClass.MEDIUM   -> 4
        WindowWidthClass.COMPACT  -> 2
    }
    // «Показать все» в «Продолжить просмотр»: раскрытие на месте, состояние не запоминается (remember, не rememberSaveable).
    var continueExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(PhoneBg),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            if (rememberWindowWidthClass() == WindowWidthClass.COMPACT) {
                // На телефоне бренд, поиск, колокольчик и профиль теперь в общей шапке (PhoneTopBar), здесь только заголовок.
                Text(
                    text = "Смотреть сейчас",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PhoneTextPrimary,
                    modifier = Modifier.padding(start = PhoneDim.ScreenPad, end = PhoneDim.ScreenPad, top = 12.dp, bottom = 12.dp)
                )
            } else {
                // Top bar — brand + search
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PhoneSurface)
                        .padding(start = PhoneDim.ScreenPad, end = 8.dp, top = 10.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = PhoneGreen)) { append("Ani") }
                            withStyle(SpanStyle(color = PhoneTextPrimary)) { append("Deck") }
                        },
                        fontSize   = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier   = Modifier.padding(end = 4.dp)
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(PhoneDim.RadiusChip))
                            .background(PhoneSurface2)
                            .clickable(onClick = onSearchClick)
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = PhoneTextHint, modifier = Modifier.size(16.dp))
                        Text("Поиск аниме...", fontSize = 13.sp, color = PhoneTextHint)
                    }
                    // Колокольчик уведомлений убран отсюда — теперь бейдж живёт на пункте
                    // "Уведомления" нижней навигации (виден на всех экранах, не только на Home).
                }
            }
        }

        continueWatchingSection(
            sectionState     = state.continueWatching,
            columns          = columns,
            newAnimeIds      = state.continueNew,
            captions         = state.continueCaptions,
            onSeriesClick    = onSeriesClick,
            onLoadMore       = { viewModel.loadMoreContinueWatching() },
            expanded         = continueExpanded,
            onToggleExpanded = { continueExpanded = !continueExpanded }
        )
        homeGridSection("Онгоинги сезона",  state.ongoings,    columns, onSeriesClick) { viewModel.loadMoreOngoings() }
        homeGridSection("Новинки / анонсы", state.newReleases, columns, onSeriesClick) { viewModel.loadMoreNewReleases() }
        homeGridSection("Топ по рейтингу",  state.topRated,    columns, onSeriesClick) { viewModel.loadMoreTopRated() }
    }
}

// ─── Продолжить просмотр — перенесено на Главную (было отдельной вкладкой) ────

/** Карточка — тот же портретный стиль 2:3, что и везде (HomeAnimeCard/каталог/списки), а не
 *  отдельный 16:9-виджет — юзер попросил унифицировать. Раскладка — та же сетка columns, что
 *  у остальных секций Главной (2 на телефоне, больше на планшете), а не полноширинный список. */
private fun LazyListScope.continueWatchingSection(
    sectionState: SectionState<com.techlads.composetv.data.model.ShikimoriUserRateEntry>,
    columns: Int,
    newAnimeIds: Set<Int>,
    captions: Map<Int, String>,
    onSeriesClick: (Int) -> Unit,
    onLoadMore: () -> Unit,
    expanded: Boolean,
    onToggleExpanded: () -> Unit
) {
    if (sectionState is SectionState.Success && sectionState.items.isEmpty()) return
    // Порядок ряда уже собран во ViewModel (ContinueWatchingOrder: новая серия, смотрел здесь, непросмотренное, остальное),
    // он общий с ТВ. Здесь ничего не пересортировываем: только ограничиваем число карточек двумя рядами, а остальное
    // открывает последняя плитка «Показать все · N» (раскрывает блок на месте, затем «Свернуть»).
    val cellsState: SectionState<CwCell> = when (sectionState) {
        is SectionState.Success -> {
            val all = sectionState.items
            val limit = columns * 2
            val shown = if (expanded || all.size <= limit) all else all.take(limit)
            val cells: List<CwCell> = shown.map { CwCell.Entry(it) } +
                if (all.size > limit) listOf(CwCell.Tile(expanded = expanded, total = all.size, more = sectionState.hasMore)) else emptyList()
            // Кнопка подгрузки «Показать ещё» остаётся только в раскрытом виде.
            SectionState.Success(items = cells, isLoadingMore = sectionState.isLoadingMore, hasMore = expanded && sectionState.hasMore)
        }
        is SectionState.Loading -> SectionState.Loading
        is SectionState.Error -> sectionState
    }

    seriesSection(
        key          = "continue_watching",
        title        = "Продолжить просмотр",
        count        = null,
        sectionState = cellsState,
        columns      = columns,
        onLoadMore   = onLoadMore
    ) { cell ->
        when (cell) {
            is CwCell.Entry -> {
                val entry = cell.value
                val animeId = entry.anime?.id
                if (animeId != null) {
                    ContinueWatchingCard(entry = entry, isNew = animeId in newAnimeIds, caption = captions[animeId], onClick = { onSeriesClick(animeId) })
                }
            }
            is CwCell.Tile -> ShowAllTile(expanded = cell.expanded, total = cell.total, more = cell.more, onClick = onToggleExpanded)
        }
    }
}

/** Ячейка сетки «Продолжить просмотр»: карточка тайтла или последняя плитка «Показать все / Свернуть». */
private sealed interface CwCell {
    data class Entry(val value: com.techlads.composetv.data.model.ShikimoriUserRateEntry) : CwCell
    data class Tile(val expanded: Boolean, val total: Int, val more: Boolean) : CwCell
}

/** Плитка размером с постер в конце сетки: раскрывает блок на месте и сворачивает обратно. */
@Composable
private fun ShowAllTile(expanded: Boolean, total: Int, more: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(PhoneDim.RadiusCard)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(2f / 3f)
            .adClickable(shape = shape, onClick = onClick)
            .background(PhoneSurface2),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.ArrowForward,
                contentDescription = null, tint = PhoneGreen, modifier = Modifier.size(28.dp),
            )
            Text(
                if (expanded) "Свернуть" else "Показать все",
                color = PhoneTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            )
            if (!expanded) {
                Text("$total" + if (more) "+" else "", color = PhoneTextSecondary, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(entry: com.techlads.composetv.data.model.ShikimoriUserRateEntry, isNew: Boolean, caption: String?, onClick: () -> Unit) {
    val anime = entry.anime ?: return
    val total = anime.episodes
    val progress = if (total > 0) entry.episodes.toFloat() / total else 0f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(2f / 3f)
            .adClickable(shape = RoundedCornerShape(PhoneDim.RadiusCard), onClick = onClick)
            .background(PhoneSurface2)
    ) {
        PhonePosterImage(
            url                = anime.image.previewUrl,
            contentDescription = anime.displayName,
            fallbackLabel      = anime.displayName,
            contentScale       = ContentScale.Crop,
            modifier           = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopStart).padding(5.dp)
                .background(PhoneGreen.copy(alpha = .9f), RoundedCornerShape(PhoneDim.RadiusBadge))
                .padding(horizontal = 5.dp, vertical = 2.dp)
        ) {
            Text("${entry.episodes}/${if (total > 0) total.toString() else "?"}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }

        if (isNew) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd).padding(5.dp)
                    .background(PhoneRed, RoundedCornerShape(PhoneDim.RadiusBadge))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text("Новая серия", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth().fillMaxHeight(0.5f)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xEE000000))))
        )
        Column(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(6.dp)) {
            Text(
                text       = anime.displayName,
                color      = Color.White,
                fontSize   = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines   = 2,
                overflow   = TextOverflow.Ellipsis,
                lineHeight = 13.sp
            )
            if (caption != null) {
                Text(
                    text       = caption,
                    color      = Color.White.copy(alpha = .75f),
                    fontSize   = 9.sp,
                    maxLines   = 1,
                    overflow   = TextOverflow.Ellipsis,
                    modifier   = Modifier.padding(top = 2.dp)
                )
            }
            if (progress > 0f) {
                Spacer(Modifier.height(4.dp))
                Box(Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(1.dp)).background(Color.White.copy(alpha = .3f))) {
                    Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(PhoneGreenLight))
                }
            }
        }
    }
}

// ─── Section helpers ──────────────────────────────────────────────────────────

/** Раньше карточки листались горизонтальным свайпом по "страницам" (HorizontalPager вложенный
 *  в вертикальный скролл) — конфликтовало с обычным скроллом и системным жестом "назад".
 *  Теперь обычная сетка + догрузка кнопкой "Показать ещё" внизу секции. */
private fun LazyListScope.homeGridSection(
    title: String,
    sectionState: SectionState<ShikimoriAnime>,
    columns: Int,
    onSeriesClick: (Int) -> Unit,
    onLoadMore: () -> Unit
) {
    seriesSection(
        key          = title,
        title        = title,
        count        = (sectionState as? SectionState.Success)?.items?.size,
        sectionState = sectionState,
        columns      = columns,
        onLoadMore   = onLoadMore
    ) { anime -> HomeAnimeCard(anime = anime, onClick = { onSeriesClick(anime.id) }) }
}

// ─── Общий скелет секции — КАЖДАЯ строка сетки отдельным item в LazyColumn ─────
//
// Раньше вся секция (заголовок+все карточки+кнопка) была ОДНИМ item{} внутри внешнего
// LazyColumn — Compose компоновал и мерил ВСЕ карточки секции разом в момент, когда секция
// попадала в область видимости (а после нескольких "Показать ещё" карточек становится всё
// больше). Отсюда подёргивания при скролле. Теперь каждая строка — свой item{}, LazyColumn
// виртуализирует по строкам, а не по секциям целиком (см. допрос про плавность 29 авг).
// Визуально ничего не меняется: все куски красятся в один и тот же PhoneSurface, поэтому "швов"
// между отдельными item'ами не видно — по-прежнему выглядит как одна цельная панель со
// скруглением только сверху (заголовок) и снизу (последний ряд/кнопка/ошибка).
private fun <T> LazyListScope.seriesSection(
    key: String,
    title: String,
    count: Int?,
    sectionState: SectionState<T>,
    columns: Int,
    onLoadMore: () -> Unit,
    card: @Composable (T) -> Unit
) {
    item(key = "${key}_header") {
        PanelSlice(isFirst = true, isLast = false) { SectionHeader(title = title, count = count) }
    }
    when (sectionState) {
        is SectionState.Loading -> item(key = "${key}_skeleton") {
            PanelSlice(isFirst = false, isLast = true, bottomExtra = true) {
                GridSkeleton(count = columns * 2, columns = columns)
            }
        }
        is SectionState.Success -> {
            val rows = sectionState.items.chunked(columns)
            itemsIndexed(rows, key = { idx, _ -> "${key}_row_$idx" }) { idx, row ->
                val isLastRow = idx == rows.lastIndex && !sectionState.hasMore
                PanelSlice(isFirst = false, isLast = isLastRow, topExtra = idx > 0, bottomExtra = isLastRow) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = PhoneDim.ScreenPad),
                        horizontalArrangement = Arrangement.spacedBy(PhoneDim.CardGap)
                    ) {
                        row.forEach { item -> Box(Modifier.weight(1f)) { card(item) } }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            if (sectionState.hasMore) {
                item(key = "${key}_more") {
                    PanelSlice(isFirst = false, isLast = true, bottomExtra = true) {
                        ShowMoreButton(isLoading = sectionState.isLoadingMore, onClick = onLoadMore)
                    }
                }
            }
        }
        is SectionState.Error -> item(key = "${key}_error") {
            PanelSlice(isFirst = false, isLast = true, bottomExtra = true) {
                Text(
                    sectionState.message, color = PhoneTextSecondary, fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = PhoneDim.ScreenPad, vertical = 12.dp)
                )
            }
        }
    }
}

/** Один "кусок" панели секции — фон общий (PhoneSurface), скругление только у самого верхнего
 *  ([isFirst], заголовок) и самого нижнего ([isLast], последняя строка/кнопка/ошибка) куска.
 *  [topExtra] — отступ сверху между строками сетки (был Arrangement.spacedBy у старой не-lazy
 *  версии), [bottomExtra] — суммарный нижний отступ панели (было padding(bottom=12dp) внутри +
 *  padding(vertical=6dp) снаружи у старого SectionBlock, тут просто сложены в одно число). */
@Composable
private fun PanelSlice(
    isFirst: Boolean,
    isLast: Boolean,
    topExtra: Boolean = false,
    bottomExtra: Boolean = false,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(
        topStart    = if (isFirst) PhoneDim.RadiusPanel else 0.dp,
        topEnd      = if (isFirst) PhoneDim.RadiusPanel else 0.dp,
        bottomStart = if (isLast) PhoneDim.RadiusPanel else 0.dp,
        bottomEnd   = if (isLast) PhoneDim.RadiusPanel else 0.dp
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PhoneDim.ScreenPad)
            .then(if (isFirst) Modifier.padding(top = 6.dp) else Modifier)
            .clip(shape)
            .background(PhoneSurface)
            .then(if (topExtra) Modifier.padding(top = PhoneDim.CardGap) else Modifier)
            .then(if (bottomExtra) Modifier.padding(bottom = 18.dp) else Modifier)
    ) {
        content()
    }
}

@Composable
private fun ShowMoreButton(isLoading: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PhoneDim.ScreenPad, vertical = 12.dp)
            .clip(RoundedCornerShape(PhoneDim.RadiusCard))
            .background(PhoneSurface2)
            .clickable(enabled = !isLoading, onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            androidx.compose.material3.CircularProgressIndicator(color = PhoneGreen, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        } else {
            Text("Показать ещё", color = PhoneGreen, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun GridSkeleton(count: Int, columns: Int = 2) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = PhoneDim.ScreenPad),
        verticalArrangement = Arrangement.spacedBy(PhoneDim.CardGap)
    ) {
        repeat((count + columns - 1) / columns) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PhoneDim.CardGap)
            ) {
                repeat(columns) {
                    Box(
                        Modifier.weight(1f).aspectRatio(2f / 3f)
                            .background(PhoneSurface2, RoundedCornerShape(PhoneDim.RadiusCard))
                    )
                }
            }
        }
    }
}

// ─── Cards ────────────────────────────────────────────────────────────────────

@Composable
private fun HomeAnimeCard(anime: ShikimoriAnime, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(2f / 3f)
            .adClickable(shape = RoundedCornerShape(PhoneDim.RadiusCard), onClick = onClick)
            .background(PhoneSurface2)
    ) {
        PhonePosterImage(
            url                = anime.image.previewUrl,
            contentDescription = anime.displayName,
            fallbackLabel      = anime.displayName,
            contentScale       = ContentScale.Crop,
            modifier           = Modifier.fillMaxSize()
        )

        // Score — white translucent + amber star
        val score = anime.scoreValue ?: 0.0
        if (score > 0.0) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .background(PhoneSurface.copy(alpha = 0.92f), RoundedCornerShape(PhoneDim.RadiusBadge))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("★", color = PhoneAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(2.dp))
                Text(anime.score, color = PhoneTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Онгоинг badge
        if (anime.status == "ongoing") {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart).padding(5.dp)
                    .background(StatusWatch, RoundedCornerShape(PhoneDim.RadiusBadge))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text("Онгоинг", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth().fillMaxHeight(0.5f)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xEE000000))))
        )
        Text(
            text       = anime.displayName,
            color      = Color.White,
            fontSize   = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines   = 2,
            overflow   = TextOverflow.Ellipsis,
            lineHeight = 13.sp,
            modifier   = Modifier.align(Alignment.BottomStart).padding(6.dp)
        )
    }
}


@Composable
private fun HomeMomentCard(
    title: String,
    coverUrl: String,
    duration: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .adClickable(shape = RoundedCornerShape(PhoneDim.RadiusCard), onClick = onClick)
            .background(PhoneSurface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(topStart = PhoneDim.RadiusCard, topEnd = PhoneDim.RadiusCard, bottomStart = 0.dp, bottomEnd = 0.dp))
                .background(PhoneSurface2)
        ) {
            if (coverUrl.isNotBlank()) {
                AsyncImage(
                    model              = coverUrl,
                    contentDescription = title,
                    contentScale       = ContentScale.Crop,
                    modifier           = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart).padding(5.dp)
                    .background(Color(0xFF5E35B1), RoundedCornerShape(PhoneDim.RadiusBadge))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text("✦ МОМЕНТ", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
            }
            if (duration.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd).padding(5.dp)
                        .background(Color(0xCC000000), RoundedCornerShape(PhoneDim.RadiusBadge))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(duration, fontSize = 10.sp, color = Color.White)
                }
            }
        }
        Text(
            text       = title,
            fontSize   = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color      = PhoneTextPrimary,
            maxLines   = 2,
            overflow   = TextOverflow.Ellipsis,
            lineHeight = 13.sp,
            modifier   = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}
