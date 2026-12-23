import { Search, SlidersHorizontal, X } from 'lucide-react'
import { Button } from './ui/button'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from './ui/select'
import { DropdownMenu, DropdownMenuCheckboxItem, DropdownMenuContent, DropdownMenuTrigger } from './ui/dropdown-menu'
import type { Genre } from './types'

export function CompactSelect({ label, value, onChange, options }: { label: string; value: string; onChange: (value: string) => void; options: [string, string][] }) {
  return (
    <Select value={value} onValueChange={onChange}>
      <SelectTrigger aria-label={label} title={label} className="h-8 w-auto min-w-28 gap-2 bg-card px-2.5 text-xs"><SelectValue /></SelectTrigger>
      <SelectContent>{options.map(([key, name]) => <SelectItem key={key} value={key}>{name}</SelectItem>)}</SelectContent>
    </Select>
  )
}

export interface ToolbarFilters { query: string; kind: string; minimumScore: number; status: string; genres?: number[] }

/** Поиск и фильтры каталога и списков. Жанры показываются, только если передан их список (в списках пользователя жанров у записей нет). */
export function CollectionToolbar({ filters, onChange, sortOptions, sortValue, onSort, onReset, active, searchLabel = 'Поиск в списке', genreList }: {
  filters: ToolbarFilters; onChange: (patch: Partial<ToolbarFilters>) => void; sortOptions: [string, string][]; sortValue: string; onSort: (v: string) => void
  onReset: () => void; active: boolean; searchLabel?: string; genreList?: Genre[]
}) {
  const sel = filters.genres ?? []
  return (
    <div className="mb-4 flex flex-wrap items-center gap-2 border-b border-border pb-3" role="toolbar" aria-label="Поиск и фильтры">
      <div className="flex h-8 min-w-40 flex-1 items-center gap-2 rounded-md border border-input bg-card px-2.5 sm:max-w-64">
        <Search className="size-3.5 shrink-0 text-muted-foreground" />
        <input aria-label={searchLabel} placeholder="Поиск…" value={filters.query} onChange={(e) => onChange({ query: e.target.value })} className="h-full min-w-0 flex-1 bg-transparent text-xs outline-none" />
        {filters.query && <Button variant="ghost" size="icon" className="size-5 shrink-0" aria-label="Очистить поиск" onClick={() => onChange({ query: '' })}><X /></Button>}
      </div>
      <CompactSelect label="Тип" value={filters.kind} onChange={(kind) => onChange({ kind })} options={[['all', 'Все типы'], ['TV', 'Сериалы (TV)'], ['Фильм', 'Фильмы'], ['special', 'OVA / ONA']]} />
      <CompactSelect label="Рейтинг от" value={String(filters.minimumScore)} onChange={(v) => onChange({ minimumScore: Number(v) })} options={[['0', 'Любой рейтинг'], ['7', 'Рейтинг 7.0+'], ['8', 'Рейтинг 8.0+'], ['9', 'Рейтинг 9.0+']]} />
      {genreList && (
        <DropdownMenu>
          <DropdownMenuTrigger asChild><Button variant="outline" size="sm" className="h-8 bg-card px-2.5" aria-label="Жанры"><SlidersHorizontal className="size-3.5" />{sel.length ? `Жанры: ${sel.length}` : 'Жанры'}</Button></DropdownMenuTrigger>
          <DropdownMenuContent className="max-h-80 w-60 overflow-y-auto">
            {genreList.map((g) => <DropdownMenuCheckboxItem key={g.id} checked={sel.includes(g.id)} onSelect={(e) => e.preventDefault()} onCheckedChange={(c) => onChange({ genres: c ? [...sel, g.id] : sel.filter((x) => x !== g.id) })}>{g.name}</DropdownMenuCheckboxItem>)}
          </DropdownMenuContent>
        </DropdownMenu>
      )}
      <CompactSelect label="Статус тайтла" value={filters.status} onChange={(status) => onChange({ status })} options={[['all', 'Все статусы'], ['ongoing', 'Онгоинг'], ['released', 'Завершён'], ['announced', 'Анонс']]} />
      <CompactSelect label="Сортировка" value={sortValue} onChange={onSort} options={sortOptions} />
      {active && <Button variant="ghost" size="icon" className="size-8 shrink-0" title="Сбросить фильтры" aria-label="Сбросить фильтры" onClick={onReset}><X /></Button>}
    </div>
  )
}
