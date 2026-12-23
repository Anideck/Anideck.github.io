package com.techlads.composetv.ui.common.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.techlads.composetv.ui.common.AppPalette

enum class ADButtonKind { Primary, Secondary, Outline, Ghost, SuccessTint }
enum class ADButtonSize(val h: Dp, val px: Dp, val text: TextStyle, val weight: FontWeight) {
    Xs(Tv.Button.HeightXs, Tv.Button.PadXs, TvText.Caption, FontWeight.Medium),
    Sm(Tv.Button.HeightSm, Tv.Button.PadSm, TvText.Meta, FontWeight.Medium),
    Default(Tv.Button.Height, Tv.Button.Pad, TvText.Meta, FontWeight.Medium),
    Lg(Tv.Button.HeightLg, Tv.Button.PadLg, TvText.Body, FontWeight.Medium),
    Hero(Tv.Button.HeightHero, Tv.Button.PadHero, TvText.Meta, FontWeight.SemiBold),
}

/**
 * Кнопка под TV-фокус (стиль «В»: заливка): высота, отступы и текст берутся из Tv.Button / TvText, радиус 6.
 * Зона нажатия на касании — не меньше AD.MIN_TOUCH_DP.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ADButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ADButtonKind = ADButtonKind.Primary,
    size: ADButtonSize = ADButtonSize.Default,
    enabled: Boolean = true,
    tvFocus: Boolean = false,
    /** Кнопка-открыватель окна: пока окно открыто, держит светлую заливку (как при фокусе). Только при tvFocus. */
    selected: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    /** Что-то справа от текста (счётчик, крестик). */
    trailing: (@Composable () -> Unit)? = null,
    /** Явный цвет текста (например, белый на тёмном hero). */
    contentColor: Color? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val src = remember { MutableInteractionSource() }
    val (bg, fg, bd) = when (kind) {
        ADButtonKind.Primary -> Triple(AppPalette.greenPrimary, Color.White, null)
        ADButtonKind.Secondary -> Triple(AppPalette.surfaceVar, AppPalette.textPrimary, null)
        ADButtonKind.Outline -> Triple(AppPalette.bg, AppPalette.textPrimary, AppPalette.line)
        ADButtonKind.Ghost -> Triple(Color.Transparent, AppPalette.textPrimary, null)
        ADButtonKind.SuccessTint -> Triple(AppPalette.greenTint, AppPalette.statusDone, AppPalette.statusDone.copy(alpha = .3f))
    }
    val shape = RoundedCornerShape(Tv.Radius.Md)
    val focused by src.collectIsRemoteFocusedAsState()
    // Внешний Box: зона нажатия >= 48dp на касании (визуальная высота остаётся как на ПК).
    Box(
        modifier = modifier
            .let { if (tvFocus) it else it.defaultMinSize(minHeight = AD.MIN_TOUCH_DP.dp) }
            // Кнопка в фокусе подрастает: рисуем её над соседями.
            .zIndex(if (tvFocus && focused) 1f else 0f)
            .combinedClickable(interactionSource = src, indication = null, enabled = enabled, role = Role.Button, onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
    ) {
        // Фокус без рамки и увеличения: тень у кнопок с заливкой и заливка фокуса поверх фона.
        var v: Modifier = (
            if (tvFocus) Modifier.adFocusLift(src, shape, shadow = kind == ADButtonKind.Primary || kind == ADButtonKind.Secondary || kind == ADButtonKind.SuccessTint)
            else Modifier
        )
            .height(size.h)
            .background(if (enabled) bg else bg.copy(alpha = .5f), shape)
        if (bd != null) v = v.border(BorderStroke(1.dp, bd), shape)
        if (tvFocus) {
            // Стиль «В»: заливка фокуса поверх фона (Primary — осветление, остальные — тон из палитры/темы).
            val fill = when (kind) {
                ADButtonKind.Primary -> Color.White.copy(alpha = .08f)
                ADButtonKind.Secondary, ADButtonKind.SuccessTint -> AppPalette.greenTintFocus
                else -> ADColors.focusFill
            }
            v = v.adFocusFill(src, shape, fill)
            if (selected) v = v.background(fill, shape)
        }
        Row(
            modifier = v.padding(horizontal = size.px),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Tv.Space.Sm, Alignment.CenterHorizontally),
        ) {
            leading?.invoke()
            Text(text, color = contentColor ?: fg, style = size.text, fontWeight = size.weight, maxLines = 1)
            trailing?.invoke()
        }
    }
}
