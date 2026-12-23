package com.techlads.composetv.phone.v2

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.techlads.composetv.features.favorites.HistoryViewModel
import com.techlads.composetv.phone.theme.PhonePosterImage
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.utils.PendingResume
import com.techlads.composetv.ui.common.design.adClickable

private const val PREFETCH = 3

/** История: локальная (с позицией) и записи Shikimori за сутки. Данные из общего [HistoryViewModel]. */
@Composable
fun HistoryScreenV2(onSeriesClick: (Int) -> Unit, viewModel: HistoryViewModel = hiltViewModel()) {
    val app by viewModel.app.collectAsState()
    val shiki by viewModel.shiki.collectAsState()
    val shikiLoading by viewModel.shikiLoading.collectAsState()
    val shikiFailed by viewModel.shikiFailed.collectAsState()
    var removing by remember { mutableStateOf<Pair<Int, String>?>(null) }

    LaunchedEffect(Unit) { viewModel.load(reset = true) }

    // Планшет: список ограничен по ширине (около 760dp) и стоит по центру, строки не растягиваются на весь экран.
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    val side = if (cfg.smallestScreenWidthDp >= 600) ((cfg.screenWidthDp - PhRailWidth.value.toInt() - 760) / 2).coerceAtLeast(16).dp else Ph.Lg
    LazyColumn(
        Modifier.fillMaxSize().background(AppPalette.bg),
        contentPadding = PaddingValues(horizontal = side, vertical = Ph.Lg),
    ) {
        item {
            Row(Modifier.padding(bottom = Ph.Lg), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.History, null, tint = AppPalette.greenPrimary)
                Text("История", color = AppPalette.textPrimary, style = PhText.Title, modifier = Modifier.padding(start = Ph.Sm))
            }
        }

        if (app.isEmpty()) {
            item { HistoryNote("Пока нет просмотренных серий. Включите любую, и она появится здесь.") }
        }
        itemsIndexed(app) { index, e ->
            if (index >= app.size - PREFETCH) LaunchedEffect(app.size) { viewModel.showMoreApp() }
            val position = if (e.completed) "просмотрена" else clock(e.positionMs)
            HistoryRow(
                title = e.title,
                meta = listOf("Серия ${e.episode}", position, ago(e.updatedAt)).filter { it.isNotEmpty() }.joinToString(" · "),
                poster = e.posterUrl,
                action = if (e.completed) "Смотреть" else "Продолжить",
                filled = !e.completed,
                progress = e.progress,
                first = index == 0,
                last = index == app.lastIndex,
                // Запись «В приложении» открывает тайтл и сразу запускает серию с места остановки.
                onClick = { PendingResume.request(e); onSeriesClick(e.animeId) },
                onLongClick = { removing = e.animeId to e.title },
            )
        }

        if (shiki.isNotEmpty() || shikiLoading || shikiFailed) {
            item {
                Text(
                    "Shikimori за 24 часа", color = AppPalette.textPrimary, style = PhText.Heading,
                    modifier = Modifier.padding(top = Ph.Xl, bottom = Ph.Md),
                )
            }
        }
        itemsIndexed(shiki) { index, e ->
            val anime = e.target ?: return@itemsIndexed
            if (index >= shiki.size - PREFETCH) LaunchedEffect(shiki.size) { viewModel.loadMoreShiki() }
            HistoryRow(
                title = anime.displayName,
                meta = listOf(plain(e.description), isoMillis(e.createdAt)?.let(::ago).orEmpty())
                    .filter { it.isNotEmpty() }.joinToString(" · "),
                poster = anime.image.previewUrl,
                action = "Смотреть",
                filled = false,
                progress = 0f,
                first = index == 0,
                last = index == shiki.lastIndex,
                onClick = { PendingResume.clear(); onSeriesClick(anime.id) },
            )
        }
        if (shikiLoading) {
            item {
                Box(Modifier.fillMaxWidth().padding(Ph.Lg), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(24.dp), color = AppPalette.greenPrimary, strokeWidth = 2.dp)
                }
            }
        }
        if (shikiFailed) item { HistoryNote("Не удалось загрузить историю Shikimori. Проверьте сеть и откройте раздел заново.") }
    }

    removing?.let { (id, title) ->
        AlertDialog(
            onDismissRequest = { removing = null },
            containerColor = AppPalette.surface,
            title = { Text("Убрать из истории?", style = PhText.Heading) },
            text = { Text(title, style = PhText.Body) },
            confirmButton = { TextButton(onClick = { viewModel.removeApp(id); removing = null }) { Text("Убрать") } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Отмена") } },
        )
    }
}

@Composable
private fun HistoryNote(text: String) {
    Text(text, color = AppPalette.textSecondary, style = PhText.Body, modifier = Modifier.padding(vertical = Ph.Md))
}

/** Строка внутри общей белой карточки: скругляются только первая и последняя. */
@Composable
private fun HistoryRow(
    title: String,
    meta: String,
    poster: String?,
    action: String,
    filled: Boolean,
    progress: Float,
    first: Boolean,
    last: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val top = if (first) Ph.RadiusXl else 0.dp
    val bottom = if (last) Ph.RadiusXl else 0.dp
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(top, top, bottom, bottom)).background(AppPalette.surface)) {
        Row(
            Modifier.fillMaxWidth().adClickable(onClick = onClick, onLongClick = onLongClick).padding(Ph.Md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PhonePosterImage(
                url = poster, contentDescription = null, fallbackLabel = title,
                modifier = Modifier.size(40.dp, 56.dp).clip(RoundedCornerShape(Ph.RadiusSm)),
            )
            Column(Modifier.weight(1f).padding(horizontal = Ph.Md)) {
                Text(title, color = AppPalette.textPrimary, style = PhText.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(meta, color = AppPalette.textSecondary, style = PhText.Meta, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (progress > 0f && progress < 1f) {
                    Box(Modifier.padding(top = Ph.Xs).fillMaxWidth().height(3.dp).background(AppPalette.surfaceVar)) {
                        Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(AppPalette.greenPrimary))
                    }
                }
            }
            val ink = if (filled) Color.White else AppPalette.textPrimary
            Row(
                Modifier.height(Ph.ButtonHeight).clip(RoundedCornerShape(Ph.RadiusLg))
                    .background(if (filled) AppPalette.greenPrimary else AppPalette.greenTint)
                    .adClickable(onClick = onClick).padding(horizontal = Ph.Md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = ink, modifier = Modifier.size(16.dp))
                Text(action, color = ink, style = PhText.Button, modifier = Modifier.padding(start = Ph.Xs))
            }
        }
        if (!last) Box(Modifier.fillMaxWidth().height(1.dp).background(AppPalette.line))
    }
}

private fun plain(html: String): String =
    html.replace(Regex("<[^>]*>"), "").replace("&nbsp;", " ").replace("&quot;", "\"").replace("&amp;", "&").trim()

private fun clock(ms: Long): String {
    val t = (ms / 1000).coerceAtLeast(0)
    val mmss = "%02d:%02d".format(t % 3600 / 60, t % 60)
    return if (t >= 3600) "${t / 3600}:$mmss" else mmss
}

private val ISO = Regex("""^(\d{4})-(\d\d)-(\d\d)T(\d\d):(\d\d):(\d\d)(?:\.\d+)?(Z|[+-]\d\d:?\d\d)$""")

// Разбор вручную: minSdk 23, java.time недоступен без desugaring.
private fun isoMillis(s: String): Long? {
    val (y, mo, d, h, mi, se, off) = ISO.find(s.trim())?.destructured ?: return null
    val zone = when {
        off == "Z" -> "GMT"
        ':' in off -> "GMT$off"
        else -> "GMT${off.take(3)}:${off.drop(3)}"
    }
    return java.util.GregorianCalendar(java.util.TimeZone.getTimeZone(zone)).apply {
        clear()
        set(y.toInt(), mo.toInt() - 1, d.toInt(), h.toInt(), mi.toInt(), se.toInt())
    }.timeInMillis
}

private fun ago(epochMs: Long): String {
    if (epochMs <= 0) return ""
    val m = (System.currentTimeMillis() - epochMs) / 60_000
    return when {
        m < 1 -> "только что"
        m < 60 -> "$m мин назад"
        m < 1440 -> "${m / 60} ч назад"
        m < 2880 -> "вчера"
        else -> "${m / 1440} дн назад"
    }
}
