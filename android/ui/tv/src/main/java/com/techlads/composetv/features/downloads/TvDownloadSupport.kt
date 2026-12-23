package com.techlads.composetv.features.downloads

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.techlads.composetv.data.download.DlStatus
import com.techlads.composetv.features.favorites.DownloadsViewModel
import com.techlads.composetv.ui.common.design.ADDownloadState
import java.util.Locale

/** Размер в «ГБ/МБ/КБ» с запятой, как в макете: «4,5 ГБ», «21 ГБ» (от 10 ГБ дробной части нет). */
fun formatBytes(bytes: Long): String {
    val ru = Locale("ru")
    return when {
        bytes >= 10L shl 30 -> String.format(ru, "%d ГБ", bytes shr 30)
        bytes >= 1L shl 30 -> String.format(ru, "%.1f ГБ", bytes / (1L shl 30).toDouble())
        bytes >= 1L shl 20 -> String.format(ru, "%d МБ", bytes shr 20)
        else -> String.format(ru, "%d КБ", bytes shr 10)
    }
}

/** «1 серия», «2 серии», «5 серий». */
fun episodesWord(n: Int): String {
    val m10 = n % 10
    val m100 = n % 100
    val w = if (m10 == 1 && m100 != 11) "серия" else if (m10 in 2..4 && m100 !in 12..14) "серии" else "серий"
    return "$n $w"
}

/** Ниже этого свободного места окно «Скачать» предупреждает: серия весит сотни мегабайт, а на ТВ-боксах памяти мало. */
const val LOW_SPACE_BYTES = 2L shl 30

/**
 * Состояния скачивания серий открытого тайтла (номер серии → состояние) для значков на плитках.
 * ViewModel берётся из Activity: она общая с вкладкой «Скачано», поэтому очередь не перечитывается заново.
 */
@Composable
fun rememberTvDownloadStates(shikimoriId: Int): Map<Int, ADDownloadState> {
    val vm: DownloadsViewModel = hiltViewModel(LocalContext.current as ComponentActivity)
    val flow = remember(shikimoriId) { vm.statesFor(shikimoriId) }
    val raw = flow.collectAsState(emptyMap()).value
    return remember(raw) {
        raw.mapValues { (_, s) ->
            when (s) {
                DlStatus.DONE -> ADDownloadState.DONE
                DlStatus.RUNNING -> ADDownloadState.RUNNING
                DlStatus.QUEUED -> ADDownloadState.QUEUED
                else -> ADDownloadState.ERROR
            }
        }
    }
}
