@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.foundation.lazy.grid.TvGridItemSpan
import androidx.tv.foundation.lazy.grid.TvLazyGridScope
import androidx.tv.foundation.lazy.grid.itemsIndexed
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.techlads.composetv.data.download.DlStatus
import com.techlads.composetv.data.download.DownloadEntity
import com.techlads.composetv.data.download.StorageInfo
import com.techlads.composetv.features.favorites.DownloadedTitle
import com.techlads.composetv.theme.AppSurfaceVar
import com.techlads.composetv.theme.AppTextHint
import com.techlads.composetv.theme.AppTextPrimary
import com.techlads.composetv.theme.AppTextSecondary
import com.techlads.composetv.theme.GreenPrimary
import com.techlads.composetv.theme.PosterImage
import com.techlads.composetv.theme.RedDestructive
import com.techlads.composetv.ui.common.design.ADPosterBody
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import com.techlads.composetv.widgets.ADDialog
import com.techlads.composetv.widgets.ADDialogButton
import com.techlads.composetv.widgets.ADDialogCard
import com.techlads.composetv.widgets.ADFillSurface
import com.techlads.composetv.widgets.ADOpener
import com.techlads.composetv.widgets.ADPosterSurface
import com.techlads.composetv.widgets.adInitialFocus
import com.techlads.composetv.widgets.adOpener
import com.techlads.composetv.widgets.rememberADOpener

/** Ключ вкладки «Скачано» в переключателе «Моих списков» (статусы Shikimori называются иначе, совпасть не может). */
const val DOWNLOADS_TAB = "DOWNLOADS"

/**
 * Содержимое вкладки «Скачано» (макет «ТВ · Скачано»): плашка «Офлайн» (только без сети), «Занято … · свободно …»,
 * очередь (если есть) и крупные постеры скачанных тайтлов, внизу подсказка по пульту.
 * OK на постере — серии тайтла, долгое OK — удалить тайтл. Всё читается из локальной базы, сеть не нужна.
 *
 * Вызывать внутри TvLazyVerticalGrid «Моих списков». [firstContentReq] — куда падает фокус при «вниз» с переключателя:
 * первая строка очереди, а без очереди — первый постер.
 * [openerId] и [opener] возвращают фокус на постер после закрытия окна.
 */
fun TvLazyGridScope.downloadsTabItems(
    queue: List<DownloadEntity>,
    titles: List<DownloadedTitle>,
    storage: StorageInfo,
    offline: Boolean,
    offlineLabel: String = "Офлайн",
    firstContentReq: FocusRequester,
    openerId: Long?,
    opener: ADOpener,
    onOpenTitle: (DownloadedTitle) -> Unit,
    onDeleteTitle: (DownloadedTitle) -> Unit,
    onQueueClick: (DownloadEntity) -> Unit,
    onQueueRemove: (DownloadEntity) -> Unit,
) {
    item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Tv.Space.Sm)) {
            if (offline) OfflineBanner(offlineLabel)
            StorageLine(storage)
        }
    }

    if (queue.isNotEmpty()) {
        item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") {
            Text("Очередь", color = AppTextPrimary, style = TvText.Heading, fontWeight = FontWeight.Bold)
        }
        queue.forEachIndexed { i, e ->
            item(key = "dlq_${e.id}", span = { TvGridItemSpan(maxLineSpan) }, contentType = "queue") {
                QueueRow(
                    e,
                    modifier = if (i == 0) Modifier.focusRequester(firstContentReq) else Modifier,
                    onClick = { onQueueClick(e) },
                    onLongClick = { onQueueRemove(e) },
                )
            }
        }
    }

    if (titles.isNotEmpty()) {
        if (queue.isNotEmpty()) {
            item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") {
                Text("На устройстве", color = AppTextPrimary, style = TvText.Heading, fontWeight = FontWeight.Bold)
            }
        }
        itemsIndexed(titles, key = { _, t -> "dl_${t.shikimoriId}" }, contentType = { _, _ -> "poster" }) { index, t ->
            var mod: Modifier = Modifier.fillMaxWidth()
            if (index == 0 && queue.isEmpty()) mod = mod.focusRequester(firstContentReq)
            if (openerId == t.shikimoriId) mod = mod.adOpener(opener)
            DownloadedPoster(t, mod, onClick = { onOpenTitle(t) }, onLongClick = { onDeleteTitle(t) })
        }
    }

    item(span = { TvGridItemSpan(maxLineSpan) }, contentType = "full") {
        Column(Modifier.fillMaxWidth().padding(top = Tv.Space.Md), verticalArrangement = Arrangement.spacedBy(Tv.Space.Xs)) {
            if (titles.isNotEmpty()) Text("OK — серии · долгое нажатие OK — удалить", color = AppTextSecondary, style = TvText.Meta)
            if (queue.isNotEmpty()) Text("В очереди: OK — пауза или повтор · долгое нажатие OK — убрать", color = AppTextSecondary, style = TvText.Meta)
        }
    }
}

/** Плашка «Офлайн» из макета (#fdf0d5 / #6b4a00). */
@Composable
private fun OfflineBanner(label: String) {
    Text(
        label, color = Color(0xFF6B4A00), style = TvText.Meta, fontWeight = FontWeight.Bold,
        modifier = Modifier.background(Color(0xFFFDF0D5), RoundedCornerShape(Tv.Radius.Md)).padding(horizontal = 14.dp, vertical = 10.dp),
    )
}

/** «Занято 4,5 ГБ · свободно 21 ГБ»; красным, когда свободного места мало (на ТВ его часто не хватает на пару серий). */
@Composable
private fun StorageLine(s: StorageInfo) {
    val low = s.freeBytes > 0 && s.freeBytes < LOW_SPACE_BYTES
    Text(
        "Занято ${formatBytes(s.usedBytes)} · свободно ${formatBytes(s.freeBytes)}" + if (low) " · мало места" else "",
        color = if (low) RedDestructive else AppTextSecondary, style = TvText.Meta,
    )
}

@Composable
private fun DownloadedPoster(t: DownloadedTitle, modifier: Modifier, onClick: () -> Unit, onLongClick: () -> Unit) {
    ADPosterSurface(onClick = onClick, onLongClick = onLongClick, shape = RoundedCornerShape(Tv.Radius.Md), modifier = modifier) {
        ADPosterBody(title = t.title, sub = "${episodesWord(t.episodes.size)} · ${formatBytes(t.bytes)}") {
            PosterImage(url = t.posterUrl, contentDescription = t.title, fallbackLabel = t.title, modifier = Modifier.fillMaxSize())
        }
    }
}

/** Строка очереди: название и серия, состояние, полоса прогресса. OK — пауза/повтор, долгое OK — убрать. */
@Composable
private fun QueueRow(e: DownloadEntity, modifier: Modifier, onClick: () -> Unit, onLongClick: () -> Unit) {
    val failed = e.status == DlStatus.FAILED
    // HLS считаем по сегментам, mp4 — по байтам (Content-Length); размер неизвестен — только мегабайты.
    val fraction: Float? = when {
        e.segmentsTotal > 0 -> e.segmentsDone.toFloat() / e.segmentsTotal
        e.bytesTotal > 0 -> e.bytesDone.toFloat() / e.bytesTotal
        else -> null
    }?.coerceIn(0f, 1f)
    val status = when (e.status) {
        DlStatus.RUNNING -> if (fraction != null) "${(fraction * 100).toInt()}% · ${formatBytes(e.bytesDone)}" else formatBytes(e.bytesDone)
        DlStatus.PAUSED -> "Пауза"
        DlStatus.FAILED -> e.error ?: "Ошибка"
        else -> "В очереди"
    }
    ADFillSurface(
        onClick = onClick, onLongClick = onLongClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = RoundedCornerShape(Tv.Radius.Md), containerColor = AppSurfaceVar,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = Tv.Dialog.RowPadX, vertical = Tv.Space.Sm)) {
            Text(
                "${e.title} · серия ${e.episode}", color = AppTextPrimary, style = TvText.Body,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOfNotNull(e.variantLabel, status).joinToString(" · "),
                color = if (failed) RedDestructive else AppTextHint, style = TvText.Caption,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            if (e.status == DlStatus.RUNNING) {
                Box(Modifier.padding(top = Tv.Space.Xs).fillMaxWidth().height(4.dp).background(Color(0x1A000000), RoundedCornerShape(2.dp))) {
                    if (fraction != null) Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(GreenPrimary, RoundedCornerShape(2.dp)))
                }
            }
        }
    }
}

/** Что подтверждается внутри окна серий. */
private sealed class PendingDelete {
    class Episode(val e: DownloadEntity) : PendingDelete()
    object Title : PendingDelete()
}

/**
 * Окно «Серии» скачанного тайтла: OK на строке — смотреть, долгое OK — удалить серию (с подтверждением),
 * «Удалить тайтл» — все серии сразу. Файлы удаляются только вручную и безвозвратно, поэтому везде подтверждение.
 */
@Composable
fun DownloadedEpisodesDialog(
    title: DownloadedTitle,
    onPlay: (DownloadEntity) -> Unit,
    onDeleteEpisode: (DownloadEntity) -> Unit,
    onDeleteTitle: () -> Unit,
    onDismiss: () -> Unit,
    opener: ADOpener? = null,
) {
    var pending by remember { mutableStateOf<PendingDelete?>(null) }
    val rowOpener = rememberADOpener()
    val titleOpener = rememberADOpener()

    ADDialog(onDismiss = onDismiss, opener = opener) {
        ADDialogCard(
            title = title.title,
            subtitle = "${episodesWord(title.episodes.size)} · ${formatBytes(title.bytes)}",
            width = Tv.Dialog.WidthL,
            actions = {
                ADDialogButton("Закрыть", onDismiss, Modifier.weight(1f))
                ADDialogButton("Удалить тайтл", { pending = PendingDelete.Title }, Modifier.weight(1f).adOpener(titleOpener), danger = true)
            },
        ) {
            title.episodes.forEachIndexed { i, e ->
                val isPending = (pending as? PendingDelete.Episode)?.e?.id == e.id
                EpisodeRow(
                    e, initialFocus = i == 0,
                    modifier = if (isPending) Modifier.adOpener(rowOpener) else Modifier,
                    onClick = { onPlay(e) },
                    onLongClick = { pending = PendingDelete.Episode(e) },
                )
            }
            Text(
                "OK — смотреть · долгое нажатие OK — удалить серию", color = AppTextHint, style = TvText.Caption,
                modifier = Modifier.padding(top = Tv.Space.Sm),
            )
        }
    }

    when (val p = pending) {
        is PendingDelete.Episode -> ConfirmDeleteDialog(
            text = "Удалить серию ${p.e.episode}?",
            onConfirm = { pending = null; onDeleteEpisode(p.e) },
            onDismiss = { pending = null },
            opener = rowOpener,
        )
        PendingDelete.Title -> ConfirmDeleteDialog(
            text = "Удалить «${title.title}» с устройства?",
            onConfirm = { pending = null; onDeleteTitle() },
            onDismiss = { pending = null },
            opener = titleOpener,
        )
        null -> Unit
    }
}

@Composable
private fun EpisodeRow(e: DownloadEntity, initialFocus: Boolean, modifier: Modifier, onClick: () -> Unit, onLongClick: () -> Unit) {
    val meta = listOfNotNull(e.variantLabel, e.quality?.let { "${it}p" }, formatBytes(e.bytesDone)).joinToString(" · ")
    ADFillSurface(
        onClick = onClick, onLongClick = onLongClick,
        modifier = modifier
            .padding(vertical = Tv.Dialog.RowGap / 2)
            .fillMaxWidth()
            .height(Tv.Dialog.RowHeight)
            .adInitialFocus(initialFocus),
        shape = RoundedCornerShape(Tv.Radius.Md), containerColor = AppSurfaceVar,
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = Tv.Dialog.RowPadX),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Серия ${e.episode}", color = AppTextPrimary, style = TvText.Body, maxLines = 1)
            Text(
                meta, color = AppTextHint, style = TvText.Caption, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = Tv.Space.Md),
            )
        }
    }
}

/** Подтверждение удаления. Стартовый фокус на «Отмена»: случайное двойное OK ничего не стирает. */
@Composable
fun ConfirmDeleteDialog(text: String, onConfirm: () -> Unit, onDismiss: () -> Unit, opener: ADOpener? = null) {
    ADDialog(onDismiss = onDismiss, opener = opener) {
        ADDialogCard(
            title = text, subtitle = "Файлы удалятся с устройства безвозвратно", width = Tv.Dialog.WidthM,
            actions = {
                ADDialogButton("Отмена", onDismiss, Modifier.weight(1f), initialFocus = true)
                ADDialogButton("Удалить", onConfirm, Modifier.weight(1f), danger = true)
            },
        ) {}
    }
}
