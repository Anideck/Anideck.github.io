package com.techlads.composetv.navigation

sealed class Screens(val title: String) {

    // Авторизация через WebView (smotret-anime → кнопка "Войти через Shikimori")
    object Login : Screens("login_screen")

    // Нативный экран входа (email + пароль)
    object NativeLogin : Screens("native_login")

    // Обязательный OAuth-вход в Shikimori — без него приложение не пускает дальше
    object ShikimoriAuth : Screens("shikimori_auth")

    // Выбор источника видео (Anime365 / бесплатные) — один раз, после входа в Shikimori на чистой установке
    object VideoModeChoice : Screens("video_mode_choice")

    // Главная / каталог
    object Home : Screens("home_screen")

    // Детальная страница аниме
    // route: series_detail/{seriesId}
    object SeriesDetail : Screens("series_detail") {
        const val ARG_SERIES_ID = "seriesId"
        val route = "$title/{$ARG_SERIES_ID}"
        fun navigate(seriesId: Int) = "$title/$seriesId"
    }

    // Экран серий (выбор эпизода + типа перевода)
    // route: episodes/{seriesId}
    object Episodes : Screens("episodes") {
        const val ARG_SERIES_ID        = "seriesId"
        const val ARG_SERIES_TITLE     = "seriesTitle"
        const val ARG_TOTAL_EPISODES   = "totalEpisodes"
        const val ARG_EPISODES_WATCHED = "episodesWatched"
        val route = "$title/{$ARG_SERIES_ID}?$ARG_SERIES_TITLE={$ARG_SERIES_TITLE}&$ARG_TOTAL_EPISODES={$ARG_TOTAL_EPISODES}&$ARG_EPISODES_WATCHED={$ARG_EPISODES_WATCHED}"
        fun navigate(seriesId: Int, seriesTitle: String, totalEpisodes: Int = -1, episodesWatched: Int = 0): String {
            val encoded = java.net.URLEncoder.encode(seriesTitle, "UTF-8")
            return "$title/$seriesId?$ARG_SERIES_TITLE=$encoded&$ARG_TOTAL_EPISODES=$totalEpisodes&$ARG_EPISODES_WATCHED=$episodesWatched"
        }
    }

    // WebView-авторизация с параметрическим URL
    object LoginWebView : Screens("login_webview") {
        const val ARG_URL = "loginUrl"
        val route = "$title/{$ARG_URL}"
        fun navigate(url: String) = "$title/${java.net.URLEncoder.encode(url, "UTF-8")}"
    }

    // Плеер — принимает URL (URL-encoded)
    // route: player_screen/{encodedUrl}
    object Player : Screens("player_screen") {
        const val ARG_URL = "encodedUrl"
        val route = "$title/{$ARG_URL}"
        fun navigate(url: String) = "$title/${java.net.URLEncoder.encode(url, "UTF-8")}"
    }

    // Загрузка и воспроизведение момента через WebView-интерцепт
    // route: moment_player/{momentId}/{encodedTitle}
    object MomentPlayer : Screens("moment_player") {
        const val ARG_MOMENT_ID    = "momentId"
        const val ARG_MOMENT_TITLE = "momentTitle"
        val route = "$title/{$ARG_MOMENT_ID}/{$ARG_MOMENT_TITLE}"
        fun navigate(momentId: Int, momentTitle: String) =
            "${this.title}/$momentId/${java.net.URLEncoder.encode(momentTitle.ifBlank { "Момент" }, "UTF-8")}"
    }
}
