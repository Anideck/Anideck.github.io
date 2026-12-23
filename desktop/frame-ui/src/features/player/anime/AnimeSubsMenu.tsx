import { Minus, Plus, Wand2 } from 'lucide-react'
import { describe, type SubOption } from '../subtracks'
import { PlateOpacity } from '../PlateOpacity'
import { useDismiss } from './useDismiss'

/**
 * «Субтитры»: включить/выключить, выбрать из доступных для этой серии, размер и подложка (то, что умеет бэкенд: размер файла, подложка с затемнением,
 * положение перетаскиванием), переход к генерации. Дорожек нет и серия не скачана, кнопки «Субтитры» в панели просто нет.
 */
export function AnimeSubsMenu({ options, selected, onPick, onOn, scale, onScale, scaleOwn, scaleDefault, onResetScale, plate, onPlate, plateOp, onPlateOp, moved, onResetPos, canGenerate, onGenerate, onClose }: {
  options: SubOption[]; selected: SubOption | null; onPick: (o: SubOption) => void; onOn: (on: boolean) => void
  scale: number; onScale: (n: number) => void; scaleOwn: boolean; scaleDefault: number; onResetScale: () => void; plate: boolean; onPlate: () => void; plateOp: number; onPlateOp: (n: number) => void
  moved: boolean; onResetPos: () => void; canGenerate: boolean; onGenerate: () => void; onClose: () => void
}) {
  const ref = useDismiss(onClose)
  const on = !!selected
  const step = (d: number) => onScale(Math.min(200, Math.max(20, scale + d)))
  return (
    <div className="a3-pop a3-subs" ref={ref} role="dialog" aria-label="Субтитры">
      <div className="a3-head">
        <b>Субтитры</b>
        {options.length > 0 && <div className="a3-seg" role="group" aria-label="Показ субтитров">
          <button className={on ? 'on' : ''} onClick={() => onOn(true)}>Вкл</button>
          <button className={on ? '' : 'on'} onClick={() => onOn(false)}>Выкл</button>
        </div>}
      </div>
      {options.length > 0 && <div className="a3-now">Сейчас: {describe(selected)}</div>}

      {options.length > 0 && <>
        <div className="a3-h">Выбрать из доступных</div>
        {options.map((o) => (
          <button key={o.key} className={`a3-row ${selected?.key === o.key ? 'on' : ''}`} onClick={() => onPick(o)}>
            <span className="ell">{o.name}</span><span className="a3-tag">{o.tag}</span>{selected?.key === o.key && <i className="a3-dot" />}</button>))}
        <div className="a3-h">Настройка</div>
        <div className="a3-fl"><span className="a3-lbl">Размер</span>
          <div className="a3-seg step">
            <button aria-label="Мельче" onClick={() => step(-10)}><Minus size={14} /></button>
            <span>{scale}%</span>
            <button aria-label="Крупнее" onClick={() => step(10)}><Plus size={14} /></button>
          </div></div>
        <p className="a3-hint">{scaleOwn
          ? <>Размер задан для этого сериала и перевода. По умолчанию {scaleDefault}% (Настройки → Воспроизведение). <button className="a3-mini" onClick={onResetScale}>Сбросить</button></>
          : <>Сейчас размер по умолчанию. Если изменить его здесь, он запомнится только для этого сериала и перевода.</>}</p>
        <div className="a3-fl"><span className="a3-lbl">Подложка (B)</span>
          <button className={`a3-tgl ${plate ? 'on' : ''}`} role="switch" aria-checked={plate} aria-label="Подложка под субтитрами" onClick={onPlate}><i /></button></div>
        {plate && <PlateOpacity value={plateOp} onChange={onPlateOp} />}
        {moved && <div className="a3-fl"><span className="a3-lbl">Положение</span><button className="a3-mini" onClick={onResetPos}>Сбросить</button></div>}
        <p className="a3-hint">Реплику можно перетащить вверх или вниз прямо на видео.</p>
      </>}
      {!options.length && canGenerate && <div className="a3-note">Субтитров к этой серии пока нет. Их можно распознать и перевести в редакторе.</div>}
      {canGenerate && <button className="a3-row link" onClick={onGenerate}><Wand2 size={15} />Перейти к генерации и редактору</button>}
    </div>)
}
