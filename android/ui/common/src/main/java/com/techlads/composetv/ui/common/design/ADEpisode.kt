package com.techlads.composetv.ui.common.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.techlads.composetv.ui.common.AppPalette

/** Состояние скачивания серии. Пока скачивания нет (см. MissingFeature.DOWNLOAD_EPISODES) везде [NONE]. */
enum class ADDownloadState { NONE, DONE, RUNNING, QUEUED, ERROR }

/**
 * Плитка серии по макету (.et): 16:9, r6, кольцо 1px, градиент 125° #86d7b8→#56b8c1, номер 60 bold #113f35.
 * Значки: «Следующая» (left8 top8), чекбокс выбора (left8 top8, 20×20), чип качества (right8 bottom8),
 * ✓ (28, right8 top8), загрузка (28, right44 top8), прогресс h2.
 * Под плиткой: «Серия N» 14 semibold + состояние 11 muted справа; ниже подпись 12 muted.
 * Клики/фокус вешает вызывающий код через [Modifier] у [ADEpisodeTile].
 */
@Composable
fun ADEpisodeTileBody(
    number: Int,
    modifier: Modifier = Modifier,
    isNext: Boolean = false,
    quality: String? = null,
    progress: Float? = null,
    watched: Boolean = false,
    download: ADDownloadState = ADDownloadState.NONE,
    dim: Boolean = false,
    /** null — режим выбора выключен; true/false — чекбокс отмечен/нет. */
    selected: Boolean? = null,
    sub: String? = null,
) {
    val shape = RoundedCornerShape(Tv.Radius.Md)
    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .alpha(if (dim) 0.6f else 1f)
                .clip(shape)
                .background(Brush.linearGradient(listOf(ADColors.epTileFrom, ADColors.epTileTo)))
        ) {
            Text(
                "$number".padStart(2, '0'),
                color = ADColors.epTileInk, style = TvText.Numeral, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center), maxLines = 1,
            )
            if (selected != null) {
                Box(
                    Modifier.align(Alignment.TopStart).padding(start = Tv.Space.Sm, top = Tv.Space.Sm).size(20.dp)
                        .background(if (selected) AppPalette.greenPrimary else ADColors.glass, RoundedCornerShape(Tv.Radius.Sm))
                        .border(BorderStroke(1.dp, if (selected) AppPalette.greenPrimary else Color(0x99FFFFFF)), RoundedCornerShape(Tv.Radius.Sm)),
                    contentAlignment = Alignment.Center,
                ) { if (selected) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
            } else if (isNext) {
                Text(
                    "Следующая", color = AppPalette.statusDone, style = TvText.Caption, maxLines = 1,
                    modifier = Modifier.align(Alignment.TopStart).padding(start = Tv.Space.Sm, top = Tv.Space.Sm)
                        .background(AppPalette.greenTint, RoundedCornerShape(Tv.Radius.Sm))
                        .padding(horizontal = Tv.Space.Sm, vertical = Tv.Space.Xs),
                )
            }
            if (quality != null) {
                Text(
                    quality, color = Color.White, style = TvText.Caption, maxLines = 1,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = Tv.Space.Sm, bottom = Tv.Space.Sm)
                        .background(ADColors.glass, RoundedCornerShape(Tv.Radius.Sm))
                        .padding(horizontal = 6.dp, vertical = Tv.Space.Xxs),
                )
            }
            if (selected == null) {
                Round(Modifier.align(Alignment.TopEnd).padding(end = Tv.Episode.BadgeRight, top = Tv.Episode.BadgeTop1),
                    if (watched) AppPalette.greenTint else ADColors.glass, if (watched) AppPalette.statusDone else Color.White) {
                    Icon(Icons.Filled.Check, null, tint = if (watched) AppPalette.statusDone else Color.White, modifier = Modifier.size(Tv.Space.Lg))
                }
                if (download != ADDownloadState.NONE) {
                    val ic = when (download) {
                        ADDownloadState.DONE -> Icons.Outlined.Storage
                        ADDownloadState.RUNNING -> Icons.Outlined.Sync
                        ADDownloadState.QUEUED -> Icons.Outlined.Schedule
                        else -> Icons.Outlined.ErrorOutline
                    }
                    Round(Modifier.align(Alignment.TopEnd).padding(end = Tv.Episode.DownloadBadgeRight, top = Tv.Episode.BadgeTop1), ADColors.glass, Color.White) {
                        Icon(ic, null, tint = if (download == ADDownloadState.ERROR) Color(0xFFFF9B95) else Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
            val pr = if (watched) 1f else progress
            if (pr != null && pr > 0f) {
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(Tv.Space.Xxs).background(Color(0x33FFFFFF))) {
                    Box(Modifier.fillMaxWidth(pr.coerceIn(0f, 1f)).fillMaxSize().background(AppPalette.greenPrimary))
                }
            }
            Box(Modifier.fillMaxSize().border(BorderStroke(1.dp, AppPalette.line), shape))
        }
        Row(
            Modifier.fillMaxWidth().padding(top = Tv.Space.Md),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Серия $number", color = AppPalette.textPrimary, style = TvText.Meta, fontWeight = FontWeight.SemiBold, maxLines = 1)
            val st = when { watched -> "Просмотрено"; (progress ?: 0f) > 0f -> "Недосмотрено"; dim -> "нет перевода"; else -> "" }
            if (st.isNotEmpty()) Text(st, color = AppPalette.textHint, style = TvText.Caption, maxLines = 1)
        }
        if (!sub.isNullOrBlank()) Text(sub, color = AppPalette.textHint, style = TvText.Caption, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Tv.Space.Xs))
    }
}

@Composable
private fun Round(modifier: Modifier, bg: Color, fg: Color, content: @Composable () -> Unit) {
    Box(modifier.size(Tv.Episode.Badge).background(bg, CircleShape), contentAlignment = Alignment.Center) { content() }
}

/** Сегмент (.seg): p2, r6, фон secondary; пункты h28 px10 r4 12px; активный — primary. */
@Composable
fun ADSegment(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tvFocus: Boolean = false,
) {
    Row(
        modifier.background(AppPalette.surfaceVar, RoundedCornerShape(Tv.Radius.Md)).padding(Tv.Space.Xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { i, label ->
            val src = remember { MutableInteractionSource() }
            val focused by src.collectIsRemoteFocusedAsState()
            val shape = RoundedCornerShape(Tv.Radius.Sm)
            Box(
                Modifier
                    .height(28.dp)
                    .background(if (i == selectedIndex) AppPalette.greenPrimary else Color.Transparent, shape)
                    .let { if (tvFocus) it.adFocusFill(src, shape, if (i == selectedIndex) Color.White.copy(alpha = .22f) else ADColors.focusFill) else it }
                    .clickable(interactionSource = src, indication = null, role = Role.Tab) { onSelect(i) }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (i == selectedIndex) Color.White else AppPalette.textHint, style = TvText.Caption, maxLines = 1, softWrap = false)
            }
        }
    }
}
