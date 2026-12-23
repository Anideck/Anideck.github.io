package com.techlads.composetv.features.home.hero

import androidx.compose.runtime.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Глобальное состояние фона для всего приложения.
 * Позволяет любому компоненту (например, карусели) менять фоновое изображение.
 */
object BackgroundState {
    private val _url = MutableStateFlow<String?>(null)
    val url: StateFlow<String?> = _url

    fun update(newUrl: String?) {
        _url.value = newUrl
    }
}
