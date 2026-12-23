package com.techlads.composetv.ui.common.design

/**
 * Точные размеры ПК-клиента (CSS px при масштабе 100%), источник — SPEC.md.
 * Размеры и шрифты теперь живут в TvTokens.kt (Tv / TvText). Здесь остались анимации и поведенческие константы.
 * Это единственное место, где живут размеры; экраны не должны хардкодить свои dp.
 */
object AD {
    // Радиусы
    const val RADIUS_SM = 4
    const val RADIUS_MD = 6
    const val RADIUS_LG = 8
    const val RADIUS_XL = 12
    const val RADIUS_2XL = 16

    // Типографика (px)
    const val TEXT_BASE = 14
    const val TEXT_XS = 12
    const val TEXT_2XS = 11
    const val TEXT_TINY = 10
    const val TEXT_LG = 18
    const val TEXT_XL = 20
    const val TEXT_2XL = 24
    const val TEXT_3XL = 30
    const val TEXT_4XL = 36
    const val CARD_TITLE = 13
    const val EP_NUMBER = 60

    // Кнопки
    const val BTN_H = 36;  const val BTN_PX = 16
    const val BTN_SM_H = 32; const val BTN_SM_PX = 12
    const val BTN_LG_H = 40; const val BTN_LG_PX = 32
    const val BTN_ICON = 36
    const val BTN_HERO_H = 44; const val BTN_HERO_PX = 20
    const val BTN_XS_H = 28; const val BTN_XS_PX = 8
    const val ROUND_ICON = 28
    const val ARROW = 32

    // Переключатель разделов (ADSegmented): подложка-трек, внутри пункты
    const val SEG_PAD = 4
    const val SEG_GAP = 2
    const val SEG_COUNT_GAP = 8
    const val SEG_TRACK_LINE_DP = 1

    // Оболочка
    const val NAV_RAIL_W = 56
    /** Ширина развёрнутого бокового меню (фокус в меню): иконка + подпись. Контент при этом сдвигается вправо. */
    const val NAV_RAIL_W_EXPANDED = 220
    const val NAV_BTN = 44
    const val TOPBAR_H = 48

    // Сетки
    const val GRID_LARGE_MIN = 210; const val GRID_LARGE_GX = 20; const val GRID_LARGE_GY = 28
    const val GRID_DENSE_MIN = 180; const val GRID_DENSE_GX = 16; const val GRID_DENSE_GY = 20
    const val PAGE_PAD = 32          // md+, на узких 20
    const val PAGE_PAD_NARROW = 20

    /** «Продолжить просмотр» на ТВ: сколько карточек видно до раскрытия. Если тайтлов больше, 12-м элементом идёт плитка «Показать все · N». */
    const val CONTINUE_VISIBLE = 11

    // Серии
    const val EP_TILE_W = 280
    const val EP_TILE_GAP = 16
    const val EP_BADGE = 28
    const val EP_BADGE_RIGHT = 8
    const val EP_BADGE_TOP_1 = 8
    const val EP_BADGE_TOP_2 = 40
    const val EP_DL_BADGE_RIGHT = 44

    // Панель «Выбрано»
    const val SEL_PX = 12; const val SEL_PY = 8; const val SEL_GAP = 6

    // Плеер (при u = 1.6 на ТВ)
    const val PL_BAR_H = 44
    const val PL_BTN_H = 40; const val PL_BTN_PX = 12; const val PL_BTN_R = 10
    const val PL_POP_RIGHT = 24; const val PL_POP_BOTTOM = 96; const val PL_POP_R = 16
    const val PL_POP_W = 380; const val PL_POP_TRACKS_W = 420; const val PL_POP_SUBS_W = 360
    const val PL_POP_QUALITY_W = 300; const val PL_POP_SPEED_W = 220
    const val PL_DRAWER_W = 360; const val PL_DRAWER_BOTTOM = 84
    const val PL_NEXT_W = 340; const val PL_NEXT_RIGHT = 24; const val PL_NEXT_BOTTOM = 104

    // Касание: визуальный размер как на ПК, зона нажатия не меньше 48dp
    const val MIN_TOUCH_DP = 48

    // TV-фокус (не масштабируется u)
    @Deprecated("Заменено стилями ADFocus.kt (adFocusPoster/adFocusTile/adFocusFill)")
    const val FOCUS_RING_DP = 3
    @Deprecated("Заменено стилями ADFocus.kt (adFocusPoster/adFocusTile/adFocusFill)")
    const val FOCUS_SCALE = 1.06f

    // ── Анимация (мс). Easing — LinearOutSlowInEasing, без пружин. ──
    /** Заливка кнопок, табов, строк; рамка плиток. */
    const val MOTION_FILL_MS = 100
    /** Зум и подъём карточек тайтлов. */
    const val MOTION_FOCUS_MS = 130
    /** Появление панели (выезд справа с проявлением) и диалога (проявление + масштаб). Используется ADWindow. */
    const val MOTION_POPUP_IN_MS = 160
    /** Закрытие панели. Используется ADWindow. */
    const val MOTION_POPUP_OUT_MS = 120
    /** Диалог: проявление и увеличение MOTION_DIALOG_SCALE_FROM → 1. */
    const val MOTION_DIALOG_IN_MS = 160
    const val MOTION_DIALOG_SCALE_FROM = 0.96f
    /** Переход на страницу тайтла и обратно (проявление + сдвиг на MOTION_SCREEN_SHIFT_DP) и в плеер (проявление). */
    const val MOTION_SCREEN_MS = 200
    /** Сдвиг ряда на одну карточку. */
    const val MOTION_SCROLL_X_MS = 200
    /** Вертикальная прокрутка между рядами и «наверх» по повторному OK на пункте меню. */
    const val MOTION_SCROLL_Y_MS = 220

    // ── Кусок 3: навигация ──
    /** Смена вкладки: проявление нового содержимого, без сдвигов. */
    const val MOTION_TAB_MS = 150
    /** Автопереключение вкладок: содержимое меняется через столько мс после последней смены фокуса. */
    const val TAB_SWITCH_DELAY_MS = 250
    /** Сдвиг содержимого страницы тайтла при переходе (вперёд справа налево, назад слева направо), dp. Не масштабируется. */
    const val MOTION_SCREEN_SHIFT_DP = 16
    /** Окно ожидания второго «Назад» для выхода из приложения, мс. */
    const val BACK_EXIT_WINDOW_MS = 2000L
    /** Вертикальный запас рядов под подъём постера при фокусе и его тень (css px, масштабируется u). Должен быть > FOCUS_LIFT_PX. */
    const val ROW_PAD_V_DP = 24
    /** Вертикальная прокрутка: ряд с фокусом встаёт на эту долю высоты экрана от верха. */
    const val SCROLL_FOCUS_FRACTION = 0.33f

    // ── Фокус нового образца ──
    /** Зум картинки внутри постера при фокусе (обрезка по границам постера; границы постера не растут). */
    const val FOCUS_SCALE_POSTER = 1.015f
    /** Подъём постера при фокусе, css px (масштабируется u, как и остальные размеры: на 4K ТВ ≈ 15dp, на 1080p-dp ≈ 7.5dp). */
    const val FOCUS_LIFT_PX = 12
    /** Тень постера: в покое → при фокусе, css px (растёт вместе с подъёмом). */
    const val FOCUS_SHADOW_PX = 10
    const val FOCUS_SHADOW_FOCUSED_PX = 22
    /** Запас вокруг карточки внутри её Surface под подъём постера и тень: tv-Surface обрезает содержимое по своим границам. Меньше зазоров сетки (GRID_LARGE_GY/2 и GRID_LARGE_GX/2). */
    const val FOCUS_BLEED_TOP_PX = 16
    const val FOCUS_BLEED_SIDE_PX = 8
    const val FOCUS_RING_TILE_DP = 2

    // ── Каталог ──
    /** Ширина панели фильтров, раскрывающейся внутри окна каталога. */
    const val CATALOG_PANEL_W = 352
    /** Раскрытие/сворачивание панели фильтров (сдвиг сетки). */
    const val MOTION_PANEL_INLINE_MS = 200
    /** Ширина выпадающего списка сортировки. */
    const val SORT_POPUP_W = 260
    const val SORT_POPUP_MAX_H = 360

    // ── Безопасные отступы ТВ (вертикальный используется боковым меню) ──
    const val SAFE_H_DP = 48
    const val SAFE_V_DP = 27

    // ── Касание (телефон и планшет): карточка при нажатии плавно сжимается за MOTION_FILL_MS ──
    const val PRESS_SCALE = 0.97f
}
