import { useEffect, useRef, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Bell, ChevronDown, Copy, Heart, History, Home, LayoutGrid, Moon, Pin, Play as PlayIcon, Plus, Search, Settings, Sun, UserRound, X } from 'lucide-react'
import { a365, A365_TYPE_LABEL } from '../anime365/a365api'
import { getPrefs, resolveTheme, setPrefs, usePrefs } from '@/lib/prefs'
import { shiki } from './api'
import { useRates, useShikiStatus } from './hooks'
import { useNewEpisodes } from './newEpisodes'
import { pageTitle, useDesk, type Page } from './store'
import { PosterArt } from './Poster'
import { Button } from './ui/button'
import { ContextMenu, ContextMenuContent, ContextMenuItem, ContextMenuSeparator, ContextMenuTrigger } from './ui/context-menu'
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from './ui/dropdown-menu'
import { Popover, PopoverContent, PopoverTrigger } from './ui/popover'
import { cn } from './cn'

const Favicon = () => <span className="flex size-4 items-center justify-center rounded-sm bg-primary text-[8px] font-black text-primary-foreground">A</span>

/** Полоса вкладок. Рамка окна у Electron родная, поэтому кнопок «свернуть/закрыть» здесь нет. */
export function TabBar() {
  const { tabs, active, activate, close, newTab, pin, duplicate, closeMany } = useDesk()
  const [overflow, setOverflow] = useState(false)
  const strip = useRef<HTMLDivElement>(null)
  useEffect(() => {
    const el = strip.current
    if (!el) return
    const ro = new ResizeObserver(() => setOverflow(el.scrollWidth > el.clientWidth))
    ro.observe(el)
    setOverflow(el.scrollWidth > el.clientWidth)
    el.querySelector('[data-active="true"]')?.scrollIntoView({ behavior: 'smooth', block: 'nearest', inline: 'nearest' })
    return () => ro.disconnect()
  }, [tabs, active])
  return (
    <div className="flex h-12 select-none items-center border-b border-border bg-mica pl-4 pr-2">
      <div className="mr-6 flex shrink-0 items-center gap-2 self-center"><span className="flex size-6 items-center justify-center rounded-md border border-border bg-secondary text-[11px] font-bold">A</span><span className="hidden text-xs font-semibold sm:block">Anime365</span></div>
      <div ref={strip} aria-label="Вкладки" className="tab-strip flex min-w-0 flex-1 items-center gap-2 overflow-x-auto" onWheel={(e) => { if (Math.abs(e.deltaY) > Math.abs(e.deltaX)) e.currentTarget.scrollBy({ left: e.deltaY, behavior: 'smooth' }) }}>
        {tabs.map((t) => (
          <ContextMenu key={t.id}>
            <ContextMenuTrigger asChild>
              <div data-active={t.id === active} role="tab" aria-selected={t.id === active} aria-label={pageTitle(t.page)} title={pageTitle(t.page)} tabIndex={0}
                onKeyDown={(e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); activate(t.id) } }}
                onClick={() => activate(t.id)} onAuxClick={(e) => { if (e.button === 1 && !t.pinned) close(t.id) }} onMouseDown={(e) => e.button === 1 && e.preventDefault()}
                className={cn('group relative flex h-8 shrink-0 cursor-default items-center gap-2 rounded-full border px-3 text-xs transition-colors', t.pinned ? 'w-9 justify-center px-0' : 'w-48', t.id === active ? 'border-input bg-tab-active text-foreground' : 'border-border text-muted-foreground hover:bg-tab-active/60')}>
                <Favicon />
                {!t.pinned && <span className="min-w-0 flex-1 truncate">{pageTitle(t.page)}</span>}
                {!t.pinned && <Button variant="ghost" aria-label="Закрыть вкладку" onClick={(e) => { e.stopPropagation(); close(t.id) }} className="size-5 shrink-0 rounded-full p-0 opacity-0 transition-opacity group-focus-within:opacity-100 group-hover:opacity-100"><X className="size-3" /></Button>}
              </div>
            </ContextMenuTrigger>
            <ContextMenuContent className="w-60">
              <ContextMenuItem onSelect={() => pin(t.id)}><Pin />{t.pinned ? 'Открепить вкладку' : 'Закрепить вкладку'}</ContextMenuItem>
              <ContextMenuItem onSelect={() => duplicate(t.id)}><Copy />Дублировать</ContextMenuItem>
              <ContextMenuSeparator />
              <ContextMenuItem onSelect={() => closeMany(t.id, 'others')}>Закрыть другие вкладки</ContextMenuItem>
              <ContextMenuItem onSelect={() => closeMany(t.id, 'right')}>Закрыть вкладки справа</ContextMenuItem>
              <ContextMenuSeparator />
              <ContextMenuItem onSelect={() => close(t.id)}><X />Закрыть</ContextMenuItem>
            </ContextMenuContent>
          </ContextMenu>
        ))}
      </div>
      <Button variant="ghost" size="icon" aria-label="Новая вкладка" onClick={newTab} className="mx-1 size-7 shrink-0 rounded-full"><Plus /></Button>
      {overflow && (
        <DropdownMenu>
          <DropdownMenuTrigger asChild><Button variant="ghost" size="icon" aria-label="Все вкладки" title="Все вкладки" className="size-7 shrink-0"><ChevronDown /></Button></DropdownMenuTrigger>
          <DropdownMenuContent className="max-h-96 w-72 overflow-y-auto">
            {tabs.map((t) => <DropdownMenuItem key={t.id} onSelect={() => activate(t.id)}><Favicon /><span className="truncate">{pageTitle(t.page)}</span>{t.pinned && <Pin className="ml-auto" />}{t.id === active && <span className="ml-auto text-primary">●</span>}</DropdownMenuItem>)}
          </DropdownMenuContent>
        </DropdownMenu>
      )}
    </div>
  )
}

const NAV = [
  { kind: 'home', label: 'Главная', icon: Home },
  { kind: 'catalog', label: 'Каталог', icon: LayoutGrid },
  { kind: 'lists', label: 'Мои списки', icon: Heart },
  { kind: 'history', label: 'История', icon: History },
] as const

const btn = 'group relative flex size-11 items-center justify-center rounded-lg transition-colors'
const tip = 'pointer-events-none absolute left-full z-50 ml-2 whitespace-nowrap rounded-md border border-border bg-popover px-2 py-1 text-xs text-popover-foreground opacity-0 shadow-lg transition-opacity group-hover:opacity-100'

/** from: раздел, из которого открыта страница тайтла/деталей/человека (подсвечивается в меню); по умолчанию каталог. */
export function SideNav({ page, from, onSearch }: { page: Page; from?: string | undefined; onSearch: () => void }) {
  const { open, openSettings, setConnectOpen, setA365LoginOpen } = useDesk()
  const { theme } = usePrefs()
  const light = resolveTheme(theme) === 'light'
  const { rates, connected } = useRates()
  const shikiSt = useShikiStatus().data
  const a365St = useQuery({ queryKey: ['a365', 'status'], queryFn: a365.status, retry: false }).data
  const { items: updates, checking, failed, wanted, freeMode } = useNewEpisodes(rates)   // только серии с переводом выбранного типа (см. newEpisodes.ts)
  const [seen, setSeen] = useState('')   // что уже видели в списке: точка снова загорается, когда появилась серия, которой там не было
  const sig = updates.map((u) => `${u.rate.animeId}:${u.number}`).join(',')
  const inner = page.kind === 'title' || page.kind === 'details' || page.kind === 'person' || page.kind === 'episode'
  const isOn = (k: string) => (inner ? k === (from ?? 'catalog') : page.kind === k)
  return (
    <nav className="flex w-14 shrink-0 flex-col items-center gap-1 bg-mica py-2">
      <Button variant="ghost" title="Поиск (Ctrl+K)" onClick={onSearch} className={cn(btn, 'mb-2 text-muted-foreground hover:bg-secondary hover:text-foreground')}><Search className="size-[18px]" /></Button>
      {NAV.map((n) => (
        <Button variant="ghost" key={n.kind} title={n.label} onClick={(e) => open({ kind: n.kind }, e.ctrlKey)} onAuxClick={(e) => e.button === 1 && open({ kind: n.kind }, true)}
          className={cn(btn, isOn(n.kind) ? 'bg-secondary text-primary' : 'text-muted-foreground hover:bg-secondary hover:text-foreground')}>
          {isOn(n.kind) && <span className="absolute left-0 top-1/2 h-4 w-[3px] -translate-y-1/2 rounded-full bg-primary" />}
          <n.icon className="size-[18px]" /><span className={tip}>{n.label}</span>
        </Button>
      ))}
      <Button variant="ghost" title="Настройки (Ctrl+,)" onClick={openSettings} className={cn(btn, 'mt-auto', isOn('settings') ? 'bg-secondary text-primary' : 'text-muted-foreground hover:bg-secondary hover:text-foreground')}>
        {isOn('settings') && <span className="absolute left-0 top-1/2 h-4 w-[3px] -translate-y-1/2 rounded-full bg-primary" />}<Settings className="size-[18px]" /><span className={tip}>Настройки</span></Button>
      <Button variant="ghost" size="icon" title={light ? 'Тёмная тема' : 'Светлая тема'} aria-label="Сменить тему" onClick={() => setPrefs({ theme: resolveTheme(getPrefs().theme) === 'light' ? 'dark' : 'light' })} className={btn}>{light ? <Moon /> : <Sun />}</Button>
      <Popover onOpenChange={(o) => { if (o) setSeen(sig) }}>
        <PopoverTrigger asChild>
          <Button variant="ghost" size="icon" title="Новые серии" aria-label="Уведомления" className={btn}><Bell />{updates.length > 0 && seen !== sig && <span className="absolute right-2 top-2 size-2 rounded-full bg-primary" />}</Button>
        </PopoverTrigger>
        <PopoverContent side="right" align="end" className="w-80 max-w-[calc(100vw-76px)]">
          <h3 className="mb-2 font-semibold">Новые серии</h3>
          <div className="scroll-thin max-h-80 overflow-y-auto">
            {updates.map(({ rate: r, number, tag }) => (
              <Button key={r.animeId} variant="ghost" onClick={(e) => open({ kind: 'title', id: r.animeId, title: r.anime!.title, poster: r.anime!.poster || r.anime!.posterPreview }, e.ctrlKey || e.metaKey)} className="h-auto w-full justify-start whitespace-normal py-2 text-left">
                <PlayIcon /><span><span className="block text-sm">{r.anime!.title}</span><span className="text-xs text-primary">Серия {number} · {tag ?? A365_TYPE_LABEL[wanted]}</span></span>
              </Button>
            ))}
            {!updates.length && <p className="text-sm text-muted-foreground">{!connected ? 'Подключите Shikimori, чтобы видеть новые серии из вашего списка «Смотрю»' : checking ? (freeMode ? 'Проверяю серии в бесплатных источниках…' : 'Проверяю серии в Anime365…') : failed ? (freeMode ? 'Не удалось проверить бесплатные источники. Проверьте соединение' : 'Не удалось проверить Anime365. Проверьте вход и соединение') : freeMode ? 'Новых серий в бесплатных источниках нет' : `Новых серий с переводом «${A365_TYPE_LABEL[wanted]}» нет`}</p>}
            {!!updates.length && checking && <p className="px-1 pt-2 text-xs text-muted-foreground">Проверяю остальные…</p>}
            {!!updates.length && !checking && failed && <p className="px-1 pt-2 text-xs text-muted-foreground">Часть тайтлов проверить не удалось</p>}
          </div>
        </PopoverContent>
      </Popover>
      <Popover>
        <PopoverTrigger asChild>
          <Button variant="ghost" size="icon" aria-label="Профиль" title="Профиль" className="relative mb-1 size-11">
            {shikiSt?.avatar ? <img src={shikiSt.avatar} alt="" referrerPolicy="no-referrer" className="size-8 rounded-full object-cover" /> : <span className="flex size-8 items-center justify-center rounded-full bg-secondary text-primary"><UserRound /></span>}
            {connected && <span className="absolute bottom-1 right-1 size-2 rounded-full bg-primary ring-2 ring-mica" />}
          </Button>
        </PopoverTrigger>
        <PopoverContent side="right" align="end" className="w-72 space-y-3">
          <div>
            <h3 className="font-semibold">Shikimori</h3>
            <p className="mt-1 text-xs text-muted-foreground">{shikiSt?.mode === 'oauth' ? `${shikiSt.nickname} · вход выполнен` : shikiSt?.mode === 'nick' ? `${shikiSt.nickname} · только чтение` : 'Не подключён'}</p>
            <Button size="sm" variant="outline" className="mt-2" onClick={() => setConnectOpen(true)}>{connected ? 'Управление' : 'Подключить'}</Button>
          </div>
          <div>
            <h3 className="font-semibold">Anime365</h3>
            <p className="mt-1 text-xs text-muted-foreground">{a365St?.loggedIn ? 'Вы вошли' : 'Не вошли: серии не откроются'}</p>
            {!a365St?.loggedIn && <Button size="sm" variant="outline" className="mt-2" onClick={() => setA365LoginOpen(true)}>Войти</Button>}
            {a365St?.loggedIn && <Button size="sm" variant="ghost" className="mt-2" onClick={() => void a365.logout().then(() => window.location.reload())}>Выйти</Button>}
          </div>
        </PopoverContent>
      </Popover>
    </nav>
  )
}

/** Быстрый поиск (Ctrl+K): запрос идёт в Shikimori с задержкой, чтобы не расходовать лимит на каждую букву. */
export function QuickSearch({ onClose }: { onClose: () => void }) {
  const { open } = useDesk()
  const [q, setQ] = useState('')
  const [term, setTerm] = useState('')
  const ref = useRef<HTMLInputElement>(null)
  useEffect(() => ref.current?.focus(), [])
  useEffect(() => { const t = setTimeout(() => setTerm(q.trim()), 350); return () => clearTimeout(t) }, [q])
  const res = useQuery({ queryKey: ['shiki', 'quick', term], queryFn: () => shiki.animes({ q: term, limit: 8 }), enabled: term.length >= 2, staleTime: 60_000, retry: false })
  const items = res.data?.items ?? []
  const pick = (a: (typeof items)[number], newTab: boolean) => { open({ kind: 'title', id: a.id, title: a.title, poster: a.poster || a.posterPreview }, newTab); onClose() }
  return (
    <div className="fixed inset-0 z-50 flex justify-center bg-scrim pt-20" onClick={onClose}>
      <div className="page-in h-fit w-[760px] max-w-[94vw] overflow-hidden rounded-xl border border-border bg-popover shadow-2xl" onClick={(e) => e.stopPropagation()}>
        <div className="flex items-center gap-2 border-b border-border px-4">
          <Search className="size-5 text-muted-foreground" />
          <input ref={ref} value={q} onChange={(e) => setQ(e.target.value)} placeholder="Поиск аниме… (Enter — открыть, Ctrl+Enter — в новой вкладке)" className="h-14 flex-1 bg-transparent text-base outline-none"
            onKeyDown={(e) => { if (e.key === 'Escape') onClose(); if (e.key === 'Enter' && items[0]) pick(items[0], e.ctrlKey) }} />
        </div>
        <div className="scroll-thin max-h-[34rem] overflow-auto p-1.5">
          {term.length < 2 && <p className="p-5 text-center text-sm text-muted-foreground">Введите название на русском или ромадзи</p>}
          {res.isFetching && <p className="p-5 text-center text-sm text-muted-foreground">Ищем…</p>}
          {res.error && <p className="p-5 text-center text-sm text-destructive-foreground">{res.error instanceof Error ? res.error.message : 'Ошибка поиска'}</p>}
          {!res.isFetching && term.length >= 2 && !res.error && !items.length && <p className="p-5 text-center text-sm text-muted-foreground">Ничего не найдено</p>}
          {items.map((a) => (
            <Button variant="ghost" key={a.id} onClick={(e) => pick(a, e.ctrlKey)} className="flex h-auto w-full items-center justify-start gap-4 rounded-md px-3 py-2.5 text-left hover:bg-accent">
              <PosterArt src={a.posterPreview || a.poster} alt={a.title} className="h-[60px] w-10 shrink-0 rounded" />
              <span className="min-w-0 flex-1"><span className="block truncate text-base">{a.title}</span><span className="block truncate text-[13px] font-normal text-muted-foreground">{a.jp} · {a.kind} · {a.year || '—'}</span></span>
              <span className="text-sm text-warning">★ {a.score || '—'}</span>
            </Button>
          ))}
        </div>
      </div>
    </div>
  )
}
