package com.techlads.composetv.phone.v2

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.techlads.composetv.data.model.ShikimoriAnime
import com.techlads.composetv.features.search.SearchState
import com.techlads.composetv.features.search.SearchViewModel
import com.techlads.composetv.phone.theme.PhonePosterImage
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.ui.common.design.adClickable

/** Поиск: белая карточка со строкой ввода, под ней результаты или недавние запросы. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PhSearchScreen(
    onSeriesClick: (Int) -> Unit,
    onClose: () -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val query by viewModel.query.collectAsState()
    val state by viewModel.state.collectAsState()
    val recent by viewModel.recent.collectAsState()
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }

    // Клавиатуру поднимаем только на пустой строке: при возврате из тайтла она не мешает.
    LaunchedEffect(Unit) { if (query.isEmpty()) focus.requestFocus() }

    Box(Modifier.fillMaxSize().background(AppPalette.bg).padding(Ph.Md)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Ph.RadiusXl)).background(AppPalette.surface)) {
            Row(Modifier.fillMaxWidth().height(56.dp).padding(start = Ph.Md), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Search, null, tint = AppPalette.textSecondary)
                BasicTextField(
                    value = query,
                    onValueChange = viewModel::setQuery,
                    singleLine = true,
                    textStyle = PhText.Heading.copy(color = AppPalette.textPrimary),
                    cursorBrush = SolidColor(AppPalette.greenPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        viewModel.searchNow()
                        viewModel.rememberQuery()
                        keyboard?.hide()
                    }),
                    modifier = Modifier.weight(1f).padding(start = Ph.Sm).focusRequester(focus),
                    decorationBox = { field ->
                        Box {
                            if (query.isEmpty()) Text("Название аниме…", color = AppPalette.textSecondary, style = PhText.Heading)
                            field()
                        }
                    },
                )
                IconButton(onClick = { if (query.isEmpty()) onClose() else viewModel.setQuery("") }) {
                    Icon(Icons.Rounded.Close, if (query.isEmpty()) "Закрыть" else "Очистить", tint = AppPalette.textSecondary)
                }
            }

            val current = state
            when {
                current is SearchState.Loading -> {
                    Divider()
                    Box(Modifier.fillMaxWidth().padding(Ph.Xl), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(24.dp), color = AppPalette.greenPrimary, strokeWidth = 2.dp)
                    }
                }
                current is SearchState.Error -> { Divider(); SearchNote(current.message) }
                current is SearchState.Success && current.items.isEmpty() -> { Divider(); SearchNote("Ничего не найдено") }
                current is SearchState.Success -> {
                    Divider()
                    LazyColumn(Modifier.weight(1f, fill = false)) {
                        items(current.items, key = { it.id }) { anime ->
                            ResultRow(anime) {
                                viewModel.rememberQuery()
                                keyboard?.hide()
                                onSeriesClick(anime.id)
                            }
                        }
                    }
                }
                query.isEmpty() && recent.isNotEmpty() -> {
                    Divider()
                    LazyColumn(Modifier.weight(1f, fill = false)) {
                        items(recent) { text ->
                            Row(
                                Modifier.fillMaxWidth().height(Ph.Touch).adClickable { viewModel.searchNow(text) }
                                    .padding(horizontal = Ph.Md),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Outlined.History, null, tint = AppPalette.textSecondary, modifier = Modifier.size(20.dp))
                                Text(text, color = AppPalette.textPrimary, style = PhText.Body, modifier = Modifier.padding(start = Ph.Md))
                            }
                        }
                        item { TextButton(onClick = viewModel::clearRecent) { Text("Очистить недавние", style = PhText.Button) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun Divider() = Box(Modifier.fillMaxWidth().height(1.dp).background(AppPalette.line))

@Composable
private fun SearchNote(text: String) =
    Text(text, color = AppPalette.textSecondary, style = PhText.Body, modifier = Modifier.padding(Ph.Lg))

@Composable
private fun ResultRow(anime: ShikimoriAnime, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().adClickable(onClick = onClick).padding(horizontal = Ph.Md, vertical = Ph.Sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PhonePosterImage(
            url = anime.image.previewUrl, contentDescription = null, fallbackLabel = anime.displayName,
            modifier = Modifier.size(40.dp, 56.dp).clip(RoundedCornerShape(Ph.RadiusSm)),
        )
        Column(Modifier.weight(1f).padding(start = Ph.Md)) {
            Text(anime.displayName, color = AppPalette.textPrimary, style = PhText.Body, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val meta = listOf(kindName(anime.kind), anime.airedOn?.take(4).orEmpty()).filter { it.isNotEmpty() }
            Text(meta.joinToString(" · "), color = AppPalette.textSecondary, style = PhText.Meta)
        }
    }
}
