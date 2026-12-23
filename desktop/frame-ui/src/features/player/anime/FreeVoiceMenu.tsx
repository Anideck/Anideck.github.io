import { Check } from 'lucide-react'
import type { FreeVariant } from '@/features/free/freeApi'
import { useDismiss } from './useDismiss'

const GROUPS: { kind: FreeVariant['kind']; title: string }[] = [
  { kind: 'dub', title: 'Озвучка' },
  { kind: 'original', title: 'Оригинал' },
  { kind: 'sub', title: 'Субтитры' },
]

/** «Озвучка» серии бесплатного источника (AnimeON, Mikai): список приходит вместе с серией. Выбор меняет видео, серия продолжится с того же места. */
export function FreeVoiceMenu({ variants, current, fellBack, onPick, onClose }: {
  variants: FreeVariant[]; current: string | null; fellBack: boolean; onPick: (id: string) => void; onClose: () => void
}) {
  const ref = useDismiss(onClose)
  return (
    <div className="a3-pop a3-tracks" ref={ref} role="dialog" aria-label="Озвучка">
      {fellBack && <div className="a3-note">Выбранной озвучки нет в этой серии, включена другая. Выбор сохранён для следующих серий.</div>}
      {GROUPS.map((g, gi) => {
        const items = variants.filter((v) => v.kind === g.kind)
        if (!items.length) return null
        return (
          <div key={g.kind}>
            <div className={`a3-h ${gi === 0 || !variants.some((v) => v.kind === 'dub') ? 'first' : ''}`}>{g.title}</div>
            {items.map((v) => (
              <button key={v.id} className={`a3-row ${v.id === current ? 'on' : ''}`} onClick={() => onPick(v.id)}>
                <span className="ell">{v.label}</span>
                {v.players.length > 0 && <span className="a3-tag">{v.players.join(' · ')}</span>}
                {v.id === current && <Check size={15} className="a3-chk" />}
              </button>))}
          </div>)
      })}
    </div>)
}
