@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.techlads.composetv.ui.common.design

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer

/*
 * Нажатие на телефоне и планшете вместо ТВ-фокуса: карточка плавно (AD.MOTION_FILL_MS) сжимается до
 * AD.PRESS_SCALE, пока палец на ней. Ripple остаётся таким, каким его даёт LocalIndication, то есть
 * заменяет обычный clickable / combinedClickable без других изменений поведения.
 * Анимация читается внутри graphicsLayer, поэтому нажатие не вызывает рекомпозиций.
 *
 * Масштабируется только то, что стоит в цепочке модификаторов ПОСЛЕ adClickable. Поэтому у карточки с фоном и
 * скруглением нужно ставить adClickable(shape = …) раньше .background(…): тогда сжимается вся карточка, а
 * ripple обрезается по форме. Скругление, стоявшее до clickable, передаётся параметром shape.
 */
fun Modifier.adClickable(
    enabled: Boolean = true,
    pressedScale: Float = AD.PRESS_SCALE,
    shape: Shape? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) pressedScale else 1f,
        animationSpec = tween(AD.MOTION_FILL_MS, easing = LinearOutSlowInEasing),
        label = "adPress",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(if (shape != null) Modifier.clip(shape) else Modifier)
        .combinedClickable(
            interactionSource = source,
            indication = LocalIndication.current,
            enabled = enabled,
            onLongClick = onLongClick,
            onClick = onClick,
        )
}
