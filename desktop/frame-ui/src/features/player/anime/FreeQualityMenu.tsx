import { Check, Loader2 } from 'lucide-react'
import type { FreeStream } from '@/features/free/freeApi'
import { useDismiss } from './useDismiss'

/** «Качество» серии бесплатного источника: список потоков приходит вместе с серией (лучший первым), отдельного запроса нет. */
export function FreeQualityMenu({ streams, loading, actualHeight, choice, onPick, onClose }: {
  streams: FreeStream[] | undefined; loading: boolean; actualHeight: number; choice: number; onPick: (h: number) => void; onClose: () => void
}) {
  const ref = useDismiss(onClose)
  const heights = [...new Set((streams ?? []).map((s) => s.height ?? 0).filter((h) => h > 0))].sort((a, b) => b - a)
  const best = heights[0] ?? 0
  const shown = choice > 0 && heights.length && !heights.includes(choice) ? (heights.find((h) => h <= choice) ?? heights[heights.length - 1]) : choice
  return (
    <div className="a3-pop a3-quality" ref={ref} role="dialog" aria-label="Качество">
      <div className="a3-h first">Качество</div>
      <button className={`a3-row ${choice === 0 ? 'on' : ''}`} onClick={() => onPick(0)}><span>Лучшее</span><small>{best ? `${best}p` : actualHeight ? `${actualHeight}p` : ''}</small>{choice === 0 && <Check size={15} className="a3-chk" />}</button>
      {loading && <div className="a3-note"><Loader2 size={14} className="spin" />Загружаю список качеств…</div>}
      {heights.map((h) => <button key={h} className={`a3-row ${h === shown ? 'on' : ''}`} onClick={() => onPick(h)}><span>{h}p</span>{h === shown && <Check size={15} className="a3-chk" />}</button>)}
    </div>)
}
