import { useEffect, useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { a365, A365_TYPE_LABEL, A365_TYPES, type A365ByEpisode, type A365Type } from '../../anime365/a365api'
import { toast } from '@/lib/toast'
import { Button } from '../ui/button'
import { Dialog, DialogContent, DialogDescription, DialogTitle } from '../ui/dialog'
import { cn } from '../cn'
import { LOW_SPACE, size } from './api'
import { useLibrary } from './hooks'
import { loadTranslationsForDownload } from '../episodesLoader'

export type DlRequest =
  | { kind: 'a365'; seriesId: number; seriesTitle: string; malId: number; poster: string; current: A365Type; episodes: { id: number; number: string }[] }
  | { kind: 'free'; malId: number; seriesTitle: string; poster: string; source: string; variants: { id: string; label: string }[]; numbers: number[] }

interface Row { key: string; type?: A365Type; authors: string; label: string }
const HEIGHTS: [number, string][] = [[0, 'Лучшее'], [1080, '1080p'], [720, '720p'], [480, '480p']]
const labelOf = (type: A365Type, authors: string) => `${A365_TYPE_LABEL[type]} · ${authors || 'без подписи'}`

function rowsOf(req: DlRequest, by: A365ByEpisode): Row[] {
  if (req.kind === 'free') return [{ key: '', authors: '', label: 'По умолчанию' }, ...req.variants.map((v) => ({ key: v.id, authors: '', label: v.label }))]
  const byType = by[String(req.episodes[0]?.id)] ?? {}
  const types = [req.current, ...A365_TYPES.filter((t) => t !== req.current)]
  const out = new Map<string, Row>()
  for (const type of types) for (const tr of byType[type] ?? []) if (tr.isActive) out.set(`${type}:${tr.authors}`, { key: `${type}:${tr.authors}`, type, authors: tr.authors, label: tr.authors || 'без подписи' })
  return [...out.values()]
}

/** Поставить серии в очередь с выбранной озвучкой. Возвращает, сколько пропущено. */
export async function enqueue(req: DlRequest, by: A365ByEpisode, key: string, height: number, label = ''): Promise<{ added: number; skipped: number }> {
  let added = 0, skipped = 0
  if (req.kind === 'free') {
    for (const n of req.numbers) {
      await a365.startFreeDownload({ shikimoriId: req.malId, source: req.source, number: n, seriesTitle: req.seriesTitle, poster: req.poster, height, variant: key, label: label || req.source })
      added++
    }
    return { added, skipped }
  }
  const [type, ...rest] = key.split(':') as [A365Type, ...string[]], authors = rest.join(':')
  for (const e of req.episodes) {
    const tr = (by[String(e.id)]?.[type] ?? []).filter((x) => x.isActive && x.authors === authors).sort((a, b) => b.height - a.height)[0]
    if (!tr) { skipped++; continue }
    await a365.startDownload({ translationId: tr.id, seriesId: req.seriesId, episodeId: e.id, seriesTitle: req.seriesTitle, number: e.number, lang: tr.lang || 'ru', malId: req.malId, poster: req.poster, height, label: labelOf(type, authors) })
    added++
  }
  return { added, skipped }
}

export function DownloadDialog({ req, by: table, loaderId, loading, onClose }: { req: DlRequest; by: A365ByEpisode; loaderId: number; loading: boolean; onClose: () => void }) {
  const [full, setFull] = useState<A365ByEpisode | null>(null)
  const ids = req.kind === 'a365' ? req.episodes.map((e) => e.id).join(',') : ''
  useEffect(() => {
    if (!ids) return
    let alive = true
    setFull(null)
    void loadTranslationsForDownload(loaderId, ids.split(',').map(Number)).then((r) => { if (alive) setFull(r) })
    return () => { alive = false }
  }, [loaderId, ids])
  const checking = !!ids && !full
  const by = { ...table, ...full }
  const qc = useQueryClient()
  const lib = useLibrary().data
  const rows = rowsOf(req, by)
  const [picked, setPicked] = useState<string | null>(null)
  const [h, setH] = useState(0)
  const [busy, setBusy] = useState(false)
  const key = picked ?? (req.kind === 'free' ? '' : rows.find((r) => r.type === req.current)?.key ?? null)
  const count = req.kind === 'free' ? req.numbers.length : req.episodes.length
  const title = count === 1 ? `Скачать серию ${req.kind === 'free' ? req.numbers[0] : req.episodes[0]!.number}` : `Скачать серии: ${count}`
  const go = async () => {
    if (key === null) { toast('Выберите озвучку', 'warn'); return }
    setBusy(true)
    try {
      const r = await enqueue(req, by, key, HEIGHTS[h]![0], rows.find((x) => x.key === key && key)?.label)
      toast(r.skipped ? `В очереди. Пропущено серий без этой озвучки: ${r.skipped}` : 'Добавлено в загрузки', r.skipped ? 'warn' : 'ok')
      onClose()
    } catch (e) { toast(e instanceof Error ? e.message : 'Не удалось поставить в очередь', 'error') }
    finally { setBusy(false); void qc.invalidateQueries({ queryKey: ['a365', 'downloads'] }); void qc.invalidateQueries({ queryKey: ['dl'] }) }
  }
  return (
    <Dialog open onOpenChange={(o) => !o && onClose()}>
      <DialogContent className="max-w-md">
        <DialogTitle>{title}</DialogTitle>
        <DialogDescription className={cn(lib && lib.freeBytes < LOW_SPACE && 'text-destructive')}>
          {!lib ? ' ' : lib.freeBytes < LOW_SPACE ? `Мало места: свободно ${size(lib.freeBytes)}` : `Занято ${size(lib.usedBytes)} · свободно ${size(lib.freeBytes)}`}
        </DialogDescription>
        <div className="scroll-thin max-h-[45vh] overflow-y-auto" role="radiogroup" aria-label="Озвучка">
          {!rows.length && <p className="py-4 text-sm text-muted-foreground">{loading || checking ? 'Загружаем варианты…' : navigator.onLine ? 'Переводов у этой серии нет' : 'Не удалось получить список переводов. Проверьте сеть'}</p>}
          {checking && rows.length > 0 && <p className="px-2 py-1 text-xs text-muted-foreground">Уточняем список озвучек…</p>}
          {rows.map((r, i) => (
            <div key={r.key || 'default'}>
              {r.type && r.type !== rows[i - 1]?.type && <p className="px-2 pb-1 pt-3 text-xs text-muted-foreground">{A365_TYPE_LABEL[r.type]}</p>}
              <Button variant={key === r.key ? 'secondary' : 'ghost'} role="radio" aria-checked={key === r.key} className="w-full justify-start" onClick={() => setPicked(r.key)}>{r.label}</Button>
            </div>
          ))}
        </div>
        <Button variant="outline" className="mt-2 w-full" onClick={() => setH((h + 1) % HEIGHTS.length)}>Качество: {HEIGHTS[h]![1]}</Button>
        <div className="mt-3 flex justify-end gap-2"><Button variant="ghost" onClick={onClose}>Закрыть</Button><Button disabled={busy || checking || !rows.length} onClick={() => void go()}>Скачать</Button></div>
      </DialogContent>
    </Dialog>
  )
}
