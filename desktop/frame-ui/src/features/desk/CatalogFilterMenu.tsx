import { useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { createPortal } from 'react-dom'
import { Check, ChevronDown, Minus, Search, SlidersHorizontal, X } from 'lucide-react'
import { useGenres, useStudios } from './hooks'
import {
  activeCount, ANY, cycleTri, DEFAULT_FILTERS, DURATION_OPTIONS, hasActive, KIND_OPTIONS, MYLIST_OPTIONS, ORIGIN_OPTIONS, pickOne, RATING_OPTIONS, RATING_PRESETS,
  SEASON_OPTIONS, STATUS_OPTIONS, triCount, triState, yearOptions, type CatalogFilters, type Opts, type Tri, type TriKey,
} from './catalogFilters'
import { cn } from './cn'
import type { Genre } from './types'
import { Button } from './ui/button'
import { FilterSlot, useFilterSlot, usePortalRoot } from './ui/portal'
import { PageScrollCtx } from './pageState'

/** Клетка значения: пусто → галка → минус (см. cycleTri). Одиночный режим знает только галку. */
function TriOption({ label, state, onClick, single }: { label: string; state: 'inc' | 'exc' | 'off'; onClick: () => void; single?: boolean }) {
  return (
    <button type="button" role="checkbox" aria-checked={state === 'inc' ? true : state === 'exc' ? 'mixed' : false} data-state={state} onClick={onClick}
      title={state === 'inc' ? 'Включено (ещё клик: исключить)' : state === 'exc' ? 'Исключено (ещё клик: снять)' : single ? 'Выбрать' : 'Включить'}
      className="flex w-full items-center gap-2 rounded px-2 py-1.5 text-left text-xs hover:bg-secondary">
      <span className={cn('flex size-4 shrink-0 items-center justify-center rounded border border-input bg-card', state === 'inc' && 'border-primary bg-primary text-primary-foreground', state === 'exc' && 'border-destructive bg-destructive text-white', single && 'rounded-full')}>
        {state === 'inc' && <Check className="size-3" />}{state === 'exc' && <Minus className="size-3" />}
      </span>
      <span className={cn('min-w-0 flex-1 truncate', state === 'exc' && 'text-destructive line-through')}>{label}</span>
    </button>
  )
}

/** Раздел панели: заголовок с кратким итогом и список значений. */
function Section({ title, summary, count, defaultOpen, children }: { title: string; summary: string; count: number; defaultOpen?: boolean; children: ReactNode }) {
  const [open, setOpen] = useState(!!defaultOpen)
  return (
    <section className="border-b border-border" aria-label={title}>
      <button type="button" aria-expanded={open} onClick={() => setOpen((o) => !o)} className="flex w-full items-center gap-2 px-4 py-2.5 text-left hover:bg-secondary/50">
        <span className="w-28 shrink-0 text-xs font-medium">{title}</span>
        <span className={cn('min-w-0 flex-1 truncate text-xs', count ? 'text-foreground' : 'text-muted-foreground')}>{summary}</span>
        {count > 0 && <span className="rounded-full bg-primary px-1.5 text-[10px] font-semibold leading-4 text-primary-foreground">{count}</span>}
        <ChevronDown className={cn('size-3.5 shrink-0 opacity-60 transition-transform', open && 'rotate-180')} />
      </button>
      {open && <div className="px-2 pb-3">{children}</div>}
    </section>
  )
}

/** «Экшен, −Комедия»: что выбрано и что исключено. */
function summaryOf(t: Tri, name: (v: string) => string): string {
  const parts = [...t.inc.map(name), ...t.exc.map((v) => `−${name(v)}`)]
  return !parts.length ? 'Любой' : parts.length <= 2 ? parts.join(', ') : `${parts.slice(0, 2).join(', ')} +${parts.length - 2}`
}

function ListSection({ title, options, value, onChange, single, defaultOpen }: { title: string; options: Opts; value: Tri; onChange: (t: Tri) => void; single?: boolean; defaultOpen?: boolean }) {
  const names = useMemo(() => new Map(options), [options])
  return (
    <Section title={title} count={triCount(value)} summary={summaryOf(value, (v) => names.get(v) ?? v)} defaultOpen={defaultOpen}>
      {options.map(([v, label]) => <TriOption key={v} label={label} state={triState(value, v)} single={single} onClick={() => onChange(single ? pickOne(value, v) : cycleTri(value, v))} />)}
    </Section>
  )
}

/** Жанры, темы и демография живут в одном списке id: каждый раздел правит свою часть одной группы. */
function GenreSections({ value, onChange }: { value: Tri; onChange: (t: Tri) => void }) {
  const genres = useGenres()
  const list = genres.data ?? []
  const all = useMemo(() => new Map(list.map((g) => [String(g.id), g.name])), [list])
  const name = (v: string) => all.get(v) ?? v
  const plain = list.filter((g) => g.kind !== 'theme' && g.kind !== 'demographic')
  const demo = list.filter((g) => g.kind === 'demographic')
  const themes = list.filter((g) => g.kind === 'theme')
  const own = (g: Genre[]) => new Set(g.map((x) => String(x.id)))
  const slice = (g: Genre[]): Tri => { const s = own(g); return { inc: value.inc.filter((x) => s.has(x)), exc: value.exc.filter((x) => s.has(x)) } }
  const state = genres.isLoading ? 'Загрузка…' : genres.error ? 'Не загрузилось' : ''
  const sec = (title: string, g: Genre[], groups?: [string, Genre[]][]) => (
    <Section title={title} count={triCount(slice(g))} summary={state || summaryOf(slice(g), name)}>
      {state ? <p className="px-2 py-1 text-xs text-muted-foreground">{state}</p> : (groups ?? [['', g]]).map(([sub, items]) => items.length > 0 && (
        <div key={sub}>
          {sub && <p className="px-2 pb-1 pt-2 text-[10px] uppercase tracking-wider text-muted-foreground">{sub}</p>}
          {items.map((x) => <TriOption key={x.id} label={x.name} state={triState(value, String(x.id))} onClick={() => onChange(cycleTri(value, String(x.id)))} />)}
        </div>
      ))}
    </Section>
  )
  return <>{sec('Жанры', [...plain, ...demo], [['Жанры', plain], ['Демография', demo]])}{sec('Темы', themes)}</>
}

/** Студий больше тысячи: список с поиском по названию; выбранные всегда наверху. */
function StudioSection({ value, onChange }: { value: Tri; onChange: (t: Tri) => void }) {
  const [open, setOpen] = useState(false)
  const [q, setQ] = useState('')
  const used = triCount(value) > 0
  const studios = useStudios(open || used)
  const list = studios.data ?? []
  const name = (v: string) => list.find((s) => String(s.id) === v)?.name ?? '…'
  const shown = useMemo(() => {
    const t = q.trim().toLowerCase()
    const rest = (t ? list.filter((s) => s.name.toLowerCase().includes(t)) : list).filter((s) => triState(value, String(s.id)) === 'off').slice(0, 80)
    const chosen = list.filter((s) => triState(value, String(s.id)) !== 'off')
    return [...chosen, ...rest]
  }, [list, q, value])
  return (
    <section className="border-b border-border" aria-label="Студия">
      <button type="button" aria-expanded={open} onClick={() => setOpen((o) => !o)} className="flex w-full items-center gap-2 px-4 py-2.5 text-left hover:bg-secondary/50">
        <span className="w-28 shrink-0 text-xs font-medium">Студия</span>
        <span className={cn('min-w-0 flex-1 truncate text-xs', used ? 'text-foreground' : 'text-muted-foreground')}>{summaryOf(value, name)}</span>
        {used && <span className="rounded-full bg-primary px-1.5 text-[10px] font-semibold leading-4 text-primary-foreground">{triCount(value)}</span>}
        <ChevronDown className={cn('size-3.5 shrink-0 opacity-60 transition-transform', open && 'rotate-180')} />
      </button>
      {open && (
        <div className="px-2 pb-3">
          <div className="mx-2 mb-2 flex h-8 items-center gap-2 rounded-md border border-input bg-card px-2">
            <Search className="size-3.5 shrink-0 text-muted-foreground" />
            <input aria-label="Поиск студии" placeholder="Название студии…" value={q} onChange={(e) => setQ(e.target.value)} className="h-full min-w-0 flex-1 bg-transparent text-xs outline-none" />
          </div>
          {studios.isLoading && <p className="px-2 py-2 text-xs text-muted-foreground">Загрузка…</p>}
          {studios.error && <p className="px-2 py-2 text-xs text-destructive">Не удалось загрузить студии</p>}
          {shown.map((s) => <TriOption key={s.id} label={s.name} state={triState(value, String(s.id))} onClick={() => onChange(cycleTri(value, String(s.id)))} />)}
          {!studios.isLoading && !studios.error && !shown.length && <p className="px-2 py-2 text-xs text-muted-foreground">Ничего не найдено</p>}
        </div>
      )}
    </section>
  )
}

const YEARS = yearOptions()
const inputCls = 'h-8 w-full min-w-0 rounded-md border border-input bg-card px-2.5 text-xs outline-none focus:ring-1 focus:ring-ring'

/**
 * Кнопка «Фильтры» и панель справа. Панель стоит в потоке рядом со страницей (колонка FilterLayout) и сужает область плиток, а не накрывает их;
 * результаты обновляются сразу, пока она открыта. Без колонки (узкое окно или FilterLayout не использован) панель оверлеем поверх окна.
 * Все группы множественные и трёхпозиционные (галка, минус, снять); сезон одиночный. Сортировки здесь нет: она снаружи, на панели страницы.
 * hideMylist: в «Моих списках» категория выбирается вкладками, фильтр «Мой список» не нужен.
 */
export function CatalogFilterMenu({ value, onChange, onReset, connected, hideMylist }: {
  value: CatalogFilters; onChange: (patch: Partial<CatalogFilters>) => void; onReset: () => void; connected: boolean; hideMylist?: boolean
}) {
  const [open, setOpen] = useState(false)
  const slot = useFilterSlot()
  const portal = usePortalRoot()   // хук вызывается всегда: условный вызов менял число хуков между рендерами, когда slot появлялся
  const root = slot ?? portal ?? (typeof document !== 'undefined' ? document.body : undefined)
  const n = activeCount(value)
  useEffect(() => {
    if (!open) return
    const k = (e: KeyboardEvent) => { if (e.key === 'Escape') setOpen(false) }
    window.addEventListener('keydown', k)
    return () => window.removeEventListener('keydown', k)
  }, [open])
  const set = (key: TriKey) => (t: Tri) => onChange({ [key]: t } as Partial<CatalogFilters>)
  const yearIncluded = value.year.inc.some((y) => /^\d{4}$/.test(y))
  const toggleYear = (v: string) => {   // сезон живёт только при включённом годе: сняли последний год, сбросили и сезон
    const year = cycleTri(value.year, v)
    onChange({ year, ...(year.inc.some((y) => /^\d{4}$/.test(y)) ? {} : { season: ANY }) })
  }
  const yearNames = useMemo(() => new Map(YEARS), [])
  const seasonNames = new Map(SEASON_OPTIONS)
  const panel = (
    <aside role="dialog" aria-label="Фильтры" className={cn('animate-in fade-in-0 slide-in-from-right-4 flex flex-col border-l border-border bg-card duration-200',
      slot ? 'h-full w-[22rem] max-w-full shrink-0' : 'fixed right-0 top-0 z-40 h-dvh w-[26rem] max-w-full shadow-2xl')}>
      <div className="flex shrink-0 items-center justify-between border-b border-border px-4 py-2.5">
        <span className="text-sm font-semibold">Фильтры{n > 0 && <span className="ml-2 rounded-full bg-primary px-1.5 text-[10px] font-semibold leading-4 text-primary-foreground">{n}</span>}</span>
        <div className="flex items-center gap-1">
          <Button variant="ghost" size="sm" className="h-7 px-2 text-xs text-primary hover:text-primary disabled:text-muted-foreground" disabled={!hasActive(value) && value.season === ANY} onClick={onReset}>Сбросить</Button>
          <Button variant="ghost" size="icon" className="size-7" aria-label="Закрыть панель" onClick={() => setOpen(false)}><X /></Button>
        </div>
      </div>
      <div className="scroll-thin min-h-0 flex-1 overflow-y-auto">
        {connected && !hideMylist && <ListSection title="Мой список" options={MYLIST_OPTIONS} value={value.mylist} onChange={set('mylist')} defaultOpen />}
        <ListSection title="Статус" options={STATUS_OPTIONS} value={value.status} onChange={set('status')} defaultOpen />
        <ListSection title="Тип" options={KIND_OPTIONS} value={value.kind} onChange={set('kind')} defaultOpen />
        <GenreSections value={value.genres} onChange={set('genres')} />
        <Section title="Год" count={triCount(value.year)} summary={summaryOf(value.year, (v) => yearNames.get(v) ?? v)}>
          <div className="max-h-56 overflow-y-auto">
            {YEARS.map(([v, label]) => <TriOption key={v} label={label} state={triState(value.year, v)} onClick={() => toggleYear(v)} />)}
          </div>
        </Section>
        <Section title="Сезон" count={value.season !== ANY && yearIncluded ? 1 : 0} summary={yearIncluded ? (value.season === ANY ? 'Любой' : seasonNames.get(value.season) ?? '') : 'Сначала выберите год'}>
          {yearIncluded
            ? SEASON_OPTIONS.map(([v, label]) => <TriOption key={v} single label={label} state={value.season === v ? 'inc' : 'off'} onClick={() => onChange({ season: value.season === v ? ANY : v })} />)
            : <p className="px-2 py-1 text-xs text-muted-foreground">Сезон работает вместе с выбранным годом.</p>}
        </Section>
        <ListSection title="Длительность серии" options={DURATION_OPTIONS} value={value.duration} onChange={set('duration')} />
        <ListSection title="Возрастной рейтинг" options={RATING_OPTIONS} value={value.rating} onChange={set('rating')} />
        <ListSection title="Первоисточник" options={ORIGIN_OPTIONS} value={value.origin} onChange={set('origin')} />
        <StudioSection value={value.studio} onChange={set('studio')} />
        <div className="space-y-2 px-4 py-3">
          <div className="grid grid-cols-[7rem_1fr] items-center gap-2">
            <span className="text-xs font-medium">Рейтинг</span>
            <div className="flex items-center gap-2">
              <input aria-label="Рейтинг от" placeholder="от" inputMode="decimal" value={value.scoreMin} onChange={(e) => onChange({ scoreMin: e.target.value })} className={inputCls} />
              <span className="text-muted-foreground">—</span>
              <input aria-label="Рейтинг до" placeholder="до" inputMode="decimal" value={value.scoreMax} onChange={(e) => onChange({ scoreMax: e.target.value })} className={inputCls} />
            </div>
          </div>
          <div className="grid grid-cols-4 gap-1.5">
            {RATING_PRESETS.map((p) => {
              const on = value.scoreMin === p.min && value.scoreMax === p.max
              return <Button key={p.label} type="button" size="sm" variant={on ? 'secondary' : 'outline'} aria-pressed={on} className={cn('h-7 px-1 text-[11px]', !on && 'bg-card')} onClick={() => onChange(on ? { scoreMin: '', scoreMax: '' } : { scoreMin: p.min, scoreMax: p.max })}>{p.label}</Button>
            })}
          </div>
        </div>
      </div>
    </aside>
  )
  return (
    <>
      <Button variant="outline" size="sm" className="h-8 gap-2 bg-card px-3" aria-label="Фильтры" aria-haspopup="dialog" aria-expanded={open} onClick={() => setOpen((o) => !o)}>
        <SlidersHorizontal className="size-3.5" />Фильтры
        {n > 0 && <span className="rounded-full bg-primary px-1.5 text-[10px] font-semibold leading-4 text-primary-foreground">{n}</span>}
      </Button>
      {open && root && createPortal(panel, root)}
    </>
  )
}

/**
 * Раскладка страницы с панелью фильтров: слева страница со своей прокруткой, справа колонка для панели (пустая, пока панель закрыта).
 * Колонка в потоке, поэтому панель сужает область плиток, и сетка сама перестраивается. В узком окне (меньше 900px) колонка становится оверлеем поверх страницы.
 */
export function FilterLayout({ children }: { children: ReactNode }) {
  const [slot, setSlot] = useState<HTMLDivElement | null>(null)
  const scroll = useContext(PageScrollCtx)   // позиция прокрутки страницы запоминается и возвращается по «Назад» (Desk.TabContent), поэтому ref и onScroll идут отсюда
  return (
    <FilterSlot.Provider value={slot}>
      <div className="relative flex h-full min-h-0">
        <div ref={scroll?.ref} onScroll={scroll?.onScroll} className="scroll-thin h-full min-w-0 flex-1 overflow-y-auto">{children}</div>
        <div ref={setSlot} className="z-30 h-full shrink-0 max-[900px]:absolute max-[900px]:inset-y-0 max-[900px]:right-0 max-[900px]:max-w-full max-[900px]:shadow-2xl" />
      </div>
    </FilterSlot.Provider>
  )
}

export function CatalogSearch({ value, onChange, label = 'Поиск в каталоге Shikimori' }: { value: string; onChange: (v: string) => void; label?: string }) {
  return (
    <div className="flex h-8 min-w-40 flex-1 items-center gap-2 rounded-md border border-input bg-card px-2.5 sm:max-w-72">
      <Search className="size-3.5 shrink-0 text-muted-foreground" />
      <input aria-label={label} placeholder="Поиск…" value={value} onChange={(e) => onChange(e.target.value)} className="h-full min-w-0 flex-1 bg-transparent text-xs outline-none" />
      {value && <Button variant="ghost" size="icon" className="size-5 shrink-0" aria-label="Очистить поиск" onClick={() => onChange('')}><X /></Button>}
    </div>
  )
}

export { DEFAULT_FILTERS }
