@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.widgets

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceColors
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ClickableSurfaceGlow
import androidx.tv.material3.ClickableSurfaceScale
import androidx.tv.material3.ClickableSurfaceShape
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.ShapeDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.techlads.composetv.ui.common.design.adFocusFill

@Composable
fun FocusableItem(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: ClickableSurfaceShape = ClickableSurfaceDefaults.shape(
        shape = ShapeDefaults.Small,
        focusedShape = ShapeDefaults.Small
    ),
    color: ClickableSurfaceColors = ClickableSurfaceDefaults.colors(
        containerColor = colorScheme.surface,
        focusedContainerColor = colorScheme.surface, // тинт фокуса убран: фокус рисует adFocusFill
        contentColor = colorScheme.onSurface,
        focusedContentColor = colorScheme.onSurface
    ),
    glow: ClickableSurfaceGlow = ClickableSurfaceDefaults.glow(),
    @Suppress("UNUSED_PARAMETER") scale: ClickableSurfaceScale = ClickableSurfaceDefaults.scale(focusedScale = 1f), // зум убран, параметр оставлен для совместимости
    content: @Composable (BoxScope.() -> Unit)
) {
    val src = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Surface(
        onClick = { onClick() },
        interactionSource = src,
        scale = ClickableSurfaceDefaults.scale(scale = 1f, focusedScale = 1f, pressedScale = 1f),
        colors = color,
        glow = ClickableSurfaceDefaults.glow(),
        shape = shape,
        modifier = modifier
            .fillMaxWidth()
            .adFocusFill(src, androidx.compose.material3.MaterialTheme.shapes.small),
    ) {
        content()
    }
}

@Preview
@Composable
fun FocusableItemPrev() {
    FocusableItem(onClick = {}) {
        Text(text = "Preview Text")
    }
}
