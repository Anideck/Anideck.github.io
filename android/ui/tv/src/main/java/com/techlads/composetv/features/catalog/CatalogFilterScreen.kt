@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.catalog

import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.techlads.composetv.data.model.ShikimoriGenre
import com.techlads.composetv.data.model.ShikimoriRateStatus
import com.techlads.composetv.data.model.ShikimoriStudio
import com.techlads.composetv.theme.AppLine
import com.techlads.composetv.theme.AppSurface
import com.techlads.composetv.theme.AppTextHint
import com.techlads.composetv.theme.AppTextPrimary
import com.techlads.composetv.theme.GreenPrimary
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.ui.common.design.AD
import com.techlads.composetv.ui.common.design.ADButton
import com.techlads.composetv.ui.common.design.ADButtonKind
import com.techlads.composetv.ui.common.design.ADButtonSize
import com.techlads.composetv.widgets.adInitialFocus

/**
 * Строка панели. [excluded] — «минус» (значение исключено, в запросе !значение), [round] — одиночный выбор (кружок).
 */
internal class FOpt(
    val label: String,
    val checked: Boolean,
    val toggle: () -> Unit,
    val excluded: Boolean = false,
    val round: Boolean = false,
    /** Строка-степпер («Оценка от: 7 ‹ ›»): [value] справа, влево/вправо вызывают [onStep] (-1/+1), OK — тоже +1 по кругу. */
    val value: String? = null,
    val onStep: ((Int) -> Unit)? = null,
) {
    /** Короткая форма с лямбдой в конце: FOpt(label, checked) { … } (так зовёт «Мои списки»). */
    constructor(label: String, checked: Boolean, toggle: () -> Unit) : this(label, checked, toggle, false, false)
}
internal class FSection(val key: String, val title: String, val opts: List<FOpt>)

/** Трёхпозиционный переключатель, как на ПК: включить → исключить → снять. */
private fun <T> cycle(include: Set<T>, exclude: Set<T>, v: T): Pair<Set<T>, Set<T>> = when {
    v in include -> (include - v) to (exclude + v)
    v in exclude -> include to (exclude - v)
    else -> (include + v) to exclude
}

private const val STUDIOS_MAX = 80

/** Шаг границы оценки: 1..10, «снять» — шагом ниже единицы (null); [wrap] — OK крутит по кругу 10 → null. */
private fun stepScore(cur: Int?, d: Int, wrap: Boolean): Int? {
    val n = (cur ?: 0) + d
    return when {
        n < 1 -> null
        n > 10 -> if (wrap) null else 10
        else -> n
    }
}

/** Пресеты оценки как на ПК: подпись, нижняя и верхняя граница. */
private val SCORE_PRESETS = listOf(
    Triple("Лучшее (от 8)", 8, null as Int?),
    Triple("Хорошее (7–8)", 7, 8),
    Triple("Средние (6–7)", 6, 7),
    Triple("Слабые (до 6)", null as Int?, 6),
)

/**
 * Панель фильтров каталога (по ПК): разделы — Вид, Мой список, Статус, Тип, Жанры, Демография, Темы, Год, Сезон,
 * Длительность, Возрастной рейтинг, Студия, Оценка, Контент. Большинство разделов трёхпозиционные (галка / минус / снято).
 * Применяется сразу: [onChange] вызывает вызывающий код с задержкой (см. CatalogViewModel.applyFiltersDebounced).
 *
 * @param footer строка внизу панели («Найдено: N» / «Загружено: N+»).
 * @param initialFocus куда встаёт фокус при открытии панели (первый заголовок).
 */
@Composable
internal fun CatalogFiltersPanel(
    filters: CatalogFilters,
    genres: List<ShikimoriGenre>,
    studios: List<ShikimoriStudio>,
    onChange: (CatalogFilters) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    footer: String? = null,
    initialFocus: FocusRequester? = null,
    onTableView: () -> Unit = {},
    /** «Мои списки»: без разделов «Мой список» и «Контент» (они к списку не относятся), со своими разделами в конце. */
    forMyList: Boolean = false,
    extraSections: List<FSection> = emptyList(),
    onReset: (() -> Unit)? = null,
    inline: Boolean = true,
    /** Кнопка внизу панели («Показать N»): закрывает панель. null — без кнопки. */
    footerButton: String? = null,
    footerButtonEnabled: Boolean = true,
    onFooterButton: () -> Unit = {},
) {
    val themeGenres = genres.filter { it.kind.equals("theme", true) }
    val demoGenres = genres.filter { it.kind.equals("demographic", true) }
    val plainGenres = genres.filter { !it.kind.equals("theme", true) && !it.kind.equals("demographic", true) }
    fun label(g: ShikimoriGenre) = g.russian.ifBlank { g.name }
    fun genreOpts(list: List<ShikimoriGenre>) = list.map { g ->
        FOpt(label(g), g.id in filters.genreIds, {
            val (i, e) = cycle(filters.genreIds, filters.genreEx, g.id)
            onChange(filters.copy(genreIds = i, genreEx = e))
        }, excluded = g.id in filters.genreEx)
    }

    val sections = buildList {
        // Вид: «Таблица» — вне ТВ-версии, пока нет экрана (даёт заглушку «в разработке»).
        add(FSection("view", "Вид", listOf(
            FOpt("Крупная сетка", true, {}, round = true),
            FOpt("Таблица", false, onTableView, round = true),
        )))
        if (!forMyList) {
            add(FSection("mylist", "Мой список",
                listOf(FOpt(MY_LIST_NONE_LABEL, MY_LIST_NONE in filters.myListStatusIds, {
                    onChange(filters.copy(myListStatusIds = filters.myListStatusIds.let { if (MY_LIST_NONE in it) it - MY_LIST_NONE else it + MY_LIST_NONE }))
                })) + ShikimoriRateStatus.entries.map { st ->
                    FOpt(st.title, st.apiValue in filters.myListStatusIds, {
                        onChange(filters.copy(myListStatusIds = filters.myListStatusIds.let { if (st.apiValue in it) it - st.apiValue else it + st.apiValue }))
                    })
                }))
        }
        add(FSection("status", "Статус", CATALOG_STATUS_OPTIONS.map { o ->
            FOpt(o.label, o.value in filters.statusIds, {
                val (i, e) = cycle(filters.statusIds, filters.statusEx, o.value); onChange(filters.copy(statusIds = i, statusEx = e))
            }, excluded = o.value in filters.statusEx)
        }))
        add(FSection("kind", "Тип", CATALOG_KIND_OPTIONS.map { o ->
            FOpt(o.label, o.value in filters.kindIds, {
                val (i, e) = cycle(filters.kindIds, filters.kindEx, o.value); onChange(filters.copy(kindIds = i, kindEx = e))
            }, excluded = o.value in filters.kindEx)
        }))
        if (plainGenres.isNotEmpty()) add(FSection("genres", "Жанры", genreOpts(plainGenres)))
        if (demoGenres.isNotEmpty()) add(FSection("demography", "Демография", genreOpts(demoGenres)))
        if (themeGenres.isNotEmpty()) add(FSection("themes", "Темы", genreOpts(themeGenres)))
        add(FSection("year", "Год", catalogYearOptions().map { o ->
            // Год и сезон взаимоисключаются: параметр season у Shikimori один.
            FOpt(yearLabel(o.value), o.value in filters.yearIds, {
                val (i, e) = cycle(filters.yearIds, filters.yearEx, o.value)
                onChange(filters.copy(yearIds = i, yearEx = e, seasonIds = emptySet()))
            }, excluded = o.value in filters.yearEx)
        }))
        add(FSection("season", "Сезон", recentSeasonOptions().map { o ->
            FOpt(o.label, o.value in filters.seasonIds, {
                onChange(filters.copy(seasonIds = filters.seasonIds.let { if (o.value in it) it - o.value else it + o.value }, yearIds = emptySet(), yearEx = emptySet()))
            })
        }))
        add(FSection("duration", "Длительность серии", CATALOG_DURATION_OPTIONS.map { o ->
            FOpt(o.label, o.value in filters.durationIds, {
                val (i, e) = cycle(filters.durationIds, filters.durationEx, o.value); onChange(filters.copy(durationIds = i, durationEx = e))
            }, excluded = o.value in filters.durationEx)
        }))
        add(FSection("rating", "Возрастной рейтинг", CATALOG_RATING_OPTIONS.map { o ->
            FOpt(o.label, o.value in filters.ratingIds, {
                val (i, e) = cycle(filters.ratingIds, filters.ratingEx, o.value); onChange(filters.copy(ratingIds = i, ratingEx = e))
            }, excluded = o.value in filters.ratingEx)
        }))
        add(FSection("origin", "Первоисточник", CATALOG_ORIGIN_OPTIONS.map { o ->
            FOpt(o.label, o.value in filters.originIds, {
                val (i, e) = cycle(filters.originIds, filters.originEx, o.value); onChange(filters.copy(originIds = i, originEx = e))
            }, excluded = o.value in filters.originEx)
        }))
        // Студий больше тысячи: выбранные всегда наверху, дальше по алфавиту, всего не больше STUDIOS_MAX.
        val picked = studios.filter { it.id in filters.studioIds || it.id in filters.studioEx }
        val shown = picked + studios.filter { it !in picked }.take((STUDIOS_MAX - picked.size).coerceAtLeast(0))
        add(FSection("studios", "Студия", shown.map { s ->
            FOpt(s.name, s.id in filters.studioIds, {
                val (i, e) = cycle(filters.studioIds, filters.studioEx, s.id); onChange(filters.copy(studioIds = i, studioEx = e))
            }, excluded = s.id in filters.studioEx)
        }))
        // Границы «от» и «до» целыми 1–10 (сервер принимает только целый минимум); перепутанные границы меняются местами.
        fun withScore(min: Int?, max: Int?): CatalogFilters =
            if (min != null && max != null && min > max) filters.copy(scoreMin = max, scoreMax = min)
            else filters.copy(scoreMin = min, scoreMax = max)
        add(FSection("score", "Оценка",
            SCORE_PRESETS.map { (title, min, max) ->
                val on = filters.scoreMin == min && filters.scoreMax == max
                FOpt(title, on, {
                    onChange(if (on) filters.copy(scoreMin = null, scoreMax = null) else filters.copy(scoreMin = min, scoreMax = max))
                }, round = true)
            } + listOf(
                FOpt("От", false, { onChange(withScore(stepScore(filters.scoreMin, 1, true), filters.scoreMax)) },
                    value = filters.scoreMin?.toString() ?: "—",
                    onStep = { d -> onChange(withScore(stepScore(filters.scoreMin, d, false), filters.scoreMax)) }),
                FOpt("До", false, { onChange(withScore(filters.scoreMin, stepScore(filters.scoreMax, 1, true))) },
                    value = filters.scoreMax?.toString() ?: "—",
                    onStep = { d -> onChange(withScore(filters.scoreMin, stepScore(filters.scoreMax, d, false))) }),
            )))
        if (!forMyList) add(FSection("adult", "Контент", listOf(
            FOpt("Показывать 18+", !filters.censored, { onChange(filters.copy(censored = !filters.censored)) })
        )))
        addAll(extraSections)
    }

    FiltersPanelFrame(
        sections = sections, firstOpen = null,
        onReset = onReset ?: { onChange(CatalogFilters(order = filters.order)) },
        onClose = onClose, modifier = modifier,
        inline = inline, footer = footer, initialFocus = initialFocus,
        footerButton = footerButton, footerButtonEnabled = footerButtonEnabled, onFooterButton = onFooterButton,
    )
}

/**
 * Содержимое панели (шапка + аккордеоны): общее для каталога и «Моих списков».
 *  • раскрыта одна секция: OK на заголовке раскрывает её, закрывая предыдущую, и ставит фокус на первую галочку;
 *    OK на раскрытом заголовке сворачивает её (фокус остаётся на заголовке);
 *  • OK на строке только переключает её значение: панель остаётся, секции не схлопываются;
 *  • [inline] — панель лежит в раскладке окна (без тени); иначе всплывающая (ADPanel) с тенью;
 *  • [footer] — строка внизу («Найдено: N»);
 *  • [initialFocus] — первый заголовок получает этот requester (иначе — стартовая строка ADPanel).
 */
@Composable
internal fun FiltersPanelFrame(
    sections: List<FSection>,
    firstOpen: String?,
    onReset: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    inline: Boolean = false,
    footer: String? = null,
    initialFocus: FocusRequester? = null,
    footerButton: String? = null,
    footerButtonEnabled: Boolean = true,
    onFooterButton: () -> Unit = {},
) {
    var openKey by remember { mutableStateOf(firstOpen) }
    val firstOptReq = remember { FocusRequester() }
    var focusPending by remember { mutableStateOf<String?>(null) }
    // Строки раскрытой секции ленивые и появляются через кадр-два: пробуем несколько кадров.
    LaunchedEffect(focusPending) {
        if (focusPending == null) return@LaunchedEffect
        repeat(10) {
            withFrameNanos { }
            if (runCatching { firstOptReq.requestFocus() }.isSuccess) {
                focusPending = null
                return@LaunchedEffect
            }
        }
        focusPending = null
    }
    val shape = RoundedCornerShape(Tv.Radius.Xl)
    Column(
        modifier
            .let { if (inline) it else it.shadow(Tv.Space.Xl, shape, clip = false) }
            .background(AppSurface, shape)
            .border(BorderStroke(1.dp, AppLine), shape),
    ) {
        // шапка: px16 py12, border-b
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Tv.Space.Lg, vertical = Tv.Space.Md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Фильтры", color = AppTextPrimary, style = TvText.Meta, fontWeight = FontWeight.Bold)
            ADButton(
                text = "Сбросить", onClick = onReset,
                kind = ADButtonKind.Ghost, size = ADButtonSize.Sm, tvFocus = true,
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(AppLine))

        TvLazyColumn(Modifier.weight(1f)) {
            sections.forEachIndexed { idx, sec ->
                val open = openKey == sec.key
                item(key = "h_${sec.key}") {
                    FocusItem(
                        onClick = {
                            if (open) openKey = null else { openKey = sec.key; focusPending = sec.key }
                        },
                        shape = RoundedCornerShape(0.dp),
                        modifier = Modifier.fillMaxWidth().let {
                            when {
                                idx != 0 -> it
                                initialFocus != null -> it.focusRequester(initialFocus)
                                else -> it.adInitialFocus(true)
                            }
                        },
                        padding = PaddingValues(horizontal = Tv.Space.Lg, vertical = 10.dp),
                    ) {
                        Text(
                            sec.title, color = AppTextPrimary, style = TvText.Caption,
                            fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
                        )
                        Icon(
                            if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null,
                            Modifier.size(14.dp), tint = AppTextHint,
                        )
                    }
                }
                if (open) {
                    items(sec.opts.size, key = { "o_${sec.key}_$it" }) { i ->
                        val o = sec.opts[i]
                        val step = o.onStep
                        FocusItem(
                            onClick = o.toggle, shape = RoundedCornerShape(Tv.Radius.Md),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = Tv.Space.Sm)
                                .let { if (i == 0) it.focusRequester(firstOptReq) else it }
                                .let { m ->
                                    if (step == null) m else m.onPreviewKeyEvent { e ->
                                        if (e.type != KeyEventType.KeyDown) false else when (e.key) {
                                            Key.DirectionLeft -> { step(-1); true }
                                            Key.DirectionRight -> { step(1); true }
                                            else -> false
                                        }
                                    }
                                },
                            padding = PaddingValues(horizontal = Tv.Space.Sm, vertical = 6.dp),
                        ) {
                            if (step == null) {
                                CheckBox(o.checked, o.excluded, o.round)
                                Spacer(Modifier.width(Tv.Space.Sm))
                                Text(o.label, color = AppTextPrimary, style = TvText.Caption, maxLines = 1)
                            } else {
                                Text(o.label, color = AppTextPrimary, style = TvText.Caption, modifier = Modifier.weight(1f))
                                Text("‹  ${o.value}  ›", color = AppTextPrimary, style = TvText.Caption, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    item(key = "s_${sec.key}") { Spacer(Modifier.height(Tv.Space.Sm)) }
                }
                item(key = "d_${sec.key}") { Box(Modifier.fillMaxWidth().height(1.dp).background(AppLine)) }
            }
        }

        if (footer != null) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(AppLine))
            Text(
                footer, color = AppTextHint, style = TvText.Caption,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Tv.Space.Lg, vertical = 10.dp),
            )
        }
        if (footerButton != null) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(AppLine))
            Box(Modifier.fillMaxWidth().padding(horizontal = Tv.Space.Lg, vertical = Tv.Space.Md), contentAlignment = Alignment.Center) {
                ADButton(
                    text = footerButton, onClick = onFooterButton, enabled = footerButtonEnabled,
                    kind = ADButtonKind.Primary, size = ADButtonSize.Default, tvFocus = true,
                )
            }
        }
    }
}

/** Чекбокс 16: r4, рамка 1.5; включён — зелёная заливка с галочкой; исключён — красная с минусом; [round] — кружок (одиночный выбор). */
@Composable
private fun CheckBox(on: Boolean, excluded: Boolean = false, round: Boolean = false) {
    val shape: Shape = if (round) CircleShape else RoundedCornerShape(Tv.Radius.Sm)
    val accent = if (excluded) AppPalette.red else GreenPrimary
    val filled = on || excluded
    Box(
        Modifier
            .size(Tv.Space.Lg)
            .background(if (filled) accent else Color.Transparent, shape)
            .border(BorderStroke(1.5f.dp, if (filled) accent else AppTextHint), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (excluded) Icon(Icons.Outlined.Remove, null, Modifier.size(Tv.Space.Md), tint = Color.White)
        else if (on) Icon(Icons.Outlined.Check, null, Modifier.size(Tv.Space.Md), tint = Color.White)
    }
}
