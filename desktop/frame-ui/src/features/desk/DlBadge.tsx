import { AlertCircle, Clock, Download, HardDriveDownload, Trash2 } from 'lucide-react'
import { Button } from './ui/button'
import { cn } from './cn'
import type { DlState } from './downloads'

const POS = 'absolute right-11 top-2 size-7 rounded-full bg-glass text-on-video'
const HOVER = 'opacity-0 transition-opacity focus-visible:opacity-100 group-hover:opacity-100'

/** Кольцо прогресса; без известного размера (HLS) — вращающаяся дуга. */
function Ring({ progress }: { progress: number | null }) {
  const r = 7, c = 2 * Math.PI * r
  return (
    <svg viewBox="0 0 20 20" className={cn('size-4 -rotate-90', progress == null && 'animate-spin')} aria-hidden>
      <circle cx="10" cy="10" r={r} fill="none" stroke="currentColor" strokeOpacity="0.25" strokeWidth="2" />
      <circle cx="10" cy="10" r={r} fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeDasharray={c} strokeDashoffset={c * (1 - (progress ?? 0.25))} />
    </svg>
  )
}

/**
 * Маленькая эмблема загрузки в углу плитки серии, левее отметки «просмотрено».
 * «Скачать» и «в очереди» видны только при наведении; идущая загрузка (кольцо), «скачано» и «ошибка» видны всегда; «скачано» при наведении становится корзиной (быстрое удаление).
 * `can` — есть ли перевод выбранного типа; `ready` — известны ли уже переводы (пока нет, кнопка неактивна).
 */
export function DlBadge({ state, number, can, ready, onStart, onCancel, onDelete }: {
  state: DlState; number: string; can: boolean; ready: boolean; onStart: () => void; onCancel: (jobId: string) => void; onDelete?: () => void
}) {
  switch (state.kind) {
    case 'done':
      if (onDelete) return (   // при наведении «скачано» превращается в корзину: один клик, файл уходит в корзину системы
        <Button variant="ghost" size="icon" title="Скачано. Нажмите, чтобы удалить файл с диска (в корзину)" aria-label={`Серия ${number}: удалить скачанный файл`} onClick={onDelete} className={cn(POS, 'group/dl hover:text-destructive focus-visible:text-destructive')}>
          <HardDriveDownload className="size-3.5 group-hover/dl:hidden group-focus-visible/dl:hidden" />
          <Trash2 className="hidden size-3.5 group-hover/dl:block group-focus-visible/dl:block" />
        </Button>
      )
      return <span role="img" title="Скачано: файл на диске" aria-label={`Серия ${number} скачана`} className={cn(POS, 'flex items-center justify-center')}><HardDriveDownload className="size-3.5" /></span>
    case 'error':
      return <Button variant="ghost" size="icon" disabled={!ready} title={`${state.message}. ${ready ? 'Нажмите, чтобы повторить' : 'Переводы ещё загружаются'}`} aria-label={`Серия ${number}: ошибка загрузки, повторить`} onClick={onStart} className={cn(POS, 'text-destructive')}><AlertCircle className="size-3.5" /></Button>
    case 'running': {
      const pct = state.progress == null ? '' : ` ${Math.round(state.progress * 100)}%`
      return <Button variant="ghost" size="icon" title={`Скачивается${pct}. Нажмите, чтобы отменить`} aria-label={`Серия ${number}: скачивается${pct}, отменить`} onClick={() => onCancel(state.jobId)} className={POS}><Ring progress={state.progress} /></Button>
    }
    case 'queued':
      return <Button variant="ghost" size="icon" title="В очереди. Нажмите, чтобы отменить" aria-label={`Серия ${number}: в очереди, отменить`} onClick={() => onCancel(state.jobId)} className={cn(POS, HOVER)}><Clock className="size-3.5" /></Button>
    default:
      if (!can && ready) return null     // нет перевода выбранного типа: качать нечего
      return <Button variant="ghost" size="icon" disabled={!ready} title={ready ? 'Скачать серию' : 'Переводы ещё загружаются'} aria-label={`Серия ${number}: загрузить`} onClick={onStart} className={cn(POS, HOVER)}><Download className="size-3.5" /></Button>
  }
}
