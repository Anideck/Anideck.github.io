@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.translations

import com.techlads.composetv.widgets.TvButton
import com.techlads.composetv.ui.common.design.ADColors
import com.techlads.composetv.widgets.ADFillSurface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Button
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.techlads.composetv.data.model.Episode
import com.techlads.composetv.data.model.Translation
import com.techlads.composetv.data.repository.Anime365Repository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class TranslationState {
    object Loading : TranslationState()
    data class Success(val episode: Episode) : TranslationState()
    data class Error(val message: String) : TranslationState()
}

sealed class EmbedState {
    object Idle : EmbedState()
    object Loading : EmbedState()
    data class Error(val message: String) : EmbedState()
}

@HiltViewModel
class TranslationPickerViewModel @Inject constructor(
    private val repository: Anime365Repository
) : ViewModel() {

    private val _state = MutableStateFlow<TranslationState>(TranslationState.Loading)
    val state: StateFlow<TranslationState> = _state

    private val _embedState = MutableStateFlow<EmbedState>(EmbedState.Idle)
    val embedState: StateFlow<EmbedState> = _embedState

    fun load(episodeId: Int) {
        viewModelScope.launch {
            _state.value = TranslationState.Loading
            repository.getEpisode(episodeId)
                .onSuccess { _state.value = TranslationState.Success(it) }
                .onFailure { _state.value = TranslationState.Error(it.message ?: "Ошибка") }
        }
    }

    fun fetchVideoUrl(translationId: Int, onReady: (String) -> Unit) {
        viewModelScope.launch {
            _embedState.value = EmbedState.Loading
            repository.getTranslationEmbed(translationId)
                .onSuccess { embed ->
                    val url = embed.bestUrl
                    if (url != null) {
                        _embedState.value = EmbedState.Idle
                        onReady(url)
                    } else {
                        _embedState.value = EmbedState.Error("Нет доступных видео")
                    }
                }
                .onFailure {
                    _embedState.value = EmbedState.Error(it.message ?: "Ошибка загрузки")
                }
        }
    }
}

@Composable
fun TranslationPickerScreen(
    episodeId: Int,
    onBackPressed: () -> Unit,
    onVideoReady: (url: String) -> Unit,
    viewModel: TranslationPickerViewModel = hiltViewModel()
) {
    BackHandler(onBack = onBackPressed)
    LaunchedEffect(episodeId) { viewModel.load(episodeId) }

    val state by viewModel.state.collectAsState()
    val embedState by viewModel.embedState.collectAsState()

    Box(Modifier.fillMaxSize().background(Color(0xFF0A0A0F))) {
        when (val s = state) {
            is TranslationState.Loading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = Color.White)
            }
            is TranslationState.Error -> {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Ошибка: ${s.message}", color = Color.White)
                    Spacer(Modifier.height(16.dp))
                    TvButton(onClick = onBackPressed) { Text("Назад") }
                }
            }
            is TranslationState.Success -> {
                val episode = s.episode
                val translations = episode.translations.filter { it.isActive == 1 }

                Column(Modifier.fillMaxSize().padding(40.dp)) {
                    Text(
                        text = episode.fullTitle.ifBlank { "Эпизод ${episode.number}" },
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Выберите озвучку или субтитры",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(24.dp))

                    when (val es = embedState) {
                        is EmbedState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                                Text("Получаем видео...", color = Color.White)
                            }
                        }
                        is EmbedState.Error -> {
                            Text(
                                text = "Ошибка: ${es.message}",
                                color = Color(0xFFFF5252),
                                fontSize = 14.sp
                            )
                            Spacer(Modifier.height(12.dp))
                            // После ошибки показываем список снова
                            TranslationList(translations, viewModel, onVideoReady)
                        }
                        is EmbedState.Idle -> {
                            TranslationList(translations, viewModel, onVideoReady)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TranslationList(
    translations: List<Translation>,
    viewModel: TranslationPickerViewModel,
    onVideoReady: (String) -> Unit
) {
    val voices = translations.filter { it.typeKind == "voice" }
    val subs = translations.filter { it.typeKind == "sub" }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (voices.isNotEmpty()) {
            item { SectionHeader("Озвучка") }
            items(voices, key = { it.id }) { t ->
                TranslationItem(t) {
                    viewModel.fetchVideoUrl(t.id, onVideoReady)
                }
            }
        }
        if (subs.isNotEmpty()) {
            item { Spacer(Modifier.height(8.dp)); SectionHeader("Субтитры") }
            items(subs, key = { it.id }) { t ->
                TranslationItem(t) {
                    viewModel.fetchVideoUrl(t.id, onVideoReady)
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.5f),
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun TranslationItem(translation: Translation, onClick: () -> Unit) {
    ADFillSurface(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small, containerColor = Color.White.copy(alpha = 0.07f), fillColor = ADColors.focusFillOnDark) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = translation.authors.ifBlank { translation.displayQuality },
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
                if (translation.qualityType.isNotBlank()) {
                    Text(
                        text = translation.qualityType.uppercase(),
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 12.sp
                    )
                }
            }
            Box(
                modifier = Modifier.background(
                    color = when (translation.typeKind) {
                        "voice" -> Color(0xFF1E88E5)
                        "sub" -> Color(0xFF43A047)
                        else -> Color.Gray
                    },
                    shape = RoundedCornerShape(4.dp)
                )
            ) {
                Text(
                    text = translation.displayQuality,
                    color = Color.White,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}
