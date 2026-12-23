import { useEffect, useRef, useState } from 'react'
import { createPortal } from 'react-dom'

/** Куда рисовать окна: в полноэкранном плеере body не виден, поэтому внутрь полноэкранного элемента. */
const host = () => document.fullscreenElement ?? document.body

/**
 * Окно с одной строкой ввода (название плейлиста, ссылка). В Electron нет window.prompt, поэтому свой диалог.
 * Esc и Enter дальше не уходят: плеер под диалогом на Esc закрывается.
 * secondary: вторая кнопка действия над тем же текстом (например, «Сохранить как плейлист»).
 */
export function PromptDialog({ title, hint, initial = '', placeholder, okLabel = 'Готово', validate, onSubmit, secondary, onCancel }: {
  title: string; hint?: string; initial?: string; placeholder?: string; okLabel?: string
  validate?: (v: string) => string | null            // текст ошибки или null
  onSubmit: (v: string) => void | Promise<void>
  secondary?: { label: string; run: (v: string) => void | Promise<void> }
  onCancel: () => void
}) {
  const [v, setV] = useState(initial)
  const [busy, setBusy] = useState(false)
  const [err, setErr] = useState<string | null>(null)
  const ref = useRef<HTMLInputElement>(null)
  useEffect(() => { ref.current?.focus(); ref.current?.select() }, [])
  const go = async (fn: (v: string) => void | Promise<void>) => {
    const t = v.trim()
    if (!t || busy) return
    const bad = validate?.(t) ?? null
    if (bad) { setErr(bad); return }
    setBusy(true); setErr(null)
    try { await fn(t) } catch (e) { setErr(e instanceof Error ? e.message : String(e)) } finally { setBusy(false) }
  }
  return createPortal(
    <div className="modal dlg-modal" onMouseDown={(e) => { if (e.target === e.currentTarget && !busy) onCancel() }}>
      <div className="dlg" role="dialog" aria-label={title} onKeyDown={(e) => { if (e.key === 'Escape') { e.stopPropagation(); if (!busy) onCancel() } }}>
        <h3 className="dlg-title">{title}</h3>
        {hint && <p className="sub dlg-hint">{hint}</p>}
        <input ref={ref} className="input" type="text" value={v} placeholder={placeholder} spellCheck={false} disabled={busy}
          onChange={(e) => { setV(e.target.value); setErr(null) }} onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); void go(onSubmit) } }} />
        {err && <div className="badge err dlg-err">{err}</div>}
        <div className="row dlg-actions"><span className="sp" />
          <button className="btn" disabled={busy} onClick={onCancel}>Отмена</button>
          {secondary && <button className="btn" disabled={busy || !v.trim()} onClick={() => void go(secondary.run)}>{secondary.label}</button>}
          <button className="btn primary" disabled={busy || !v.trim()} onClick={() => void go(onSubmit)}>{busy ? 'Подождите…' : okLabel}</button>
        </div>
      </div>
    </div>, host())
}

/** Подтверждение необратимого действия. */
export function ConfirmDialog({ title, text, okLabel = 'Удалить', onOk, onCancel }: { title: string; text?: string; okLabel?: string; onOk: () => void | Promise<void>; onCancel: () => void }) {
  const [busy, setBusy] = useState(false)
  return createPortal(
    <div className="modal dlg-modal" onMouseDown={(e) => { if (e.target === e.currentTarget && !busy) onCancel() }}>
      <div className="dlg" role="alertdialog" aria-label={title} onKeyDown={(e) => { if (e.key === 'Escape') { e.stopPropagation(); if (!busy) onCancel() } }}>
        <h3 className="dlg-title">{title}</h3>
        {text && <p className="sub dlg-hint">{text}</p>}
        <div className="row dlg-actions"><span className="sp" />
          <button className="btn" autoFocus disabled={busy} onClick={onCancel}>Отмена</button>
          <button className="btn danger-solid" disabled={busy} onClick={async () => { setBusy(true); try { await onOk() } finally { setBusy(false) } }}>{okLabel}</button>
        </div>
      </div>
    </div>, host())
}
