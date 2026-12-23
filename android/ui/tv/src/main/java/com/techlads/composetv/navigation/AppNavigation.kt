package com.techlads.composetv.navigation

import com.techlads.composetv.theme.AppBg
import com.techlads.composetv.features.favorites.OfflineEntryViewModel
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.runtime.LaunchedEffect
import com.techlads.composetv.data.network.Anime365Hosts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import com.techlads.composetv.ui.common.design.AD
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.google.accompanist.navigation.animation.AnimatedNavHost
import com.google.accompanist.navigation.animation.composable
import com.techlads.composetv.features.details.SeriesDetailScreen
import com.techlads.composetv.features.episodes.EpisodesScreen
import com.techlads.composetv.features.home.HomeScreen
import com.techlads.composetv.features.home.HomeViewModel
import com.techlads.composetv.features.login.LoginWebViewScreen
import com.techlads.composetv.features.login.NativeLoginFormScreen
import com.techlads.composetv.features.login.phone.PhoneLoginAnime365Screen
import com.techlads.composetv.features.login.ShikimoriAuthScreen
import com.techlads.composetv.features.login.ShikimoriQrLoginScreen
import com.techlads.composetv.features.login.VideoModeChoiceScreen
import com.techlads.composetv.features.player.MomentPlayerScreen
import com.techlads.composetv.features.player.PlayerScreen
import com.techlads.composetv.utils.AppPreferences
import com.techlads.composetv.utils.FocusMemory
import com.techlads.composetv.utils.VideoMode
import com.techlads.composetv.utils.getLoginState
import java.net.URLDecoder

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun AppNavigation(navController: NavHostController, homeViewModel: HomeViewModel) {

    val context = LocalContext.current

    val baseStart = remember {
        val prefs = AppPreferences(context)
        // Все, кто уже вошёл в Anime365 (то есть ставил приложение до появления режимов), получают ANIME365 молча.
        prefs.ensureVideoModeForExistingUser(getLoginState(context))
        when (prefs.videoModeOrNull) {
            // Чистая установка: Shikimori (нужен обоим режимам) → экран выбора источника.
            null -> if (!prefs.isShikimoriGatePassed) Screens.ShikimoriAuth.title else Screens.VideoModeChoice.title
            // Бесплатные источники: вход в Anime365 не требуется.
            VideoMode.FREE -> if (!prefs.isShikimoriGatePassed) Screens.ShikimoriAuth.title else Screens.Home.title
            // Как было всегда: Anime365 → Shikimori → главная.
            VideoMode.ANIME365 -> when {
                !getLoginState(context) -> Screens.NativeLogin.title
                !prefs.isShikimoriGatePassed -> Screens.ShikimoriAuth.title
                else -> Screens.Home.title
            }
        }
    }

    // Без сети и со скачанным — сразу «Скачано», а не «Главная» с ошибками. Решается ДО первого кадра навигации:
    // онлайн — мгновенно (синхронная проверка), офлайн — пара секунд на подъём сети и один взгляд в базу загрузок.
    // Экраны входа/выбора источника не трогаем: до них скачанного смотреть рано.
    val entryVm: OfflineEntryViewModel = hiltViewModel()
    var offlineEntry by remember {
        mutableStateOf<Boolean?>(if (baseStart != Screens.Home.title || entryVm.isOnlineNow()) false else null)
    }
    LaunchedEffect(Unit) { if (offlineEntry == null) offlineEntry = entryVm.shouldOpenDownloads() }
    if (offlineEntry == null) {
        Box(Modifier.fillMaxSize().background(AppBg))
        return
    }
    val startDestination = baseStart

    // Куда идти после успешного входа в Anime365 — если Shikimori уже авторизован
    // (например, перелогинились в Anime365, а Shikimori-токен ещё жив), сразу на Главную.
    fun afterAnime365Login(): String =
        if (AppPreferences(context).isShikimoriGatePassed) Screens.Home.title else Screens.ShikimoriAuth.title

    AnimatedNavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition    = { tabEnterTransition() },
        exitTransition     = { tabExitTransition() },
        popEnterTransition = { EnterTransition.None },
        popExitTransition  = { tabExitTransition() }
    ) {

        // ── Нативная форма входа (email + пароль) ────────────────────────────
        composable(Screens.NativeLogin.title) {
            // Сначала вход по QR (телефон), по кнопке — прежняя форма с пультом.
            var useForm by rememberSaveable { mutableStateOf(false) }
            if (useForm) {
                NativeLoginFormScreen(
                    onLoginSuccess = {
                        navController.navigate(afterAnime365Login()) {
                            popUpTo(Screens.NativeLogin.title) { inclusive = true }
                        }
                    },
                    onBack = { navController.navigateUp() },
                    onRegisterClick = {
                        navController.navigate(
                            Screens.LoginWebView.navigate("${Anime365Hosts.loginUrl}/users/register")
                        )
                    }
                )
            } else {
                PhoneLoginAnime365Screen(
                    onLoginSuccess = {
                        navController.navigate(afterAnime365Login()) {
                            popUpTo(Screens.NativeLogin.title) { inclusive = true }
                        }
                    },
                    onFallback = { useForm = true }
                )
            }
        }

        // ── WebView-авторизация ───────────────────────────────────────────────
        composable(
            route = Screens.LoginWebView.route,
            arguments = listOf(navArgument(Screens.LoginWebView.ARG_URL) { type = NavType.StringType })
        ) { backStack ->
            val encodedUrl = backStack.arguments?.getString(Screens.LoginWebView.ARG_URL)
                ?: return@composable
            val url = URLDecoder.decode(encodedUrl, "UTF-8")
            LoginWebViewScreen(
                loginUrl = url,
                onLoginSuccess = {
                    navController.navigate(afterAnime365Login()) {
                        popUpTo(Screens.Login.title) { inclusive = true }
                    }
                },
                onBack = { navController.navigateUp() }
            )
        }

        // ── Обязательный OAuth-вход в Shikimori ─────────────────────────────────
        composable(Screens.ShikimoriAuth.title) {
            // Сначала вход по QR (код с телефона), по кнопке — прежний WebView.
            // 0 — вход по QR (шаг 1 макета), 2 — WebView, 3 — ввод ника.
            var loginStage by rememberSaveable { mutableStateOf(0) }
            val onDone = {
                // Чистая установка (режим не выбран) — сначала выбор источника, иначе сразу на главную.
                val next = if (AppPreferences(context).videoModeOrNull == null) Screens.VideoModeChoice.title else Screens.Home.title
                navController.navigate(next) {
                    popUpTo(Screens.ShikimoriAuth.title) { inclusive = true }
                }
            }
            val skipVm: com.techlads.composetv.feature.auth.ShikimoriNickViewModel = androidx.hilt.navigation.compose.hiltViewModel()
            when (loginStage) {
                2 -> ShikimoriAuthScreen(onLoginComplete = { onDone() })
                3 -> com.techlads.composetv.features.login.ShikimoriNickScreen(
                    onDone = { onDone() },
                    onBack = { loginStage = 0 },
                )
                // QR сразу на экране; «Войти на этом экране» — прежний WebView.
                else -> ShikimoriQrLoginScreen(
                    onLoginComplete = { onDone() },
                    onWeb = { loginStage = 2 },
                    onNick = { loginStage = 3 },
                    onSkip = { skipVm.skip { onDone() } },
                )
            }
        }

        // ── Выбор источника видео (один раз, чистая установка) ───────────────────
        composable(Screens.VideoModeChoice.title) {
            VideoModeChoiceScreen(
                onAnime365 = {
                    AppPreferences(context).videoMode = VideoMode.ANIME365
                    val next = if (getLoginState(context)) Screens.Home.title else Screens.NativeLogin.title
                    navController.navigate(next) { popUpTo(Screens.VideoModeChoice.title) { inclusive = true } }
                },
                onFree = {
                    AppPreferences(context).videoMode = VideoMode.FREE
                    navController.navigate(Screens.Home.title) { popUpTo(Screens.VideoModeChoice.title) { inclusive = true } }
                }
            )
        }

        // ── Главная ───────────────────────────────────────────────────────────
        composable(
            Screens.Home.title,
            // Уходим на страницу тайтла / в плеер: главная под ними не анимируется (слабые ТВ-боксы), экран тайтла рисует свой фон сразу.
            exitTransition = { ExitTransition.None },
        ) {
            HomeScreen(
                openDownloadsOnStart = offlineEntry == true,
                onSeriesClick = { seriesId ->
                    navController.navigate(Screens.SeriesDetail.navigate(seriesId))
                },
                onMomentClick = { momentId, title ->
                    homeViewModel.preloadNextMoment(momentId)
                    navController.navigate(Screens.MomentPlayer.navigate(momentId, title))
                },
                onLoginShikimori = {
                    navController.navigate(Screens.ShikimoriAuth.title) { popUpTo(Screens.Home.title) { inclusive = true } }
                },
                onLoginAnime365 = {
                    navController.navigate(Screens.NativeLogin.title) { popUpTo(Screens.Home.title) { inclusive = true } }
                },
                // Скачанная серия: файл и субтитры уже подготовлены DownloadedPlayback, в адрес идёт метка.
                onPlayDownloaded = { navController.navigate(Screens.Player.navigate("downloaded")) },
                onLogout = {
                    // FREE: аккаунта Anime365 нет, «выход» ведёт на вход в Shikimori, а не в Anime365.
                    val target = if (AppPreferences(context).videoMode == VideoMode.FREE) Screens.ShikimoriAuth.title else Screens.NativeLogin.title
                    navController.navigate(target) {
                        popUpTo(Screens.Home.title) { inclusive = true }
                    }
                }
            )
        }

        // ── Детали аниме ──────────────────────────────────────────────────────
        composable(
            route = Screens.SeriesDetail.route,
            arguments = listOf(navArgument(Screens.SeriesDetail.ARG_SERIES_ID) {
                type = NavType.IntType
            }),
            // Проявление и сдвиг на 16 dp делает сам экран тайтла (только содержимое, фон не анимируется), см. SeriesDetailScreen.
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
        ) { backStack ->
            val seriesId = backStack.arguments?.getInt(Screens.SeriesDetail.ARG_SERIES_ID)
                ?: return@composable
            SeriesDetailScreen(
                seriesId = seriesId,
                onBackPressed = { navController.navigateUp() },
                onWatchClick = { id, title, totalEps, episodesWatched ->
                    navController.navigate(Screens.Episodes.navigate(id, title, totalEps, episodesWatched))
                },
                onVideoReady = { url -> navController.navigate(Screens.Player.navigate(url)) },
                onRelatedClick = { relatedId ->
                    navController.navigate(Screens.SeriesDetail.navigate(relatedId))
                },
                onStudioClick = { studioId ->
                    homeViewModel.requestCatalogFilterByStudio(studioId)
                    // Главная пересоздаётся на вкладке «Каталог» — старая запись фокуса тут уже не к месту.
                    FocusMemory.clearAll()
                    navController.navigate(Screens.Home.title) {
                        popUpTo(Screens.Home.title) { inclusive = true }
                    }
                }
            )
        }

        // ── Экран серий ───────────────────────────────────────────────────────
        composable(
            route = Screens.Episodes.route,
            arguments = listOf(
                navArgument(Screens.Episodes.ARG_SERIES_ID)        { type = NavType.IntType },
                navArgument(Screens.Episodes.ARG_SERIES_TITLE)     { type = NavType.StringType; defaultValue = "" },
                navArgument(Screens.Episodes.ARG_TOTAL_EPISODES)   { type = NavType.IntType;    defaultValue = -1 },
                navArgument(Screens.Episodes.ARG_EPISODES_WATCHED) { type = NavType.IntType;    defaultValue = 0 }
            )
        ) { backStack ->
            val seriesId        = backStack.arguments?.getInt(Screens.Episodes.ARG_SERIES_ID)        ?: return@composable
            val seriesTitle     = backStack.arguments?.getString(Screens.Episodes.ARG_SERIES_TITLE)  ?: ""
            val episodesWatched = backStack.arguments?.getInt(Screens.Episodes.ARG_EPISODES_WATCHED) ?: 0
            val totalEpisodes   = backStack.arguments?.getInt(Screens.Episodes.ARG_TOTAL_EPISODES) ?: -1
            EpisodesScreen(
                seriesId = seriesId,
                seriesTitle = seriesTitle,
                episodesWatched = episodesWatched,
                totalEpisodes = totalEpisodes,
                onBackPressed = { navController.navigateUp() },
                onVideoReady = { url ->
                    // Выход из плеера ведёт на страницу тайтла: окно «Серии» из стека убираем.
                    navController.navigate(Screens.Player.navigate(url)) {
                        popUpTo(Screens.Episodes.route) { inclusive = true }
                    }
                }
            )
        }

        // ── Загрузка момента (WebView-интерцепт) ──────────────────────────────
        composable(
            route = Screens.MomentPlayer.route,
            arguments = listOf(
                navArgument(Screens.MomentPlayer.ARG_MOMENT_ID)    { type = NavType.IntType },
                navArgument(Screens.MomentPlayer.ARG_MOMENT_TITLE) { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStack ->
            val momentId    = backStack.arguments?.getInt(Screens.MomentPlayer.ARG_MOMENT_ID) ?: return@composable
            val encodedTitle = backStack.arguments?.getString(Screens.MomentPlayer.ARG_MOMENT_TITLE) ?: ""
            val title       = URLDecoder.decode(encodedTitle, "UTF-8")
            // Момент не относится ни к какому тайтлу из истории: иначе позиция записалась бы на прошлый просмотренный тайтл.
            androidx.compose.runtime.LaunchedEffect(Unit) {
                com.techlads.composetv.features.player.VideoPlayback.historyAnimeId = 0
                com.techlads.composetv.features.player.VideoPlayback.startPositionMs = 0L
            }
            MomentPlayerScreen(
                momentId    = momentId,
                momentTitle = title,
                onBackPressed = { navController.navigateUp() },
                onVideoReady  = { url ->
                    navController.navigate(Screens.Player.navigate(url)) {
                        popUpTo(Screens.MomentPlayer.route) { inclusive = true }
                    }
                }
            )
        }

        // ── Плеер ─────────────────────────────────────────────────────────────
        composable(
            route = Screens.Player.route,
            arguments = listOf(navArgument(Screens.Player.ARG_URL) {
                type = NavType.StringType
            }),
            // Плеер: обычное проявление за MOTION_SCREEN_MS; видео стартует независимо от анимации.
            enterTransition = { fadeIn(tween(AD.MOTION_SCREEN_MS, easing = LinearOutSlowInEasing)) },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { fadeOut(tween(AD.MOTION_SCREEN_MS, easing = LinearOutSlowInEasing)) },
        ) { backStack ->
            val encodedUrl = backStack.arguments?.getString(Screens.Player.ARG_URL)
                ?: return@composable
            val url = URLDecoder.decode(encodedUrl, "UTF-8")
            // Плеер живёт в своём масштабе, не зависящем от «Масштаба интерфейса» (см. PlayerScale).
            com.techlads.composetv.features.player.PlayerDensity {
                PlayerScreen(
                    mediaUrl = url,
                    onBackPressed = { navController.navigateUp() }
                )
            }
        }
    }
}

fun tabExitTransition(duration: Int = 400) =
    fadeOut(tween(duration / 2, easing = LinearEasing))

fun tabEnterTransition(duration: Int = 400, delay: Int = duration - 300) =
    fadeIn(tween(duration, duration - delay))

fun NavHostController.navigateSingleTopTo(route: String) =
    this.navigate(route) {
        popUpTo(this@navigateSingleTopTo.graph.findStartDestination().id) {
            saveState = true
            inclusive = true
        }
        launchSingleTop = true
        restoreState = true
    }
