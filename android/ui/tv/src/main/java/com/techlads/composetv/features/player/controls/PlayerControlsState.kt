package com.techlads.composetv.features.player.controls

import androidx.annotation.IntRange
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class PlayerControlsState internal constructor(
    @IntRange(from = 0)
    val hideSeconds: Int,
    coroutineScope: CoroutineScope,
) {
    var isDisplayed by mutableStateOf(false)

    /**
     * true — открыта панель (Озвучка/Качество/…): таймер автоскрытия на паузе, показ продлевается бессрочно,
     * а hideControls() ничего не делает. После закрытия панели (holdOpen = false) вызывающий запускает таймер заново.
     */
    var holdOpen by mutableStateOf(false)

    /**
     * true — воспроизведение на паузе: панель управления не прячется по таймеру (показ продлевается бессрочно).
     * В отличие от [holdOpen], hideControls() при этом работает: «Назад» и «вверх» с полосы перемотки панель скрывают.
     * Выставляет плеер по реальному состоянию паузы; когда воспроизведение пошло, он же запускает обычный таймер заново.
     */
    var holdWhilePaused by mutableStateOf(false)
    private val countDownTimer = MutableStateFlow(value = hideSeconds)

    init {
        coroutineScope.launch {
            countDownTimer.collectLatest { time ->
                if (time > 0) {
                    isDisplayed = true
                    delay(1000)
                    countDownTimer.emit(countDownTimer.value - 1)
                } else {
                    isDisplayed = false
                }
            }
        }
    }

    suspend fun showControls(seconds: Int = hideSeconds) {
        countDownTimer.emit(if (holdOpen || holdWhilePaused) Int.MAX_VALUE else seconds)
    }

    suspend fun hideControls() {
        if (holdOpen) return
        countDownTimer.emit(0)
    }
}

/**
 * Create and remember a [PlayerControlsState] instance. Useful when trying to control the state of
 * the [PlayerControls]-related composable.
 * @return A remembered instance of [PlayerControlsState].
 * @param hideSeconds How many seconds should the controls be visible before being hidden.
 * */
@Composable
fun rememberVideoPlayerState(
    @IntRange(from = 0) hideSeconds: Int = 2,
    coroutineScope: CoroutineScope,
) =
    remember { PlayerControlsState(hideSeconds = hideSeconds, coroutineScope = coroutineScope) }
