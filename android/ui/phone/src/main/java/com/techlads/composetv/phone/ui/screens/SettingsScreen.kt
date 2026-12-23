package com.techlads.composetv.phone.ui.screens

import com.techlads.composetv.data.network.AppHosts
import com.techlads.composetv.data.network.RelayConfig
import com.techlads.composetv.data.network.StatsPing
import com.techlads.composetv.data.update.UpdateManager
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.techlads.composetv.data.model.TranslationType
import com.techlads.composetv.features.settings.ProfileViewModel
import com.techlads.composetv.phone.theme.*
import com.techlads.composetv.ui.common.ThemeState
import com.techlads.composetv.sources.model.FREE_SOURCE_IDS
import com.techlads.composetv.sources.model.SourceId
import com.techlads.composetv.utils.AppPreferences
import com.techlads.composetv.utils.VideoMode
import com.techlads.composetv.utils.getLoginState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class PhoneProfilePrefsViewModel @Inject constructor(
    val prefs: AppPreferences
) : ViewModel()

/**
 * Раньше всё это (плюс выход из аккаунта) жило внутри самого Профиля, единым длинным списком
 * вперемешку с личной статистикой — юзер попросил разнести: Профиль остаётся про личную
 * аналитику, настройки — отдельный экран за шестерёнкой в шапке.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onLogout: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
    prefsVm: PhoneProfilePrefsViewModel = hiltViewModel()
) {
    Box(Modifier.fillMaxSize().background(PhoneBg), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = PhoneTextSecondary)
                }
                Text("Настройки", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = PhoneTextPrimary, modifier = Modifier.padding(start = 4.dp))
            }

            SectionLabel("Оформление")
            var darkOn by remember { mutableStateOf(ThemeState.dark) }
            SettingSwitchRow(
                icon     = Icons.Rounded.DarkMode,
                title    = "Тёмная тема",
                subtitle = if (darkOn) "Включена" else "Выключена",
                checked  = darkOn,
                onChange = { value ->
                    darkOn = value
                    prefsVm.prefs.darkTheme = value
                    ThemeState.dark = value
                }
            )

            SectionLabel("Источник видео")
            val videoModes = listOf(VideoMode.ANIME365 to "Anime365", VideoMode.FREE to "Бесплатные источники")
            val settingsContext = androidx.compose.ui.platform.LocalContext.current
            var selectedModeIdx by remember {
                mutableStateOf(videoModes.indexOfFirst { it.first == prefsVm.prefs.videoMode }.coerceAtLeast(0))
            }
            SettingChipsRow(
                icon     = Icons.Rounded.PlayCircle,
                title    = "Откуда брать видео",
                chips    = videoModes.map { it.second },
                selected = selectedModeIdx,
                onSelect = { idx ->
                    if (idx != selectedModeIdx) {
                        selectedModeIdx = idx
                        prefsVm.prefs.videoMode = videoModes[idx].first
                        // На Anime365 без входа — сразу на экран входа, после него вернёт на главную.
                        if (videoModes[idx].first == VideoMode.ANIME365 && !getLoginState(settingsContext)) onLogout()
                    }
                }
            )

            // Студия по умолчанию — только для бесплатных источников.
            if (videoModes[selectedModeIdx].first == VideoMode.FREE) {
                val studios = listOf<SourceId?>(null) + FREE_SOURCE_IDS
                var selectedStudioIdx by remember {
                    mutableStateOf(studios.indexOfFirst { it?.name == prefsVm.prefs.defaultFreeSourceName }.coerceAtLeast(0))
                }
                SettingChipsRow(
                    icon     = Icons.Rounded.Mic,
                    title    = "Студия по умолчанию",
                    chips    = studios.map { it?.displayName ?: "Авто" },
                    selected = selectedStudioIdx,
                    onSelect = { idx ->
                        selectedStudioIdx = idx
                        prefsVm.prefs.defaultFreeSourceName = studios[idx]?.name
                    }
                )
            }

            SectionLabel("Воспроизведение")

            val types = TranslationType.entries.take(4)
            var selectedTypeIdx by remember {
                mutableStateOf(types.indexOf(prefsVm.prefs.defaultTranslationType).coerceAtLeast(0))
            }
            SettingChipsRow(
                icon     = Icons.Rounded.Subtitles,
                title    = "Тип перевода",
                chips    = types.map { it.label },
                selected = selectedTypeIdx,
                onSelect = { idx ->
                    selectedTypeIdx = idx
                    prefsVm.prefs.defaultTranslationType = types[idx]
                }
            )

            val qualityOptions = listOf(0 to "Авто", 480 to "480p", 720 to "720p", 1080 to "1080p")
            var selectedQualIdx by remember {
                val pref = prefsVm.prefs.defaultQuality
                mutableStateOf(qualityOptions.indexOfFirst { it.first == pref }.coerceAtLeast(0))
            }
            SettingChipsRow(
                icon     = Icons.Rounded.Hd,
                title    = "Качество",
                chips    = qualityOptions.map { it.second },
                selected = selectedQualIdx,
                onSelect = { idx ->
                    selectedQualIdx = idx
                    prefsVm.prefs.defaultQuality = qualityOptions[idx].first
                }
            )

            val phoneScaleOptions = listOf(0.8f to "0.8×", 1.0f to "1.0×", 1.2f to "1.2×", 1.4f to "1.4×", 1.6f to "1.6×")
            var selectedScaleIdx by remember {
                val pref = prefsVm.prefs.subtitleScalePhone
                mutableStateOf(phoneScaleOptions.indexOfFirst { it.first == pref }.coerceAtLeast(0))
            }
            SettingChipsRow(
                icon     = Icons.Rounded.ClosedCaption,
                title    = "Масштаб субтитров",
                chips    = phoneScaleOptions.map { it.second },
                selected = selectedScaleIdx,
                onSelect = { idx ->
                    selectedScaleIdx = idx
                    prefsVm.prefs.subtitleScalePhone = phoneScaleOptions[idx].first
                }
            )

            SectionLabel("Запуск")

            val tabOptions = listOf(
                "phone_home"    to "Главная",
                "phone_catalog" to "Каталог",
                "phone_mylist"  to "Мой список",
                "phone_profile" to "Профиль"
            )
            var selectedTabIdx by remember {
                val pref = prefsVm.prefs.defaultStartTab
                mutableStateOf(tabOptions.indexOfFirst { it.first == pref }.coerceAtLeast(0))
            }
            SettingChipsRow(
                icon     = Icons.Rounded.Home,
                title    = "Начальный экран",
                chips    = tabOptions.map { it.second },
                selected = selectedTabIdx,
                onSelect = { idx ->
                    selectedTabIdx = idx
                    prefsVm.prefs.defaultStartTab = tabOptions[idx].first
                }
            )

            SectionLabel("Мой список")
            PanelOrderSection()

            // Какие статусы Shikimori попадают в ряд «Продолжить просмотр» (общая настройка с ТВ и ПК).
            // «Просмотрено» выбрать нельзя; если выключить всё, вернётся умолчание («Смотрю» и «Пересматриваю»).
            SectionLabel("Продолжить просмотр")
            var continueSelected by remember { mutableStateOf(prefsVm.prefs.continueStatuses) }
            com.techlads.composetv.utils.ContinueStatuses.SELECTABLE.forEach { api ->
                val title = com.techlads.composetv.data.model.ShikimoriRateStatus.fromApiValue(api)?.title ?: api
                SettingSwitchRow(
                    icon     = Icons.Rounded.PlayCircle,
                    title    = title,
                    subtitle = if (api in continueSelected) "Показывать в ряду" else "Не показывать",
                    checked  = api in continueSelected,
                    onChange = {
                        prefsVm.prefs.continueStatuses = if (api in continueSelected) continueSelected - api else continueSelected + api
                        continueSelected = prefsVm.prefs.continueStatuses
                    }
                )
            }

            SectionLabel("О приложении")
            val ctx = LocalContext.current
            val upd by UpdateManager.state.collectAsState()
            SettingRow(Icons.Rounded.Info, "Версия", "Anideck ${UpdateManager.versionLabel(ctx)}") {}
            SettingRow(
                Icons.Rounded.Refresh, "Проверить обновления",
                when (val s = upd) {
                    UpdateManager.State.Checking -> "Проверяем…"
                    is UpdateManager.State.Available -> "Доступна версия ${s.info.version}"
                    is UpdateManager.State.Downloading -> "Загрузка…"
                    is UpdateManager.State.UpToDate -> "Установлена последняя версия"
                    is UpdateManager.State.Failed -> s.message
                    else -> "Проверка идёт сама при запуске"
                },
            ) { UpdateManager.checkNow() }
            var statsOn by remember { mutableStateOf(StatsPing.isEnabled(ctx)) }
            SettingSwitchRow(
                Icons.Rounded.Info, "Анонимная статистика",
                "Раз в сутки: случайный номер, версия, платформа",
                statsOn,
            ) { statsOn = it; StatsPing.setEnabled(ctx, it) }
            var relayHost by remember { mutableStateOf(RelayConfig.current) }
            var showRelay by remember { mutableStateOf(false) }
            SettingRow(Icons.Rounded.Settings, "Адрес сервера входа", relayHost) { showRelay = true }
            if (showRelay) RelayAddressDialog(onSaved = { relayHost = RelayConfig.current }, onDismiss = { showRelay = false })

            SectionLabel("Аккаунт")

            Box(
                modifier = Modifier
                    .padding(horizontal = PhoneDim.ScreenPad, vertical = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(PhoneDim.RadiusCard))
                    .background(StatusDrop.copy(alpha = .15f))
                    .border(1.dp, StatusDrop.copy(alpha = .3f), RoundedCornerShape(PhoneDim.RadiusCard))
                    .clickable { viewModel.logout(onLogout) }
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Выйти из аккаунта", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

/** Ручной адрес посредника: нужен, только если встроенные адреса перестали работать. Пустое поле возвращает автоматический выбор. */
@Composable
internal fun RelayAddressDialog(onSaved: () -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf(AppHosts.manualRelay(ctx) ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Адрес сервера входа") },
        text = {
            Column {
                Text(
                    "Нужен только если встроенные адреса перестали работать. Оставьте поле пустым, чтобы вернуться к автоматическому выбору.",
                    fontSize = 13.sp, color = PhoneTextHint,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; error = null },
                    singleLine = true,
                    placeholder = { Text("anideck.example.workers.dev") },
                    isError = error != null,
                    supportingText = { if (error != null) Text(error ?: "") },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (AppHosts.setManualRelay(ctx, text)) {
                    scope.launch { AppHosts.run(ctx.applicationContext) }
                    onSaved()
                    onDismiss()
                } else {
                    error = "Некорректный адрес"
                }
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

// ── Порядок разделов "Мой список" ───────────────────────────────────────────────

@Composable
private fun PanelOrderSection(
    viewModel: com.techlads.composetv.features.settings.SettingsViewModel = hiltViewModel()
) {
    val order by viewModel.panelOrder.collectAsState()
    Column(modifier = Modifier.padding(horizontal = PhoneDim.ScreenPad, vertical = 4.dp)) {
        order.forEachIndexed { index, status ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .background(PhoneSurface2, RoundedCornerShape(PhoneDim.RadiusCard))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(8.dp).background(statusColorPhone(status), CircleShape))
                Spacer(Modifier.width(10.dp))
                Text(status.title, fontSize = 13.5.sp, color = PhoneTextPrimary, modifier = Modifier.weight(1f))
                IconButton(onClick = { viewModel.movePanelUp(index) }, enabled = index > 0) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Выше", tint = if (index > 0) PhoneGreen else PhoneTextHint)
                }
                IconButton(onClick = { viewModel.movePanelDown(index) }, enabled = index < order.size - 1) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Ниже", tint = if (index < order.size - 1) PhoneGreen else PhoneTextHint)
                }
            }
        }
    }
}

// ── Общие ─────────────────────────────────────────────────────────────────────

@Composable
private fun SectionLabel(title: String) {
    Text(
        text = title.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = PhoneTextHint,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(start = PhoneDim.ScreenPad, top = 14.dp, bottom = 4.dp)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingChipsRow(
    icon: ImageVector,
    title: String,
    chips: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PhoneDim.ScreenPad, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(PhoneSurface2, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = PhoneGreenLight, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, color = PhoneTextPrimary, modifier = Modifier.padding(bottom = 6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                chips.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = idx == selected,
                        onClick  = { onSelect(idx) },
                        label    = { Text(label, fontSize = 11.sp) },
                        colors   = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PhoneGreen,
                            selectedLabelColor     = androidx.compose.ui.graphics.Color.White,
                            containerColor         = PhoneSurface2,
                            labelColor             = PhoneTextSecondary
                        )
                    )
                }
            }
        }
    }
    Divider(color = PhoneSurface2, thickness = 1.dp, modifier = Modifier.padding(horizontal = PhoneDim.ScreenPad))
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(horizontal = PhoneDim.ScreenPad, vertical = 10.dp)
            .heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(PhoneSurface2, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = PhoneGreenLight, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, color = PhoneTextPrimary)
            Text(subtitle, fontSize = 12.sp, color = PhoneTextHint, modifier = Modifier.padding(top = 1.dp))
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = androidx.compose.ui.graphics.Color.White,
                checkedTrackColor = PhoneGreen,
                uncheckedThumbColor = PhoneTextHint,
                uncheckedTrackColor = PhoneSurface2,
                uncheckedBorderColor = PhoneSurface3
            )
        )
    }
    Divider(color = PhoneSurface2, thickness = 1.dp, modifier = Modifier.padding(horizontal = PhoneDim.ScreenPad))
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = PhoneDim.ScreenPad, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(PhoneSurface2, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = PhoneGreenLight, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, color = PhoneTextPrimary)
            Text(value, fontSize = 12.sp, color = PhoneTextHint, modifier = Modifier.padding(top = 1.dp))
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = PhoneTextHint)
    }
    Divider(color = PhoneSurface2, thickness = 1.dp, modifier = Modifier.padding(horizontal = PhoneDim.ScreenPad))
}
