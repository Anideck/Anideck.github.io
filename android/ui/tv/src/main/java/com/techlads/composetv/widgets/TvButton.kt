@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.widgets

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonBorder
import androidx.tv.material3.ButtonColors
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ButtonGlow
import androidx.tv.material3.ButtonScale
import androidx.tv.material3.ButtonShape
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.techlads.composetv.ui.common.design.adFocusFill
import com.techlads.composetv.ui.common.design.adFocusLift

@Composable
fun TvButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @Suppress("UNUSED_PARAMETER") scale: ButtonScale = ButtonDefaults.scale(focusedScale = 1f), // зум убран, параметр оставлен для совместимости
    @Suppress("UNUSED_PARAMETER") glow: ButtonGlow = ButtonDefaults.glow(),
    shape: ButtonShape = ButtonDefaults.shape(),
    colors: ButtonColors = ButtonDefaults.colors(
        containerColor = androidx.tv.material3.MaterialTheme.colorScheme.surfaceVariant,
        contentColor = androidx.tv.material3.MaterialTheme.colorScheme.onSurfaceVariant,
        focusedContainerColor = androidx.tv.material3.MaterialTheme.colorScheme.surfaceVariant, // инверсия фокуса убрана: фокус рисует adFocusFill
        focusedContentColor = androidx.tv.material3.MaterialTheme.colorScheme.onSurfaceVariant,
        pressedContainerColor = androidx.tv.material3.MaterialTheme.colorScheme.surfaceVariant,
        pressedContentColor = androidx.tv.material3.MaterialTheme.colorScheme.onSurfaceVariant,
    ),
    tonalElevation: Dp = 0.dp,
    border: ButtonBorder = ButtonDefaults.border(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .adFocusLift(interactionSource, androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
            .adFocusFill(interactionSource, androidx.compose.foundation.shape.RoundedCornerShape(8.dp)),
        enabled = enabled,
        scale = ButtonDefaults.scale(scale = 1f, focusedScale = 1f, pressedScale = 1f),
        glow = ButtonDefaults.glow(),
        shape = shape,
        colors = colors,
        tonalElevation = tonalElevation,
        border = border,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content,
    )
}
