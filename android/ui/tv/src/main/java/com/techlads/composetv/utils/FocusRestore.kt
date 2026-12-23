package com.techlads.composetv.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import android.view.KeyEvent
import kotlinx.coroutines.delay

/**
 * Запоминает, с какой карточки пользователь ушёл на экран деталей, чтобы при возврате
 * вернуть фокус на неё же.
 *
 * Зачем: при уходе на детали экран списка уничтожается, а при возврате создаётся заново
 * без единого сфокусированного элемента. Система отдаёт фокус только после первого нажатия
 * стрелки — и то на первый попавшийся элемент (начало списка или верхнее меню).
 *
 * Как пользоваться:
 *  1. при клике на карточку: FocusMemory.save(экран, секция, id карточки);
 *  2. в экране: val restore = rememberFocusRestore(экран);
 *  3. на карточке: Modifier.focusRestoreTarget(card.id == restore.targetIn(секция), restore);
 *  4. ряд/сетка с карточками подскролливается к нужному элементу сам (см. экраны).
 *
 * Фокус возвращается ТОЛЬКО если пользователь вернулся с экрана деталей. Обычное
 * переключение вкладок верхнего меню запись не создаёт, поэтому фокус там не перехватывается.
 */
object FocusMemory {
    private val saved = HashMap<String, Pair<String, Int>>()

    /** [screen] — экран ("home", "catalog", "favorites"), [section] — ряд/секция на нём, [itemId] — id карточки. */
    fun save(screen: String, section: String, itemId: Int) {
        saved[screen] = section to itemId
    }

    /** Забирает запись один раз: повторное создание экрана фокус уже не трогает. */
    internal fun take(screen: String): Pair<String, Int>? = saved.remove(screen)

    /** Сбрасывает всё — для переходов, после которых возвращаться «на то же место» нельзя. */
    fun clearAll() {
        saved.clear()
    }
}

/**
 * Холодный старт: один раз за запуск процесса главная сама выделяет первую карточку (зелёная рамка),
 * чтобы не приходилось жать стрелку, чтобы фокус вообще появился. Дальше (переключение вкладок
 * верхнего меню, возврат на главную) фокус не перехватывается: вкладки не должны «залипать».
 */
object ColdStartFocus {
    /** true — на этом запуске приложения первую карточку ещё не выделяли. */
    @Volatile
    var pending: Boolean = true

    /** true — пользователь сам нажал кнопку пульта: дальше фокус ведёт он, автофокус не вмешивается. */
    @Volatile
    var cancelled: Boolean = false

    /** Новый запуск приложения (вместе со сбросом заставки): процесс мог пережить прошлый выход. */
    fun reset() {
        pending = true
        cancelled = false
    }

    /** Вызывается из Activity на каждое нажатие. Громкость/медиа-кнопки не считаются: фокус они не двигают. */
    fun onUserKey(keyCode: Int) {
        if (keyCode in NAV_KEYS) cancelled = true
    }

    private val NAV_KEYS = setOf(
        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_BUTTON_A,
        KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_TAB, KeyEvent.KEYCODE_MENU,
    )
}

/** Состояние возврата фокуса для одного экрана. */
class FocusRestore internal constructor(initialSection: String?, initialItemId: Int?) {

    var section: String? by mutableStateOf(initialSection)
        private set

    var itemId: Int? by mutableStateOf(initialItemId)
        private set

    /** true — восстанавливать нечего или уже восстановили. */
    var done: Boolean by mutableStateOf(initialSection == null || initialItemId == null)
        private set

    /** true — упорный режим холодного старта: без лимита попыток и 6-секундного срока, см. focusRestoreTarget. */
    var persistent: Boolean = false
        private set

    private var startedAt = System.currentTimeMillis()

    /** id карточки, на которую надо вернуть фокус, если она лежит в секции [sectionKey]. */
    fun targetIn(sectionKey: String): Int? = if (sectionKey == section) itemId else null

    /** Запросить возврат фокуса на конкретную карточку (например, после смены статуса). */
    fun request(section: String, itemId: Int, persistent: Boolean = false) {
        this.section = section
        this.itemId = itemId
        this.persistent = persistent
        startedAt = System.currentTimeMillis()
        done = false
    }

    fun finish() {
        done = true
    }

    /** Если данные грузились слишком долго, фокус уже мог уйти в другое место — не перехватываем. */
    internal fun isExpired(): Boolean = System.currentTimeMillis() - startedAt > EXPIRE_MS

    private companion object {
        const val EXPIRE_MS = 6_000L
    }
}

private const val PERSISTENT_MAX_MS = 30_000L
private const val PERSISTENT_GUARD_MS = 1_500L

@Composable
fun rememberFocusRestore(screen: String): FocusRestore = remember {
    val saved = FocusMemory.take(screen)
    FocusRestore(saved?.first, saved?.second)
}

/**
 * Вешается на карточку. Если карточка — та самая, на которую надо вернуть фокус, пробует
 * поставить его на неё (с повторами: карточка может быть ещё не размещена на экране).
 */
@Composable
fun Modifier.focusRestoreTarget(isTarget: Boolean, restore: FocusRestore): Modifier {
    if (!isTarget) return this

    val requester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    val pending = !restore.done

    LaunchedEffect(pending) {
        if (!pending) return@LaunchedEffect
        if (restore.persistent) {
            // Холодный старт. Слабая приставка может отрисовывать главную секунды, а система ещё и сама
            // раздаёт начальный фокус (верхнему меню) — поэтому лимита в 40 попыток и 6 секунд тут нет:
            // повторяем, пока фокус реально не окажется на карточке, и прерываемся, только если
            // пользователь сам нажал кнопку (ColdStartFocus.cancelled). 30 с — страховка от вечного цикла.
            val deadline = System.currentTimeMillis() + PERSISTENT_MAX_MS
            while (!focused && !ColdStartFocus.cancelled && System.currentTimeMillis() < deadline) {
                try {
                    requester.requestFocus()
                } catch (_: Exception) {
                    // FocusRequester ещё не прикреплён к размещённому элементу — повторим
                }
                delay(100)
            }
            // Фокус получили. Ещё ~1.5 с сторожим: начальный фокус от системы мог прийти уже ПОСЛЕ нас и
            // увести его на верхнее меню — тогда возвращаем (если пользователь сам не нажимал кнопок).
            if (focused) {
                val guardUntil = System.currentTimeMillis() + PERSISTENT_GUARD_MS
                while (System.currentTimeMillis() < guardUntil && !ColdStartFocus.cancelled) {
                    if (!focused) {
                        try {
                            requester.requestFocus()
                        } catch (_: Exception) {
                        }
                    }
                    delay(100)
                }
            }
        } else {
            var attempts = 0
            while (!focused && attempts < 40 && !restore.isExpired()) {
                try {
                    requester.requestFocus()
                } catch (_: Exception) {
                    // FocusRequester ещё не прикреплён к размещённому элементу — повторим
                }
                delay(50)
                attempts++
            }
        }
        restore.finish()
    }

    return this
        .focusRequester(requester)
        .onFocusChanged { focused = it.hasFocus }
}
