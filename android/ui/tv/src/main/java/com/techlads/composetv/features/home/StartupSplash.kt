@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.home

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.techlads.composetv.theme.GreenPrimary
import com.techlads.composetv.ui.common.UiScaleState
import com.techlads.composetv.ui.common.design.Tv
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Заставка при запуске: логотип и крутилка поверх Главной, пока та грузится. Без неё после
 * входа несколько секунд видны серые скелетоны карточек.
 *
 * Состояние живёт на уровне процесса и сбрасывается при каждом новом запуске Activity
 * (см. MainActivity.onCreate). Показывается один раз за запуск: возврат на Главную с других
 * экранов её заново не включает.
 */
object StartupSplash {
    private val _visible = MutableStateFlow(true)
    val visible: StateFlow<Boolean> = _visible.asStateFlow()

    private val _homeReady = MutableStateFlow(false)
    /** true — первые ряды Главной («Продолжить просмотр», «Онгоинги») загрузились (или не загрузились с ошибкой). */
    val homeReady: StateFlow<Boolean> = _homeReady.asStateFlow()

    fun markHomeReady() { _homeReady.value = true }
    fun hide() { _visible.value = false }
    fun reset() { _visible.value = true; _homeReady.value = false }
}

/** Фон заставки = цвет фона иконки приложения (@color/ic_app_background в app-tv): совпадает с системной заставкой и темой запуска. */
private val SplashBg = Color(0xFF0E1410)

/** Размер маски иконки в dp без учёта масштаба интерфейса; тот же размер в app-tv/res/drawable-v26/splash_window.xml. */
private const val ICON_MASK_DP = 160f

/**
 * Иконка приложения (адаптивная на Android 8+), отрисованная в битмап нужного размера. null — иконку получить не удалось.
 * Битмап, а не AndroidView: так иконка плавно гаснет вместе с оверлеем.
 */
private fun appIconBitmap(context: android.content.Context, sizePx: Int): ImageBitmap? = runCatching {
    val drawable = context.packageManager.getApplicationIcon(context.packageName)
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    drawable.setBounds(0, 0, sizePx, sizePx)
    drawable.draw(Canvas(bmp))
    bmp.asImageBitmap()
}.getOrNull()

@Composable
fun StartupSplashOverlay(visible: Boolean) {
    AnimatedVisibility(visible = visible, exit = fadeOut(tween(350))) {
        val context = LocalContext.current
        // Плотность Compose уже умножена на масштаб интерфейса, а окно запуска рисуется без него: возвращаем иконку к тем же физическим размерам.
        val scale = UiScaleState.scale.coerceIn(UiScaleState.MIN, UiScaleState.MAX)
        val iconDp = (ICON_MASK_DP / scale).dp
        val iconPx = with(LocalDensity.current) { iconDp.roundToPx() }
        val icon = remember(iconPx) { appIconBitmap(context, iconPx) }
        Box(
            modifier = Modifier.fillMaxSize().background(SplashBg),
            contentAlignment = Alignment.Center
        ) {
            // Иконка строго по центру, как в окне запуска: крутилка под ней не сдвигает иконку.
            if (icon != null) {
                Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(iconDp))
            }
            CircularProgressIndicator(
                color = GreenPrimary,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = ((ICON_MASK_DP / 2f + 40f) / scale).dp)
                    .size(Tv.Button.Icon)
            )
        }
    }
}
