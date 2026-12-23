@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.ADColors
import com.techlads.composetv.ui.common.design.adFocusFill
import com.techlads.composetv.ui.common.design.adFocusPoster
import com.techlads.composetv.ui.common.design.adFocusTile

/**
 * Поверхности с кликом/фокусом от tv-material, у которых собственные эффекты фокуса (зум, рамка,
 * свечение, тинт) выключены: вид фокуса задают только наши модификаторы из ADFocus.kt.
 */

/** Стиль А: карточка тайтла (без рамки: постер поднимается на Tv.Focus.Lift, картинка внутри зумится, подпись неподвижна). Фон прозрачный. */
@Composable
fun ADPosterSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Tv.Radius.Md),
    onLongClick: (() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val focusScope = com.techlads.composetv.ui.common.design.rememberPosterFocusScope(src)
    // tv-Surface обрезает содержимое по своим границам, а поднятый при фокусе постер (и его тень) выходит за них вверх и в стороны:
    // верх «срезался» и дальше подъёма не было. Даём Surface запас вокруг карточки, но в раскладке карточка остаётся прежнего размера.
    val bleedTop = Tv.Focus.BleedTop
    val bleedSide = Tv.Focus.BleedSide
    androidx.compose.runtime.CompositionLocalProvider(com.techlads.composetv.ui.common.design.LocalPosterFocus provides focusScope) {
        Surface(
            onClick = onClick,
            onLongClick = onLongClick,
            interactionSource = src,
            shape = ClickableSurfaceDefaults.shape(shape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent, focusedContainerColor = Color.Transparent, pressedContainerColor = Color.Transparent,
            ),
            scale = ClickableSurfaceDefaults.scale(scale = 1f, focusedScale = 1f, pressedScale = 1f),
            border = ClickableSurfaceDefaults.border(),
            glow = ClickableSurfaceDefaults.glow(),
            modifier = modifier.posterBleed(bleedTop, bleedSide).adFocusPoster(src, shape, scope = focusScope),
        ) {
            Box(Modifier.padding(start = bleedSide, end = bleedSide, top = bleedTop), propagateMinConstraints = true) { content() }
        }
    }
}

/**
 * Увеличивает область элемента сверху на [top] и по бокам на [side], не меняя размер, о котором узнаёт родитель:
 * элемент измеряется больше и сдвигается назад на величину запаса. Содержимое (карточка) внутри получает ровно прежний размер.
 */
private fun Modifier.posterBleed(top: Dp, side: Dp): Modifier = this.layout { measurable, constraints ->
    val t = top.roundToPx()
    val s = side.roundToPx()
    val placeable = measurable.measure(constraints.offset(horizontal = 2 * s, vertical = t))
    layout(placeable.width - 2 * s, placeable.height - t) { placeable.place(-s, -t) }
}

/** Стиль В: строка/кнопка/плитка-диалог. Фон [containerColor], при фокусе поверх проявляется [fillColor]. */
@Composable
fun ADFillSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Tv.Radius.Md),
    containerColor: Color = Color.Transparent,
    fillColor: Color = ADColors.focusFill,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        enabled = enabled,
        interactionSource = src,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent, focusedContainerColor = Color.Transparent, pressedContainerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
        ),
        scale = ClickableSurfaceDefaults.scale(scale = 1f, focusedScale = 1f, pressedScale = 1f),
        border = ClickableSurfaceDefaults.border(),
        glow = ClickableSurfaceDefaults.glow(),
        modifier = modifier.background(containerColor, shape).adFocusFill(src, shape, fillColor),
    ) { content() }
}

/** Стиль Б: плитка/аватар/кадр: без зума, тонкая полупрозрачная рамка поверх (проявляется за 100 мс). Фон прозрачный. */
@Composable
fun ADTileSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Tv.Radius.Md),
    onLongClick: (() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        interactionSource = src,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent, focusedContainerColor = Color.Transparent, pressedContainerColor = Color.Transparent,
        ),
        scale = ClickableSurfaceDefaults.scale(scale = 1f, focusedScale = 1f, pressedScale = 1f),
        border = ClickableSurfaceDefaults.border(),
        glow = ClickableSurfaceDefaults.glow(),
        modifier = modifier.adFocusTile(src, shape),
    ) { content() }
}
