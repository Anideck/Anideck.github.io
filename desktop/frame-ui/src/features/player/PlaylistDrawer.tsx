import { useEffect, useRef } from 'react'
import { Check, Repeat, Shuffle, Trash2 } from 'lucide-react'
import type { VideoItem } from '@/api'
import { fmtDur } from '@/lib/format'
import { isWatched, watchPct } from './watch'
import { itemName } from './source'

/** Очередь поверх видео справа: список видео папки или плейлиста YouTube. Клик переключает видео, текущее подсвечено. */
export function PlaylistDrawer({ items, currentId, shuffle = false, repeat = false, onShuffle, onRepeat, onPick, onDelete }: {
  items: VideoItem[]; currentId: string; onPick: (v: VideoItem) => void
  shuffle?: boolean; repeat?: boolean; onShuffle?: () => void; onRepeat?: () => void   // не переданы (трейлеры): кнопок «перемешать» и «повтор» нет
  onDelete?: (v: VideoItem) => void      // только локальные видео: корзина рядом с названием при наведении
}) {
  const cur = useRef<HTMLButtonElement>(null)
  useEffect(() => { cur.current?.scrollIntoView({ block: 'nearest' }) }, [currentId])
  const idx = items.findIndex((v) => v.id === currentId)
  return (
    <aside className="p-drawer" aria-label="Очередь">
      <div className="p-dh"><b>Очередь</b><span>{idx + 1} / {items.length}</span>
        {onShuffle && <button className={`icon-btn ${shuffle ? 'on' : ''}`} title={shuffle ? 'Перемешивание включено' : 'Перемешать'} aria-pressed={shuffle} onClick={onShuffle}><Shuffle size={18} /></button>}
        {onRepeat && <button className={`icon-btn ${repeat ? 'on' : ''}`} title={repeat ? 'Повтор плейлиста включён' : 'Повторять плейлист'} aria-pressed={repeat} onClick={onRepeat}><Repeat size={18} /></button>}
      </div>
      <div className="p-dl-list">
        {items.map((v) => {
          const on = v.id === currentId, done = isWatched(v), pct = on ? 0 : watchPct(v)
          return (
            <div key={v.id} className="p-itw">
            <button ref={on ? cur : undefined} className={`p-it ${on ? 'on' : ''} ${done ? 'done' : ''}`} aria-current={on ? 'true' : undefined} onClick={() => { if (!on) onPick(v) }}>
              <span className="p-th">{v.thumbUrl && <img src={v.thumbUrl} alt="" draggable={false} loading="lazy" decoding="async" />}{v.durationSec !== null && <em>{fmtDur(v.durationSec)}</em>}{done && <span className="p-wm" title="Просмотрено"><Check size={10} strokeWidth={3} /></span>}{pct > 0 && !done && <span className="p-wb"><i style={{ width: `${pct}%` }} /></span>}</span>
              <span className="p-in"><span className="p-n">{itemName(v)}</span><span className="p-d">{on ? 'Идёт сейчас' : done ? (v.channel ? `${v.channel} · просмотрено` : 'Просмотрено') : v.channel ?? ''}</span></span>
            </button>
            {onDelete && <button className="p-del" title="Удалить видео" aria-label={`Удалить ${itemName(v)}`} onClick={() => onDelete(v)}><Trash2 size={16} /></button>}
            </div>)
        })}
      </div>
    </aside>)
}
