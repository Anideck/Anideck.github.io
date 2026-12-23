package com.techlads.composetv.phone.v2

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.techlads.composetv.data.download.DlStatus
import com.techlads.composetv.data.download.DownloadEntity
import com.techlads.composetv.features.favorites.DownloadedTitle
import com.techlads.composetv.phone.theme.PhonePosterImage
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.ui.common.design.ADSheet
import com.techlads.composetv.ui.common.design.adClickable

/** Содержимое вкладки «Скачано» в «Моих списках»: очередь сверху, готовое по тайтлам. Работает без сети. */
internal fun LazyGridScope.downloadsTabItems(
    queue: List<DownloadEntity>,
    titles: List<DownloadedTitle>,
    offline: Boolean,
    offlineLabel: String? = null,
    openTitleId: Long?,
    onToggleTitle: (Long) -> Unit,
    onPlay: (DownloadEntity) -> Unit,
    onPause: (Long) -> Unit,
    onRetry: (Long) -> Unit,
    onDeleteEpisode: (DownloadEntity) -> Unit,
    onDeleteTitle: (DownloadedTitle) -> Unit,
) {
    fun full(content: @Composable LazyGridItemScope.() -> Unit) = item(span = { GridItemSpan(maxLineSpan) }, content = content)

    if (offline) full { InfoBanner(offlineLabel ?: "Офлайн. Скачанное можно смотреть без сети") }

    if (queue.isNotEmpty()) {
        full { SectionTitle("Очередь") }
        queue.forEach { e -> full { QueueRow(e, onPause = { onPause(e.id) }, onRetry = { onRetry(e.id) }, onDelete = { onDeleteEpisode(e) }) } }
    }
    if (titles.isNotEmpty()) {
        full { SectionTitle("На устройстве") }
        titles.forEach { t ->
            val open = openTitleId == t.shikimoriId
            full { TitleRow(t, open, onClick = { onToggleTitle(t.shikimoriId) }, onDelete = { onDeleteTitle(t) }) }
            if (open) t.episodes.forEach { e -> full { EpisodeRow(e, onPlay = { onPlay(e) }, onDelete = { onDeleteEpisode(e) }) } }
        }
    }
}

/**
 * Планшет: две колонки по макету. Слева очередь и тайтлы (выбранный подсвечен), справа серии выбранного тайтла
 * с кнопками «Смотреть» и «Удалить тайтл». Колонки без собственной прокрутки: прокручивается вся сетка.
 */
internal fun LazyGridScope.downloadsTabTwoColumn(
    queue: List<DownloadEntity>,
    titles: List<DownloadedTitle>,
    offline: Boolean,
    offlineLabel: String? = null,
    openTitleId: Long?,
    onSelectTitle: (Long) -> Unit,
    onPlay: (DownloadEntity) -> Unit,
    onPause: (Long) -> Unit,
    onRetry: (Long) -> Unit,
    onDeleteEpisode: (DownloadEntity) -> Unit,
    onDeleteTitle: (DownloadedTitle) -> Unit,
) {
    item(span = { GridItemSpan(maxLineSpan) }) {
        val current = titles.firstOrNull { it.shikimoriId == openTitleId } ?: titles.firstOrNull()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Ph.Lg)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Ph.Sm)) {
                if (offline) InfoBanner(offlineLabel ?: "Офлайн. Скачанное можно смотреть без сети")
                if (queue.isNotEmpty()) {
                    SectionTitle("Очередь")
                    queue.forEach { e -> QueueRow(e, onPause = { onPause(e.id) }, onRetry = { onRetry(e.id) }, onDelete = { onDeleteEpisode(e) }) }
                }
                if (titles.isNotEmpty()) {
                    SectionTitle("На устройстве")
                    titles.forEach { t ->
                        TitleRow(t, open = false, onClick = { onSelectTitle(t.shikimoriId) }, onDelete = { onDeleteTitle(t) }, selected = t.shikimoriId == current?.shikimoriId, chevron = false)
                    }
                }
            }
            Column(Modifier.weight(1.3f), verticalArrangement = Arrangement.spacedBy(Ph.Sm)) {
                if (current != null) {
                    Text(current.title, color = AppPalette.textPrimary, style = PhText.Heading, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("${episodesWord(current.episodes.size)} · ${formatSize(current.bytes)}", color = AppPalette.textSecondary, style = PhText.Meta)
                    Row(horizontalArrangement = Arrangement.spacedBy(Ph.Sm), modifier = Modifier.padding(vertical = Ph.Xs)) {
                        Row(
                            Modifier.height(Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.greenPrimary)
                                .adClickable(onClick = { current.episodes.firstOrNull()?.let(onPlay) }).padding(horizontal = Ph.Lg),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(20.dp))
                            Text("Смотреть", color = androidx.compose.ui.graphics.Color.White, style = PhText.Button, modifier = Modifier.padding(start = Ph.Sm))
                        }
                        Row(
                            Modifier.height(Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.surface)
                                .adClickable(onClick = { onDeleteTitle(current) }).padding(horizontal = Ph.Lg),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Delete, null, tint = AppPalette.red, modifier = Modifier.size(20.dp))
                            Text("Удалить тайтл", color = AppPalette.red, style = PhText.Button, modifier = Modifier.padding(start = Ph.Sm))
                        }
                    }
                    current.episodes.forEach { e -> EpisodeRow(e, onPlay = { onPlay(e) }, onDelete = { onDeleteEpisode(e) }, indent = false) }
                } else if (queue.isNotEmpty()) {
                    Text("Серии появятся здесь, когда загрузка закончится", color = AppPalette.textSecondary, style = PhText.Body)
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) =
    Text(text, color = AppPalette.textPrimary, style = PhText.Heading, modifier = Modifier.padding(top = Ph.Sm))

@Composable
private fun InfoBanner(text: String) {
    Text(
        text, color = AppPalette.textPrimary, style = PhText.Body,
        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.surface).padding(Ph.Md),
    )
}

@Composable
private fun RowShell(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.widthIn(max = 720.dp).fillMaxWidth().clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.surface).padding(Ph.Sm),
        verticalAlignment = Alignment.CenterVertically, content = content,
    )
}

@Composable
private fun IconBtn(icon: ImageVector, description: String, tint: androidx.compose.ui.graphics.Color = AppPalette.textSecondary, onClick: () -> Unit) {
    Box(Modifier.size(Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg)).adClickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, description, tint = tint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun TitleRow(
    t: DownloadedTitle, open: Boolean, onClick: () -> Unit, onDelete: () -> Unit,
    selected: Boolean = false, chevron: Boolean = true,
) {
    Row(
        Modifier.widthIn(max = 720.dp).fillMaxWidth().clip(RoundedCornerShape(Ph.RadiusLg)).background(if (selected) AppPalette.greenTint else AppPalette.surface).clickable(onClick = onClick).padding(Ph.Sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PhonePosterImage(
            url = t.posterUrl.orEmpty(), contentDescription = null, fallbackLabel = t.title,
            modifier = Modifier.size(56.dp, 80.dp).clip(RoundedCornerShape(Ph.RadiusSm)),
        )
        Column(Modifier.weight(1f).padding(horizontal = Ph.Md)) {
            Text(t.title, color = AppPalette.textPrimary, style = PhText.Body, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${episodesWord(t.episodes.size)} · ${formatSize(t.bytes)}", color = AppPalette.textSecondary, style = PhText.Meta, modifier = Modifier.padding(top = Ph.Xs))
        }
        IconBtn(Icons.Rounded.Delete, "Удалить тайтл", onClick = onDelete)
        if (chevron) Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = AppPalette.textSecondary, modifier = Modifier.padding(end = Ph.Sm).size(22.dp))
    }
}

@Composable
private fun EpisodeRow(e: DownloadEntity, onPlay: () -> Unit, onDelete: () -> Unit, indent: Boolean = true) {
    Row(
        Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(start = if (indent) Ph.Lg else 0.dp).clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.surface).clickable(onClick = onPlay).padding(Ph.Sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.PlayArrow, null, tint = AppPalette.textPrimary, modifier = Modifier.padding(horizontal = Ph.Sm).size(22.dp))
        Column(Modifier.weight(1f)) {
            Text("Серия ${e.episode}", color = AppPalette.textPrimary, style = PhText.Body)
            val meta = listOfNotNull(e.variantLabel, e.quality?.let { "${it}p" }, formatSize(e.bytesDone)).joinToString(" · ")
            Text(meta, color = AppPalette.textSecondary, style = PhText.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconBtn(Icons.Rounded.Delete, "Удалить серию", onClick = onDelete)
    }
}

@Composable
private fun QueueRow(e: DownloadEntity, onPause: () -> Unit, onRetry: () -> Unit, onDelete: () -> Unit) {
    val failed = e.status == DlStatus.FAILED
    RowShell {
        Column(Modifier.weight(1f).padding(horizontal = Ph.Md)) {
            Text("${e.title} · серия ${e.episode}", color = AppPalette.textPrimary, style = PhText.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
            // HLS считаем по сегментам, mp4 — по байтам (Content-Length); размер неизвестен — только мегабайты.
            val fraction: Float? = when {
                e.segmentsTotal > 0 -> e.segmentsDone.toFloat() / e.segmentsTotal
                e.bytesTotal > 0 -> e.bytesDone.toFloat() / e.bytesTotal
                else -> null
            }?.coerceIn(0f, 1f)
            val status = when (e.status) {
                DlStatus.RUNNING -> if (fraction != null) "${(fraction * 100).toInt()}% · ${formatSize(e.bytesDone)}" else formatSize(e.bytesDone)
                DlStatus.PAUSED -> "Пауза"
                DlStatus.FAILED -> e.error ?: "Ошибка"
                else -> "В очереди"
            }
            Text(
                listOfNotNull(e.variantLabel, status).joinToString(" · "),
                color = if (failed) AppPalette.red else AppPalette.textSecondary, style = PhText.Meta, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            if (e.status == DlStatus.RUNNING) {
                Box(Modifier.padding(top = Ph.Xs).fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(AppPalette.bg)) {
                    if (fraction != null) Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(AppPalette.greenPrimary))
                }
            }
        }
        when (e.status) {
            DlStatus.RUNNING, DlStatus.QUEUED -> IconBtn(Icons.Rounded.Pause, "Пауза", onClick = onPause)
            else -> IconBtn(Icons.Rounded.Refresh, "Повторить", onClick = onRetry)
        }
        IconBtn(Icons.Rounded.Delete, "Убрать", onClick = onDelete)
    }
}

/** Подтверждение удаления: файлы удаляются только вручную и безвозвратно. */
@Composable
internal fun ConfirmDeleteSheet(text: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ADSheet(onDismiss = onDismiss, containerColor = AppPalette.surface) {
        Column(Modifier.padding(horizontal = Ph.Lg).padding(bottom = Ph.Xl)) {
            Text(text, color = AppPalette.textPrimary, style = PhText.Heading)
            Row(
                Modifier.padding(top = Ph.Lg).fillMaxWidth().height(Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg)).adClickable(onClick = onConfirm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Delete, null, tint = AppPalette.red, modifier = Modifier.size(20.dp))
                Text("Удалить с устройства", color = AppPalette.red, style = PhText.Body, modifier = Modifier.padding(start = Ph.Md))
            }
        }
    }
}

private fun episodesWord(n: Int): String {
    val m10 = n % 10; val m100 = n % 100
    val w = if (m10 == 1 && m100 != 11) "серия" else if (m10 in 2..4 && m100 !in 12..14) "серии" else "серий"
    return "$n $w"
}

internal fun formatSize(bytes: Long): String = when {
    bytes >= 1L shl 30 -> "%.1f ГБ".format(bytes / (1L shl 30).toDouble())
    bytes >= 1L shl 20 -> "%d МБ".format(bytes shr 20)
    else -> "%d КБ".format(bytes shr 10)
}
