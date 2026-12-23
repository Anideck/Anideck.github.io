@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.settings.screens.about

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.techlads.composetv.features.settings.data.SettingsMenuModel
import com.techlads.composetv.features.settings.screens.PreferencesContainer
import com.techlads.composetv.theme.AppTextSecondary

@Composable
fun AboutScreen() {
    PreferencesContainer(preference = SettingsMenuModel("О приложении", "about_me")) {
        Text(
            text = "Anideck для Android TV\n\nНеофициальный клиент для просмотра аниме из нескольких источников (Anime365, AniLiberty, AnimeVost).\n\nПозволяет смотреть аниме с русскими субтитрами и озвучкой прямо на вашем телевизоре.\n\nПоддерживаются все типы переводов: озвучка, субтитры, оригинал. Быстрый просмотр, список просмотра, каталог с фильтрами и персонажи из Shikimori.",
            color = AppTextSecondary,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Preview
@Composable
private fun AboutScreenPrev() {
    AboutScreen()
}
