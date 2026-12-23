package com.techlads.composetv.widgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.techlads.composetv.theme.AppDivider
import com.techlads.composetv.theme.AppLine
import com.techlads.composetv.theme.AppSurface
import com.techlads.composetv.theme.AppSurfaceVar
import com.techlads.composetv.theme.AppTextPrimary
import com.techlads.composetv.theme.AppTextSecondary
import com.techlads.composetv.theme.GreenPrimary
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText

/*
 * Единый вид диалогов ТВ. Использовать ВНУТРИ ADDialog { ... }.
 *
 * Бюджет по высоте на холсте 960×540: доступно 540 − 2·27 = 486 dp. Карточка сама ограничивает себя этой высотой
 * (maxHeight от безопасной зоны): заголовок и блок действий закреплены, список между ними прокручивается.
 * Поэтому «Закрыть» и «Удалить» никогда не уезжают за экран, сколько бы строк ни пришло.
 *
 * Типовой расчёт (статусы списка, 6 строк): 2·20 (поля) + 28 (заголовок) + 21 (подзаголовок) + 12 + 6·48 (строки 44 + зазор 4)
 * + 12 + 1 + 12 + 44 (действия) = 458 dp.
 */

/** Компактный режим диалога: карточка выставляет его для строк и кнопок внутри. */
val LocalADDialogCompact = compositionLocalOf { false }

/**
 * Карточка диалога: заголовок, необязательный подзаголовок, прокручиваемое тело, закреплённая строка действий.
 * [compact] — уже и ниже (строки 36 dp, текст Meta): для меню у кнопок шапки карточки.
 * [scrollable] = false — тело без собственной прокрутки (внутри свой список, например TvLazyColumn).
 */
@Composable
fun ADDialogCard(
    title: String?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    subtitleColor: Color = AppTextSecondary,
    width: Dp = Tv.Dialog.WidthM,
    compact: Boolean = false,
    scrollable: Boolean = true,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(if (compact) Tv.Radius.Lg else Tv.Radius.Xl)
    val pad = if (compact) Tv.Dialog.CompactPad else Tv.Dialog.Pad
    val gap = if (compact) Tv.Space.Sm else Tv.Space.Md
    BoxWithConstraints(
        Modifier.fillMaxSize().padding(horizontal = Tv.Safe.H, vertical = Tv.Safe.V),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier
                .width(if (width < maxWidth) width else maxWidth)
                .heightIn(max = maxHeight)
                .pointerInput(Unit) { detectTapGestures { } }   // тап по карточке не должен закрывать диалог через затемнение
                .background(AppSurface, shape)
                .border(BorderStroke(1.dp, AppLine), shape)
                .padding(pad),
        ) {
          CompositionLocalProvider(LocalADDialogCompact provides compact) {
            if (title != null) {
                Text(
                    title, color = AppTextPrimary, style = if (compact) TvText.Body else TvText.Heading, fontWeight = FontWeight.Bold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        subtitle, color = subtitleColor, style = if (compact) TvText.Caption else TvText.Meta,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = Tv.Space.Xxs),
                    )
                }
                Spacer(Modifier.height(gap))
            }
            val body = Modifier.weight(1f, fill = false)
            Column(if (scrollable) body.verticalScroll(rememberScrollState()) else body, content = content)
            if (actions != null) {
                Spacer(Modifier.height(gap))
                Box(Modifier.fillMaxWidth().height(1.dp).background(AppDivider))
                Spacer(Modifier.height(gap))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Tv.Space.Sm), content = actions)
            }
          }
        }
    }
}

/**
 * Строка выбора 44 dp (+ зазор 4). [selected] — акцентная заливка, акцентный текст и точка справа.
 * [initialFocus] — на неё встаёт фокус при открытии (обычно выбранное значение).
 */
@Composable
fun ADDialogRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    accent: Color = GreenPrimary,
    initialFocus: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val compact = LocalADDialogCompact.current
    ADFillSurface(
        onClick = onClick,
        modifier = modifier
            .padding(vertical = Tv.Dialog.RowGap / 2)
            .fillMaxWidth()
            .height(if (compact) Tv.Dialog.CompactRowHeight else Tv.Dialog.RowHeight)
            .adInitialFocus(initialFocus),
        shape = RoundedCornerShape(Tv.Radius.Md),
        containerColor = if (selected) accent.copy(alpha = 0.12f) else AppSurfaceVar,
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = if (compact) Tv.Space.Md else Tv.Dialog.RowPadX),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                label,
                color = if (selected) accent else AppTextPrimary,
                style = if (compact) TvText.Meta else TvText.Body,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (selected) {
                Box(Modifier.padding(start = Tv.Space.Sm).size(Tv.Space.Sm).background(accent, CircleShape))
            } else if (trailing != null) {
                trailing()
            }
        }
    }
}

/** Кнопка в строке действий (44 dp). Передавать `Modifier.weight(1f)`, чтобы кнопки делили строку поровну. */
@Composable
fun ADDialogButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
    initialFocus: Boolean = false,
) {
    val red = Color(0xFFE53935)
    val compact = LocalADDialogCompact.current
    ADFillSurface(
        onClick = onClick,
        modifier = modifier.height(if (compact) Tv.Dialog.CompactActionHeight else Tv.Dialog.ActionHeight).adInitialFocus(initialFocus),
        shape = RoundedCornerShape(Tv.Radius.Md),
        containerColor = if (danger) red.copy(alpha = 0.08f) else AppSurfaceVar,
    ) {
        Box(Modifier.fillMaxSize().padding(horizontal = Tv.Space.Md), contentAlignment = Alignment.Center) {
            Text(
                text,
                color = if (danger) red else AppTextSecondary,
                style = TvText.Button,
                textAlign = TextAlign.Center,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
