@file:OptIn(ExperimentalComposeUiApi::class)

package com.techlads.composetv.widgets

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.currentCompositionLocalContext
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import com.techlads.composetv.ui.common.design.AD
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/*
 * Единый каркас выезжающих панелей и диалогов (кусок 2).
 *
 *  • ADPanel  — панель: выезжает от правого края (160 мс, с проявлением), закрывается за 120 мс.
 *               Размер и позицию задаёт вызывающий (modifier), ширины и отступы остаются прежними.
 *  • ADDialog — диалог по центру: проявление + масштаб 0.96 → 1 за 160 мс. Рисуется в дереве композиции
 *               через ADOverlayHost (корень приложения), а не отдельным окном Dialog().
 *
 * Общие правила: Back закрывает только верхнее окно (BackHandler регистрируется при открытии, поэтому
 * дочернее окно перехватывает Back раньше родителя); при открытии фокус на элементе с adInitialFocus()
 * (выбранное значение), иначе на первой строке; при закрытии фокус возвращается на ADOpener.
 * Анимируется только само окно (прозрачность/сдвиг/масштаб): затемнение фона и видео не анимируются.
 */

/** Кнопка/элемент, открывающий окно: хранит FocusRequester для возврата фокуса после закрытия. */
@Stable
class ADOpener internal constructor(private val scope: CoroutineScope) {
    val requester = FocusRequester()

    /** Вернуть фокус на открыватель (через кадр, когда окно уже ушло из композиции). Элемента нет — молча ничего. */
    fun restoreFocus() {
        scope.launch {
            withFrameNanos { }
            runCatching { requester.requestFocus() }
        }
    }
}

@Composable
fun rememberADOpener(): ADOpener {
    val scope = rememberCoroutineScope()
    return remember { ADOpener(scope) }
}

/** Привязать открыватель к элементу. */
fun Modifier.adOpener(opener: ADOpener?): Modifier =
    if (opener == null) this else this.focusRequester(opener.requester)

/** Внутренности окна, доступные содержимому. */
@Stable
class ADWindowScope internal constructor(
    /** Элемент, на который встаёт фокус при открытии (выбранное значение). */
    val initial: FocusRequester,
    internal val frame: FocusRequester,
)

val LocalADWindow = compositionLocalOf<ADWindowScope?> { null }

/** Пометить строку как стартовую (выбранное значение). Без неё фокус встанет на первую строку. */
@Composable
fun Modifier.adInitialFocus(enabled: Boolean = true): Modifier {
    val w = LocalADWindow.current
    return if (w != null && enabled) this.focusRequester(w.initial) else this
}

// ── Фокус ──────────────────────────────────────────────────────────────────────

/**
 * Запирает фокус в окне: влево/вправо/вверх (и Next/Previous) наружу не уходят. Вниз — [exitDown]
 * (плеер: на кнопку-открыватель), иначе тоже заперто. Программный requestFocus (Enter) и Exit не блокируются,
 * поэтому возврат фокуса на открыватель работает, пока окно ещё в композиции.
 */
private fun Modifier.adFocusTrap(exitDown: FocusRequester?): Modifier =
    this.focusProperties {
        exit = { dir ->
            when (dir) {
                FocusDirection.Down -> exitDown ?: FocusRequester.Cancel
                FocusDirection.Up, FocusDirection.Left, FocusDirection.Right,
                FocusDirection.Next, FocusDirection.Previous -> FocusRequester.Cancel
                else -> FocusRequester.Default
            }
        }
    }.focusGroup()

/** Стартовый фокус: выбранное значение, иначе первая строка. Строки ленивые, поэтому пробуем по кадрам. */
private suspend fun requestEntryFocus(w: ADWindowScope) {
    repeat(3) {
        withFrameNanos { }
        if (runCatching { w.initial.requestFocus() }.isSuccess) return
    }
    repeat(8) {
        if (runCatching { w.frame.requestFocus() }.isSuccess) return
        withFrameNanos { }
    }
}

private fun Modifier.swallowTouches(): Modifier = this.pointerInput(Unit) { detectTapGestures { } }

/** Клик мышью по затемнению вне окна закрывает окно (на пульте это Back). */
private fun Modifier.tapToDismiss(onDismiss: () -> Unit): Modifier {
    return this.pointerInput(Unit) { detectTapGestures { onDismiss() } }
}

// ── Панель ─────────────────────────────────────────────────────────────────────

/**
 * Выезжающая панель. Вызывать внутри Box экрана (modifier обычно содержит align/padding/size).
 *
 * @param visible открыта ли панель; при false содержимое остаётся в композиции на время закрытия (120 мс).
 * @param opener кнопка-открыватель: после закрытия фокус возвращается на неё.
 * @param restoreFocusOnClose false — не возвращать фокус (плеер: переключение на другую панель, фокус уже на нижней панели).
 * @param exitDownTo плеер: куда уходит фокус вниз с последней строки.
 * @param scrim затемнение фона (не анимируется); Transparent — без затемнения (плеер).
 */
@Composable
fun ADPanel(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    opener: ADOpener? = null,
    restoreFocusOnClose: Boolean = true,
    exitDownTo: ADOpener? = null,
    scrim: Color = Color.Black.copy(alpha = 0.45f),
    /** false — «предпросмотр»: панель показана, но фокус остаётся где был (боковая рейка), Back не перехватывается. */
    takeFocus: Boolean = true,
    /** Внешний requester рамки панели: requestFocus() на нём переводит фокус внутрь открытой панели. */
    frameRequester: FocusRequester? = null,
    /** false — без выезда (плеер): быстрое проявление на месте, закрытие мгновенное, чтобы окна не накладывались. */
    slide: Boolean = true,
    content: @Composable () -> Unit,
) {
    val window = remember { ADWindowScope(FocusRequester(), frameRequester ?: FocusRequester()) }
    val currentOpener by rememberUpdatedState(opener)
    val restore by rememberUpdatedState(restoreFocusOnClose)
    var wasVisible by remember { mutableStateOf(false) }

    LaunchedEffect(visible, takeFocus) {
        if (visible) {
            wasVisible = true
            if (takeFocus) requestEntryFocus(window)
        } else if (wasVisible) {
            wasVisible = false
            if (restore) currentOpener?.restoreFocus()
        }
    }

    if (visible) {
        if (scrim != Color.Transparent) {
            val dismissNow by rememberUpdatedState(onDismiss)
            Box(Modifier.fillMaxSize().background(scrim).let { if (takeFocus) it.tapToDismiss { dismissNow() } else it.swallowTouches() })
        }
        // Регистрируется при открытии → приоритет выше, чем у обработчиков экрана под панелью.
        if (takeFocus) BackHandler(onBack = onDismiss)
    }

    val easing = LinearOutSlowInEasing
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (!slide) fadeIn(tween(AD.MOTION_POPUP_OUT_MS))
            else slideInHorizontally(tween(AD.MOTION_POPUP_IN_MS, easing = easing)) { it } +
                fadeIn(tween(AD.MOTION_POPUP_IN_MS, easing = easing)),
        exit = if (!slide) ExitTransition.None
            else slideOutHorizontally(tween(AD.MOTION_POPUP_OUT_MS, easing = easing)) { it } +
                fadeOut(tween(AD.MOTION_POPUP_OUT_MS, easing = easing)),
    ) {
        CompositionLocalProvider(LocalADWindow provides window) {
            Box(Modifier.focusRequester(window.frame).adFocusTrap(exitDownTo?.requester)) { content() }
        }
    }
}

// ── Диалог ─────────────────────────────────────────────────────────────────────

internal class ADOverlayEntry {
    var content: @Composable () -> Unit by mutableStateOf({})
}

@Stable
class ADOverlayHost internal constructor() {
    internal val entries = mutableStateListOf<ADOverlayEntry>()
}

val LocalADOverlayHost = staticCompositionLocalOf<ADOverlayHost?> { null }

/**
 * Корень оверлеев: диалоги из любого места дерева рисуются здесь поверх всего приложения (в том числе поверх
 * боковой рейки), оставаясь в той же композиции. Ставится один раз над навигацией.
 */
@Composable
fun ADOverlayHost(content: @Composable () -> Unit) {
    val host = remember { ADOverlayHost() }
    CompositionLocalProvider(LocalADOverlayHost provides host) {
        Box(Modifier.fillMaxSize()) {
            content()
            host.entries.forEach { e -> key(e) { e.content() } }
        }
    }
}

/**
 * Диалог по центру. Вызывать как `if (open) ADDialog(...)`: пока вызов в композиции — диалог открыт.
 * Содержимое (карточка) центрируется; для полноэкранного содержимого (галерея) задайте fillMaxSize.
 * Два независимых диалога сразу не открываются; диалог-выбор поверх диалога (дочерний) — допустим:
 * Back закроет только верхний, а фокус вернётся на [opener] в родителе.
 */
@Composable
fun ADDialog(
    onDismiss: () -> Unit,
    opener: ADOpener? = null,
    scrim: Color = Color.Black.copy(alpha = 0.6f),
    content: @Composable BoxScope.() -> Unit,
) {
    val host = LocalADOverlayHost.current
    val locals = currentCompositionLocalContext
    val currentDismiss by rememberUpdatedState(onDismiss)
    val currentContent by rememberUpdatedState(content)
    val currentOpener by rememberUpdatedState(opener)

    val frame: @Composable () -> Unit = {
        ADDialogFrame(onDismiss = { currentDismiss() }, scrim = scrim) { currentContent() }
    }
    if (host == null) {
        frame()
        return
    }
    val entry = remember { ADOverlayEntry() }
    SideEffect { entry.content = { CompositionLocalProvider(locals) { frame() } } }
    DisposableEffect(entry) {
        host.entries.add(entry)
        onDispose {
            host.entries.remove(entry)
            currentOpener?.restoreFocus()
        }
    }
}

/**
 * Окно часто открывается долгим нажатием OK: кнопка ещё зажата, а фокус уже на первой строке окна, и её отпускание
 * нажимало эту строку («Отметить просмотренной») и сразу закрывало меню. Поэтому OK/Enter доходят до содержимого
 * только после нового нажатия, начатого уже в окне: повторы и отпускание прежнего нажатия съедаются.
 */
@Composable
private fun Modifier.ignoreHeldOk(): Modifier {
    val downSeen = remember { booleanArrayOf(false) }
    return onPreviewKeyEvent { event ->
        val k = event.nativeKeyEvent
        when (k.keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_BUTTON_A -> {
                if (k.action == KeyEvent.ACTION_DOWN && k.repeatCount == 0) downSeen[0] = true
                !downSeen[0]
            }
            else -> false
        }
    }
}

@Composable
private fun ADDialogFrame(onDismiss: () -> Unit, scrim: Color, content: @Composable BoxScope.() -> Unit) {
    val window = remember { ADWindowScope(FocusRequester(), FocusRequester()) }
    LaunchedEffect(Unit) { requestEntryFocus(window) }
    BackHandler(onBack = onDismiss)

    Box(Modifier.fillMaxSize()) {
        // Затемнение не анимируется.
        Box(Modifier.fillMaxSize().background(scrim).tapToDismiss(onDismiss))
        val state = remember { MutableTransitionState(false).apply { targetState = true } }
        val easing = LinearOutSlowInEasing
        AnimatedVisibility(
            visibleState = state,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(AD.MOTION_DIALOG_IN_MS, easing = easing)) +
                scaleIn(tween(AD.MOTION_DIALOG_IN_MS, easing = easing), initialScale = AD.MOTION_DIALOG_SCALE_FROM),
            exit = ExitTransition.None,
        ) {
            CompositionLocalProvider(LocalADWindow provides window) {
                Box(
                    Modifier.fillMaxSize().ignoreHeldOk().focusRequester(window.frame).adFocusTrap(null),
                    contentAlignment = androidx.compose.ui.Alignment.Center,
                    content = content,
                )
            }
        }
    }
}
