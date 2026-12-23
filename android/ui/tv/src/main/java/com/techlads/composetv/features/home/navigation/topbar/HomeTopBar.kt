@file:OptIn(ExperimentalTvMaterial3Api::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.techlads.composetv.features.home.navigation.topbar

import com.techlads.composetv.ui.common.design.collectIsRemoteFocusedAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.*
import com.techlads.composetv.features.home.leftmenu.data.MenuData
import com.techlads.composetv.features.home.leftmenu.model.MenuItem
import com.techlads.composetv.theme.*

@Composable
fun HomeTopBar(
    content: @Composable () -> Unit,
    selectedId: String = MenuData.menuItems.first().id,
    userInitial: String = "?",
    notificationsCount: Int = 0,
    onNotificationsClick: (() -> Unit)? = null,
    onMenuSelected: ((menuItem: MenuItem) -> Unit)?
) {
    val mainItems = remember { MenuData.menuItems }
    val selectedTabIndex = mainItems.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
    val selectedTabFocusRequester = remember { FocusRequester() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBg)
    ) {
        // ── Навбар ───────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(AppDim.NavHeight)
                .background(AppBg.copy(alpha = 0.81f))
                // Раньше тут был AppDim.ScreenPad (48dp) с обеих сторон — на 43" 4К-панели
                // (выше плотность px/dp, чем у 55" при том же разрешении, см. допрос 30 авг)
                // этой шапке банально не хватало dp по ширине, и последние элементы (поиск,
                // аватар) обрезались/съезжали. Тут отступ уже, остальные экраны не трогаем.
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Логотип
            Text(
                text = "ANI",
                color = GreenPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.5).sp,
            )
            Text(
                text = "DECK",
                color = AppTextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.5).sp,
                modifier = Modifier.padding(end = 18.dp)
            )

            // 4 основных вкладки
            TabRow(
                selectedTabIndex = selectedTabIndex,
                modifier = Modifier.wrapContentWidth(),
                indicator = { _, _ -> },
                containerColor = Color.Transparent,
                separator = { Spacer(modifier = Modifier.width(4.dp)) }
            ) {
                mainItems.forEach { menuItem ->
                    NavigationTabItem(
                        item = menuItem,
                        isSelected = selectedId == menuItem.id,
                        focusRequester = if (selectedId == menuItem.id) selectedTabFocusRequester else null,
                        onMenuSelected = { onMenuSelected?.invoke(it) }
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Уведомления о новых переводах — только если есть колбэк (Home их подключает,
            // остальные экраны просто не передают onNotificationsClick).
            if (onNotificationsClick != null) {
                NotificationsBellButton(count = notificationsCount, onClick = onNotificationsClick)
                Spacer(modifier = Modifier.width(10.dp))
            }

            // Поиск
            NavCircleButton(
                item = MenuData.searchItem,
                isSelected = selectedId == MenuData.searchItem.id,
                focusRequester = if (selectedId == MenuData.searchItem.id) selectedTabFocusRequester else null,
                onMenuSelected = onMenuSelected
            )

            Spacer(modifier = Modifier.width(10.dp))

            // Аватар
            AvatarButton(
                item = MenuData.profile,
                initial = userInitial,
                isSelected = selectedId == MenuData.profile.id,
                focusRequester = if (selectedId == MenuData.profile.id) selectedTabFocusRequester else null,
                onMenuSelected = onMenuSelected
            )
        }

        // Разделитель
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(AppLine)
        )

        // Контент
        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusGroup()
                .focusProperties { up = selectedTabFocusRequester }
        ) {
            content()
        }
    }
}

@Composable
fun TabRowScope.NavigationTabItem(
    item: MenuItem,
    isSelected: Boolean,
    focusRequester: FocusRequester? = null,
    onMenuSelected: ((menuItem: MenuItem) -> Unit)?
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsRemoteFocusedAsState()

    val bgColor = when {
        isFocused || isSelected -> GreenPrimary
        else                    -> Color.Transparent
    }
    val contentColor = when {
        isFocused || isSelected -> Color.White
        else                    -> AppTextSecondary
    }

    Tab(
        selected = isSelected,
        onClick = { onMenuSelected?.invoke(item) },
        onFocus = {},
        interactionSource = interactionSource,
        colors = TabDefaults.pillIndicatorTabColors(
            selectedContentColor = Color.White,
            focusedContentColor = Color.White,
            contentColor = AppTextSecondary,
        ),
        modifier = Modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .padding(vertical = 8.dp)
            .background(bgColor, CircleShape)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            item.icon?.let { icon ->
                Icon(
                    modifier = Modifier.size(19.dp),
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor
                )
            }
            Text(
                text = item.text,
                color = contentColor,
                fontSize = 16.sp,
                fontWeight = if (isSelected || isFocused) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

/** Раньше тут был рисованный от руки силуэт колокольчика — на практике читался как что-то
 *  среднее между лисьей мордой и непонятной кляксой. Стандартная материаловская иконка
 *  узнаваема с первого взгляда и не требует объяснений. */
@Composable
private fun NotificationsBellButton(count: Int, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsRemoteFocusedAsState()

    Box {
        Surface(
            onClick = onClick,
            shape = ClickableSurfaceDefaults.shape(shape = CircleShape, focusedShape = CircleShape, pressedShape = CircleShape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = AppSurface.copy(alpha = 0.7f),
                focusedContainerColor = GreenPrimary,
                pressedContainerColor = GreenLight,
            ),
            interactionSource = interactionSource,
            modifier = Modifier.size(50.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = "Уведомления",
                    tint = if (isFocused) Color.White else AppTextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        if (count > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .background(Color(0xFFE53935), CircleShape)
                    .size(if (count > 9) 20.dp else 17.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (count > 9) "9+" else count.toString(),
                    color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun NavCircleButton(
    item: MenuItem,
    isSelected: Boolean,
    focusRequester: FocusRequester? = null,
    onMenuSelected: ((menuItem: MenuItem) -> Unit)?
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsRemoteFocusedAsState()
    val iconColor = if (isFocused || isSelected) Color.White else AppTextSecondary

    Surface(
        onClick = { onMenuSelected?.invoke(item) },
        shape = ClickableSurfaceDefaults.shape(
            shape = CircleShape,
            focusedShape = CircleShape,
            pressedShape = CircleShape,
        ),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = AppSurface.copy(alpha = 0.7f),
            focusedContainerColor = GreenPrimary,
            pressedContainerColor = GreenLight,
        ),
        interactionSource = interactionSource,
        modifier = Modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .size(50.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            item.icon?.let { icon ->
                Icon(
                    modifier = Modifier.size(22.dp),
                    imageVector = icon,
                    contentDescription = item.text,
                    tint = iconColor
                )
            }
        }
    }
}

@Composable
private fun AvatarButton(
    item: MenuItem,
    initial: String,
    isSelected: Boolean,
    focusRequester: FocusRequester? = null,
    onMenuSelected: ((menuItem: MenuItem) -> Unit)?
) {
    Surface(
        onClick = { onMenuSelected?.invoke(item) },
        shape = ClickableSurfaceDefaults.shape(
            shape = CircleShape,
            focusedShape = CircleShape,
            pressedShape = CircleShape,
        ),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = GreenPrimary,
            focusedContainerColor = GreenBright,
            pressedContainerColor = GreenLight,
        ),
        modifier = Modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .size(50.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = initial,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Preview
@Composable
fun HomeTopBarPrev() {
    HomeTopBar(content = {
        Text(text = "Hello World")
    }, onMenuSelected = null)
}
