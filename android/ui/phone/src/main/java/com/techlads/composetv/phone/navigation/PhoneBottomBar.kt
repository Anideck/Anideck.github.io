package com.techlads.composetv.phone.navigation

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import com.techlads.composetv.phone.theme.*
import androidx.compose.material.icons.rounded.History

private data class NavItem(
    val screen: PhoneScreens,
    val label: String,
    val icon: ImageVector
)

/** Иконка пункта навигации + красный бейдж с числом непрочитанных — используется во всех трёх
 *  вариантах навигации (нижний бар/рейл/сайдбар), т.к. счётчик один на всё приложение
 *  (см. NotificationsBadgeCenter) и должен выглядеть одинаково независимо от breakpoint'а. */
@Composable
private fun NavIconWithBadge(icon: ImageVector, label: String, tint: Color, count: Int, iconSize: Dp) {
    Box {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(iconSize))
        if (count > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 7.dp, y = (-4).dp)
                    .size(if (count > 9) 19.dp else 16.dp)
                    .background(PhoneRed, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text       = if (count > 9) "9+" else count.toString(),
                    color      = Color.White,
                    fontSize   = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// Нижняя панель телефона: четыре раздела, как в макете. Уведомления и профиль живут в шапке (PhoneTopBar).
private val NAV_ITEMS = listOf(
    NavItem(PhoneScreens.Home,              "Главная",       Icons.Rounded.Home),
    NavItem(PhoneScreens.Catalog,           "Каталог",       Icons.Rounded.GridView),
    NavItem(PhoneScreens.MyList,            "Мои списки",    Icons.Rounded.Bookmark),
    NavItem(PhoneScreens.History,           "История",       Icons.Rounded.History),
)

// Боковая рейка и боковая панель планшета: те же четыре раздела плюс уведомления и профиль (шапки там нет).
private val RAIL_ITEMS = NAV_ITEMS + listOf(
    NavItem(PhoneScreens.Notifications,     "Уведомления",   Icons.Rounded.Notifications),
    NavItem(PhoneScreens.Profile,           "Профиль",       Icons.Rounded.AccountCircle),
)

// Раньше был NavigationBar/NavigationBarItem из Material3 — даже с отключённым
// LocalMinimumInteractiveComponentEnforcement он держит свой внутренний паддинг вокруг
// индикатора-пилюли, из-за которого места на "Уведомления" целиком не хватало ни при каком
// разумном размере шрифта. Здесь — голый Row из 5 колонок без единого лишнего dp паддинга,
// чтобы длинное слово гарантированно помещалось в одну строку с запасом.
@Composable
fun PhoneBottomBar(
    currentDestination: NavDestination?,
    onNavigate: (PhoneScreens) -> Unit,
    unreadCount: Int = 0
) {
    Column(Modifier.fillMaxWidth().background(PhoneSurface)) {
        // Тонкая линия-разделитель сверху (в тёмной теме отделяет панель от контента без тени)
        Box(Modifier.fillMaxWidth().height(1.dp).background(PhoneSurface3))
        BoxWithConstraints(Modifier.fillMaxWidth().height(64.dp)) {
            // На узких экранах (≤ 350dp) пять колонок по ~64dp: «Уведомления» помещается только в 10sp, иначе обрезается.
            val labelSize = if (maxWidth < 350.dp) 10.sp else 11.sp
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                NAV_ITEMS.forEach { item ->
                    val isSelected = currentDestination?.hierarchy?.any { it.route == item.screen.route } == true
                    val color = if (isSelected) PhoneGreen else PhoneTextHint

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onNavigate(item.screen) }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Мягкая зелёная «пилюля» под иконкой выбранного пункта
                        Box(
                            modifier = Modifier
                                .width(52.dp)
                                .height(28.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) PhoneGreenBg else androidx.compose.ui.graphics.Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            NavIconWithBadge(
                                icon     = item.icon,
                                label    = item.label,
                                tint     = color,
                                count    = if (item.screen == PhoneScreens.Notifications) unreadCount else 0,
                                iconSize = 22.dp
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            item.label,
                            color      = color,
                            fontSize   = labelSize,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines   = 1,
                            softWrap   = false,
                            overflow   = TextOverflow.Clip
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneNavRail(
    currentDestination: NavDestination?,
    onNavigate: (PhoneScreens) -> Unit,
    modifier: Modifier = Modifier,
    unreadCount: Int = 0
) {
    NavigationRail(
        modifier       = modifier.width(72.dp),
        containerColor = PhoneSurface,
        contentColor   = PhoneTextHint
    ) {
        Spacer(Modifier.height(16.dp))
        RAIL_ITEMS.forEach { item ->
            val isSelected = currentDestination?.hierarchy?.any { it.route == item.screen.route } == true

            NavigationRailItem(
                selected = isSelected,
                onClick  = { onNavigate(item.screen) },
                icon     = {
                    NavIconWithBadge(
                        icon     = item.icon,
                        label    = item.label,
                        tint     = if (isSelected) PhoneGreen else PhoneTextHint,
                        count    = if (item.screen == PhoneScreens.Notifications) unreadCount else 0,
                        iconSize = 22.dp
                    )
                },
                label    = null,
                colors   = NavigationRailItemDefaults.colors(
                    selectedIconColor   = PhoneGreen,
                    unselectedIconColor = PhoneTextHint,
                    indicatorColor      = PhoneGreenBg
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneNavSidebar(
    currentDestination: NavDestination?,
    onNavigate: (PhoneScreens) -> Unit,
    modifier: Modifier = Modifier,
    unreadCount: Int = 0
) {
    Column(
        modifier = modifier
            .width(220.dp)
            .fillMaxHeight()
            .background(PhoneSurface)
    ) {
        Spacer(Modifier.height(24.dp))
        // Brand logo row
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(PhoneGreen),
                contentAlignment = Alignment.Center
            ) {
                Text("A", color = androidx.compose.ui.graphics.Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                "Anideck",
                fontSize   = 16.sp,
                fontWeight = FontWeight.Bold,
                color      = PhoneTextPrimary
            )
        }
        Spacer(Modifier.height(16.dp))
        RAIL_ITEMS.forEach { item ->
            val isSelected = currentDestination?.hierarchy?.any { it.route == item.screen.route } == true

            NavigationDrawerItem(
                selected = isSelected,
                onClick  = { onNavigate(item.screen) },
                icon     = {
                    NavIconWithBadge(
                        icon     = item.icon,
                        label    = item.label,
                        tint     = if (isSelected) PhoneGreen else PhoneTextHint,
                        count    = if (item.screen == PhoneScreens.Notifications) unreadCount else 0,
                        iconSize = 22.dp
                    )
                },
                label    = {
                    Text(
                        item.label,
                        fontSize   = 14.sp,
                        maxLines   = 1,
                        overflow   = TextOverflow.Ellipsis,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                modifier = Modifier.padding(horizontal = 8.dp),
                colors   = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor   = PhoneGreenBg,
                    unselectedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                    selectedIconColor        = PhoneGreen,
                    unselectedIconColor      = PhoneTextHint,
                    selectedTextColor        = PhoneGreen,
                    unselectedTextColor      = PhoneTextSecondary
                )
            )
        }
    }
}
