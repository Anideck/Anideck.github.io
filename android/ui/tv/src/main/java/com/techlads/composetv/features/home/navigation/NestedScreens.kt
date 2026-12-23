package com.techlads.composetv.features.home.navigation

sealed class NestedScreens(val title: String) {
    object Home : NestedScreens("home")
    object Search : NestedScreens("search")
    object Favorites : NestedScreens("favourites")
    object History : NestedScreens("history")
    object Settings : NestedScreens("settings")
    object Notifications : NestedScreens("notifications")
    object Profile : NestedScreens("profile")
}
