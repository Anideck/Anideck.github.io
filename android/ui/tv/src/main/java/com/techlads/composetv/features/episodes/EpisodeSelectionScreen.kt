@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.episodes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.*
import com.techlads.composetv.data.model.Episode
import com.techlads.composetv.data.model.Translation

@Composable
fun EpisodeSelectionScreen(
    seriesId: Int,
    onBackPressed: () -> Unit,
    onPlayClick: (Translation) -> Unit,
    viewModel: EpisodeSelectionViewModel = hiltViewModel()
) {
    LaunchedEffect(seriesId) { viewModel.load(seriesId) }
    val state by viewModel.state.collectAsState()

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0D0D12))) {
        when (val s = state) {
            is EpisodesState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            is EpisodesState.Error   -> Text(s.message, modifier = Modifier.align(Alignment.Center), color = Color.White)
            is EpisodesState.Success -> EpisodeSelectionContent(
                state = s,
                onBackPressed = onBackPressed,
                onTypeClick = { viewModel.selectType(it) },
                onEpisodeClick = { ep ->
                    // Smart Play Logic: find translation of selected type
                    val translation = ep.episode.translations.find { it.type == s.selectedType?.id }
                        ?: ep.episode.translations.firstOrNull()
                    
                    translation?.let { onPlayClick(it) }
                }
            )
        }
    }
}

@Composable
fun EpisodeSelectionContent(
    state: EpisodesState.Success,
    onBackPressed: () -> Unit,
    onTypeClick: (LocalTranslationType) -> Unit,
    onEpisodeClick: (EpisodeWithMetadata) -> Unit
) {
    Row(modifier = Modifier.fillMaxSize()) {
        // SIDEBAR
        Column(
            modifier = Modifier
                .width(300.dp)
                .fillMaxHeight()
                .background(Color.Black.copy(alpha = 0.3f))
                .padding(40.dp)
        ) {
            Text(
                text = "← К ОПИСАНИЮ",
                color = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.clickable { onBackPressed() },
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(40.dp))
            Text(
                text = "ТИП ПЕРЕВОДА",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.5f),
                letterSpacing = 2.sp
            )
            Spacer(Modifier.height(20.dp))
            state.translationTypes.forEach { type ->
                TypeButton(
                    type = type,
                    isActive = type == state.selectedType,
                    onClick = { onTypeClick(type) }
                )
            }
        }

        // MAIN CONTENT
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(40.dp)
        ) {
            Text(
                text = "Серии: ${state.selectedType?.title ?: ""}",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
            Spacer(Modifier.height(40.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.episodes) { ep ->
                    EpisodeRow(
                        episode = ep,
                        selectedTypeId = state.selectedType?.id,
                        onClick = { onEpisodeClick(ep) }
                    )
                }
            }
        }
    }
}

@Composable
fun TypeButton(type: LocalTranslationType, isActive: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isActive) Color(0xFFFFC107) else Color.White.copy(alpha = 0.05f),
            focusedContainerColor = if (isActive) Color(0xFFFFC107) else Color.White.copy(alpha = 0.1f)
        ),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = type.title, fontWeight = FontWeight.Bold, color = Color.White)
            Text(text = type.count.toString(), fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
        }
    }
}

@Composable
fun EpisodeRow(episode: EpisodeWithMetadata, selectedTypeId: String?, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.02f),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.03f),
            focusedContainerColor = Color.White,
            contentColor = Color.White,
            focusedContentColor = Color.Black
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(25.dp)
        ) {
            Text(
                text = episode.episode.number,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.width(30.dp),
                color = LocalContentColor.current.copy(alpha = 0.5f)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = episode.episode.title.ifBlank { "Серия ${episode.episode.number}" },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                episode.jikanMetadata?.title?.let { malTitle ->
                    Text(
                        text = malTitle,
                        fontSize = 14.sp,
                        color = LocalContentColor.current.copy(alpha = 0.6f)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                val translation = episode.episode.translations.find { it.type == selectedTypeId }
                Text(
                    text = translation?.authors ?: "Автовыбор",
                    color = if (LocalContentColor.current == Color.Black) Color.Black else Color(0xFFFFC107),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                episode.jikanMetadata?.aired?.let { aired ->
                    Text(
                        text = aired.substringBefore("T"),
                        fontSize = 12.sp,
                        color = LocalContentColor.current.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}
