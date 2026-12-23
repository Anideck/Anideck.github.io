import { useCallback, useEffect, useLayoutEffect, useRef, useState, type ReactNode } from 'react'
import { createPortal } from 'react-dom'

export type MenuItem =
  | 'sep'
  | { id: string; label: string; icon?: ReactNode; hint?: string; danger?: boolean; disabled?: boolean; onSelect: () => void }

function Menu({ x, y, items, onClose }: { x: number; y: number; items: MenuItem[]; onClose: () => void }) {
  const ref = useRef<HTMLDivElement>(null)
  const [pos, setPos] = useState({ left: x, top: y })
  const [focus, setFocus] = useState(-1)
  const actionable = items.map((it, i) => (it !== 'sep' && !it.disabled ? i : -1)).filter((i) => i >= 0)

  // не даём меню вылезти за край окна
  useLayoutEffect(() => {
    const r = ref.current?.getBoundingClientRect(); if (!r) return
    setPos({ left: Math.max(8, Math.min(x, innerWidth - r.width - 8)), top: Math.max(8, Math.min(y, innerHeight - r.height - 8)) })
  }, [x, y])

  useEffect(() => {
    const down = (e: PointerEvent) => { if (!ref.current?.contains(e.target as Node)) onClose() }
    const key = (e: KeyboardEvent) => {
      if (e.key === 'Escape') { e.stopPropagation(); onClose() }
      if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
        e.preventDefault()
        const cur = actionable.indexOf(focus), step = e.key === 'ArrowDown' ? 1 : -1
        setFocus(actionable[(cur + step + actionable.length) % actionable.length] ?? -1)
      }
      if (e.key === 'Enter' && focus >= 0) { const it = items[focus]; if (it && it !== 'sep') { onClose(); it.onSelect() } }
    }
    addEventListener('pointerdown', down, true); addEventListener('keydown', key, true)
    addEventListener('blur', onClose); addEventListener('resize', onClose); addEventListener('scroll', onClose, true)
    return () => { removeEventListener('pointerdown', down, true); removeEventListener('keydown', key, true); removeEventListener('blur', onClose); removeEventListener('resize', onClose); removeEventListener('scroll', onClose, true) }
  })

  return createPortal(
    <div ref={ref} className="ctx" style={pos} role="menu" onContextMenu={(e) => e.preventDefault()}>
      {items.map((it, i) => it === 'sep' ? <div key={`s${i}`} className="ctx-sep" /> : (
        <button key={it.id} role="menuitem" className={`ctx-item ${it.danger ? 'danger' : ''} ${focus === i ? 'focus' : ''}`} disabled={it.disabled}
          onClick={() => { onClose(); it.onSelect() }}>{it.icon}<span className="t">{it.label}</span>{it.hint && <span className="h">{it.hint}</span>}</button>))}
    </div>, document.fullscreenElement ?? document.body)   // в полноэкранном плеере body не виден
}

/** Контекстное меню: `const m = useMenu()` → `onContextMenu={(e) => m.open(e, items)}` и `{m.node}` в разметке. */
export function useMenu() {
  const [state, setState] = useState<{ x: number; y: number; items: MenuItem[] } | null>(null)
  const close = useCallback(() => setState(null), [])
  const open = useCallback((at: { clientX: number; clientY: number; preventDefault?: () => void }, items: MenuItem[]) => {
    at.preventDefault?.(); setState({ x: at.clientX, y: at.clientY, items })
  }, [])
  const openAtElement = useCallback((el: HTMLElement, items: MenuItem[]) => {
    const r = el.getBoundingClientRect(); setState({ x: r.left, y: r.bottom + 4, items })
  }, [])
  return { open, openAtElement, close, isOpen: state !== null, node: state ? <Menu {...state} onClose={close} /> : null }
}
