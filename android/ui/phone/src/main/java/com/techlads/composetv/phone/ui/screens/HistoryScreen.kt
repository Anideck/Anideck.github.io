package com.techlads.composetv.phone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.techlads.composetv.data.model.ShikimoriHistoryEntry
import com.techlads.composetv.features.favorites.HistoryViewModel
import com.techlads.composetv.phone.theme.*
import com.techlads.composetv.ui.common.design.adClickable
import com.techlads.composetv.utils.WatchHistoryEntry

/** Сколько карточек до конца списка остаётся, когда пора подгружать следующую порцию. */
private const val PREFETCH = 3

/**
 * История (как в актуальной ПК-версии и в макете): два блока.
 *  • «Shikimori · за 24 часа»: горизонтальный ряд постеров, тап открывает страницу тайтла.
 *  • «В приложении»: вертикальный список с позицией остановки; тап открывает страницу тайтла
 *    (продолжение серии оттуда), крестик убирает запись из истории.
 * Данные те же, что у ТВ-версии: [HistoryViewModel] из общего модуля.
 */
@Composable
fun HistoryScreen(
    onSeriesClick: (Int) -> Unit,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val shiki by viewModel.shiki.collectAsState()
    val shikiLoading by viewModel.shikiLoading.collectAsState()
    val shikiFailed by viewModel.shikiFailed.collectAsState()
    val app by viewModel.app.collectAsState()

    LaunchedEffect(Unit) { viewModel.load(reset = true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(PhoneBg),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            Text(
                "История", color = PhoneTextPrimary, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(start = PhoneDim.ScreenPad, end = PhoneDim.ScreenPad, top = 12.dp, bottom = 12.dp),
            )
        }

        item { SectionTitle("Shikimori · за 24 часа") }
        item {
            when {
                shiki.isNotEmpty() -> LazyRow(
                    contentPadding = PaddingValues(horizontal = PhoneDim.ScreenPad),
                    horizontalArrangement = Arrangement.spacedBy(PhoneDim.CardGap),
                ) {
                    itemsIndexed(shiki) { index, entry ->
                        if (index >= shiki.size - PREFETCH) LaunchedEffect(shiki.size) { viewModel.loadMoreShiki() }
                        ShikiCard(entry) { entry.target?.id?.let(onSeriesClick) }
                    }
                    if (shikiLoading) item { Box(Modifier.size(PhoneDim.CardW, PhoneDim.CardH), contentAlignment = Alignment.Center) { Spinner() } }
                }
                shikiLoading -> RowMessage { Spinner() }
                shikiFailed -> RowMessage { Text("Не удалось загрузить историю Shikimori", color = PhoneTextSecondary, fontSize = 13.sp) }
                else -> RowMessage { Text("За последние 24 часа ничего нет", color = PhoneTextSecondary, fontSize = 13.sp) }
            }
        }

        item { SectionTitle("В приложении", topPadding = 24.dp) }
        if (app.isEmpty()) {
            item { RowMessage { Text("Пока нет просмотренных серий", color = PhoneTextSecondary, fontSize = 13.sp) } }
        } else {
            itemsIndexed(app) { index, entry ->
                if (index >= app.size - PREFETCH) LaunchedEffect(app.size) { viewModel.showMoreApp() }
                AppRow(
                    entry = entry,
                    onClick = { onSeriesClick(entry.animeId) },
                    onRemove = { viewModel.removeApp(entry.animeId) },
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, topPadding: androidx.compose.ui.unit.Dp = 0.dp) {
    Text(
        text, color = PhoneTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = PhoneDim.ScreenPad, end = PhoneDim.ScreenPad, top = topPadding, bottom = 12.dp),
    )
}

@Composable
private fun Spinner() {
    CircularProgressIndicator(color = PhoneGreen, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
}

@Composable
private fun RowMessage(content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(96.dp).padding(horizontal = PhoneDim.ScreenPad),
        contentAlignment = Alignment.CenterStart,
    ) { content() }
}

/** Карточка записи Shikimori: постер, название, что произошло и когда. */
@Composable
private fun ShikiCard(entry: ShikimoriHistoryEntry, onClick: () -> Unit) {
    val anime = entry.target ?: return
    val action = cleanDescription(entry.description)
    val whenLabel = relativeLabel(entry.createdAt)
    Column(
        modifier = Modifier
            .width(PhoneDim.CardW)
            .adClickable(shape = RoundedCornerShape(PhoneDim.RadiusCard), onClick = onClick),
    ) {
        PhonePosterImage(
            url = anime.image.previewUrl,
            contentDescription = anime.displayName,
            fallbackLabel = anime.displayName,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(PhoneDim.RadiusCard)),
        )
        Text(
            anime.displayName, color = PhoneTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp),
        )
        if (action.isNotEmpty()) {
            Text(action, color = PhoneTextSecondary, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (whenLabel.isNotEmpty()) {
            Text(whenLabel, color = PhoneTextHint, fontSize = 11.sp, maxLines = 1)
        }
    }
}

/** Строка локальной истории: миниатюра, серия и позиция остановки, полоска прогресса, крестик. */
@Composable
private fun AppRow(entry: WatchHistoryEntry, onClick: () -> Unit, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .adClickable(onClick = onClick)
            .padding(start = PhoneDim.ScreenPad, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PhonePosterImage(
            url = entry.posterUrl,
            contentDescription = entry.title,
            fallbackLabel = entry.title,
            modifier = Modifier.width(56.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(8.dp)),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(entry.title, color = PhoneTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                "Серия ${entry.episode} · " + if (entry.completed) "просмотрена, дальше следующая" else "продолжить с ${formatTime(entry.positionMs)}",
                color = PhoneTextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            val whenLabel = relativeLabel(entry.updatedAt)
            if (whenLabel.isNotEmpty()) Text(whenLabel, color = PhoneTextHint, fontSize = 11.sp, maxLines = 1)
            if (entry.progress > 0f) {
                Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(PhoneSurface3)) {
                    Box(Modifier.fillMaxWidth(entry.progress).height(3.dp).background(PhoneGreen))
                }
            }
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(44.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "Убрать из истории", tint = PhoneTextHint)
        }
    }
}

// ─── Подписи (те же правила, что в ТВ-версии истории) ────────────────────────────────────────

private fun cleanDescription(html: String): String =
    html.replace(Regex("<[^>]*>"), "").replace("&nbsp;", " ").replace("&quot;", "\"").replace("&amp;", "&").trim()

private fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
    else "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
}

private val ISO_DATE_TIME = Regex("""^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2}):(\d{2})(?:\.\d+)?(Z|[+-]\d{2}:?\d{2})$""")

// Без java.time: проект на minSdk 23 без desugaring, поэтому ISO-время с поясом разбираем вручную.
private fun parseIsoMillis(s: String): Long? = runCatching {
    val m = ISO_DATE_TIME.find(s.trim()) ?: return@runCatching null
    val (y, mo, d, h, mi, se, off) = m.destructured
    val zone = if (off == "Z") "GMT" else "GMT" + (if (off.contains(':')) off else off.substring(0, 3) + ":" + off.substring(3))
    val c = java.util.GregorianCalendar(java.util.TimeZone.getTimeZone(zone))
    c.clear()
    c.set(y.toInt(), mo.toInt() - 1, d.toInt(), h.toInt(), mi.toInt(), se.toInt())
    c.timeInMillis
}.getOrNull()

private fun relativeLabel(createdAt: String): String {
    val then = parseIsoMillis(createdAt) ?: return ""
    return relativeLabel(then)
}

private fun relativeLabel(epochMs: Long): String =
    if (epochMs <= 0) "" else relativeMinutes((System.currentTimeMillis() - epochMs) / 60_000)

private fun relativeMinutes(m: Long): String = when {
    m < 1 -> "только что"
    m < 60 -> "$m мин назад"
    m < 60 * 24 -> "${m / 60} ч назад"
    m < 60 * 48 -> "вчера"
    else -> "${m / (60 * 24)} дн назад"
}
