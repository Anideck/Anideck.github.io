package com.techlads.composetv.features.home

import com.techlads.composetv.ui.common.design.Tv
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
private fun shimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(
        initialValue = -600f,
        targetValue  = 1200f,
        animationSpec = infiniteRepeatable(
            animation  = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerX"
    )
    return Brush.linearGradient(
        colors = listOf(Color(0xFFE0E0E0), Color(0xFFF0F0F0), Color(0xFFE0E0E0)),
        start  = Offset(x, 0f),
        end    = Offset(x + 600f, 0f)
    )
}

@Composable
fun SkeletonAnimeRow(count: Int = 6) {
    val brush = shimmerBrush()
    Row(
        modifier              = Modifier.padding(vertical = Tv.Space.Md),
        horizontalArrangement = Arrangement.spacedBy(Tv.Grid.LargeGx)
    ) {
        repeat(count) {
            // Размер как у плитки сетки: постер 2:3 + полоска с названием.
            Box(
                Modifier
                    .width(Tv.Grid.LargeMin)
                    .height(Tv.Grid.LargeMin * 1.5f + Tv.Space.Xxxl)
                    .background(brush, RoundedCornerShape(Tv.Radius.Md))
            )
        }
    }
}
