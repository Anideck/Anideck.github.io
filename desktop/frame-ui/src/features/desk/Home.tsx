import { useEffect, useMemo, useRef, useState, type ReactNode } from 'react'
import { useQuery } from '@tanstack/react-query'
import { CalendarDays, Link2, RefreshCw, Sparkles, Star } from 'lucide-react'
import { a365, fmtTime } from '../anime365/a365api'
import { freeWatchMap } from '../free/freeApi'
import { getPrefs, setPrefs, usePrefs } from '@/lib/prefs'
import { useCalendar, useCatalog, useRates } from './hooks'
import { useNewEpisodes } from './newEpisodes'
import { applySavedOrder, availableUpdates, clockTime, continueDiagnostics, continueWatching, countdown, localWatchMap, newEpisodeIds, normalizeContinueStatuses, scheduleByDay, type LocalWatch } from './rules'
import { useDesk } from './store'
import { useRemembered } from './pageState'
import { signalWindowReady } from '@/lib/windowReady'
import { AnimeCard, ErrorNote, GridSkeleton, largeGrid, Section } from './Poster'
import { Button } from './ui/button'
import type { Anime, Rate } from './types'

const VIEWS = [
  { key: 'season', label: 'Онгоинги', icon: Sparkles },
  { key: 'schedule', label: 'Расписание', icon: CalendarDays },
  { key: 'top', label: 'Топ рейтинга', icon: Star },
  { key: 'updates', label: 'Мои новые серии', icon: RefreshCw },
] as const
type ViewKey = (typeof VIEWS)[number]['key']

export function flatten<T extends { id: number }>(pages: { items: T[] }[] | undefined): T[] {
  const seen = new Set<number>(), out: T[] = []
  for (const p of pages ?? []) for (const it of p.items) if (!seen.has(it.id)) { seen.add(it.id); out.push(it) }
  return out
}

/** Кнопка под сеткой: по центру, внизу. Одна на «Показать ещё» (каталог, главная) и «Показать все» (Продолжить просмотр). */
export function ShowMoreButton({ onClick, disabled, expanded, children }: { onClick: () => void; disabled?: boolean; expanded?: boolean; children: ReactNode }) {
  return <div className="mt-8 flex justify-center"><Button variant="outline" disabled={disabled} aria-expanded={expanded} onClick={onClick}>{children}</Button></div>
}

export function MoreButton({ q }: { q: { hasNextPage: boolean; isFetchingNextPage: boolean; fetchNextPage: () => unknown } }) {
  if (!q.hasNextPage) return null
  return <ShowMoreButton disabled={q.isFetchingNextPage} onClick={() => void q.fetchNextPage()}>{q.isFetchingNextPage ? 'Загружаем…' : 'Показать ещё'}</ShowMoreButton>
}

/** Сколько карточек «Продолжить просмотр» видно в свёрнутом виде. Всё, что до этого числа включительно, показывается целиком и без кнопки. */
export const CONTINUE_LIMIT = 12

/** Дольше этого не ждём устоявшихся данных (сайт тормозит или проверка новых серий зависла): показываем то, что есть. */
const SETTLE_TIMEOUT_MS = 3000
/** Сколько id запоминаем (настройки на бэкенде ограничены 16 КБ). */
const CONTINUE_ORDER_CAP = 300

/**
 * «Продолжить просмотр»: целиком из списка Shikimori, локальная история только переставляет записи и подписывает серию (см. continueWatching).
 * Тайтлов, которых нет в списке Shikimori, здесь нет намеренно: ряд должен совпадать на всех устройствах (десктоп, ТВ). Свёрнут до CONTINUE_LIMIT карточек (если их больше), кнопка «Показать все» внизу по центру раскрывает остальное.
 */
function ContinueRow({ items, local, newIds, byAnime }: { items: Rate[]; local: ReadonlyMap<number, LocalWatch>; newIds: ReadonlySet<number>; byAnime: ReadonlyMap<number, Rate> }) {
  const [all, setAll] = useRemembered('home.continueAll', false)   // «Показать все» переживает заход в карточку и «Назад», как и выбранный раздел
  const total = items.length
  const collapsed = !all && total > CONTINUE_LIMIT
  const shownRates = collapsed ? items.slice(0, CONTINUE_LIMIT) : items
  return (
    <Section title="Продолжить просмотр">
      <div className={largeGrid}>
        {shownRates.map((r) => {
          const l = local.get(r.animeId)
          return <AnimeCard key={r.animeId} a={r.anime!} rate={byAnime.get(r.animeId) ?? r} note={newIds.has(r.animeId) ? 'Новая серия' : undefined}
            footer={l ? <div className="mt-0.5 text-[11px] text-muted-foreground">Серия {l.number || '?'} · остановились на {fmtTime(l.positionSec)}</div> : undefined} />
        })}
      </div>
      {total > CONTINUE_LIMIT && <ShowMoreButton expanded={all} onClick={() => setAll((v) => !v)}>{all ? 'Свернуть' : `Показать все · ${total}`}</ShowMoreButton>}
    </Section>
  )
}

export function HomePage() {
  const { setConnectOpen } = useDesk()
  const [view, setView] = useRemembered<ViewKey>('home.view', 'season')   // выбранный раздел главной переживает заход в карточку и «Назад»
  const { rates, byAnime, connected, isLoading: ratesLoading, statusSettled, partial, fromSnapshot } = useRates()
  const freeMode = usePrefs().source === 'free'     // «Бесплатные»: история просмотра берётся из локальной памяти бесплатных серий, Anime365 не спрашиваем
  const cont = useQuery({ queryKey: ['a365', 'continue'], queryFn: a365.continueList, staleTime: 0, retry: false, enabled: !freeMode })
  const season = useCatalog({ status: 'ongoing', order: 'popularity', limit: 36 }, view === 'season')
  const top = useCatalog({ order: 'ranked', limit: 36 }, view === 'top')
  const cal = useCalendar(view === 'schedule')
  const updates = useMemo(() => availableUpdates(rates), [rates])
  // Новая серия: либо Shikimori уже отдал счётчик вышедших, либо она нашлась в источниках (то же, что в колокольчике «Новые серии»: проверка идёт по дате выхода
  // и обычно знает о серии раньше Shikimori). Запросы те же, что у колокольчика (одинаковые ключи react-query), поэтому лишней нагрузки нет.
  const { items: sourceNew, checking } = useNewEpisodes(rates)
  const sourceKey = sourceNew.map((u) => u.rate.animeId).join()   // items пересоздаётся на каждый рендер: держим стабильность по составу
  const newIds = useMemo(() => { const s = newEpisodeIds(rates); for (const u of sourceNew) s.add(u.rate.animeId); return s }, [rates, sourceKey])   // eslint-disable-line react-hooks/exhaustive-deps
  const statuses = normalizeContinueStatuses(usePrefs().continueStatuses)
  const statusKey = statuses.join()
  const local = useMemo(() => (freeMode ? freeWatchMap(rates.map((r) => r.animeId)) : localWatchMap(cont.data ?? [])), [freeMode, rates, cont.data])
  const resume = useMemo(() => continueWatching(rates, newIds, { statuses, local }), [rates, newIds, statusKey, local])   // eslint-disable-line react-hooks/exhaustive-deps
  // Порядок ряда не меняется по промежуточным данным: пока не пришли полный список, ответ Anime365 и проверка новых серий, рисуем порядок прошлого запуска.
  // Как только всё готово (или вышло время), один раз ставим настоящий порядок и запоминаем его; после этого ряд живёт по живым данным (правки, новые серии).
  const dataReady = connected && !ratesLoading && !partial && !fromSnapshot && !cont.isFetching && !checking
  const readyOnce = useRef(false)
  if (dataReady) readyOnce.current = true
  const [timedOut, setTimedOut] = useState(false)
  useEffect(() => { const t = setTimeout(() => setTimedOut(true), SETTLE_TIMEOUT_MS); return () => clearTimeout(t) }, [])
  const [savedOrder] = useState(() => getPrefs().continueOrder ?? [])   // порядок прошлого раза: читаем один раз при открытии главной (лежит на бэкенде, а не в localStorage: порт меняется между запусками)
  const ready = readyOnce.current
  const settled = ready || timedOut
  const shown = useMemo(() => (settled ? resume : applySavedOrder(resume, savedOrder)), [resume, settled, savedOrder])
  const resumeKey = resume.map((r) => r.animeId).join()
  useEffect(() => {
    if (!ready || !connected) return
    const ids = resume.map((r) => r.animeId).slice(0, CONTINUE_ORDER_CAP)
    if (ids.join() !== (getPrefs().continueOrder ?? []).join()) setPrefs({ continueOrder: ids })   // без изменений на бэкенд не пишем
  }, [ready, connected, resumeKey])   // eslint-disable-line react-hooks/exhaustive-deps   // пишем только настоящий порядок, не промежуточный
  const resumeReady = !ratesLoading && !cont.isLoading   // ряд не показывается, пока не пришли оба списка: иначе он перестраивался бы на глазах
  // Окно приложения скрыто до первого готового экрана: показываем, когда известно, есть ли ряд «Продолжить просмотр», и он собран. Иначе он вылезал позже всех и сдвигал страницу.
  const homeSettled = statusSettled && (!connected || resumeReady)
  useEffect(() => { if (homeSettled) signalWindowReady() }, [homeSettled])
  useEffect(() => {   // диагностика: localStorage['desk.debug.continue'] = '1', затем смотреть консоль (почему тайтл не в ряду или на своём месте)
    try { if (resumeReady && connected && localStorage.getItem('desk.debug.continue') === '1') console.table(continueDiagnostics(rates, newIds, { statuses, local })) } catch { /* без консоли */ }
  }, [resumeReady, connected, rates, newIds, statusKey, local])   // eslint-disable-line react-hooks/exhaustive-deps
  const days = useMemo(() => scheduleByDay(cal.data ?? []), [cal.data])
  const list: Anime[] = view === 'season' ? flatten(season.data?.pages) : view === 'top' ? flatten(top.data?.pages) : []
  const q = view === 'season' ? season : top
  return (
    <div className="page-in p-5 md:p-8">
      <div className="mb-7 flex flex-wrap items-baseline justify-between gap-3"><h1 className="text-3xl font-bold">Смотреть сейчас</h1><span className="text-xs text-muted-foreground">Shikimori · Anime365</span></div>
      {connected && (resumeReady
        ? (shown.length > 0 && <ContinueRow items={shown} local={local} newIds={newIds} byAnime={byAnime} />)
        : <Section title="Продолжить просмотр"><GridSkeleton n={6} /></Section>)}
      <div className="mb-6 flex flex-wrap gap-2 border-b border-border pb-4" role="group" aria-label="Раздел главной">
        {VIEWS.map(({ key, label, icon: Icon }) => <Button key={key} variant={view === key ? 'secondary' : 'ghost'} aria-pressed={view === key} onClick={() => setView(key)}><Icon />{label}</Button>)}
      </div>

      {view === 'schedule' && (
        <>
          <div className="mb-5 flex items-center justify-between gap-3"><h2 className="text-xl font-semibold">Расписание выхода серий</h2><span className="text-xs text-muted-foreground">Время ваше, локальное</span></div>
          {cal.isLoading && <GridSkeleton n={6} />}
          {cal.error && <ErrorNote error={cal.error} onRetry={() => void cal.refetch()} />}
          {days.map((d) => (
            <Section key={d.key} title={d.label}>
              <div className="grid grid-cols-[repeat(auto-fill,minmax(min(100%,210px),240px))] gap-5">
                {d.items.map((it) => <div key={`${it.anime.id}-${it.nextEpisode}`}><AnimeCard a={it.anime} rate={byAnime.get(it.anime.id)} /><p className="mt-2 text-xs text-muted-foreground">Серия {it.nextEpisode} · {clockTime(it.nextEpisodeAt)}{countdown(it.nextEpisodeAt) ? ` · ${countdown(it.nextEpisodeAt)}` : ''}</p></div>)}
              </div>
            </Section>
          ))}
          {cal.data && !days.length && <p className="py-10 text-center text-sm text-muted-foreground">В расписании пока ничего нет</p>}
        </>
      )}

      {view === 'updates' && (
        <Section title="Вышли серии, которых вы ещё не отметили" action={<span className="text-xs text-muted-foreground">{updates.length} тайтлов</span>}>
          {!connected ? (
            <div className="py-10 text-center"><p className="mb-4 text-sm text-muted-foreground">Подключите Shikimori — покажем новые серии из вашего списка «Смотрю».</p><Button onClick={() => setConnectOpen(true)}><Link2 />Подключить Shikimori</Button></div>
          ) : ratesLoading ? <GridSkeleton n={6} /> : (
            <>
              <div className={largeGrid}>{updates.map((r) => <div key={r.animeId}><AnimeCard a={r.anime!} rate={r} note="Новая серия" /><p className="mt-2 text-xs text-muted-foreground">Доступна серия {r.anime!.aired} · вы на {r.episodes}</p></div>)}</div>
              {!updates.length && <p className="py-10 text-center text-sm text-muted-foreground">Новых серий пока нет</p>}
            </>
          )}
        </Section>
      )}

      {(view === 'season' || view === 'top') && (
        <Section title={view === 'season' ? 'Идут сейчас' : 'Лучшее по рейтингу'} action={<span className="text-xs text-muted-foreground">{list.length ? `${list.length}${q.hasNextPage ? '+' : ''} тайтлов` : ''}</span>}>
          {q.isLoading && <GridSkeleton />}
          {q.error && <ErrorNote error={q.error} onRetry={() => void q.refetch()} />}
          <div className={largeGrid}>{list.map((a) => <AnimeCard key={a.id} a={a} rate={byAnime.get(a.id)} />)}</div>
          <MoreButton q={q} />
        </Section>
      )}
    </div>
  )
}
