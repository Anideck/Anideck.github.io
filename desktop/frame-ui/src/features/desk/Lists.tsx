import { useEffect, useMemo } from 'react'
import { ChevronLeft, ChevronRight, LayoutGrid, Link2, List, X } from 'lucide-react'
import { listCount, useRates } from './hooks'
import { DEFAULT_FILTERS, hasFilters, LIST_LABEL, listOf, normalizeListOrder, selectCollection, STATUS_LABEL, type CollectionFilters } from './rules'
import { usePrefs } from '@/lib/prefs'
import { useDesk } from './store'
import { useRemembered } from './pageState'
import { AnimeCard, ErrorNote, GridSkeleton, largeGrid, PosterArt } from './Poster'
import { CompactSelect } from './Toolbar'
import { CatalogFilterMenu, CatalogSearch, FilterLayout } from './CatalogFilterMenu'
import { DEFAULT_FILTERS as CATALOG_DEFAULT, hasActive, type CatalogFilters } from './catalogFilters'
import { useListFilterIds } from './listFilterIds'
import { Button } from './ui/button'
import type { ListKey } from './types'
import { useLibrary } from './offline/hooks'
import { Downloaded } from './offline/Downloaded'
import { OPEN_DOWNLOADS, openDownloadsRequest } from './offline/Net'

const PAGE_SIZE = 48
const SORTS: [string, string][] = [
  ['progress', 'По прогрессу'], ['rating', 'По рейтингу'], ['title', 'По алфавиту'], ['aired_on', 'По дате выхода'], ['released_on', 'По дате завершения'],
  ['episodes', 'По числу серий'], ['random', 'Случайно'], ['id', 'По ID'], ['score', 'По моей оценке'], ['created', 'По дате добавления'],
  ['updated', 'По дате изменения'], ['status', 'По статусу'], ['kind', 'По типу'], ['year', 'По году'],
]

export function ListsPage() {
  const { open, setConnectOpen } = useDesk()
  const { rates, connected, isLoading: ratesLoading, partial, error, refetch, status } = useRates()
  const isLoading = ratesLoading || partial   // нужен весь список: быстрый слой (без «Просмотрено» и «Брошено») показал бы неверные счётчики
  const order = normalizeListOrder(usePrefs().listOrder)   // порядок из настроек; первая категория открывается сразу
  // Категория, вид, фильтры и страница переживают заход в карточку и «Назад» (см. pageState.ts); без запомненной открывается первая категория
  const [tabRaw, setTab] = useRemembered<ListKey>('lists.tab', order[0]!)
  const tab = order.includes(tabRaw) ? tabRaw : order[0]!   // порядок в настройках могли поменять
  const lib = useLibrary().data
  const dlCount = lib?.titles.reduce((a, t) => a + t.episodes.length, 0) ?? 0
  const hasDl = dlCount > 0 || !!lib?.queue.length
  const [dlRaw, setDl] = useRemembered('lists.dl', false)
  const dlOn = dlRaw && hasDl          // всё удалено: вкладка исчезает, выбор возвращается к спискам
  useEffect(() => {
    const go = () => { if (openDownloadsRequest.pending) { openDownloadsRequest.pending = false; setDl(true) } }
    go()
    addEventListener(OPEN_DOWNLOADS, go)
    return () => removeEventListener(OPEN_DOWNLOADS, go)
  }, [setDl])
  const dlButton = hasDl && <Button variant={dlOn ? 'secondary' : 'ghost'} aria-pressed={dlOn} onClick={() => setDl(true)}>Скачано<span className="text-xs tabular-nums text-muted-foreground">{dlCount}</span></Button>
  const [view, setView] = useRemembered<'grid' | 'table'>('lists.view', 'grid')
  const [filters, setFilters] = useRemembered<CollectionFilters>('lists.filters', DEFAULT_FILTERS)
  const [cf, setCf] = useRemembered<CatalogFilters>('lists.cf', CATALOG_DEFAULT)   // те же фильтры, что в каталоге (без «Моего списка»: категория выбрана вкладкой)
  const [page, setPage] = useRemembered('lists.page', 1)
  const update = (patch: Partial<CollectionFilters>) => { setFilters((o) => ({ ...o, ...patch })); setPage(1) }
  const updateCf = (patch: Partial<CatalogFilters>) => { setCf((o) => ({ ...o, ...patch })); setPage(1) }
  const cfOn = hasActive(cf)
  const idsQ = useListFilterIds(tab, cf, connected && cfOn)
  const collection = useMemo(() => rates.filter((r) => listOf(r.status) === tab), [rates, tab])
  const allowed = cfOn ? idsQ.data ?? null : null   // null: ограничения нет (или ещё не пришёл ответ, см. idsQ.isLoading)
  const items = useMemo(() => (cfOn && !allowed ? [] : selectCollection(allowed ? collection.filter((r) => allowed.has(r.animeId)) : collection, filters)), [collection, allowed, cfOn, filters])   // пока id не пришли, показывать нечего (скелет)
  const pages = Math.max(1, Math.ceil(items.length / PAGE_SIZE))
  const cur = Math.min(page, pages)
  const visible = items.slice((cur - 1) * PAGE_SIZE, cur * PAGE_SIZE)

  if (dlOn) return (
    <div className="scroll-thin h-full overflow-y-auto"><div className="page-in p-5 md:p-8">
      <h1 className="mb-6 text-3xl font-bold">Мои списки</h1>
      <div className="mb-5 flex flex-wrap gap-2 border-b border-border pb-4" role="group" aria-label="Категория списка">
        {dlButton}
        {connected && order.map((k) => <Button key={k} variant="ghost" onClick={() => { setDl(false); setTab(k); setPage(1) }}>{LIST_LABEL[k]}<span className="text-xs tabular-nums text-muted-foreground">{listCount(rates, k)}</span></Button>)}
        {!connected && <Button variant="ghost" onClick={() => setDl(false)}>Списки Shikimori</Button>}
      </div>
      <Downloaded />
    </div></div>
  )
  if (!connected) return (
    <div className="scroll-thin h-full overflow-y-auto"><div className="page-in p-8"><h1 className="mb-3 text-3xl font-bold">Мои списки</h1>{dlButton}
      <div className="py-16 text-center"><p className="mb-4 text-sm text-muted-foreground">Списки берутся с Shikimori. Войдите или укажите ник, чтобы увидеть свои тайтлы.</p><Button onClick={() => setConnectOpen(true)}><Link2 />Подключить Shikimori</Button></div></div></div>
  )
  return (
    <FilterLayout>
    <div className="page-in p-5 md:p-8">
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <div><h1 className="text-3xl font-bold">Мои списки</h1><p className="mt-1 text-sm text-muted-foreground">{rates.length} тайтлов · {status?.nickname}{status?.canWrite ? '' : ' · только чтение'}</p></div>
        <div className="flex gap-1" role="group" aria-label="Вид списков">
          <Button variant={view === 'grid' ? 'secondary' : 'ghost'} aria-pressed={view === 'grid'} onClick={() => setView('grid')}><LayoutGrid />Крупная сетка</Button>
          <Button variant={view === 'table' ? 'secondary' : 'ghost'} aria-pressed={view === 'table'} onClick={() => setView('table')}><List />Таблица</Button>
        </div>
      </div>
      <div className="mb-5 flex flex-wrap gap-2 border-b border-border pb-4" role="group" aria-label="Категория списка">
        {dlButton}
        {order.map((k) => <Button key={k} variant={tab === k ? 'secondary' : 'ghost'} aria-pressed={tab === k} onClick={() => { setTab(k); setPage(1) }}>{LIST_LABEL[k]}<span className="text-xs tabular-nums text-muted-foreground">{listCount(rates, k)}</span></Button>)}
      </div>
      <div className="mb-4 flex flex-wrap items-center gap-2 border-b border-border pb-3" role="toolbar" aria-label="Поиск и фильтры">
        <CatalogSearch value={filters.query} onChange={(query) => update({ query })} label="Поиск в списке" />
        <CompactSelect label="Сортировка" value={filters.sort} onChange={(sort) => update(sort === 'random' ? { sort, seed: Date.now() } as Partial<CollectionFilters> : { sort: sort as CollectionFilters['sort'] })} options={SORTS} />
        <CatalogFilterMenu value={cf} onChange={updateCf} onReset={() => updateCf({ ...CATALOG_DEFAULT })} connected hideMylist />
        {(hasFilters(filters) || cfOn) && <Button variant="ghost" size="icon" className="size-8 shrink-0" title="Сбросить всё" aria-label="Сбросить всё" onClick={() => { setFilters({ ...DEFAULT_FILTERS, sort: filters.sort }); setCf(CATALOG_DEFAULT); setPage(1) }}><X /></Button>}
      </div>
      {(isLoading || (cfOn && idsQ.isLoading)) && <GridSkeleton />}
      {error && <ErrorNote error={error} onRetry={() => void refetch()} />}
      {cfOn && idsQ.error && <ErrorNote error={idsQ.error} onRetry={() => void idsQ.refetch()} />}
      <div className="mb-3 text-xs text-muted-foreground">Найдено: <span className="text-foreground">{items.length}</span> / {collection.length}</div>
      {view === 'grid' ? <div className={largeGrid}>{visible.map((r) => <AnimeCard key={r.animeId} a={r.anime!} rate={r} />)}</div> : (
        <div className="scroll-thin overflow-x-auto">
          <table className="w-full min-w-[640px] text-left text-sm">
            <thead className="border-b border-border bg-card text-xs text-muted-foreground">
              <tr><th className="px-3 py-1.5 font-medium">Название</th><th className="w-24 px-3 py-1.5 text-center font-medium">Моя оценка</th><th className="w-24 px-3 py-1.5 text-center font-medium">Рейтинг</th><th className="w-28 px-3 py-1.5 text-center font-medium">Серии</th><th className="w-24 px-3 py-1.5 text-center font-medium">Тип</th></tr>
            </thead>
            <tbody>{visible.map((r) => { const a = r.anime!, total = a.episodes || a.aired; return (
              <tr key={r.animeId} className="border-b border-border hover:bg-secondary/30">
                <td className="px-3 py-0.5">
                  <button type="button" className="group flex max-w-xl items-center gap-2.5 bg-transparent p-0 text-left outline-none focus-visible:underline"
                    onClick={(e) => open({ kind: 'title', id: a.id, title: a.title, poster: a.poster || a.posterPreview }, e.ctrlKey || e.metaKey)}>
                    <PosterArt src={a.posterPreview || a.poster} pending={a.posterPending} alt={a.title} className="h-14 w-9 shrink-0 rounded-sm" />
                    <span className="min-w-0 leading-tight"><span className="block truncate group-hover:underline">{a.title}</span><span className="text-xs text-muted-foreground">{STATUS_LABEL[a.status]}{a.year ? ` · ${a.year}` : ''}</span></span>
                  </button>
                </td>
                <td className="px-3 py-0.5 text-center tabular-nums">{r.score || '—'}</td>
                <td className="px-3 py-0.5 text-center tabular-nums text-muted-foreground">{a.score ? a.score.toFixed(2) : '—'}</td>
                <td className="whitespace-nowrap px-3 py-0.5 text-center tabular-nums">{r.episodes}/{total || '?'}</td>
                <td className="px-3 py-0.5 text-center text-muted-foreground">{a.kind}</td>
              </tr>) })}</tbody>
          </table>
        </div>
      )}
      {!isLoading && !(cfOn && (idsQ.isLoading || idsQ.error)) && !items.length && <div className="py-16 text-center"><h2 className="text-lg font-semibold">Ничего не найдено</h2><p className="mt-2 text-sm text-muted-foreground">{hasFilters(filters) || cfOn ? 'Нет тайтлов с выбранными условиями' : 'В этом списке пока пусто'}</p></div>}
      {pages > 1 && (
        <div className="mt-8 flex items-center justify-center gap-4">
          <Button variant="outline" size="icon" aria-label="Предыдущая страница" disabled={cur === 1} onClick={() => setPage(cur - 1)}><ChevronLeft /></Button>
          <span className="text-sm tabular-nums">{cur} / {pages}</span>
          <Button variant="outline" size="icon" aria-label="Следующая страница" disabled={cur === pages} onClick={() => setPage(cur + 1)}><ChevronRight /></Button>
        </div>
      )}
    </div>
    </FilterLayout>
  )
}
