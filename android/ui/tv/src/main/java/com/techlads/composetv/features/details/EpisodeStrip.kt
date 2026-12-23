@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.details

import androidx.compose.runtime.getValue
import com.techlads.composetv.ui.common.design.collectIsRemoteFocusedAsState
import androidx.compose.ui.graphics.graphicsLayer
import com.techlads.composetv.ui.common.design.adOuterRing
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.foundation.focusGroup
import com.techlads.composetv.widgets.ADOpener
import com.techlads.composetv.widgets.adOpener
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.foundation.lazy.list.TvLazyRow
import androidx.tv.foundation.lazy.list.items as tvItems
import androidx.tv.foundation.lazy.list.rememberTvLazyListState
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.techlads.composetv.data.model.EpisodeWithTranslations
import com.techlads.composetv.data.model.TranslationType
import com.techlads.composetv.theme.*
import com.techlads.composetv.ui.common.design.AD
import com.techlads.composetv.ui.common.design.adFocusTile
import com.techlads.composetv.ui.common.design.ADButton
import com.techlads.composetv.ui.common.design.ADButtonKind
import com.techlads.composetv.ui.common.design.ADButtonSize
import com.techlads.composetv.ui.common.design.ADEpisodeTileBody

// Номера больше 100 режем на диапазоны (чипы Xs над лентой).
private const val RANGE_SIZE = 100

/** Подписи типа перевода как в макете (сегмент «Озвучка / Рус. сабы / Eng. озвучка / Eng. сабы / RAW»). */
fun TranslationType.segmentLabel(): String = when (this) {
    TranslationType.VOICE_RU -> "Озвучка"
    TranslationType.SUB_RU   -> "Рус. сабы"
    TranslationType.VOICE_UA -> "Укр. озвучка"
    TranslationType.SUB_UA   -> "Укр. сабы"
    TranslationType.VOICE_EN -> "Eng. озвучка"
    TranslationType.SUB_EN   -> "Eng. сабы"
    TranslationType.SUB_JP   -> "Яп. сабы"
    TranslationType.RAW      -> "RAW"
}

/**
 * Блок «Серии»: заголовок «Серии» + «N в Anime365 · студия», справа нефокусируемая подпись выбранного перевода
 * («Озвучка · Shachiburi», «Рус. сабы · 4 команды», «RAW», «Яп. сабы · серий нет»); ниже лента плиток 280px (16:9).
 * Лента показывает пул серий выбранного типа перевода. Тип и команду выбирают кнопкой в шапке карточки.
 * Вход в ленту (с кнопок выше) ставит фокус на серию [focusNumber], диапазон 100 серий выбирается сам.
 * Долгое OK на плитке открывает меню серии ([onEpisodeMenu]).
 */
@OptIn(ExperimentalFoundationApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun EpisodeStrip(
    episodes: List<EpisodeWithTranslations>,
    watched: Int,
    loading: Boolean,
    onPlay: (EpisodeWithTranslations) -> Unit,
    modifier: Modifier = Modifier,
    /** Вешается на плитку [focusNumber]: сюда падает фокус при входе в ленту и при возврате из «Деталей». */
    focusTileRequester: FocusRequester? = null,
    /** Серия, на которую встаёт фокус: следующая к просмотру или где остановился; всё просмотрено — последняя. */
    focusNumber: Int? = null,
    selectedType: TranslationType? = null,
    /** Всего серий в Anime365 (не только выбранного типа перевода). */
    totalCount: Int = episodes.size,
    studio: String? = null,
    /** Подпись выбранного перевода справа в шапке; null — не показывать. */
    caption: String? = null,
    /** Что написать, когда серий выбранного типа нет. */
    emptyText: String? = null,
    onEpisodeMenu: (EpisodeWithTranslations) -> Unit = {},
    /** Серия, для которой открыто меню, и её кнопка-открыватель: после закрытия меню фокус вернётся на плитку. */
    menuEpisodeId: Int? = null,
    menuOpener: ADOpener? = null,
    /** Состояния скачивания по номерам серий: значок на плитке. */
    downloadStates: Map<Int, com.techlads.composetv.ui.common.design.ADDownloadState> = emptyMap(),
    /** «N в Anime365» в шапке; офлайн-карточка пишет «на устройстве». */
    countSuffix: String = "в Anime365",
) {
    val padX = 40.dp
    Column(
        modifier.fillMaxWidth().padding(vertical = Tv.Space.Xs)
            // Вход в ленту — всегда на нужную серию, а не на ближайшую по геометрии плитку или чип диапазона.
            .focusProperties { enter = { focusTileRequester ?: FocusRequester.Default } }
            .focusGroup()
    ) {
        if (episodes.isEmpty()) {
            if (loading) EpisodeSkeletonRow(padX)
            else if (totalCount > 0) {
                StripHeader(totalCount, studio, caption, padX, countSuffix)
                if (emptyText != null) {
                    Text(emptyText, color = AppTextHint, style = TvText.Caption, modifier = Modifier.padding(horizontal = padX, vertical = Tv.Space.Sm))
                }
            }
            return@Column
        }

        val bounds = remember(episodes) {
            episodes.groupBy { (it.number - 1).coerceAtLeast(0) / RANGE_SIZE }
                .mapValues { (_, list) -> list.minOf { it.number } to list.maxOf { it.number } }
        }
        val ranges = remember(bounds) { bounds.keys.sorted() }
        val nextNumber = remember(episodes.size, watched) { episodes.firstOrNull { it.number > watched }?.number }
        val target = remember(episodes, watched, focusNumber) {
            focusNumber?.takeIf { n -> episodes.any { it.number == n } }
                ?: nextNumber
                ?: episodes.lastOrNull { it.number <= watched }?.number
                ?: episodes.first().number
        }
        val initialRange = (target - 1).coerceAtLeast(0) / RANGE_SIZE
        var selectedRange by remember { mutableStateOf<Int?>(null) }
        val activeRange = (selectedRange ?: initialRange).let { if (it in ranges) it else ranges.last() }
        val anyTranslations = remember(episodes) { episodes.any { it.translationsByType.isNotEmpty() } }

        StripHeader(totalCount, studio, caption, padX, countSuffix)

        // Чипы диапазонов (только если серий > 100)
        if (ranges.size > 1) {
            Row(Modifier.padding(horizontal = padX).padding(bottom = Tv.Space.Sm), horizontalArrangement = Arrangement.spacedBy(Tv.Space.Sm)) {
                ranges.forEach { r ->
                    val (from, to) = bounds[r] ?: (r * RANGE_SIZE + 1 to (r + 1) * RANGE_SIZE)
                    ADButton("$from–$to", { selectedRange = r },
                        kind = if (r == activeRange) ADButtonKind.Secondary else ADButtonKind.Ghost,
                        size = ADButtonSize.Xs, tvFocus = true)
                }
            }
        }

        val visible = remember(episodes, activeRange) {
            episodes.filter { (it.number - 1).coerceAtLeast(0) / RANGE_SIZE == activeRange }
        }
        val rowState = rememberTvLazyListState()
        LaunchedEffect(activeRange, visible.size, target) {
            val idx = visible.indexOfFirst { it.number == target }.takeIf { it >= 0 } ?: 0
            rowState.scrollToItem((idx - 1).coerceAtLeast(0))
        }

        TvLazyRow(
            state = rowState,
            horizontalArrangement = Arrangement.spacedBy(Tv.Episode.TileGap),
            contentPadding = PaddingValues(start = padX, end = padX, top = Tv.Space.Sm, bottom = Tv.Space.Lg),
        ) {
            tvItems(visible, key = { it.episodeId }) { ep ->
                val best = selectedType?.let { ep.bestFor(it) }
                val quality = if (selectedType != null && best != null) {
                    selectedType.segmentLabel() + (if (best.height > 0) " · ${best.height}p" else "")
                } else null
                val sub = ep.titleEn.ifBlank { ep.titleJa }.takeIf { it.isNotBlank() }
                var tileModifier: Modifier = Modifier
                if (focusTileRequester != null && ep.number == target) tileModifier = tileModifier.focusRequester(focusTileRequester)
                if (menuOpener != null && ep.episodeId == menuEpisodeId) tileModifier = tileModifier.adOpener(menuOpener)
                EpisodeTileItem(
                    modifier = tileModifier,
                    onClick = { onPlay(ep) },
                    onLongClick = { onEpisodeMenu(ep) },
                ) {
                    ADEpisodeTileBody(
                        number = ep.number,
                        isNext = ep.number == nextNumber,
                        quality = quality,
                        watched = ep.number <= watched,
                        dim = anyTranslations && ep.translationsByType.isEmpty(),
                        download = downloadStates[ep.number] ?: com.techlads.composetv.ui.common.design.ADDownloadState.NONE,
                        selected = null,
                        sub = sub,
                    )
                }
            }
        }
    }
}

/** Заголовок блока: слева «Серии» и «N в Anime365 · студия», справа нефокусируемая подпись выбранного перевода. */
@Composable
private fun StripHeader(totalCount: Int, studio: String?, caption: String?, padX: androidx.compose.ui.unit.Dp, countSuffix: String = "в Anime365") {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = padX).padding(bottom = Tv.Space.Lg),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Tv.Space.Md)) {
            Row(Modifier.height(IntrinsicSize.Min)) {
                Box(Modifier.width(3.dp).fillMaxHeight().background(GreenPrimary))
                Text("Серии", color = AppTextPrimary, style = TvText.Heading, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = Tv.Space.Md))
            }
            Text(
                buildString { append("$totalCount $countSuffix"); if (!studio.isNullOrBlank()) append(" · $studio") },
                color = AppTextHint, style = TvText.Caption,
            )
        }
        if (!caption.isNullOrBlank()) {
            Text(caption, color = AppTextHint, style = TvText.Caption, maxLines = 1)
        }
    }
}

private fun teamsWord(n: Int): String {
    val m10 = n % 10; val m100 = n % 100
    val w = when { m100 in 11..14 -> "команд"; m10 == 1 -> "команда"; m10 in 2..4 -> "команды"; else -> "команд" }
    return "$n $w"
}

/**
 * Подпись выбранного перевода для шапки «Серии»: «Озвучка · Shachiburi» (выбрана команда), «Рус. сабы · 4 команды»
 * (команда не выбрана), «RAW», «Яп. сабы · серий нет» (серий такого типа нет).
 */
fun translationCaption(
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
        teamsCount > 0 -> "$label · ${teamsWord(teamsCount)}"
        else -> label
    }
}

/** Фокусируемая плитка: ширина 280 (макет), стиль «Б» (тонкая рамка 2dp, без зума), клик и долгий клик. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EpisodeTileItem(
    modifier: Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(Tv.Radius.Md)
    // combinedClickable долгое нажатие обрабатывает только для касания/мыши: удержание OK на пульте до onLongClick не доходило,
    // и меню серии на ТВ не открывалось. Поэтому OK/Enter разбираем сами: удержание (повтор клавиши) = долгий клик,
    // короткое нажатие = обычный клик (на отпускании). Нажатие, начатое не на этой плитке (фокус пришёл с другой),
    // кликом не считается.
    val pressed = remember { booleanArrayOf(false) }
    val longFired = remember { booleanArrayOf(false) }
    val onClickNow by rememberUpdatedState(onClick)
    val onLongClickNow by rememberUpdatedState(onLongClick)
    Box(
        modifier
            .width(Tv.Episode.TileWidth)
            .onPreviewKeyEvent { event ->
                val k = event.nativeKeyEvent
                if (k.keyCode != android.view.KeyEvent.KEYCODE_DPAD_CENTER &&
                    k.keyCode != android.view.KeyEvent.KEYCODE_ENTER &&
                    k.keyCode != android.view.KeyEvent.KEYCODE_NUMPAD_ENTER
                ) return@onPreviewKeyEvent false
                when (k.action) {
                    android.view.KeyEvent.ACTION_DOWN -> {
                        if (k.repeatCount == 0) { pressed[0] = true; longFired[0] = false }
                        else if (pressed[0] && !longFired[0]) { longFired[0] = true; onLongClickNow() }
                        true
                    }
                    android.view.KeyEvent.ACTION_UP -> {
                        val click = pressed[0] && !longFired[0]
                        pressed[0] = false; longFired[0] = false
                        if (click) onClickNow()
                        true
                    }
                    else -> false
                }
            }
            .combinedClickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick, onLongClick = onLongClick)
    ) {
        content()
        // рамка поверх плитки (только по области изображения 16:9), проявляется за 100 мс
        val tileFocused by src.collectIsRemoteFocusedAsState()
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).adOuterRing(shape) { if (tileFocused) 1f else 0f })
    }
}

@Composable
private fun EpisodeSkeletonRow(padX: androidx.compose.ui.unit.Dp) {
    Column(Modifier.padding(horizontal = padX)) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(3.dp).fillMaxHeight().background(GreenPrimary))
            Text("Серии", color = AppTextPrimary, style = TvText.Heading, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = Tv.Space.Md))
        }
        Spacer(Modifier.height(Tv.Space.Lg))
        Row(horizontalArrangement = Arrangement.spacedBy(Tv.Episode.TileGap)) {
            repeat(5) {
                Box(Modifier.width(Tv.Episode.TileWidth).aspectRatio(16f / 9f)
                    .background(AppSurfaceVar.copy(alpha = 0.6f), RoundedCornerShape(Tv.Radius.Md)))
            }
        }
    }
}
