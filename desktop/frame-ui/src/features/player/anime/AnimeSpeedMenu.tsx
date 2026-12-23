import { Check } from 'lucide-react'
import { A3_RATES, fmtRate } from './logic'
import { useDismiss } from './useDismiss'

/** «Скорость» воспроизведения отдельным окном (не в «Качестве»). */
export function AnimeSpeedMenu({ rate, onRate, onClose }: { rate: number; onRate: (r: number) => void; onClose: () => void }) {
  const ref = useDismiss(onClose)
  return (
    <div className="a3-pop a3-speed" ref={ref} role="dialog" aria-label="Скорость">
      <div className="a3-h first">Скорость</div>
      {A3_RATES.map((r) => (
        <button key={r} className={`a3-row ${r === rate ? 'on' : ''}`} onClick={() => onRate(r)}>
          <span>{r === 1 ? 'Обычная' : fmtRate(r)}</span>{r === 1 ? <small>1×</small> : null}{r === rate && <Check size={15} className="a3-chk" />}
        </button>))}
    </div>)
}
