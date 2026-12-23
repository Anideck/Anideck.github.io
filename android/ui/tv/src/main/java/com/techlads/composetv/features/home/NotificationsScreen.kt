@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.home

import com.techlads.composetv.ui.common.design.ADColors
import com.techlads.composetv.widgets.ADFillSurface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.foundation.lazy.list.itemsIndexed
import androidx.tv.material3.*
import com.techlads.composetv.data.repository.Anime365Repository
import com.techlads.composetv.theme.*

/**
 * "Отдельный экран Уведомления" — рисуется поверх всего Home (см. допрос), а не через Dialog(),
 * поэтому фокус ставим сами: тот же класс бага, что чинили в CatalogFilterScreen.
 * Список — живой разрыв "просмотрено vs доступно" (см. допрос 29 авг): удалять руками не нужно,
 * досмотрел — само пропадёт при следующем обновлении.
 */
@Composable
fun NotificationsScreen(
    onDismiss: () -> Unit,
    onSeriesClick: (Int) -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    // Экран рисуется обычным composable-оверлеем поверх Home (не Dialog(), не отдельный
    // route), а на Home уже висит свой BackHandler, который на системный Back показывает
    // "Выйти из приложения?" — тот самый OnBackPressedDispatcher, а не Compose-фокус. Раньше
    // тут ловили Back только через onPreviewKeyEvent (завязан на фокус конкретного элемента) —
    // этого недостаточно, событие могло раньше долететь до диспетчера и уйти в Home. Явный
    // BackHandler с более "молодой" регистрацией (композится, пока экран открыт) перехватывает
    // системный Back первым и не даёт ему провалиться в диалог выхода (см. допрос 31 авг).
    // Back обрабатывает общий каркас окна (ADPanel).

    val state by viewModel.state.collectAsState()
    // Раньше фокус ставился на первую карточку уведомления — но она существует ТОЛЬКО в ветке
    // "список непустой" ниже. Если разрывов нет (самый частый случай) или экран упал в ошибку,
    // этот FocusRequester вообще никуда не прикреплён — а requestFocus() на неприкреплённый
    // FocusRequester кидает IllegalStateException и валит всё приложение (см. крэш-лог). Кнопка
    // "Назад" отрисована всегда, независимо от состояния — безопасный якорь для любого исхода.
    val backFocusRequester = remember { FocusRequester() }
    LaunchedEffect(state.isLoading) { if (!state.isLoading) backFocusRequester.requestFocus() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBg)
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = AppDim.ScreenPad, vertical = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Уведомления", color = AppTextPrimary, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                ADFillSurface(onClick = onDismiss, modifier = Modifier.focusRequester(backFocusRequester), shape = RoundedCornerShape(8.dp), containerColor = AppSurfaceVar) {
                    Text("Назад", color = AppTextPrimary, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
                }
            }

            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GreenPrimary)
                }
                state.error != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Ошибка: ${state.error}", color = AppTextSecondary, fontSize = 14.sp)
                }
                state.gaps.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Новых серий нет — ты в курсе всего", color = AppTextHint, fontSize = 15.sp)
                }
                else -> TvLazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = AppDim.ScreenPad, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(state.gaps, key = { _, it -> it.shikimoriAnimeId }) { index, gap ->
                        GapRow(
                            gap      = gap,
                            onClick  = { onSeriesClick(gap.shikimoriAnimeId) },
                            // TvLazyColumn (androidx.tv.foundation, старая alpha-версия) не умеет
                            // сам отдавать фокус вверх за свои границы — см. допрос 29 авг.
                            modifier = if (index == 0) Modifier.focusProperties { up = backFocusRequester } else Modifier
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GapRow(gap: Anime365Repository.WatchGap, modifier: Modifier = Modifier, onClick: () -> Unit) {
    ADFillSurface(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(AppDim.RadiusCard), containerColor = AppSurface) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(Modifier.width(56.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp)).background(AppSurfaceVar)) {
                PosterImage(url = gap.posterUrl, contentDescription = gap.title, fallbackLabel = gap.title, modifier = Modifier.fillMaxSize())
            }
            Column(Modifier.weight(1f)) {
                Text(gap.title, color = AppTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(gapLabel(gap), color = AppTextSecondary, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

private fun gapLabel(gap: Anime365Repository.WatchGap): String {
    val from = gap.watchedEpisodes + 1
    return if (from == gap.availableEpisodes) "Серия $from доступна"
    else "Серии $from–${gap.availableEpisodes} доступны"
}
