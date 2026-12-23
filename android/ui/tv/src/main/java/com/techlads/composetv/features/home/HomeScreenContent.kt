package com.techlads.composetv.features.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.ui.platform.LocalContext
import com.techlads.composetv.features.home.navigation.NestedScreens
import com.techlads.composetv.features.home.navigation.rail.HomeRailController
import androidx.compose.ui.focus.FocusRequester
import com.techlads.composetv.widgets.ExitBackGuard
import com.techlads.composetv.widgets.LocalSectionNav
import com.techlads.composetv.widgets.SectionNav
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.accompanist.navigation.animation.rememberAnimatedNavController
import com.techlads.composetv.features.home.leftmenu.data.MenuData
import com.techlads.composetv.features.home.navigation.NestedHomeNavigation
import androidx.compose.foundation.background
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.IntOffset
import com.techlads.composetv.ui.common.design.AD
import com.techlads.composetv.ui.common.design.Tv
import androidx.compose.foundation.layout.fillMaxHeight
import com.techlads.composetv.features.home.navigation.rail.HomeRail
import com.techlads.composetv.theme.AppBg
import com.techlads.composetv.ui.common.ThemeState
import com.techlads.composetv.theme.ComposeTvTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun HomeScreenContent(
    onItemFocus: (parent: Int, child: Int) -> Unit,
    usedTopBar: StateFlow<Boolean>,
    toggleNavigationBar: () -> Unit,
    onSongClick: () -> Unit,
    onSeriesClick: (Int) -> Unit,
    onMomentClick: (momentId: Int, title: String) -> Unit,
    onLogout: () -> Unit,
    onLoginShikimori: () -> Unit = {},
    onLoginAnime365: () -> Unit = {},
    onPlayDownloaded: () -> Unit = {},
    openDownloadsOnStart: Boolean = false,
    viewModel: HomeViewModel = hiltViewModel(),
    badgeViewModel: NotificationsBadgeViewModel = hiltViewModel()
) {
    val navController = rememberAnimatedNavController()
    val user by viewModel.user.collectAsState()
    val notificationsCount by badgeViewModel.unreadCount.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val railController = remember { HomeRailController() }
    // Раздел по фокусу в рейке: открывается через TAB_SWITCH_DELAY_MS, если фокус за это время не ушёл дальше.
    var railSwitchJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val sectionNav = remember { SectionNav() }

    var selectedId by rememberSaveable {
        mutableStateOf(MenuData.menuItems.first().id)
    }

    LaunchedEffect(key1 = Unit) {
        navController.addOnDestinationChangedListener { _, destination, _ ->
            val route = destination.route ?: return@addOnDestinationChangedListener
            selectedId = route
        }
        // Пришли сюда кликом по студии на карточке тайтла (см. PendingCatalogRequest) —
        // сразу открываем вкладку "Каталог" вместо дефолтной "Главная".
        if (viewModel.hasPendingCatalogRequest()) {
            navController.navigate("catalog")
        } else if (openDownloadsOnStart) {
            // Офлайн-вход: ряды «Главной» без сети не загрузятся, держать заставку до страховочных 8 секунд незачем.
            navController.navigate(NestedScreens.Favorites.title) {
                popUpTo(NestedScreens.Home.title) { inclusive = false }
                launchSingleTop = true
            }
            StartupSplash.hide()
        }
    }

    val userInitial = user?.name?.firstOrNull()?.uppercaseChar()?.toString()
        ?: user?.shikimoriNick?.firstOrNull()?.uppercaseChar()?.toString()
        ?: "?"

    // Заставка при запуске (см. StartupSplash.kt): прячем, когда ряды Главной реально загрузились.
    val splashVisible by StartupSplash.visible.collectAsState()
    val homeReady by StartupSplash.homeReady.collectAsState()
    LaunchedEffect(homeReady) {
        if (!homeReady) return@LaunchedEffect
        // Буква в аватаре приходит с профилем. Если профиль не пришёл — ждём недолго и показываем как есть.
        withTimeoutOrNull(1_500) { snapshotFlow { user }.first { it != null } }
        StartupSplash.hide()
    }
    // Страховка: сеть тормозит или данные не пришли — через 8 секунд заставка уходит в любом случае.
    LaunchedEffect(Unit) {
        delay(8_000)
        StartupSplash.hide()
    }

    // Переход между разделами меню. Стек вложенной навигации держим в одну ступень над «Главной»:
    // Back ведёт по цепочке из ТЗ (содержимое → меню → «Главная» → выход), а не по истории пунктов меню.
    fun openSection(route: String) {
        // «Главная» — корень стека: просто возвращаемся к ней, без повторной навигации на тот же маршрут.
        if (route == NestedScreens.Home.title && navController.popBackStack(NestedScreens.Home.title, false)) return
        navController.navigate(route) {
            popUpTo(NestedScreens.Home.title) { inclusive = false }
            launchSingleTop = true
        }
    }

    CompositionLocalProvider(LocalSectionNav provides sectionNav) {
    Box(Modifier.fillMaxSize()) {
        // Боковое меню разворачивается, когда в нём фокус, и СДВИГАЕТ контент вправо. Раскладка контента при этом не меняется:
        // он всегда шириной «экран минус свёрнутая рейка» (колонки сетки не перестраиваются, скролл и фокус не прыгают),
        // а правый край просто уезжает за экран. Сдвиг читается в фазе раскладки, кадры анимации не пересоставляют экран.
        BoxWithConstraints(Modifier.fillMaxSize().background(AppBg)) {
            val collapsedW = Tv.Shell.RailWidth
            val expandedW = Tv.Shell.RailWidthExpanded
            val railWidth = animateDpAsState(
                targetValue = if (railController.expanded) expandedW else collapsedW,
                animationSpec = tween(AD.MOTION_TAB_MS, easing = LinearOutSlowInEasing),
                label = "railWidth",
            )
            Box(
                Modifier.width(maxWidth - collapsedW).fillMaxHeight()
                    // Сдвиг в фазе рисования (translationX), а не раскладки (offset): на каждом кадре анимации меню экран не перераскладывается.
                    .graphicsLayer { translationX = railWidth.value.toPx() }
            ) {
                NestedHomeNavigation(
                    usedTopBar, toggleNavigationBar, navController, onItemFocus, onSongClick, onSeriesClick, onMomentClick, onLogout,
                    onLoginShikimori, onLoginAnime365, onPlayDownloaded,
                )
            }
            HomeRail(
                selectedId = selectedId,
                userInitial = userInitial,
                notificationsCount = notificationsCount,
                // Повторное OK на пункте открытого раздела: не перезагружаем экран, а возвращаем наверх (на шапку).
                onNavigate = { route ->
                    if (route == selectedId) scope.launch { sectionNav.scrollTopAndFocus() } else openSection(route)
                },
                controller = railController,
                // Фокус на пункте рейки: раздел открывается через TAB_SWITCH_DELAY_MS, если фокус за это время не ушёл дальше.
                // Так ведут себя все пункты, включая «Уведомления» и «Профиль».
                onSectionFocus = { route ->
                    railSwitchJob?.cancel()
                    railSwitchJob = if (route != selectedId) {
                        scope.launch {
                            delay(AD.TAB_SWITCH_DELAY_MS.toLong())
                            if (railController.hasFocus) openSection(route)
                        }
                    } else null
                },
                // «Вправо» из рейки: раздел пункта открывается сразу (без ожидания), затем фокус уходит в его содержимое.
                onEnterContent = { route ->
                    railSwitchJob?.cancel()
                    if (route != null && route != selectedId) {
                        openSection(route)
                        scope.launch {
                            delay(AD.MOTION_TAB_MS.toLong())
                            sectionNav.focusEntry()
                        }
                        true
                    } else sectionNav.focusEntry()
                },
                widthState = railWidth,
                modifier = Modifier.align(Alignment.TopStart),
            )
        }

        // Цепочка «Назад» (если поверх экрана ничего нет: окна ADWindow, клавиатура и меню серии забирают Back раньше,
        // потому что их обработчики регистрируются позже). Регистрируется после вложенной навигации, поэтому
        // имеет приоритет над её собственным обработчиком.
        //  • фокус в содержимом раздела → в меню на пункт текущего раздела;
        //  • фокус в меню, раздел не «Главная» → «Главная», фокус остаётся в меню;
        //  • фокус в меню на «Главной» → подсказка, второй Back в течение 2 с выходит.
        BackHandler {
            when {
                // Раздел может забрать Back себе (поиск: первым закрывается клавиатура).
                !railController.hasFocus && sectionNav.handleBack() -> Unit
                !railController.hasFocus -> {
                    if (!railController.focus(selectedId)) railController.focus(NestedScreens.Home.title)
                }
                selectedId != NestedScreens.Home.title -> {
                    openSection(NestedScreens.Home.title)
                    railController.focus(NestedScreens.Home.title)
                }
                else -> ExitBackGuard.onBack(context)
            }
        }

        // Самым последним, чтобы лежала поверх верхнего меню и контента.
        StartupSplashOverlay(visible = splashVisible)
    }
    }
}

@Preview
@Composable
fun HomeScreenContentPrev() {
    ComposeTvTheme {
        HomeScreenContent(
            onItemFocus = { _, _ -> },
            usedTopBar = MutableStateFlow(false),
            toggleNavigationBar = {},
            onSongClick = {},
            onSeriesClick = {},
            onMomentClick = { _, _ -> },
            onLogout = {}
        )
    }
}