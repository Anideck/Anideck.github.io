import { useEffect, useState } from 'react'
import { AlertTriangle, Loader2, X } from 'lucide-react'
import { useDesk } from './store'
import { SHOW_AFTER_MS } from './prefetch'
import { PosterArt } from './Poster'
import { Button } from './ui/button'

/**
 * Экран загрузки перед открытием карточки/«Деталей»: занимает область страницы (вкладки и боковое меню остаются на месте), фон как у страницы,
 * по центру постер, название и спиннер. Без размытого фона и полупрозрачных плашек, поэтому не мелькает серым.
 * Появляется, только если ждать дольше SHOW_AFTER_MS, ошибку показывает сразу. Виден только во вкладке, где откроется страница.
 * Esc, клик по пустому месту или крестик отменяют открытие.
 */
export function OpenGate() {
  const { opening, cancelOpen, retryOpen, active, gates, cancelGate, retryGate } = useDesk()
  const [shownFor, setShownFor] = useState(0)
  // Либо открытие в этой вкладке (клик в ней), либо загрузка фоновой вкладки, которую открыли раньше, чем она догрузилась.
  const fg = opening && opening.target === active ? opening : null
  const gate = fg ?? gates[active] ?? null
  const bg = !fg && !!gate
  const n = gate?.n ?? 0
  const cancel = () => (bg ? cancelGate(active) : cancelOpen())
  const retry = () => (bg ? retryGate(active) : retryOpen())
  useEffect(() => {
    if (!n) return
    const t = setTimeout(() => setShownFor(n), SHOW_AFTER_MS)
    return () => clearTimeout(t)
  }, [n])
  useEffect(() => {
    if (!n) return
    const k = (e: KeyboardEvent) => { if (e.key === 'Escape') { e.preventDefault(); if (bg) cancelGate(active); else cancelOpen() } }
    addEventListener('keydown', k)
    return () => removeEventListener('keydown', k)
  }, [n, bg, active, cancelOpen, cancelGate])
  if (!gate) return null
  const failed = gate.status === 'error'
  if (!failed && !bg && shownFor !== n) return null   // фоновую вкладку открыли сами: экран загрузки сразу, без паузы
  const p = gate.page
  const title = ('title' in p && p.title) || (p.kind === 'title' || p.kind === 'details' ? `Тайтл ${p.id}` : '')
  const poster = 'poster' in p ? p.poster ?? '' : ''
  return (
    <div role="dialog" aria-label={title} aria-busy={!failed}
      className="animate-in fade-in-0 absolute inset-0 z-30 flex items-center justify-center bg-background duration-150"
      onClick={(e) => { if (e.target === e.currentTarget) cancel() }}>
      <Button variant="ghost" size="icon" aria-label="Отменить" title="Отменить (Esc)" onClick={cancel} className="absolute right-4 top-4 size-9 rounded-full"><X /></Button>
      <div className="flex w-[min(320px,86%)] flex-col items-center gap-4 text-center">
        <div className="poster-shadow aspect-[2/3] w-40 overflow-hidden rounded-md ring-1 ring-border"><PosterArt src={poster} alt={title} className="h-full w-full" /></div>
        <h2 className="line-clamp-3 text-xl font-semibold leading-snug">{title}</h2>
        {failed ? (
          <>
            <p className="flex items-start gap-2 text-left text-sm text-destructive"><AlertTriangle className="mt-0.5 size-4 shrink-0" />{gate.message || 'Не удалось загрузить'}</p>
            <div className="flex gap-2"><Button onClick={retry}>Повторить</Button><Button variant="outline" onClick={cancel}>Закрыть</Button></div>
          </>
        ) : (
          <p className="flex items-center gap-2 text-sm text-muted-foreground"><Loader2 className="size-4 animate-spin" />Загружаем…</p>
        )}
      </div>
    </div>
  )
}
