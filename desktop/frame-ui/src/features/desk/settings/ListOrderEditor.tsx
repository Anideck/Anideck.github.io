import { useState } from 'react'
import { GripVertical, RotateCcw } from 'lucide-react'
import { setPrefs, usePrefs } from '@/lib/prefs'
import { cn } from '../cn'
import { LIST_LABEL, moveItem, normalizeListOrder } from '../rules'
import { Button } from '../ui/button'
import { savedToast } from './save'

/** Порядок категорий в «Мои списки»: строки перетаскиваются мышью (или Alt + ↑/↓ с клавиатуры). Первая категория открывается сразу. */
export function ListOrderEditor() {
  const p = usePrefs()
  const order = normalizeListOrder(p.listOrder)
  const [drag, setDrag] = useState<number | null>(null)
  const [over, setOver] = useState<number | null>(null)
  const commit = (next: typeof order) => { setPrefs({ listOrder: next }); savedToast() }
  const changed = p.listOrder.length > 0 && p.listOrder.some((k, i) => k !== normalizeListOrder([])[i])
  return (
    <div>
      <div className="text-sm">Порядок категорий</div>
      <div className="mb-2 mt-0.5 text-[11px] leading-snug text-muted-foreground">Перетащите строку на новое место. Категория вверху списка открывается первой</div>
      <ul className="max-w-xs space-y-1" aria-label="Порядок категорий">
        {order.map((k, i) => (
          <li key={k} draggable tabIndex={0} aria-label={LIST_LABEL[k]}
            onDragStart={(e) => { setDrag(i); if (e.dataTransfer) { e.dataTransfer.effectAllowed = 'move'; e.dataTransfer.setData('text/plain', k) } }}
            onDragOver={(e) => { e.preventDefault(); setOver(i) }}
            onDrop={(e) => { e.preventDefault(); if (drag !== null && drag !== i) commit(moveItem(order, drag, i)); setDrag(null); setOver(null) }}
            onDragEnd={() => { setDrag(null); setOver(null) }}
            onKeyDown={(e) => { if (e.altKey && (e.key === 'ArrowUp' || e.key === 'ArrowDown')) { e.preventDefault(); commit(moveItem(order, i, i + (e.key === 'ArrowUp' ? -1 : 1))) } }}
            className={cn('flex cursor-grab items-center gap-2 rounded-md border border-border bg-input px-3 py-2 text-sm outline-none transition focus-visible:ring-2 focus-visible:ring-primary', over === i && drag !== null && drag !== i && 'border-primary', drag === i && 'opacity-50')}>
            <GripVertical className="size-4 shrink-0 text-muted-foreground" />{LIST_LABEL[k]}
          </li>))}
      </ul>
      {changed && <Button variant="ghost" size="sm" className="mt-2 h-7 px-2 text-xs" onClick={() => commit([])}><RotateCcw />Вернуть по умолчанию</Button>}
    </div>)
}
