package com.techlads.composetv.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.techlads.composetv.data.model.ShikimoriHistoryEntry
import com.techlads.composetv.data.model.TranslationType
import com.techlads.composetv.data.repository.Anime365Repository
import com.techlads.composetv.features.history.HistoryContent
import com.techlads.composetv.features.home.NewEpisodesContent
import com.techlads.composetv.features.home.NotificationsUiState
import com.techlads.composetv.features.home.navigation.NestedScreens
import com.techlads.composetv.features.home.navigation.rail.HomeRail
import com.techlads.composetv.features.home.navigation.rail.HomeRailController
import com.techlads.composetv.features.search.SearchContent
import com.techlads.composetv.features.search.SearchState
import com.techlads.composetv.features.settings.AccountsUiState
import com.techlads.composetv.features.settings.SettingsScreen
import com.techlads.composetv.features.settings.SettingsViewModel
import com.techlads.composetv.features.settings.screens.profile.ProfileContent
import com.techlads.composetv.theme.AppBg
import com.techlads.composetv.theme.ComposeTvTheme
import com.techlads.composetv.ui.common.UiScaleState
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.utils.AppPreferences
import com.techlads.composetv.utils.WatchHistoryEntry

/**
 * Превью разделов, которые в приложении лежат внутри каркаса с боковой рейкой (см. HomeScreenContent):
 * рейка 56 dp слева (свёрнутая) + экран шириной «окно минус рейка», как на реальном ТВ.
 * Данные фейковые, без сети и ViewModel. Для Hilt-экранов используются их `...Content` без ViewModel.
 */
@Composable
internal fun PreviewShell(selectedId: String, notifications: Int = 1, content: @Composable () -> Unit) {
    UiScaleState.scale = 1.0f
    ComposeTvTheme {
        BoxWithConstraints(Modifier.fillMaxSize().background(AppBg)) {
            val railW = Tv.Shell.RailWidth
            Box(Modifier.fillMaxSize().padding(start = railW)) { content() }
            HomeRail(
                selectedId = selectedId,
                userInitial = "A",
                notificationsCount = notifications,
                onNavigate = {},
                controller = remember { HomeRailController() },
                onEnterContent = { false },
                widthState = rememberUpdatedState(railW),
                modifier = Modifier.align(Alignment.TopStart),
            )
        }
    }
}

// ─── Фейковые данные ──────────────────────────────────────────────────────────────────────────

private fun previewShikiHistory(count: Int = 10) = List(count) { i ->
    ShikimoriHistoryEntry(
        id = i + 1,
        createdAt = java.time.OffsetDateTime.now().minusHours((i * 2 + 1).toLong()).toString(),
        description = "Просмотрено <b>${i % 4 + 1} эпизода</b>",
        target = previewAnime(i),
    )
}

private fun previewAppHistory(count: Int = 10) = List(count) { i ->
    val now = System.currentTimeMillis()
    WatchHistoryEntry(
        animeId = i + 1,
        title = previewAnime(i).displayName,
        posterUrl = "",
        episode = i + 1,
        positionMs = (i * 3L + 2) * 60_000,
        durationMs = 24 * 60_000L,
        completed = i % 4 == 3,
        updatedAt = now - i * 3_600_000L,
    )
}

private fun previewGaps(count: Int = 6) = List(count) { i ->
    Anime365Repository.WatchGap(
        shikimoriAnimeId = i + 1,
        anime365SeriesId = i + 1,
        title = previewAnime(i).displayName,
        posterUrl = "",
        watchedEpisodes = 10 + i,
        availableEpisodes = 11 + i + (i % 3),
        translationType = if (i % 2 == 0) TranslationType.VOICE_RU else TranslationType.SUB_RU,
        team = if (i % 3 == 0) "AniLibria" else null,
    )
}

// ─── История ──────────────────────────────────────────────────────────────────────────────────

@Preview(name = "История", device = TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun HistoryPreview() = PreviewShell(NestedScreens.History.title) {
    HistoryContent(
        shiki = previewShikiHistory(), shikiLoading = false, shikiFailed = false,
        app = previewAppHistory(), onSeriesClick = {},
    )
}

@Preview(name = "История · пусто", device = TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun HistoryEmptyPreview() = PreviewShell(NestedScreens.History.title) {
    HistoryContent(shiki = emptyList(), shikiLoading = false, shikiFailed = false, app = emptyList(), onSeriesClick = {})
}

// ─── Новые серии (раздел «Уведомления») ───────────────────────────────────────────────────────

@Preview(name = "Уведомления · новые серии", device = TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun NotificationsPreview() = PreviewShell(NestedScreens.Notifications.title) {
    NewEpisodesContent(NotificationsUiState(isLoading = false, gaps = previewGaps()), onSeriesClick = {})
}

@Preview(name = "Уведомления · пусто", device = TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun NotificationsEmptyPreview() = PreviewShell(NestedScreens.Notifications.title, notifications = 0) {
    NewEpisodesContent(NotificationsUiState(isLoading = false), onSeriesClick = {})
}

// ─── Профиль ──────────────────────────────────────────────────────────────────────────────────

@Preview(name = "Профиль", device = TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun ProfilePreview() = PreviewShell(NestedScreens.Profile.title) {
    ProfileContent(
        AccountsUiState(shikimoriLoggedIn = true, shikimoriNick = "nickname", shikimoriTitles = 698, anime365LoggedIn = true),
    )
}

@Preview(name = "Профиль · не вошли", device = TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun ProfileLoggedOutPreview() = PreviewShell(NestedScreens.Profile.title) {
    ProfileContent(AccountsUiState(shikimoriLoggedIn = false, shikimoriNick = "", anime365LoggedIn = false))
}

// ─── Поиск ────────────────────────────────────────────────────────────────────────────────────

@Preview(name = "Поиск · недавние запросы", device = TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun SearchRecentPreview() = PreviewShell(NestedScreens.Search.title) {
    SearchContent(
        query = "", state = SearchState.Idle,
        recent = listOf("сакура", "ван пис", "тетрадь смерти", "магическая битва"),
    )
}

@Preview(name = "Поиск · результаты", device = TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun SearchResultsPreview() = PreviewShell(NestedScreens.Search.title) {
    SearchContent(
        query = "сакура", state = SearchState.Success(List(10) { previewAnime(it) }), recent = emptyList(),
    )
}

// ─── Настройки ────────────────────────────────────────────────────────────────────────────────

@Preview(name = "Настройки", device = TV_DEVICE, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun SettingsPreview() {
    // SettingsViewModel — обычный класс поверх SharedPreferences: собираем руками, Hilt в превью не нужен.
    val ctx = LocalContext.current
    val vm = remember { SettingsViewModel(AppPreferences(ctx)) }
    PreviewShell(NestedScreens.Settings.title) { SettingsScreen(viewModel = vm) }
}
