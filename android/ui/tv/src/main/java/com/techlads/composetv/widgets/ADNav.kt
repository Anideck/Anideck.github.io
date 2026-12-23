package com.techlads.composetv.widgets

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.tv.foundation.lazy.grid.TvLazyGridState
import androidx.tv.foundation.lazy.list.TvLazyListState
import com.techlads.composetv.ui.common.design.AD
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * Кусок 3: навигация. Общие кирпичики для экранов разделов (главная, каталог, мой список, история, поиск, настройки).
 *  • SectionNav        — куда ведут «Вправо» из бокового меню и повторное OK на активном пункте.
 *  • TabAutoSwitch     — вкладки с автопереключением: отметка сразу, содержимое через TAB_SWITCH_DELAY_MS.
 *  • rememberTabFade   — проявление нового содержимого за MOTION_TAB_MS (без сдвигов, без второго набора в сетке).
 *  • animateToStart    — прокрутка к началу за MOTION_SCROLL_Y_MS.
 *  • ExitBackGuard     — двойной «Назад» для выхода из приложения.
 */

// ── Цели навигации раздела ─────────────────────────────────────────────────────

/**
 * Экран активного раздела регистрирует здесь две вещи: как поставить фокус на «вход» раздела
 * (активная вкладка / сортировка / первый элемент / строка поиска / активный раздел настроек)
 * и как вернуться наверх (прокрутка к началу и фокус на шапку).
 * Регистрация привязана к владельцу: при смене разделов уходящий экран не затирает запись пришедшего.
 */
@Stable
class SectionNav {
    private var owner: Any? = null
    private var enter: (() -> Unit)? = null
    private var top: (suspend () -> Unit)? = null
    private var back: (() -> Boolean)? = null

    fun register(owner: Any, enter: () -> Unit, top: suspend () -> Unit, back: (() -> Boolean)? = null) {
        this.owner = owner
        this.enter = enter
        this.top = top
        this.back = back
    }

    fun unregister(owner: Any) {
        if (this.owner === owner) {
            this.owner = null
            enter = null
            top = null
            back = null
        }
    }

    /**
     * «Назад» с фокусом в содержимом раздела: раздел может забрать его себе (поиск: сначала закрыть клавиатуру).
     * true — Back обработан, дальше по цепочке (в меню) не идём.
     */
    fun handleBack(): Boolean = back?.invoke() ?: false

    /** «Вправо» из меню. false — раздел входа не зарегистрировал, фокус двигается как обычно. */
    fun focusEntry(): Boolean {
        val e = enter ?: return false
        e()
        return true
    }

    /** Повторное OK на активном пункте меню: наверх и на шапку. */
    suspend fun scrollTopAndFocus(): Boolean {
        val t = top ?: return false
        t()
        return true
    }
}

val LocalSectionNav = staticCompositionLocalOf<SectionNav?> { null }

/** Вызывается экраном раздела. [enter] и [top] читаются в момент вызова, поэтому могут захватывать свежее состояние. */
@Composable
fun RegisterSection(enter: () -> Unit, top: suspend () -> Unit, onBack: (() -> Boolean)? = null) {
    val nav = LocalSectionNav.current ?: return
    val enterNow by rememberUpdatedState(enter)
    val topNow by rememberUpdatedState(top)
    val backNow by rememberUpdatedState(onBack)
    val owner = remember { Any() }
    DisposableEffect(nav) {
        nav.register(owner, { enterNow() }, { topNow() }, { backNow?.invoke() ?: false })
        onDispose { nav.unregister(owner) }
    }
}

// ── Вкладки с автопереключением ───────────────────────────────────────────────

/**
 * [mark] — отмеченная вкладка (стиль «выбрано»): меняется сразу, как только на вкладку пришёл фокус.
 * [content] — вкладка, чьё содержимое показано: меняется через [delayMs] после последней смены фокуса;
 * если фокус ушёл на другую вкладку раньше, прежняя смена отменяется и не стартует.
 */
@Stable
class TabAutoSwitch<T : Any>(
    initialMark: T,
    initialContent: T,
    private val scope: CoroutineScope,
    private val delayMs: Long = AD.TAB_SWITCH_DELAY_MS.toLong(),
) {
    var mark: T by mutableStateOf(initialMark)
        private set
    var content: T by mutableStateOf(initialContent)
        private set
    private var job: Job? = null

    /** Фокус пришёл на вкладку [id]. */
    fun onFocus(id: T) {
        mark = id
        job?.cancel()
        job = null
        if (id == content) return
        job = scope.launch {
            delay(delayMs)
            content = id
            job = null
        }
    }

    /** true — отмеченная вкладка ещё не успела сменить содержимое. */
    val pending: Boolean get() = mark != content

    /** Применить отмеченную вкладку немедленно (уходим с вкладок вниз, не дожидаясь задержки). */
    fun commit() {
        job?.cancel()
        job = null
        content = mark
    }

    /** Выбрать вкладку немедленно: возврат на экран, OK на вкладке. */
    fun set(id: T) {
        job?.cancel()
        job = null
        mark = id
        content = id
    }
}

/** Состояние переживает уход на глубокий экран и возврат (вкладка остаётся той же). */
@Composable
fun <T : Any> rememberTabAutoSwitch(initial: T, toKey: (T) -> String, fromKey: (String) -> T?): TabAutoSwitch<T> {
    val scope = rememberCoroutineScope()
    return rememberSaveable(
        saver = Saver(
            save = { listOf(toKey(it.mark), toKey(it.content)) },
            restore = { l -> TabAutoSwitch(fromKey(l[0]) ?: initial, fromKey(l[1]) ?: initial, scope) },
        )
    ) { TabAutoSwitch(initial, initial, scope) }
}

/**
 * Проявление содержимого при смене [key] за MOTION_TAB_MS. На первом показе экрана не анимируется.
 * Старый набор уходит сразу, новый проявляется: двух наборов одновременно в ленивой сетке нет.
 */
@Composable
fun rememberTabFade(key: Any?): Animatable<Float, AnimationVector1D> {
    val first = remember { booleanArrayOf(true) }
    val fade = remember(key) { Animatable(if (first[0]) 1f else 0f).also { first[0] = false } }
    LaunchedEffect(fade) {
        if (fade.value < 1f) fade.animateTo(1f, tween(AD.MOTION_TAB_MS, easing = LinearOutSlowInEasing))
    }
    return fade
}

fun Modifier.tabFade(fade: Animatable<Float, AnimationVector1D>): Modifier =
    this.graphicsLayer { alpha = fade.value }

// ── Прокрутка к началу ────────────────────────────────────────────────────────

private fun startSpec() = tween<Float>(AD.MOTION_SCROLL_Y_MS, easing = LinearOutSlowInEasing)

/**
 * К началу за MOTION_SCROLL_Y_MS (ease-out). Рядом с началом доезжаем ровно на нужное расстояние;
 * если ушли далеко, сначала без анимации встаём на один экран ниже начала и доезжаем оттуда.
 * Новая прокрутка перехватывает прежнюю, очереди нет.
 */
suspend fun TvLazyGridState.animateToStart() {
    if (firstVisibleItemIndex == 0) {
        if (firstVisibleItemScrollOffset > 0) animateScrollBy(-firstVisibleItemScrollOffset.toFloat(), startSpec())
        return
    }
    val screen = layoutInfo.viewportSize.height
    scrollToItem(0, screen)
    animateScrollBy(-screen.toFloat(), startSpec())
}

suspend fun TvLazyListState.animateToStart() {
    if (firstVisibleItemIndex == 0) {
        if (firstVisibleItemScrollOffset > 0) animateScrollBy(-firstVisibleItemScrollOffset.toFloat(), startSpec())
        return
    }
    val screen = layoutInfo.viewportSize.height
    scrollToItem(0, screen)
    animateScrollBy(-screen.toFloat(), startSpec())
}

// ── Выход из приложения двойным «Назад» ───────────────────────────────────────

/**
 * Первое «Назад» на главной в меню показывает подсказку, второе в течение BACK_EXIT_WINDOW_MS выходит.
 * Если подождать дольше, снова подсказка. Заменяет окно подтверждения выхода.
 */
object ExitBackGuard {
    private var lastBackAt = 0L
    private var toast: Toast? = null

    fun onBack(context: Context) {
        val now = SystemClock.elapsedRealtime()
        if (lastBackAt != 0L && now - lastBackAt <= AD.BACK_EXIT_WINDOW_MS) {
            lastBackAt = 0L
            toast?.cancel()
            context.findActivity()?.finish()
            return
        }
        lastBackAt = now
        toast?.cancel()
        toast = Toast.makeText(context.applicationContext, "Нажмите «Назад» ещё раз для выхода", Toast.LENGTH_SHORT)
            .also { it.show() }
    }

    private fun Context.findActivity(): Activity? {
        var c: Context = this
        while (c is ContextWrapper) {
            if (c is Activity) return c
            c = c.baseContext
        }
        return null
    }
}
