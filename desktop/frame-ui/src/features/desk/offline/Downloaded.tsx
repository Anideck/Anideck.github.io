import { useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { Pause, Play, Trash2, X } from 'lucide-react'
import { a365, type A365Download } from '../../anime365/a365api'
import { toast } from '@/lib/toast'
import { useDesk } from '../store'
import { Button } from '../ui/button'
import { Dialog, DialogContent, DialogDescription, DialogTitle } from '../ui/dialog'
import { cn } from '../cn'
import { dlApi, LOW_SPACE, plural, size, type LibEpisode, type LibTitle } from './api'
import { useLibrary } from './hooks'
import { askDelete } from './confirm'
import { playDownloaded } from './play'

const statusOf = (j: A365Download) => j.state === 'queued' ? 'В очереди' : j.state === 'paused' ? 'Пауза' : j.state === 'failed' ? j.error || 'Не удалось скачать'
  : [j.progress == null ? '' : `${Math.round(j.progress * 100)}%`, size(j.doneBytes)].filter(Boolean).join(' · ')

/** Удаление серий из «Скачано» (по папкам: у тайтла могут быть и Anime365, и бесплатные). */
export async function removeEpisodes(eps: LibEpisode[]): Promise<void> {
  const groups = new Map<string, LibEpisode[]>()
  for (const e of eps) groups.set(`${e.free}:${e.folder}`, [...(groups.get(`${e.free}:${e.folder}`) ?? []), e])
  for (const g of groups.values()) {
    const r = await a365.deleteDownloaded(g[0]!.folder, g.map((e) => e.number), g[0]!.free)
    const bad = Object.entries(r.failed)
    if (bad.length) toast(`Не удалено: ${bad.map(([n, why]) => `серия ${n}: ${why}`).join('; ')}`, 'warn')
  }
}

export function Poster({ t, className }: { t: LibTitle; className?: string }) {
  const [bad, setBad] = useState(false)
  if (bad || !t.malId) return <div className={cn('flex items-center justify-center bg-secondary p-2 text-center text-xs', className)}>{t.title}</div>
  return <img src={`/api/downloads/poster/${t.malId}`} alt="" onError={(e) => { if (t.poster && e.currentTarget.src !== t.poster) e.currentTarget.src = t.poster; else setBad(true) }} className={cn('object-cover', className)} />
}

export function Downloaded() {
  const qc = useQueryClient()
  const { play } = useDesk()
  const q = useLibrary()
  const [openKey, setOpenKey] = useState<string | null>(null)
  const lib = q.data
  if (!lib) return <p className="py-8 text-sm text-muted-foreground">{q.error ? 'Не удалось прочитать загрузки' : 'Читаем загрузки…'}</p>
  const refresh = () => { void qc.invalidateQueries({ queryKey: ['dl'] }); void qc.invalidateQueries({ queryKey: ['a365'] }) }
  const act = async (f: () => Promise<unknown>) => { try { await f() } catch (e) { toast(e instanceof Error ? e.message : 'Не получилось', 'error') } finally { refresh() } }
  const del = async (title: string, eps: LibEpisode[]) => { if (await askDelete(title)) await act(() => removeEpisodes(eps)) }
  const drop = async (j: A365Download) => { if (await askDelete(`Убрать из загрузок серию ${j.number}?`)) await act(() => a365.cancelDownload(j.id)) }
  const sel = lib.titles.find((t) => t.key === openKey)
  const low = lib.freeBytes < LOW_SPACE
  return (
    <div>
      <p className={cn('mb-5 text-sm', low ? 'text-destructive' : 'text-muted-foreground')}>Занято {size(lib.usedBytes)} · свободно {size(lib.freeBytes)}{low && ' · мало места'}</p>
      {!!lib.queue.length && <section className="mb-8"><h2 className="mb-2 text-lg font-semibold">Очередь</h2>
        {lib.queue.map((j) => {
          const going = j.state === 'queued' || j.state === 'running'
          return (
            <div key={j.id} className="border-b border-border py-2" onContextMenu={(e) => { e.preventDefault(); void drop(j) }}>
              <div className="flex items-center gap-3">
                <div className="min-w-0 flex-1"><p className="truncate text-sm">{j.seriesTitle} · серия {j.number}</p><p className={cn('text-xs', j.state === 'failed' ? 'text-destructive' : 'text-muted-foreground')}>{statusOf(j)}</p></div>
                <Button variant="ghost" size="icon" aria-label={going ? 'Пауза' : j.state === 'paused' ? 'Продолжить' : 'Повторить'} title={going ? 'Пауза' : j.state === 'paused' ? 'Продолжить' : 'Повторить'} onClick={() => void act(() => (going ? dlApi.pause(j.id) : dlApi.resume(j.id)))}>{going ? <Pause className="size-4" /> : <Play className="size-4" />}</Button>
                <Button variant="ghost" size="icon" aria-label="Убрать из загрузок" title="Убрать из загрузок" onClick={() => void drop(j)}><X className="size-4" /></Button>
              </div>
              {j.state === 'running' && <div className="mt-1 h-0.5 bg-secondary"><div className="h-full bg-primary" style={{ width: `${(j.progress ?? 0) * 100}%` }} /></div>}
            </div>)
        })}
      </section>}
      {!!lib.queue.length && !!lib.titles.length && <h2 className="mb-3 text-lg font-semibold">На устройстве</h2>}
      <div className="grid grid-cols-[repeat(auto-fill,minmax(160px,1fr))] gap-4">
        {lib.titles.map((t) => (
          <button key={t.key} type="button" className="rounded-md bg-transparent p-0 text-left" onClick={() => setOpenKey(t.key)} onContextMenu={(e) => { e.preventDefault(); void del(`Удалить «${t.title}» с устройства?`, t.episodes) }}>
            <Poster t={t} className="aspect-[2/3] w-full rounded-md" />
            <p className="mt-2 line-clamp-2 text-sm font-semibold">{t.title}</p>
            <p className="text-xs text-muted-foreground">{t.episodes.length} {plural(t.episodes.length)} · {size(t.episodes.reduce((a, e) => a + e.size, 0))}</p>
          </button>
        ))}
      </div>
      {!lib.titles.length && !lib.queue.length && <p className="py-16 text-center text-sm text-muted-foreground">Нет скачанных серий</p>}
      {!!lib.titles.length && <p className="mt-6 text-xs text-muted-foreground">Щелчок: серии. Правая кнопка: удалить.</p>}
      {sel && <Dialog open onOpenChange={(o) => !o && setOpenKey(null)}>
        <DialogContent className="max-w-lg">
          <DialogTitle>{sel.title}</DialogTitle>
          <DialogDescription>На устройстве: {sel.episodes.length} {plural(sel.episodes.length)}</DialogDescription>
          <div className="scroll-thin max-h-[55vh] overflow-y-auto">
            {sel.episodes.map((e) => (
              <div key={e.path} className="flex items-center gap-1">
                <Button variant="ghost" className="min-w-0 flex-1 justify-between gap-3" onClick={() => { setOpenKey(null); void playDownloaded(sel, e.number, play) }}>
                  <span>Серия {e.number}</span><span className="truncate text-xs text-muted-foreground">{[e.label, e.height ? `${e.height}p` : '', size(e.size)].filter(Boolean).join(' · ')}</span>
                </Button>
                <Button variant="ghost" size="icon" aria-label={`Удалить серию ${e.number}`} onClick={() => void del(`Удалить серию ${e.number}?`, [e])}><Trash2 className="size-4" /></Button>
              </div>
            ))}
          </div>
          <div className="mt-3 flex justify-between gap-2"><Button variant="ghost" onClick={() => void del(`Удалить «${sel.title}» с устройства?`, sel.episodes)}>Удалить тайтл</Button><Button variant="secondary" onClick={() => setOpenKey(null)}>Закрыть</Button></div>
        </DialogContent>
      </Dialog>}
    </div>
  )
}
