@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.player

import com.techlads.composetv.ui.common.design.TvText
import com.techlads.composetv.data.network.Anime365Hosts
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.techlads.composetv.data.model.StreamFile
import com.techlads.composetv.theme.GreenPrimary

@Composable
fun MomentPlayerScreen(
    momentId: Int,
    momentTitle: String,
    onBackPressed: () -> Unit,
    onVideoReady: (url: String) -> Unit
) {
    BackHandler(onBack = onBackPressed)

    var capturedUrl by remember { mutableStateOf<String?>(null) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = GreenPrimary)
            Spacer(Modifier.height(14.dp))
            Text("Загрузка момента…", color = Color.White, style = TvText.Meta)
        }

        val embedUrl = remember(momentId) { "${Anime365Hosts.siteUrl}/moments/embed/$momentId" }

        VideoUrlInterceptor(
            embedUrl = embedUrl,
            onVideoCaptured = { captured ->
                if (capturedUrl == null) {
                    capturedUrl = captured.url
                    VideoPlayback.streams         = listOf(StreamFile(urls = listOf(captured.url)))
                    VideoPlayback.episodeTitle    = momentTitle.ifBlank { "Момент" }.replace("+", " ")
                    VideoPlayback.seriesTitle     = ""
                    VideoPlayback.queue           = null
                    VideoPlayback.subtitlesVttUrl = null
                    VideoPlayback.headers         = captured.headers
                    VideoPlayback.overrideHeaders = null
                    VideoPlayback.sourceLabel = null
                    VideoPlayback.skipSegments = emptyList()
                    onVideoReady(captured.url)
                }
            },
            onTimeout = onBackPressed
        )
    }
}
