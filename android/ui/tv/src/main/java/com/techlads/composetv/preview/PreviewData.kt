package com.techlads.composetv.preview

import com.techlads.composetv.data.model.EpisodeWithTranslations
import com.techlads.composetv.data.model.ShikimoriAnime
import com.techlads.composetv.data.model.ShikimoriAnimeRef
import com.techlads.composetv.data.model.ShikimoriCharacterRole
import com.techlads.composetv.data.model.ShikimoriGenre
import com.techlads.composetv.data.model.ShikimoriPerson
import com.techlads.composetv.data.model.ShikimoriRelated
import com.techlads.composetv.data.model.ShikimoriStudio
import com.techlads.composetv.data.model.ShikimoriUserRateEntry
import com.techlads.composetv.data.model.ShikimoriUserRateShort

/**
 * Фейковые данные только для @Preview (Android Studio → Split → Build & Refresh), без сети, эмулятора и сборки APK.
 * В приложение не попадают: используются лишь из функций с @Preview. Картинок нет — вместо постера рисуется заглушка с буквой.
 */

// 960x540 dp при dpi=160 (1 dp = 1 px): на столько dp система раскладывает ТВ-панель. Чётче: "spec:width=3840px,height=2160px,dpi=640".
internal const val TV_DEVICE = "spec:width=960dp,height=540dp,dpi=160"

private val titles = listOf(
    "Сакура — собирательница карт: Прозрачные карты",
    "Тетрадь смерти",
    "Ван-Пис",
    "Магическая битва",
    "Провожающая в последний путь Фрирен",
    "Атака титанов: Финальный сезон",
    "Клинок, рассекающий демонов",
    "Благословение небожителей",
    "Госпожа Кагуя: В любви как на войне",
    "Реинкарнация безработного",
    "Человек-бензопила",
    "Dr. Stone: Новый мир",
)
private val kinds = listOf("tv", "tv", "tv", "movie", "ova", "ona")
private val statuses = listOf("ongoing", "released", "released", "anons")

internal fun previewGenres() = listOf(
    ShikimoriGenre(id = 1, name = "Action", russian = "Экшен", kind = "genre"),
    ShikimoriGenre(id = 2, name = "Adventure", russian = "Приключения", kind = "genre"),
    ShikimoriGenre(id = 3, name = "Fantasy", russian = "Фэнтези", kind = "genre"),
    ShikimoriGenre(id = 4, name = "Comedy", russian = "Комедия", kind = "genre"),
    ShikimoriGenre(id = 5, name = "Drama", russian = "Драма", kind = "genre"),
    ShikimoriGenre(id = 6, name = "Romance", russian = "Романтика", kind = "genre"),
)

internal fun previewStudios() = listOf(
    ShikimoriStudio(id = 1, name = "Madhouse"),
    ShikimoriStudio(id = 2, name = "MAPPA"),
    ShikimoriStudio(id = 3, name = "Bones"),
    ShikimoriStudio(id = 4, name = "Kyoto Animation"),
)

/** Лёгкий тайтл для сеток (каталог, «Мои списки»). */
internal fun previewAnime(i: Int): ShikimoriAnime = ShikimoriAnime(
    id = i + 1,
    name = "Anime ${i + 1}",
    russian = titles[i % titles.size],
    kind = kinds[i % kinds.size],
    airedOn = "${1998 + (i % 27)}-04-01",
    score = "${6 + (i % 4)}.${(i * 7) % 10}",
    status = statuses[i % statuses.size],
    episodes = 12 + (i % 3) * 12,
    episodesAired = 4 + (i % 9),
)

/** Полный тайтл для карточки и «Деталей». */
internal fun previewAnimeFull(): ShikimoriAnime = previewAnime(0).copy(
    id = 1,
    name = "Cardcaptor Sakura: Clear Card-hen",
    russian = "Сакура — собирательница карт: Прозрачные карты",
    kind = "tv",
    score = "8.1",
    status = "released",
    episodes = 70,
    episodesAired = 70,
    airedOn = "2018-01-07",
    releasedOn = "2018-03-24",
    rating = "pg_13",
    duration = 24,
    origin = "manga",
    description = "Сакура перешла в среднюю школу, но привычная жизнь снова нарушена: карты, которые она собирала, " +
        "начинают терять силу, а в доме появляются странные сны. Чтобы разобраться, ей придётся вновь взяться за магию.\n\n" +
        "Продолжение классического сериала: те же герои, новые испытания и неожиданные повороты.",
    genres = previewGenres().take(4),
    studios = previewStudios().take(1),
    userRate = ShikimoriUserRateShort(id = 1, score = 8, status = "watching", episodes = 17),
)

internal fun previewEntry(i: Int, status: String, episodes: Int, score: Int = 0) = ShikimoriUserRateEntry(
    id = 1000 + i,
    score = score,
    status = status,
    episodes = episodes,
    createdAt = "2026-11-01T12:00:00.000+03:00",
    updatedAt = "2026-12-1${i % 10}T12:00:00.000+03:00",
    anime = previewAnime(i),
)

internal fun previewEpisodes(count: Int = 24) = List(count) { n ->
    EpisodeWithTranslations(episodeId = 5000 + n, number = n + 1, titleEn = "Episode ${n + 1}", airedDate = "2018-01-07")
}

internal fun previewRoles() = List(8) { n ->
    ShikimoriCharacterRole(
        roles = listOf("Main"), rolesRussian = listOf(if (n < 3) "Главная роль" else "Второстепенная роль"),
        character = ShikimoriPerson(id = 100 + n, name = "Character $n", russian = listOf("Сакура Киномото", "Томоё Дайдодзи", "Сяоран Ли", "Кэроберос", "Юкито Цукиси", "Тоя Кино", "Мидзуки Каи", "Рика Сасаки")[n]),
        person = ShikimoriPerson(id = 200 + n, name = "Seiyuu $n", russian = "Сэйю $n"),
    )
}

internal fun previewRelated() = listOf(
    ShikimoriRelated(relation = "Prequel", relationRussian = "Предыстория", anime = ShikimoriAnimeRef(id = 21, name = "Cardcaptor Sakura", russian = "Сакура — собирательница карт", kind = "tv")),
    ShikimoriRelated(relation = "Sequel", relationRussian = "Продолжение", anime = ShikimoriAnimeRef(id = 22, name = "Cardcaptor Sakura Movie", russian = "Сакура: Запечатанные карты", kind = "movie")),
)
