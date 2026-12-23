package com.techlads.composetv.phone.navigation

sealed class PhoneScreens(val route: String) {
    object Login              : PhoneScreens("phone_login")
    object ShikimoriAuth      : PhoneScreens("phone_shikimori_auth")
    object VideoModeChoice    : PhoneScreens("phone_video_mode_choice")
    object Home               : PhoneScreens("phone_home")
    object Catalog            : PhoneScreens("phone_catalog")
    object MyList   : PhoneScreens("phone_mylist")
    object History  : PhoneScreens("phone_history")
    object Search   : PhoneScreens("phone_search")
    object Profile  : PhoneScreens("phone_profile")
    object Notifications : PhoneScreens("phone_notifications")
    object Settings : PhoneScreens("phone_settings")

    object SeriesDetail : PhoneScreens("phone_series_detail") {
        const val ARG = "seriesId"
        val fullRoute = "phone_series_detail/{$ARG}"
        fun navigate(id: Int) = "phone_series_detail/$id"
    }

    object Player : PhoneScreens("phone_player") {
        const val ARG_URL = "url"
        val fullRoute = "phone_player?$ARG_URL={$ARG_URL}"
        fun navigate(url: String) = "phone_player?$ARG_URL=${java.net.URLEncoder.encode(url, "UTF-8")}"
    }

    object MomentPlayer : PhoneScreens("phone_moment_player") {
        const val ARG_ID    = "momentId"
        const val ARG_TITLE = "momentTitle"
        val fullRoute = "phone_moment_player/{$ARG_ID}?$ARG_TITLE={$ARG_TITLE}"
        fun navigate(id: Int, title: String): String {
            val encoded = java.net.URLEncoder.encode(title, "UTF-8")
            return "phone_moment_player/$id?$ARG_TITLE=$encoded"
        }
    }

    object Episodes : PhoneScreens("phone_episodes") {
        const val ARG_SERIES_ID        = "seriesId"
        const val ARG_SERIES_TITLE     = "seriesTitle"
        const val ARG_TOTAL_EPISODES   = "totalEpisodes"
        const val ARG_EPISODES_WATCHED = "episodesWatched"
        val fullRoute = "phone_episodes/{$ARG_SERIES_ID}?$ARG_SERIES_TITLE={$ARG_SERIES_TITLE}&$ARG_TOTAL_EPISODES={$ARG_TOTAL_EPISODES}&$ARG_EPISODES_WATCHED={$ARG_EPISODES_WATCHED}"
        fun navigate(seriesId: Int, seriesTitle: String, totalEpisodes: Int = -1, episodesWatched: Int = 0): String {
            val encoded = java.net.URLEncoder.encode(seriesTitle, "UTF-8")
            return "phone_episodes/$seriesId?$ARG_SERIES_TITLE=$encoded&$ARG_TOTAL_EPISODES=$totalEpisodes&$ARG_EPISODES_WATCHED=$episodesWatched"
        }
    }
}
