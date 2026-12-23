package com.techlads.composetv.phone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.techlads.composetv.features.search.SearchState
import com.techlads.composetv.features.search.SearchViewModel
import com.techlads.composetv.phone.theme.*
import com.techlads.composetv.phone.ui.components.ShikimoriGridAnimeCard

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SearchScreen(
    onSeriesClick: (Int) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val query by viewModel.query.collectAsState()
    val state by viewModel.state.collectAsState()
    val keyboard = LocalSoftwareKeyboardController.current

    Column(modifier = Modifier.fillMaxSize().background(PhoneBg)) {
        Text(
            "Поиск",
            fontSize = 22.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            color = PhoneTextPrimary,
            modifier = Modifier.padding(start = PhoneDim.ScreenPad, end = PhoneDim.ScreenPad, top = 12.dp, bottom = 8.dp)
        )

        // Search field
        OutlinedTextField(
            value          = query,
            onValueChange  = { viewModel.setQuery(it) },
            modifier       = Modifier.fillMaxWidth().padding(horizontal = PhoneDim.ScreenPad),
            placeholder    = { Text("Введите название аниме…", color = PhoneTextHint, fontSize = 14.sp) },
            leadingIcon    = { Icon(Icons.Rounded.Search, contentDescription = null, tint = PhoneTextHint) },
            trailingIcon   = if (query.isNotEmpty()) {
                { IconButton(onClick = { viewModel.setQuery("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = PhoneTextHint)
                } }
            } else null,
            singleLine     = true,
            shape          = RoundedCornerShape(PhoneDim.RadiusChip),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor   = PhoneGreenLight,
                unfocusedBorderColor = PhoneSurface2,
                focusedContainerColor   = PhoneSurface2,
                unfocusedContainerColor = PhoneSurface2,
                cursorColor          = PhoneGreenLight,
                focusedTextColor     = PhoneTextPrimary,
                unfocusedTextColor   = PhoneTextPrimary
            )
        )

        Spacer(Modifier.height(8.dp))

        when (state) {
            is SearchState.Idle -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.ManageSearch, contentDescription = null, tint = PhoneTextHint, modifier = Modifier.size(56.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Начните вводить название", fontSize = 14.sp, color = PhoneTextHint)
                }
            }
            is SearchState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PhoneGreenLight)
                }
            }
            is SearchState.Success -> {
                val items = (state as SearchState.Success).items
                if (items.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.SearchOff, contentDescription = null, tint = PhoneTextHint, modifier = Modifier.size(52.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Ничего не найдено", fontSize = 14.sp, color = PhoneTextHint)
                        Text("«$query»", fontSize = 12.sp, color = PhoneTextHint, modifier = Modifier.padding(top = 4.dp))
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(PhoneDim.ScreenPad),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(items, key = { it.id }) { anime ->
                            ShikimoriGridAnimeCard(anime = anime, onClick = { onSeriesClick(anime.id) })
                        }
                    }
                }
            }
            is SearchState.Error -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text((state as SearchState.Error).message, color = PhoneTextSecondary, fontSize = 13.sp)
                }
            }
        }
    }
}
