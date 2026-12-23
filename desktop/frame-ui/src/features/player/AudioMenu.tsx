import { useEffect, useRef } from 'react'
import { Check, Languages, Loader2 } from 'lucide-react'

/** vot: пункт закадрового перевода (VOT). Он стоит отдельно от дорожек видео: включает озвучку Яндекса вместо нативного дубляжа. */
export interface AudioOption { id: string; label: string; hint?: string; vot?: boolean }

/** Голос закадрового перевода: живой (нейросеть Яндекса) или обычный. voice — чем озвучен готовый перевод, note — пояснение бэкенда (например, живого нет). */
export interface VotVoice { live: boolean; voice: 'live' | 'standard' | null; note: string | null; onLive: (live: boolean) => void }

/**
 * Меню звуковых дорожек (локальные файлы и YouTube). selected — id выбранной дорожки.
 * busy — id дорожки, которая сейчас готовится (локальный файл): у неё показан прогресс; error — почему не получилось.
 */
export function AudioMenu({ options, selected, busy, progress, error, note, vot, onPick, onClose }: {
  options: AudioOption[]; selected: string; busy?: string | null; progress?: number; error?: string | null; note?: string | null   // note — пояснение, пока busy готовится (иначе стандартное про дорожку)
  vot?: VotVoice   // YouTube: переключатель голоса VOT и состояние последнего перевода
  onPick: (id: string) => void; onClose: () => void
}) {
  const ref = useRef<HTMLDivElement>(null)
  useEffect(() => {
    const down = (e: PointerEvent) => { if (!ref.current?.contains(e.target as Node) && !(e.target as HTMLElement).closest('.p-abtn')) onClose() }
    const key = (e: KeyboardEvent) => { if (e.key === 'Escape') { e.stopPropagation(); onClose() } }
    addEventListener('pointerdown', down, true); addEventListener('keydown', key, true)
    return () => { removeEventListener('pointerdown', down, true); removeEventListener('keydown', key, true) }
  }, [onClose])
  return (
    <div className="p-qm" ref={ref} role="menu" aria-label="Звуковая дорожка">
      <div className="h">Звук</div>
      {[...options.filter((o) => o.vot), ...options.filter((o) => !o.vot)].map((o, i, all) => (   // закадровый перевод всегда первым
        <div key={o.id} style={{ display: 'contents' }}>
          <button className={`p-qi ${o.id === selected ? 'on' : ''}`} role="menuitemradio" aria-checked={o.id === selected} onClick={() => onPick(o.id)}>
            <span>{o.vot && <Languages size={14} style={{ verticalAlign: '-2px', marginRight: 6 }} />}{o.label}{o.hint && <small> · {o.hint}</small>}</span>
            {o.id === busy ? <Loader2 size={14} className="spin" /> : o.id === selected && <Check size={16} />}
          </button>
          {o.vot && vot && <div className="p-qvoice" role="radiogroup" aria-label="Голос перевода">
            <button role="radio" aria-checked={vot.live} className={vot.live ? 'on' : ''} onClick={() => vot.onLive(true)}>Живой голос</button>
            <button role="radio" aria-checked={!vot.live} className={!vot.live ? 'on' : ''} onClick={() => vot.onLive(false)}>Обычный</button>
          </div>}
          {o.vot && vot?.note && !busy && <div className="p-qnote">{vot.note}</div>}
          {o.vot && all[i + 1] && !all[i + 1].vot && <div className="p-qsep" role="separator" />}
        </div>))}
      {busy && <div className="p-qnote"><Loader2 size={14} className="spin" />{note ?? <>Готовлю дорожку{progress ? `: ${Math.round(progress * 100)}%` : '…'} Пока играет прежняя.</>}</div>}
      {error && <div className="p-qnote">{error}</div>}
    </div>)
}
