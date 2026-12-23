@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.home

import androidx.compose.runtime.Composable
import androidx.tv.material3.ExperimentalTvMaterial3Api
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
fun HomeScreen(
    /** Запуск без сети при скачанном: открыть «Мои списки» (там вкладка «Скачано» включится сама) и убрать заставку. */
    openDownloadsOnStart: Boolean = false,
    onSeriesClick: (seriesId: Int) -> Unit,
    onMomentClick: (momentId: Int, title: String) -> Unit,
    onLogout: () -> Unit,
    onLoginShikimori: () -> Unit = {},
    onLoginAnime365: () -> Unit = {},
    onPlayDownloaded: () -> Unit = {},
) {
    HomeScreenContent(
        onItemFocus = { _, _ -> },
        usedTopBar = MutableStateFlow(false), // По умолчанию Drawer, как в Ichime
        toggleNavigationBar = {},
        onSongClick = {},
        onSeriesClick = onSeriesClick,
        onMomentClick = onMomentClick,
        onLogout = onLogout,
        onLoginShikimori = onLoginShikimori,
        onLoginAnime365 = onLoginAnime365,
        onPlayDownloaded = onPlayDownloaded,
        openDownloadsOnStart = openDownloadsOnStart,
    )
}
