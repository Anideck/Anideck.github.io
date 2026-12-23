package com.techlads.composetv.phone.navigation

import com.techlads.composetv.features.favorites.OfflineEntryViewModel
import android.content.Context
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.google.accompanist.navigation.animation.AnimatedNavHost
import com.google.accompanist.navigation.animation.composable
import com.google.accompanist.navigation.animation.rememberAnimatedNavController
import com.techlads.composetv.data.PendingCatalogRequest
import com.techlads.composetv.features.home.NotificationsBadgeViewModel
import com.techlads.composetv.phone.theme.PhoneBg
import com.techlads.composetv.phone.ui.screens.*
import com.techlads.composetv.features.player.VideoPlayback
import com.techlads.composetv.phone.v2.*
import com.techlads.composetv.ui.common.ThemeState
import com.techlads.composetv.utils.AppPreferences
import com.techlads.composetv.utils.VideoMode
import com.techlads.composetv.utils.getLoginState
import com.techlads.composetv.utils.saveLoginState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.net.URLDecoder
import javax.inject.Inject

/** Тонкая обёртка вокруг синглтона PendingCatalogRequest — тот же мост "клик по студии → фильтр
 *  в Каталоге", что уже работает на TV (см. допрос про перенос дизайна). CatalogViewModel уже
 *  сам вызывает pendingCatalogRequest.consume() при открытии — здесь нужен только request(). */
@HiltViewModel
class PhoneCatalogRequestViewModel @Inject constructor(
    val pendingCatalogRequest: PendingCatalogRequest
) : ViewModel()

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun PhoneNavigation() {
    val context = LocalContext.current
    val isLoggedIn = remember { getLoginState(context) }
    val prefsVm: PhoneProfilePrefsViewModel = hiltViewModel()
    val badgeVm: NotificationsBadgeViewModel = hiltViewModel()
    val unreadCount by badgeVm.unreadCount.collectAsState()
    val baseStart = remember {
        val prefs = AppPreferences(context)
        // Все, кто уже вошёл в Anime365 (ставил приложение до появления режимов), получают ANIME365 молча.
        prefs.ensureVideoModeForExistingUser(isLoggedIn)
        when (prefs.videoModeOrNull) {
            // Чистая установка: Shikimori (нужен обоим режимам) → экран выбора источника.
            null -> if (!prefs.isShikimoriGatePassed) PhoneScreens.ShikimoriAuth.route else PhoneScreens.VideoModeChoice.route
            // Бесплатные источники: вход в Anime365 не требуется.
            VideoMode.FREE -> if (!prefs.isShikimoriGatePassed) PhoneScreens.ShikimoriAuth.route else prefsVm.prefs.defaultStartTab
            // Как было всегда: Anime365 → Shikimori → главная.
            VideoMode.ANIME365 -> when {
                !isLoggedIn -> PhoneScreens.Login.route
                !prefs.isShikimoriGatePassed -> PhoneScreens.ShikimoriAuth.route
                else -> prefsVm.prefs.defaultStartTab
            }
        }
    }

    // Без сети и со скачанным — сразу «Мои списки» → «Скачано» (вкладка включается сама). Один код и для телефона, и для планшета.
    // Решается до первого кадра навигации; экраны входа/выбора источника не трогаем.
    val entryVm: OfflineEntryViewModel = hiltViewModel()
    val setUp = baseStart != PhoneScreens.Login.route && baseStart != PhoneScreens.ShikimoriAuth.route &&
        baseStart != PhoneScreens.VideoModeChoice.route
    var offlineEntry by remember { mutableStateOf<Boolean?>(if (!setUp || entryVm.isOnlineNow()) false else null) }
    LaunchedEffect(Unit) { if (offlineEntry == null) offlineEntry = entryVm.shouldOpenDownloads() }
    if (offlineEntry == null) {
        Box(Modifier.fillMaxSize().background(PhoneBg))
        return
    }
    val startDestination = if (offlineEntry == true) PhoneScreens.MyList.route else baseStart

    val navController = rememberAnimatedNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    // Один интерфейс для всех: телефон (меньшая сторона < 600dp, в любой ориентации) — верхняя и нижняя панели,
    // планшет — боковая панель слева.
    val isPhone = rememberIsPhone()

    val hideNav = currentRoute == PhoneScreens.Login.route ||
                  currentRoute == PhoneScreens.ShikimoriAuth.route ||
                  currentRoute == PhoneScreens.VideoModeChoice.route ||
                  (isPhone && currentRoute == PhoneScreens.Settings.route) ||
                  currentRoute?.startsWith("phone_episodes") == true ||
                  currentRoute?.startsWith("phone_player") == true ||
                  currentRoute?.startsWith("phone_moment_player") == true

    // Нижняя панель. Раньше якорем popUpTo всегда была «Главная», хотя при другой стартовой вкладке
    // («Начальный экран» в настройках) её нет в стеке, а переход на неё шёл через save/restoreState.
    // Теперь «Главная» — просто возврат к корню (или новый корень, если её нет в стеке), остальные
    // вкладки привязаны к стартовому экрану графа, а сбой навигации логируется и не роняет приложение.
    val onNavigate: (PhoneScreens) -> Unit = { screen ->
        if (screen.route != navController.currentDestination?.route) {
            try {
                if (screen == PhoneScreens.Home) {
                    val returned = navController.popBackStack(PhoneScreens.Home.route, false)
                    if (!returned) {
                        navController.navigate(PhoneScreens.Home.route) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                } else {
                    navController.navigate(screen.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState    = true
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("PhoneNavigation", "Не удалось перейти на ${screen.route}", e)
                runCatching {
                    navController.navigate(screen.route) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    // Корневые разделы (нижняя панель): «Назад» из раздела ведёт на «Главную», на «Главной» первое «Назад»
    // показывает подсказку, второе в течение 2 секунд выходит. Глубокие экраны обрабатывают «Назад» сами:
    // их BackHandler регистрируются позже и имеют приоритет.
    val isRootTab = currentRoute == PhoneScreens.Home.route || currentRoute == PhoneScreens.Catalog.route ||
                    currentRoute == PhoneScreens.MyList.route || currentRoute == PhoneScreens.History.route
    var lastBackAt by remember { mutableStateOf(0L) }
    BackHandler(enabled = isRootTab) {
        if (currentRoute != PhoneScreens.Home.route) {
            onNavigate(PhoneScreens.Home)
        } else {
            val now = android.os.SystemClock.elapsedRealtime()
            if (now - lastBackAt < 2000L) {
                (context as? android.app.Activity)?.finish()
            } else {
                lastBackAt = now
                android.widget.Toast.makeText(context, "Нажмите «Назад» ещё раз для выхода", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    val sourceName = if (AppPreferences(context).videoModeOrNull == VideoMode.FREE) "Бесплатные источники" else "Anime365"
    val openScreen: (PhoneScreens) -> Unit = { screen ->
        navController.navigate(screen.route) { launchSingleTop = true }
    }

    if (isPhone) {
        Scaffold(
            containerColor = PhoneBg,
            topBar = {
                if (!hideNav && isRootTab) {
                    PhTopBar(
                        sourceName      = sourceName,
                        hasUnread       = unreadCount > 0,
                        onSearch        = { openScreen(PhoneScreens.Search) },
                        onNotifications = { openScreen(PhoneScreens.Notifications) },
                        onProfile       = { openScreen(PhoneScreens.Profile) },
                    )
                }
            },
            bottomBar = { if (!hideNav) PhBottomBar(currentRoute, onNavigate) }
        ) { innerPadding ->
            PhoneNavHost(
                navController    = navController,
                startDestination = startDestination,
                context          = context,
                modifier         = Modifier.padding(innerPadding)
            )
        }
    } else {
        // Планшет: боковая панель слева, остальное — экран. Видео-плеер занимает весь экран без отступов.
        val fullBleed = currentRoute?.startsWith("phone_player") == true || currentRoute?.startsWith("phone_moment_player") == true
        val isTitle = currentRoute?.startsWith("phone_series_detail") == true
        val contentSides = when {
            fullBleed -> null
            // Страница тайтла: тёмная шапка уходит под статус-бар, верхний отступ ей даёт сам экран.
            isTitle -> if (hideNav) WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom else WindowInsetsSides.End + WindowInsetsSides.Bottom
            hideNav -> WindowInsetsSides.Horizontal + WindowInsetsSides.Vertical
            else -> WindowInsetsSides.End + WindowInsetsSides.Vertical
        }
        Row(Modifier.fillMaxSize().background(PhoneBg)) {
            if (!hideNav) {
                PhNavRail(
                    currentRoute  = currentRoute,
                    hasUnread     = unreadCount > 0,
                    dark          = ThemeState.dark,
                    onNavigate    = onNavigate,
                    onOpen        = openScreen,
                    onToggleTheme = {
                        val next = !ThemeState.dark
                        AppPreferences(context).darkTheme = next
                        ThemeState.dark = next
                    },
                )
            }
            Box(
                Modifier.weight(1f).fillMaxHeight().let { m ->
                    if (contentSides == null) m else m.windowInsetsPadding(WindowInsets.safeDrawing.only(contentSides))
                }
            ) {
                PhoneNavHost(
                    navController    = navController,
                    startDestination = startDestination,
                    context          = context,
                    modifier         = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/** Куда ведёт «Назад» со страницы тайтла: подпись по экрану, с которого пришли. */
private fun phoneBackLabel(route: String?): String? = when {
    route == null -> null
    route == PhoneScreens.Home.route -> "Главная"
    route == PhoneScreens.Catalog.route -> "Каталог"
    route == PhoneScreens.MyList.route -> "Мои списки"
    route == PhoneScreens.History.route -> "История"
    route == PhoneScreens.Search.route -> "Поиск"
    route == PhoneScreens.Notifications.route -> "Уведомления"
    route.startsWith("phone_series_detail") -> "Тайтл"
    else -> null
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun PhoneNavHost(
    navController: NavHostController,
    startDestination: String,
    context: android.content.Context,
    modifier: Modifier = Modifier
) {
    val catalogRequestVm: PhoneCatalogRequestViewModel = hiltViewModel()

    AnimatedNavHost(
        navController    = navController,
        startDestination = startDestination,
        modifier         = modifier,
        enterTransition  = { fadeIn(animationSpec = tween(220)) },
        exitTransition   = { fadeOut(animationSpec = tween(220)) },
        popEnterTransition  = { fadeIn(animationSpec = tween(220)) },
        popExitTransition   = { fadeOut(animationSpec = tween(220)) }
    ) {
        composable(PhoneScreens.Login.route) {
            val done: () -> Unit = {
                val next = if (AppPreferences(context).isShikimoriGatePassed) PhoneScreens.Home.route else PhoneScreens.ShikimoriAuth.route
                navController.navigate(next) {
                    popUpTo(PhoneScreens.Login.route) { inclusive = true }
                }
            }
            PhLoginScreen(onDone = done)
        }

        composable(PhoneScreens.ShikimoriAuth.route) {
            val done: () -> Unit = {
                // Чистая установка (режим не выбран) — сначала выбор источника, иначе сразу на главную.
                val next = if (AppPreferences(context).videoModeOrNull == null) PhoneScreens.VideoModeChoice.route else PhoneScreens.Home.route
                navController.navigate(next) {
                    popUpTo(PhoneScreens.ShikimoriAuth.route) { inclusive = true }
                }
            }
            PhShikimoriScreen(onDone = done)
        }

        composable(PhoneScreens.VideoModeChoice.route) {
            VideoModeChoiceScreen(
                onAnime365 = {
                    AppPreferences(context).videoMode = VideoMode.ANIME365
                    val next = if (getLoginState(context)) PhoneScreens.Home.route else PhoneScreens.Login.route
                    navController.navigate(next) { popUpTo(PhoneScreens.VideoModeChoice.route) { inclusive = true } }
                },
                onFree = {
                    AppPreferences(context).videoMode = VideoMode.FREE
                    navController.navigate(PhoneScreens.Home.route) { popUpTo(PhoneScreens.VideoModeChoice.route) { inclusive = true } }
                }
            )
        }

        composable(PhoneScreens.Home.route) {
            PhHomeScreen(
                onSeriesClick = { id -> navController.navigate(PhoneScreens.SeriesDetail.navigate(id)) }
            )
        }

        composable(PhoneScreens.Notifications.route) {
            NotificationsScreen(
                onBack        = { navController.popBackStack() },
                onSeriesClick = { id -> navController.navigate(PhoneScreens.SeriesDetail.navigate(id)) }
            )
        }

        composable(PhoneScreens.Catalog.route) {
            val open: (Int) -> Unit = { id -> navController.navigate(PhoneScreens.SeriesDetail.navigate(id)) }
            PhCatalogScreen(onSeriesClick = open)
        }

        composable(PhoneScreens.MyList.route) {
            val open: (Int) -> Unit = { id -> navController.navigate(PhoneScreens.SeriesDetail.navigate(id)) }
            PhMyListScreen(
                onSeriesClick = open,
                onPlayDownloaded = { navController.navigate(PhoneScreens.Player.navigate("")) },
            )
        }

        composable(PhoneScreens.History.route) {
            val open: (Int) -> Unit = { id -> navController.navigate(PhoneScreens.SeriesDetail.navigate(id)) }
            HistoryScreenV2(onSeriesClick = open)
        }

        composable(PhoneScreens.Search.route) {
            val open: (Int) -> Unit = { id -> navController.navigate(PhoneScreens.SeriesDetail.navigate(id)) }
            PhSearchScreen(onSeriesClick = open, onClose = { navController.popBackStack() })
        }

        composable(PhoneScreens.Profile.route) {
            val logout: () -> Unit = {
                saveLoginState(context, false)
                // FREE: аккаунта Anime365 нет — «выход» ведёт на вход в Shikimori, а не в Anime365.
                val target = if (AppPreferences(context).videoMode == VideoMode.FREE) PhoneScreens.ShikimoriAuth.route else PhoneScreens.Login.route
                navController.navigate(target) { popUpTo(0) { inclusive = true } }
            }
            PhProfileScreen(
                onBack = { navController.popBackStack() },
                onLoginShikimori = { navController.navigate(PhoneScreens.ShikimoriAuth.route) { launchSingleTop = true } },
                onLoginAnime365 = { navController.navigate(PhoneScreens.Login.route) { launchSingleTop = true } },
                onShikimoriLoggedOut = { navController.navigate(PhoneScreens.ShikimoriAuth.route) { popUpTo(0) { inclusive = true } } },
                onLogout = logout,
            )
        }

        composable(PhoneScreens.Settings.route) {
            val back: () -> Unit = { navController.popBackStack() }
            val logout: () -> Unit = {
                saveLoginState(context, false)
                // FREE: аккаунта Anime365 нет — «выход» ведёт на вход в Shikimori, а не в Anime365.
                val target = if (AppPreferences(context).videoMode == VideoMode.FREE) PhoneScreens.ShikimoriAuth.route else PhoneScreens.Login.route
                navController.navigate(target) {
                    popUpTo(0) { inclusive = true }
                }
            }
            PhSettingsScreen(onBack = back, onLogout = logout)
        }

        composable(
            route     = PhoneScreens.SeriesDetail.fullRoute,
            arguments = listOf(navArgument(PhoneScreens.SeriesDetail.ARG) { type = NavType.IntType })
        ) { back ->
            val seriesId = back.arguments?.getInt(PhoneScreens.SeriesDetail.ARG) ?: return@composable
            PhTitleScreen(
                seriesId     = seriesId,
                backLabel    = phoneBackLabel(navController.previousBackStackEntry?.destination?.route),
                onBack       = { navController.popBackStack() },
                onVideoReady = { url -> navController.navigate(PhoneScreens.Player.navigate(url)) },
                onRelatedClick = { id -> navController.navigate(PhoneScreens.SeriesDetail.navigate(id)) }
            )
        }

        composable(
            route     = PhoneScreens.MomentPlayer.fullRoute,
            arguments = listOf(
                navArgument(PhoneScreens.MomentPlayer.ARG_ID)    { type = NavType.IntType },
                navArgument(PhoneScreens.MomentPlayer.ARG_TITLE) { type = NavType.StringType; defaultValue = "" }
            )
        ) { back ->
            val momentId    = back.arguments?.getInt(PhoneScreens.MomentPlayer.ARG_ID) ?: return@composable
            val momentTitle = URLDecoder.decode(back.arguments?.getString(PhoneScreens.MomentPlayer.ARG_TITLE) ?: "", "UTF-8")
            PhoneMomentPlayerScreen(
                momentId     = momentId,
                momentTitle  = momentTitle,
                onBack       = { navController.popBackStack() },
                onVideoReady = { url ->
                    navController.navigate(PhoneScreens.Player.navigate(url)) {
                        popUpTo(PhoneScreens.MomentPlayer.fullRoute) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route     = PhoneScreens.Episodes.fullRoute,
            arguments = listOf(
                navArgument(PhoneScreens.Episodes.ARG_SERIES_ID)        { type = NavType.IntType },
                navArgument(PhoneScreens.Episodes.ARG_SERIES_TITLE)     { type = NavType.StringType; defaultValue = "" },
                navArgument(PhoneScreens.Episodes.ARG_TOTAL_EPISODES)   { type = NavType.IntType;    defaultValue = -1 },
                navArgument(PhoneScreens.Episodes.ARG_EPISODES_WATCHED) { type = NavType.IntType;    defaultValue = 0  },
            )
        ) { back ->
            val seriesId      = back.arguments?.getInt(PhoneScreens.Episodes.ARG_SERIES_ID) ?: return@composable
            val seriesTitle   = back.arguments?.getString(PhoneScreens.Episodes.ARG_SERIES_TITLE) ?: ""
            val totalEpisodes = back.arguments?.getInt(PhoneScreens.Episodes.ARG_TOTAL_EPISODES) ?: -1
            val watched       = back.arguments?.getInt(PhoneScreens.Episodes.ARG_EPISODES_WATCHED) ?: 0

            PhoneEpisodesScreen(
                seriesId        = seriesId,
                seriesTitle     = seriesTitle,
                totalEpisodes   = totalEpisodes,
                episodesWatched = watched,
                onBack          = { navController.popBackStack() },
                onVideoReady    = { url ->
                    navController.navigate(PhoneScreens.Player.navigate(url))
                }
            )
        }

        composable(
            route     = PhoneScreens.Player.fullRoute,
            arguments = listOf(
                navArgument(PhoneScreens.Player.ARG_URL) { type = NavType.StringType; defaultValue = "" }
            )
        ) { back ->
            val encoded = back.arguments?.getString(PhoneScreens.Player.ARG_URL) ?: ""
            val url = URLDecoder.decode(encoded, "UTF-8")
            PhPlayerScreen(
                mediaUrl = url,
                onBack   = { navController.popBackStack() }
            )
        }
    }
}
