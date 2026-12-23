import { useEffect, useLayoutEffect, useMemo, useRef, useState } from 'react'
import { Check, X } from 'lucide-react'
import type { VideoItem } from '@/api'
import { fmtDur } from '@/lib/format'
import { itemName } from '../source'
import { queueRanges, queueRows, rangeLabel, rangeOf, watchedFrac } from './logic'

/**
 * «Очередь» серий: диапазоны по 25, фильтр «Только непросмотренные», «Автопереход» и «Повтор» (повтор зацикливает играющую серию).
 * Как и лента серий в карточке, при открытии (и при смене серии, диапазона или фильтра) список сразу встаёт на серию, где остановились (играющую): она первая сверху.
 * Если серии в показанном списке нет, список с начала. Фокус клавиатуры не забираем: пробел и стрелки остаются управлением плеером.
 */
export function AnimeQueue({ items, currentId, autoNext, onAutoNext, repeat, onRepeat, onPick, onClose }: {
  items: VideoItem[]; currentId: string; autoNext: boolean; onAutoNext: () => void; repeat: boolean; onRepeat: () => void
  onPick: (v: VideoItem) => void; onClose: () => void
}) {
  const idx = items.findIndex((v) => v.id === currentId)
  const ranges = useMemo(() => queueRanges(items.length), [items.length])
  const [ri, setRi] = useState(rangeOf(Math.max(0, idx)))
  const [unwatched, setUnwatched] = useState(false)
  useEffect(() => { setRi(rangeOf(Math.max(0, idx))) }, [currentId])  // eslint-disable-line react-hooks/exhaustive-deps   // перешли на другую серию: показываем её диапазон
  const range = ranges.length > 1 ? ranges[Math.min(ri, ranges.length - 1)] ?? null : null
  const rows = queueRows(items, { range, unwatchedOnly: unwatched, currentId })
  const list = useRef<HTMLDivElement>(null)
  useLayoutEffect(() => {
    const l = list.current
    if (!l) return
    const now = l.querySelector<HTMLElement>('.a3-card.now')
    l.scrollTop = now ? l.scrollTop + now.getBoundingClientRect().top - l.getBoundingClientRect().top : 0
  }, [currentId, range?.from, unwatched])   // eslint-disable-line react-hooks/exhaustive-deps   // не на каждом обновлении прогресса: пользователь листает список сам
  return (
    <aside className="a3-drawer" aria-label="Очередь">
      <div className="a3-dh"><b>Очередь</b><span>{idx + 1} / {items.length}</span><button className="a3b icon" aria-label="Закрыть" onClick={onClose}><X size={16} /></button></div>
      <div className="a3-chips">
        <button className={`a3-chip ${autoNext ? 'on' : ''}`} aria-pressed={autoNext} onClick={onAutoNext}>Автопереход</button>
        <button className={`a3-chip ${repeat ? 'on' : ''}`} aria-pressed={repeat} title="Повторять эту серию" onClick={onRepeat}>Повтор</button>
      </div>
      <div className="a3-chips small">
        {ranges.length > 1 && ranges.map((r, i) => <button key={r.from} className={`a3-chip ${range === r ? 'on' : ''}`} onClick={() => setRi(i)}>{rangeLabel(items, r)}</button>)}
        <button className={`a3-chip ${unwatched ? 'on' : ''}`} aria-pressed={unwatched} onClick={() => setUnwatched(!unwatched)}>Только непросмотренные</button>
      </div>
      <div ref={list} className="a3-list">
        {rows.map((v) => {
          const now = v.id === currentId, frac = watchedFrac(v)
          return (
            <button key={v.id} className={`a3-card ${now ? 'now' : ''}`} onClick={() => onPick(v)} aria-current={now || undefined}>
              <span className="a3-th"><em>{v.a365?.number ?? v.free?.number ?? ''}</em>{frac > 0 && <i style={{ width: `${Math.round(frac * 100)}%` }} />}</span>
              <span className="a3-ci">
                <b>{v.a365?.number ? `Серия ${v.a365.number}` : v.free ? `Серия ${v.free.number}` : itemName(v)}</b>
                {v.durationSec ? <small>{fmtDur(v.durationSec)}</small> : null}
                {now ? <span className="a3-badge">Идёт сейчас</span> : v.watched ? <span className="a3-badge"><Check size={11} /> Просмотрено</span> : null}
              </span>
            </button>)
        })}
        {!rows.length && <div className="a3-note">Непросмотренных серий нет</div>}
      </div>
    </aside>)
}
