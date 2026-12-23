import { RotateCcw } from 'lucide-react'
import { setPrefs, usePrefs } from '@/lib/prefs'
import { cn } from '../cn'
import { CONTINUE_DEFAULT, CONTINUE_LABEL, CONTINUE_SELECTABLE, normalizeContinueStatuses } from '../rules'
import { Button } from '../ui/button'
import { savedToast } from './save'

/** Какие статусы Shikimori попадают в ряд «Продолжить просмотр» на главной. «Просмотрено» показано серым и не включается; последний выбранный статус снять нельзя. */
export function ContinueStatusesEditor() {
  const chosen = normalizeContinueStatuses(usePrefs().continueStatuses)
  const commit = (next: string[]) => { setPrefs({ continueStatuses: next }); savedToast() }
  const toggle = (k: string) => {
    if (chosen.includes(k as never)) { if (chosen.length > 1) commit(chosen.filter((x) => x !== k)) }
    else commit(CONTINUE_SELECTABLE.filter((x) => x === k || chosen.includes(x)))
  }
  const changed = chosen.join() !== CONTINUE_DEFAULT.join()
  return (
    <div>
      <div className="text-sm">Что показывать в «Продолжить просмотр»</div>
      <div className="mb-2 mt-0.5 text-[11px] leading-snug text-muted-foreground">Отметьте статусы из вашего списка Shikimori. Тайтлы с новыми сериями и недавно просмотренные здесь всегда выше. «Просмотрено» включить нельзя, а один статус должен остаться</div>
      <div className="flex max-w-md flex-wrap gap-x-5 gap-y-1.5" role="group" aria-label="Статусы для ряда «Продолжить просмотр»">
        {[...CONTINUE_SELECTABLE, 'completed'].map((k) => {
          const locked = k === 'completed'
          const on = chosen.includes(k as never)
          const last = on && chosen.length === 1
          return (
            <label key={k} className={cn('flex items-center gap-2 text-sm', (locked || last) && 'opacity-50', locked ? 'cursor-not-allowed' : 'cursor-pointer')} title={locked ? 'Просмотренное не показывается в «Продолжить»' : last ? 'Должен остаться хотя бы один статус' : undefined}>
              <input type="checkbox" className="size-4 accent-primary" checked={on} disabled={locked || last} onChange={() => toggle(k)} />
              {CONTINUE_LABEL[k]}
            </label>)
        })}
      </div>
      {changed && <Button variant="ghost" size="sm" className="mt-2 h-7 px-2 text-xs" onClick={() => commit([...CONTINUE_DEFAULT])}><RotateCcw />Вернуть по умолчанию</Button>}
    </div>)
}
