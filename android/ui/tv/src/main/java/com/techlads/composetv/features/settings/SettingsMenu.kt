@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.settings

import com.techlads.composetv.ui.common.design.Tv
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.foundation.lazy.list.TvLazyColumn
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Switch
import androidx.tv.material3.Text
import com.techlads.composetv.features.settings.data.SettingsMenuModel
import com.techlads.composetv.widgets.FocusableItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun SettingsMenu(
    modifier: Modifier = Modifier,
    usedTopBar: StateFlow<Boolean>,
    toggleTopBar: () -> Unit,
    onMenuSelected: (SettingsMenuModel) -> Unit
) {
    val settingsMenu = remember {
        SettingsMenuData.menu
    }

    TvLazyColumn(modifier = modifier.width(200.dp)) {
        items(settingsMenu.size) {
            val item = settingsMenu[it]
            SettingsMenuItem(item) {
                onMenuSelected(item)
            }
        }
        item {
            FocusableItem(modifier = Modifier.padding(horizontal = Tv.Space.Lg, vertical = Tv.Space.Sm),
                onClick = { toggleTopBar() }) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = Tv.Space.Lg)
                ) {
                    Text(
                        text = "Top Bar",
                        modifier = Modifier.padding(horizontal = Tv.Space.Md, vertical = Tv.Space.Sm)
                    )
                    Switch(checked = usedTopBar.collectAsState().value,
                        onCheckedChange = { toggleTopBar() })
                }
            }
        }
    }
}

@Preview
@Composable
fun SettingsMenuPrev() {
    SettingsMenu(usedTopBar = MutableStateFlow(false), toggleTopBar = {}) {}
}
