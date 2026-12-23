package com.techlads.composetv.phone.v2

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.techlads.composetv.data.model.ShikimoriCharacterRole
import com.techlads.composetv.data.model.ShikimoriFranchiseNode
import com.techlads.composetv.data.model.ShikimoriPerson
import com.techlads.composetv.data.model.ShikimoriPersonDetail
import com.techlads.composetv.data.model.ShikimoriScreenshot
import com.techlads.composetv.features.details.DetailState
import com.techlads.composetv.phone.theme.PhonePosterImage
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.ui.common.design.adClickable

/** Максимум позиций в ленте «Студия и создатели» (студия + люди), как на ТВ. */
private const val AUTHORS_LIMIT = 14
private const val SIMILAR_LIMIT = 10
private const val CHARACTERS_LIMIT = 30

/** Что вкладка «Подробнее» просит у окна: открыть человека, персонажа, кадр, другой тайтл и т. д. */
internal class DetailsActions(
    val onPerson: (Int) -> Unit,
    val onCharacter: (Int) -> Unit,
    val onShot: (Int) -> Unit,
    val onOpenTitle: (Int) -> Unit,
    val onScore: (Int) -> Unit,
    val onRetry: () -> Unit,
    val onJump: (String) -> Unit,
)

// ─────────────────────────────── Какие блоки есть ───────────────────────────────

/** Из «Порядка просмотра» убираем только рекламу, клипы и PV; остальное (в т. ч. новый тип) показываем — как на ТВ. */
private val WATCH_ORDER_SKIP = setOf("music", "pv", "cm", "promo", "ad")
private fun isWatchOrderKind(kind: String): Boolean = kind.trim().lowercase() !in WATCH_ORDER_SKIP

private fun watchOrderNodes(s: DetailState.Success): List<ShikimoriFranchiseNode> =
    s.franchise.filter { isWatchOrderKind(it.kind) }
        .sortedWith(compareBy({ if (it.year > 0) it.year else Int.MAX_VALUE }, { it.id }))

private fun characterRoles(s: DetailState.Success): List<ShikimoriCharacterRole> =
    s.roles.filter { it.character != null }.take(CHARACTERS_LIMIT)

private fun authorRoles(s: DetailState.Success): List<ShikimoriCharacterRole> =
    s.roles.filter { it.person != null }.take((AUTHORS_LIMIT - s.anime.studios.size).coerceAtLeast(0))

private fun relatedItems(s: DetailState.Success) = s.related.filter { it.anime != null }

/** Есть ли что показывать, кроме описания, оценки и сетки «Детали» (иначе — «Дополнительных данных нет»). */
private fun hasExtra(s: DetailState.Success): Boolean =
    s.roles.isNotEmpty() || s.screenshots.isNotEmpty() || s.related.isNotEmpty() || s.similar.isNotEmpty() ||
        s.anime.studios.isNotEmpty() || s.franchise.size > 1

/**
 * Порядок блоков (как на ТВ и в макете) и их ключи в списке: окно по ним прокручивает к разделу из полосы быстрых ссылок.
 * Индекс блока в ленте = (число элементов до вкладки) + позиция ключа в этом списке.
 */
internal fun detailsKeys(s: DetailState.Success, includeAbout: Boolean = true): List<String> = buildList {
    if (includeAbout) { add("about"); add("score") }
    add("info")
    if (!s.detailsLoaded) { add("details-status"); return@buildList }
    if (!hasExtra(s)) { add("details-empty"); return@buildList }
    add("authors")
    if (characterRoles(s).isNotEmpty()) add("chars")
    add("links")
    if (watchOrderNodes(s).size > 1) add("order")
    add("shots")
    add("refs")
}

/** Полоса быстрых ссылок: заголовок раздела → ключ блока. */
private fun jumpLinks(s: DetailState.Success): List<Pair<String, String>> = buildList {
    if (watchOrderNodes(s).size > 1) add("Порядок просмотра" to "order")
    add("Кадры" to "shots")
    add("Связанное и похожее" to "refs")
}

// ─────────────────────────────── Вкладка ───────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.detailsTab(s: DetailState.Success, loggedIn: Boolean, actions: DetailsActions, includeAbout: Boolean = true) {
    val anime = s.anime

    // Планшет показывает «О сериале» и оценку на карточке, поэтому в окне «Детали» их нет (includeAbout = false).
    if (includeAbout) {
        item(key = "about") { AboutBlock(anime.description) }
        item(key = "score") { ScoreBlock(anime.userRate?.score ?: 0, loggedIn, actions.onScore) }
    }
    item(key = "info") { InfoGrid(s) }

    if (!s.detailsLoaded) {
        item(key = "details-status") {
            Column(Modifier.fillMaxWidth().padding(Ph.Xl), horizontalAlignment = Alignment.CenterHorizontally) {
                if (s.detailsFailed) {
                    Text("Не удалось загрузить детали", color = AppPalette.textSecondary, style = PhText.Body)
                    Box(
                        Modifier.padding(top = Ph.Md).height(Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.surfaceVar)
                            .adClickable(onClick = actions.onRetry).padding(horizontal = Ph.Xl),
                        contentAlignment = Alignment.Center,
                    ) { Text("Повторить", color = AppPalette.textPrimary, style = PhText.Button) }
                } else {
                    CircularProgressIndicator(Modifier.size(28.dp), color = AppPalette.greenPrimary, strokeWidth = 3.dp)
                    Text("Загружаем детали…", color = AppPalette.textSecondary, style = PhText.Meta, modifier = Modifier.padding(top = Ph.Md))
                }
            }
        }
        return
    }
    if (!hasExtra(s)) {
        item(key = "details-empty") { Hint("Дополнительных данных нет", Modifier.padding(Ph.Xl)) }
        return
    }

    // Студия и создатели: сначала студия (без клика — своей страницы нет), дальше люди с ролями.
    val authors = authorRoles(s)
    item(key = "authors") {
        Column {
            BarHeading("Студия и создатели")
            if (anime.studios.isEmpty() && authors.isEmpty()) Hint("Нет данных")
            else HRow {
                anime.studios.take(AUTHORS_LIMIT).forEach { studio ->
                    val icon = studio.image?.takeIf { it.isNotBlank() }
                        ?.let { if (it.startsWith("http")) it else "https://${com.techlads.composetv.data.network.ShikimoriHosts.current}$it" }
                    PersonTile(icon, studio.name, "Студия", onClick = null)
                }
                authors.forEach { role ->
                    val p = role.person!!
                    PersonTile(p.image.previewUrl, p.displayName, role.primaryRole) { actions.onPerson(p.id) }
                }
            }
        }
    }

    val chars = characterRoles(s)
    if (chars.isNotEmpty()) item(key = "chars") {
        Column {
            BarHeading("Персонажи")
            HRow {
                chars.forEach { role ->
                    val c = role.character!!
                    PersonTile(c.image.previewUrl, c.displayName, role.primaryRole) { actions.onCharacter(c.id) }
                }
            }
        }
    }

    item(key = "links") {
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = Ph.Lg, vertical = Ph.Md),
            horizontalArrangement = Arrangement.spacedBy(Ph.Lg),
        ) {
            jumpLinks(s).forEach { (label, key) ->
                Text(
                    "↓ $label", color = AppPalette.greenPrimary, style = PhText.Button,
                    modifier = Modifier.clip(RoundedCornerShape(Ph.RadiusSm)).adClickable { actions.onJump(key) }.padding(vertical = Ph.Sm),
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(AppPalette.line))
    }

    val order = watchOrderNodes(s)
    if (order.size > 1) item(key = "order") {
        Column {
            BarHeading("Порядок просмотра")
            Column(Modifier.padding(horizontal = Ph.Lg), verticalArrangement = Arrangement.spacedBy(Ph.Sm)) {
                order.forEachIndexed { index, node ->
                    OrderRow(index + 1, node, current = node.id == anime.id) { if (node.id != anime.id) actions.onOpenTitle(node.id) }
                }
            }
        }
    }

    item(key = "shots") {
        Column {
            BarHeading("Кадры")
            if (s.screenshots.isEmpty()) Hint("Кадров нет")
            else LazyRow(contentPadding = PaddingValues(horizontal = Ph.Lg), horizontalArrangement = Arrangement.spacedBy(Ph.Sm)) {
                itemsIndexed(s.screenshots) { index, shot ->
                    PhonePosterImage(
                        url = shot.previewUrl, contentDescription = null, fallbackLabel = "",
                        modifier = Modifier.width(280.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(Ph.RadiusLg))
                            .background(AppPalette.surfaceVar).clickable { actions.onShot(index) },
                    )
                }
            }
        }
    }

    // «Связанное» и «Похожее» одним блоком: переключатель и сетка крупных постеров с обычной вертикальной прокруткой.
    item(key = "refs") {
        val relatedRefs = relatedItems(s).map { r ->
            val a = r.anime!!
            RefEntry(a.id, a.displayName, a.image.previewUrl, badge = null, caption = r.displayRelation)
        }
        val similarRefs = s.similar.take(SIMILAR_LIMIT).map { a ->
            RefEntry(a.id, a.displayName, a.image.previewUrl, badge = a.scoreValue?.takeIf { it > 0.0 }?.let { "★ ${a.score}" }, caption = null)
        }
        RefsBlock(relatedRefs, similarRefs, actions.onOpenTitle)
    }
}

private data class RefEntry(val id: Int, val title: String, val imageUrl: String, val badge: String?, val caption: String?)

@Composable
private fun RefsBlock(related: List<RefEntry>, similar: List<RefEntry>, onOpen: (Int) -> Unit) {
    var seg by rememberSaveable { mutableStateOf(0) } // 0 — связанное, 1 — похожее
    val both = related.isNotEmpty()
    val showRelated = both && seg == 0
    val list = if (showRelated) related else similar
    val columns = if (LocalConfiguration.current.screenWidthDp >= 600) 4 else 2

    Column {
        BarHeading(if (both) "Связанное и похожее" else "Похожее")
        if (both) {
            val shape = RoundedCornerShape(Ph.RadiusLg)
            Row(Modifier.padding(horizontal = Ph.Lg).fillMaxWidth().clip(shape).background(AppPalette.surfaceVar).padding(2.dp)) {
                listOf("Связанное · ${related.size}", "Похожее · ${similar.size}").forEachIndexed { i, label ->
                    val on = (i == 0) == showRelated
                    Box(
                        Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(Ph.RadiusSm))
                            .background(if (on) AppPalette.greenPrimary else Color.Transparent)
                            .adClickable(pressedScale = 1f) { seg = i },
                        contentAlignment = Alignment.Center,
                    ) { Text(label, color = if (on) Color.White else AppPalette.textSecondary, style = PhText.Button, maxLines = 1) }
                }
            }
            Spacer(Modifier.height(Ph.Md))
        }
        if (list.isEmpty()) {
            Hint("Похожих тайтлов нет")
        } else {
            list.chunked(columns).forEach { row ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = Ph.Lg).padding(bottom = Ph.Md),
                    horizontalArrangement = Arrangement.spacedBy(Ph.Md),
                ) {
                    row.forEach { e ->
                        Box(Modifier.weight(1f)) {
                            RefCard(e.title, e.imageUrl, badge = e.badge, caption = e.caption, width = Dp.Unspecified) { onOpen(e.id) }
                        }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

// ─────────────────────────────── Блоки ───────────────────────────────

@Composable
private fun BigHeading(text: String) {
    Text(text, color = AppPalette.textPrimary, style = PhText.Title.copy(fontSize = 22.sp, lineHeight = 28.sp))
}

/** Заголовок раздела с зелёной чертой слева, как в макете. */
@Composable
private fun BarHeading(text: String) {
    Row(Modifier.padding(start = Ph.Lg, end = Ph.Lg, top = Ph.Xl, bottom = Ph.Md), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(4.dp).height(22.dp).background(AppPalette.greenPrimary))
        Text(text, color = AppPalette.textPrimary, style = PhText.Heading.copy(fontSize = 18.sp), modifier = Modifier.padding(start = Ph.Sm))
    }
}

@Composable
private fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(text, color = AppPalette.textHint, style = PhText.Meta, modifier = modifier.padding(horizontal = Ph.Lg, vertical = Ph.Xs))
}

@Composable
private fun HRow(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Ph.Lg),
        horizontalArrangement = Arrangement.spacedBy(Ph.Md), content = content,
    )
}

private fun String.noBb(): String = replace(Regex("\\[.*?]"), "")

private val SPOILER_RE = Regex("""\[spoiler(?:=[^\]]*)?](.*?)\[/spoiler]""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

@Composable
private fun AboutBlock(description: String?) {
    // Как на ТВ: спойлеры вырезаются из основного текста и показываются только по нажатию.
    val spoilers = remember(description) {
        SPOILER_RE.findAll(description.orEmpty()).map { it.groupValues[1].noBb().trim() }.filter { it.isNotEmpty() }.toList()
    }
    val text = remember(description) { description.orEmpty().replace(SPOILER_RE, "").noBb().trim() }
    var showSpoilers by rememberSaveable(description) { mutableStateOf(false) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(horizontal = Ph.Lg).padding(top = Ph.Lg)) {
        BigHeading("О сериале")
        if (text.isEmpty() && spoilers.isEmpty()) {
            Text("Описания пока нет", color = AppPalette.textHint, style = PhText.Body, modifier = Modifier.padding(top = Ph.Sm))
        } else {
            Text(
                text, color = AppPalette.textSecondary, style = PhText.Body.copy(fontSize = 15.sp, lineHeight = 24.sp),
                maxLines = if (expanded) Int.MAX_VALUE else 5, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = Ph.Sm).clickable { expanded = !expanded },
            )
            if (text.length > 220) {
                Text(
                    if (expanded) "Свернуть" else "Читать полностью", color = AppPalette.greenPrimary, style = PhText.Button,
                    modifier = Modifier.clip(RoundedCornerShape(Ph.RadiusSm)).adClickable { expanded = !expanded }.padding(vertical = Ph.Sm),
                )
            }
        }
        if (spoilers.isNotEmpty()) {
            Text(
                if (showSpoilers) "Скрыть спойлер" else "Показать спойлер", color = AppPalette.textPrimary, style = PhText.Button,
                modifier = Modifier.padding(top = Ph.Sm).clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.greenTint)
                    .adClickable { showSpoilers = !showSpoilers }.padding(horizontal = Ph.Md, vertical = Ph.Sm),
            )
            if (showSpoilers) {
                Text(
                    spoilers.joinToString("\n\n"), color = AppPalette.textSecondary,
                    style = PhText.Body.copy(fontSize = 15.sp, lineHeight = 24.sp), modifier = Modifier.padding(top = Ph.Sm),
                )
            }
        }
    }
}

/** «Ваша оценка»: десять звёзд. Тап по текущей оценке снимает её. Без входа в Shikimori звёзды неактивны. */
@Composable
private fun ScoreBlock(score: Int, loggedIn: Boolean, onScore: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Ph.Lg).padding(top = Ph.Xl)) {
        Text("Ваша оценка", color = AppPalette.textPrimary, style = PhText.Heading)
        Row(Modifier.fillMaxWidth().padding(top = Ph.Sm)) {
            for (n in 1..10) {
                val on = n <= score
                // Цифра под звездой — чтобы не считать звезды: видно, какая за какой оценке отвечает.
                Column(
                    Modifier.weight(1f).heightIn(min = Ph.Touch).then(
                        if (loggedIn) Modifier.adClickable(pressedScale = 1f) { onScore(if (n == score) 0 else n) } else Modifier
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        if (on) Icons.Rounded.Star else Icons.Rounded.StarBorder, "Оценка $n",
                        tint = if (on) AppPalette.warm else AppPalette.textHint.copy(alpha = if (loggedIn) 1f else 0.5f),
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        n.toString(),
                        color = if (n == score) AppPalette.textPrimary else AppPalette.textHint.copy(alpha = if (loggedIn) 1f else 0.5f),
                        style = PhText.Meta,
                        fontWeight = if (n == score) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
        Text(
            when {
                !loggedIn -> "Чтобы ставить оценки, войдите в Shikimori."
                score > 0 -> "Ваша оценка: $score из 10"
                else -> "Нажмите на звезду, чтобы поставить оценку"
            },
            color = AppPalette.textHint, style = PhText.Meta,
        )
    }
}

@Composable
private fun InfoGrid(s: DetailState.Success) {
    val a = s.anime
    val format = buildList {
        val k = kindName(a.kind).ifEmpty { a.kind.uppercase() }
        if (k.isNotBlank()) add(k)
        if (a.duration > 0) add("${a.duration} мин")
    }.joinToString(" · ")
    val cells = listOf(
        "Студия" to a.studios.firstOrNull()?.name.orEmpty(),
        "Год выпуска" to ((a.airedOn ?: a.releasedOn)?.take(4).orEmpty()),
        "Формат" to format,
        "Жанры" to a.genres.joinToString(", ") { it.russian.ifBlank { it.name } },
    )
    Column(Modifier.fillMaxWidth().padding(horizontal = Ph.Lg).padding(top = Ph.Xl)) {
        BigHeading("Детали")
        cells.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth().padding(top = Ph.Lg), horizontalArrangement = Arrangement.spacedBy(Ph.Lg)) {
                pair.forEach { (k, v) ->
                    Column(Modifier.weight(1f)) {
                        Text(k, color = AppPalette.textHint, style = PhText.Meta)
                        Text(v.ifBlank { "—" }, color = AppPalette.textPrimary, style = PhText.Body, modifier = Modifier.padding(top = Ph.Xs))
                    }
                }
            }
        }
    }
}

/** Круглый портрет с подписью и ролью. [onClick] = null — просто подпись (студия). */
@Composable
private fun PersonTile(imageUrl: String?, name: String, role: String, onClick: (() -> Unit)?) {
    val shape = RoundedCornerShape(Ph.RadiusLg)
    Column(
        Modifier.width(96.dp).clip(shape).then(if (onClick != null) Modifier.adClickable(shape = shape, onClick = onClick) else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PhonePosterImage(
            url = imageUrl, contentDescription = name, fallbackLabel = name,
            modifier = Modifier.size(88.dp).clip(CircleShape).background(AppPalette.surfaceVar),
        )
        Text(name, color = AppPalette.textPrimary, style = PhText.Meta.copy(fontWeight = FontWeight.Medium), maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = Ph.Sm))
        if (role.isNotBlank()) Text(role, color = AppPalette.textHint, style = PhText.Meta, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@Composable
private fun OrderRow(number: Int, node: ShikimoriFranchiseNode, current: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(Ph.RadiusLg)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (current) AppPalette.greenTint else AppPalette.surface)
            .border(if (current) 1.5.dp else 1.dp, if (current) AppPalette.greenPrimary else AppPalette.line, shape)
            .adClickable(onClick = onClick).padding(horizontal = Ph.Md, vertical = Ph.Sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$number", color = if (current) AppPalette.greenPrimary else AppPalette.textSecondary, style = PhText.Heading, modifier = Modifier.width(28.dp))
        Column(Modifier.weight(1f)) {
            val kindLabel = kindName(node.kind).ifEmpty { node.kind.uppercase() }
            val meta = listOfNotNull(kindLabel.takeIf { it.isNotBlank() }, node.year.takeIf { it > 0 }?.toString()).joinToString(" · ")
            if (meta.isNotEmpty()) Text(meta, color = AppPalette.greenPrimary, style = PhText.Meta)
            Text(node.name, color = AppPalette.textPrimary, style = PhText.Body.copy(fontWeight = if (current) FontWeight.Bold else FontWeight.Medium), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Карточка тайтла в горизонтальной ленте: постер, оценка в углу, название и подпись (тип связи). */
@Composable
internal fun RefCard(title: String, imageUrl: String, badge: String?, caption: String?, width: Dp = 120.dp, onClick: () -> Unit) {
    val shape = RoundedCornerShape(Ph.RadiusLg)
    Column((if (width == Dp.Unspecified) Modifier.fillMaxWidth() else Modifier.width(width)).adClickable(shape = shape, onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(shape).background(AppPalette.surfaceVar)) {
            PhonePosterImage(url = imageUrl, contentDescription = title, fallbackLabel = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (badge != null) {
                Text(
                    badge, color = Color.White, style = PhText.Nav,
                    modifier = Modifier.align(Alignment.TopEnd).padding(Ph.Sm).clip(RoundedCornerShape(Ph.Xs)).background(AppPalette.warm).padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        Text(title, color = AppPalette.textPrimary, style = PhText.Button, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Ph.Sm))
        if (!caption.isNullOrBlank()) Text(caption, color = AppPalette.greenPrimary, style = PhText.Meta, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

// ─────────────────────────────── Окна ───────────────────────────────

private val RU_MONTHS_GEN = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря",
)

private fun formatBirth(d: com.techlads.composetv.data.model.ShikimoriDateParts?): String? {
    d ?: return null
    val day = d.day?.takeIf { it in 1..31 }
    val month = d.month?.takeIf { it in 1..12 }
    val year = d.year?.takeIf { it > 0 }
    return when {
        day != null && month != null && year != null -> "$day ${RU_MONTHS_GEN[month - 1]} $year"
        day != null && month != null -> "$day ${RU_MONTHS_GEN[month - 1]}"
        year != null -> "$year г."
        else -> null
    }
}

private fun worksLabel(n: Int): String {
    val m10 = n % 10
    val m100 = n % 100
    val w = when { m100 in 11..14 -> "работ"; m10 == 1 -> "работа"; m10 in 2..4 -> "работы"; else -> "работ" }
    return "$n $w"
}

/** Каркас окна поверх экрана: скруглённая панель по центру, затемнение закрывает. */
@Composable
internal fun DetailsDialog(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(Ph.RadiusXl)
        Box(Modifier.fillMaxWidth().padding(Ph.Xl), contentAlignment = Alignment.Center) {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 560.dp).clip(shape).background(AppPalette.surface)
                    .border(1.dp, AppPalette.line, shape).verticalScroll(rememberScrollState()).padding(Ph.Lg),
            ) {
                content()
                Box(
                    Modifier.padding(top = Ph.Lg).fillMaxWidth().height(Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg))
                        .background(AppPalette.surfaceVar).adClickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) { Text("Закрыть", color = AppPalette.textPrimary, style = PhText.Button) }
            }
        }
    }
}

@Composable
private fun Bullet(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Ph.Sm)) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(AppPalette.greenPrimary))
        Text(text, color = AppPalette.textPrimary, style = PhText.Meta.copy(fontWeight = FontWeight.Medium), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SmallCaps(text: String) {
    Text(text.uppercase(), color = AppPalette.textHint, style = PhText.Nav, modifier = Modifier.padding(bottom = Ph.Sm))
}

/** Окно создателя: фото, имя, должность, дата рождения, «чем занимался» (топ-3 роли) и работы с ролями. */
@Composable
internal fun PersonDialog(person: ShikimoriPerson, roleLabel: String, detail: ShikimoriPersonDetail?, onOpenTitle: (Int) -> Unit, onDismiss: () -> Unit) {
    // Одно аниме может встречаться с несколькими ролями — склеиваем (это же защищает ключи ряда от дублей).
    val works = remember(detail) {
        detail?.works.orEmpty().filter { it.anime != null }
            .groupBy { it.anime!!.id }
            .map { (_, list) -> list.first().anime!! to list.map { it.role.trim() }.filter { it.isNotBlank() }.distinct().joinToString(", ") }
    }
    val topRoles = remember(detail) {
        detail?.works.orEmpty()
            .flatMap { it.role.split(",").map { r -> r.trim() }.filter { r -> r.isNotBlank() } }
            .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(3)
    }
    DetailsDialog(onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(Ph.Md)) {
            PhonePosterImage(
                url = (detail?.image ?: person.image).let { it.originalUrl.ifBlank { person.image.previewUrl } },
                contentDescription = null, fallbackLabel = person.displayName,
                modifier = Modifier.width(84.dp).aspectRatio(3f / 4f).clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.surfaceVar),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Ph.Sm)) {
                Text(person.displayName, color = AppPalette.textPrimary, style = PhText.Heading)
                detail?.japanese?.takeIf { it.isNotBlank() }?.let { Text(it, color = AppPalette.textHint, style = PhText.Meta) }
                val job = detail?.jobTitle?.ifBlank { roleLabel } ?: roleLabel
                if (job.isNotBlank()) Bullet(job)
                formatBirth(detail?.birthOn)?.let { Bullet("Родился: $it") }
                topRoles.forEach { (role, n) -> Bullet("$role — ${worksLabel(n)}") }
            }
        }
        Spacer(Modifier.height(Ph.Lg))
        when {
            detail == null -> Text("Загрузка…", color = AppPalette.textHint, style = PhText.Meta)
            works.isEmpty() -> Text("Нет данных о работах", color = AppPalette.textHint, style = PhText.Meta)
            else -> {
                SmallCaps("Работы")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Ph.Md)) {
                    items(works, key = { it.first.id }) { (anime, role) ->
                        RefCard(anime.displayName, anime.image.previewUrl, badge = null, caption = role.ifBlank { null }, width = 96.dp) {
                            onOpenTitle(anime.id)
                        }
                    }
                }
            }
        }
    }
}

/** Просмотр кадров на весь экран: тап по краям или свайп листает, тап по центру и «×» закрывают. */
@Composable
internal fun ScreenshotGallery(shots: List<ShikimoriScreenshot>, initialIndex: Int, onDismiss: () -> Unit) {
    var index by remember { mutableStateOf(initialIndex.coerceIn(0, (shots.size - 1).coerceAtLeast(0))) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().background(Color.Black).pointerInput(shots.size) {
                var drag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { drag = 0f },
                    onDragEnd = {
                        if (drag > 80f && index > 0) index--
                        else if (drag < -80f && index < shots.size - 1) index++
                    },
                ) { _, delta -> drag += delta }
            },
        ) {
            PhonePosterImage(
                url = shots.getOrNull(index)?.originalUrl, contentDescription = null, fallbackLabel = "",
                contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize(),
            )
            Text(
                "${index + 1} / ${shots.size}", color = Color(0x99FFFFFF), style = PhText.Meta,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(Ph.Lg),
            )
            Box(Modifier.align(Alignment.TopEnd).statusBarsPadding().size(Ph.Touch).adClickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, "Закрыть", tint = Color.White)
            }
            if (index > 0) Box(Modifier.align(Alignment.CenterStart).size(Ph.Touch).adClickable { index-- }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.ChevronLeft, "Назад", tint = Color.White, modifier = Modifier.size(32.dp))
            }
            if (index < shots.size - 1) Box(Modifier.align(Alignment.CenterEnd).size(Ph.Touch).adClickable { index++ }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.ChevronRight, "Дальше", tint = Color.White, modifier = Modifier.size(32.dp))
            }
        }
    }
}

/** Постер на весь экран: щипок увеличивает (до ×4), двойной тап сбрасывает, тап по картинке без увеличения и «×» закрывают. */
@Composable
internal fun PosterViewer(url: String?, title: String, onDismiss: () -> Unit) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().background(Color.Black)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { if (scale <= 1f) onDismiss() },
                        onDoubleTap = { scale = 1f; offset = Offset.Zero },
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 4f)
                        val maxX = size.width * (scale - 1f) / 2f
                        val maxY = size.height * (scale - 1f) / 2f
                        offset = if (scale > 1f) {
                            Offset((offset.x + pan.x).coerceIn(-maxX, maxX), (offset.y + pan.y).coerceIn(-maxY, maxY))
                        } else Offset.Zero
                    }
                },
        ) {
            PhonePosterImage(
                url = url, contentDescription = title, fallbackLabel = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
            )
            Box(Modifier.align(Alignment.TopEnd).statusBarsPadding().size(Ph.Touch).adClickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, "Закрыть", tint = Color.White)
            }
        }
    }
}
