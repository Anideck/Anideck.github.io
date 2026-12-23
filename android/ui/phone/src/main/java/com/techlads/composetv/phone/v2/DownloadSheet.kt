package com.techlads.composetv.phone.v2

import android.Manifest
import android.content.Context
import android.net.ConnectivityManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.techlads.composetv.data.model.EpisodeWithTranslations
import com.techlads.composetv.data.model.TranslationType
import com.techlads.composetv.features.episodes.DownloadWindowViewModel
import com.techlads.composetv.features.player.TranslationChoice
import com.techlads.composetv.sources.model.SourceEpisode
import com.techlads.composetv.sources.model.SourceId
import com.techlads.composetv.sources.model.SourceSeries
import com.techlads.composetv.sources.model.SourceVariant
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.ui.common.design.ADSheet
import com.techlads.composetv.ui.common.design.adClickable
import kotlinx.coroutines.launch

/** Всё, что окну загрузки нужно от карточки тайтла: режим, источник и способы получить озвучки. */
internal class DownloadHost(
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

/** Окно «Скачать серию»: вкладки типов (озвучка, сабы, RAW), список переводов, качество, сеть. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DownloadSheet(
    episodes: List<EpisodeWithTranslations>,
    host: DownloadHost,
    onDismiss: () -> Unit,
    vm: DownloadWindowViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val first = episodes.first()

    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var choices by remember { mutableStateOf<List<TranslationChoice>>(emptyList()) }
    var variants by remember { mutableStateOf<List<SourceVariant>>(emptyList()) }
    var tab by remember { mutableStateOf<TranslationType?>(null) }
    var pickedId by remember { mutableStateOf(-1) }
    var pickedVariant by remember { mutableStateOf<String?>(null) }
    var quality by remember { mutableStateOf<Int?>(null) }
    var allowMobile by remember { mutableStateOf(vm.allowMobile) }
    var busy by remember { mutableStateOf(false) }
    val metered = remember { isMetered(context) }

    LaunchedEffect(first.episodeId) {
        if (host.freeMode) {
            val src = host.source; val ser = host.series
            val srcEp = host.sourceEpisodes.firstOrNull { it.number == first.number }
            variants = if (src != null && ser != null && srcEp != null) vm.freeVariants(src, ser, srcEp.sourceNumber) else emptyList()
            failed = false
        } else {
            val list = host.loadChoices(first)
            if (list == null) failed = true else {
                choices = list
                val cur = host.currentChoiceId(list)
                val current = list.firstOrNull { it.id == cur }
                pickedId = current?.id ?: -1
                tab = current?.type ?: list.map { it.type }.distinct().firstOrNull()
            }
        }
        loading = false
    }

    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun start() {
        if (busy) return
        busy = true
        // Разрешение на уведомления просим один раз перед первой загрузкой; без него загрузка всё равно идёт.
        if (Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        val wifiOnly = !allowMobile
        scope.launch {
            val note = if (host.freeMode) {
                val src = host.source; val ser = host.series
                if (src == null || ser == null) return@launch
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

    ADSheet(onDismiss = onDismiss, containerColor = AppPalette.surface, skipPartiallyExpanded = true) {
        Column(Modifier.padding(horizontal = Ph.Lg).navigationBarsPadding().padding(bottom = Ph.Lg), verticalArrangement = Arrangement.spacedBy(Ph.Md)) {
            Text(
                if (episodes.size == 1) "Скачать серию ${first.number}" else "Скачать серии: ${episodes.size}",
                color = AppPalette.textPrimary, style = PhText.Heading,
            )
            // Список прокручивается, а кнопка «Скачать» остаётся внизу и не уезжает за край на низком экране.
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Ph.Md)) {
                when {
                    loading -> Text("Загрузка вариантов…", color = AppPalette.textSecondary, style = PhText.Body)
                    failed -> Text("Не удалось получить список переводов. Проверьте сеть", color = AppPalette.red, style = PhText.Body)
                    host.freeMode -> {
                        val rows = listOf<SourceVariant?>(null) + variants
                        rows.forEach { v ->
                            val id = v?.id
                            OptionRow(v?.label ?: "По умолчанию", host.source?.displayName, null, selected = pickedVariant == id) { pickedVariant = id }
                        }
                    }
                    else -> {
                        val types = choices.map { it.type }.distinct()
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(Ph.Xs), verticalArrangement = Arrangement.spacedBy(Ph.Xs)) {
                            types.forEach { t -> Chip(t.segmentLabel(), selected = t == tab) { tab = t } }
                        }
                        choices.filter { it.type == tab }.sortedWith(compareByDescending<TranslationChoice> { it.coverage }.thenByDescending { it.height })
                            .forEach { c ->
                                OptionRow(c.display, if (c.isBd) "BD" else null, if (c.height > 0) "${c.height}p" else null, selected = c.id == pickedId) { pickedId = c.id }
                            }
                    }
                }
                if (!loading && !failed) {
                    Text("Качество", color = AppPalette.textSecondary, style = PhText.Meta)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Ph.Xs)) {
                        Qualities.forEach { q -> Chip(q?.let { "${it}p" } ?: "Лучшее", selected = quality == q) { quality = q } }
                    }
                    if (metered) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Сейчас мобильная сеть. Качать по ней тоже", color = AppPalette.textSecondary, style = PhText.Meta, modifier = Modifier.weight(1f))
                            Switch(checked = allowMobile, onCheckedChange = { allowMobile = it; vm.allowMobile = it })
                        }
                    } else Text("Загрузка пойдёт по Wi-Fi", color = AppPalette.textSecondary, style = PhText.Meta)
                }
            }
            if (!loading && !failed) {
                val canStart = if (host.freeMode) true else pickedId != -1
                Box(
                    Modifier.fillMaxWidth().height(Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg))
                        .background(if (canStart) AppPalette.greenPrimary else AppPalette.surface)
                        .adClickable(enabled = canStart && !busy, onClick = { start() }),
                    contentAlignment = Alignment.Center,
                ) { Text("Скачать", color = androidx.compose.ui.graphics.Color.White, style = PhText.Button) }
            }
        }
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text, style = PhText.Button, color = if (selected) AppPalette.textPrimary else AppPalette.textSecondary,
        modifier = Modifier.clip(RoundedCornerShape(Ph.RadiusLg)).background(if (selected) AppPalette.greenTint else AppPalette.bg)
            .adClickable(onClick = onClick).padding(horizontal = Ph.Md, vertical = Ph.Sm),
    )
}

@Composable
private fun OptionRow(label: String, sub: String?, badge: String?, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.bg).adClickable(onClick = onClick).padding(Ph.Md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(20.dp).clip(CircleShape).border(2.dp, if (selected) AppPalette.greenPrimary else AppPalette.textSecondary, CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (selected) Box(Modifier.size(10.dp).clip(CircleShape).background(AppPalette.greenPrimary)) }
        Column(Modifier.weight(1f).padding(horizontal = Ph.Md)) {
            Text(label, color = AppPalette.textPrimary, style = PhText.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub != null) Text(sub, color = AppPalette.textSecondary, style = PhText.Meta)
        }
        if (badge != null) Text(badge, color = AppPalette.textPrimary, style = PhText.Button)
    }
}

private fun isMetered(context: Context): Boolean =
    (context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager)?.isActiveNetworkMetered == true
