package com.techlads.composetv.features.player.controls

import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.techlads.composetv.ui.common.design.AD
import com.techlads.composetv.ui.common.design.ADColors
import com.techlads.composetv.ui.common.design.ADPlayerButton
import kotlinx.coroutines.launch

/** Размеры нижней панели ТВ-плеера: крупнее, чем на ПК, под пульт. */
internal object PlayerBottom {
    val ButtonSize = 48.dp
    val IconSize = 24.dp
    /** Высота зоны полосы перемотки (толщина полосы 6/10dp рисуется внутри). */
    val SeekZone = 16.dp
    /** Зазор между полосой и рядом кнопок. */
    val SeekGap = 2.dp
    /** Расстояние от низа экрана до верха зоны полосы: низ 14 + ряд 48 + зазор 2 + зона 16. Попапы встают над этой линией. */
    val TopOfBar = 14.dp + ButtonSize + SeekGap + SeekZone
}

/** Какая всплывающая панель сейчас открыта (подсвечивает кнопку на панели управления). */
enum class PlayerPopup { NONE, VOICE, SUBS, QUALITY, SPEED, QUEUE }

/**
 * Куда встаёт фокус, когда панель управления появляется: «вверх» на пульте — на «Плей», «вниз» — сразу на ряд настроек,
 * перемотка ←/→ при скрытой панели — на полосу перемотки (SEEK).
 */
enum class PlayerFocusEntry { PLAY, SETTINGS, SEEK }

/**
 * Панель управления по макету (ТВ-плеер, u=1.6): сверху «крошка» (Назад · Название · Серия · чип озвучки),
 * снизу полоса перемотки и ряд h44: ⏮ ▶ ⏭, время, затем «Озвучка и сабы», «Субтитры», «1080p», «1×», «Очередь».
 * Регулятор громкости и «во весь экран» из макета на ТВ не нужны (громкость на пульте) и не показываются.
 */
@Composable
fun PlayerControls(
    modifier: Modifier = Modifier,
    state: PlayerControlsState = rememberVideoPlayerState(coroutineScope = rememberCoroutineScope()),
    isPlaying: Boolean,
    onPlayPauseToggle: (Boolean) -> Unit,
    onSeek: (seekProgress: Float) -> Unit,
    onSeekBack: (Long) -> Unit = {},
    onSeekForward: (Long) -> Unit = {},
    contentProgressInMillis: Long,
    contentDurationInMillis: Long,
    currentQualityLabel: String = "",
    onQualityClick: () -> Unit = {},
    /** Текущая озвучка («Anime365 · AniLibria»); пусто — кнопку и чип озвучки не показываем. */
    dubLabel: String = "",
    onDubClick: () -> Unit = {},
    /** false — поверх открыта панель: не показывать управление само и не забирать у панели фокус. */
    autoShowControls: Boolean = true,
    subtitlesAvailable: Boolean = false,
    subtitlesEnabled: Boolean = false,
    onSubtitlesToggle: () -> Unit = {},
    episodeTitle: String = "",
    seriesTitle: String = "",
    hasNextEpisode: Boolean = false,
    onNextEpisode: () -> Unit = {},
    onBack: () -> Unit = {},
    speedLabel: String = "1×",
    onSpeedClick: () -> Unit = {},
    onQueueClick: () -> Unit = {},
    onPrevEpisode: () -> Unit = {},
    activePopup: PlayerPopup = PlayerPopup.NONE,
    /** Кнопки-открыватели панелей: на них возвращается фокус после закрытия панели и уходит фокус «вниз» из панели. */
    openers: Map<PlayerPopup, FocusRequester> = emptyMap(),
    /** Куда поставить фокус при появлении панели (читается в момент появления). */
    entryFocus: PlayerFocusEntry = PlayerFocusEntry.PLAY,
    /** false — очереди нет (момент, одиночное видео): кнопка «Очередь» не показывается. */
    queueAvailable: Boolean = true,
    /** false — предыдущей серии нет: ⏮ приглушена (по OK серия перематывается в начало). */
    hasPrevEpisode: Boolean = true,
    /**
     * Фокус перешёл с открытой панели на полосу перемотки, ⏮ ▶ ⏭ или кнопку другой панели — окно надо закрыть.
     * Кнопка самой открытой панели не считается: «вниз» из окна возвращает фокус именно на неё.
     */
    onFocusLeavesPopup: () -> Unit = {},
    seekRequester: FocusRequester = remember { FocusRequester() },
    /** Не null — на экране кнопка «Пропустить»: «вверх» с полосы ведёт на неё. */
    skipRequester: FocusRequester? = null,
    onSeekFocusChanged: (Boolean) -> Unit = {},
) {
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    val contentProgress by remember(contentProgressInMillis, contentDurationInMillis) {
        derivedStateOf { contentProgressInMillis.toFloat() / contentDurationInMillis.coerceAtLeast(1L) }
    }
    val timeText by remember(contentProgressInMillis, contentDurationInMillis) {
        derivedStateOf { formatTime(contentProgressInMillis) + " / " + formatTime(contentDurationInMillis.coerceAtLeast(0L)) }
    }

    // Фокус при появлении панели управления: «вверх» — на Play, «вниз» — на первую кнопку ряда настроек
    // (озвучка, субтитры, качество, скорость, очередь). Закрытие панели окна (autoShowControls: false → true)
    // фокус не трогает: его возвращает каркас окон на кнопку-открыватель. Кнопки внутри AnimatedVisibility
    // компонуются не сразу, поэтому запрос повторяем по кадрам.
    val autoShowNow by androidx.compose.runtime.rememberUpdatedState(autoShowControls)
    val entryNow by androidx.compose.runtime.rememberUpdatedState(entryFocus)
    val openersNow by androidx.compose.runtime.rememberUpdatedState(openers)
    LaunchedEffect(state.isDisplayed) {
        if (!state.isDisplayed || !autoShowNow) return@LaunchedEffect
        val settingsRow = listOf(PlayerPopup.VOICE, PlayerPopup.SUBS, PlayerPopup.QUALITY, PlayerPopup.SPEED, PlayerPopup.QUEUE)
            .mapNotNull { openersNow[it] }
        repeat(10) {
            androidx.compose.runtime.withFrameNanos { }
            if (entryNow == PlayerFocusEntry.SEEK) {
                if (runCatching { seekRequester.requestFocus() }.isSuccess) return@LaunchedEffect
            }
            if (entryNow == PlayerFocusEntry.SETTINGS) {
                // Первая из существующих кнопок ряда; если ряд пуст — обычный вход на Play.
                if (settingsRow.any { runCatching { it.requestFocus() }.isSuccess }) return@LaunchedEffect
            }
            if (runCatching { focusRequester.requestFocus() }.isSuccess) return@LaunchedEffect
        }
    }
    // Пока играет видео, панель пропадает через 4 секунды без нажатий; на паузе остаётся (PlayerControlsState.holdWhilePaused).
    // Пока открыта панель окна, таймер автоскрытия стоит на паузе (в том числе когда фокус ушёл на нижнюю панель).
    val keepVisible = { if (activePopup == PlayerPopup.NONE) scope.launch { state.showControls() }; Unit }
    // Открытое окно закрывает только OK (на другой кнопке) или «Назад»; простое наведение фокуса его не трогает.
    val closeOtherPopup = { if (activePopup != PlayerPopup.NONE) onFocusLeavesPopup() }

    AnimatedVisibility(modifier = modifier, visible = state.isDisplayed, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize()) {
            // ── Крошка сверху (.crumb): pill r99, padding 5/8/5/5 ─────────────────
            val crumbShape = RoundedCornerShape(Tv.Radius.Pill)
            // Очередь тянется на всю высоту справа: пока она открыта, «крошка» не заходит под неё (длинное название сокращается).
            val screenW = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
            val crumbMax = if (activePopup == PlayerPopup.QUEUE) (screenW - com.techlads.composetv.features.player.QUEUE_W - 19.dp * 2) else screenW
            Row(
                Modifier.align(Alignment.TopStart).padding(horizontal = 19.dp, vertical = Tv.Space.Lg)
                    .widthIn(max = crumbMax)
                    .background(com.techlads.composetv.ui.common.design.PlayerTv.Bg, crumbShape)
                    .border(BorderStroke(1.dp, Color(0x1FE6ECD9)), crumbShape)
                    .padding(start = Tv.Space.Xs, top = Tv.Space.Xs, end = 6.dp, bottom = Tv.Space.Xs)
                    .pointerInput(Unit) { detectTapGestures { } },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Верхняя плашка только информационная. Стрелка «Назад» нужна мыши/касанию и с пульта не фокусируется
                // (на пульте для этого кнопка «Назад»): иначе фокус заскакивал на неё и сбрасывался сам.
                Box(
                    Modifier.size(Tv.Player.ButtonHeight).clip(CircleShape)
                        .pointerInput(Unit) { detectTapGestures { onBack() } },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.ArrowBack, "Назад", tint = com.techlads.composetv.ui.common.design.PlayerTv.Ink, modifier = Modifier.size(22.dp))
                }
                val cleanEpisode = episodeTitle.replace("+", " ").trim()
                val cleanSeries = seriesTitle.replace("+", " ").trim()
                // Как на ПК: название и серия — один текст в одну строку с многоточием. Длинное название режется с конца,
                // поэтому номер серии (он стоит последним) пропадает первым. Подсказки с полным текстом на ТВ нет.
                Text(
                    listOf(cleanSeries, cleanEpisode).filter { it.isNotBlank() }.joinToString(" · "),
                    color = com.techlads.composetv.ui.common.design.PlayerTv.Ink, style = TvText.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                // Плашка озвучки и качества: не шире min(420dp, 45% шапки). Сокращается только имя озвучки или источника,
                // качество видно всегда.
                if (dubLabel.isNotBlank() || currentQualityLabel.isNotBlank()) {
                    Row(
                        Modifier.widthIn(max = minOf(420.dp, crumbMax * 0.45f))
                            .background(com.techlads.composetv.ui.common.design.PlayerTv.Row, RoundedCornerShape(Tv.Radius.Pill))
                            .padding(horizontal = 9.dp, vertical = Tv.Space.Xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (dubLabel.isNotBlank()) {
                            Text(
                                dubLabel, color = com.techlads.composetv.ui.common.design.PlayerTv.Ink, style = TvText.Caption, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                        if (dubLabel.isNotBlank() && currentQualityLabel.isNotBlank()) {
                            Text(" · ", color = com.techlads.composetv.ui.common.design.PlayerTv.Ink, style = TvText.Caption, maxLines = 1, softWrap = false)
                        }
                        if (currentQualityLabel.isNotBlank()) {
                            Text(currentQualityLabel, color = com.techlads.composetv.ui.common.design.PlayerTv.Ink, style = TvText.Caption, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            // ── Низ: градиент, перемотка, ряд кнопок h44 ──────────────────────────
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
                    .padding(start = 19.dp, end = 19.dp, top = 51.dp, bottom = 14.dp)
                    .pointerInput(Unit) { detectTapGestures { } },
            ) {
                Row(Modifier.fillMaxWidth().height(PlayerBottom.SeekZone), verticalAlignment = Alignment.CenterVertically) {
                    VideoPlayerControllerIndicator(
                        modifier = Modifier.focusRequester(seekRequester).onFocusChanged { onSeekFocusChanged(it.isFocused) },
                        progress = contentProgress, onSeek = { closeOtherPopup(); onSeek(it) }, state = state,
                        contentDurationInMillis = contentDurationInMillis,
                        onUp = {
                            when {
                                activePopup != PlayerPopup.NONE -> false
                                skipRequester != null -> runCatching { skipRequester.requestFocus() }.isSuccess
                                else -> { scope.launch { state.hideControls() }; true }
                            }
                        },
                    )
                }
                Spacer(Modifier.height(PlayerBottom.SeekGap))
                Row(
                    Modifier.fillMaxWidth().height(PlayerBottom.ButtonSize),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Tv.Space.Xxs),
                ) {
                    ADPlayerButton(height = PlayerBottom.ButtonSize,
                        onClick = { closeOtherPopup(); keepVisible(); onPrevEpisode() }, onFocused = { keepVisible() },
                        icon = { Icon(Icons.Filled.SkipPrevious, "Предыдущая", tint = if (hasPrevEpisode) com.techlads.composetv.ui.common.design.LocalPlayerInk.current else com.techlads.composetv.ui.common.design.LocalPlayerInk.current.copy(alpha = 0.4f), modifier = Modifier.size(PlayerBottom.IconSize)) },
                    )
                    ADPlayerButton(
                        height = PlayerBottom.ButtonSize,
                        modifier = Modifier.focusRequester(focusRequester),
                        onClick = { closeOtherPopup(); keepVisible(); onPlayPauseToggle(!isPlaying) }, onFocused = { keepVisible() },
                        icon = { Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Play/Pause", tint = com.techlads.composetv.ui.common.design.LocalPlayerInk.current, modifier = Modifier.size(PlayerBottom.IconSize)) },
                    )
                    ADPlayerButton(height = PlayerBottom.ButtonSize,
                        onClick = { closeOtherPopup(); keepVisible(); onNextEpisode() }, onFocused = { keepVisible() },
                        icon = { Icon(Icons.Filled.SkipNext, "Следующая", tint = if (hasNextEpisode) com.techlads.composetv.ui.common.design.LocalPlayerInk.current else com.techlads.composetv.ui.common.design.LocalPlayerInk.current.copy(alpha = 0.4f), modifier = Modifier.size(PlayerBottom.IconSize)) },
                    )
                    Text(timeText, color = com.techlads.composetv.ui.common.design.PlayerTv.Ink, style = TvText.Caption, modifier = Modifier.padding(start = 6.dp), maxLines = 1)
                    Box(Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(Tv.Space.Xxs)) {
                        if (dubLabel.isNotBlank()) ADPlayerButton(height = PlayerBottom.ButtonSize, modifier = Modifier.then(openers[PlayerPopup.VOICE]?.let { Modifier.focusRequester(it) } ?: Modifier), text = "Озвучка и сабы", active = activePopup == PlayerPopup.VOICE, onClick = onDubClick, onFocused = { keepVisible() })
                        if (subtitlesAvailable) ADPlayerButton(height = PlayerBottom.ButtonSize, modifier = Modifier.then(openers[PlayerPopup.SUBS]?.let { Modifier.focusRequester(it) } ?: Modifier), text = "Субтитры", active = activePopup == PlayerPopup.SUBS, onClick = onSubtitlesToggle, onFocused = { keepVisible() })
                        if (currentQualityLabel.isNotBlank()) ADPlayerButton(height = PlayerBottom.ButtonSize, modifier = Modifier.then(openers[PlayerPopup.QUALITY]?.let { Modifier.focusRequester(it) } ?: Modifier), text = currentQualityLabel, active = activePopup == PlayerPopup.QUALITY, onClick = onQualityClick, onFocused = { keepVisible() })
                        ADPlayerButton(height = PlayerBottom.ButtonSize, modifier = Modifier.then(openers[PlayerPopup.SPEED]?.let { Modifier.focusRequester(it) } ?: Modifier), text = speedLabel, active = activePopup == PlayerPopup.SPEED, onClick = onSpeedClick, onFocused = { keepVisible() })
                        if (queueAvailable) ADPlayerButton(height = PlayerBottom.ButtonSize, modifier = Modifier.then(openers[PlayerPopup.QUEUE]?.let { Modifier.focusRequester(it) } ?: Modifier), text = "Очередь", active = activePopup == PlayerPopup.QUEUE, onClick = onQueueClick, onFocused = { keepVisible() })
                    }
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val hours = total / 3600
    val mins = (total % 3600) / 60
    val secs = total % 60
    return if (hours > 0) "$hours:${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
    else "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
}
