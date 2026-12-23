@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.history

import androidx.compose.ui.unit.dp
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.foundation.PivotOffsets
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.foundation.lazy.list.TvLazyRow
import androidx.tv.foundation.lazy.list.itemsIndexed
import androidx.tv.foundation.lazy.list.rememberTvLazyListState
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.techlads.composetv.data.model.ShikimoriHistoryEntry
import com.techlads.composetv.features.favorites.HistoryViewModel
import com.techlads.composetv.features.home.SectionHeader
import com.techlads.composetv.theme.AppBg
import com.techlads.composetv.theme.AppSurface
import com.techlads.composetv.theme.AppTextHint
import com.techlads.composetv.theme.AppTextPrimary
import com.techlads.composetv.theme.GreenPrimary
import com.techlads.composetv.theme.PosterImage
import com.techlads.composetv.ui.common.design.AD
import com.techlads.composetv.ui.common.design.ADPosterBody
import com.techlads.composetv.utils.FocusMemory
import com.techlads.composetv.utils.PendingResume
import com.techlads.composetv.utils.WatchHistoryEntry
import com.techlads.composetv.utils.focusRestoreTarget
import com.techlads.composetv.utils.rememberFocusRestore
import com.techlads.composetv.widgets.ADDialog
import com.techlads.composetv.widgets.ADDialogCard
import com.techlads.composetv.widgets.ADDialogRow
import com.techlads.composetv.widgets.ADFillSurface
import com.techlads.composetv.widgets.ADPosterSurface
import com.techlads.composetv.widgets.RegisterSection
import com.techlads.composetv.widgets.adOpener
import com.techlads.composetv.widgets.animateToStart
import com.techlads.composetv.widgets.rememberADOpener
import kotlinx.coroutines.delay

private const val SECTION_SHIKI = "shiki"
private const val SECTION_APP = "app"

/** Сколько карточек до конца ряда остаётся, когда пора подгружать следующую порцию. */
private const val PREFETCH = 4

/**
 * История — два горизонтальных ряда с ленивой подгрузкой вбок.
 *  • «Shikimori · за 24 часа»: OK открывает страницу тайтла; долгого OK нет.
 *  • «В приложении»: OK продолжает просмотр с сохранённого места (страница тайтла сама запускает серию);
 *    долгое OK — меню «Открыть страницу тайтла» / «Убрать из истории».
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
    HistoryContent(
        shiki = shiki, shikiLoading = shikiLoading, shikiFailed = shikiFailed, app = app,
        onSeriesClick = onSeriesClick,
        onLoad = { reset -> viewModel.load(reset = reset) },
        onLoadMoreShiki = viewModel::loadMoreShiki,
        onShowMoreApp = viewModel::showMoreApp,
        onRemoveApp = viewModel::removeApp,
    )
}

/** Тот же экран без ViewModel: данные и действия приходят параметрами (нужно для @Preview, вид не менялся). */
@Composable
internal fun HistoryContent(
    shiki: List<ShikimoriHistoryEntry>,
    shikiLoading: Boolean,
    shikiFailed: Boolean,
    app: List<WatchHistoryEntry>,
    onSeriesClick: (Int) -> Unit,
    onLoad: (reset: Boolean) -> Unit = {},
    onLoadMoreShiki: () -> Unit = {},
    onShowMoreApp: () -> Unit = {},
    onRemoveApp: (Int) -> Unit = {},
) {
    // Возврат со страницы тайтла: тот же элемент того же ряда, тот же сдвиг прокрутки.
    val restore = rememberFocusRestore("history")
    val restoreShiki = restore.targetIn(SECTION_SHIKI)
    val restoreApp = restore.targetIn(SECTION_APP)

    val columnState = rememberTvLazyListState()
    val appRowState = rememberTvLazyListState()
    val shikiRowState = rememberTvLazyListState()
    val firstAppReq = remember { FocusRequester() }
    val firstShikiReq = remember { FocusRequester() }

    // Меню долгого OK: запись, для которой открыто. Opener вешается на карточку, с которой меню открывали, и остаётся на ней
    // и после закрытия (menuAnchor не сбрасывается): по закрытии фокус возвращается именно на неё.
    var menuFor by remember { mutableStateOf<WatchHistoryEntry?>(null) }
    var menuAnchor by remember { mutableStateOf<Int?>(null) }
    val menuOpener = rememberADOpener()

    LaunchedEffect(Unit) { onLoad(restore.done) }

    LaunchedEffect(shiki, restoreShiki, restore.done) {
        if (restoreShiki == null || restore.done) return@LaunchedEffect
        val i = shiki.indexOfFirst { it.target?.id == restoreShiki }
        if (i >= 0 && shikiRowState.layoutInfo.visibleItemsInfo.none { it.index == i }) shikiRowState.scrollToItem(i)
    }
    LaunchedEffect(app, restoreApp, restore.done) {
        if (restoreApp == null || restore.done) return@LaunchedEffect
        val i = app.indexOfFirst { it.animeId == restoreApp }
        if (i >= 0 && appRowState.layoutInfo.visibleItemsInfo.none { it.index == i }) appRowState.scrollToItem(i)
    }

    // «Вправо» из меню — на первую карточку верхнего непустого ряда; повторное OK на пункте — наверх.
    val enterFirst = {
        if (app.isNotEmpty()) runCatching { firstAppReq.requestFocus() }
        else runCatching { firstShikiReq.requestFocus() }
    }
    RegisterSection(
        enter = { enterFirst() },
        top = {
            columnState.animateToStart()
            androidx.compose.runtime.withFrameNanos { }
            enterFirst()
        },
    )

    val pad = Tv.Shell.PagePad
    Column(Modifier.fillMaxSize().background(AppBg)) {
        Row(
            Modifier.padding(start = pad, top = pad, bottom = Tv.Space.Xl),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Outlined.History, null, Modifier.size(Tv.Space.Xl), tint = GreenPrimary)
            Text("История", color = AppTextPrimary, style = TvText.Title, fontWeight = FontWeight.Bold)
        }

        TvLazyColumn(
            state = columnState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = pad),
            verticalArrangement = Arrangement.spacedBy(Tv.Space.Xl),
            pivotOffsets = PivotOffsets(parentFraction = AD.SCROLL_FOCUS_FRACTION),
        ) {
            // ── Shikimori · за 24 часа ──
            item(key = "shiki") {
                Column {
                    SectionHeader("Shikimori · за 24 часа", horizontalPad = true)
                    when {
                        shiki.isEmpty() && shikiLoading -> RowMessage { CircularProgressIndicator(color = GreenPrimary, modifier = Modifier.size(Tv.Space.Xl)) }
                        shiki.isEmpty() -> RowMessage {
                            Text(
                                if (shikiFailed) "Не удалось загрузить историю Shikimori" else "За последние сутки на Shikimori ничего не отмечено",
                                color = AppTextHint, style = TvText.Meta,
                            )
                        }
                        else -> TvLazyRow(
                            state = shikiRowState,
                            contentPadding = PaddingValues(horizontal = pad, vertical = Tv.Grid.RowPadV),
                            horizontalArrangement = Arrangement.spacedBy(Tv.Grid.DenseGx),
                            pivotOffsets = PivotOffsets(parentFraction = 0.12f),
                        ) {
                            itemsIndexed(shiki, key = { _, e -> e.target?.id ?: e.id }) { index, entry ->
                                // Ленивая подгрузка вбок: фокус подходит к концу ряда — тянем следующую страницу (пока укладываемся в сутки).
                                if (index >= shiki.size - PREFETCH) LaunchedEffect(shiki.size) { onLoadMoreShiki() }
                                val animeId = entry.target?.id ?: return@itemsIndexed
                                ShikiCard(
                                    entry = entry,
                                    modifier = Modifier
                                        .width(Tv.Grid.DenseMin)
                                        .then(if (index == 0) Modifier.focusRequester(firstShikiReq) else Modifier)
                                        .focusRestoreTarget(animeId == restoreShiki, restore),
                                    onClick = {
                                        FocusMemory.save("history", SECTION_SHIKI, animeId)
                                        onSeriesClick(animeId)
                                    },
                                )
                            }
                            if (shikiLoading) item(key = "shiki-spin") { RowSpinner() }
                        }
                    }
                }
            }

            // ── В приложении ──
            item(key = "app") {
                Column {
                    SectionHeader("В приложении", horizontalPad = true)
                    if (app.isEmpty()) {
                        RowMessage {
                            Text("Здесь появится то, что вы смотрели в приложении", color = AppTextHint, style = TvText.Meta)
                        }
                    } else {
                        TvLazyRow(
                            state = appRowState,
                            contentPadding = PaddingValues(horizontal = pad, vertical = Tv.Grid.RowPadV),
                            horizontalArrangement = Arrangement.spacedBy(Tv.Grid.DenseGx),
                            pivotOffsets = PivotOffsets(parentFraction = 0.12f),
                        ) {
                            itemsIndexed(app, key = { _, e -> e.animeId }) { index, entry ->
                                if (index >= app.size - PREFETCH) LaunchedEffect(app.size) { onShowMoreApp() }
                                AppCard(
                                    entry = entry,
                                    modifier = Modifier
                                        .width(Tv.Grid.DenseMin)
                                        .then(if (index == 0) Modifier.focusRequester(firstAppReq) else Modifier)
                                        .then(if (menuAnchor == entry.animeId) Modifier.adOpener(menuOpener) else Modifier)
                                        .focusRestoreTarget(entry.animeId == restoreApp, restore),
                                    // OK — продолжить с сохранённого места.
                                    onClick = {
                                        FocusMemory.save("history", SECTION_APP, entry.animeId)
                                        PendingResume.request(entry)
                                        onSeriesClick(entry.animeId)
                                    },
                                    // Долгое OK — меню действий.
                                    onLongClick = { menuAnchor = entry.animeId; menuFor = entry },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    menuFor?.let { entry ->
        ADDialog(onDismiss = { menuFor = null }, opener = menuOpener) {
            HistoryMenu(
                title = entry.title,
                onOpenTitle = {
                    menuFor = null
                    FocusMemory.save("history", SECTION_APP, entry.animeId)
                    onSeriesClick(entry.animeId)
                },
                onRemove = {
                    menuFor = null
                    onRemoveApp(entry.animeId)
                },
            )
        }
    }

    // После удаления карточки opener уже нечем вернуть фокус: ставим на первую оставшуюся карточку, иначе на верхний ряд.
    var lastAppSize by remember { mutableStateOf(app.size) }
    LaunchedEffect(app.size) {
        if (app.size < lastAppSize) {
            delay(80)
            if (app.isNotEmpty()) runCatching { firstAppReq.requestFocus() } else runCatching { firstShikiReq.requestFocus() }
        }
        lastAppSize = app.size
    }
}

@Composable
private fun RowMessage(content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(72.dp).padding(horizontal = Tv.Shell.PagePad),
        contentAlignment = Alignment.CenterStart,
    ) { content() }
}

@Composable
private fun RowSpinner() {
    Box(Modifier.width(80.dp).height(Tv.Grid.DenseMin * 1.5f), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = GreenPrimary, modifier = Modifier.size(28.dp))
    }
}

// ─── Карточки ────────────────────────────────────────────────────────────────────────────────

@Composable
private fun ShikiCard(entry: ShikimoriHistoryEntry, modifier: Modifier, onClick: () -> Unit) {
    val anime = entry.target ?: return
    val action = cleanDescription(entry.description)
    ADPosterSurface(onClick = onClick, shape = RoundedCornerShape(Tv.Radius.Md), modifier = modifier) {
        ADPosterBody(
            title = anime.displayName,
            sub = action.ifEmpty { null },
            foot = relativeLabel(entry.createdAt).ifEmpty { null },
        ) {
            PosterImage(
                url = anime.image.previewUrl, contentDescription = anime.displayName,
                fallbackLabel = anime.displayName, modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun AppCard(entry: WatchHistoryEntry, modifier: Modifier, onClick: () -> Unit, onLongClick: () -> Unit) {
    ADPosterSurface(onClick = onClick, onLongClick = onLongClick, shape = RoundedCornerShape(Tv.Radius.Md), modifier = modifier) {
        ADPosterBody(
            badge = "Серия ${entry.episode}",
            progress = entry.progress.takeIf { it > 0f },
            title = entry.title,
            sub = if (entry.completed) "Просмотрена · дальше следующая" else "Продолжить с ${formatTime(entry.positionMs)}",
            foot = relativeLabel(entry.updatedAt),
        ) {
            PosterImage(
                url = entry.posterUrl, contentDescription = entry.title,
                fallbackLabel = entry.title, modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Меню долгого OK: «Открыть страницу тайтла» / «Убрать из истории». Диалог в общем каркасе (Back закрывает, фокус заперт). */
@Composable
private fun HistoryMenu(title: String, onOpenTitle: () -> Unit, onRemove: () -> Unit) {
    ADDialogCard(
        title = title, width = Tv.Dialog.WidthM,
    ) {
        ADDialogRow("Открыть страницу тайтла", onOpenTitle, initialFocus = true)
        ADDialogRow("Убрать из истории", onRemove)
    }
}

// ─── Подписи ─────────────────────────────────────────────────────────────────────────────────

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

private fun relativeLabel(createdAt: String): String {
    val then = runCatching { java.time.OffsetDateTime.parse(createdAt) }.getOrNull() ?: return ""
    return relativeMinutes(java.time.Duration.between(then, java.time.OffsetDateTime.now()).toMinutes())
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
