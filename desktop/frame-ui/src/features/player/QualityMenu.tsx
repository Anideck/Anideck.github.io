import { useEffect, useRef } from 'react'
import { Check, Loader2 } from 'lucide-react'

/**
 * Меню качества YouTube. choice: 0 — «Авто» (потолок из настроек), иначе выбранная высота. actual — высота, которая играет сейчас.
 * heights приходит от бэкенда (какие форматы есть у ролика); пока грузится или не пришло, доступен только «Авто».
 */
export function QualityMenu({ heights, loading, failed, choice, actual, autoHeight, onPick, onClose }: {
  heights: number[] | undefined; loading: boolean; failed: boolean; choice: number; actual: number; autoHeight: number
  onPick: (h: number) => void; onClose: () => void
}) {
  const ref = useRef<HTMLDivElement>(null)
  useEffect(() => {
    const down = (e: PointerEvent) => { if (!ref.current?.contains(e.target as Node) && !(e.target as HTMLElement).closest('.p-qbtn')) onClose() }
    const key = (e: KeyboardEvent) => { if (e.key === 'Escape') { e.stopPropagation(); onClose() } }
    addEventListener('pointerdown', down, true); addEventListener('keydown', key, true)
    return () => { removeEventListener('pointerdown', down, true); removeEventListener('keydown', key, true) }
  }, [onClose])
  // Выбранной высоты у этого ролика может не быть (в плеере выбрали 1080p, а у ролика максимум 720p): тогда играет ближайшая ниже.
  const shown = choice > 0 && heights && !heights.includes(choice) ? actual : choice
  return (
    <div className="p-qm" ref={ref} role="menu" aria-label="Качество">
      <div className="h">Качество</div>
      <button className={`p-qi ${choice === 0 ? 'on' : ''}`} role="menuitem" onClick={() => onPick(0)}>
        <span>Авто<small>{actual ? ` · ${actual}p` : ''}</small></span>{choice === 0 && <Check size={16} />}</button>
      {loading && <div className="p-qnote"><Loader2 size={14} className="spin" />Загружаю список качеств…</div>}
      {failed && <div className="p-qnote">Не удалось получить список качеств</div>}
      {heights?.map((h) => (
        <button key={h} className={`p-qi ${h === shown ? 'on' : ''}`} role="menuitem" onClick={() => onPick(h)}>{h}p{h === shown && <Check size={16} />}</button>))}
      <p>{choice === 0 ? `«Авто»: не выше ${autoHeight}p (Настройки → YouTube).` : 'Поток перезапустится с текущего места.'}</p>
    </div>)
}
