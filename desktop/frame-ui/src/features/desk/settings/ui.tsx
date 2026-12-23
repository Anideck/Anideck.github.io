import { useEffect, useRef, useState, type ReactNode } from 'react'
import { ChevronDown, ChevronUp } from 'lucide-react'
import { cn } from '../cn'
import { Switch as DeskSwitch } from '../ui/switch'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '../ui/select'
import type { Item } from './schema'

// Примитивы страницы настроек десктопа: внешний вид строки, переключателя и сегментов взят из прототипа (Settings.tsx).
// Сигнатуры те же, что были у старых примитивов Anideck, поэтому разделы (sections/*) менялись минимально.

export interface Option<T extends string> { value: T; label: string }

export function Switch({ checked, onChange, label }: { checked: boolean; onChange: (v: boolean) => void; label: string }) {
  return <DeskSwitch checked={checked} onCheckedChange={onChange} aria-label={label} />
}

/** Переключатель из текстовых сегментов (тема и т.п.): выбранный сегмент залит акцентом, как Choice в прототипе. */
export function SegText<T extends string>({ value, options, onChange }: { value: T; options: Option<T>[]; onChange: (v: T) => void }) {
  return (
    <div className="flex rounded-md bg-secondary p-0.5" role="radiogroup">
      {options.map((o) => (
        <button key={o.value} type="button" role="radio" aria-checked={o.value === value} onClick={() => onChange(o.value)}
          className={cn('h-7 rounded px-2.5 text-xs transition', o.value === value ? 'bg-primary text-primary-foreground' : 'text-muted-foreground hover:text-foreground')}>{o.label}</button>))}
    </div>)
}

// Radix не принимает пустую строку как значение пункта, а в настройках она встречается («без профиля»).
const EMPTY = '\u0000empty'

/** Выпадающий список на Radix Select: открывается внутри десктопа (PortalRoot), поэтому берёт его тему. */
export function Dropdown<T extends string>({ value, options, onChange, title }: { value: T; options: Option<T>[]; onChange: (v: T) => void; title?: string }) {
  const enc = (v: string) => (v === '' ? EMPTY : v)
  return (
    <Select value={enc(value)} onValueChange={(v) => onChange((v === EMPTY ? '' : v) as T)}>
      <SelectTrigger aria-label={title} title={title} className="h-8 min-w-36 gap-2 bg-input px-3 text-xs"><SelectValue /></SelectTrigger>
      <SelectContent>
        {options.map((o) => <SelectItem key={o.value} value={enc(o.value)} className="text-xs">{o.label}</SelectItem>)}
      </SelectContent>
    </Select>)
}

/** Число со стрелками. Значение уходит наружу один раз: по Enter, уходу фокуса или клику по стрелке. */
export function NumberField({ value, min = 0, max, step = 1, onCommit }: { value: number; min?: number; max?: number; step?: number; onCommit: (v: number) => void }) {
  const [text, setText] = useState(String(value))
  const last = useRef(value)
  useEffect(() => { last.current = value; setText(String(value)) }, [value])
  const dec = (String(step).split('.')[1] ?? '').length
  const norm = (v: number) => { let n = Number.isFinite(v) ? v : min; n = Math.max(min, max === undefined ? n : Math.min(max, n)); return +n.toFixed(dec) }
  const commit = (raw: number) => { const n = norm(raw); setText(String(n)); if (n !== last.current) { last.current = n; onCommit(n) } }
  const bump = (sign: 1 | -1) => commit((parseFloat(text) || 0) + sign * step)
  return (
    <span className="flex items-center overflow-hidden rounded-md border border-border bg-input">
      <input type="number" value={text} min={min} max={max} step={step}
        className="h-8 w-16 bg-transparent px-2 text-right text-sm tabular-nums outline-none [appearance:textfield] [&::-webkit-inner-spin-button]:appearance-none"
        onChange={(e) => setText(e.target.value)} onBlur={() => commit(parseFloat(text))} onKeyDown={(e) => { if (e.key === 'Enter') commit(parseFloat(text)) }} />
      <span className="flex h-8 flex-col border-l border-border">
        <button type="button" tabIndex={-1} aria-label="Больше" onClick={() => bump(1)} className="flex flex-1 items-center px-1 text-muted-foreground hover:bg-secondary hover:text-foreground"><ChevronUp size={10} /></button>
        <button type="button" tabIndex={-1} aria-label="Меньше" onClick={() => bump(-1)} className="flex flex-1 items-center px-1 text-muted-foreground hover:bg-secondary hover:text-foreground"><ChevronDown size={10} /></button>
      </span>
    </span>)
}

/** Строка настройки: текст слева, контрол справа. off — серая и некликабельная (зависит от другого тумблера). */
export function Row({ title, desc, off, children }: { title: string; desc?: string; off?: boolean; children: ReactNode }) {
  return (
    <div className={cn('mb-1 flex items-center justify-between gap-6 rounded-md bg-card px-4 py-3', off && 'opacity-50')}>
      <div className="min-w-0"><div className="text-sm">{title}</div>{desc && <div className="mt-0.5 text-[11px] leading-snug text-muted-foreground">{desc}</div>}</div>
      <fieldset disabled={off} className="m-0 flex min-w-0 shrink-0 items-center gap-2 border-0 p-0">{children}</fieldset>
    </div>)
}

/** Карточка настроек: заголовок капсом (как H в прототипе) и строки под ним. */
export function Card({ title, aside, items }: { title: string; aside?: ReactNode; items: Item[] }) {
  return (
    <section className="mb-2">
      <h3 className="mb-2 mt-6 flex items-center gap-3 text-xs font-semibold uppercase tracking-wider text-muted-foreground first:mt-0">{title}{aside}</h3>
      {items.map((i) => i.kind === 'row' ? <Row key={i.key} title={i.title} desc={i.desc} off={i.off}>{i.control}</Row>
        : i.kind === 'note' ? <p key={i.key} className="mb-1 px-4 py-1.5 text-[11px] leading-snug text-muted-foreground">{i.text}</p>
        : <div key={i.key} className="ds mb-1 rounded-md bg-card px-4 py-3">{i.node}</div>)}
    </section>)
}

/** Выбор одного из нескольких значений «таблетками» в несколько строк: когда вариантов много (8 типов перевода) и места хватает. */
export function Chips<T extends string>({ value, options, onChange, label }: { value: T; options: Option<T>[]; onChange: (v: T) => void; label: string }) {
  return (
    <div className="flex flex-wrap gap-1.5" role="radiogroup" aria-label={label}>
      {options.map((o) => (
        <button key={o.value} type="button" role="radio" aria-checked={o.value === value} onClick={() => onChange(o.value)}
          className={cn('h-8 rounded-full border px-3.5 text-xs transition', o.value === value ? 'border-primary bg-primary text-primary-foreground' : 'border-border bg-input text-muted-foreground hover:text-foreground')}>{o.label}</button>))}
    </div>)
}

/** Ползунок с подписью значения справа. */
export function Slider({ value, min, max, step, onChange, format, label }: { value: number; min: number; max: number; step: number; onChange: (v: number) => void; format: (v: number) => string; label: string }) {
  return (
    <div className="flex items-center gap-3">
      <input type="range" aria-label={label} min={min} max={max} step={step} value={Math.min(max, Math.max(min, value))} onChange={(e) => onChange(Number(e.target.value))} className="h-1.5 w-48 cursor-pointer accent-primary" />
      <span className="w-12 text-right text-sm tabular-nums">{format(value)}</span>
    </div>)
}
