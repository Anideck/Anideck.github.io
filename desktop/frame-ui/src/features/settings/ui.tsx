import { useEffect, useRef, useState, type ReactNode } from 'react'
import { ChevronDown, ChevronUp } from 'lucide-react'
import type { Option } from '@/ui/Dropdown'
import type { Item } from './schema'

export function Switch({ checked, onChange, label }: { checked: boolean; onChange: (v: boolean) => void; label: string }) {
  return <label className="sw"><input type="checkbox" role="switch" aria-label={label} checked={checked} onChange={(e) => onChange(e.target.checked)} /><span /></label>
}

/** Переключатель из текстовых сегментов (тема, вид). */
export function SegText<T extends string>({ value, options, onChange }: { value: T; options: Option<T>[]; onChange: (v: T) => void }) {
  return (
    <div className="seg txt" role="radiogroup">
      {options.map((o) => <button key={o.value} role="radio" aria-checked={o.value === value} className={o.value === value ? 'on' : ''} onClick={() => onChange(o.value)}>{o.label}</button>)}
    </div>)
}

/** Число со стрелками (видны при наведении). Значение уходит наружу один раз — по Enter, уходу фокуса или клику по стрелке. */
export function NumberField({ value, min = 0, max, step = 1, onCommit }: { value: number; min?: number; max?: number; step?: number; onCommit: (v: number) => void }) {
  const [text, setText] = useState(String(value))
  const last = useRef(value)
  useEffect(() => { last.current = value; setText(String(value)) }, [value])
  const dec = (String(step).split('.')[1] ?? '').length
  const norm = (v: number) => { let n = Number.isFinite(v) ? v : min; n = Math.max(min, max === undefined ? n : Math.min(max, n)); return +n.toFixed(dec) }
  const commit = (raw: number) => { const n = norm(raw); setText(String(n)); if (n !== last.current) { last.current = n; onCommit(n) } }
  const bump = (sign: 1 | -1) => commit((parseFloat(text) || 0) + sign * step)
  return (
    <span className="num">
      <input className="input" type="number" value={text} min={min} max={max} step={step}
        onChange={(e) => setText(e.target.value)} onBlur={() => commit(parseFloat(text))} onKeyDown={(e) => { if (e.key === 'Enter') commit(parseFloat(text)) }} />
      <span className="num-col">
        <button tabIndex={-1} aria-label="Больше" onClick={() => bump(1)}><ChevronUp size={10} /></button>
        <button tabIndex={-1} aria-label="Меньше" onClick={() => bump(-1)}><ChevronDown size={10} /></button>
      </span>
    </span>)
}

/** Строка настройки: текст слева, контрол справа. off — серая и некликабельная (зависит от другого тумблера). */
export function Row({ title, desc, off, children }: { title: string; desc?: string; off?: boolean; children: ReactNode }) {
  return (
    <div className={`sr${off ? ' off' : ''}`}>
      <div className="sr-text"><div className="sr-title">{title}</div>{desc && <div className="sr-desc">{desc}</div>}</div>
      <fieldset className="sr-ctl" disabled={off}>{children}</fieldset>
    </div>)
}

export function Card({ title, aside, items }: { title: string; aside?: ReactNode; items: Item[] }) {
  return (
    <div className="sc">
      <div className="sc-head"><span className="sc-title">{title}</span>{aside}</div>
      {items.map((i) => i.kind === 'row' ? <Row key={i.key} title={i.title} desc={i.desc} off={i.off}>{i.control}</Row>
        : i.kind === 'note' ? <div key={i.key} className="sc-note">{i.text}</div>
        : <div key={i.key}>{i.node}</div>)}
    </div>)
}
