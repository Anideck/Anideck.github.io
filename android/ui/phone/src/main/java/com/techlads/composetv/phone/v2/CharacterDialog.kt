package com.techlads.composetv.phone.v2

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techlads.composetv.data.model.ShikimoriCharacterDetail
import com.techlads.composetv.data.model.ShikimoriPerson
import com.techlads.composetv.phone.theme.PhonePosterImage
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.ui.common.design.adClickable

/** Окно персонажа (как на ТВ): шапка, «Информация», «Описание» + «Читать полностью», «Озвучивают», «В каких аниме есть». */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CharacterDialog(character: ShikimoriPerson, roleLabel: String, detail: ShikimoriCharacterDetail?, onOpenTitle: (Int) -> Unit, onDismiss: () -> Unit) {
    val blocks = remember(detail) { parseDescBlocks(detail?.description) }
    val preview = remember(blocks) { descPreview(blocks) }
    val appearances = remember(detail) { detail?.animes.orEmpty().distinctBy { it.id } }
    val seyu = remember(detail) { detail?.seyu.orEmpty().distinctBy { it.id } }
    var showFull by remember { mutableStateOf(false) }

    DetailsDialog(onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(Ph.Md)) {
            PhonePosterImage(
                url = (detail?.image ?: character.image).originalUrl.ifBlank { character.image.previewUrl },
                contentDescription = null, fallbackLabel = character.displayName,
                modifier = Modifier.size(width = 88.dp, height = 124.dp).clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.surfaceVar),
            )
            Column(Modifier.weight(1f)) {
                Text(character.displayName, color = AppPalette.textPrimary, style = PhText.Heading)
                Text(
                    characterRoleLabel(roleLabel).ifBlank { "Персонаж" },
                    color = AppPalette.textHint, style = PhText.Meta, modifier = Modifier.padding(top = Ph.Xs),
                )
            }
        }

        val english = (detail?.name ?: character.name).takeIf { it.isNotBlank() && it != character.displayName }
        val japanese = detail?.japanese?.takeIf { it.isNotBlank() }
        val other = detail?.altname?.takeIf { it.isNotBlank() }
        if (english != null || japanese != null || other != null) {
            SectionTitle("Информация")
            Column(verticalArrangement = Arrangement.spacedBy(Ph.Sm)) {
                english?.let { InfoField("По-английски", it) }
                japanese?.let { InfoField("По-японски", it) }
                other?.let { InfoField("Другое имя", it) }
            }
        }

        if (detail == null) {
            SectionTitle("Описание")
            Text("Загрузка…", color = AppPalette.textHint, style = PhText.Meta)
        } else if (blocks.isNotEmpty()) {
            SectionTitle("Описание")
            if (preview.isNotBlank()) {
                Text(preview, color = AppPalette.textSecondary, style = DescStyle(), maxLines = 3, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(Ph.Sm))
            }
            Box(
                Modifier.height(Ph.ButtonHeight).clip(RoundedCornerShape(Ph.RadiusLg)).background(AppPalette.greenTint)
                    .adClickable { showFull = true }.padding(horizontal = Ph.Lg),
                contentAlignment = Alignment.Center,
            ) { Text("Читать полностью", color = AppPalette.textPrimary, style = PhText.Button) }
        }

        if (seyu.isNotEmpty()) {
            SectionTitle("Озвучивают")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Ph.Md), verticalArrangement = Arrangement.spacedBy(Ph.Md)) {
                seyu.forEach { who ->
                    Column(Modifier.width(80.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        PhonePosterImage(
                            url = who.image.previewUrl, contentDescription = null, fallbackLabel = who.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(64.dp).clip(CircleShape).background(AppPalette.surfaceVar),
                        )
                        Text(
                            who.displayName, color = AppPalette.textPrimary, style = PhText.Meta, textAlign = TextAlign.Center,
                            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Ph.Xs),
                        )
                    }
                }
            }
        }

        if (appearances.isNotEmpty()) {
            SectionTitle("В каких аниме есть · ${appearances.size}")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Ph.Md)) {
                items(appearances, key = { it.id }) { a ->
                    val role = a.roles.map(::characterRoleLabel).distinct().joinToString(", ")
                    RefCard(a.displayName, a.image.previewUrl, badge = null, caption = role.ifBlank { null }, width = 96.dp) { onOpenTitle(a.id) }
                }
            }
        }
    }

    if (showFull) {
        DetailsDialog(onDismiss = { showFull = false }) {
            Text(character.displayName, color = AppPalette.textPrimary, style = PhText.Heading)
            Spacer(Modifier.height(Ph.Md))
            DescBlocks(blocks, AppPalette.textPrimary)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = AppPalette.textPrimary, style = PhText.Heading, modifier = Modifier.padding(top = Ph.Lg, bottom = Ph.Sm))
}

@Composable
private fun InfoField(label: String, value: String) {
    Column {
        Text(label, color = AppPalette.textHint, style = PhText.Meta)
        Text(value, color = AppPalette.textPrimary, style = DescStyle())
    }
}

@Composable
private fun DescStyle() = PhText.Body.copy(fontSize = 13.sp, lineHeight = 20.sp)

/** Роль персонажа по-русски (Shikimori отдаёт «Main»/«Supporting»). */
private fun characterRoleLabel(role: String): String = when (role.trim().lowercase()) {
    "main" -> "Главная роль"
    "supporting" -> "Второстепенная роль"
    else -> role.trim()
}

// ─── Описание персонажа: абзацы, блочные и строчные спойлеры (разбор тот же, что на ТВ) ───

private fun String.stripBbCode(): String = replace(Regex("\\[.*?]"), "")

/** Кусок описания: абзац (внутри могут быть строчные спойлеры) или блочный спойлер с подписью. */
private sealed interface DescBlock {
    class Paragraph(val inlines: List<DescInline>) : DescBlock
    class Spoiler(val label: String, val body: List<DescBlock>) : DescBlock
}

private sealed interface DescInline {
    class Plain(val text: String) : DescInline
    class Hidden(val text: String) : DescInline
}

/** Блочный: [spoiler=подпись]…[/spoiler], а также _block и _v1. */
private val BLOCK_SPOILER_RE = Regex("""\[(spoiler(?:_block|_v1)?)(?:=([^\]]*))?](.*?)\[/\1]""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
/** Строчный: ||текст||. */
private val INLINE_SPOILER_RE = Regex("""\|\|(.+?)\|\|""", RegexOption.DOT_MATCHES_ALL)
private val PARAGRAPH_SPLIT_RE = Regex("""\n\s*\n""")
private val WORD_RE = Regex("""\S+\s*""")

/** Описание → блоки: обычный текст и спойлеры. Нет спойлеров — получится просто список абзацев. */
private fun parseDescBlocks(raw: String?): List<DescBlock> {
    if (raw.isNullOrBlank()) return emptyList()
    val out = ArrayList<DescBlock>()
    var last = 0
    for (m in BLOCK_SPOILER_RE.findAll(raw)) {
        out.addAll(parseParagraphs(raw.substring(last, m.range.first)))
        val label = m.groupValues[2].stripBbCode().trim().ifBlank { "спойлер" }
        out.add(DescBlock.Spoiler(label, parseParagraphs(m.groupValues[3])))
        last = m.range.last + 1
    }
    out.addAll(parseParagraphs(raw.substring(last)))
    return out
}

private fun parseParagraphs(text: String): List<DescBlock> =
    text.replace("\r", "").stripBbCode().split(PARAGRAPH_SPLIT_RE)
        .map { it.trim() }.filter { it.isNotEmpty() }
        .map { DescBlock.Paragraph(parseInlines(it)) }

private fun parseInlines(p: String): List<DescInline> {
    val out = ArrayList<DescInline>()
    var last = 0
    for (m in INLINE_SPOILER_RE.findAll(p)) {
        if (m.range.first > last) out.add(DescInline.Plain(p.substring(last, m.range.first)))
        out.add(DescInline.Hidden(m.groupValues[1].trim()))
        last = m.range.last + 1
    }
    if (last < p.length) out.add(DescInline.Plain(p.substring(last)))
    return out
}

/** Текст для превью на странице: абзацы без блочных спойлеров, строчные спойлеры скрыты многоточием. */
private fun descPreview(blocks: List<DescBlock>): String =
    blocks.filterIsInstance<DescBlock.Paragraph>().joinToString("\n") { p ->
        p.inlines.joinToString("") { if (it is DescInline.Plain) it.text else "…" }
    }

@Composable
private fun DescBlocks(blocks: List<DescBlock>, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(Ph.Md)) {
        blocks.forEach { b ->
            when (b) {
                is DescBlock.Paragraph -> DescParagraph(b.inlines, color)
                is DescBlock.Spoiler -> DescSpoiler(b.label, b.body)
            }
        }
    }
}

/** Абзац. Без строчных спойлеров — цельный текст; со спойлерами — слова и плашки в переносимой строке. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DescParagraph(inlines: List<DescInline>, color: Color) {
    val style = DescStyle()
    if (inlines.none { it is DescInline.Hidden }) {
        Text(inlines.joinToString("") { (it as DescInline.Plain).text }, color = color, style = style)
    } else {
        FlowRow {
            inlines.forEach { part ->
                when (part) {
                    is DescInline.Plain -> WORD_RE.findAll(part.text).forEach { w -> Text(w.value, color = color, style = style) }
                    is DescInline.Hidden -> InlineSpoiler(part.text, color)
                }
            }
        }
    }
}

/** Строчный спойлер ||текст||: плашка с прозрачным текстом, тап показывает и прячет обратно. */
@Composable
private fun InlineSpoiler(text: String, color: Color) {
    var shown by remember(text) { mutableStateOf(false) }
    Text(
        text, color = if (shown) color else Color.Transparent, style = DescStyle(),
        modifier = Modifier.clip(RoundedCornerShape(Ph.Xs))
            .background(if (shown) AppPalette.greenTint else AppPalette.surfaceVar)
            .adClickable { shown = !shown }.padding(horizontal = Ph.Xs),
    )
}

/** Блочный спойлер: кнопка «▸ подпись», тап раскрывает и сворачивает текст под ней. */
@Composable
private fun DescSpoiler(label: String, body: List<DescBlock>) {
    var open by remember { mutableStateOf(false) }
    val angle by animateFloatAsState(if (open) 90f else 0f, label = "spoiler")
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Ph.Touch).clip(RoundedCornerShape(Ph.RadiusLg))
                .background(AppPalette.greenTint).adClickable { open = !open }.padding(horizontal = Ph.Md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("▸", color = AppPalette.textPrimary, style = PhText.Meta, modifier = Modifier.rotate(angle))
            Text(
                label, color = AppPalette.textPrimary, style = PhText.Meta.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.padding(start = Ph.Sm),
            )
        }
        if (open) {
            Column(Modifier.padding(start = Ph.Md, top = Ph.Sm)) { DescBlocks(body, AppPalette.textSecondary) }
        }
    }
}
