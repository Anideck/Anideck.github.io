@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.player.controls

import com.techlads.composetv.ui.common.design.collectIsRemoteFocusedAsState
import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface

private val AccentColor = Color(0xFFC7D95F)

@Composable
fun VideoPlayerControlsIcon(
    modifier: Modifier = Modifier,
    state: PlayerControlsState,
    isPlaying: Boolean,
    @DrawableRes icon: Int,
    contentDescription: String? = null,
    isActive: Boolean = false,
    onClick: () -> Unit = {},
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsRemoteFocusedAsState()

    LaunchedEffect(isFocused && isPlaying) {
        if (isFocused && isPlaying) {
            state.showControls()
        }
    }

    Surface(
        modifier = modifier,
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = CircleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isActive) AccentColor.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.25f),
            focusedContainerColor = if (isActive) AccentColor else Color.White,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.15f),
        interactionSource = interactionSource,
    ) {
        Icon(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            painter = painterResource(id = icon),
            contentDescription = contentDescription,
            tint = if (isActive || isFocused) Color.Black else Color.White,
        )
    }
}
