package com.techlads.composetv

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

/**
 * Фирменные атрибуты приложения для окон: иконка и название берутся у системы из манифеста (android:icon и android:label),
 * поэтому всегда совпадают с тем, что видно на рабочем столе, и не расходятся при смене иконки или названия.
 */

/** Название приложения, как оно подписано на рабочем столе (android:label). */
@Composable
internal fun rememberAppLabel(): String {
    val context = LocalContext.current
    return remember(context) {
        runCatching { context.applicationInfo.loadLabel(context.packageManager).toString() }.getOrNull().orEmpty()
            .ifBlank { "Anideck" }
    }
}

/** Иконка приложения (адаптивная на Android 8+, с маской формы устройства) размером [size]. Не удалось получить — ничего не рисуем. */
@Composable
internal fun AppIcon(size: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { size.roundToPx() }
    val bitmap = remember(context, sizePx) { launcherIconBitmap(context, sizePx) }
    if (bitmap != null) Image(bitmap = bitmap, contentDescription = null, modifier = modifier.size(size))
}

private fun launcherIconBitmap(context: Context, sizePx: Int): ImageBitmap? = runCatching {
    val drawable = context.packageManager.getApplicationIcon(context.packageName)
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    drawable.setBounds(0, 0, sizePx, sizePx)
    drawable.draw(Canvas(bmp))
    bmp.asImageBitmap()
}.getOrNull()
