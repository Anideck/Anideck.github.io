package com.techlads.composetv.phone.v2

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.techlads.composetv.data.download.DlStatus
import com.techlads.composetv.features.favorites.DownloadsViewModel
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.ui.common.design.ADDownloadState

/** Состояния скачивания серий открытого тайтла (номер серии → состояние). Раздаётся карточке, читают плитки серий. */
internal val LocalDownloadStates = compositionLocalOf<Map<Int, ADDownloadState>> { emptyMap() }

@Composable
internal fun rememberDownloadStates(shikimoriId: Int): Map<Int, ADDownloadState> {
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

/** Значок состояния загрузки на плитке серии: на устройстве, качается, в очереди, ошибка. */
@Composable
internal fun DownloadBadge(state: ADDownloadState, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    if (state == ADDownloadState.NONE) return
    val icon = when (state) {
        ADDownloadState.DONE -> Icons.Outlined.Storage
        ADDownloadState.RUNNING -> Icons.Outlined.Sync
        ADDownloadState.QUEUED -> Icons.Outlined.Schedule
        else -> Icons.Outlined.ErrorOutline
    }
    val bg = when (state) {
        ADDownloadState.DONE -> AppPalette.greenPrimary
        ADDownloadState.ERROR -> Color(0xFFB3261E)
        else -> Color(0x99000000)
    }
    Box(modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.65f))
    }
}
