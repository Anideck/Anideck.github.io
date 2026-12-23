import { useEffect, useRef } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { clog } from '@/lib/clog'
import { useRates, setRateNow } from '../hooks'
import { useDesk } from '../store'
import { dlApi } from './api'
import { useLibrary, useOnline } from './hooks'

/** «Открыть вкладку Скачано»: читает ListsPage. */
export const openDownloadsRequest = { pending: false }
export const OPEN_DOWNLOADS = 'fv:open-downloads'

/** Плашка сети, переход в «Скачано» без сети и отправка локальных отметок. */
export function NetStatus() {
  const online = useOnline()
  const lib = useLibrary().data
  const qc = useQueryClient()
  const { open } = useDesk()
  const { connected, error, byAnime, partial, fromSnapshot, isLoading, rates, status } = useRates()
  const redirected = useRef(false)
  const hasFiles = !!lib?.titles.length
  useEffect(() => { clog.info('dl', `DL сеть: ${online ? 'есть' : 'нет'}`, { navigatorOnLine: navigator.onLine }) }, [online])
  useEffect(() => { if (lib) clog.info('dl', `DL на устройстве: тайтлов ${lib.titles.length}, в очереди ${lib.queue.length}`) }, [lib?.titles.length, lib?.queue.length])   // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => {
    if (online) { redirected.current = false; return }
    if (!hasFiles || redirected.current) return
    redirected.current = true
    clog.info('dl', 'DL без сети: открываю «Скачано»')
    openDownloadsRequest.pending = true
    open({ kind: 'lists' })
    dispatchEvent(new Event(OPEN_DOWNLOADS))
  }, [online, hasFiles, open])

  // Тайтла нет в списке, а из «Скачано» серии досмотрены подряд с первой: создаём «Смотрю». Есть в списке: отметка выбрасывается.
  const full = online && connected && !!status?.canWrite && !partial && !fromSnapshot && !isLoading && !error && !!rates
  const sent = useRef(new Set<string>())
  useEffect(() => {
    if (!full) return
    for (const [id, n] of Object.entries(lib?.marks ?? {})) {
      if (sent.current.has(`${id}:${n}`)) continue
      sent.current.add(`${id}:${n}`)
      if (!byAnime.has(Number(id))) void setRateNow(qc, { id: Number(id), status: 'watching', episodes: n })
      void dlApi.clearMark(Number(id))
    }
  }, [full, lib?.marks, byAnime, qc])

  const unsent = lib?.unsent ?? 0
  const tail = unsent ? ` · не отправлено: ${unsent}` : ''
  const text = !online ? `Офлайн${tail}` : connected && error ? `Нет связи с Shikimori${tail}` : unsent ? `Отправляем на Shikimori: ${unsent}` : ''
  return text ? <div role="status" className="pointer-events-none absolute bottom-3 left-1/2 z-40 -translate-x-1/2 rounded-full border border-border bg-card px-3 py-1 text-xs shadow-lg">{text}</div> : null
}
