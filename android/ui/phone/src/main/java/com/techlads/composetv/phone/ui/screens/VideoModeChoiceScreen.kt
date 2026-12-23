package com.techlads.composetv.phone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techlads.composetv.phone.theme.PhoneBg
import com.techlads.composetv.phone.theme.PhoneDim
import com.techlads.composetv.phone.theme.PhoneSurface
import com.techlads.composetv.phone.theme.PhoneSurface2
import com.techlads.composetv.phone.theme.PhoneTextHint
import com.techlads.composetv.phone.theme.PhoneTextPrimary
import com.techlads.composetv.phone.theme.PhoneTextSecondary

/**
 * Показывается один раз, на чистой установке после входа в Shikimori: откуда брать видео.
 * Выбор можно поменять в настройках.
 */
@Composable
fun VideoModeChoiceScreen(
    onAnime365: () -> Unit,
    onFree: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(PhoneBg), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(PhoneDim.ScreenPad),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Откуда смотреть?", fontSize = 26.sp, fontWeight = FontWeight.Black, color = PhoneTextPrimary)
            Text("Это можно поменять потом в настройках.", fontSize = 14.sp, color = PhoneTextHint)
            Spacer(Modifier.height(8.dp))
            ChoiceCard(
                title = "Anime365",
                text = "Нужен аккаунт Anime365. Самая полная коллекция, много озвучек и субтитров.",
                onClick = onAnime365,
            )
            ChoiceCard(
                title = "Бесплатные источники",
                text = "Без аккаунта: AniLiberty и AnimeVost. Каталог меньше, зато бесплатно.",
                onClick = onFree,
            )
        }
    }
}

@Composable
private fun ChoiceCard(title: String, text: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(PhoneSurface)
            .border(1.dp, PhoneSurface2, shape)
            .clickable(onClick = onClick)
            .padding(20.dp),
    ) {
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Black, color = PhoneTextPrimary)
        Spacer(Modifier.height(8.dp))
        Text(text, fontSize = 14.sp, color = PhoneTextSecondary, lineHeight = 20.sp)
    }
}
