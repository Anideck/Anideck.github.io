@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.widgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceBorder
import androidx.tv.material3.ClickableSurfaceColors
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ClickableSurfaceScale
import androidx.tv.material3.ClickableSurfaceShape
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.techlads.composetv.ui.common.design.ADColors
import com.techlads.composetv.ui.common.design.adFocusFill

@Composable
fun BorderedFocusableItem(
    modifier: Modifier = Modifier,
    borderRadius: Dp = 12.dp,
    @Suppress("UNUSED_PARAMETER") scale: ClickableSurfaceScale = ClickableSurfaceDefaults.scale(focusedScale = 1f), // зум убран, параметр оставлен для совместимости
    color: ClickableSurfaceColors = ClickableSurfaceDefaults.colors(
        containerColor = colorScheme.onSurface,
        focusedContainerColor = colorScheme.onSurface, // инверсия фокуса убрана: фокус рисует adFocusFill
        contentColor = colorScheme.surface,
        focusedContentColor = colorScheme.surface
    ),
    @Suppress("UNUSED_PARAMETER") border: ClickableSurfaceBorder = ClickableSurfaceDefaults.border(), // рамка убрана, параметр оставлен для совместимости
    shape: ClickableSurfaceShape = ClickableSurfaceDefaults.shape(
        shape = RoundedCornerShape(borderRadius),
        focusedShape = RoundedCornerShape(borderRadius)
    ),
    onClick: () -> Unit,
    content: @Composable (BoxScope.() -> Unit)
) {
    val src = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Surface(
        onClick = { onClick() },
        interactionSource = src,
        scale = ClickableSurfaceDefaults.scale(scale = 1f, focusedScale = 1f, pressedScale = 1f),
        colors = color,
        border = ClickableSurfaceDefaults.border(),
        glow = ClickableSurfaceDefaults.glow(),
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .adFocusFill(src, RoundedCornerShape(borderRadius), ADColors.focusFillOnDark)
    ) {
        content()
    }
}

@Preview
@Composable
private fun BorderedFocusableItemPrev() {
    BorderedFocusableItem(onClick = {}) {
        Text(text = "Preview Text")
    }
}
