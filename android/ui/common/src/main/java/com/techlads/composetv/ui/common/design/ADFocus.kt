package com.techlads.composetv.ui.common.design

import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.techlads.composetv.ui.common.AppPalette

/*
 * Три стиля TV-фокуса. Состояние читается из InteractionSource, анимация — animateFloatAsState
 * (новая анимация перехватывает прежнюю, очереди при зажатой стрелке нет), значения читаются
 * внутри graphicsLayer / drawBehind, чтобы не вызывать лишних рекомпозиций.
 * Значения: время и зум — AD.MOTION_* / AD.FOCUS_SCALE_POSTER, подъём, тень и рамка — Tv.Focus.* (обычные dp).
 */

@Composable
private fun focusProgress(source: InteractionSource, ms: Int, enabled: Boolean): State<Float> {
    val focused by source.collectIsRemoteFocusedAsState()
    return animateFloatAsState(
        targetValue = if (enabled && focused) 1f else 0f,
        animationSpec = tween(ms, easing = LinearOutSlowInEasing),
        label = "adFocus",
    )
}

/**
 * Прогресс фокуса карточки (0..1) и признак «тело карточки само рисует эффект». Кладётся в [LocalPosterFocus]
 * из ADPosterSurface; ADPosterBody читает прогресс и двигает только постер.
 */
class PosterFocusScope(val progress: State<Float>) {
    /** true, если внутри есть ADPosterBody: тогда карточка целиком не двигается. */
    @Volatile var bodyHandlesEffect: Boolean = false
}

val LocalPosterFocus = compositionLocalOf<PosterFocusScope?> { null }

@Composable
fun rememberPosterFocusScope(source: InteractionSource): PosterFocusScope {
    val focused by source.collectIsRemoteFocusedAsState()
    val progress = animateFloatAsState(if (focused) 1f else 0f, tween(300, easing = LinearOutSlowInEasing), label = "adCard")
    return remember(progress) { PosterFocusScope(progress) }
}

/** Фокус пульта. Мышь и аэромышь на ТВ отключены, поэтому это просто фокус элемента. */
@Composable
fun InteractionSource.collectIsRemoteFocusedAsState(): State<Boolean> = collectIsFocusedAsState()

/**
 * А. Карточки тайтлов: без рамки. При фокусе постер поднимается на FOCUS_LIFT_PX (×u), а картинка внутри обрезки
 * увеличивается до FOCUS_SCALE_POSTER (границы постера не растут, подпись стоит на месте). Это делает ADPosterBody.
 * Здесь остаётся zIndex выше соседей и запасной вариант для карточек без ADPosterBody: подъём всей карточки без зума.
 */
@Composable
fun Modifier.adFocusPoster(
    source: InteractionSource,
    shape: Shape = RoundedCornerShape(Tv.Radius.Md),
    enabled: Boolean = true,
    scope: PosterFocusScope? = null,
): Modifier {
    val focused by source.collectIsRemoteFocusedAsState()
    val progress = scope?.progress ?: focusProgress(source, AD.MOTION_FOCUS_MS, enabled)
    val lift = Tv.Focus.Lift
    return this
        .zIndex(if (enabled && focused) 1f else 0f)
        .graphicsLayer {
            if (scope?.bodyHandlesEffect != true) translationY = -lift.toPx() * progress.value
            clip = false
        }
}

/**
 * Рамка фокуса карточки: тонкая, полупрозрачная, вплотную к постеру. Только на карточках.
 * Ставить ДО `.clip(...)`, иначе рамку обрежет.
 */
@Composable
fun Modifier.adPosterRing(scope: PosterFocusScope?, shape: Shape): Modifier =
    adOuterRing(shape) { scope?.progress?.value ?: 0f }

private val RING_WIDTH = 1.dp
/** Непрозрачность рамки: 0.3 = прозрачность 70%. */
private const val RING_ALPHA = 0.3f

/** Контур снаружи элемента вплотную к краю. */
@Composable
fun Modifier.adOuterRing(shape: Shape, alpha: () -> Float): Modifier {
    val ring = AppPalette.greenBright
    val density = LocalDensity.current
    return this.drawWithContent {
        drawContent()
        val a = alpha()
        if (a > 0f) {
            val w = RING_WIDTH.toPx()
            val out = w / 2f
            translate(-out, -out) {
                val outline = shape.createOutline(Size(size.width + w, size.height + w), layoutDirection, density)
                drawOutline(outline, ring, alpha = a * RING_ALPHA, style = Stroke(w))
            }
        }
    }
}

/** Фокус элементов плеера: без рамки, светлая заливка поверх тёмного фона. */
@Composable
fun Modifier.adPlayerFocus(source: InteractionSource, shape: Shape): Modifier =
    adFocusFill(source, shape, Color.White.copy(alpha = 0.20f))

/**
 * Г. Крупные кнопки: без рамки и без увеличения. При фокусе мягкая тень плюс заливка фокуса (adFocusFill).
 * Ставить ПЕРВЫМ в цепочке (до background).
 */
@Composable
fun Modifier.adFocusLift(
    source: InteractionSource,
    shape: Shape,
    shadow: Boolean = true,
    enabled: Boolean = true,
): Modifier {
    val progress = focusProgress(source, 150, enabled && shadow)
    return this.graphicsLayer {
        shadowElevation = Tv.Focus.ButtonShadow.toPx() * progress.value
        this.shape = shape
        clip = false
    }
}

/**
 * Общий эффект постера для карточек без [ADPosterBody] (свои колонки/подписи): вешается на блок картинки.
 * Блок поднимается на Tv.Focus.Lift вместе с тенью, картинка внутри [content] зумится в границах обрезки,
 * подпись под блоком остаётся на месте. Прогресс берётся из [LocalPosterFocus] (его кладёт ADPosterSurface).
 */
@Composable
fun ADPosterFrame(
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val focus = LocalPosterFocus.current
    androidx.compose.runtime.SideEffect { focus?.bodyHandlesEffect = true }
    val lift = Tv.Focus.Lift
    val shadowRest = Tv.Focus.Shadow
    val shadowFocus = Tv.Focus.ShadowFocused
    androidx.compose.foundation.layout.Box(
        modifier
            .graphicsLayer {
                val p = focus?.progress?.value ?: 0f
                translationY = -lift.toPx() * p
                val rest = if (Tv.Focus.PosterRestShadow) shadowRest.toPx() else 0f
                shadowElevation = rest + (shadowFocus.toPx() - rest) * p
                this.shape = shape
                ambientShadowColor = Color(0x40000000)
                spotShadowColor = Color(0x40000000)
                clip = false
            }
            .adPosterRing(focus, shape)
            .clip(shape)
            .background(AppPalette.surface)
    ) {
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxSize().graphicsLayer {
                val z = 1f + (AD.FOCUS_SCALE_POSTER - 1f) * (focus?.progress?.value ?: 0f)
                scaleX = z
                scaleY = z
            },
            content = content,
        )
    }
}

/**
 * Б. Плитки серий, круглые аватары, кадры: без зума. Тонкая полупрозрачная рамка
 * проявляется за MOTION_FILL_MS (альфа), рисуется поверх и не меняет размер элемента.
 */
@Composable
fun Modifier.adFocusTile(
    source: InteractionSource,
    shape: Shape,
    enabled: Boolean = true,
): Modifier {
    val progress = focusProgress(source, AD.MOTION_FILL_MS, enabled)
    val ring = AppPalette.greenBright
    val density = LocalDensity.current
    return this.drawWithContent {
        drawContent()
        val a = progress.value
        if (a > 0f) {
            val w = RING_WIDTH.toPx()
            // Рамка целиком внутри границ элемента: штрих центрируется на контуре, поэтому сдвигаем на половину.
            val inner = Size(size.width - w, size.height - w)
            translate(w / 2f, w / 2f) {
                drawOutline(shape.createOutline(inner, layoutDirection, density), ring, alpha = a * RING_ALPHA, style = Stroke(w))
            }
        }
    }
}

/**
 * В. Кнопки, табы, чипы, строки списков и панелей, боковое меню, настройки, элементы плеера:
 * без зума и рамки. Поверх фона (который рисует вызывающий) плавно за MOTION_FILL_MS проявляется
 * слой [color] — «заливка фокуса». Для выбранного элемента фон-актив остаётся под слоем.
 */
@Composable
fun Modifier.adFocusFill(
    source: InteractionSource,
    shape: Shape,
    color: Color = ADColors.focusFill,
    enabled: Boolean = true,
): Modifier {
    val progress = focusProgress(source, AD.MOTION_FILL_MS, enabled)
    val density = LocalDensity.current
    return this.drawBehind {
        val a = progress.value
        if (a > 0f) drawOutline(shape.createOutline(size, layoutDirection, density), color, alpha = a)
    }
}
