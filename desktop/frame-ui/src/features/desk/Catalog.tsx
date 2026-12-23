import { useEffect, useMemo } from 'react'
import { LayoutGrid, List, Play, X } from 'lucide-react'
import { useCatalog, useRates } from './hooks'
import { DEFAULT_FILTERS, EMPTY_TRI, isDefault, SORT_OPTIONS, toCatalogParams, type CatalogFilters } from './catalogFilters'
import { CatalogFilterMenu, CatalogSearch, FilterLayout } from './CatalogFilterMenu'
import { useDesk } from './store'
import { useRemembered } from './pageState'
import { flatten, MoreButton } from './Home'
import { AnimeCard, denseGrid, ErrorNote, GridSkeleton, PosterArt } from './Poster'
import { Button } from './ui/button'
import { CompactSelect } from './Toolbar'

export function CatalogPage() {
  const { open, watch } = useDesk()
  // Вид, фильтры и поиск переживают заход в карточку и «Назад» (см. pageState.ts); term (запрос после паузы) тоже, иначе при возврате список мигнул бы без поиска
  const [view, setView] = useRemembered<'grid' | 'list'>('catalog.view', 'grid')
  const [filters, setFilters] = useRemembered<CatalogFilters>('catalog.filters', DEFAULT_FILTERS)
  const [query, setQuery] = useRemembered('catalog.query', '')
  const [term, setTerm] = useRemembered('catalog.term', '')
  useEffect(() => { const t = setTimeout(() => setTerm(query.trim()), 400); return () => clearTimeout(t) }, [query])
  const { byAnime, connected } = useRates()
  // «Мой список» без входа в Shikimori не работает: без входа фильтр в запрос не уходит
  const params = useMemo(() => toCatalogParams(connected ? filters : { ...filters, mylist: EMPTY_TRI }, term), [filters, term, connected])
  const q = useCatalog(params)
  const items = flatten(q.data?.pages)
  return (
    <FilterLayout>
    <div className="page-in p-5 md:p-8">
      <h1 className="mb-5 text-3xl font-bold">Каталог</h1>
      <div className="mb-4 flex flex-wrap items-center gap-2 border-b border-border pb-3" role="toolbar" aria-label="Поиск и фильтры">
        <CatalogSearch value={query} onChange={setQuery} />
        <CompactSelect label="Сортировка" value={filters.sort} onChange={(sort) => setFilters((o) => ({ ...o, sort }))} options={SORT_OPTIONS} />
        <CatalogFilterMenu value={filters} onChange={(p) => setFilters((o) => ({ ...o, ...p }))} onReset={() => setFilters(DEFAULT_FILTERS)} connected={connected} />
        {(!isDefault(filters) || query) && <Button variant="ghost" size="icon" className="size-8 shrink-0" title="Сбросить всё" aria-label="Сбросить всё" onClick={() => { setFilters(DEFAULT_FILTERS); setQuery('') }}><X /></Button>}
      </div>
      <div className="mb-3 flex items-center justify-between">
        <div className="text-xs text-muted-foreground">Загружено: <span className="text-foreground">{items.length}{q.hasNextPage ? '+' : ''}</span></div>
        <div className="flex gap-1" role="group" aria-label="Вид каталога">
          <Button variant={view === 'grid' ? 'secondary' : 'ghost'} size="icon" title="Сетка карточек" aria-label="Сетка карточек" aria-pressed={view === 'grid'} onClick={() => setView('grid')}><LayoutGrid /></Button>
          <Button variant={view === 'list' ? 'secondary' : 'ghost'} size="icon" title="Компактный список" aria-label="Компактный список" aria-pressed={view === 'list'} onClick={() => setView('list')}><List /></Button>
        </div>
      </div>
      {q.isLoading && <GridSkeleton />}
      {q.error && <ErrorNote error={q.error} onRetry={() => void q.refetch()} />}
      {view === 'grid' ? <div className={denseGrid}>{items.map((a) => <AnimeCard key={a.id} a={a} rate={byAnime.get(a.id)} />)}</div> : (
        <div className="scroll-thin overflow-x-auto">
          <table className="w-full min-w-[500px] text-left text-xs">
            <thead className="border-b border-border bg-card text-muted-foreground"><tr><th className="p-2">Название</th><th>Тип / год</th><th>Рейтинг</th><th>Серии</th><th /></tr></thead>
            <tbody>{items.map((a) => (
              <tr key={a.id} className="border-b border-border hover:bg-secondary/60">
                <td className="p-2"><Button variant="ghost" className="h-auto max-w-80 justify-start gap-2 whitespace-normal p-0 text-left text-xs" onClick={(e) => open({ kind: 'title', id: a.id, title: a.title, poster: a.poster || a.posterPreview }, e.ctrlKey)}><PosterArt src={a.posterPreview || a.poster} alt={a.title} className="h-10 w-7 shrink-0 rounded" /><span>{a.title}</span></Button></td>
                <td>{a.kind} · {a.year || '—'}</td><td className="text-warning">★ {a.score || '—'}</td><td>{a.aired}/{a.episodes || '?'}</td>
                <td><Button variant="ghost" size="icon" title="Смотреть следующую серию" disabled={!a.aired} onClick={() => watch(a.id, 'next')}><Play /></Button></td>
              </tr>))}</tbody>
          </table>
        </div>
      )}
      {!q.isLoading && !q.error && !items.length && <p className="py-8 text-center text-sm text-muted-foreground">Ничего не найдено</p>}
      <MoreButton q={q} />
    </div>
    </FilterLayout>
  )
}
