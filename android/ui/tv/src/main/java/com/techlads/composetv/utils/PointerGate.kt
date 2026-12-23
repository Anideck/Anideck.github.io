package com.techlads.composetv.utils

/**
 * Мышь и аэромышь на ТВ отключены: MainActivity глушит события указателя.
 * Исключение: экран входа с веб-страницей, там курсор нужен.
 */
object PointerGate {
    var allow = false
}
