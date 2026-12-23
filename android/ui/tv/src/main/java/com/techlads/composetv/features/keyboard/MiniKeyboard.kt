@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.keyboard

import com.techlads.composetv.ui.common.design.Tv
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.KeyboardBackspace
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.tv.foundation.lazy.grid.TvGridCells
import androidx.tv.foundation.lazy.grid.TvGridItemSpan
import androidx.tv.foundation.lazy.grid.TvLazyVerticalGrid
import androidx.tv.foundation.lazy.grid.items
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.techlads.composetv.theme.ComposeTvTheme

const val KEY_BACKSPACE = "\b"
const val KEY_SEARCH    = "\n"
const val KEY_SPACE     = " "
const val KEY_CLEAR     = ""

@Composable
fun MiniKeyboard(modifier: Modifier, onKeyPress: (String) -> Unit = {}) {
    var sizeInDp by remember { mutableStateOf(DpSize.Zero) }
    val density = LocalDensity.current

    val extrasHeight by remember {
        derivedStateOf { sizeInDp.width / 7 }
    }

    Row(modifier = Modifier.padding(Tv.Space.Sm)) {
        TvLazyVerticalGrid(
            modifier = modifier.onSizeChanged {
                sizeInDp = density.run { DpSize(it.width.toDp(), it.height.toDp()) }
            },
            columns = TvGridCells.Fixed(7),
        ) {
            items(KeysGenerator.alphabet.value + KeysGenerator.specialCharV1.value) { key ->
                KeyItem(key = key.toString(), onClick = { onKeyPress(key.toString()) })
            }
            item(span = { TvGridItemSpan(2) }) {
                KeyItem(modifier = Modifier.aspectRatio(2f), onClick = { onKeyPress(KEY_SPACE) }) {
                    Icon(imageVector = Icons.Default.SpaceBar, contentDescription = "Пробел")
                }
            }
            item(span = { TvGridItemSpan(2) }) {
                KeyItem(modifier = Modifier.aspectRatio(2f), onClick = { onKeyPress(KEY_BACKSPACE) }) {
                    Icon(imageVector = Icons.Default.KeyboardBackspace, contentDescription = "Удалить")
                }
            }
            item(span = { TvGridItemSpan(2) }) {
                KeyItem(modifier = Modifier.aspectRatio(2f), onClick = { onKeyPress(KEY_SEARCH) }) {
                    Icon(imageVector = Icons.Default.Search, contentDescription = "Поиск")
                }
            }
        }
        TvLazyColumn {
            item {
                KeyItem(
                    modifier = Modifier.width(extrasHeight * 1.5f).height(extrasHeight),
                    onClick = { onKeyPress(KEY_CLEAR) }
                ) {
                    Icon(imageVector = Icons.Default.Cancel, contentDescription = "Очистить")
                }
            }
            item {
                KeyItem(
                    modifier = Modifier.width(extrasHeight * 1.5f).height(extrasHeight),
                    onClick = {}
                ) {
                    Text(text = "&123")
                }
            }
        }
    }
}

@Composable
fun KeyItem(key: Any, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    KeyItem(modifier = modifier.aspectRatio(1f), onClick = onClick) {
        Text(text = key.toString())
    }
}

@Composable
fun KeyItem(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.padding(3.dp),
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(shape = MaterialTheme.shapes.small),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}

@Preview
@Composable
fun MiniKeyboardPrev() {
    ComposeTvTheme {
        MiniKeyboard(modifier = Modifier.size(400.dp))
    }
}
