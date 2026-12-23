package com.techlads.composetv.phone.v2

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.techlads.composetv.features.settings.AccountsViewModel
import com.techlads.composetv.phone.ui.screens.PhoneProfilePrefsViewModel
import com.techlads.composetv.ui.common.AppPalette
import com.techlads.composetv.ui.common.design.adClickable

private enum class Confirm { SHIKIMORI, ANIME365 }

/**
 * Профиль телефона: два аккаунта (Shikimori, Anime365) — имя и «Выйти» / «Войти», как на ТВ, —
 * а ниже блок «Настройки» с разделами. Раздел открывается здесь же (заголовок «Профиль · Раздел»), отдельного экрана нет.
 *
 * [onLoginShikimori] / [onLoginAnime365] открывают экраны входа. [onShikimoriLoggedOut] зовётся после выхода из Shikimori:
 * без него приложение не работает (списки, прогресс), поэтому ведём на вход. [onLogout] — выход из страницы
 * «Источники и аккаунты» (смена режима видео и т.п.).
 */
@Composable
fun PhProfileScreen(
    onBack: () -> Unit,
    onLoginShikimori: () -> Unit,
    onLoginAnime365: () -> Unit,
    onShikimoriLoggedOut: () -> Unit,
    onLogout: () -> Unit,
    accounts: AccountsViewModel = hiltViewModel(),
    prefsVm: PhoneProfilePrefsViewModel = hiltViewModel(),
) {
    val state by accounts.state.collectAsState()
    var page by rememberSaveable { mutableStateOf(Page.ROOT) }
    var confirm by remember { mutableStateOf<Confirm?>(null) }
    BackHandler(enabled = page != Page.ROOT) { page = Page.ROOT }

    Column(Modifier.fillMaxSize().background(AppPalette.bg)) {
        Row(Modifier.fillMaxWidth().height(Ph.TopBarHeight).padding(start = Ph.Xs), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (page == Page.ROOT) onBack() else page = Page.ROOT }) {
                Icon(Icons.Rounded.ChevronLeft, "Назад", tint = AppPalette.textPrimary)
            }
            Text("Профиль", color = AppPalette.textPrimary, style = PhText.Heading)
            if (page != Page.ROOT) {
                Text(" · ${page.title}", color = AppPalette.textSecondary, style = PhText.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        // key: у каждой страницы своя прокрутка, с начала.
        key(page) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = Ph.Xl)) {
                when (page) {
                    Page.ROOT -> {
                        PhGroup("Shikimori")
                        AccountCard(
                            name = state.shikimoriNick.ifBlank { "Shikimori" },
                            sub = if (state.shikimoriLoggedIn) {
                                listOfNotNull("Вход выполнен", state.shikimoriTitles?.let { "$it ${titlesWord(it)} в списке" }).joinToString(" · ")
                            } else "Вход не выполнен",
                            loggedIn = state.shikimoriLoggedIn,
                            onLogin = onLoginShikimori,
                            onLogout = { confirm = Confirm.SHIKIMORI },
                        )

                        PhGroup("Anime365")
                        AccountCard(
                            name = "Anime365",
                            sub = if (state.anime365LoggedIn) "Вы вошли" else "Вход не выполнен",
                            loggedIn = state.anime365LoggedIn,
                            onLogin = onLoginAnime365,
                            onLogout = { confirm = Confirm.ANIME365 },
                        )

                        PhGroup("Настройки")
                        Page.values().filter { it != Page.ROOT }.forEach { p ->
                            PhCard {
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = 56.dp).adClickable { page = p }.padding(horizontal = Ph.Md, vertical = Ph.Sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(p.title, color = AppPalette.textPrimary, style = PhText.Body, modifier = Modifier.weight(1f))
                                    Icon(Icons.Rounded.ChevronRight, null, tint = AppPalette.textSecondary)
                                }
                            }
                        }
                    }
                    Page.APP -> AppPage(prefsVm)
                    // ProfileViewModel тяжёлый (статистика), поэтому создаём его только на странице, где он нужен.
                    Page.SOURCES -> SourcesPage(prefsVm, hiltViewModel(), onLogout)
                    Page.PLAYBACK -> PlaybackPage(prefsVm)
                    Page.DATA -> DataPage()
                }
            }
        }
    }

    confirm?.let { which ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            containerColor = AppPalette.surface,
            title = { Text(if (which == Confirm.SHIKIMORI) "Выйти из Shikimori?" else "Выйти из Anime365?", style = PhText.Heading) },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    if (which == Confirm.SHIKIMORI) { accounts.logoutShikimori(); onShikimoriLoggedOut() } else accounts.logoutAnime365()
                }) { Text("Выйти") }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Отмена") } },
        )
    }
}

@Composable
private fun AccountCard(name: String, sub: String, loggedIn: Boolean, onLogin: () -> Unit, onLogout: () -> Unit) {
    PhCard {
        Row(Modifier.fillMaxWidth().padding(Ph.Md), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(AppPalette.greenTint), contentAlignment = Alignment.Center) {
                Text(name.first().uppercaseChar().toString(), color = AppPalette.greenPrimary, style = PhText.Heading)
            }
            Column(Modifier.weight(1f).padding(horizontal = Ph.Md)) {
                Text(name, color = AppPalette.textPrimary, style = PhText.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(sub, color = AppPalette.textSecondary, style = PhText.Meta, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(onClick = if (loggedIn) onLogout else onLogin, shape = RoundedCornerShape(Ph.RadiusLg)) {
                Text(if (loggedIn) "Выйти" else "Войти", color = AppPalette.textPrimary, style = PhText.Button, maxLines = 1)
            }
        }
    }
}

private fun titlesWord(n: Int): String {
    val m100 = n % 100
    val m10 = n % 10
    return when {
        m100 in 11..14 -> "тайтлов"
        m10 == 1 -> "тайтл"
        m10 in 2..4 -> "тайтла"
        else -> "тайтлов"
    }
}
