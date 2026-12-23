package com.techlads.composetv.ui.common.design

import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.techlads.composetv.ui.common.AppPalette

/**
 * Цвета ТВ-плеера: нейтральный графит вместо оливы (на TN-матрице олива уплывала в бурый), фокус — сплошная светлая
 * заливка с тёмным текстом. Общие токены не трогаем: эти значения только для телевизора.
 */
object PlayerTv {
    val Bg = Color(0xEB121212)
    val Row = Color(0xFF262626)
    val Active = Color(0xFF333333)
    val Focus = Color(0xFFEDEDED)
    val FocusInk = Color(0xFF121212)
    val Ink = Color(0xFFEDEDED)
    val Muted = Color(0xFFABABAB)
    val Accent = Color(0xFF8FE3A6)
}

/** Цвет значка внутри [ADPlayerButton]: темнеет на светлом фокусе. */
val LocalPlayerInk = androidx.compose.runtime.compositionLocalOf { PlayerTv.Ink }

private val PlayerWhite = PlayerTv.Ink
private val PlayerMuted = PlayerTv.Muted

/**
 * Всплывающая панель плеера (.pop2/.a3-pop): r16, padding 14, фон rgba(24,30,20,.92), рамка .14.
 * Размещать у правого нижнего угла: right 24, bottom 96 (над панелью управления, чтобы не закрывать её).
 */
@Composable
fun ADPlayerPopover(
    width: Dp,
    modifier: Modifier = Modifier,
    /** Внутренний отступ панели. */
    padding: Dp = Tv.Space.Md,
    /** Форма панели: по умолчанию скруглённый поповер; для сайдбара очереди — прямоугольник. */
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(Tv.Player.PopRadius),
    /** Рамка по периметру; у сайдбара выключена. */
    bordered: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .width(width)
            .background(PlayerTv.Bg, shape)
            .then(if (bordered) Modifier.border(BorderStroke(1.dp, Color(0x24FFFFFF)), shape) else Modifier)
            .padding(padding),
        content = content,
    )
}

/** Заголовок панели (.ph2.f, 15 semibold) или группы (.ph2, 11 uppercase 600). */
@Composable
fun ADPlayerHeader(text: String, first: Boolean = false) {
    if (first) {
        Text(text, color = Color.White, style = TvText.Body, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 6.dp))
    } else {
        Text(text.uppercase(), color = PlayerMuted, style = TvText.Caption, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 11.dp, bottom = 5.dp, start = Tv.Space.Xxs))
    }
}

/** Строка списка (.a3-row/.arow): padding 8/10, r10, 13px, gap 8; активная — #2b4a33 с точкой 8; тег 10px. */
@Composable
fun ADPlayerRow(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    tag: String? = null,
    small: String? = null,
    trailingCheck: Boolean = false,
) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsRemoteFocusedAsState()
    val shape = RoundedCornerShape(Tv.Player.ButtonRadius)
    Row(
        modifier.fillMaxWidth()
            .adPlayerFocus(src, shape)
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = Tv.Space.Sm, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val ink = if (selected) PlayerTv.Accent else PlayerWhite
        val sub = PlayerMuted
        // Колонка галочки есть всегда, чтобы названия стояли ровно.
        Box(Modifier.width(14.dp)) { if (selected) Text("✓", color = ink, style = TvText.Meta, fontWeight = FontWeight.Bold) }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text, color = ink, style = TvText.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            if (small != null) Text(small, color = sub, style = TvText.Caption, maxLines = 1)
        }
        if (tag != null) Text(tag, color = sub, style = TvText.Caption, maxLines = 1)
    }
}

/** Кнопка нижней панели (.a3b): h40, px12, r10, 13/500; активная — #2b4a33. [icon] — квадратная 40×40. */
@Composable
fun ADPlayerButton(
    modifier: Modifier = Modifier,
    text: String? = null,
    active: Boolean = false,
    onClick: () -> Unit,
    onFocused: () -> Unit = {},
    icon: (@Composable () -> Unit)? = null,
    /** Текст по центру (для кнопок, растянутых по ширине). */
    center: Boolean = false,
    /** Высота кнопки (у иконочной — и ширина). На ТВ нижняя панель делает кнопки крупнее для пульта. */
    height: Dp = Tv.Player.ButtonHeight,
) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsRemoteFocusedAsState()
    androidx.compose.runtime.LaunchedEffect(focused) { if (focused) onFocused() }
    val shape = RoundedCornerShape(Tv.Player.ButtonRadius)
    // Фокус без рамки: кнопка подрастает и заливается заметнее обычной заливки строк (на тёмном фоне 14% почти не видно).
    val base = modifier
        .height(height)
        .background(if (active) PlayerTv.Active else Color.Transparent, shape)
        .adPlayerFocus(src, shape)
        .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
    val ink = if (active) PlayerTv.Accent else PlayerWhite
    if (icon != null && text == null) {
        Box(base.width(height), contentAlignment = Alignment.Center) {
            androidx.compose.runtime.CompositionLocalProvider(LocalPlayerInk provides ink) { icon() }
        }
    } else {
        Row(base.padding(horizontal = Tv.Player.ButtonPad), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (center) Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally) else Arrangement.spacedBy(5.dp)) {
            androidx.compose.runtime.CompositionLocalProvider(LocalPlayerInk provides ink) { icon?.invoke() }
            Text(text.orEmpty(), color = ink, style = TvText.Meta, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
        }
    }
}

/** Сегмент Вкл/Выкл (.aseg): h30, r8, 12px. */
@Composable
fun ADPlayerSegment(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.background(Color(0x14FFFFFF), RoundedCornerShape(Tv.Radius.Md)).padding(Tv.Space.Xxs)) {
        options.forEachIndexed { i, label ->
            val src = remember { MutableInteractionSource() }
            val focused by src.collectIsRemoteFocusedAsState()
            val shape = RoundedCornerShape(5.dp)
            Box(
                Modifier.height(21.dp)
                    .background(if (i == selectedIndex) PlayerTv.Active else Color.Transparent, shape)
                    .adPlayerFocus(src, shape)
                    .clickable(interactionSource = src, indication = null, role = Role.Tab) { onSelect(i) }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, color = if (i == selectedIndex) PlayerTv.Accent else PlayerWhite, style = TvText.Caption) }
        }
    }
}

/**
 * Живой переключатель (тип 3 правил окон): весь сегмент — один фокусируемый элемент с заливкой фокуса.
 * OK переключает на следующее значение, влево/вправо выбирает соседнее. Фокус стрелками не уходит.
 */
@Composable
fun ADPlayerSwitch(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsRemoteFocusedAsState()
    val outer = RoundedCornerShape(Tv.Radius.Md)
    Row(
        modifier
            .background(Color(0x14FFFFFF), outer)
            .adPlayerFocus(src, outer)
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (ev.key) {
                    Key.DirectionLeft -> { if (selectedIndex > 0) onSelect(selectedIndex - 1); true }
                    Key.DirectionRight -> { if (selectedIndex < options.lastIndex) onSelect(selectedIndex + 1); true }
                    else -> false
                }
            }
            .clickable(interactionSource = src, indication = null, role = Role.Switch) { onSelect((selectedIndex + 1) % options.size) }
            .padding(Tv.Space.Xxs),
    ) {
        options.forEachIndexed { i, label ->
            Box(
                Modifier.height(21.dp)
                    .background(if (i == selectedIndex) PlayerTv.Active else Color.Transparent, RoundedCornerShape(5.dp))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, color = if (i == selectedIndex) PlayerTv.Accent else PlayerWhite, style = TvText.Caption) }
        }
    }
}

/** Карточка «Далее: Серия N» (.a3-next): r16, padding 12/14, w340, right 24 bottom 104. */
@Composable
fun ADPlayerNextCard(
    title: String,
    subtitle: String,
    onCancel: () -> Unit,
    onNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(Tv.Player.PopRadius)
    Row(
        modifier.width(Tv.Player.NextWidth).background(PlayerTv.Bg, shape).border(BorderStroke(1.dp, Color(0x24FFFFFF)), shape)
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, style = TvText.Meta, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(subtitle, color = PlayerMuted, style = TvText.Caption, maxLines = 1)
        }
        ADPlayerButton(text = "Отмена", onClick = onCancel)
        ADPlayerButton(text = "Сейчас", active = true, onClick = onNow)
    }
}


/**
 * Степпер (строка «живой» настройки): влево/вправо меняют значение прямо в строке «‹ 120% ›», панель не закрывается.
 * [onStep] получает направление (-1/+1) и номер повтора удерживаемой стрелки (0 — первое нажатие) и возвращает true,
 * если нажатие обработано (false — стрелка пойдёт дальше по фокусу). OK вызывает [onClick] (если задан).
 * [label] == null — «блок»: значение по центру на зелёной подложке (переключатель блоков очереди).
 */
@Composable
fun ADPlayerStepper(
    value: String,
    canDec: Boolean,
    canInc: Boolean,
    onStep: (dir: Int, repeat: Int) -> Boolean,
    modifier: Modifier = Modifier,
    label: String? = null,
    onClick: (() -> Unit)? = null,
    /** Касание/клик мышью по стрелке ‹ (-1) или › (+1). Фокус на пульте не затрагивает. */
    onArrowClick: ((dir: Int) -> Unit)? = null,
) {
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(Tv.Player.ButtonRadius)
    val focused by src.collectIsRemoteFocusedAsState()
    val boxed = label == null
    fun Modifier.arrow(dir: Int): Modifier =
        if (onArrowClick == null) this
        else this.pointerInput(dir) { detectTapGestures { onArrowClick(dir) } }
    val on = PlayerWhite
    val off = on.copy(alpha = 0.33f)
    Row(
        modifier.fillMaxWidth()
            .background(if (boxed) PlayerTv.Row else Color.Transparent, shape)
            .adPlayerFocus(src, shape)
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (ev.key) {
                    Key.DirectionLeft -> onStep(-1, ev.nativeKeyEvent.repeatCount)
                    Key.DirectionRight -> onStep(1, ev.nativeKeyEvent.repeatCount)
                    else -> false
                }
            }
            .clickable(interactionSource = src, indication = null, role = Role.Button) { onClick?.invoke() }
            .padding(horizontal = Tv.Space.Sm, vertical = if (boxed) 10.dp else Tv.Space.Sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (boxed) {
            Text("‹", color = if (canDec) on else off, style = TvText.Body, modifier = Modifier.arrow(-1))
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text(value, color = on, style = TvText.Body, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            Text("›", color = if (canInc) on else off, style = TvText.Body, modifier = Modifier.arrow(1))
        } else {
            Text(label.orEmpty(), color = PlayerMuted, style = TvText.Meta, maxLines = 1, modifier = Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tv.Space.Sm)) {
                Text("‹", color = if (canDec) on else off, style = TvText.Body, modifier = Modifier.arrow(-1))
                Text(value, color = on, style = TvText.Meta, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text("›", color = if (canInc) on else off, style = TvText.Body, modifier = Modifier.arrow(1))
            }
        }
    }
}

/**
 * Строка-переключатель с выключателем справа (Вкл/Выкл субтитров). OK меняет значение, влево — выкл, вправо — вкл.
 * Панель не закрывается. [title] — как заголовок панели (15 semibold).
 */
@Composable
fun ADPlayerToggleRow(
    text: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    title: Boolean = false,
) {
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(Tv.Player.ButtonRadius)
    val focused by src.collectIsRemoteFocusedAsState()
    Row(
        modifier.fillMaxWidth()
            .adPlayerFocus(src, shape)
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (ev.key) {
                    Key.DirectionLeft -> { if (checked) onChange(false); true }
                    Key.DirectionRight -> { if (!checked) onChange(true); true }
                    else -> false
                }
            }
            .clickable(interactionSource = src, indication = null, role = Role.Switch) { onChange(!checked) }
            .padding(horizontal = Tv.Space.Sm, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text, color = PlayerWhite,
            style = if (title) TvText.Body else TvText.Meta, fontWeight = if (title) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1, modifier = Modifier.weight(1f),
        )
        Box(
            Modifier.width(30.dp).height(18.dp)
                .background(if (checked) Color(0xFF3FA35A) else Color(0xFF6B6B6B), CircleShape)
                .padding(Tv.Space.Xxs),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        ) { Box(Modifier.size(13.dp).background(Color.White, CircleShape)) }
    }
}

/**
 * Строка серии очереди: заголовок + подпись («Просмотрено», «Идёт сейчас»), текущая — жирным и с галочкой справа.
 * [onFocused] вызывается при получении фокуса (счётчик «9 / 28» следит за фокусом).
 */
@Composable
fun ADPlayerTwoLineRow(
    title: String,
    subtitle: String?,
    current: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit = {},
) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsRemoteFocusedAsState()
    LaunchedEffect(focused) { if (focused) onFocused() }
    val shape = RoundedCornerShape(Tv.Player.ButtonRadius)
    Row(
        modifier.fillMaxWidth()
            .adPlayerFocus(src, shape)
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
            // Минимальная высота: строка без подписи (непросмотренная серия) не должна быть заметно ниже строки с подписью,
            // иначе список выглядит слипшимся.
            .heightIn(min = 52.dp)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title, color = if (current) PlayerTv.Accent else PlayerWhite, style = TvText.Body,
                fontWeight = if (current) FontWeight.Bold else FontWeight.Normal, maxLines = 1,
            )
            if (subtitle != null) {
                Text(subtitle, color = PlayerMuted, style = TvText.Caption, maxLines = 1)
            }
        }
        if (current) Text("✓", color = PlayerTv.Accent, style = TvText.Meta)
    }
}

/**
 * Карточка «Следующая серия» (конец серии), правый нижний угол над панелью управления.
 * [progress] != null — отсчёт автоперехода (полоса заполняется), кнопка не фокусируется: «OK» обрабатывает плеер.
 * [buttonFocusable] — карточка без таймера: кнопка берёт фокус ([buttonModifier] несёт FocusRequester).
 */
@Composable
fun ADPlayerNextEpisodeCard(
    heading: String,
    title: String,
    buttonText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    progress: Float? = null,
    buttonFocusable: Boolean = false,
    buttonModifier: Modifier = Modifier,
    /** Вторая кнопка под основной (ТВ: «Отмена»). */
    cancelText: String? = null,
    onCancel: () -> Unit = {},
) {
    val shape = RoundedCornerShape(Tv.Player.PopRadius)
    val btnShape = RoundedCornerShape(Tv.Player.ButtonRadius)
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsRemoteFocusedAsState()
    Column(
        modifier.width(Tv.Player.NextWidth).background(PlayerTv.Bg, shape).border(BorderStroke(1.dp, Color(0x24FFFFFF)), shape)
            .padding(horizontal = 13.dp, vertical = 11.dp),
    ) {
        Text(heading, color = PlayerMuted, style = TvText.Caption, maxLines = 1)
        Text(title, color = Color.White, style = TvText.Heading, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(top = 3.dp, bottom = 6.dp))
        if (progress != null) {
            Box(Modifier.fillMaxWidth().height(3.dp).background(Color(0x26FFFFFF), CircleShape)) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).background(AppPalette.greenBright, CircleShape))
            }
            Box(Modifier.height(Tv.Space.Sm))
        }
        Box(
            buttonModifier.fillMaxWidth().height(Tv.Player.ButtonHeight)
                .background(PlayerTv.Active, btnShape)
                .then(
                    if (buttonFocusable) Modifier.adPlayerFocus(src, btnShape)
                        .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
                    else Modifier
                ),
            contentAlignment = Alignment.Center,
        ) { Text(buttonText, color = PlayerWhite, style = TvText.Meta, fontWeight = FontWeight.SemiBold, maxLines = 1) }
        if (cancelText != null) {
            Box(Modifier.height(Tv.Space.Sm))
            ADPlayerButton(modifier = Modifier.fillMaxWidth(), text = cancelText, center = true, onClick = onCancel)
        }
    }
}
