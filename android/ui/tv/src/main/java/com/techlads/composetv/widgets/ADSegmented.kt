@file:OptIn(ExperimentalComposeUiApi::class)

package com.techlads.composetv.widgets

import com.techlads.composetv.ui.common.design.collectIsRemoteFocusedAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.ui.common.design.AD
import com.techlads.composetv.ui.common.design.ADColors
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import com.techlads.composetv.ui.common.design.adFocusFill

@Immutable
data class SegItem<T : Any>(val id: T, val label: String, val count: String? = null)

/**
 * Переключатель разделов (на Главной и в «Моих списках»): одна белая плашка-подложка (surface + контур line) по ширине пунктов, внутри пункты.
 * Это именно выбор «один из нескольких», а не набор кнопок: фокус на пункте отмечает его сразу ([onFocus]),
 * содержимое меняет вызывающий код (см. TabAutoSwitch).
 *
 * Вид пункта целиком собран из токенов (Tv.*, TvText, AppPalette, ADColors), как у ADButton и стиль фокуса «В»
 * (без зума и рамки, заливка за AD.MOTION_FILL_MS):
 *  • выбран, фокус в переключателе: как Primary-кнопка (зелёная заливка, белый текст) + осветление фокуса;
 *  • выбран, фокус ушёл вниз в карточки: как SuccessTint-кнопка без рамки (greenTint, зелёный текст), «где вы»;
 *  • не выбран, фокус на нём (пока не сработало автопереключение): заливка фокуса ADColors.focusFill;
 *  • не выбран: прозрачный, вторичный текст.
 * Вес шрифта у всех пунктов одинаковый (как у кнопок), чтобы смена выбора не двигала соседей.
 * Вход в группу (например, «вверх» из карточек) всегда попадает на выбранный пункт.
 */
@Composable
fun <T : Any> ADSegmented(
    items: List<SegItem<T>>,
    mark: T,
    requester: (T) -> FocusRequester,
    onFocus: (T) -> Unit,
    onClick: (T) -> Unit,
    modifier: Modifier = Modifier,
    /** Дополнительно к каждому пункту: например, куда ведёт «вниз» и перехват «вниз», пока вкладка не применилась. */
    itemModifier: (T) -> Modifier = { Modifier },
) {
    var groupFocused by remember { mutableStateOf(false) }
    val trackShape = RoundedCornerShape(Tv.Radius.Xl)
    Row(
        modifier = modifier
            // Подложка по ширине пунктов, а не на всю ширину строки сетки/колонки.
            .wrapContentWidth(Alignment.Start)
            .focusProperties { enter = { requester(mark) } }
            .onFocusChanged { groupFocused = it.hasFocus }
            .focusGroup()
            .background(AppPalette.surface, trackShape)
            .border(BorderStroke(1.dp, AppPalette.line), trackShape)
            .padding(Tv.Segmented.Pad),
        horizontalArrangement = Arrangement.spacedBy(Tv.Segmented.Gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            Segment(
                item = item,
                selected = item.id == mark,
                groupFocused = groupFocused,
                modifier = Modifier.focusRequester(requester(item.id)).then(itemModifier(item.id)),
                onFocus = { onFocus(item.id) },
                onClick = { onClick(item.id) },
            )
        }
    }
}

@Composable
private fun <T : Any> Segment(
    item: SegItem<T>,
    selected: Boolean,
    groupFocused: Boolean,
    modifier: Modifier,
    onFocus: () -> Unit,
    onClick: () -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsRemoteFocusedAsState()
    // Отметка пункта по фокусу (автопереключение вкладок): срабатывает на входе фокуса, как и раньше.
    val hasRealFocus by src.collectIsFocusedAsState()
    LaunchedEffect(hasRealFocus) { if (hasRealFocus) onFocus() }

    val shape = RoundedCornerShape(Tv.Radius.Lg)
    val solid = selected && groupFocused
    val baseBg = when {
        solid -> AppPalette.greenPrimary
        selected -> AppPalette.greenTint
        else -> Color.Transparent
    }
    val fg = when {
        solid -> Color.White
        selected -> AppPalette.greenPrimary
        else -> AppPalette.textSecondary
    }
    val anim = tween<Color>(AD.MOTION_FILL_MS, easing = LinearOutSlowInEasing)
    val bg by animateColorAsState(baseBg, anim, label = "segBg")
    val ink by animateColorAsState(fg, anim, label = "segInk")
    // Заливка фокуса: поверх зелёного — осветление (как у Primary-кнопки), иначе общий тон фокуса.
    val fill = if (solid) Color.White.copy(alpha = .22f) else ADColors.focusFill

    Row(
        modifier = modifier
            .height(Tv.Button.Height)
            .background(bg, shape)
            .adFocusFill(src, shape, fill)
            .clickable(interactionSource = src, indication = null, role = Role.Tab, onClick = onClick)
            .padding(horizontal = Tv.Button.Pad),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            item.label, color = ink, style = TvText.Button, maxLines = 1,
        )
        item.count?.let {
            Text(
                it, color = if (solid) Color.White.copy(alpha = .8f) else AppPalette.textHint,
                style = TvText.Caption, modifier = Modifier.padding(start = Tv.Segmented.CountGap),
            )
        }
    }
}
