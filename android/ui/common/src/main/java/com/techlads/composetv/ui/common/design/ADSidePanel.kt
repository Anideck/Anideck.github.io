@file:OptIn(androidx.compose.animation.ExperimentalAnimationApi::class)

package com.techlads.composetv.ui.common.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techlads.composetv.ui.common.AppPalette

/*
 * Боковая панель телефона и планшета (плеер в ландшафте): выезжает справа и закрывает только часть кадра.
 * Закрывается тапом по затемнению (в том числе повторным тапом по кнопке, которая её открыла, потому что
 * затемнение лежит поверх всего экрана), крестиком в шапке и системным «Назад». «Назад» обрабатывает
 * вызывающий экран, как это уже сделано в плеере. Одновременно открыта одна панель.
 * Выбор значения из списка закрывает панель (это решает вызывающий код в onClick строки);
 * живые настройки (переключатели, степперы) панель не закрывают.
 * Тайминги берутся из AD.MOTION_POPUP_IN_MS и AD.MOTION_POPUP_OUT_MS.
 */
@Composable
fun ADSidePanel(
    visible: Boolean,
    onDismiss: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    width: Dp = 340.dp,
    background: Color = Color(0xFF14181A),
    content: @Composable ColumnScope.() -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(AD.MOTION_POPUP_IN_MS)),
        exit = fadeOut(tween(AD.MOTION_POPUP_OUT_MS)),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            )
            Column(
                modifier = modifier
                    .align(Alignment.CenterEnd)
                    .animateEnterExit(
                        enter = slideInHorizontally(tween(AD.MOTION_POPUP_IN_MS, easing = LinearOutSlowInEasing)) { it / 3 },
                        exit = slideOutHorizontally(tween(AD.MOTION_POPUP_OUT_MS)) { it / 3 },
                    )
                    .fillMaxHeight()
                    .width(width)
                    .background(background)
                    // Тап по пустому месту панели не должен проваливаться в затемнение и закрывать её.
                    .pointerInput(Unit) { detectTapGestures { } }
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            title.uppercase(), color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp,
                        )
                        if (subtitle != null) {
                            Text(subtitle, color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = Color.White)
                    }
                }
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    content = content,
                )
            }
        }
    }
}

/** Строка выбора внутри [ADSidePanel]: выбранная подсвечена акцентом, высота под палец не меньше 52dp. */
@Composable
fun ADPanelRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: String? = null,
) {
    val accent = AppPalette.greenBright
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            label,
            color = if (selected) accent else Color.White,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            Text(trailing, color = Color.White.copy(alpha = 0.55f), fontSize = 12.sp, maxLines = 1)
        }
    }
}
