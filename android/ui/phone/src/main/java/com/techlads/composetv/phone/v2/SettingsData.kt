package com.techlads.composetv.phone.v2

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.imageLoader
import com.techlads.composetv.features.favorites.DataStorageViewModel
import com.techlads.composetv.ui.common.AppPalette

/** Раздел «Данные и память»: сколько занимают загрузки и кэши, сеть для загрузок, очистка кэша. По минимуму. */
@Composable
internal fun DataPage(vm: DataStorageViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val s by vm.sizes.collectAsState()
    var mobile by remember { mutableStateOf(vm.allowMobile) }

    PhGroup("Загрузки")
    ColumnCard {
        InfoRow("Скачано", formatSize(s.downloads))
        InfoRow("Свободно на устройстве", formatSize(s.free))
        InfoRow("Папка", s.downloadsPath.substringAfter("/Android/", s.downloadsPath))
    }
    PhCard {
        SwitchRow("Качать по мобильной сети", "Выключено — только по Wi-Fi", mobile) { mobile = it; vm.allowMobile = it }
    }

    PhGroup("Кэш")
    ColumnCard {
        InfoRow("Данные аниме", formatSize(s.animeCache))
        InfoRow("Картинки", formatSize(s.images))
        ActionRow("Очистить кэш", "Скачанное и данные для офлайна не затрагиваются", "Очистить") {
            vm.clearAnimeCache()
            context.imageLoader.diskCache?.clear()
            context.imageLoader.memoryCache?.clear()
            vm.refresh()
        }
    }

    PhGroup("Для офлайна")
    PhCard { InfoRow("Снимки тайтлов и списков", formatSize(s.offlineSnapshots)) }
}

@Composable
private fun InfoRow(title: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(Ph.Md), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = AppPalette.textPrimary, style = PhText.Body, modifier = Modifier.padding(end = Ph.Md))
        Text(
            value, color = AppPalette.textSecondary, style = PhText.Body, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).widthIn(min = 0.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End,
        )
    }
}

/** PhCard — это Box: несколько строк в нём накладываются друг на друга. Для карточки из нескольких строк кладём их в Column. */
@Composable
private fun ColumnCard(content: @Composable ColumnScope.() -> Unit) = PhCard { Column(Modifier.fillMaxWidth()) { content() } }
