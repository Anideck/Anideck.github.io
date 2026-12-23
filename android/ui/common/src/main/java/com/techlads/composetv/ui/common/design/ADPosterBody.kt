package com.techlads.composetv.ui.common.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.techlads.composetv.ui.common.AppPalette

/**
 * Тело карточки постера по макету (Poster.tsx): постер 2:3 r6 с кольцом 1px и тенью (при фокусе — зелёная рамка), значки,
 * рейтинг, метка «Новая серия», полоса прогресса, под постером название (TvText.CardTitle, 2 строки), «тип · год» и подпись (TvText.Caption).
 * Клик/фокус вешает вызывающий код (на ТВ — Surface с кольцом 3dp и scale 1.06).
 */
@Composable
fun ADPosterBody(
    modifier: Modifier = Modifier,
    badge: String? = null,
    score: String? = null,
    note: String? = null,
    progress: Float? = null,
    title: String,
    sub: String? = null,
    foot: String? = null,
    /** Цвет и число строк нижней подписи (по умолчанию серая в одну строку). */
    footColor: Color = AppPalette.textHint,
    footMaxLines: Int = 1,
    poster: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(Tv.Radius.Md)
    // Фокус: двигается только блок постера (подъём), картинка внутри зумится в границах обрезки; подпись под ним остаётся на месте.
    val focus = LocalPosterFocus.current
    SideEffect { focus?.bodyHandlesEffect = true }
    val lift = Tv.Focus.Lift
    val shadowRest = Tv.Focus.Shadow
    val shadowFocus = Tv.Focus.ShadowFocused
    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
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
                .then(if (Tv.Focus.PosterStaticShadow) Modifier.posterStaticShadow() else Modifier)
                .adPosterRing(focus, shape)
                .clip(shape)
                .background(AppPalette.surface)
        ) {
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    val z = 1f + (AD.FOCUS_SCALE_POSTER - 1f) * (focus?.progress?.value ?: 0f)
                    scaleX = z
                    scaleY = z
                }
            ) { poster() }
            // нижний градиент 33% (::after)
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.333f)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD9080E08))))
            )
            if (badge != null) Pill(badge, ADColors.glass, Color.White, Modifier.align(Alignment.TopStart).padding(Tv.Space.Sm), TvText.Badge, true)
            if (score != null) Pill("★ $score", AppPalette.warm, Color.White, Modifier.align(Alignment.TopEnd).padding(Tv.Space.Sm), TvText.Badge, false)
            if (note != null) Pill(note, ADColors.glass, Color.White, Modifier.align(Alignment.BottomStart).padding(start = Tv.Space.Sm, bottom = Tv.Space.Xl), TvText.Badge.copy(fontWeight = FontWeight.Medium), false)
            if (progress != null) {
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(Tv.Space.Xs).background(Color(0xCC000000))) {
                    Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxSize().background(AppPalette.greenPrimary))
                }
            }
            // кольцо 1px
            Box(Modifier.fillMaxSize().border(BorderStroke(1.dp, AppPalette.line), shape))
        }
        Text(
            title, color = AppPalette.textPrimary, style = TvText.CardTitle,
            // До 2 строк, как на ПК: короткое название в одну строку, «тип · год» идёт сразу под ним без пустой строки.
            maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = Tv.Space.Sm),
        )
        // Строка «тип · год» резервируется и при sub == null (неразрывный пробел держит высоту строки).
        Text(sub ?: "\u00A0", color = AppPalette.textHint, style = TvText.Caption, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Tv.Space.Xxs))
        if (foot != null) Text(foot, color = footColor, style = TvText.Caption, maxLines = footMaxLines, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Tv.Space.Xxs))
    }
}

@Composable
private fun Pill(
    text: String, bg: Color, fg: Color, modifier: Modifier,
    style: androidx.compose.ui.text.TextStyle, outline: Boolean,
) {
    val shape = RoundedCornerShape(Tv.Radius.Sm)
    Row(
        modifier.background(bg, shape).let { if (outline) it.border(BorderStroke(1.dp, Color(0x1AFFFFFF)), shape) else it }
            .padding(horizontal = Tv.Space.Sm, vertical = Tv.Space.Xxs),
    ) {
        Text(text, color = fg, style = style, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Статичная тень постера в покое (по макету: 0 3px 8px .12 + 0 12px 24px .08, при 1 px = 0.5 dp на Full HD).
 * Три ступенчатых полупрозрачных слоя вместо размытия: рисуются один раз в display list, аппаратной тени (shadowElevation) нет.
 * Слои выходят за границы постера (graphicsLayer выше без clip), поэтому стоят до .clip().
 */
private fun Modifier.posterStaticShadow(): Modifier = drawBehind {
    val r = Tv.Radius.Md.toPx()
    // (сдвиг вниз dp, расширение по бокам dp, альфа)
    val layers = listOf(Triple(1f, 0.5f, 0x22), Triple(3f, 1.5f, 0x14), Triple(5f, 3f, 0x0B))
    for ((dy, grow, a) in layers) {
        val g = grow.dp.toPx()
        drawRoundRect(
            color = Color(a shl 24),
            topLeft = Offset(-g, dy.dp.toPx() - g),
            size = Size(size.width + 2 * g, size.height + 2 * g),
            cornerRadius = CornerRadius(r + g),
        )
    }
}
