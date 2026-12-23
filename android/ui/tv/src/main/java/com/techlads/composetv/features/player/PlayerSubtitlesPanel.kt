package com.techlads.composetv.features.player

import androidx.compose.ui.unit.dp
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.techlads.composetv.ui.common.design.ADPlayerHeader
import com.techlads.composetv.ui.common.design.ADPlayerPopover
import com.techlads.composetv.ui.common.design.ADPlayerRow
import com.techlads.composetv.ui.common.design.ADPlayerStepper
import com.techlads.composetv.ui.common.design.ADPlayerToggleRow
import com.techlads.composetv.widgets.adInitialFocus

/** Дорожка субтитров в списке «Выбрать из доступных». */
data class SubtitleOption(
    val text: String,
    val tag: String?,
    val selected: Boolean,
    val onPick: () -> Unit,
)

/** Допустимые значения подложки, % непрозрачности. 0 — выкл. */
val SubtitleBackdropSteps = listOf(0, 25, 50, 75, 100)

const val SUBTITLE_SIZE_MIN = 20
const val SUBTITLE_SIZE_MAX = 200
const val SUBTITLE_SIZE_STEP = 10

private val Muted = com.techlads.composetv.ui.common.design.PlayerTv.Muted

/**
 * Панель «Субтитры» (внутри ADPanel). Размер и подложка меняются прямо в серии и сразу видны на видео:
 *  • строки-степперы: влево/вправо меняют значение в самой строке («‹ 120% ›»), панель не закрывается;
 *  • размер 20–200%, шаг 10, при удержании стрелки быстрее;
 *  • подложка: Выкл / 25% / 50% / 75% / 100%;
 *  • «Сбросить размер» появляется, только если размер задан для связки «сериал + перевод»;
 *  • OK на строках «Размер» и «Подложка» перебирает значения по кругу (стрелки влево/вправо — тоже, касание ‹ › — тоже);
 *  • выбор дорожки закрывает панель ([SubtitleOption.onPick] вызывает закрытие).
 * [options] — дорожки субтитров именно текущего видеопотока (выбранная озвучка), как в плеере на ПК.
 */
@Composable
fun PlayerSubtitlesPanel(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    currentLabel: String,
    options: List<SubtitleOption>,
    sizePct: Int,
    sizeIsOverride: Boolean,
    onSizeChange: (Int) -> Unit,
    onSizeReset: () -> Unit,
    backdropPct: Int,
    onBackdropChange: (Int) -> Unit,
    maxHeight: Dp,
) {
    // Размер: строка исчезает вместе с «Сбросить размер» → фокус заранее возвращаем на степпер размера.
    val sizeReq = androidx.compose.runtime.remember { FocusRequester() }

    ADPlayerPopover(width = Tv.Player.PopWidth, modifier = Modifier.heightIn(max = maxHeight)) {
        // Заголовок-переключатель не прокручивается: он и стартовый фокус.
        ADPlayerToggleRow(
            text = "Субтитры", checked = enabled, onChange = onEnabledChange,
            modifier = Modifier.adInitialFocus(), title = true,
        )
        if (currentLabel.isNotBlank()) {
            Text(
                "Сейчас: $currentLabel", color = Muted, style = TvText.Caption, maxLines = 1,
                modifier = Modifier.padding(start = Tv.Space.Sm, bottom = Tv.Space.Xxs),
            )
        }
        Scrollable {
            ADPlayerHeader("Дорожки этого видео")
            when {
                options.isEmpty() -> Hint("В этом видео нет дорожек субтитров")
                else -> options.forEach { o ->
                    ADPlayerRow(text = o.text, selected = o.selected, tag = o.tag, onClick = o.onPick)
                }
            }

            ADPlayerHeader("Настройка")
            ADPlayerStepper(
                label = "Размер",
                value = "$sizePct%",
                canDec = sizePct > SUBTITLE_SIZE_MIN,
                canInc = sizePct < SUBTITLE_SIZE_MAX,
                onStep = { dir, rep ->
                    // Удержание: каждый третий повтор — около семи шагов в секунду вместо одного на нажатие.
                    if (rep > 0 && rep % 3 != 0) return@ADPlayerStepper true
                    onSizeChange((sizePct + dir * SUBTITLE_SIZE_STEP).coerceIn(SUBTITLE_SIZE_MIN, SUBTITLE_SIZE_MAX))
                    true
                },
                modifier = Modifier.focusRequester(sizeReq),
                // OK с пульта: следующий размер, после максимума — снова минимум.
                onClick = {
                    val next = if (sizePct >= SUBTITLE_SIZE_MAX) SUBTITLE_SIZE_MIN else sizePct + SUBTITLE_SIZE_STEP
                    onSizeChange(next.coerceIn(SUBTITLE_SIZE_MIN, SUBTITLE_SIZE_MAX))
                },
                onArrowClick = { dir ->
                    onSizeChange((sizePct + dir * SUBTITLE_SIZE_STEP).coerceIn(SUBTITLE_SIZE_MIN, SUBTITLE_SIZE_MAX))
                },
            )
            if (sizeIsOverride) {
                ADPlayerRow(
                    text = "Сбросить размер",
                    onClick = {
                        runCatching { sizeReq.requestFocus() }
                        onSizeReset()
                    },
                )
            }
            val bi = SubtitleBackdropSteps.indexOf(backdropPct).let { if (it < 0) 0 else it }
            ADPlayerStepper(
                label = "Подложка",
                value = if (SubtitleBackdropSteps[bi] == 0) "Выкл" else "${SubtitleBackdropSteps[bi]}%",
                canDec = bi > 0,
                canInc = bi < SubtitleBackdropSteps.lastIndex,
                onStep = { dir, rep ->
                    if (rep == 0) onBackdropChange(SubtitleBackdropSteps[(bi + dir).coerceIn(0, SubtitleBackdropSteps.lastIndex)])
                    true
                },
                // OK с пульта: следующее значение по кругу.
                onClick = { onBackdropChange(SubtitleBackdropSteps[(bi + 1) % SubtitleBackdropSteps.size]) },
                onArrowClick = { dir ->
                    onBackdropChange(SubtitleBackdropSteps[(bi + dir).coerceIn(0, SubtitleBackdropSteps.lastIndex)])
                },
            )
        }
    }
}

/** Прокручиваемая часть панели: список дорожек может быть длинным, а панель ограничена по высоте. */
@Composable
private fun ColumnScope.Scrollable(content: @Composable () -> Unit) {
    val scroll = rememberScrollState()
    androidx.compose.foundation.layout.Column(
        Modifier.weight(1f, fill = false).verticalScroll(scroll),
    ) { content() }
}

@Composable
private fun Hint(text: String) {
    Text(text, color = Muted, style = TvText.Caption, modifier = Modifier.padding(horizontal = Tv.Space.Sm, vertical = 5.dp))
}
