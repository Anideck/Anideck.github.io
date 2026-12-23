@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.player.controls

import com.techlads.composetv.ui.common.design.collectIsRemoteFocusedAsState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.techlads.composetv.utils.handleDPadKeyEvents
import kotlinx.coroutines.launch

private val AccentColor = Color(0xFF23B374)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun RowScope.VideoPlayerControllerIndicator(
    modifier: Modifier = Modifier,
    progress: Float,
    onSeek: (seekProgress: Float) -> Unit,
    state: PlayerControlsState,
    contentDurationInMillis: Long = 0L,
    /** «Вверх» с полосы; false — отдать обычной навигации по фокусу. */
    onUp: () -> Boolean = { false },
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsRemoteFocusedAsState()
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    val seekStep = remember(contentDurationInMillis) {
        if (contentDurationInMillis > 0) (5000f / contentDurationInMillis).coerceAtLeast(0.001f)
        else 0.005f
    }

    var seekProgress by remember { mutableFloatStateOf(progress) }
    // Время последнего нажатия ←/→ на самой полосе: пока пользователь листает, полоса идёт за ним, а не за плеером.
    val lastUserSeek = remember { longArrayOf(0L) }

    // Вне фокуса полоса следует за плеером. В фокусе тоже подтягивается к нему, но не во время листания: так после
    // перемотки с пульта при скрытой панели (первое нажатие делает плеер, не полоса) полоса встаёт на новое место.
    // Мышь тянет полосу: плеер не трогаем и положение не перезаписываем, пока не отпустили.
    LaunchedEffect(progress, isFocused) {
        if (!isFocused || android.os.SystemClock.uptimeMillis() - lastUserSeek[0] > 600L) seekProgress = progress
    }

    val animatedHeight by animateDpAsState(
        targetValue = if (isFocused) 10.dp else 6.dp,
        label = "seekbar_height",
    )

    LaunchedEffect(isFocused) {
        if (isFocused) state.showControls(seconds = Int.MAX_VALUE)
        // Потеря фокуса из-за скрытия панели (↑ / Назад) не должна показывать её снова: перезапускаем таймер,
        // только если панель ещё на экране (фокус ушёл на кнопки).
        else if (state.isDisplayed) state.showControls()
    }

    Canvas(
        modifier = modifier
            .weight(1f)
            // Высота зоны фиксирована; толщина полосы рисуется из animatedHeight.
            .height(16.dp)
            .padding(horizontal = 8.dp)
            // ↑ обрабатываем на ACTION_DOWN, чтобы не срабатывало при навигации К бару
            .onPreviewKeyEvent { event ->
                if (event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_UP &&
                    event.nativeKeyEvent.action == AndroidKeyEvent.ACTION_DOWN
                ) {
                    onUp()
                } else false
            }
            .handleDPadKeyEvents(
                onLeft = {
                    lastUserSeek[0] = android.os.SystemClock.uptimeMillis()
                    val newP = (seekProgress - seekStep).coerceIn(0f, 1f)
                    seekProgress = newP
                    onSeek(newP)
                },
                onRight = {
                    lastUserSeek[0] = android.os.SystemClock.uptimeMillis()
                    val newP = (seekProgress + seekStep).coerceIn(0f, 1f)
                    seekProgress = newP
                    onSeek(newP)
                },
                onEnter = {
                    focusManager.moveFocus(FocusDirection.Down)
                },
            )
            .focusable(interactionSource = interactionSource),
        onDraw = {
            val y = size.height / 2f
            val bar = animatedHeight.toPx()
            drawLine(
                color = Color.White.copy(alpha = 0.3f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = bar,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = if (isFocused) AccentColor else Color.White.copy(alpha = 0.9f),
                start = Offset(0f, y),
                end = Offset(size.width * seekProgress, y),
                strokeWidth = bar,
                cap = StrokeCap.Round,
            )
        },
    )
}