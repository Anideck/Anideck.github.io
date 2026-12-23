import { useEffect, useRef, useState, type ReactNode } from 'react'
import { Check, ChevronDown } from 'lucide-react'

export interface Option<T extends string> { value: T; label: string }
export function Dropdown<T extends string>({ value, options, onChange, icon, caption, title, label, up, block }: {
  value: T; options: Option<T>[]; onChange: (v: T) => void; icon?: ReactNode; caption?: string; title?: string; label?: string; up?: boolean; block?: boolean
}) {
  const [open, setOpen] = useState(false)
  const ref = useRef<HTMLDivElement>(null)
  useEffect(() => {
    if (!open) return
    const down = (e: PointerEvent) => { if (!ref.current?.contains(e.target as Node)) setOpen(false) }
    const key = (e: KeyboardEvent) => { if (e.key === 'Escape') { e.stopPropagation(); setOpen(false) } }
    addEventListener('pointerdown', down, true); addEventListener('keydown', key, true)
    return () => { removeEventListener('pointerdown', down, true); removeEventListener('keydown', key, true) }
  }, [open])
  const cur = options.find((o) => o.value === value)
  return (
    <div className={`dd${block ? ' block' : ''}`} ref={ref}>
      <button className="dd-btn" title={label && title ? `${title}: ${cur?.label ?? ''}` : title} aria-haspopup="listbox" aria-expanded={open} onClick={() => setOpen(!open)}>
        {icon}{caption && <span className="cap">{caption}</span>}<span>{label ?? cur?.label}</span><ChevronDown size={14} />
      </button>
      {open && <div className={`dd-pop${up ? ' up' : ''}`} role="listbox">{options.map((o) => (
        <button key={o.value} role="option" aria-selected={o.value === value} className={`dd-opt ${o.value === value ? 'on' : ''}`} onClick={() => { onChange(o.value); setOpen(false) }}>
          <span className="t">{o.label}</span>{o.value === value && <Check size={14} />}</button>))}</div>}
    </div>)
}
