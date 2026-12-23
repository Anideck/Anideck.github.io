package com.techlads.composetv.phone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.techlads.composetv.data.repository.Anime365Repository
import com.techlads.composetv.features.home.NotificationsViewModel
import com.techlads.composetv.phone.theme.*

/** Бэкенд общий с TV (NotificationsViewModel из feature:home) — тут только UI в стиле телефона.
 *  Список — живой разрыв "просмотрено vs доступно" (см. допрос 29 авг): удалять руками не
 *  нужно, досмотрел — само пропадёт при следующем обновлении. */
@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onSeriesClick: (Int) -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    Column(modifier = Modifier.fillMaxSize().background(PhoneBg)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(PhoneSurface).padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Зона нажатия 48dp (раньше была 38dp: иконка 22dp + padding 8dp)
            Box(
                modifier = Modifier.size(48.dp).clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = PhoneTextSecondary, modifier = Modifier.size(22.dp))
            }
            Text("Уведомления", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PhoneTextPrimary, modifier = Modifier.padding(start = 4.dp))
        }

        // На планшете список во всю ширину экрана растягивался и читался хуже — тот же
        // потолок-и-центрирование, что и в Профиле.
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.fillMaxSize().widthIn(max = 640.dp)) {
                when {
                    state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PhoneGreen)
                    }
                    state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Ошибка: ${state.error}", color = PhoneTextSecondary, fontSize = 13.sp)
                    }
                    state.gaps.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Новых серий нет — ты в курсе всего", color = PhoneTextHint, fontSize = 13.sp)
                    }
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = PhoneDim.ScreenPad, vertical = 8.dp)
                    ) {
                        items(state.gaps, key = { it.shikimoriAnimeId }) { gap ->
                            GapRowPhone(gap = gap, onClick = { onSeriesClick(gap.shikimoriAnimeId) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GapRowPhone(gap: Anime365Repository.WatchGap, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(PhoneDim.RadiusCard))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.width(46.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp)).background(PhoneSurface2)) {
            PhonePosterImage(url = gap.posterUrl, contentDescription = gap.title, fallbackLabel = gap.title, modifier = Modifier.fillMaxSize())
        }
        Column(Modifier.weight(1f)) {
            Text(gap.title, color = PhoneTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(gapLabel(gap), color = PhoneTextSecondary, fontSize = 11.5.sp, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

private fun gapLabel(gap: Anime365Repository.WatchGap): String {
    val from = gap.watchedEpisodes + 1
    return if (from == gap.availableEpisodes) "Серия $from доступна"
    else "Серии $from–${gap.availableEpisodes} доступны"
}
