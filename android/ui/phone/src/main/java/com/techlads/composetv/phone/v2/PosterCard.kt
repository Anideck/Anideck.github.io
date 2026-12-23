package com.techlads.composetv.phone.v2

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.techlads.composetv.data.model.ShikimoriAnime
import com.techlads.composetv.phone.theme.PhonePosterImage
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.ui.common.design.adClickable

/** Карточка тайтла для сеток: постер с метками, под ним название и подписи. */
@Composable
fun PhPosterCard(
    anime: ShikimoriAnime,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    isNew: Boolean = false,
    caption: String? = null,
    progress: Float = 0f,
    onLongClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(Ph.RadiusLg)
    Column(modifier.adClickable(shape = shape, onLongClick = onLongClick, onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(shape).background(AppPalette.surfaceVar)) {
            PhonePosterImage(
                url = anime.image.previewUrl, contentDescription = anime.displayName,
                fallbackLabel = anime.displayName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
            )
            if (badge != null) Badge(badge, AppPalette.scrim, Modifier.align(Alignment.TopStart))
            val score = anime.scoreValue ?: 0.0
            if (score > 0.0) Badge("★ ${anime.score}", AppPalette.warm, Modifier.align(Alignment.TopEnd))
            if (isNew) Badge("Новая серия", AppPalette.red, Modifier.align(Alignment.BottomStart))
            if (progress > 0f) {
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(AppPalette.scrim)) {
                    Box(Modifier.fillMaxWidth(progress.coerceAtMost(1f)).fillMaxHeight().background(AppPalette.greenPrimary))
                }
            }
        }
        Text(
            anime.displayName, color = AppPalette.textPrimary, style = PhText.Button,
            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Ph.Sm),
        )
        val meta = listOf(kindName(anime.kind), anime.airedOn?.take(4).orEmpty()).filter { it.isNotEmpty() }
        if (meta.isNotEmpty()) Text(meta.joinToString(" · "), color = AppPalette.textSecondary, style = PhText.Meta)
        if (caption != null) {
            Text(caption, color = AppPalette.textSecondary, style = PhText.Meta, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun Badge(text: String, color: Color, modifier: Modifier) {
    Text(
        text, color = Color.White, style = PhText.Nav,
        modifier = modifier.padding(Ph.Sm).clip(RoundedCornerShape(Ph.Xs)).background(color)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

internal fun kindName(kind: String): String = when (kind) {
    "tv" -> "TV"
    "movie" -> "Фильм"
    "ova" -> "OVA"
    "ona" -> "ONA"
    "special", "tv_special" -> "Спешл"
    "music" -> "Клип"
    else -> ""
}
