import { useQuery } from '@tanstack/react-query'
import { Check, Loader2 } from 'lucide-react'
import { a365 } from '@/features/anime365/a365api'
import { useDismiss } from './useDismiss'

/** «Качество» серии. Скачанная серия играет одним файлом: качество у неё не выбирается. */
export function AnimeQualityMenu({ translationId, fileMode, actualHeight, choice, onPick, onClose }: {
  translationId: number; fileMode: boolean; actualHeight: number; choice: number; onPick: (h: number) => void; onClose: () => void
}) {
  const ref = useDismiss(onClose)
  const q = useQuery({ queryKey: ['a365', 'heights', translationId], queryFn: () => a365.heights(translationId), enabled: !fileMode, staleTime: 5 * 60_000, retry: 0 })
  const heights = q.data?.heights ?? []
  const best = heights[0] ?? 0
  const shown = choice > 0 && heights.length && !heights.includes(choice) ? (heights.find((h) => h <= choice) ?? heights[heights.length - 1]) : choice
  return (
    <div className="a3-pop a3-quality" ref={ref} role="dialog" aria-label="Качество">
      <div className="a3-h first">Качество</div>
      {fileMode
        ? <div className="a3-row on static"><span>Скачанный файл</span><small>{actualHeight ? `${actualHeight}p` : ''}</small></div>
        : <>
          <button className={`a3-row ${choice === 0 ? 'on' : ''}`} onClick={() => onPick(0)}><span>Лучшее</span><small>{best ? `${best}p` : ''}</small>{choice === 0 && <Check size={15} className="a3-chk" />}</button>
          {q.isLoading && <div className="a3-note"><Loader2 size={14} className="spin" />Загружаю список качеств…</div>}
          {q.isError && <div className="a3-note">Не удалось получить список качеств</div>}
          {q.data?.hlsOnly && <div className="a3-note">У этой серии только HLS-поток: качество выбирает сам плеер</div>}
          {heights.map((h) => <button key={h} className={`a3-row ${h === shown ? 'on' : ''}`} onClick={() => onPick(h)}><span>{h}p</span>{h === shown && <Check size={15} className="a3-chk" />}</button>)}
        </>}
    </div>)
}
