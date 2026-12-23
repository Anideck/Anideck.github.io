package com.techlads.composetv.features.home.navigation

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import com.google.accompanist.navigation.animation.AnimatedNavHost
import com.google.accompanist.navigation.animation.composable
import com.techlads.composetv.features.catalog.CatalogPlaceholderScreen
import com.techlads.composetv.features.favorites.FavoritesScreen
import com.techlads.composetv.features.history.HistoryScreen
import com.techlads.composetv.features.home.CatalogScreen
import com.techlads.composetv.features.home.NewEpisodesScreen
import com.techlads.composetv.features.search.SearchScreen
import com.techlads.composetv.features.settings.screens.profile.ProfileScreen
import com.techlads.composetv.features.settings.SettingsScreen
import com.techlads.composetv.navigation.tabEnterTransition
import com.techlads.composetv.navigation.tabExitTransition

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun NestedHomeScreenNavigation(
    navController: NavHostController,
    onItemClick: (parent: Int, child: Int) -> Unit,
    onSongClick: () -> Unit,
    onSeriesClick: (Int) -> Unit,
    onMomentClick: (momentId: Int, title: String) -> Unit,
    onLogout: () -> Unit,
    onLoginShikimori: () -> Unit = {},
    onLoginAnime365: () -> Unit = {},
    onPlayDownloaded: () -> Unit = {},
) {
    AnimatedNavHost(navController = navController, startDestination = NestedScreens.Home.title) {
        composable(
            NestedScreens.Home.title,
            enterTransition = { tabEnterTransition() },
            exitTransition = { tabExitTransition() }) {
            CatalogScreen(
                onSeriesClick = onSeriesClick,
                onMomentClick = onMomentClick
            )
        }

        composable(
            "catalog",
            enterTransition = { tabEnterTransition() },
            exitTransition = { tabExitTransition() }) {
            CatalogPlaceholderScreen(onSeriesClick = onSeriesClick)
        }

        composable(
            NestedScreens.Search.title,
            enterTransition = { tabEnterTransition() },
            exitTransition = { tabExitTransition() }) {
            SearchScreen(onSeriesClick = onSeriesClick)
        }

        composable(
            NestedScreens.Favorites.title,
            enterTransition = { tabEnterTransition() },
            exitTransition = { tabExitTransition() }) {
            FavoritesScreen(onSeriesClick = onSeriesClick, onPlayDownloaded = onPlayDownloaded)
        }

        composable(
            NestedScreens.History.title,
            enterTransition = { tabEnterTransition() },
            exitTransition = { tabExitTransition() }) {
            HistoryScreen(onSeriesClick = onSeriesClick)
        }

        // «Уведомления» и «Профиль» — такие же разделы, как остальные пункты рейки (не окна поверх экрана).
        composable(
            NestedScreens.Notifications.title,
            enterTransition = { tabEnterTransition() },
            exitTransition = { tabExitTransition() }) {
            NewEpisodesScreen(onSeriesClick = onSeriesClick)
        }

        composable(
            NestedScreens.Profile.title,
            enterTransition = { tabEnterTransition() },
            exitTransition = { tabExitTransition() }) {
            ProfileScreen(onLoginShikimori = onLoginShikimori, onLoginAnime365 = onLoginAnime365)
        }

        composable(
            NestedScreens.Settings.title,
            enterTransition = { tabEnterTransition() },
            exitTransition = { tabExitTransition() }) {
            SettingsScreen(onLogout = onLogout)
        }
    }
}
