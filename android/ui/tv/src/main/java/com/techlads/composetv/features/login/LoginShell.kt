@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.techlads.composetv.features.login

import androidx.compose.ui.unit.sp
import com.techlads.composetv.ui.common.design.Tv
import com.techlads.composetv.ui.common.design.TvText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.techlads.composetv.theme.AppBg
import com.techlads.composetv.theme.AppLine
import com.techlads.composetv.theme.AppSurface
import com.techlads.composetv.theme.AppTextHint
import com.techlads.composetv.theme.AppTextPrimary
import com.techlads.composetv.theme.AppTextSecondary
import com.techlads.composetv.theme.GreenPrimary
import com.techlads.composetv.theme.GreenTintFocus
import com.techlads.composetv.ui.common.design.AD
import com.techlads.composetv.widgets.ADFillSurface
import kotlinx.coroutines.delay

/** Оболочка входа: «Anideck» 48 black, под ним карточка w600 r32 с тенью. Все цвета — токены приложения. */
@Composable
internal fun LoginShell(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(AppBg).padding(Tv.Space.Lg),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text(
            buildAnnotatedString {
                append("Ani"); withStyle(SpanStyle(color = GreenPrimary)) { append("deck") }
            },
            color = AppTextPrimary, style = TvText.Numeral, fontWeight = FontWeight.Black,
            letterSpacing = (-1.2).sp,
        )
        Spacer(Modifier.height(Tv.Space.Xxl))
        val shape = RoundedCornerShape(Tv.Space.Xxl)
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth()
                .shadow(Tv.Space.Xxl, shape, clip = false, ambientColor = Color(0x40000000), spotColor = Color(0x40000000))
                .background(AppSurface, shape).padding(40.dp),
            content = { content() },
        )
    }
}

/** Шаг 2: «Откуда смотреть?» — две крупные карточки (Anime365 / бесплатные источники), фокус на первой. */
@Composable
fun SourceChoiceContent(onAnime365: () -> Unit, onFree: () -> Unit) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { repeat(40) { if (runCatching { first.requestFocus() }.isSuccess) return@LaunchedEffect; delay(50) } }
    LoginShell {
        Text("Шаг 2 из 2", color = AppTextHint, style = TvText.Caption)
        Text(
            "Откуда смотреть?", color = AppTextPrimary, style = TvText.Title, fontWeight = FontWeight.Black,
            modifier = Modifier.padding(top = Tv.Space.Xs),
        )
        Text(
            "Источник можно сменить потом: Настройки → Источники и аккаунты.",
            color = AppTextSecondary, style = TvText.Meta, modifier = Modifier.padding(top = Tv.Space.Sm, bottom = Tv.Space.Xl),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Tv.Space.Md)) {
            SourceCard("Anime365", "Нужна подписка. Выбор перевода, субтитры и скачивание серий.", onAnime365, Modifier.weight(1f).focusRequester(first))
            SourceCard("Бесплатные источники", "AniLiberty и AnimeVost. Входить никуда не нужно.", onFree, Modifier.weight(1f))
        }
    }
}

/** Крупная карточка r16 p24 с рамкой; фокус — заливка greenTintFocus. */
@Composable
private fun SourceCard(title: String, text: String, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(Tv.Radius.Xxl)
    ADFillSurface(
        onClick = onClick, shape = shape, containerColor = AppSurface, fillColor = GreenTintFocus,
        modifier = modifier.border(BorderStroke(1.dp, AppLine), shape),
    ) {
        Column(Modifier.fillMaxWidth().padding(Tv.Space.Xl)) {
            Icon(Icons.Outlined.StarBorder, null, Modifier.size(Tv.Space.Xl), tint = GreenPrimary)
            Text(
                title, color = AppTextPrimary, style = TvText.Body, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 10.dp),
            )
            Text(text, color = AppTextSecondary, style = TvText.Meta, modifier = Modifier.padding(top = 6.dp))
        }
    }
}
