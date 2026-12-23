@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.foundation.PivotOffsets
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.foundation.lazy.list.itemsIndexed
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.techlads.composetv.data.model.TranslationType
import com.techlads.composetv.data.repository.Anime365Repository
import com.techlads.composetv.theme.AppBg
import com.techlads.composetv.theme.AppLine
import com.techlads.composetv.theme.AppSurface
import com.techlads.composetv.theme.AppSurfaceVar
import com.techlads.composetv.theme.AppTextHint
import com.techlads.composetv.theme.AppTextPrimary
import com.techlads.composetv.theme.GreenPrimary
import com.techlads.composetv.theme.PosterImage
import com.techlads.composetv.ui.common.design.AD
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import com.techlads.composetv.widgets.ADFillSurface
import com.techlads.composetv.widgets.RegisterSection
import com.techlads.composetv.widgets.animateToStart
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.tv.foundation.lazy.list.rememberTvLazyListState

/**
 * «Новые серии» — отдельная страница, собранная на токенах приложения (AD, AppPalette), без прежнего окна «Уведомления».
 * Заголовок TvText.Title, ниже карточка r8 с рамкой и строки: постер 2:3 (48×72), название 16 semibold, «Серия N · перевод» 14.
 * Фокус строки — заливка greenTintFocus (стиль «В»), как у остальных списков.
 *
 * Обычный раздел рейки (как «Каталог» или «История»): «Вправо» из меню ведёт на первую строку (пока списка нет — на заголовок),
 * повторное OK на пункте меню возвращает наверх, Back уходит в меню. Окна и ловушки фокуса не используются.
 * Список — живой разрыв «просмотрено / доступно» (NotificationsBadgeCenter): досмотрел — строка сама пропадёт.
 * Уведомление приходит только про серию в том типе перевода и у той студии, в которой ты смотришь этот сериал.
 */
@Composable
fun NewEpisodesScreen(
    onSeriesClick: (Int) -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    NewEpisodesContent(state, onSeriesClick)
}

/** Тот же экран без ViewModel: состояние приходит параметром (нужно для @Preview, вид не менялся). */
@Composable
internal fun NewEpisodesContent(state: NotificationsUiState, onSeriesClick: (Int) -> Unit) {
    val pad = Tv.Shell.PagePad

    // Войти в раздел всегда есть куда, даже пока список грузится или пуст: иначе «Вправо» из меню «проходит» впустую,
    // и рейка не сворачивается. Пока строк нет, якорь — заголовок; когда список появился, а фокус стоял на заголовке,
    // переносим его на первую строку.
    val hasList = state.gaps.isNotEmpty()
    val titleReq = remember { FocusRequester() }
    val firstRowReq = remember { FocusRequester() }
    val listState = rememberTvLazyListState()
    var titleFocused by remember { mutableStateOf(false) }
    LaunchedEffect(hasList) {
        if (hasList && titleFocused) {
            withFrameNanos { }
            runCatching { firstRowReq.requestFocus() }
        }
    }
    val enter = {
        if (hasList) runCatching { firstRowReq.requestFocus() } else runCatching { titleReq.requestFocus() }
        Unit
    }
    RegisterSection(
        enter = enter,
        top = {
            listState.animateToStart()
            withFrameNanos { }
            enter()
        },
    )

    Column(Modifier.fillMaxSize().background(AppBg).padding(top = pad, start = pad, end = pad)) {
        Text(
            "Новые серии", color = AppTextPrimary, style = TvText.Title,
            modifier = Modifier.focusRequester(titleReq).onFocusChanged { titleFocused = it.isFocused }.focusable(),
        )
        Box(Modifier.height(Tv.Space.Xl))

        when {
            state.gaps.isEmpty() && state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                CircularProgressIndicator(color = GreenPrimary, modifier = Modifier.padding(top = Tv.Space.Xxxl))
            }
            state.gaps.isEmpty() && state.error != null -> Message("Не удалось загрузить: ${state.error}")
            state.gaps.isEmpty() -> Message("Новых серий нет — ты в курсе всего")
            else -> {
                val shape = RoundedCornerShape(Tv.Radius.Lg)
                TvLazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(AppSurface, shape)
                        .border(BorderStroke(1.dp, AppLine), shape),
                    contentPadding = PaddingValues(0.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    pivotOffsets = PivotOffsets(parentFraction = AD.SCROLL_FOCUS_FRACTION),
                ) {
                    itemsIndexed(state.gaps, key = { _, g -> g.shikimoriAnimeId }) { index, gap ->
                        EpisodeRow(
                            gap, divider = index < state.gaps.lastIndex,
                            modifier = if (index == 0) Modifier.focusRequester(firstRowReq) else Modifier,
                        ) { onSeriesClick(gap.shikimoriAnimeId) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Message(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {
        Text(text, color = AppTextHint, style = TvText.Body, modifier = Modifier.padding(top = Tv.Space.Sm))
    }
}

@Composable
private fun EpisodeRow(gap: Anime365Repository.WatchGap, divider: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        ADFillSurface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(0.dp),
            fillColor = com.techlads.composetv.theme.GreenTintFocus,
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Tv.Space.Md, vertical = Tv.Space.Sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Tv.Space.Lg),
            ) {
                Box(
                    Modifier.width(48.dp).height(72.dp)
                        .clip(RoundedCornerShape(Tv.Radius.Sm)).background(AppSurfaceVar)
                ) {
                    PosterImage(url = gap.posterUrl, contentDescription = gap.title, fallbackLabel = gap.title, modifier = Modifier.fillMaxSize())
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        gap.title, color = AppTextPrimary, style = TvText.ButtonLarge,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        gapLabel(gap), color = AppTextHint, style = TvText.Meta,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Tv.Space.Xxs),
                    )
                }
            }
        }
        if (divider) Box(Modifier.fillMaxWidth().height(1.dp).background(AppLine))
    }
}

/** «Серия 10 · Озвучка RU · AniLibria» / «Серии 8–10 · Рус. сабы». Студия — если ты выбрал её для сериала. */
private fun gapLabel(gap: Anime365Repository.WatchGap): String {
    val from = gap.watchedEpisodes + 1
    val eps = if (from >= gap.availableEpisodes) "Серия ${gap.availableEpisodes}" else "Серии $from–${gap.availableEpisodes}"
    return listOfNotNull(eps, typeLabel(gap.translationType), gap.team?.takeIf { it.isNotBlank() }).joinToString(" · ")
}

private fun typeLabel(type: TranslationType): String = when (type) {
    TranslationType.VOICE_RU -> "Озвучка RU"
    TranslationType.SUB_RU -> "Рус. сабы"
    TranslationType.VOICE_UA -> "Озвучка UA"
    TranslationType.SUB_UA -> "Укр. сабы"
    TranslationType.VOICE_EN -> "Англ. дубляж"
    TranslationType.SUB_EN -> "Англ. сабы"
    TranslationType.SUB_JP -> "Яп. сабы"
    TranslationType.RAW -> "Оригинал"
}

