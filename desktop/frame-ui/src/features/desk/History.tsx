import { useMemo } from 'react'
import { useQuery } from '@tanstack/react-query'
import { AlertCircle, Clock, Download, History as HistoryIcon, Play } from 'lucide-react'
import { a365, fmtTime, type A365Continue, type A365Event } from '../anime365/a365api'
import { useDesk } from './store'
import { useShikiHistory } from './hooks'
import { agoLabel, recentHistory } from './rules'
import { ErrorNote, PosterArt } from './Poster'
import { Button } from './ui/button'

const when = (ts: number) => {
  const d = new Date(ts * (ts < 1e12 ? 1000 : 1)), now = new Date()
  const days = Math.round((new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime() - new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime()) / 86_400_000)
  return days <= 0 ? 'Сегодня' : days === 1 ? 'Вчера' : days < 7 ? `${days} дн. назад` : d.toLocaleDateString('ru')
}

const ms = (ts: number) => ts * (ts < 1e12 ? 1000 : 1)

type Row = { key: string; at: number; watch: A365Continue; event?: undefined } | { key: string; at: number; event: A365Event; watch?: undefined }

/** Подпись события журнала: что произошло с серией. Неизвестный вид (на будущее: субтитры) показывается общей строкой. */
function describe(e: A365Event): { text: string; error: boolean } {
  const n = e.number ? `Серия ${e.number}` : 'Серия'
  if (e.kind === 'download') return e.status === 'ok' ? { text: `${n} · скачана`, error: false } : { text: `${n} · не удалось скачать${e.detail ? `: ${e.detail}` : ''}`, error: true }
  if (e.kind === 'subs') return e.status === 'ok' ? { text: `${n} · субтитры готовы`, error: false } : { text: `${n} · субтитры не созданы${e.detail ? `: ${e.detail}` : ''}`, error: true }
  return { text: `${n} · ${e.status === 'ok' ? 'готово' : 'ошибка'}${e.detail ? `: ${e.detail}` : ''}`, error: e.status !== 'ok' }
}

/** События аккаунта Shikimori за последние 24 часа карточками в ряд (серия просмотрена, оценка, добавление в список). */
function ShikiHistory() {
  const { open } = useDesk()
  const h = useShikiHistory()
  const now = Date.now()
  const items = recentHistory(h.data ?? [], now)
  return (
    <section className="mb-6" aria-label="История Shikimori">
      <h2 className="mb-2 flex items-center gap-2 text-sm font-semibold"><Clock className="size-4 text-primary" />Shikimori · за 24 часа</h2>
      {h.error ? <ErrorNote error={h.error} onRetry={() => void h.refetch()} />
        : h.isLoading ? <p className="py-3 text-sm text-muted-foreground">Загружаю историю Shikimori…</p>
        : !items.length ? <p className="py-3 text-sm text-muted-foreground">История пуста</p>
        : (
          <div className="flex gap-3 overflow-x-auto pb-2">
            {items.map((it) => {
              const a = it.anime, title = a?.russian || a?.name || 'Тайтл удалён'
              return (
                <button key={it.id} disabled={!a || a.id <= 0} onClick={(e) => (a && a.id > 0 ? open({ kind: 'title', id: a.id, title }, e.ctrlKey) : undefined)}
                  className="w-32 shrink-0 text-left disabled:cursor-default" title={it.description}>
                  <PosterArt src={a?.poster ?? ''} pending={a?.posterPending} alt={title} className="aspect-[2/3] w-full rounded-md" />
                  <span className="mt-1 block truncate text-sm">{title}</span>
                  <span className="line-clamp-2 text-[11px] text-muted-foreground">{it.description}</span>
                  <span className="text-[11px] text-muted-foreground">{agoLabel(it.createdAt, now)}</span>
                </button>)
            })}
          </div>)}
    </section>
  )
}

/** История: просмотр серий Anime365 (позиция, серия, время) вместе с событиями приложения (скачивание серий, позже субтитры), новые сверху. */
export function HistoryPage() {
  const { open, watch } = useDesk()
  const q = useQuery({ queryKey: ['a365', 'continue'], queryFn: a365.continueList, staleTime: 0, retry: false })
  const ev = useQuery({ queryKey: ['a365', 'events'], queryFn: () => a365.events(), staleTime: 0, retry: false })   // журнал вторичен: если он не ответил, просмотр всё равно виден
  const rows = useMemo<Row[]>(() => [
    ...(q.data ?? []).map((c): Row => ({ key: `w${c.seriesId}`, at: ms(c.updatedAt), watch: c })),
    ...(ev.data?.events ?? []).map((e): Row => ({ key: `e${e.id}`, at: ms(e.at), event: e })),
  ].sort((a, b) => b.at - a.at), [q.data, ev.data])
  return (
    <div className="page-in p-6">
      <h1 className="mb-4 flex items-center gap-2 text-xl font-bold"><HistoryIcon className="size-5 text-primary" />История</h1>
      <ShikiHistory />
      <h2 className="mb-2 text-sm font-semibold">В приложении</h2>
      {q.error && <ErrorNote error={q.error} onRetry={() => void q.refetch()} />}
      {!q.isLoading && !ev.isLoading && !q.error && !rows.length && <p className="py-10 text-center text-sm text-muted-foreground">Пока ничего не происходило</p>}
      {rows.length > 0 && (
        <div className="overflow-hidden rounded-lg border border-border">
          {rows.map((r) => {
            if (r.watch) {
              const c = r.watch, n = parseFloat(c.number)
              return (
                <div key={r.key} className="flex items-center gap-3 border-b border-border px-3 py-2 last:border-0 hover:bg-secondary/60">
                  <PosterArt src={c.poster} alt={c.title} className="h-12 w-8 shrink-0 rounded-sm" />
                  <button onClick={(e) => (c.malId > 0 ? open({ kind: 'title', id: c.malId, title: c.title }, e.ctrlKey) : undefined)} className="min-w-0 flex-1 text-left">
                    <span className="block truncate text-sm">{c.title || `Сериал ${c.seriesId}`}</span>
                    <span className="text-[11px] text-muted-foreground">Серия {c.number || '?'} · {fmtTime(c.positionSec)} · {when(c.updatedAt)}</span>
                  </button>
                  <Button size="sm" disabled={c.malId <= 0} onClick={() => watch(c.malId, Number.isFinite(n) ? n : 'next')}><Play className="fill-current" />Продолжить</Button>
                </div>)
            }
            const e = r.event, d = describe(e), num = parseFloat(e.number)
            return (
              <div key={r.key} className="flex items-center gap-3 border-b border-border px-3 py-2 last:border-0 hover:bg-secondary/60">
                <PosterArt src={e.poster} alt={e.title} className="h-12 w-8 shrink-0 rounded-sm" />
                <button onClick={(ev2) => (e.malId > 0 ? open({ kind: 'title', id: e.malId, title: e.title }, ev2.ctrlKey) : undefined)} className="min-w-0 flex-1 text-left">
                  <span className="block truncate text-sm">{e.title || `Сериал ${e.seriesId}`}</span>
                  <span className={`flex items-center gap-1 text-[11px] ${d.error ? 'text-destructive' : 'text-muted-foreground'}`}>
                    {d.error ? <AlertCircle className="size-3 shrink-0" /> : <Download className="size-3 shrink-0" />}
                    <span className="truncate">{d.text} · {when(e.at)}</span>
                  </span>
                </button>
                {!d.error && e.kind === 'download' && <Button size="sm" variant="secondary" disabled={e.malId <= 0} onClick={() => watch(e.malId, Number.isFinite(num) ? num : 'next')}><Play className="fill-current" />Смотреть</Button>}
              </div>)
          })}
        </div>
      )}
    </div>
  )
}
