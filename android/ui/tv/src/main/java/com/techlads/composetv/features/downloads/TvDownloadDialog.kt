@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.downloads

import android.content.Context
import android.net.ConnectivityManager
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.techlads.composetv.data.download.StorageInfo
import com.techlads.composetv.data.model.EpisodeWithTranslations
import com.techlads.composetv.features.details.CardDubList
import com.techlads.composetv.features.episodes.DownloadWindowViewModel
import com.techlads.composetv.features.player.TranslationChoice
import com.techlads.composetv.sources.model.SourceEpisode
import com.techlads.composetv.sources.model.SourceId
import com.techlads.composetv.sources.model.SourceSeries
import com.techlads.composetv.sources.model.SourceVariant
import com.techlads.composetv.theme.AppTextHint
import com.techlads.composetv.theme.AppTextSecondary
import com.techlads.composetv.theme.GreenPrimary
import com.techlads.composetv.theme.RedDestructive
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import com.techlads.composetv.widgets.ADDialog
import com.techlads.composetv.widgets.ADDialogButton
import com.techlads.composetv.widgets.ADDialogCard
import com.techlads.composetv.widgets.ADDialogRow
import com.techlads.composetv.widgets.ADOpener
import kotlinx.coroutines.launch

/** Всё, что окну загрузки нужно от карточки тайтла: режим, источник и способы получить озвучки. */
class TvDownloadHost(
    val shikimoriId: Int,
    val title: String,
    val posterUrl: String?,
    val freeMode: Boolean,
    val source: SourceId?,
    val series: SourceSeries?,
    val sourceEpisodes: List<SourceEpisode>,
    val loadChoices: suspend (EpisodeWithTranslations) -> List<TranslationChoice>?,
    val currentChoiceId: (List<TranslationChoice>) -> Int,
)

private val Qualities = listOf<Int?>(null, 1080, 720, 480)

private fun qualityLabel(q: Int?) = q?.let { "${it}p" } ?: "Лучшее"

/**
 * Окно «Скачать серию» под пульт. Та же логика, что у телефонного DownloadSheet (общая DownloadWindowViewModel),
 * но без касаний: строки озвучек как в окне «Озвучка и субтитры» карточки, качество переключается по OK по кругу.
 * Озвучку выбирает зритель, молча её не подменяем: скачанное потом не исправить без сети.
 * Под заголовком — сколько места занято загрузками и сколько свободно: решить до старта, а не после ошибки.
 */
@Composable
fun TvDownloadDialog(
    episodes: List<EpisodeWithTranslations>,
    host: TvDownloadHost,
    onDismiss: () -> Unit,
    opener: ADOpener? = null,
    vm: DownloadWindowViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val first = episodes.first()

    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var choices by remember { mutableStateOf<List<TranslationChoice>>(emptyList()) }
    var variants by remember { mutableStateOf<List<SourceVariant>>(emptyList()) }
    var currentId by remember { mutableStateOf(-1) }
    var pickedId by remember { mutableStateOf(-1) }
    var pickedVariant by remember { mutableStateOf<String?>(null) }
    var quality by remember { mutableStateOf<Int?>(null) }
    var allowMobile by remember { mutableStateOf(vm.allowMobile) }
    var storage by remember { mutableStateOf<StorageInfo?>(null) }
    var busy by remember { mutableStateOf(false) }
    val metered = remember { isMetered(context) }

    LaunchedEffect(Unit) { storage = vm.storage() }

    LaunchedEffect(first.episodeId) {
        if (host.freeMode) {
            val src = host.source
            val ser = host.series
            val srcEp = host.sourceEpisodes.firstOrNull { it.number == first.number }
            variants = if (src != null && ser != null && srcEp != null) vm.freeVariants(src, ser, srcEp.sourceNumber) else emptyList()
            failed = false
        } else {
            val list = host.loadChoices(first)
            if (list == null) failed = true else {
                choices = list
                val cur = host.currentChoiceId(list)
                currentId = cur
                pickedId = list.firstOrNull { it.id == cur }?.id ?: -1
            }
        }
        loading = false
    }

    val ready = !loading && !failed
    val canStart = ready && (host.freeMode || pickedId != -1)

    fun start() {
        if (busy) return
        if (!canStart) {
            Toast.makeText(context, "Выберите озвучку", Toast.LENGTH_SHORT).show()
            return
        }
        busy = true
        val wifiOnly = !allowMobile
        scope.launch {
            val note = if (host.freeMode) {
                val src = host.source
                val ser = host.series
                if (src == null || ser == null) { busy = false; return@launch }
                val eps = episodes.mapNotNull { e -> host.sourceEpisodes.firstOrNull { it.number == e.number } }
                vm.enqueueFree(host.shikimoriId, host.title, host.posterUrl, src, ser, eps, variants.firstOrNull { it.id == pickedVariant }, quality, wifiOnly)
                0
            } else {
                val choice = choices.firstOrNull { it.id == pickedId } ?: run { busy = false; return@launch }
                vm.enqueueAnime365(host.shikimoriId, host.title, host.posterUrl, episodes, choice, host.loadChoices, quality, wifiOnly)
            }
            Toast.makeText(
                context,
                if (note > 0) "В очереди. Пропущено серий без этой озвучки: $note" else "Добавлено в загрузки",
                Toast.LENGTH_LONG,
            ).show()
            onDismiss()
        }
    }

    val st = storage
    val low = st != null && st.freeBytes > 0 && st.freeBytes < LOW_SPACE_BYTES
    val subtitle = when {
        st == null -> null
        low -> "Мало места: свободно ${formatBytes(st.freeBytes)}"
        else -> "Занято ${formatBytes(st.usedBytes)} · свободно ${formatBytes(st.freeBytes)}"
    }

    ADDialog(onDismiss = onDismiss, opener = opener) {
        ADDialogCard(
            title = if (episodes.size == 1) "Скачать серию ${first.number}" else "Скачать серии: ${episodes.size}",
            subtitle = subtitle,
            subtitleColor = if (low) RedDestructive else AppTextSecondary,
            width = Tv.Dialog.WidthCompactWide, compact = true, scrollable = false,
            actions = {
                ADDialogButton("Скачать", { start() }, Modifier.weight(1f))
                // Пока списка нет (загрузка/ошибка/пусто), стартовый фокус — на «Закрыть»: CardDubList сам берёт фокус, когда он есть.
                ADDialogButton("Закрыть", onDismiss, Modifier.weight(1f), initialFocus = !ready || (!host.freeMode && choices.isEmpty()))
            },
        ) {
            Box(Modifier.weight(1f, fill = false)) {
                when {
                    loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tv.Space.Md)) {
                        androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(18.dp), color = GreenPrimary, strokeWidth = Tv.Space.Xxs)
                        Text("Загружаем варианты…", color = AppTextSecondary, style = TvText.Meta)
                    }
                    failed -> Text("Не удалось получить список переводов. Проверьте сеть", color = RedDestructive, style = TvText.Meta)
                    host.freeMode -> Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                        val rows = listOf<SourceVariant?>(null) + variants
                        rows.forEach { v ->
                            val id = v?.id
                            ADDialogRow(
                                label = v?.label ?: "По умолчанию",
                                onClick = { pickedVariant = id },
                                selected = pickedVariant == id,
                                initialFocus = pickedVariant == id,
                            )
                        }
                    }
                    choices.isEmpty() -> Text("Переводов у этой серии нет", color = AppTextSecondary, style = TvText.Meta)
                    else -> CardDubList(choices, currentId, onSelect = { pickedId = it.id }, pickedId = pickedId)
                }
            }
            if (ready) {
                ADDialogRow(
                    label = "Качество: ${qualityLabel(quality)}",
                    onClick = { quality = Qualities[(Qualities.indexOf(quality) + 1) % Qualities.size] },
                    trailing = { Text("›", color = AppTextHint, style = TvText.Meta) },
                )
                // Строка нужна только когда сеть платная (раздача с телефона и т. п.): по Ethernet/обычному Wi-Fi она бы только мешала.
                if (metered) {
                    ADDialogRow(
                        label = "Качать и по мобильной сети: ${if (allowMobile) "да" else "нет"}",
                        onClick = { allowMobile = !allowMobile; vm.allowMobile = allowMobile },
                    )
                }
            }
        }
    }
}

private fun isMetered(context: Context): Boolean =
    (context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager)?.isActiveNetworkMetered == true
