package com.techlads.composetv.features.home.navigation

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavHostController
import com.google.accompanist.navigation.animation.rememberAnimatedNavController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun NestedHomeNavigation(
    usedTopBar: StateFlow<Boolean>,
    toggleTopBar: () -> Unit,
    navController: NavHostController,
    onItemFocus: (parent: Int, child: Int) -> Unit,
    onSongClick: () -> Unit,
    onSeriesClick: (Int) -> Unit,
    onMomentClick: (momentId: Int, title: String) -> Unit,
    onLogout: () -> Unit,
    onLoginShikimori: () -> Unit = {},
    onLoginAnime365: () -> Unit = {},
    onPlayDownloaded: () -> Unit = {},
) {
    NestedHomeScreenNavigation(
        navController, onItemFocus, onSongClick, onSeriesClick, onMomentClick, onLogout,
        onLoginShikimori, onLoginAnime365, onPlayDownloaded,
    )
}

@OptIn(ExperimentalAnimationApi::class)
@Preview
@Composable
private fun NestedHomeNavigationPrev() {
    NestedHomeNavigation(MutableStateFlow(false), {},  rememberAnimatedNavController(), { _, _ -> }, {}, {}, { _, _ -> }, {})
}
