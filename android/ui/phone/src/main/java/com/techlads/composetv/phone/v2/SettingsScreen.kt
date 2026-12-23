package com.techlads.composetv.phone.v2

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.techlads.composetv.data.model.ShikimoriRateStatus
import com.techlads.composetv.data.model.TranslationType
import com.techlads.composetv.data.network.RelayConfig
import com.techlads.composetv.data.network.StatsPing
import com.techlads.composetv.data.update.UpdateManager
import com.techlads.composetv.features.settings.ProfileViewModel
import com.techlads.composetv.features.settings.SettingsViewModel
import com.techlads.composetv.phone.ui.screens.PhoneProfilePrefsViewModel
import com.techlads.composetv.phone.ui.screens.RelayAddressDialog
import com.techlads.composetv.sources.model.FREE_SOURCE_IDS
import com.techlads.composetv.sources.model.SourceId
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.ui.common.ThemeState
import com.techlads.composetv.ui.common.design.adClickable
import com.techlads.composetv.utils.ContinueStatuses
import com.techlads.composetv.utils.VideoMode
import com.techlads.composetv.utils.getLoginState

internal enum class Page(val title: String) {
    ROOT("Настройки"), APP("Приложение"), SOURCES("Источники и аккаунты"), PLAYBACK("Воспроизведение"), DATA("Данные и память")
}

/** Пункт для поиска по настройкам: название, раздел и слова, по которым его тоже можно найти. */
private class SettingEntry(val title: String, val page: Page, val keywords: String = "")

private val SETTINGS_INDEX = listOf(
    SettingEntry("Качать по мобильной сети", Page.DATA, "загрузки скачивание wifi вай-фай трафик"),
    SettingEntry("Очистить кэш", Page.DATA, "память данные место загрузки скачано картинки"),
    SettingEntry("Тёмная тема", Page.APP, "внешний вид тема светлая"),
    SettingEntry("Начальный экран", Page.APP, "запуск стартовый"),
    SettingEntry("Порядок разделов в «Моих списках»", Page.APP, "статусы смотрю в планах просмотрено"),
    SettingEntry("Что показывать в «Продолжить просмотр»", Page.APP, "главная статусы"),
    SettingEntry("Обновление приложения", Page.APP, "о приложении версия обновить"),
    SettingEntry("Анонимная статистика", Page.APP, "приватность"),
    SettingEntry("Откуда брать видео", Page.SOURCES, "режим источник anime365 бесплатные"),
    SettingEntry("Студия по умолчанию", Page.SOURCES, "бесплатные источники озвучка"),
    SettingEntry("Адрес сервера входа", Page.SOURCES, "подключение релей"),
    SettingEntry("Выход из аккаунта", Page.SOURCES, "аккаунт shikimori выйти"),
    SettingEntry("Тип перевода", Page.PLAYBACK, "озвучка субтитры видео"),
    SettingEntry("Качество", Page.PLAYBACK, "видео разрешение 1080 720 480"),
    SettingEntry("Масштаб субтитров", Page.PLAYBACK, "размер субтитры"),
)

/** Настройки: список разделов и страница раздела. Показаны только пункты, которые реально работают. */
@Composable
fun PhSettingsScreen(
    onBack: () -> Unit,
    onLogout: () -> Unit,
    profile: ProfileViewModel = hiltViewModel(),
    prefsVm: PhoneProfilePrefsViewModel = hiltViewModel(),
) {
    val tablet = !rememberIsPhone()
    // Планшет: слева разделы, справа выбранный раздел (корневого списка нет, открыт «Приложение»).
    var page by rememberSaveable { mutableStateOf(if (tablet) Page.APP else Page.ROOT) }
    BackHandler(enabled = page != Page.ROOT && !tablet) { page = Page.ROOT }

    val pageContent: @Composable ColumnScope.() -> Unit = {
        when (page) {
            Page.ROOT -> Page.values().filter { it != Page.ROOT }.forEach { p ->
                Row(
                    Modifier.fillMaxWidth().background(AppPalette.surface).adClickable { page = p }.padding(Ph.Lg),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(p.title, color = AppPalette.textPrimary, style = PhText.Body, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.ChevronRight, null, tint = AppPalette.textSecondary)
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(AppPalette.line))
            }
            Page.APP -> AppPage(prefsVm)
            Page.SOURCES -> SourcesPage(prefsVm, profile, onLogout)
            Page.PLAYBACK -> PlaybackPage(prefsVm)
            Page.DATA -> DataPage()
        }
    }

    if (tablet) {
        Column(Modifier.fillMaxSize().background(AppPalette.bg)) {
            var query by rememberSaveable { mutableStateOf("") }
            Row(Modifier.fillMaxWidth().padding(start = Ph.Lg, end = Ph.Lg, top = Ph.Lg, bottom = Ph.Md), verticalAlignment = Alignment.CenterVertically) {
                Text("Настройки", color = AppPalette.textPrimary, style = PhText.Title, modifier = Modifier.weight(1f))
                SearchField(query, { query = it }, Modifier.width(280.dp), placeholder = "Найти настройку")
            }
            val needle = query.trim()
            Row(Modifier.fillMaxSize()) {
                Column(Modifier.width(260.dp).fillMaxHeight().padding(horizontal = Ph.Md), verticalArrangement = Arrangement.spacedBy(Ph.Xs)) {
                    Page.values().filter { it != Page.ROOT }.forEach { p ->
                        val selected = p == page
                        Box(
                            Modifier.fillMaxWidth().height(Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg))
                                .background(if (selected) AppPalette.greenTint else Color.Transparent)
                                .adClickable { page = p }.padding(horizontal = Ph.Md),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                p.title, color = if (selected) AppPalette.greenPrimary else AppPalette.textPrimary,
                                style = PhText.Body.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
                            )
                        }
                    }
                }
                // У каждого раздела своя прокрутка с начала; ширина текста ограничена, чтобы строки не растягивались.
                key(page, needle.isNotEmpty()) {
                    Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(end = Ph.Lg, bottom = Ph.Xl)) {
                        Column(Modifier.widthIn(max = 720.dp)) {
                            if (needle.isEmpty()) pageContent() else {
                                val found = SETTINGS_INDEX.filter { it.title.contains(needle, ignoreCase = true) || it.keywords.contains(needle, ignoreCase = true) }
                                if (found.isEmpty()) {
                                    Text("Ничего не найдено", color = AppPalette.textSecondary, style = PhText.Body, modifier = Modifier.padding(Ph.Lg))
                                }
                                found.forEach { e ->
                                    Column(Modifier.fillMaxWidth().adClickable { page = e.page; query = "" }.padding(horizontal = Ph.Lg, vertical = Ph.Md)) {
                                        Text(e.title, color = AppPalette.textPrimary, style = PhText.Body)
                                        Text(e.page.title, color = AppPalette.textSecondary, style = PhText.Meta)
                                    }
                                    Box(Modifier.fillMaxWidth().height(1.dp).background(AppPalette.line))
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    Column(Modifier.fillMaxSize().background(AppPalette.bg)) {
        Row(Modifier.fillMaxWidth().height(Ph.TopBarHeight).padding(start = Ph.Xs), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (page == Page.ROOT) onBack() else page = Page.ROOT }) {
                Icon(Icons.Rounded.ChevronLeft, "Назад", tint = AppPalette.textPrimary)
            }
            Text("Настройки", color = AppPalette.textPrimary, style = PhText.Heading)
            if (page != Page.ROOT) {
                Text(" · ${page.title}", color = AppPalette.textSecondary, style = PhText.Body, maxLines = 1)
            }
        }
        // key: у каждой страницы своя прокрутка, с начала.
        key(page) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = Ph.Xl)) { pageContent() }
        }
    }
}

@Composable
internal fun AppPage(prefsVm: PhoneProfilePrefsViewModel, settings: SettingsViewModel = hiltViewModel()) {
    val prefs = prefsVm.prefs
    val context = LocalContext.current
    val order by settings.panelOrder.collectAsState()
    var startTab by remember { mutableStateOf(prefs.defaultStartTab) }
    var continueSelected by remember { mutableStateOf(prefs.continueStatuses) }
    var statsOn by remember { mutableStateOf(StatsPing.isEnabled(context)) }
    val update by UpdateManager.state.collectAsState()

    PhGroup("Внешний вид")
    PhCard {
        SwitchRow("Тёмная тема", null, ThemeState.dark) { prefs.darkTheme = it; ThemeState.dark = it }
    }

    PhGroup("Запуск")
    PhCard {
        ChoiceRow(
            "Начальный экран",
            listOf("phone_home" to "Главная", "phone_catalog" to "Каталог", "phone_mylist" to "Мои списки", "phone_profile" to "Профиль"),
            startTab,
        ) { startTab = it; prefs.defaultStartTab = it }
    }

    PhGroup("Порядок разделов в «Моих списках»")
    order.forEachIndexed { index, status ->
        PhCard {
            Row(Modifier.padding(start = Ph.Md), verticalAlignment = Alignment.CenterVertically) {
                Text(status.title, color = AppPalette.textPrimary, style = PhText.Body, modifier = Modifier.weight(1f))
                IconButton(onClick = { settings.movePanelUp(index) }, enabled = index > 0) {
                    Icon(Icons.Rounded.KeyboardArrowUp, "Выше")
                }
                IconButton(onClick = { settings.movePanelDown(index) }, enabled = index < order.lastIndex) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Ниже")
                }
            }
        }
    }

    PhGroup("Что показывать в «Продолжить просмотр»")
    ContinueStatuses.SELECTABLE.forEach { api ->
        PhCard {
            SwitchRow(ShikimoriRateStatus.fromApiValue(api)?.title ?: api, null, api in continueSelected) { on ->
                prefs.continueStatuses = if (on) continueSelected + api else continueSelected - api
                continueSelected = prefs.continueStatuses
            }
        }
    }

    PhGroup("О приложении")
    PhCard {
        ActionRow(
            "Anideck ${UpdateManager.versionLabel(context)}",
            when (val s = update) {
                UpdateManager.State.Checking -> "Проверяем…"
                is UpdateManager.State.Available -> "Доступна версия ${s.info.version}"
                is UpdateManager.State.Downloading -> "Загрузка…"
                is UpdateManager.State.UpToDate -> "Установлена последняя версия"
                is UpdateManager.State.Failed -> s.message
                else -> "Обновления проверяются при запуске"
            },
            "Проверить",
        ) { UpdateManager.checkNow() }
    }
    PhCard {
        SwitchRow("Анонимная статистика", "Раз в сутки: случайный номер, версия, платформа", statsOn) {
            statsOn = it
            StatsPing.setEnabled(context, it)
        }
    }
}

@Composable
internal fun SourcesPage(prefsVm: PhoneProfilePrefsViewModel, profile: ProfileViewModel, onLogout: () -> Unit) {
    val prefs = prefsVm.prefs
    val context = LocalContext.current
    var mode by remember { mutableStateOf(prefs.videoMode) }
    var studio by remember { mutableStateOf(prefs.defaultFreeSourceName) }
    var relay by remember { mutableStateOf(RelayConfig.current) }
    var showRelay by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }

    PhGroup("Видео")
    PhCard {
        ChoiceRow("Откуда брать видео", listOf(VideoMode.ANIME365 to "Anime365", VideoMode.FREE to "Бесплатные источники"), mode) {
            if (it != mode) {
                mode = it
                prefs.videoMode = it
                if (it == VideoMode.ANIME365 && !getLoginState(context)) onLogout()
            }
        }
    }
    if (mode == VideoMode.FREE) {
        val studios: List<Pair<String?, String>> =
            listOf<SourceId?>(null).plus(FREE_SOURCE_IDS).map { it?.name to (it?.displayName ?: "Авто") }
        PhCard { ChoiceRow("Студия по умолчанию", studios, studio) { studio = it; prefs.defaultFreeSourceName = it } }
    }

    PhGroup("Подключение")
    PhCard { ActionRow("Адрес сервера входа", relay, "Изменить") { showRelay = true } }

    PhGroup("Аккаунт")
    PhCard { ActionRow("Выход из аккаунта", "Данные Shikimori будут удалены с устройства", "Выйти") { confirmLogout = true } }

    if (showRelay) RelayAddressDialog(onSaved = { relay = RelayConfig.current }, onDismiss = { showRelay = false })
    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            containerColor = AppPalette.surface,
            title = { Text("Выйти из аккаунта?", style = PhText.Heading) },
            confirmButton = { TextButton(onClick = { confirmLogout = false; profile.logout(onLogout) }) { Text("Выйти") } },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Отмена") } },
        )
    }
}

@Composable
internal fun PlaybackPage(prefsVm: PhoneProfilePrefsViewModel) {
    val prefs = prefsVm.prefs
    var type by remember { mutableStateOf(prefs.defaultTranslationType) }
    var quality by remember { mutableStateOf(prefs.defaultQuality) }
    var scale by remember { mutableStateOf(prefs.subtitleScalePhone) }

    PhGroup("Видео")
    PhCard {
        ChoiceRow("Тип перевода", TranslationType.entries.take(4).map { it to it.label }, type) {
            type = it; prefs.defaultTranslationType = it
        }
    }
    PhCard {
        ChoiceRow("Качество", listOf(0 to "Авто", 480 to "480p", 720 to "720p", 1080 to "1080p"), quality) {
            quality = it; prefs.defaultQuality = it
        }
    }

    PhGroup("Субтитры")
    PhCard {
        ChoiceRow("Масштаб субтитров", listOf(0.8f, 1.0f, 1.2f, 1.4f, 1.6f).map { it to "$it×" }, scale) {
            scale = it; prefs.subtitleScalePhone = it
        }
    }
}

@Composable
internal fun PhGroup(title: String) = Text(
    title.uppercase(), color = AppPalette.textSecondary, style = PhText.Meta,
    modifier = Modifier.padding(start = Ph.Lg, end = Ph.Lg, top = Ph.Lg, bottom = Ph.Sm),
)

@Composable
internal fun PhCard(content: @Composable () -> Unit) {
    Box(
        Modifier.padding(horizontal = Ph.Md, vertical = Ph.Xs).fillMaxWidth()
            .clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.surface),
    ) { content() }
}

@Composable
private fun Labels(title: String, subtitle: String?, modifier: Modifier) {
    Column(modifier) {
        Text(title, color = AppPalette.textPrimary, style = PhText.Body)
        if (subtitle != null) Text(subtitle, color = AppPalette.textSecondary, style = PhText.Meta)
    }
}

@Composable
internal fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).adClickable { onChange(!checked) }.padding(horizontal = Ph.Md, vertical = Ph.Sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Labels(title, subtitle, Modifier.weight(1f).padding(end = Ph.Md))
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AppPalette.greenPrimary),
        )
    }
}

@Composable
internal fun ActionRow(title: String, subtitle: String, action: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(Ph.Md), verticalAlignment = Alignment.CenterVertically) {
        Labels(title, subtitle, Modifier.weight(1f).padding(end = Ph.Md))
        OutlinedButton(onClick = onClick, shape = RoundedCornerShape(Ph.RadiusLg)) {
            Text(action, color = AppPalette.textPrimary, style = PhText.Button)
        }
    }
}

/** Пункт с выпадающим списком значений. */
@Composable
private fun <T> ChoiceRow(title: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).adClickable { open = true }.padding(horizontal = Ph.Md, vertical = Ph.Sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Labels(title, options.firstOrNull { it.first == selected }?.second ?: options.first().second, Modifier.weight(1f))
            Icon(Icons.Rounded.ExpandMore, null, tint = AppPalette.textSecondary)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label, style = PhText.Body) },
                    onClick = { open = false; onSelect(value) },
                    trailingIcon = if (value == selected) {
                        { Icon(Icons.Rounded.Check, null, tint = AppPalette.greenPrimary) }
                    } else null,
                )
            }
        }
    }
}
