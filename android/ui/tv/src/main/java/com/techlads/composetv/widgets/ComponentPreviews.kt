package com.techlads.composetv.widgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techlads.composetv.theme.ComposeTvTheme
import com.techlads.composetv.theme.PosterImage
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.ui.common.ThemeState
import com.techlads.composetv.ui.common.UiScaleState
import com.techlads.composetv.ui.common.design.ADButton
import com.techlads.composetv.ui.common.design.ADButtonKind
import com.techlads.composetv.ui.common.design.ADButtonSize
import com.techlads.composetv.ui.common.design.ADDownloadState
import com.techlads.composetv.ui.common.design.ADEpisodeTileBody
import com.techlads.composetv.ui.common.design.ADPosterBody
import com.techlads.composetv.ui.common.design.ADWatchedChip
import com.techlads.composetv.ui.common.design.LocalPosterFocus
import com.techlads.composetv.ui.common.design.PosterFocusScope
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText

/*
 * Галерея превью общих компонентов для Android Studio (Split → Build & Refresh), без эмулятора и сборки APK.
 * Каждый компонент в двух темах: «светлая» и «тёмная». Канвас 960×540 dp, масштаб интерфейса принудительно 1.0
 * (как в CatalogScreenPreview): то, что видно в превью, это размеры токенов как есть.
 * Данные выдуманные, картинок нет (плейсхолдер с буквой). Фокус у постера показан принудительно (пятая карточка);
 * у кнопок и переключателя фокус в статичном превью не воспроизвести, его смотреть на ТВ или в эмуляторе.
 */

private const val CANVAS = "spec:width=960dp,height=540dp,dpi=160"

/** Тема + масштаб 1.0 + фон страницы и поля страницы по токенам. */
@Composable
private fun PreviewCanvas(dark: Boolean, content: @Composable () -> Unit) {
    UiScaleState.scale = 1.0f
    ThemeState.dark = dark
    ComposeTvTheme {
        Box(
            Modifier.fillMaxSize().background(AppPalette.bg)
                .padding(horizontal = Tv.Shell.PagePad, vertical = Tv.Space.Xl),
        ) { content() }
    }
}

@Composable
private fun GalleryTitle(text: String) {
    Text(text, color = AppPalette.textHint, style = TvText.Meta, modifier = Modifier.padding(bottom = Tv.Space.Md))
}

// ─── Постеры ──────────────────────────────────────────────────────────────────

@Composable
private fun PostersGallery() {
    // Принудительный фокус: прогресс 1.0 (подъём, зум картинки, кольцо, тень).
    val focused = remember { PosterFocusScope(mutableStateOf(1f)) }
    val names = listOf(
        "Сакура — собирательница карт",
        "Семь рыцарей королевства Марронье",
        "Сасаки и Пи 2",
        "Свадьба светлячков",
        "Некий ITEM тёмной стороны",
    )
    Column {
        GalleryTitle("Постеры: покой · оценка · оценка и прогресс · новая серия · фокус")
        Row(
            Modifier.fillMaxWidth().padding(top = Tv.Space.Md),
            horizontalArrangement = Arrangement.spacedBy(Tv.Grid.Gx),
        ) {
            repeat(5) { i ->
                val card: @Composable () -> Unit = {
                    ADPosterBody(
                        modifier = Modifier.weight(1f),
                        badge = when (i) { 2, 4 -> "17/70"; 3 -> "9/12"; else -> "3/12" },
                        score = if (i >= 1) "8.19" else null,
                        note = if (i == 3) "Новая серия · САБЫ RU" else null,
                        progress = when (i) { 2, 4 -> 0.24f; 3 -> 0.75f; else -> null },
                        title = names[i],
                        sub = if (i >= 2) "Серия 18" else null,
                        foot = if (i >= 2) "остановились на 0:06" else null,
                    ) {
                        PosterImage(url = null, contentDescription = null, fallbackLabel = names[i], modifier = Modifier.fillMaxSize())
                    }
                }
                if (i == 4) CompositionLocalProvider(LocalPosterFocus provides focused) { card() } else card()
            }
        }
    }
}

@Preview(name = "Постеры · светлая", device = CANVAS, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun PostersLight() = PreviewCanvas(false) { PostersGallery() }

@Preview(name = "Постеры · тёмная", device = CANVAS, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun PostersDark() = PreviewCanvas(true) { PostersGallery() }

// ─── Кнопки и переключатель ───────────────────────────────────────────────────

@Composable
private fun ButtonsGallery() {
    val reqs = remember { List(4) { FocusRequester() } }
    Column(verticalArrangement = Arrangement.spacedBy(Tv.Space.Md)) {
        GalleryTitle("Кнопки: вид (строки) × размер (колонки), tvFocus = true. Ниже ADSegmented")
        ADButtonKind.values().forEach { kind ->
            Row(horizontalArrangement = Arrangement.spacedBy(Tv.Space.Md), verticalAlignment = Alignment.CenterVertically) {
                Text(kind.name, color = AppPalette.textHint, style = TvText.Meta, modifier = Modifier.width(88.dp))
                ADButtonSize.values().forEach { size ->
                    ADButton(text = size.name, onClick = {}, kind = kind, size = size, tvFocus = true)
                }
            }
        }
        ADSegmented(
            items = listOf(SegItem(0, "Смотрю", "7"), SegItem(1, "В планах", "7"), SegItem(2, "Просмотрено", "679"), SegItem(3, "Брошено", "14")),
            mark = 0,
            requester = { reqs[it] },
            onFocus = {},
            onClick = {},
            modifier = Modifier.padding(top = Tv.Space.Sm),
        )
    }
}

@Preview(name = "Кнопки · светлая", device = CANVAS, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun ButtonsLight() = PreviewCanvas(false) { ButtonsGallery() }

@Preview(name = "Кнопки · тёмная", device = CANVAS, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun ButtonsDark() = PreviewCanvas(true) { ButtonsGallery() }

// ─── Плитки серий ─────────────────────────────────────────────────────────────

@Composable
private fun EpisodesGallery() {
    val w = Modifier.width(Tv.Episode.TileWidth)
    Column(verticalArrangement = Arrangement.spacedBy(Tv.Space.Lg)) {
        GalleryTitle("Плитки серий: следующая · просмотрена · с прогрессом | выбор · приглушена · скачивается")
        Row(horizontalArrangement = Arrangement.spacedBy(Tv.Episode.TileGap)) {
            ADEpisodeTileBody(number = 18, modifier = w, isNext = true, quality = "Рус. сабы · 1080p", sub = "18 серия")
            ADEpisodeTileBody(number = 19, modifier = w, watched = true, quality = "RAW · 1080p", sub = "19 серия")
            ADEpisodeTileBody(number = 20, modifier = w, progress = 0.4f, quality = "Озвучка · 720p", sub = "20 серия")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Tv.Episode.TileGap)) {
            ADEpisodeTileBody(number = 21, modifier = w, selected = true, sub = "21 серия")
            ADEpisodeTileBody(number = 22, modifier = w, dim = true, sub = "22 серия")
            ADEpisodeTileBody(number = 23, modifier = w, download = ADDownloadState.RUNNING, sub = "23 серия")
        }
        // Плашка «Просмотрено» рассчитана на тёмную шапку карточки.
        Box(Modifier.background(Color(0xFF2B3A30), RoundedCornerShape(Tv.Radius.Md)).padding(Tv.Space.Md)) {
            ADWatchedChip(watched = 17, total = 70, textStyle = TvText.Meta)
        }
    }
}

@Preview(name = "Серии · светлая", device = CANVAS, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun EpisodesLight() = PreviewCanvas(false) { EpisodesGallery() }

@Preview(name = "Серии · тёмная", device = CANVAS, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun EpisodesDark() = PreviewCanvas(true) { EpisodesGallery() }

// ─── Типографика и цвета ──────────────────────────────────────────────────────

@Composable
private fun TypeRow(role: String, style: TextStyle, sample: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "$role ${style.fontSize.value.toInt()}sp", color = AppPalette.textHint, style = TvText.Meta,
            modifier = Modifier.width(112.dp),
        )
        Text(sample, color = AppPalette.textPrimary, style = style, maxLines = 1)
    }
}

@Composable
private fun TypeAndColorsGallery() {
    val colors = listOf<Pair<String, Color>>(
        "bg" to AppPalette.bg, "surface" to AppPalette.surface, "surfaceVar" to AppPalette.surfaceVar,
        "line" to AppPalette.line, "greenPrimary" to AppPalette.greenPrimary, "greenTint" to AppPalette.greenTint,
        "textPrimary" to AppPalette.textPrimary, "textHint" to AppPalette.textHint,
        "warm" to AppPalette.warm, "statusDone" to AppPalette.statusDone,
    )
    Column(verticalArrangement = Arrangement.spacedBy(Tv.Space.Xs)) {
        GalleryTitle("Лестница текста TvText и палитра AppPalette")
        TypeRow("Numeral", TvText.Numeral, "18")
        TypeRow("Hero", TvText.Hero, "Сакура — собирательница карт")
        TypeRow("Title", TvText.Title, "Смотреть сейчас")
        TypeRow("Heading", TvText.Heading, "Продолжить просмотр")
        TypeRow("Body", TvText.Body, "Однажды десятилетняя девочка по имени Сакура Киномото находит в подвале")
        TypeRow("Meta", TvText.Meta, "TV · 1998 · Завершено · Cardcaptor Sakura")
        TypeRow("Label", TvText.Label, "17/70   Следующая   RAW · 1080p")
        Row(Modifier.fillMaxWidth().padding(top = Tv.Space.Md), horizontalArrangement = Arrangement.spacedBy(Tv.Space.Sm)) {
            colors.forEach { (name, c) ->
                Column(Modifier.weight(1f)) {
                    Box(
                        Modifier.fillMaxWidth().height(28.dp).background(c, RoundedCornerShape(Tv.Radius.Sm))
                            .border(BorderStroke(1.dp, AppPalette.line), RoundedCornerShape(Tv.Radius.Sm)),
                    )
                    Text(name, color = AppPalette.textHint, style = TvText.Caption, maxLines = 1)
                }
            }
        }
    }
}

@Preview(name = "Текст и цвета · светлая", device = CANVAS, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun TypeAndColorsLight() = PreviewCanvas(false) { TypeAndColorsGallery() }

@Preview(name = "Текст и цвета · тёмная", device = CANVAS, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun TypeAndColorsDark() = PreviewCanvas(true) { TypeAndColorsGallery() }
