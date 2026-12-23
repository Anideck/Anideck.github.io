package com.techlads.composetv.phone.ui.screens

import com.techlads.composetv.data.network.Anime365Hosts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techlads.composetv.data.model.StreamFile
import com.techlads.composetv.features.player.VideoPlayback
import com.techlads.composetv.phone.player.PhoneVideoUrlInterceptor
import com.techlads.composetv.phone.theme.PhoneGreen

@Composable
fun PhoneMomentPlayerScreen(
    momentId: Int,
    momentTitle: String,
    onBack: () -> Unit,
    onVideoReady: (url: String) -> Unit
) {
    BackHandler(onBack = onBack)

    var capturedUrl by remember { mutableStateOf<String?>(null) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = PhoneGreen)
            Spacer(Modifier.height(14.dp))
            Text("Загрузка момента…", color = Color.White, fontSize = 14.sp)
        }

        val embedUrl = remember(momentId) { "${Anime365Hosts.siteUrl}/moments/embed/$momentId" }

        PhoneVideoUrlInterceptor(
            embedUrl = embedUrl,
            onVideoCaptured = { captured ->
                if (capturedUrl == null) {
                    capturedUrl = captured.url
                    VideoPlayback.streams         = listOf(StreamFile(urls = listOf(captured.url)))
                    VideoPlayback.episodeTitle    = momentTitle.ifBlank { "Момент" }.replace("+", " ")
                    VideoPlayback.seriesTitle     = ""
                    VideoPlayback.subtitlesVttUrl = null
                    VideoPlayback.headers         = captured.headers
                    VideoPlayback.overrideHeaders = null
                    VideoPlayback.sourceLabel = null
                    VideoPlayback.skipSegments = emptyList()
                    VideoPlayback.translations    = null   // у момента озвучки нет (раньше сбрасывалось в onDispose плеера)
                    onVideoReady(captured.url)
                }
            },
            onTimeout = onBack
        )
    }
}
