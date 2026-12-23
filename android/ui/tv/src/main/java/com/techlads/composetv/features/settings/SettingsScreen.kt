@file:OptIn(ExperimentalTvMaterial3Api::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.techlads.composetv.features.settings

import androidx.compose.ui.unit.sp
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.foundation.PivotOffsets
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.foundation.lazy.list.TvLazyListScope
import androidx.tv.foundation.lazy.list.rememberTvLazyListState
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.techlads.composetv.data.model.ShikimoriRateStatus
import com.techlads.composetv.data.model.TranslationType
import com.techlads.composetv.data.network.Anime365Hosts
import com.techlads.composetv.data.network.StatsPing
import com.techlads.composetv.data.update.UpdateManager
import com.techlads.composetv.features.catalog.FocusItem
import com.techlads.composetv.sources.model.FREE_SOURCE_IDS
import com.techlads.composetv.theme.AppBg
import com.techlads.composetv.theme.AppLine
import com.techlads.composetv.theme.AppSurface
import com.techlads.composetv.theme.AppSurfaceVar
import com.techlads.composetv.theme.AppTextHint
import com.techlads.composetv.theme.AppTextPrimary
import com.techlads.composetv.theme.GreenPrimary
import com.techlads.composetv.theme.GreenTint
import com.techlads.composetv.ui.common.ThemeState
import com.techlads.composetv.ui.common.UiScaleState
import com.techlads.composetv.ui.common.design.AD
import com.techlads.composetv.utils.VideoMode
import com.techlads.composetv.utils.getLoginState
import com.techlads.composetv.widgets.ADDialog
import com.techlads.composetv.widgets.ADDialogCard
import com.techlads.composetv.widgets.ADDialogRow
import com.techlads.composetv.widgets.ADOpener
import com.techlads.composetv.widgets.RegisterSection
import com.techlads.composetv.widgets.adInitialFocus
import com.techlads.composetv.widgets.adOpener
import com.techlads.composetv.widgets.animateToStart
import com.techlads.composetv.widgets.rememberADOpener
import com.techlads.composetv.widgets.rememberTabAutoSwitch
import kotlinx.coroutines.launch

private val SECTIONS = listOf("Приложение", "Источники и аккаунты", "Воспроизведение")

/**
 * Настройки по логике Android TV: слева разделы, справа список строк. Фокус стоит на СТРОКЕ целиком, а не на переключателе:
 *  • строка-тумблер: OK переключает (сам тумблер справа только показывает состояние и в фокус не попадает);
 *  • строка-выбор: справа текущее значение и «>», OK открывает окно со списком, выбранное значение отмечено и в фокусе;
 *  • строка-действие («Проверить обновления», «Выйти»): OK выполняет действие;
 *  • строка-информация («Версия»): только читается, но стоит в списке фокуса, чтобы пульт ходил по списку без пропусков.
 * «Вправо» из раздела сразу заходит в первую строку, Back из строк возвращает на раздел, ещё один Back — в боковое меню.
 * Поиска по настройкам нет.
 */
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    onLogout: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    // Отметка раздела ставится сразу по фокусу, содержимое справа меняется через 250 мс.
    val tabs = rememberTabAutoSwitch(0, { it.toString() }, { it.toIntOrNull() })
    val section = tabs.content
    val mark = tabs.mark
    val sectionReq = remember { List(SECTIONS.size) { FocusRequester() } }
    val contentEntry = remember { FocusRequester() }
    val listState = rememberTvLazyListState()
    var contentFocused by remember { mutableStateOf(false) }
    // Режим видео нужен и разделу «Источники» (показать/скрыть студию по умолчанию), поэтому живёт на уровне экрана.
    var videoMode by remember { mutableStateOf(viewModel.prefs.videoMode) }
    val ctx = LocalContext.current

    RegisterSection(
        // «Вправо» из меню — на активный раздел.
        enter = { runCatching { sectionReq[tabs.mark].requestFocus() } },
        top = {
            listState.animateToStart()
            runCatching { sectionReq[tabs.mark].requestFocus() }
        },
        // Back из строк настроек — на список разделов (как в системных настройках Android), следующий Back уходит в меню.
        onBack = {
            if (contentFocused) {
                runCatching { sectionReq[tabs.mark].requestFocus() }
                true
            } else false
        },
    )

    Row(Modifier.fillMaxSize().background(AppBg)) {
        // левая колонка
        Row(Modifier.width(224.dp).fillMaxHeight()) {
            Column(
                Modifier.weight(1f).fillMaxHeight().padding(Tv.Space.Md)
                    // Влево из настроек возвращает на активный раздел, а не на ближайший по высоте.
                    .focusProperties { enter = { sectionReq[tabs.mark] } }
                    .focusGroup(),
            ) {
                Text(
                    "Настройки", color = AppTextPrimary, style = TvText.Heading, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = Tv.Space.Md, end = Tv.Space.Md, top = Tv.Space.Sm, bottom = Tv.Space.Md),
                )
                SECTIONS.forEachIndexed { i, title ->
                    FocusItem(
                        onClick = { tabs.set(i) },
                        shape = RoundedCornerShape(Tv.Radius.Md),
                        background = if (i == mark) AppSurfaceVar else Color.Transparent,
                        modifier = Modifier.fillMaxWidth().padding(bottom = Tv.Space.Xxs)
                            .focusRequester(sectionReq[i])
                            .onFocusChanged { if (it.isFocused) tabs.onFocus(i) }
                            // «Вправо» заходит в строки раздела; если раздел ещё не успел переключиться — переключаем сразу.
                            .onPreviewKeyEvent { e ->
                                if (e.type == KeyEventType.KeyDown && e.key == Key.DirectionRight) {
                                    tabs.commit()
                                    scope.launch {
                                        withFrameNanos { }
                                        withFrameNanos { }
                                        runCatching { contentEntry.requestFocus() }
                                    }
                                    true
                                } else false
                            },
                        padding = PaddingValues(horizontal = Tv.Space.Md, vertical = Tv.Space.Sm),
                    ) {
                        Text(
                            title, color = AppTextPrimary, style = TvText.Meta,
                            fontWeight = if (i == mark) FontWeight.Medium else FontWeight.Normal,
                        )
                    }
                }
            }
            Box(Modifier.width(1.dp).fillMaxHeight().background(AppLine))
        }

        // строки настроек
        TvLazyColumn(
            Modifier.weight(1f).fillMaxHeight()
                .onFocusChanged { contentFocused = it.hasFocus }
                .focusGroup(),
            state = listState,
            contentPadding = PaddingValues(horizontal = Tv.Space.Xxl, vertical = Tv.Space.Xl),
            pivotOffsets = PivotOffsets(parentFraction = AD.SCROLL_FOCUS_FRACTION),
        ) {
            when (section) {
                0 -> appSection(viewModel, contentEntry)
                1 -> sourcesSection(viewModel, contentEntry, videoMode, onVideoMode = { value ->
                    if (videoMode != value) {
                        videoMode = value
                        viewModel.prefs.videoMode = value
                        // На Anime365 без входа — сразу на экран входа, после него вернёт на главную.
                        if (value == VideoMode.ANIME365 && !getLoginState(ctx)) onLogout()
                    }
                }, onLogout)
                2 -> playbackSection(viewModel, contentEntry)
            }
        }
    }
}

// ── Разделы ───────────────────────────────────────────────────────────────────

private fun TvLazyListScope.appSection(viewModel: SettingsViewModel, entry: FocusRequester) {
    item {
        GroupHeader("Внешний вид", first = true)
        var dark by remember { mutableStateOf(ThemeState.dark) }
        SettingRow(
            "Тёмная тема", "Светлая или тёмная тема приложения", Modifier.focusRequester(entry),
            switch = dark,
        ) {
            dark = !dark; viewModel.prefs.darkTheme = dark; ThemeState.dark = dark
        }
        var uiScale by remember { mutableStateOf(UiScaleState.scale) }
        ChoiceRow(
            "Масштаб интерфейса", "Меньше — больше помещается на экране. Применяется сразу",
            listOf(0.7f to "70%", 0.8f to "80%", 0.9f to "90%", 1.0f to "100%"), uiScale,
        ) { uiScale = it; UiScaleState.scale = it; viewModel.prefs.uiScaleTv = it }
    }

    item { OrderBlock(viewModel) }

    item { ContinueStatusesBlock(viewModel) }

    item {
        val ctx = LocalContext.current
        val upd by UpdateManager.state.collectAsState()
        GroupHeader("Обновления")
        SettingRow(
            "Проверить обновления",
            when (val s = upd) {
                UpdateManager.State.Checking -> "Проверяем…"
                is UpdateManager.State.Available -> "Доступна версия ${s.info.version}"
                is UpdateManager.State.Downloading -> "Загрузка…"
                is UpdateManager.State.UpToDate -> "Установлена последняя версия"
                is UpdateManager.State.Failed -> s.message
                else -> "Проверка идёт сама при запуске приложения"
            },
        ) { UpdateManager.checkNow() }

        GroupHeader("Статистика")
        var statsOn by remember { mutableStateOf(StatsPing.isEnabled(ctx)) }
        SettingRow(
            "Анонимная статистика",
            "Раз в сутки отправляются случайный номер установки, версия и платформа. Без логинов, тайтлов и IP.",
            switch = statsOn,
        ) { statsOn = !statsOn; StatsPing.setEnabled(ctx, statsOn) }

        GroupHeader("О приложении")
        SettingRow("Версия", null, value = UpdateManager.versionLabel(ctx))
        SettingRow("Источник данных", null, value = Anime365Hosts.siteHost)

        // Диагностика размеров: что реально видит приложение на этом ТВ.
        val cfgWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
        val dens = androidx.compose.ui.platform.LocalDensity.current
        SettingRow(
            "Экран", "Ширина в dp, плотность и масштаб шрифта системы",
            value = "${cfgWidthDp}dp · ×${"%.2f".format(dens.density)} · fs=${"%.2f".format(dens.fontScale)}",
        )
    }
}

private fun TvLazyListScope.sourcesSection(
    viewModel: SettingsViewModel,
    entry: FocusRequester,
    videoMode: VideoMode,
    onVideoMode: (VideoMode) -> Unit,
    onLogout: () -> Unit,
) {
    item {
        GroupHeader("Источник видео", first = true)
        ChoiceRow(
            "Откуда брать видео", null,
            listOf(VideoMode.ANIME365 to "Anime365", VideoMode.FREE to "Бесплатные источники"), videoMode,
            Modifier.focusRequester(entry), onVideoMode,
        )
        if (videoMode == VideoMode.FREE) {
            var defaultName by remember { mutableStateOf(viewModel.prefs.defaultFreeSourceName) }
            val opts: List<Pair<String?, String>> = listOf<Pair<String?, String>>(null to "Авто") +
                FREE_SOURCE_IDS.map { (it.name as String?) to it.displayName }
            ChoiceRow("Студия по умолчанию", null, opts, defaultName) { defaultName = it; viewModel.prefs.defaultFreeSourceName = it }
        }
    }
    item {
        val ctx = LocalContext.current
        GroupHeader("Аккаунты")
        val logged = getLoginState(ctx)
        SettingRow(
            "Anime365", if (logged) "Вход выполнен" else "Вход не выполнен",
            value = if (logged) "Выйти" else "Войти",
        ) { onLogout() }
    }
}

private fun TvLazyListScope.playbackSection(viewModel: SettingsViewModel, entry: FocusRequester) {
    item {
        GroupHeader("Озвучка и качество", first = true)
        var type by remember { mutableStateOf(viewModel.prefs.defaultTranslationType) }
        ChoiceRow(
            "Тип перевода по умолчанию", "Для сериалов, где перевод ещё не выбран. Уведомления о новых сериях тоже учитывают его",
            TranslationType.entries.map { it to it.label }, type, Modifier.focusRequester(entry),
        ) { type = it; viewModel.prefs.defaultTranslationType = it }
        var quality by remember { mutableStateOf(viewModel.prefs.defaultQuality) }
        ChoiceRow(
            "Качество по умолчанию", null,
            listOf(0 to "Авто", 1080 to "1080p", 720 to "720p", 480 to "480p", 360 to "360p"), quality,
        ) { quality = it; viewModel.prefs.defaultQuality = it }

        GroupHeader("Субтитры")
        var scale by remember { mutableStateOf(viewModel.prefs.subtitleScaleTv) }
        ChoiceRow(
            "Масштаб субтитров", null,
            listOf(0.8f to "0.8×", 1.0f to "1.0×", 1.2f to "1.2×", 1.4f to "1.4×", 1.6f to "1.6×"), scale,
        ) { scale = it; viewModel.prefs.subtitleScaleTv = it }
    }
}

/**
 * «Мои списки»: порядок категорий. С пульта: OK на строке берёт её, вверх/вниз переносят, OK отпускает.
 * Строки остаются в композиции в одном и том же порядке и только ездят по вертикали (offset с анимацией):
 * при переносе фокус не теряется, а соседи плавно расступаются.
 */
@Composable
private fun OrderBlock(viewModel: SettingsViewModel) {
    GroupHeader("Мои списки")
    val order by viewModel.panelOrder.collectAsState()
    val visible = order.filter { it != ShikimoriRateStatus.REWATCHING }
    var grabbed by remember { mutableStateOf<ShikimoriRateStatus?>(null) }
    Column(Modifier.padding(bottom = Tv.Space.Sm, start = Tv.Space.Lg, end = Tv.Space.Lg)) {
        Text("Порядок категорий", color = AppTextPrimary, style = TvText.Meta)
        Text(
            "OK берёт категорию, ↑ ↓ переносят, OK отпускает.\nКатегория вверху списка открывается первой",
            color = AppTextHint, style = TvText.Caption, modifier = Modifier.padding(top = Tv.Space.Xxs),
        )
    }
    val rowH = 44.dp
    val rowStep = rowH + Tv.Space.Xs
    Box(Modifier.fillMaxWidth().height(rowStep * visible.size)) {
        ShikimoriRateStatus.entries.filter { it in visible }.forEach { status ->
            androidx.compose.runtime.key(status) {
                val index = visible.indexOf(status)
                val isGrabbed = grabbed == status
                val y by animateDpAsState(rowStep * index, tween(250, easing = FastOutSlowInEasing), label = "panelRowY")
                val lift by animateFloatAsState(if (isGrabbed) 1.02f else 1f, tween(150, easing = FastOutSlowInEasing), label = "panelRowScale")
                FocusItem(
                    onClick = { grabbed = if (isGrabbed) null else status },
                    shape = RoundedCornerShape(Tv.Radius.Md),
                    background = if (isGrabbed) GreenTint else AppSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(rowH)
                        .offset(y = y)
                        .zIndex(if (isGrabbed) 1f else 0f)
                        .graphicsLayer { scaleX = lift; scaleY = lift }
                        // Потеряли фокус — строка отпущена.
                        .onFocusChanged { if (!it.isFocused && grabbed == status) grabbed = null }
                        .onPreviewKeyEvent { e ->
                            if (!isGrabbed || e.type != KeyEventType.KeyDown) false
                            else when (e.key) {
                                // Вверх/вниз у края списка тоже съедаем: иначе фокус уехал бы на соседний блок и строку «отпустило» бы.
                                Key.DirectionUp -> { viewModel.movePanel(index, index - 1); true }
                                Key.DirectionDown -> { viewModel.movePanel(index, index + 1); true }
                                Key.Back, Key.Escape -> { grabbed = null; true }
                                else -> false
                            }
                        },
                    padding = PaddingValues(horizontal = Tv.Space.Lg),
                ) {
                    Text(status.title, color = AppTextPrimary, style = TvText.Meta, modifier = Modifier.weight(1f))
                    if (isGrabbed) Text("↑ ↓  перенести · OK  отпустить", color = AppTextHint, style = TvText.Caption)
                }
            }
        }
    }
}

// ── Компоненты ────────────────────────────────────────────────────────────────

/** Заголовок группы: 12 / 600, uppercase, muted. У первой группы раздела верхний отступ меньше. */
@Composable
private fun GroupHeader(text: String, first: Boolean = false) {
    Text(
        text.uppercase(), color = AppTextHint, style = TvText.Caption, fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp,
        modifier = Modifier.padding(top = if (first) 0.dp else Tv.Space.Xl, bottom = Tv.Space.Sm),
    )
}

/**
 * «Продолжить просмотр»: какие статусы Shikimori попадают в ряд на Главной (как ContinueStatusesEditor на ПК).
 * По умолчанию «Смотрю» и «Пересматриваю»; «Просмотрено» выбрать нельзя; если выключить всё, вернётся умолчание,
 * чтобы ряд не пропал тихо. Изменение подхватывается при следующем заходе на Главную.
 */
@Composable
private fun ContinueStatusesBlock(viewModel: SettingsViewModel) {
    var selected by remember { mutableStateOf(viewModel.prefs.continueStatuses) }
    GroupHeader("Продолжить просмотр")
    com.techlads.composetv.utils.ContinueStatuses.SELECTABLE.forEach { api ->
        val title = ShikimoriRateStatus.fromApiValue(api)?.title ?: api
        SettingRow(
            title,
            if (api == "watching") "Какие статусы Shikimori показывать в ряду. Если выключить все, вернутся «Смотрю» и «Пересматриваю»" else null,
            switch = api in selected,
        ) {
            val next = if (api in selected) selected - api else selected + api
            viewModel.prefs.continueStatuses = next
            // Читаем обратно: пустой выбор уже заменён умолчанием.
            selected = viewModel.prefs.continueStatuses
        }
    }
}

/**
 * Строка настроек: весь ряд — одна цель фокуса. Название 14 и описание 11 слева; справа значение, «>» (открывает выбор)
 * или тумблер (только показывает состояние). OK на строке вызывает [onClick].
 */
@Composable
private fun SettingRow(
    title: String,
    summary: String?,
    modifier: Modifier = Modifier,
    value: String? = null,
    chevron: Boolean = false,
    switch: Boolean? = null,
    onClick: () -> Unit = {},
) {
    FocusItem(
        onClick = onClick,
        shape = RoundedCornerShape(Tv.Radius.Md),
        background = AppSurface,
        modifier = modifier.fillMaxWidth().padding(bottom = Tv.Space.Xs),
        padding = PaddingValues(horizontal = Tv.Space.Lg, vertical = Tv.Space.Md),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = AppTextPrimary, style = TvText.Meta)
            if (summary != null) Text(summary, color = AppTextHint, style = TvText.Caption, modifier = Modifier.padding(top = Tv.Space.Xxs))
        }
        Spacer(Modifier.width(Tv.Space.Xl))
        if (value != null) Text(value, color = GreenPrimary, style = TvText.Meta, fontWeight = FontWeight.Medium)
        if (chevron) {
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Outlined.ChevronRight, null, Modifier.size(18.dp), tint = AppTextHint)
        }
        if (switch != null) SwitchIndicator(switch)
    }
}

/** Тумблер 36×20, ползунок 16. Не фокусируется: переключает строка целиком. */
@Composable
private fun SwitchIndicator(on: Boolean) {
    val x by animateDpAsState(if (on) Tv.Space.Lg else 0.dp, tween(150, easing = FastOutSlowInEasing), label = "switchX")
    Box(
        Modifier.width(36.dp).height(20.dp)
            .background(if (on) GreenPrimary else AppLine, CircleShape)
            .padding(Tv.Space.Xxs),
    ) {
        Box(Modifier.offset(x = x).size(Tv.Space.Lg).background(Color.White, CircleShape))
    }
}

/** Строка с выбором: значение справа, OK открывает окно со списком; после закрытия фокус возвращается на строку. */
@Composable
private fun <T> ChoiceRow(
    title: String,
    summary: String?,
    options: List<Pair<T, String>>,
    selected: T,
    modifier: Modifier = Modifier,
    onSelect: (T) -> Unit,
) {
    val opener = rememberADOpener()
    var open by remember { mutableStateOf(false) }
    val label = options.firstOrNull { it.first == selected }?.second ?: options.firstOrNull()?.second.orEmpty()
    SettingRow(title, summary, modifier.adOpener(opener), value = label, chevron = true) { open = true }
    if (open) {
        ChoiceDialog(title, options, selected, opener, onDismiss = { open = false }) { onSelect(it); open = false }
    }
}

/** Окно выбора значения по центру: список в едином виде диалогов, выбранное значение в фокусе при открытии, Back закрывает без изменений. */
@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    opener: ADOpener,
    onDismiss: () -> Unit,
    onPick: (T) -> Unit,
) {
    val initialIdx = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    ADDialog(onDismiss = onDismiss, opener = opener) {
        ADDialogCard(title = title, width = Tv.Dialog.WidthS) {
            options.forEachIndexed { index, (value, label) ->
                ADDialogRow(label, { onPick(value) }, selected = value == selected, initialFocus = index == initialIdx)
            }
        }
    }
}

@Composable
private fun RadioDot(on: Boolean) {
    Box(
        Modifier.size(18.dp).border(BorderStroke(Tv.Space.Xxs, if (on) GreenPrimary else AppTextHint), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (on) Box(Modifier.size(Tv.Space.Sm).background(GreenPrimary, CircleShape))
    }
}
