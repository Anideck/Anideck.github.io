@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Movie
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter

/** Shikimori на часть тайтлов отдаёт не 404, а картинку-заглушку ("missing_original.jpg" и т.п.) —
 *  чисто белый файл. Просто грузить её как обычный постер значит рисовать белое пятно на карточке. */
fun String?.isUsablePosterUrl(): Boolean = !isNullOrBlank() && !contains("missing_", ignoreCase = true)

private val PosterPlaceholderGradient = Brush.linearGradient(
    listOf(Color(0xFF6F9375), Color(0xFF35492E))
)

/** Постер с единой зелёной заглушкой вместо белого/чужого "missing"-изображения. Заглушка
 *  показывается в ДВУХ случаях: 1) URL заведомо битый ("missing_*"), 2) URL выглядит валидным,
 *  но реальная загрузка провалилась (сеть, 404 и т.п. — раньше в этом случае AsyncImage молча
 *  рисовал пустоту, из-за чего карточка "Продолжить просмотр" выглядела просто белым провалом). */
@Composable
fun PosterImage(
    url: String?,
    contentDescription: String?,
    fallbackLabel: String = "",
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    if (!url.isUsablePosterUrl()) {
        PosterPlaceholder(fallbackLabel, modifier)
        return
    }

    // Одна попытка на втором зеркале (shikimori.io ↔ shikimori.one): у части пользователей один из хостов не открывается.
    var current by remember(url) { mutableStateOf(url) }
    var triedMirror by remember(url) { mutableStateOf(false) }
    var loadFailed by remember(url) { mutableStateOf(false) }
    if (loadFailed) {
        PosterPlaceholder(fallbackLabel, modifier)
    } else {
        AsyncImage(
            model = current,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
            onState = { state ->
                if (state is AsyncImagePainter.State.Error) {
                    val mirror = if (triedMirror) null else otherShikimoriHost(current.orEmpty())
                    if (mirror != null) { triedMirror = true; current = mirror } else loadFailed = true
                }
            }
        )
    }
}

/** Тот же адрес на втором зеркале Shikimori, либо null, если адрес не с Shikimori. */
private fun otherShikimoriHost(url: String): String? = when {
    url.contains("://shikimori.io/") || url.contains("://shikimori.io:") -> url.replaceFirst("://shikimori.io", "://shikimori.one")
    url.contains("://shikimori.one/") || url.contains("://shikimori.one:") -> url.replaceFirst("://shikimori.one", "://shikimori.io")
    else -> null
}

/** Заставка вместо постера: фирменный зелёный градиент + иконка "плёнки" + первая буква названия.
 *  Одна и та же на всех экранах — Home, Каталог, Мои списки, Похожие/Связанные. */
@Composable
private fun PosterPlaceholder(fallbackLabel: String, modifier: Modifier = Modifier) {
    Box(modifier.background(PosterPlaceholderGradient), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val stripeColor = Color.White.copy(alpha = 0.05f)
            val stripeWidth = size.minDimension * 0.16f
            var x = -size.height
            while (x < size.width) {
                drawLine(
                    color = stripeColor,
                    start = Offset(x, size.height),
                    end = Offset(x + size.height, 0f),
                    strokeWidth = stripeWidth
                )
                x += stripeWidth * 3f
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Filled.Movie,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(26.dp)
            )
            val letter = fallbackLabel.trim().take(1).uppercase()
            if (letter.isNotBlank()) {
                Text(
                    text = letter,
                    color = Color.White,
                    fontSize = com.techlads.composetv.ui.common.design.TvText.Heading.fontSize,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                )
            }
        }
    }
}

/** Три "кубика", по очереди пульсирующих — замена дефолтному кружку загрузки Material.
 *  Используется там, где хочется что-то более "в стиле приложения", чем системный спиннер. */
@Composable
fun CubeLoader(modifier: Modifier = Modifier, color: Color = GreenPrimary) {
    val transition = rememberInfiniteTransition(label = "cube_loader")
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(3) { index ->
            val scale by transition.animateFloat(
                initialValue = 0.45f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 560, delayMillis = index * 130, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "cube_scale_$index"
            )
            Box(
                Modifier
                    .size(12.dp)
                    .scale(scale)
                    .background(color.copy(alpha = 0.35f + 0.65f * scale), RoundedCornerShape(3.dp))
            )
        }
    }
}
