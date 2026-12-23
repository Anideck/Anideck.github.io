import { useState } from 'react'
import { ChevronRight } from 'lucide-react'
import { cn } from './cn'
import type { DescPart } from './types'

/** Описание со спойлерами Shikimori: блочный спойлер плашкой с подписью (по клику раскрывается), строчный ||…|| закрашен до клика. */
export function SpoilerDescription({ text, parts }: { text: string; parts?: DescPart[] }) {
  if (!parts?.some((p) => p.type === 'spoiler')) return <p className="max-w-3xl whitespace-pre-line text-sm leading-7 text-muted-foreground">{text}</p>
  return (
    <div className="max-w-3xl whitespace-pre-line text-sm leading-7 text-muted-foreground">
      {parts.map((p, i) => p.type === 'text' ? <span key={i}>{p.text}</span> : p.kind === 'inline' ? <InlineSpoiler key={i} text={p.text} /> : <BlockSpoiler key={i} label={p.label} text={p.text} />)}
    </div>
  )
}

function BlockSpoiler({ label, text }: { label: string; text: string }) {
  const [open, setOpen] = useState(false)
  return (
    <div className="my-2 whitespace-normal rounded-md border border-border bg-muted/30">
      <button type="button" aria-expanded={open} onClick={() => setOpen(!open)} className="flex w-full cursor-pointer items-center gap-1.5 px-3 py-1.5 text-left text-xs font-medium text-primary hover:underline">
        <ChevronRight className={cn('size-3.5 shrink-0 transition-transform', open && 'rotate-90')} />{label}
      </button>
      {open && <p className="whitespace-pre-line px-3 pb-2.5 pt-0.5 text-sm leading-7 text-muted-foreground">{text}</p>}
    </div>
  )
}

function InlineSpoiler({ text }: { text: string }) {
  const [open, setOpen] = useState(false)
  return (
    <span role="button" tabIndex={0} aria-label={open ? undefined : 'Спойлер, нажмите чтобы показать'} title={open ? undefined : 'Спойлер'}
      onClick={() => setOpen(!open)} onKeyDown={(e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); setOpen(!open) } }}
      className={cn('cursor-pointer rounded px-1', open ? 'bg-muted text-foreground' : 'select-none bg-muted-foreground/40 text-transparent')}>{text}</span>
  )
}
