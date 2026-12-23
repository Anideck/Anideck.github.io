package com.techlads.composetv.phone.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.techlads.composetv.data.model.ShikimoriAchievement
import com.techlads.composetv.data.model.ShikimoriActivityEntry
import com.techlads.composetv.data.model.ShikimoriRateStatus
import com.techlads.composetv.features.settings.ProfileUiState
import com.techlads.composetv.features.settings.ProfileViewModel
import com.techlads.composetv.phone.theme.*

/**
 * Раньше тут же, одним длинным списком, жили и настройки воспроизведения/запуска/порядка
 * "Моих списков" + выход из аккаунта — юзер попросил вынести это в отдельный экран за
 * шестерёнкой (см. SettingsScreen.kt), а Профиль оставить только про личную статистику.
 */
@Composable
fun ProfileScreen(
    onSettingsClick: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()

    // ViewModel живёт activity-scope через saveState/restoreState нижней навигации, поэтому
    // init{} не перезапустится при повторном заходе — обновляем счётчики статусов вручную.
    LaunchedEffect(Unit) { viewModel.refreshStatusCounts() }

    // На планшете растягивать контент на всю ширину экрана выглядит разрежённо —
    // ограничиваем контентную колонку и центрируем, на телефоне это не влияет (уже уже потолка).
    Box(Modifier.fillMaxSize().background(PhoneBg), contentAlignment = Alignment.TopCenter) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = PhoneDim.ScreenPad, end = 8.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Профиль",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = PhoneTextPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onSettingsClick) {
                Icon(Icons.Rounded.Settings, contentDescription = "Настройки", tint = PhoneTextSecondary)
            }
        }

        // Avatar + name
        Row(
            modifier = Modifier.padding(horizontal = PhoneDim.ScreenPad, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AvatarBox(avatarUrl = state.avatarUrl, name = state.nickname)
            Column {
                Text(
                    text = state.nickname.ifBlank { "Гость" },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = PhoneTextPrimary
                )
                Text(
                    text = if (state.nickname.isNotBlank()) "${state.totalTitles} тайтлов · Shikimori" else "Не авторизован",
                    fontSize = 12.sp,
                    color = PhoneTextHint,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }

        // Донат-чарт статусов — вместо 6 плиток-счётчиков (перенос с TV).
        StatusDonutRow(state)

        // Время за аниме — с кубиками-лоадером, пока считаются агрегаты (перенос с TV).
        WatchTimeBlock(state)

        if (!state.aggregatesLoading && (state.topGenres.isNotEmpty() || state.topStudios.isNotEmpty())) {
            AffinitySection(state)
        }

        if (!state.aggregatesLoading && state.scoreHistogram.values.any { it > 0 }) {
            ScoreHistogramSection(state.scoreHistogram)
        }

        if (state.activity.isNotEmpty()) {
            ActivitySection(state.activity)
        }

        if (state.achievements.isNotEmpty()) {
            AchievementsSection(state.achievements)
        }

        Spacer(Modifier.height(16.dp))
    }
    }
}

// ── Донат статусов ─────────────────────────────────────────────────────────────

// Не private — переиспользуется в SettingsScreen.kt (та же секция "Мой список" при выносе
// настроек из Профиля в отдельный экран, см. допрос про правки).
fun statusColorPhone(status: ShikimoriRateStatus): androidx.compose.ui.graphics.Color = when (status) {
    ShikimoriRateStatus.WATCHING   -> StatusWatch
    ShikimoriRateStatus.REWATCHING -> StatusWatch
    ShikimoriRateStatus.COMPLETED  -> StatusDone
    ShikimoriRateStatus.PLANNED    -> StatusPlan
    ShikimoriRateStatus.ON_HOLD    -> StatusHold
    ShikimoriRateStatus.DROPPED    -> StatusDrop
}

@Composable
private fun StatusDonutRow(state: ProfileUiState) {
    Row(
        modifier = Modifier.padding(horizontal = PhoneDim.ScreenPad, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        StatusDonutChart(state.statusCounts, total = state.totalTitles, modifier = Modifier.size(96.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ShikimoriRateStatus.entries.forEach { status ->
                val count = state.statusCounts[status] ?: 0
                if (count > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(8.dp).background(statusColorPhone(status), CircleShape))
                        Text("${status.title}: $count", color = PhoneTextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusDonutChart(counts: Map<ShikimoriRateStatus, Int>, total: Int, modifier: Modifier = Modifier) {
    val strokeWidth = 15.dp
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (total <= 0) {
                drawArc(
                    color = PhoneSurface3, startAngle = 0f, sweepAngle = 360f, useCenter = false,
                    style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Butt)
                )
                return@Canvas
            }
            var startAngle = -90f
            ShikimoriRateStatus.entries.forEach { status ->
                val count = counts[status] ?: 0
                if (count <= 0) return@forEach
                val sweep = 360f * count / total
                drawArc(
                    color = statusColorPhone(status), startAngle = startAngle, sweepAngle = sweep, useCenter = false,
                    style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Butt),
                    size = Size(size.width, size.height)
                )
                startAngle += sweep
            }
        }
        Text(total.toString(), color = PhoneTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Black)
    }
}

// ── Время за аниме ──────────────────────────────────────────────────────────────

@Composable
private fun WatchTimeBlock(state: ProfileUiState) {
    Column(modifier = Modifier.padding(horizontal = PhoneDim.ScreenPad, vertical = 6.dp)) {
        SectionLabel("Время за аниме", inline = true)
        if (state.aggregatesLoading) {
            Text("Считаем время, жанры и оценки…", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = PhoneTextPrimary, modifier = Modifier.padding(top = 6.dp))
            PhoneCubeLoader(modifier = Modifier.padding(top = 9.dp))
        } else {
            val hours = state.watchTimeMinutes / 60
            val days = hours / 24
            Text(
                text = if (days > 0) "≈ $days дн. ${hours % 24} ч." else "≈ $hours ч.",
                color = PhoneTextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Black,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text("По длительности серий, где она известна", color = PhoneTextHint, fontSize = 10.5.sp, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

// ── Любимые жанры/студии ────────────────────────────────────────────────────────

@Composable
private fun AffinitySection(state: ProfileUiState) {
    if (state.topGenres.isNotEmpty()) {
        SectionLabel("Любимые жанры")
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = PhoneDim.ScreenPad), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.topGenres.forEach { (name, count) -> AffinityChip(name, count) }
        }
    }
    if (state.topStudios.isNotEmpty()) {
        SectionLabel("Любимые студии")
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = PhoneDim.ScreenPad, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.topStudios.take(5).forEach { (name, count) -> AffinityChip(name, count) }
        }
    }
}

@Composable
private fun AffinityChip(label: String, count: Int) {
    Box(Modifier.background(PhoneSurface2, RoundedCornerShape(999.dp)).padding(horizontal = 12.dp, vertical = 7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(label, color = PhoneTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(count.toString(), color = PhoneGreen, fontSize = 12.sp, fontWeight = FontWeight.Black)
        }
    }
}

// ── Гистограмма своих оценок ─────────────────────────────────────────────────

@Composable
private fun ScoreHistogramSection(histogram: Map<Int, Int>) {
    SectionLabel("Мои оценки")
    val maxValue = histogram.values.maxOrNull()?.coerceAtLeast(1) ?: 1
    Row(
        modifier = Modifier.fillMaxWidth().height(88.dp).padding(horizontal = PhoneDim.ScreenPad, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        (1..10).forEach { score ->
            val count = histogram[score] ?: 0
            val heightFraction = count.toFloat() / maxValue
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(if (count > 0) heightFraction.coerceIn(0.06f, 1f) else 0f)
                            .background(scoreBarColorPhone(score), RoundedCornerShape(3.dp))
                    )
                }
                Text(score.toString(), color = PhoneTextHint, fontSize = 11.sp)
            }
        }
    }
}

private fun scoreBarColorPhone(score: Int): androidx.compose.ui.graphics.Color = when {
    score >= 8 -> PhoneGreen
    score >= 5 -> PhoneAmber
    else       -> PhoneRed
}

// ── Активность ───────────────────────────────────────────────────────────────

@Composable
private fun ActivitySection(activity: List<ShikimoriActivityEntry>) {
    SectionLabel("Активность на сайте")
    val maxValue = activity.maxOfOrNull { it.value }?.coerceAtLeast(1) ?: 1
    Row(
        modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = PhoneDim.ScreenPad, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        activity.takeLast(30).forEach { entry ->
            val heightFraction = entry.value.toFloat() / maxValue
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(heightFraction.coerceIn(0.03f, 1f))
                    .background(PhoneGreen.copy(alpha = 0.8f), RoundedCornerShape(2.dp))
            )
        }
    }
}

// ── Достижения ────────────────────────────────────────────────────────────────

@Composable
private fun AchievementsSection(achievements: List<ShikimoriAchievement>) {
    SectionLabel("Достижения Shikimori")
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = PhoneDim.ScreenPad, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        achievements.forEach { ach -> AchievementBadge(ach) }
    }
}

@Composable
private fun AchievementBadge(achievement: ShikimoriAchievement) {
    val levelColor = when (achievement.level) {
        1    -> androidx.compose.ui.graphics.Color(0xFFCD7F32)
        2    -> androidx.compose.ui.graphics.Color(0xFFB0BEC5)
        else -> androidx.compose.ui.graphics.Color(0xFFFFD700)
    }
    val name = achievementNamePhone(achievement.nid)

    Column(
        modifier = Modifier
            .width(104.dp)
            .background(PhoneSurface, RoundedCornerShape(PhoneDim.RadiusCard))
            .border(1.dp, PhoneSurface3, RoundedCornerShape(PhoneDim.RadiusCard))
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(3) { i ->
                Box(
                    Modifier
                        .size(7.dp)
                        .background(if (i < achievement.level) levelColor else PhoneSurface3, CircleShape)
                )
            }
        }
        Text(
            text = name,
            color = PhoneTextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "Ур. ${achievement.level}",
            color = levelColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
        )
    }
}

private fun achievementNamePhone(nid: String): String = when (nid) {
    "animelist"  -> "Аниме-список"
    "mangalist"  -> "Манга-список"
    "franchise"  -> "Франшизы"
    "author"     -> "Авторы"
    "genre"      -> "Жанры"
    "years_anime"-> "Лет за аниме"
    "comments"   -> "Комментарии"
    "critiques"  -> "Рецензии"
    "collections"-> "Коллекции"
    "clubs"      -> "Клубы"
    else         -> nid.replace("_", " ").replaceFirstChar { it.uppercase() }
}

// ── Общие ─────────────────────────────────────────────────────────────────────

@Composable
private fun AvatarBox(avatarUrl: String, name: String) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(PhoneGreenBg)
            .border(2.dp, PhoneGreenLight, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (avatarUrl.isNotBlank()) {
            AsyncImage(model = avatarUrl, contentDescription = name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Text(
                text = name.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = PhoneGreenLight
            )
        }
    }
}

@Composable
private fun SectionLabel(title: String, inline: Boolean = false) {
    Text(
        text = title.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = PhoneTextHint,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(
            start = PhoneDim.ScreenPad,
            top = if (inline) 0.dp else 14.dp,
            bottom = if (inline) 0.dp else 4.dp
        )
    )
}

