package com.techlads.composetv.ui.common.design

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techlads.composetv.ui.common.R

/**
 * Токены ТВ-интерфейса в ОБЫЧНЫХ dp/sp. Никаких множителей u и textBoost.
 *
 * Канвас — 960×540 dp. Android сам выбирает плотность под панель (720p / 1080p / 4K), так что
 * ширина экрана в dp на любом стандартном ТВ ≈ 960, и эти значения выглядят одинаково везде.
 * Поэтому здесь нельзя: считать от ширины экрана, задавать пороги в пикселях, умножать на коэффициенты.
 *
 * Правила:
 *  - экраны берут размеры ТОЛЬКО отсюда (никаких `24.dp` / `14.sp` внутри экранов);
 *  - шрифты — только из [TvText]; минимум [TvText.MIN_SP];
 *  - отступы — только из [Tv.Space] (сетка 4 dp).
 *
 * Эталон — ПК-версия (frame-ui): шрифт Inter, лестница текста и сетка берутся оттуда 1 px = 1 dp; мельче 12 sp текст не опускается.
 * Остальные значения — первый проход из AD.* (CSS px × 0.625).
 * Анимации (AD.MOTION_*), фокус-стили (ADFocus.kt) и цвета остаются как есть.
 */
object Tv {

    /** Опорный канвас. Нужен для расчётов/превью, в раскладке напрямую не используется. */
    object Canvas {
        const val WIDTH_DP = 960
        const val HEIGHT_DP = 540
    }

    /** Безопасная зона (overscan): 5% по краям. Фон можно рисовать до края, контент и фокус — внутри. */
    object Safe {
        val H: Dp = 48.dp
        val V: Dp = 27.dp
    }

    /** Сетка отступов 4 dp. */
    object Space {
        val Xxs: Dp = 2.dp
        val Xs: Dp = 4.dp
        val Sm: Dp = 8.dp
        val Md: Dp = 12.dp
        val Lg: Dp = 16.dp
        val Xl: Dp = 24.dp
        val Xxl: Dp = 32.dp
        val Xxxl: Dp = 48.dp
    }

    object Radius {
        val Sm: Dp = 4.dp
        val Md: Dp = 6.dp
        val Lg: Dp = 8.dp
        val Xl: Dp = 12.dp
        val Xxl: Dp = 16.dp
        val Pill: Dp = 99.dp
    }

    /** Кнопки: высота под текст [TvText.Meta]/[TvText.Body] + вертикальные отступы. */
    object Button {
        val HeightXs: Dp = 28.dp;   val PadXs: Dp = 8.dp
        val HeightSm: Dp = 32.dp;   val PadSm: Dp = 12.dp
        val Height: Dp = 40.dp;     val Pad: Dp = 16.dp
        val HeightLg: Dp = 48.dp;   val PadLg: Dp = 24.dp
        val HeightHero: Dp = 38.dp; val PadHero: Dp = 16.dp
        val Icon: Dp = 40.dp
        val RoundIcon: Dp = 32.dp
        val Arrow: Dp = 40.dp
    }

    /** Переключатель разделов (ADSegmented). */
    object Segmented {
        val Pad: Dp = 4.dp
        val Gap: Dp = 2.dp
        val CountGap: Dp = 8.dp
    }

    /** Оболочка: боковое меню и поля страницы. */
    object Shell {
        val RailWidth: Dp = 56.dp
        val RailWidthExpanded: Dp = 200.dp
        val RailButton: Dp = 40.dp
        /** Поля страницы слева/справа внутри безопасной зоны. */
        val PagePad: Dp = 32.dp
    }

    /** Диалоги: считаются под холст 960×540 с безопасными полями (высота ≤ 540 − 2·27 = 486 dp). */
    object Dialog {
        val Pad: Dp = 20.dp
        val RowHeight: Dp = 44.dp
        val RowGap: Dp = 4.dp
        val RowPadX: Dp = 16.dp
        val ActionHeight: Dp = 44.dp
        /** Компактные диалоги (меню у кнопок шапки карточки: статус, озвучка, источник): уже и ниже обычных. */
        val CompactPad: Dp = 16.dp
        val CompactRowHeight: Dp = 36.dp
        val CompactActionHeight: Dp = 36.dp
        val WidthCompact: Dp = 340.dp
        val WidthCompactWide: Dp = 400.dp
        val WidthS: Dp = 360.dp
        val WidthM: Dp = 440.dp
        val WidthL: Dp = 520.dp
    }

    /** Состояния «пусто / ошибка / загрузка». */
    object Feedback {
        val EmptyHeight: Dp = 120.dp
        val Spinner: Dp = 32.dp
        val SpinnerColumnWidth: Dp = 80.dp
    }

    /** Сетки постеров. Число колонок = floor((W − 2·pad + gx) / (min + gx)), считается от реальной ширины. */
    object Grid {
        /**
         * Колонок в сетке постеров (главная, каталог, мой список, поиск) на любом ТВ. Карточка тянется по ширине колонки,
         * а не колонки считаются от минимальной ширины карточки: ширина экрана в dp у ТВ разная (960…1440), и по порогу
         * на широком экране выходило 6–10 колонок мелких плиток.
         */
        const val Columns = 5
        /**
         * Отступы между карточками сетки. На ПК gap-x ≈ 9% и gap-y ≈ 10% ширины карточки (карточка 270 px); на ТВ карточка ~155 dp,
         * поэтому 16 dp, то же в пропорции. Один зазор на оба направления.
         */
        val Gx: Dp = 16.dp
        val Gy: Dp = 16.dp

        val LargeMin: Dp = 144.dp; val LargeGx: Dp = 16.dp; val LargeGy: Dp = 24.dp
        val DenseMin: Dp = 120.dp; val DenseGx: Dp = 12.dp; val DenseGy: Dp = 16.dp
        /** Вертикальный запас рядов под подъём постера при фокусе и тень. */
        val RowPadV: Dp = 16.dp
    }

    /** Фокус-эффекты, в dp (бывшие FOCUS_*_PX × 0.625). */
    object Focus {
        val Lift: Dp = 2.5.dp
        /** Тень постера в покое. false — аппаратная тень только у карточки в фокусе (десятки слоёв с тенью на сетке тормозят слабые ТВ-чипы). */
        const val PosterRestShadow: Boolean = true
        /** Статичная тень постера в покое: несколько полупрозрачных скруглённых слоёв в drawBehind, без аппаратной тени и без размытия (дёшево для слабых ТВ-чипов). false — выключить. */
        const val PosterStaticShadow: Boolean = false
        val Shadow: Dp = 6.dp
        val ShadowFocused: Dp = 6.dp
        val BleedTop: Dp = 12.dp
        val BleedSide: Dp = 6.dp
        val RingPoster: Dp = 3.dp
        val RingTile: Dp = 2.dp
        /** Кнопки (Play, статус списка, «Назад», кнопки плеера): без рамки, при фокусе подрастают и (на светлом) поднимаются тенью. */
        const val ButtonScale: Float = 1.06f
        val ButtonShadow: Dp = 10.dp
    }

    /** Плитки серий. */
    object Episode {
        val TileWidth: Dp = 240.dp
        val TileGap: Dp = 12.dp
        /** Круглые значки ✓ / ⋯ / загрузка: 28 dp, между ними 6 dp (раньше 32 при шаге 28: значки налезали друг на друга). */
        val Badge: Dp = 28.dp
        val BadgeRight: Dp = 8.dp
        val BadgeTop1: Dp = 8.dp
        val BadgeTop2: Dp = 42.dp
        val DownloadBadgeRight: Dp = 42.dp
    }

    /** Панель «Выбрано». */
    object Selection {
        val PadX: Dp = 12.dp
        val PadY: Dp = 8.dp
        val Gap: Dp = 6.dp
    }

    /** Каталог: панель фильтров и выпадающая сортировка. */
    object Catalog {
        val PanelWidth: Dp = 264.dp
        val SortPopupWidth: Dp = 200.dp
        val SortPopupMaxHeight: Dp = 280.dp
    }

    /** Плеер. Раньше жил на своей шкале 1.6, теперь на общих dp: ТВ смотрят с 3 м, органы управления крупнее. */
    object Player {
        val BarHeight: Dp = 48.dp
        val ButtonHeight: Dp = 40.dp; val ButtonPad: Dp = 16.dp; val ButtonRadius: Dp = 8.dp
        val PopRight: Dp = 24.dp; val PopBottom: Dp = 80.dp; val PopRadius: Dp = 12.dp
        val PopWidth: Dp = 304.dp
        val PopTracksWidth: Dp = 336.dp
        val PopSubsWidth: Dp = 288.dp
        val PopQualityWidth: Dp = 240.dp
        val PopSpeedWidth: Dp = 176.dp
        val DrawerWidth: Dp = 288.dp; val DrawerBottom: Dp = 72.dp
        val NextWidth: Dp = 272.dp; val NextRight: Dp = 24.dp; val NextBottom: Dp = 88.dp
    }
}

/**
 * Шрифт ТВ — Inter, как на ПК (frame-ui: @fontsource/inter 400/500/600/700). Файлы лежат в res/font, лицензия OFL — docs/licenses.
 * Любой другой запрошенный вес (Black, ExtraBold, Light…) Compose подменяет ближайшим из этих четырёх.
 */
val InterFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

/**
 * Типографика ТВ в sp. Лестница ПК (Tailwind: xs 12 / sm 14 / lg-xl 20 / 3xl 30 / 4xl 36), 1 px ПК = 1 dp на канвасе 960×540.
 * Единственное отступление от ПК: всё мельче 12 поднято до 12 (на ПК бейджи 10 и подписи 11), ниже читать на ТВ нельзя.
 * Веса и межбуквенный интервал как на ПК: Inter 400/500/600/700, трекинга нет (раньше на ТВ стояло +0.25…+0.5 sp).
 * Каждая роль — свой размер, они не сливаются. Нужен другой вес — `TvText.Body.copy(fontWeight = ...)`, а не новый размер.
 */
object TvText {
    const val MIN_SP = 12

    private val family = InterFamily

    /** Цифра серии (крупный номер на плитке). На ПК text-6xl на плитке 280; здесь плитка 240 — 48. */
    val Numeral = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 48.sp, lineHeight = 52.sp)
    /** Hero-заголовок страницы тайтла (ПК: text-4xl bold). */
    val Hero = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 44.sp)
    /** Название тайтла в шапке карточки и в «Деталях»: Hero (36) на ТВ выходил вдвое крупнее, чем на ПК, поэтому 24. */
    val HeroTitle = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp)
    /** Заголовок экрана (ПК: text-3xl bold). */
    val Title = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp)
    /** Название секции / ряда (ПК: text-xl semibold). */
    val Heading = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp)
    /** Основной текст, описания (ПК: text-sm, 14). */
    val Body = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp)
    /** Мета-информация, названия карточек (ПК: 13 / 12). */
    val Meta = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp)
    /** Бейджи и самый мелкий текст (ПК: 10–11 → 12). Меньше нельзя. */
    val Label = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp)

    // Смысловые алиасы — чтобы вес не разъезжался по экранам.
    /** Кнопки (ПК: text-sm font-medium). */
    val Button = Body.copy(fontWeight = FontWeight.Medium)
    /** Главные кнопки (ПК: font-semibold). */
    val ButtonLarge = Body.copy(fontWeight = FontWeight.SemiBold)
    /** Название под постером (ПК: 13 medium). */
    val CardTitle = Meta.copy(fontWeight = FontWeight.Medium)
    val Badge = Label
    /** Подписи под карточками и мелкая мета: тот же 12 sp, но обычным весом. */
    val Caption = Label.copy(fontWeight = FontWeight.Normal)

    /** Все роли — для проверок (тест на минимум и на отсутствие дублей размеров). */
    val all: List<TextStyle> = listOf(Numeral, Hero, HeroTitle, Title, Heading, Body, Meta, Label)
}
