import { ArrowLeft, Check, Minus, Plus, CaptionsOff, X } from 'lucide-react'
import { langName } from '@/lib/langs'
import type { SubtitleInfo } from '@/api'
import { PlateOpacity } from './PlateOpacity'

interface Props {
  tracks: SubtitleInfo[]; active: string   // active: код языка или 'off'
  onToList?: () => void   // серия Anime365: вернуться к списку серий
  cue: string; scale: number; onScale: (n: number) => void; plate: boolean; onPlate: () => void; plateOp: number; onPlateOp: (n: number) => void
  moved: boolean; onResetPos: () => void; onPick: (lang: string) => void; onClose: () => void
  scaleNote?: { own: boolean; def: number; onReset: () => void }   // серия аниме: размер здесь свой для сериала и перевода, а не общий
}

export function SubtitlePanel({ onToList, tracks, active, cue, scale, onScale, plate, onPlate, plateOp, onPlateOp, moved, onResetPos, onPick, onClose, scaleNote }: Props) {
  const clampScale = (n: number) => Math.min(200, Math.max(20, n))
  const isAss = active !== 'off' && tracks.find((t) => t.lang === active)?.format === 'ass'

  return (
    <aside className="p-panel p-subpanel" aria-label="Субтитры">
      <div className="p-panel-head"><b>Субтитры</b><button className="icon-btn" title="Закрыть (C)" onClick={onClose}><X size={18} /></button></div>

      <div className="p-tracks" role="radiogroup">
        {[{ lang: 'off', location: '' } as const, ...tracks].map((t) => (
          <div key={t.lang} className="p-track-wrap">
          <button role="radio" aria-checked={active === t.lang} className={`p-track ${active === t.lang ? 'on' : ''}`} onClick={() => onPick(t.lang)}>
            <span className="dot">{active === t.lang && <Check size={12} strokeWidth={3.2} />}</span>
            <span className="t">{t.lang === 'off' ? 'Выключены' : t.lang === 'und' ? 'Язык не указан' : langName(t.lang)}</span>
            {t.lang !== 'off' && <span className="chip">{t.lang.toUpperCase()}{'format' in t && t.format === 'ass' ? ' · ASS' : ''}</span>}
          </button>
          </div>))}
        {tracks.length === 0 && <div className="p-empty"><CaptionsOff size={18} /><div><b>Субтитров пока нет</b><span>У этой серии нет субтитров.</span></div></div>}
      </div>

      {tracks.length > 0 && <div className="p-cue"><div className="p-label">Сейчас на экране</div>{active === 'off' ? 'Субтитры выключены' : cue || 'Реплика появится во время воспроизведения'}</div>}

      {onToList && <div className="p-sec"><button className="btn p-gen" onClick={onToList}><ArrowLeft size={16} />К списку серий</button></div>}

      <div className="p-size"><span>Размер текста</span>
        <button className="icon-btn sm" aria-label="Меньше" onClick={() => onScale(clampScale(scale - 10))}><Minus size={14} /></button>
        <b>{scale}%</b>
        <button className="icon-btn sm" aria-label="Больше" onClick={() => onScale(clampScale(scale + 10))}><Plus size={14} /></button></div>
      {scaleNote && <div className="p-size row2"><span>{scaleNote.own ? `Только для этого сериала и перевода (по умолчанию ${scaleNote.def}%)` : 'Размер по умолчанию: правка запомнится только для этого сериала и перевода'}</span>
        {scaleNote.own && <button className="p-rst" onClick={scaleNote.onReset}>Сбросить</button>}</div>}
      <div className="p-size row2"><span>Подложка <small>(B)</small></span>
        <button className={`p-tgl ${plate ? 'on' : ''}`} role="switch" aria-checked={plate} aria-label="Подложка под субтитрами" onClick={onPlate}><i /></button></div>
      {plate && <PlateOpacity value={plateOp} onChange={onPlateOp} />}
      {moved && active !== 'off' && <div className="p-size row2"><span>Положение изменено</span><button className="p-rst" onClick={onResetPos}>Сбросить</button></div>}
      {active !== 'off' && <p className="p-hintp">{isAss
        ? 'Субтитры можно перетащить мышью вверх и вниз. Подложка ложится под обычные реплики внизу, надписи и песни не затрагиваются.'
        : 'Субтитры можно перетащить мышью вверх и вниз. Подложка, затемнение и положение общие для всех видео.'}</p>}
    </aside>)
}
