package com.techlads.composetv.features.home.leftmenu.data

import com.techlads.composetv.features.home.leftmenu.model.MenuItem
import com.techlads.composetv.features.home.navigation.NestedScreens.Favorites
import com.techlads.composetv.features.home.navigation.NestedScreens.Home
import com.techlads.composetv.features.home.navigation.NestedScreens.Search
import com.techlads.composetv.features.home.navigation.NestedScreens.Settings
import compose.icons.LineAwesomeIcons
import compose.icons.lineawesomeicons.*

object MenuData {
    val menuItems = listOf(
        MenuItem(Home.title, "Главная", LineAwesomeIcons.HomeSolid),
        MenuItem("catalog", "Каталог", LineAwesomeIcons.VideoSolid),
        MenuItem(Favorites.title, "Мой список", LineAwesomeIcons.HeartSolid),
        MenuItem(Settings.title, "Настройки", LineAwesomeIcons.CogSolid),
    )

    val searchItem = MenuItem(
        Search.title,
        "Поиск",
        LineAwesomeIcons.SearchSolid,
    )

    val settingsItem = MenuItem(
        Settings.title,
        "Настройки",
        LineAwesomeIcons.CogSolid,
    )

    val profile = MenuItem(
        "profile",
        "Профиль",
        LineAwesomeIcons.UserCircle,
    )
}
