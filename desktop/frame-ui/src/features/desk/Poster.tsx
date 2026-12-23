import { useEffect, useRef, useState } from 'react'
import type { MouseEvent, ReactNode } from 'react'
import { ExternalLink, Plus, Star } from 'lucide-react'
import { ContextMenu, ContextMenuContent, ContextMenuItem, ContextMenuSeparator, ContextMenuTrigger } from './ui/context-menu'
import { Button } from './ui/button'
import { cn } from './cn'
import { LIST_KEYS, LIST_LABEL, RATE_OF_LIST, STATUS_LABEL } from './rules'
import { useSetRate, useShikiStatus } from './hooks'
import { useDesk } from './store'
import { isLegacyPoster } from './posterUrl'
import { getPrefs } from '@/lib/prefs'
import { prefetchFree } from '../free/useFreeSources'
import type { Anime, ListKey, Rate } from './types'

export const largeGrid = 'grid grid-cols-[repeat(auto-fill,minmax(min(100%,210px),1fr))] gap-x-5 gap-y-7'
export const denseGrid = 'grid grid-cols-[repeat(auto-fill,minmax(180px,1fr))] gap-x-4 gap-y-5'

const SHIKI_IMG = /^https:\/\/((?:[a-z0-9-]+\.)?shikimori\.)(one|io)(?=\/)/i

/** Тот же адрес на втором зеркале Shikimori (.one ↔ .io); для чужих хостов null. */
export function otherShikiHost(url: string): string | null {
  const m = SHIKI_IMG.exec(url)
  return m ? url.replace(SHIKI_IMG, `https://${m[1]}${m[2]!.toLowerCase() === 'one' ? 'io' : 'one'}`) : null
}

/** Адреса, которые уже успешно загрузились в этом сеансе: повторно созданная карточка (возврат «Назад») сразу рисует картинку, без плитки-пустышки. */
const loadedUrls = new Set<string>()
/** Рабочий адрес постера по ключу (id тайтла). Пока он грузится нормально, карточка не откатывается на заглушку `/system/animes/…`,
 *  которую REST отдаёт у новых тайтлов, пока настоящий постер ещё не пришёл из GraphQL. Сами адреса `/system/animes/…` сюда не попадают:
 *  заглушка тоже «загружается успешно», и запомнив её, карточка никогда бы не взяла настоящий постер. */
const okByKey = new Map<string, string>()

/** pending: бэкенд ещё догружает настоящий постер: вместо временного REST-адреса (там может быть заглушка) плитка-ожидание, лишняя картинка не качается. */
export function PosterArt({ src, alt, className, memoKey, pending }: { src: string; alt: string; className?: string; memoKey?: string; pending?: boolean | undefined }) {
  const known = memoKey !== undefined ? okByKey.get(memoKey) : undefined
  const want = known && (!src || isLegacyPoster(src)) ? known : src   // запомненный рабочий адрес держит карточку только против временного/пустого; новый настоящий адрес всегда главнее
  const [cur, setCur] = useState(want)
  const [retried, setRetried] = useState(false)
  const [state, setState] = useState<'loading' | 'ok' | 'err'>(loadedUrls.has(want) ? 'ok' : 'loading')
  const imgRef = useRef<HTMLImageElement>(null)
  useEffect(() => { setCur(want); setRetried(false); setState(loadedUrls.has(want) ? 'ok' : 'loading') }, [want])
  const markOk = (url: string) => {
    loadedUrls.add(url)
    if (memoKey !== undefined && !isLegacyPoster(url)) okByKey.set(memoKey, url)
    setState('ok')
  }
  // Картинка из кэша браузера может быть готова до того, как повесился обработчик onLoad
  useEffect(() => { const i = imgRef.current; if (i && i.complete && i.naturalWidth > 0) markOk(cur) }, [cur])   // eslint-disable-line react-hooks/exhaustive-deps
  const onError = () => {
    if (memoKey !== undefined && okByKey.get(memoKey) === cur) {   // запомненный адрес устарел: возвращаемся к тому, что пришло с данными
      okByKey.delete(memoKey)
      loadedUrls.delete(cur)
      if (src && src !== cur) { setCur(src); setRetried(false); setState('loading'); return }
    }
    // Один раз пробуем второе зеркало, дальше не зацикливаемся
    if (!retried) {
      setRetried(true)
      const next = otherShikiHost(cur)
      if (next) { setCur(next); setState('loading'); return }
    }
    setState('err')   // вместо битой картинки плашка с буквой; придёт другой адрес (постер из GraphQL), эффект выше попробует его
  }
  const waiting = !!pending && (!cur || isLegacyPoster(cur))
  return (
    <div className={cn('relative overflow-hidden bg-card', className)}>
      {waiting
        ? <div className="sk absolute inset-0" />
        : cur && state !== 'err'
          ? <>
              {state === 'loading' && <div className="sk absolute inset-0" />}
              <img ref={imgRef} src={cur} alt={alt} loading="lazy" decoding="async" referrerPolicy="no-referrer" onLoad={() => markOk(cur)} onError={onError}
                className={cn('h-full w-full object-cover transition-opacity duration-200', state === 'ok' ? 'opacity-100' : 'opacity-0')} />
            </>
          : <div className="episode-tile flex h-full w-full items-center justify-center text-2xl font-bold">{alt.charAt(0)}</div>}
      <div className="poster-fade absolute inset-x-0 bottom-0 h-1/3" />
    </div>
  )
}

/** Выбор списка из меню карточки/страницы: запись возможна только после входа в Shikimori (ник даёт чтение). */
export function useListAction() {
  const st = useShikiStatus().data
  const { setConnectOpen } = useDesk()
  const set = useSetRate()
  return (animeId: number, key: ListKey, anime?: Anime | null) => {
    if (!st?.canWrite) { setConnectOpen(true); return }
    set.mutate({ id: animeId, status: RATE_OF_LIST[key], anime })   // карточка нужна, если тайтла ещё нет в списке: он сразу появится на экране
  }
}

/** Бесплатные источники: опрос стартует, пока пользователь только навёл на карточку или кликнул (страница тайтла получит ответы готовыми). Только в режиме «Бесплатные». */
const warmFree = (a: Anime) => { if (getPrefs().source === 'free') prefetchFree({ id: a.id, names: [a.title, a.jp].filter(Boolean), year: a.year, episodes: a.episodes, aired: a.aired }, getPrefs().freeStudio) }
const HOVER_WARM_MS = 150      // мимоходом по сетке карточек не греем

export function AnimeCard({ a, rate, note, footer }: { a: Anime; rate?: Rate | undefined; note?: string | undefined; footer?: ReactNode }) {
  const { open } = useDesk()
  const setList = useListAction()
  const hover = useRef<ReturnType<typeof setTimeout> | undefined>(undefined)
  useEffect(() => () => clearTimeout(hover.current), [])
  const go = (e: MouseEvent) => { warmFree(a); open({ kind: 'title', id: a.id, title: a.title, poster: a.poster || a.posterPreview }, e.ctrlKey || e.metaKey) }
  const total = a.episodes || (a.status === 'ongoing' ? 0 : a.aired)
  const progress = rate ? rate.episodes : undefined
  return (
    <ContextMenu>
      <ContextMenuTrigger asChild>
        <div role="link" tabIndex={0} onKeyDown={(e) => { if (e.target === e.currentTarget && e.key === 'Enter') { warmFree(a); open({ kind: 'title', id: a.id, title: a.title, poster: a.poster || a.posterPreview }, e.ctrlKey) } }}
          onPointerEnter={() => { clearTimeout(hover.current); hover.current = setTimeout(() => warmFree(a), HOVER_WARM_MS) }} onPointerLeave={() => clearTimeout(hover.current)}
          onClick={go} onAuxClick={(e) => { if (e.button === 1) { e.preventDefault(); warmFree(a); open({ kind: 'title', id: a.id, title: a.title, poster: a.poster || a.posterPreview }, true) } }} onMouseDown={(e) => e.button === 1 && e.preventDefault()}
          className="group w-full text-left outline-none">
          <div className="poster-shadow relative aspect-[2/3] overflow-hidden rounded-md ring-1 ring-border transition-all duration-300 group-hover:-translate-y-1 group-hover:ring-primary/50 group-focus-visible:ring-2 group-focus-visible:ring-primary">
            <PosterArt src={a.poster || a.posterPreview} pending={a.posterPending} alt={a.title} memoKey={`a${a.id}`} className="h-full w-full transition-transform duration-300 group-hover:scale-[1.015]" />
            <div className="absolute left-1.5 top-1.5 flex gap-1">
              {progress !== undefined
                ? <span className="rounded border border-on-video/10 bg-glass px-1.5 py-0.5 text-[10px] font-bold text-on-video backdrop-blur-md">{progress}/{total || '?'}</span>
                : <span className="rounded border border-on-video/10 bg-glass px-1.5 py-0.5 text-[10px] font-semibold text-on-video backdrop-blur-md">{STATUS_LABEL[a.status]}</span>}
            </div>
            {a.score > 0 && <span className="absolute right-1.5 top-1.5 flex items-center gap-0.5 rounded bg-warning px-1.5 py-0.5 text-[10px] font-bold text-warning-foreground"><Star className="size-2.5 fill-current" />{a.score.toFixed(2)}</span>}
            {note && <span className="absolute bottom-6 left-1.5 rounded bg-glass px-1.5 py-0.5 text-[9px] font-medium text-on-video backdrop-blur-md">{note}</span>}
            {progress !== undefined && total > 0 && <div className="absolute inset-x-0 bottom-0 h-1 bg-scrim"><div className="h-full bg-primary" style={{ width: `${Math.min(100, (progress / total) * 100)}%` }} /></div>}
          </div>
          <div className="mt-1.5 line-clamp-2 text-[13px] font-medium leading-tight">{a.title}</div>
          <div className="mt-0.5 text-[11px] text-muted-foreground">{[a.kind, a.year || null].filter(Boolean).join(' · ')}</div>
          {footer}
        </div>
      </ContextMenuTrigger>
      <ContextMenuContent className="w-56">
        <ContextMenuItem onClick={() => open({ kind: 'title', id: a.id, title: a.title, poster: a.poster || a.posterPreview })}>Открыть</ContextMenuItem>
        <ContextMenuItem onClick={() => open({ kind: 'title', id: a.id, title: a.title, poster: a.poster || a.posterPreview }, true)}><ExternalLink className="mr-2 size-3.5" />Открыть в новой вкладке</ContextMenuItem>
        <ContextMenuSeparator />
        {LIST_KEYS.map((k) => <ContextMenuItem key={k} onClick={() => setList(a.id, k, a)}><Plus className="mr-2 size-3.5" />{LIST_LABEL[k]}</ContextMenuItem>)}
      </ContextMenuContent>
    </ContextMenu>
  )
}

export function Section({ title, children, action }: { title: string; children: ReactNode; action?: ReactNode }) {
  return (
    <section className="mb-7">
      <div className="mb-3 flex items-center justify-between">
        <h2 className="section-heading text-lg font-semibold">{title}</h2>
        {action}
      </div>
      {children}
    </section>
  )
}

export function GridSkeleton({ n = 12 }: { n?: number }) {
  return <div className={largeGrid}>{Array.from({ length: n }, (_, i) => <div key={i}><div className="sk aspect-[2/3] rounded-md" /><div className="sk mt-2 h-3 w-4/5 rounded" /><div className="sk mt-1.5 h-2.5 w-1/2 rounded" /></div>)}</div>
}

export function ErrorNote({ error, onRetry }: { error: unknown; onRetry?: () => void }) {
  const msg = error instanceof Error ? error.message : String(error)
  return <div className="rounded-md border border-destructive/40 bg-destructive/10 p-4 text-sm"><p>{msg}</p>{onRetry && <Button variant="outline" size="sm" className="mt-3" onClick={onRetry}>Повторить</Button>}</div>
}
