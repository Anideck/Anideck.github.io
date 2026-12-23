@file:OptIn(ExperimentalTvMaterial3Api::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.techlads.composetv.features.home.hero

import com.techlads.composetv.widgets.TvButton
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.*
import coil.compose.AsyncImage
import com.techlads.composetv.data.model.PersonalEpisode

@Composable
fun HeroSection(
    episodes: List<PersonalEpisode>,
    onPlayClick: (Int) -> Unit
) {
    val carouselState = rememberCarouselState()
    
    Carousel(
        itemCount = episodes.size,
        modifier = Modifier
            .fillMaxWidth()
            .height(380.dp)
            .padding(24.dp)
            .focusProperties {
                exit = { direction ->
                    if (direction == FocusDirection.Up) FocusRequester.Default else FocusRequester.Cancel
                }
            },
        carouselState = carouselState,
        carouselIndicator = {
            if (episodes.isNotEmpty()) {
                CarouselDefaults.IndicatorRow(
                    itemCount = episodes.size,
                    activeItemIndex = carouselState.activeItemIndex,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(32.dp),
                    indicator = { isActive ->
                        val activeColor = Color.White
                        val inactiveColor = Color.White.copy(alpha = 0.3f)
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(if (isActive) activeColor else inactiveColor)
                        )
                    }
                )
            }
        },
        contentTransformEndToStart = fadeIn(tween(1000)).togetherWith(fadeOut(tween(1000))),
        contentTransformStartToEnd = fadeIn(tween(1000)).togetherWith(fadeOut(tween(1000)))
    ) { index ->
        val episode = episodes[index]
        
        // Обновляем глобальный фон постером эпизода
        LaunchedEffect(index) {
            BackgroundState.update(episode.posterUrl)
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // Контент карусели теперь "парит" поверх глобального фона
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 32.dp, bottom = 48.dp)
                    .fillMaxWidth(0.6f)
            ) {
                // Маленький надзаголовок с метаданными
                Text(
                    text = "НОВИНКА • ${episode.episodeNumber} СЕРИЯ",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.6f),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = episode.titleRu,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Black,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = Color.White
                )
                
                Text(
                    text = episode.updateType,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                TvButton(
                    onClick = { onPlayClick(episode.seriesId) },
                    contentPadding = ButtonDefaults.ContentPadding,
                    colors = ButtonDefaults.colors(
                        containerColor = Color.White,
                        contentColor = Color.Black
                    )
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Смотреть")
                }
            }
        }
    }
}
