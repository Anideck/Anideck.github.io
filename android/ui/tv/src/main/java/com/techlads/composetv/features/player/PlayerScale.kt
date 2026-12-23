package com.techlads.composetv.features.player

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import kotlin.math.roundToInt

/**
 * Масштаб плеера. Не зависит от «Настройки → Масштаб интерфейса»: интерфейс можно держать мелким, а плеер
 * (нижняя панель, «крошка», окна озвучки, субтитров, качества, скорости, очереди) оставить читаемым.
 *
 * 1.0 = размеры токенов как есть (Tv.Player.* и т. д.), 0.9 = чуть компактнее, чтобы окна не заполняли экран
 * и элементы не налезали друг на друга. Один множитель на весь плеер: панели и окна растут вместе, а доступная
 * высота окон считается по тому же масштабу, поэтому расположение остаётся согласованным.
 * Нужно крупнее или мельче — меняется только это число.
 */
object PlayerScale {
    const val VALUE = 0.9f
}

/**
 * Оборачивает плеер: плотность и размеры экрана в dp считаются от системных значений и [PlayerScale.VALUE],
 * а не от множителя интерфейса, который тема ([com.techlads.composetv.theme.ComposeTvTheme]) уже применила выше.
 */
@Composable
fun PlayerDensity(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val themed = LocalDensity.current
    val density = remember(context, themed.fontScale) {
        val system = context.resources.displayMetrics.density
        Density(density = system * PlayerScale.VALUE, fontScale = themed.fontScale)
    }
    val config = remember(context) {
        // Как в теме: screenWidthDp/screenHeightDp пересчитываем под множитель, иначе окна считали бы место по чужой плотности.
        val base = context.resources.configuration
        Configuration(base).apply {
            screenWidthDp = (base.screenWidthDp / PlayerScale.VALUE).roundToInt()
            screenHeightDp = (base.screenHeightDp / PlayerScale.VALUE).roundToInt()
        }
    }
    CompositionLocalProvider(LocalDensity provides density, LocalConfiguration provides config) {
        content()
    }
}
