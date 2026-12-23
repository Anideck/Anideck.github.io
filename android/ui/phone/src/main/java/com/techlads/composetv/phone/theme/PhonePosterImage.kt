package com.techlads.composetv.phone.theme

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
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter

/** Тот же принцип фильтрации, что и на TV (см. ui/tv/theme/NetworkImage.kt) — Shikimori на часть
 *  тайтлов отдаёт не 404, а чисто белую картинку-заглушку ("missing_original.jpg" и т.п.). */
fun String?.isUsablePosterUrlPhone(): Boolean = !isNullOrBlank() && !contains("missing_", ignoreCase = true)

private val PhonePosterPlaceholderGradient = Brush.linearGradient(
    listOf(Color(0xFF6F9375), Color(0xFF35492E))
)

/** Постер с единой зелёной заглушкой — та же визуальная система, что и на TV, отрисованная
 *  обычными Material3-компонентами (TV-версия использует androidx.tv.material3, модули не
 *  делят рантайм, поэтому composable здесь свой, а не общий). Ловит и заведомо битый URL,
 *  и реальный сбой загрузки (сеть, 404) через onState — просто пустого места вместо постера
 *  теперь быть не должно нигде в приложении. */
@Composable
fun PhonePosterImage(
    url: String?,
    contentDescription: String?,
    fallbackLabel: String = "",
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    if (!url.isUsablePosterUrlPhone()) {
        PhonePosterPlaceholder(fallbackLabel, modifier)
        return
    }

    // Одна попытка на втором зеркале (shikimori.io ↔ shikimori.one): у части пользователей один из хостов не открывается.
    var current by remember(url) { mutableStateOf(url) }
    var triedMirror by remember(url) { mutableStateOf(false) }
    var loadFailed by remember(url) { mutableStateOf(false) }
    if (loadFailed) {
        PhonePosterPlaceholder(fallbackLabel, modifier)
    } else {
        AsyncImage(
            model = current,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
            onState = { state ->
                if (state is AsyncImagePainter.State.Error) {
                    val mirror = if (triedMirror) null else otherShikimoriHostPhone(current.orEmpty())
                    if (mirror != null) { triedMirror = true; current = mirror } else loadFailed = true
                }
            }
        )
    }
}

private fun otherShikimoriHostPhone(url: String): String? = when {
    url.contains("://shikimori.io/") || url.contains("://shikimori.io:") -> url.replaceFirst("://shikimori.io", "://shikimori.one")
    url.contains("://shikimori.one/") || url.contains("://shikimori.one:") -> url.replaceFirst("://shikimori.one", "://shikimori.io")
    else -> null
}

@Composable
private fun PhonePosterPlaceholder(fallbackLabel: String, modifier: Modifier = Modifier) {
    Box(modifier.background(PhonePosterPlaceholderGradient), contentAlignment = Alignment.Center) {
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
                imageVector = Icons.Rounded.Movie,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(22.dp)
            )
            val letter = fallbackLabel.trim().take(1).uppercase()
            if (letter.isNotBlank()) {
                Text(
                    text = letter,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

/** Три "кубика", по очереди пульсирующих — телефонный аналог TV CubeLoader (ui/tv/theme/NetworkImage.kt),
 *  замена системному CircularProgressIndicator там, где хочется что-то более "в стиле приложения". */
@Composable
fun PhoneCubeLoader(modifier: Modifier = Modifier, color: Color = PhoneGreen) {
    val transition = rememberInfiniteTransition(label = "phone_cube_loader")
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        repeat(3) { index ->
            val scale by transition.animateFloat(
                initialValue = 0.45f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 560, delayMillis = index * 130, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "phone_cube_scale_$index"
            )
            Box(
                Modifier
                    .size(10.dp)
                    .scale(scale)
                    .background(color.copy(alpha = 0.35f + 0.65f * scale), RoundedCornerShape(3.dp))
            )
        }
    }
}
