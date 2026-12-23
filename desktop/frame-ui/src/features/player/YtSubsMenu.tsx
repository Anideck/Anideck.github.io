import { useEffect, useRef } from 'react'
import { Check, Loader2, Minus, Plus } from 'lucide-react'
import type { YtSubTrack } from '@/api'
import { trackKey } from './ytSubs'
import { PlateOpacity } from './PlateOpacity'

/** Меню субтитров YouTube: «Выключены» и дорожки ролика (ручные, затем авто). Реплики показывает сам плеер, по времени видео. */
export function YtSubsMenu({ tracks, loading, failed, selected, cuesLoading, cuesFailed, scale, onScale, plate, onPlate, plateOp, onPlateOp, moved, onResetPos, onPick, onClose }: {
  tracks: YtSubTrack[] | undefined; loading: boolean; failed: boolean; selected: YtSubTrack | null
  cuesLoading: boolean; cuesFailed: boolean; scale: number; onScale: (n: number) => void; plate: boolean; onPlate: () => void; plateOp: number; onPlateOp: (n: number) => void; moved: boolean; onResetPos: () => void; onPick: (key: string) => void; onClose: () => void
}) {
  const ref = useRef<HTMLDivElement>(null)
  useEffect(() => {
    const down = (e: PointerEvent) => { if (!ref.current?.contains(e.target as Node) && !(e.target as HTMLElement).closest('.p-sbtn')) onClose() }
    const key = (e: KeyboardEvent) => { if (e.key === 'Escape') { e.stopPropagation(); onClose() } }
    addEventListener('pointerdown', down, true); addEventListener('keydown', key, true)
    return () => { removeEventListener('pointerdown', down, true); removeEventListener('keydown', key, true) }
  }, [onClose])
  return (
    <div className="p-qm p-sm" ref={ref} role="menu" aria-label="Субтитры">
      <div className="h">Субтитры</div>
      <button className={`p-qi ${!selected ? 'on' : ''}`} role="menuitem" onClick={() => onPick('off')}>Выключены{!selected && <Check size={16} />}</button>
      {loading && <div className="p-qnote"><Loader2 size={14} className="spin" />Загружаю список…</div>}
      {failed && <div className="p-qnote">Не удалось получить список субтитров</div>}
      {tracks && !tracks.length && <div className="p-qnote">У этого видео нет субтитров</div>}
      {tracks?.map((t) => {
        const on = selected !== null && trackKey(t) === trackKey(selected)
        return (
          <button key={trackKey(t)} className={`p-qi ${on ? 'on' : ''}`} role="menuitem" onClick={() => onPick(trackKey(t))}>
            <span>{t.name}{t.auto && <small className="tag">авто</small>}</span>
            {on ? (cuesLoading ? <Loader2 size={15} className="spin" /> : <Check size={16} />) : <small>{t.lang}</small>}
          </button>)
      })}
      {selected && cuesFailed && <div className="p-qnote">Не удалось загрузить субтитры, попробуйте выбрать ещё раз</div>}
      {selected?.auto && <p>Автоматические субтитры YouTube получены распознаванием речи и могут ошибаться.</p>}
      <div className="p-size"><span>Размер текста</span>
        <button className="icon-btn sm" aria-label="Меньше" onClick={() => onScale(Math.max(20, scale - 10))}><Minus size={14} /></button><b>{scale}%</b>
        <button className="icon-btn sm" aria-label="Больше" onClick={() => onScale(Math.min(200, scale + 10))}><Plus size={14} /></button></div>
      <div className="p-size row2"><span>Подложка <small>(B)</small></span>
        <button className={`p-tgl ${plate ? 'on' : ''}`} role="switch" aria-checked={plate} aria-label="Подложка под субтитрами" onClick={onPlate}><i /></button></div>
      {plate && <PlateOpacity value={plateOp} onChange={onPlateOp} />}
      {moved && <div className="p-size row2"><span>Положение изменено</span><button className="p-rst" onClick={onResetPos}>Сбросить</button></div>}
      <p>Субтитры можно перетащить мышью. Подложка, положение и скорость запоминаются для этого ролика, затемнение подложки общее.</p>
    </div>)
}
