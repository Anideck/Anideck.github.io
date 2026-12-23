@file:OptIn(
    ExperimentalTvMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class,
)

package com.techlads.composetv.features.search

import com.techlads.composetv.ui.common.design.collectIsRemoteFocusedAsState
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.foundation.PivotOffsets
import androidx.tv.foundation.lazy.grid.TvGridCells
import androidx.tv.foundation.lazy.grid.TvGridItemSpan
import androidx.tv.foundation.lazy.grid.TvLazyVerticalGrid
import androidx.tv.foundation.lazy.grid.itemsIndexed
import androidx.tv.foundation.lazy.grid.rememberTvLazyGridState
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.techlads.composetv.data.model.ShikimoriAnime
import com.techlads.composetv.features.home.SectionHeader
import com.techlads.composetv.theme.AppBg
import com.techlads.composetv.theme.AppLine
import com.techlads.composetv.theme.AppSurface
import com.techlads.composetv.theme.AppTextHint
import com.techlads.composetv.theme.AppTextPrimary
import com.techlads.composetv.theme.GreenPrimary
import com.techlads.composetv.theme.GreenTint
import com.techlads.composetv.theme.GreenTintFocus
import com.techlads.composetv.theme.PosterImage
import com.techlads.composetv.ui.common.design.AD
import com.techlads.composetv.ui.common.design.ADPosterBody
import com.techlads.composetv.utils.FocusMemory
import com.techlads.composetv.utils.focusRestoreTarget
import com.techlads.composetv.utils.rememberFocusRestore
import com.techlads.composetv.widgets.ADFillSurface
import com.techlads.composetv.widgets.ADPosterSurface
import com.techlads.composetv.widgets.RegisterSection
import com.techlads.composetv.widgets.animateToStart
import kotlinx.coroutines.delay

/** Заголовок, поле и «Найдено: N» перед карточками — столько элементов сетки лежит над первым результатом. */
private const val HEADER_ITEMS = 3

/**
 * Поиск — отдельный экран раздела (не диалог): сверху поле, под ним недавние запросы или результаты сеткой, как в каталоге.
 *  • OK на поле открывает системную клавиатуру Android TV; голосовой ввод — кнопкой пульта (система подставляет текст в поле).
 *  • Поиск идёт по мере ввода с задержкой 400 мс (см. SearchViewModel); без запроса показываются недавние запросы.
 *  • Back: клавиатура открыта — закрывается; закрыта — ведёт в меню (цепочка Back главной, см. HomeScreenContent).
 */
@Composable
fun SearchScreen(
    onSeriesClick: (Int) -> Unit = {},
    viewModel: SearchViewModel = hiltViewModel()
) {
    val query by viewModel.query.collectAsState()
    val state by viewModel.state.collectAsState()
    val recent by viewModel.recent.collectAsState()
    SearchContent(
        query = query, state = state, recent = recent,
        onSeriesClick = onSeriesClick,
        onQuery = viewModel::setQuery,
        onRememberQuery = viewModel::rememberQuery,
        onSearchNow = { q -> if (q == null) viewModel.searchNow() else viewModel.searchNow(q) },
    )
}

/** Тот же экран без ViewModel: данные и действия приходят параметрами (нужно для @Preview, вид не менялся). */
@Composable
internal fun SearchContent(
    query: String,
    state: SearchState,
    recent: List<String>,
    onSeriesClick: (Int) -> Unit = {},
    onQuery: (String) -> Unit = {},
    onRememberQuery: () -> Unit = {},
    /** null — искать по текущему тексту поля, иначе по переданному запросу (недавний запрос). */
    onSearchNow: (String?) -> Unit = {},
) {
    val inputFocus = remember { FocusRequester() }
    val firstCardFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val imeVisible = WindowInsets.isImeVisible
    val gridState = rememberTvLazyGridState()

    // Возврат со страницы тайтла: тот же результат, тот же сдвиг сетки. Запрос и результаты хранит SearchViewModel.
    val restore = rememberFocusRestore("search")
    val restoreId = restore.targetIn("results")

    // Пока идёт новый поиск, прежние результаты остаются на экране (без мигания сетки при каждом символе).
    var shown by remember { mutableStateOf<List<ShikimoriAnime>>((state as? SearchState.Success)?.items.orEmpty()) }
    LaunchedEffect(state, query) {
        when {
            query.isBlank() || state is SearchState.Idle -> shown = emptyList()
            state is SearchState.Success -> shown = (state as SearchState.Success).items
        }
    }
    val loading = state is SearchState.Loading

    LaunchedEffect(shown, restoreId, restore.done) {
        if (restoreId == null || restore.done) return@LaunchedEffect
        val index = shown.indexOfFirst { it.id == restoreId }
        if (index >= 0 && gridState.layoutInfo.visibleItemsInfo.none { it.index == index + HEADER_ITEMS }) {
            gridState.scrollToItem(index + HEADER_ITEMS)
        }
    }

    // Недавний запрос: результаты появятся — фокус сразу на первую карточку (чип к этому моменту уже исчез из сетки).
    var focusFirstOnResults by remember { mutableStateOf(false) }
    LaunchedEffect(state, focusFirstOnResults) {
        if (!focusFirstOnResults || state !is SearchState.Success) return@LaunchedEffect
        focusFirstOnResults = false
        repeat(10) {
            if (runCatching { firstCardFocus.requestFocus() }.isSuccess) return@LaunchedEffect
            delay(50)
        }
    }

    fun submit() {
        onRememberQuery()
        onSearchNow(null)
        keyboard?.hide()
        focusManager.moveFocus(FocusDirection.Down)
    }

    // «Вправо» из меню — в поле; повторное OK на пункте — наверх и в поле; Back с открытой клавиатурой закрывает её, а не уводит в меню.
    RegisterSection(
        enter = { runCatching { inputFocus.requestFocus() } },
        top = {
            gridState.animateToStart()
            runCatching { inputFocus.requestFocus() }
        },
        onBack = {
            if (imeVisible) { keyboard?.hide(); true } else false
        },
    )

    BoxWithConstraints(Modifier.fillMaxSize().background(AppBg)) {
        val pad = Tv.Shell.PagePad
        val gx = Tv.Grid.Gx
        val cols = Tv.Grid.Columns

        TvLazyVerticalGrid(
            state = gridState,
            columns = TvGridCells.Fixed(cols),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = pad, vertical = pad),
            horizontalArrangement = Arrangement.spacedBy(gx),
            verticalArrangement = Arrangement.spacedBy(Tv.Grid.Gy),
            pivotOffsets = PivotOffsets(parentFraction = AD.SCROLL_FOCUS_FRACTION),
        ) {
            item(key = "title", span = { TvGridItemSpan(maxLineSpan) }) {
                Text("Поиск", color = AppTextPrimary, style = TvText.Title, fontWeight = FontWeight.Bold)
            }
            item(key = "field", span = { TvGridItemSpan(maxLineSpan) }) {
                SearchInput(
                    query = query,
                    onQuery = onQuery,
                    onSubmit = ::submit,
                    onOk = { keyboard?.show() },
                    focus = inputFocus,
                )
            }

            when {
                query.isBlank() -> if (recent.isNotEmpty()) {
                    item(key = "recent", span = { TvGridItemSpan(maxLineSpan) }) {
                        Column {
                            SectionHeader("Недавние запросы")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(Tv.Space.Md),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                recent.forEach { q ->
                                    RecentChip(q) {
                                        focusFirstOnResults = true
                                        onSearchNow(q)
                                        // Чип сейчас исчезнет вместе с блоком — заранее уводим фокус в поле, чтобы он не пропал.
                                        runCatching { inputFocus.requestFocus() }
                                    }
                                }
                            }
                        }
                    }
                }

                shown.isEmpty() && loading -> item(key = "loading", span = { TvGridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = GreenPrimary, modifier = Modifier.size(28.dp))
                    }
                }

                shown.isEmpty() && state is SearchState.Error -> item(key = "error", span = { TvGridItemSpan(maxLineSpan) }) {
                    Text("Ошибка: ${(state as SearchState.Error).message}", color = AppTextHint, style = TvText.Meta)
                }

                shown.isEmpty() && state is SearchState.Success -> item(key = "empty", span = { TvGridItemSpan(maxLineSpan) }) {
                    Text("Ничего не найдено", color = AppTextHint, style = TvText.Meta)
                }

                shown.isEmpty() -> item(key = "hint", span = { TvGridItemSpan(maxLineSpan) }) {
                    Text("Введите минимум два символа", color = AppTextHint, style = TvText.Meta)
                }

                else -> {
                    item(key = "found", span = { TvGridItemSpan(maxLineSpan) }) {
                        SectionHeader("Найдено: ${shown.size}", right = if (loading) "Ищем…" else null)
                    }
                    itemsIndexed(shown, key = { _, a -> a.id }) { index, anime ->
                        SearchResultCard(
                            anime = anime,
                            onClick = {
                                onRememberQuery()
                                FocusMemory.save("search", "results", anime.id)
                                onSeriesClick(anime.id)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (index == 0) Modifier.focusRequester(firstCardFocus) else Modifier)
                                .focusRestoreTarget(anime.id == restoreId, restore),
                        )
                    }
                }
            }
        }
    }
}

// ─── Поле ввода: h44, r8, рамка 1dp (в фокусе 2dp primary). OK открывает клавиатуру ─────────────

@Composable
private fun SearchInput(
    query: String,
    onQuery: (String) -> Unit,
    onSubmit: () -> Unit,
    onOk: () -> Unit,
    focus: FocusRequester,
) {
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsRemoteFocusedAsState()
    val shape = RoundedCornerShape(Tv.Radius.Lg)
    Row(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(AppSurface, shape)
            .border(BorderStroke(if (focused) 2.dp else 1.dp, if (focused) GreenPrimary else AppLine), shape)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Outlined.Search, null, Modifier.size(Tv.Space.Xl), tint = AppTextHint)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) Text("Введите название", color = AppTextHint, style = TvText.Heading, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, maxLines = 1)
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                interactionSource = src,
                textStyle = TextStyle(color = AppTextPrimary, fontSize = TvText.Heading.fontSize),
                cursorBrush = SolidColor(GreenPrimary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus)
                    // OK на пульте — системная клавиатура (сам по себе фокус её не открывает, чтобы стрелки не застревали в поле).
                    .onPreviewKeyEvent { e ->
                        val ok = e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter
                        if (ok && e.type == KeyEventType.KeyUp) onOk()
                        false
                    },
            )
        }
    }
}

@Composable
private fun RecentChip(text: String, onClick: () -> Unit) {
    ADFillSurface(
        onClick = onClick,
        shape = RoundedCornerShape(Tv.Radius.Md),
        containerColor = GreenTint,
        fillColor = GreenTintFocus,
    ) {
        Text(
            text, color = AppTextPrimary, style = TvText.Meta, maxLines = 1,
            modifier = Modifier.padding(horizontal = Tv.Space.Lg, vertical = Tv.Space.Sm),
        )
    }
}

// ─── Карточка результата: как в каталоге — постер 2:3, оценка, название, «тип · год» ────────────

@Composable
private fun SearchResultCard(anime: ShikimoriAnime, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val score = anime.scoreValue
    val sub = listOfNotNull(kindLabel(anime.kind), anime.airedOn?.take(4)?.takeIf { it.isNotBlank() }).joinToString(" · ")
    ADPosterSurface(onClick = onClick, shape = RoundedCornerShape(Tv.Radius.Md), modifier = modifier) {
        ADPosterBody(
            score = if (score != null && score > 0) "$score" else null,
            title = anime.displayName,
            sub = sub.ifEmpty { null },
        ) {
            PosterImage(
                url = anime.image.previewUrl,
                contentDescription = anime.displayName,
                fallbackLabel = anime.displayName,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private fun kindLabel(kind: String?): String? = when (kind) {
    null, "" -> null
    "tv" -> "TV"
    "movie" -> "Фильм"
    "ova" -> "OVA"
    "ona" -> "ONA"
    "special" -> "Спешл"
    "tv_special" -> "TV-спешл"
    "music" -> "Клип"
    "pv", "cm" -> "Ролик"
    else -> kind.uppercase()
}
