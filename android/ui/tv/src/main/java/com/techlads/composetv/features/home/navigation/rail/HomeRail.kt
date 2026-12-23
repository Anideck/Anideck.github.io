@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.techlads.composetv.features.home.navigation.rail

import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.techlads.composetv.features.home.navigation.NestedScreens
import com.techlads.composetv.theme.AppSurface
import com.techlads.composetv.theme.AppSurfaceVar
import com.techlads.composetv.theme.AppLine
import com.techlads.composetv.theme.AppTextHint
import com.techlads.composetv.theme.AppTextPrimary
import com.techlads.composetv.theme.GreenBright
import com.techlads.composetv.theme.GreenPrimary
import com.techlads.composetv.ui.common.ThemeState
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import com.techlads.composetv.ui.common.design.adFocusFill
import com.techlads.composetv.ui.common.design.LocalMissingFeatureHandler
import com.techlads.composetv.ui.common.design.MissingFeature

/**
 * Фокус в рейке: запросить пункт раздела по id (Back из содержимого возвращает на пункт текущего раздела)
 * и узнать, лежит ли фокус где-то в рейке.
 */
@androidx.compose.runtime.Stable
class HomeRailController {
    private val requesters = HashMap<String, FocusRequester>()

    /** Обновляется рейкой на каждую смену фокуса. Читается в обработчике Back, поэтому не state. */
    var hasFocus: Boolean = false
        internal set

    /** Фокус где-то в рейке: меню развёрнуто (иконки + подписи) и сдвигает контент. Это state, на него подписаны экран и кнопки. */
    private var expandRequested by mutableStateOf(false)
    var expanded: Boolean
        get() = expandRequested
        internal set(value) { expandRequested = value }

    internal fun requester(id: String): FocusRequester = requesters.getOrPut(id) { FocusRequester() }

    /** false — пункта нет в композиции. */
    fun focus(id: String): Boolean = try {
        requester(id).requestFocus()
        true
    } catch (_: Exception) {
        false
    }
}

/** Иконка пункта рейки: 24 dp — минимум читаемой иконки на ТВ. */
private val RAIL_ICON = Tv.Space.Xl

/** Пункты рейки: у каждого свой раздел навигации (включая «Уведомления» и «Профиль» — это не окна, а такие же разделы). */
private val SECTION_IDS = setOf(
    NestedScreens.Search.title, NestedScreens.Home.title, "catalog",
    NestedScreens.Favorites.title, NestedScreens.History.title, NestedScreens.Settings.title,
    NestedScreens.Notifications.title, NestedScreens.Profile.title,
)

/**
 * «Вправо» из пункта рейки: в содержимое раздела этого пункта (если раздел ещё не открыт, он открывается сразу,
 * без OK). Не обработано — фокус идёт как обычно.
 */
private fun Modifier.railRight(route: String?, onEnterContent: (route: String?) -> Boolean): Modifier = this.onPreviewKeyEvent { e ->
    e.type == KeyEventType.KeyDown && e.key == Key.DirectionRight && onEnterContent(route)
}

/**
 * Левая навигационная рейка: ширина Tv.Shell.RailWidth, кнопки Tv.Shell.RailButton (радиус 6), иконка 24, зазор 4.
 * Сверху: Поиск, Главная, Каталог, Мой список, История. Снизу: Настройки, Уведомления (точка/счётчик), Профиль (аватар 32).
 * Все пункты — обычные разделы: фокус на пункте открывает раздел через TAB_SWITCH_DELAY_MS, «Вправо» уходит в его содержимое.
 * Фон на всю высоту, кнопки внутри безопасной зоны по вертикали (Tv.Safe.V сверху и снизу).
 * Активная: фон surfaceVar, зелёная иконка и полоска слева 4×20. Подсказка справа от кнопки при фокусе.
 * Фокус в рейке: она разворачивается на ширину Tv.Shell.RailWidthExpanded (иконка + подпись), контент при этом
 * сдвигается вправо (не пересчитывая раскладку, см. HomeScreenContent); фокус ушёл в контент: снова только иконки.
 * Переключатель темы убран из рейки: он есть строкой в «Настройки → Приложение».
 */
@Composable
fun HomeRail(
    selectedId: String,
    userInitial: String,
    notificationsCount: Int,
    onNavigate: (route: String) -> Unit,
    controller: HomeRailController,
    onEnterContent: (route: String?) -> Boolean,
    /** Фокус пришёл на пункт раздела: вызывающий открывает раздел с небольшой задержкой, без OK (как вкладки на Главной). */
    onSectionFocus: (route: String) -> Unit = {},
    /** Текущая (анимируемая) ширина рейки; читается только на этапе раскладки, поэтому кадры анимации не пересоставляют экран. */
    widthState: State<Dp>,
    modifier: Modifier = Modifier,
) {
    val expanded = controller.expanded
    fun item(id: String): Modifier = Modifier
        .focusRequester(controller.requester(id))
        .railRight(id, onEnterContent)
        .onFocusChanged { if (it.isFocused) onSectionFocus(id) }
    Column(
        modifier = modifier
            .onFocusChanged { controller.hasFocus = it.hasFocus; controller.expanded = it.hasFocus }
            // Вход в рейку (влево из содержимого и т.п.) всегда на пункт текущего раздела, а не на ближайший по высоте:
            // иначе фокус по пути в меню мог бы переключить раздел.
            .focusProperties { enter = { if (selectedId in SECTION_IDS) controller.requester(selectedId) else FocusRequester.Default } }
            .focusGroup()
            .zIndex(2f)
            .layout { measurable, constraints ->
                val w = widthState.value.roundToPx().coerceIn(0, constraints.maxWidth)
                val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
                layout(w, placeable.height) { placeable.place(0, 0) }
            }
            .clipToBounds()
            .fillMaxHeight()
            .background(AppSurface)
            .padding(vertical = Tv.Safe.V, horizontal = (Tv.Shell.RailWidth - Tv.Shell.RailButton) / 2),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(Tv.Space.Xs),
    ) {
        RailButton(Icons.Outlined.Search, "Поиск", selectedId == NestedScreens.Search.title, expanded = expanded, modifier = item(NestedScreens.Search.title)) { onNavigate(NestedScreens.Search.title) }
        Spacer(Modifier.height(Tv.Space.Xs))
        RailButton(Icons.Outlined.Home, "Главная", selectedId == NestedScreens.Home.title, expanded = expanded, modifier = item(NestedScreens.Home.title)) { onNavigate(NestedScreens.Home.title) }
        RailButton(Icons.Outlined.GridView, "Каталог", selectedId == "catalog", expanded = expanded, modifier = item("catalog")) { onNavigate("catalog") }
        RailButton(Icons.Outlined.FavoriteBorder, "Мой список", selectedId == NestedScreens.Favorites.title, expanded = expanded, modifier = item(NestedScreens.Favorites.title)) { onNavigate(NestedScreens.Favorites.title) }
        RailButton(Icons.Outlined.History, "История", selectedId == NestedScreens.History.title, expanded = expanded, modifier = item(NestedScreens.History.title)) { onNavigate(NestedScreens.History.title) }
        Spacer(Modifier.weight(1f))
        RailButton(Icons.Outlined.Settings, "Настройки", selectedId == NestedScreens.Settings.title, expanded = expanded, modifier = item(NestedScreens.Settings.title)) { onNavigate(NestedScreens.Settings.title) }
        RailButton(
            Icons.Outlined.Notifications, "Уведомления", selectedId == NestedScreens.Notifications.title, expanded = expanded,
            dot = notificationsCount > 0, modifier = item(NestedScreens.Notifications.title),
        ) { onNavigate(NestedScreens.Notifications.title) }
        RailAvatar(userInitial, selectedId == NestedScreens.Profile.title, expanded = expanded, modifier = item(NestedScreens.Profile.title)) {
            onNavigate(NestedScreens.Profile.title)
        }
    }
}

@Composable
private fun RailButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    expanded: Boolean,
    dot: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(Tv.Radius.Md)
    Row(
        modifier
            .fillMaxWidth()
            .height(Tv.Shell.RailButton)
            .background(if (active) AppSurfaceVar else androidx.compose.ui.graphics.Color.Transparent, shape)
            .adFocusFill(src, shape)
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Иконка всегда в квадрате NAV_BTN слева: свёрнутая рейка выглядит как раньше.
        Box(Modifier.size(Tv.Shell.RailButton), contentAlignment = Alignment.Center) {
            if (active) {
                Box(
                    Modifier.align(Alignment.CenterStart).width(Tv.Space.Xs).height(Tv.Space.Xl - Tv.Space.Xs)
                        .background(GreenPrimary, RoundedCornerShape(Tv.Radius.Pill))
                )
            }
            Icon(icon, contentDescription = label, tint = if (active) GreenPrimary else AppTextHint, modifier = Modifier.size(RAIL_ICON))
            if (dot) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(top = Tv.Space.Sm, end = Tv.Space.Sm)
                        .size(Tv.Space.Sm).background(GreenPrimary, CircleShape)
                )
            }
        }
        if (expanded) RailLabel(label, active)
    }
}

@Composable
private fun RailAvatar(initial: String, active: Boolean, expanded: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(Tv.Radius.Md)
    Row(
        modifier
            .fillMaxWidth()
            .height(Tv.Shell.RailButton)
            .background(if (active) AppSurfaceVar else androidx.compose.ui.graphics.Color.Transparent, shape)
            .adFocusFill(src, shape)
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(Tv.Shell.RailButton), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(Tv.Button.RoundIcon).background(AppSurfaceVar, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (initial == "?") Icon(Icons.Outlined.Person, null, tint = GreenPrimary, modifier = Modifier.size(RAIL_ICON))
                else Text(initial, color = GreenPrimary, style = TvText.Button)
            }
        }
        if (expanded) RailLabel("Профиль", active)
    }
}

/** Подпись пункта в развёрнутом меню. Одна строка, без переноса: при анимации ширины лишнее срезает clipToBounds рейки. */
@Composable
private fun RailLabel(text: String, active: Boolean) {
    Text(
        text, color = AppTextPrimary, style = TvText.Body,
        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
        maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
        modifier = Modifier.padding(end = Tv.Space.Sm),
    )
}

/** Подсказка при наведении: отдельное окно без фокуса, иначе её обрежет узкое меню. */
@Composable
private fun RailTooltip(text: String) {
    val offset = with(androidx.compose.ui.platform.LocalDensity.current) {
        androidx.compose.ui.unit.IntOffset((Tv.Shell.RailButton + Tv.Space.Sm).roundToPx(), 0)
    }
    androidx.compose.ui.window.Popup(alignment = Alignment.CenterStart, offset = offset) {
        Text(
            text, color = AppTextPrimary, style = TvText.Body, maxLines = 1,
            modifier = Modifier.background(AppSurface, RoundedCornerShape(Tv.Radius.Md)).padding(horizontal = Tv.Space.Sm, vertical = Tv.Space.Xs),
        )
    }
}
