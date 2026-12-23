package com.techlads.composetv.phone.v2

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.techlads.composetv.phone.navigation.PhoneScreens
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.ui.common.design.adClickable

@Composable
fun PhTopBar(
    sourceName: String,
    hasUnread: Boolean,
    onSearch: () -> Unit,
    onNotifications: () -> Unit,
    onProfile: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().background(AppPalette.surface).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().height(Ph.TopBarHeight).padding(start = Ph.Lg, end = Ph.Sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(24.dp).clip(RoundedCornerShape(Ph.RadiusSm)).background(AppPalette.greenPrimary),
                contentAlignment = Alignment.Center,
            ) { Text("A", color = Color.White, style = PhText.Button) }
            Text(
                sourceName, color = AppPalette.textPrimary, style = PhText.Button, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = Ph.Sm).weight(1f),
            )
            IconButton(onClick = onSearch) {
                Icon(Icons.Outlined.Search, "Поиск", tint = AppPalette.textSecondary)
            }
            IconButton(onClick = onNotifications) {
                Box {
                    Icon(Icons.Outlined.Notifications, "Уведомления", tint = AppPalette.textSecondary)
                    if (hasUnread) {
                        Box(Modifier.align(Alignment.TopEnd).size(8.dp).clip(CircleShape).background(AppPalette.greenPrimary))
                    }
                }
            }
            IconButton(onClick = onProfile) {
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(AppPalette.greenTint),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.Person, "Профиль", tint = AppPalette.greenPrimary, modifier = Modifier.size(20.dp)) }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(AppPalette.line))
    }
}

private val TABS = listOf(
    Triple(PhoneScreens.Home, "Главная", Icons.Outlined.Home),
    Triple(PhoneScreens.Catalog, "Каталог", Icons.Outlined.GridView),
    Triple(PhoneScreens.MyList, "Мои списки", Icons.Outlined.FavoriteBorder),
    Triple(PhoneScreens.History, "История", Icons.Outlined.History),
)

@Composable
fun PhBottomBar(currentRoute: String?, onNavigate: (PhoneScreens) -> Unit) {
    Column(Modifier.fillMaxWidth().background(AppPalette.surface).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(AppPalette.line))
        Row(Modifier.fillMaxWidth().height(Ph.BottomBarHeight)) {
            TABS.forEach { (screen, label, icon) ->
                val selected = currentRoute == screen.route
                val tint = if (selected) AppPalette.greenPrimary else AppPalette.textSecondary
                Column(
                    Modifier.weight(1f).fillMaxHeight().adClickable { onNavigate(screen) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier.size(56.dp, 28.dp).clip(CircleShape)
                            .background(if (selected) AppPalette.greenTint else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp)) }
                    Spacer(Modifier.height(Ph.Xs))
                    Text(
                        label, color = tint, maxLines = 1,
                        style = if (selected) PhText.Nav.copy(fontWeight = FontWeight.Bold) else PhText.Nav,
                    )
                }
            }
        }
    }
}

/**
 * Боковая панель планшета (вместо верхней и нижней панелей телефона): сверху разделы и поиск,
 * снизу настройки, тема, уведомления и профиль.
 */
@Composable
fun PhNavRail(
    currentRoute: String?,
    hasUnread: Boolean,
    dark: Boolean,
    onNavigate: (PhoneScreens) -> Unit,
    onOpen: (PhoneScreens) -> Unit,
    onToggleTheme: () -> Unit,
) {
    Row(Modifier.fillMaxHeight()) {
        Column(
            Modifier.width(PhRailWidth).fillMaxHeight().background(AppPalette.surface)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
                .padding(vertical = Ph.Md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Ph.Xs),
        ) {
            RailButton(Icons.Outlined.Search, "Поиск", currentRoute == PhoneScreens.Search.route) { onOpen(PhoneScreens.Search) }
            TABS.forEach { (screen, label, icon) ->
                RailButton(icon, label, currentRoute == screen.route) { onNavigate(screen) }
            }
            Spacer(Modifier.weight(1f))
            RailButton(Icons.Outlined.Settings, "Настройки", currentRoute == PhoneScreens.Settings.route) { onOpen(PhoneScreens.Settings) }
            RailButton(if (dark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode, if (dark) "Светлая тема" else "Тёмная тема", false, onClick = onToggleTheme)
            RailButton(Icons.Outlined.Notifications, "Уведомления", currentRoute == PhoneScreens.Notifications.route, badge = hasUnread) { onOpen(PhoneScreens.Notifications) }
            RailButton(Icons.Outlined.Person, "Профиль", currentRoute == PhoneScreens.Profile.route) { onOpen(PhoneScreens.Profile) }
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(AppPalette.line))
    }
}

@Composable
private fun RailButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    selected: Boolean,
    badge: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        Modifier.size(Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg))
            .background(if (selected) AppPalette.greenTint else Color.Transparent)
            .adClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = if (selected) AppPalette.greenPrimary else AppPalette.textSecondary, modifier = Modifier.size(22.dp))
        if (badge) {
            Box(Modifier.align(Alignment.TopEnd).padding(Ph.Sm).size(8.dp).clip(CircleShape).background(AppPalette.greenPrimary))
        }
    }
}
