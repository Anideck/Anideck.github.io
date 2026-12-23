import { useSyncExternalStore } from 'react'
import { AlertTriangle, CheckCircle2, Info, XCircle } from 'lucide-react'

export type ToastKind = 'info' | 'ok' | 'warn' | 'error'
/** Кнопка в тосте (например «Открыть в браузере»): клик выполняет действие и закрывает тост. */
export interface ToastAction { label: string; onClick: () => void }
interface ToastItem { id: number; message: string; kind: ToastKind; action?: ToastAction }

let items: ToastItem[] = []
let seq = 0
const listeners = new Set<() => void>()
const emit = () => listeners.forEach((l) => l())

export function toast(message: string, kind: ToastKind = 'info', ms = 4200, action?: ToastAction) {
  const id = ++seq
  items = [...items.slice(-3), { id, message, kind, action }]
  emit()
  setTimeout(() => { items = items.filter((t) => t.id !== id); emit() }, ms)
}

/** Заглушка: функция есть в интерфейсе, но бэкенд её ещё не умеет. */
export const stub = (what: string) => toast(`${what}: пока не работает, нужен бэкенд`, 'warn', 5000)

const dismiss = (id: number) => { items = items.filter((t) => t.id !== id); emit() }

const icon = { info: Info, ok: CheckCircle2, warn: AlertTriangle, error: XCircle }
export function Toasts() {
  const list = useSyncExternalStore((cb) => { listeners.add(cb); return () => { listeners.delete(cb) } }, () => items)
  return <div className="toasts" role="status" aria-live="polite">{list.map((t) => { const I = icon[t.kind]; return <div key={t.id} className={`toast ${t.kind}`}><I size={16} />{t.message}{t.action && <button type="button" className="toast-act" onClick={() => { t.action?.onClick(); dismiss(t.id) }}>{t.action.label}</button>}</div> })}</div>
}
