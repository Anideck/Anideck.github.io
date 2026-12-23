@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.home.navigation.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.DrawerValue
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.ModalNavigationDrawer
import androidx.tv.material3.NavigationDrawerItem
import androidx.tv.material3.NavigationDrawerItemDefaults
import androidx.tv.material3.NavigationDrawerScope
import androidx.tv.material3.Text
import androidx.tv.material3.rememberDrawerState
import coil.compose.AsyncImage
import com.techlads.composetv.data.model.User
import com.techlads.composetv.features.home.leftmenu.data.MenuData
import com.techlads.composetv.features.home.leftmenu.model.MenuItem


@Composable
fun  HomeDrawer(
    content: @Composable () -> Unit,
    selectedId: String = MenuData.menuItems.first().id,
    user: User? = null,
    onMenuSelected: ((menuItem: MenuItem) -> Unit)?
) {
    val closeDrawerWidth = 80.dp
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    ModalNavigationDrawer(
        drawerState = drawerState, drawerContent = { drawer ->
            Column(
                Modifier
                    .background(MaterialTheme.colorScheme.surface)
                    .fillMaxHeight()
                    .padding(12.dp)
                    .selectableGroup(),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(
                    8.dp, alignment = Alignment.CenterVertically
                ),
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                Header(
                    item = MenuData.profile,
                    user = user,
                    onMenuSelected = {
                        drawerState.setValue(DrawerValue.Closed)
                        onMenuSelected?.invoke(MenuData.profile)
                    }
                )
                MenuData.menuItems.forEachIndexed { index, item ->
                    NavigationRow(item = item,
                        isSelected = selectedId == item.id,
                        onMenuSelected = {
                            drawerState.setValue(DrawerValue.Closed)
                            onMenuSelected?.invoke(item)
                        })
                }
                Spacer(modifier = Modifier.weight(1f))
                NavigationRow(item = MenuData.settingsItem,
                    isSelected = selectedId == MenuData.settingsItem.id,
                    onMenuSelected = {
                        drawerState.setValue(DrawerValue.Closed)
                        onMenuSelected?.invoke(MenuData.settingsItem)
                    })
            }
        }, scrimBrush = Brush.horizontalGradient(
            listOf(
                MaterialTheme.colorScheme.surface, Color.Transparent
            )
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = closeDrawerWidth)
        ) {
            content()
        }
    }
}

@Composable
fun NavigationDrawerScope.NavigationRow(
    item: MenuItem,
    isSelected: Boolean,
    enabled: Boolean = true,
    onMenuSelected: ((menuItem: MenuItem) -> Unit)?
) {
    NavigationDrawerItem(selected = isSelected, enabled = enabled,
        modifier = Modifier,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                alpha = 0.5f
            ),
            selectedContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        onClick = {
            onMenuSelected?.invoke(item)
        }, leadingContent = {
            Icon(
                imageVector = item.icon ?: return@NavigationDrawerItem,
                contentDescription = item.text
            )
        }) {
        Text(item.text)
    }
}

@Composable
fun NavigationDrawerScope.Header(
    item: MenuItem,
    user: User? = null,
    onMenuSelected: ((menuItem: MenuItem) -> Unit)?
) {
    NavigationDrawerItem(selected = false, modifier = Modifier, onClick = {
        onMenuSelected?.invoke(item)
    }, leadingContent = {
        if (user != null) {
            AsyncImage(
                model = user.avatarUrl,
                contentDescription = user.name,
                modifier = Modifier.size(40.dp).clip(CircleShape)
            )
        } else {
            Icon(
                imageVector = item.icon ?: return@NavigationDrawerItem,
                contentDescription = item.text,
                modifier = Modifier.size(40.dp),
            )
        }
    }) {
        // Раньше тут был user?.name — единственный пункт меню с ДИНАМИЧЕСКОЙ длиной текста
        // (у остальных пунктов фиксированные короткие подписи типа "Главная"). На 43" ТВ юзер
        // поймал перекошенную/обрезанную букву — похоже на баг сворачивания этого alpha-
        // компонента (androidx.tv.material3 1.0.0-alpha10) при непредсказуемой ширине контента
        // (см. допрос 29 авг). Фиксированная короткая подпись, как у всех остальных пунктов —
        // самый безопасный и предсказуемый фикс, ник и так виден на самом экране Профиля.
        Text(item.text, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

@Preview
@Composable
fun HomeDrawerPrev() {
    HomeDrawer(content = {
        Text(text = "Hello World")
    }, onMenuSelected = null)
}
