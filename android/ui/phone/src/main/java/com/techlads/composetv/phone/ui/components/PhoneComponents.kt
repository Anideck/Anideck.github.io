package com.techlads.composetv.phone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techlads.composetv.data.model.ShikimoriUserRateEntry
import com.techlads.composetv.data.model.Series
import com.techlads.composetv.phone.theme.*
import com.techlads.composetv.ui.common.design.adClickable

// ─── Section header ───────────────────────────────────────────────────────────

@Composable
fun SectionHeader(
    title: String,
    count: Int? = null,
    onMoreClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = PhoneDim.ScreenPad, end = PhoneDim.ScreenPad, top = 14.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp)
                    .background(PhoneGreen, RoundedCornerShape(2.dp))
            )
            Spacer(Modifier.width(8.dp))
            Text(
                title,
                fontSize   = 16.sp,
                fontWeight = FontWeight.Bold,
                color      = PhoneTextPrimary
            )
            if (count != null) {
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .background(PhoneBlue.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        "$count",
                        fontSize   = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color      = PhoneBlue
                    )
                }
            }
        }
        if (onMoreClick != null) {
            Text(
                "Все ›",
                fontSize   = 13.sp,
                fontWeight = FontWeight.Medium,
                color      = PhoneGreen,
                modifier   = Modifier.clickable { onMoreClick() }
            )
        }
    }
}

// ─── Portrait anime card ──────────────────────────────────────────────────────

@Composable
fun AnimeCard(
    series: Series,
    watchedEps: Int = 0,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(PhoneDim.CardW)
            .adClickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .width(PhoneDim.CardW)
                .height(PhoneDim.CardH)
                .clip(RoundedCornerShape(PhoneDim.RadiusCard))
                .background(PhoneSurface2)
        ) {
            PhonePosterImage(
                url                = series.posterUrl.ifBlank { series.posterUrlSmall },
                contentDescription = series.title,
                fallbackLabel      = series.title,
                contentScale       = ContentScale.Crop,
                modifier           = Modifier.fillMaxSize()
            )

            // Score badge — white translucent + amber star
            val scoreVal = series.score.toDoubleOrNull() ?: 0.0
            if (scoreVal > 0.0) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .background(PhoneSurface.copy(alpha = 0.92f), RoundedCornerShape(PhoneDim.RadiusBadge))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("★", color = PhoneAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(2.dp))
                    Text(series.score, color = PhoneTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Watched badge
            if (watchedEps > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                        .background(StatusWatch, RoundedCornerShape(PhoneDim.RadiusBadge))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    val total = if (series.numberOfEpisodes > 0) series.numberOfEpisodes.toString() else "?"
                    Text(
                        "$watchedEps/$total",
                        color      = Color.White,
                        fontSize   = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Bottom gradient
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.5f)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xEE000000))))
            )
            Text(
                text       = series.title,
                color      = Color.White,
                fontSize   = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines   = 2,
                overflow   = TextOverflow.Ellipsis,
                lineHeight = 13.sp,
                modifier   = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
            )
        }

        Text(
            text     = series.year.toString(),
            fontSize = 11.sp,
            color    = PhoneTextHint,
            modifier = Modifier.padding(start = 2.dp, top = 4.dp)
        )
    }
}

// ─── Grid anime card (2-column catalog) ──────────────────────────────────────

@Composable
fun GridAnimeCard(
    series: Series,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(PhoneDim.GridCardH)
            .adClickable(shape = RoundedCornerShape(PhoneDim.RadiusCard), onClick = onClick)
            .background(PhoneSurface2)
    ) {
        PhonePosterImage(
            url                = series.posterUrl.ifBlank { series.posterUrlSmall },
            contentDescription = series.title,
            fallbackLabel      = series.title,
            contentScale       = ContentScale.Crop,
            modifier           = Modifier.fillMaxSize()
        )

        // Score — white translucent + amber star
        val scoreVal = series.score.toDoubleOrNull() ?: 0.0
        if (scoreVal > 0.0) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .background(PhoneSurface.copy(alpha = 0.92f), RoundedCornerShape(PhoneDim.RadiusBadge))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("★", color = PhoneAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(2.dp))
                Text(series.score, color = PhoneTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.55f)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xEE000000))))
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
        ) {
            Text(
                text       = series.title,
                color      = Color.White,
                fontSize   = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines   = 2,
                overflow   = TextOverflow.Ellipsis,
                lineHeight = 14.sp
            )
            Text(
                text     = "${series.year}${if (series.numberOfEpisodes > 0) " · ${series.numberOfEpisodes} эп." else ""}",
                color    = Color.White.copy(alpha = 0.6f),
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

// ─── Grid anime card (Shikimori, каталог/поиск после миграции) ───────────────

@Composable
fun ShikimoriGridAnimeCard(
    anime: com.techlads.composetv.data.model.ShikimoriAnime,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(PhoneDim.GridCardH)
            .adClickable(shape = RoundedCornerShape(PhoneDim.RadiusCard), onClick = onClick)
            .background(PhoneSurface2)
    ) {
        PhonePosterImage(
            url                = anime.image.previewUrl,
            contentDescription = anime.displayName,
            fallbackLabel      = anime.displayName,
            contentScale       = ContentScale.Crop,
            modifier           = Modifier.fillMaxSize()
        )

        val score = anime.scoreValue ?: 0.0
        if (score > 0.0) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .background(PhoneSurface.copy(alpha = 0.92f), RoundedCornerShape(PhoneDim.RadiusBadge))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("★", color = PhoneAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(2.dp))
                Text(anime.score, color = PhoneTextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.55f)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xEE000000))))
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
        ) {
            Text(
                text       = anime.displayName,
                color      = Color.White,
                fontSize   = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines   = 2,
                overflow   = TextOverflow.Ellipsis,
                lineHeight = 14.sp
            )
            val year = anime.airedOn?.take(4)
            if (!year.isNullOrBlank()) {
                Text(
                    text     = "$year${if (anime.episodes > 0) " · ${anime.episodes} эп." else ""}",
                    color    = Color.White.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

// ─── Continue-watching grid card (tablet multi-column layout) ────────────────

@Composable
fun CwGridCard(
    entry: ShikimoriUserRateEntry,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val anime = entry.anime ?: return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .adClickable(shape = RoundedCornerShape(PhoneDim.RadiusCard), onClick = onClick)
            .background(PhoneSurface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(topStart = PhoneDim.RadiusCard, topEnd = PhoneDim.RadiusCard, bottomStart = 0.dp, bottomEnd = 0.dp))
                .background(PhoneSurface2)
        ) {
            PhonePosterImage(
                url                = anime.image.previewUrl,
                contentDescription = anime.displayName,
                fallbackLabel      = anime.displayName,
                contentScale       = ContentScale.Crop,
                modifier           = Modifier.fillMaxSize()
            )
            Box(
                Modifier.fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd).padding(6.dp)
                    .background(Color(0xCC000000), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    "${entry.episodes}/${if (anime.episodes > 0) anime.episodes.toString() else "?"}",
                    color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold
                )
            }
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(PhoneGreenLight)
            )
        }
        Text(
            text       = anime.displayName,
            fontSize   = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color      = PhoneTextPrimary,
            maxLines   = 2,
            overflow   = TextOverflow.Ellipsis,
            lineHeight = 14.sp,
            modifier   = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
        )
    }
}

// ─── Continue-watching card ───────────────────────────────────────────────────

@Composable
fun ContinueWatchingCard(
    series: Series,
    episodesWatched: Int,
    nextEpisode: Int,
    totalEpisodes: Int,
    onClick: () -> Unit
) {
    val progress = if (totalEpisodes > 0) episodesWatched.toFloat() / totalEpisodes else 0f

    Column(
        modifier = Modifier
            .width(PhoneDim.CwCardW)
            .adClickable(shape = RoundedCornerShape(PhoneDim.RadiusCard), onClick = onClick)
            .background(PhoneSurface2)
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(PhoneDim.CwCardH)) {
            PhonePosterImage(
                url                = series.posterUrl.ifBlank { series.posterUrlSmall },
                contentDescription = series.title,
                fallbackLabel      = series.title,
                contentScale       = ContentScale.Crop,
                modifier           = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
            )
        }
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text       = series.title,
                fontSize   = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color      = PhoneTextPrimary,
                maxLines   = 1,
                overflow   = TextOverflow.Ellipsis
            )
            val totalLabel = if (totalEpisodes > 0) totalEpisodes.toString() else "?"
            Text(
                text     = "Серия $nextEpisode из $totalLabel",
                fontSize = 11.sp,
                color    = PhoneGreen,
                modifier = Modifier.padding(top = 2.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(PhoneSurface3)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(PhoneGreenLight)
                )
            }
        }
    }
}
