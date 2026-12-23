import { useCallback, useEffect, useRef, useState } from 'react'
import QRCode from 'qrcode'
import { Check, Copy, Loader2, RefreshCw, WifiOff } from 'lucide-react'
import { getPrefs } from '@/lib/prefs'
import { Button } from '../desk/ui/button'
import { pair, type PairKind, type PairState } from './pairApi'

// Запасные шаги, пока бэкенд не прислал свои (ready.steps): у Shikimori через посредника и в режиме одной сети инструкции разные.
const STEPS: Record<PairKind, string[]> = {
  a365: ['Наведите камеру телефона на QR-код и откройте ссылку.', 'Введите email и пароль от Anime365 на телефоне.', 'Нажмите «Отправить на компьютер».'],
  shiki: ['Наведите камеру телефона на QR-код и откройте ссылку.', 'Нажмите «Открыть Shikimori», войдите и подтвердите доступ.', 'Страница сама вернётся на сайт и передаст код на компьютер.'],
}

/** Вход по QR: компьютер показывает код, данные вводятся на телефоне (пароль на компьютер по клавиатуре не набирается). Сам запускает сеанс и сам его отменяет. */
export function QrLoginPanel({ kind, onSuccess }: { kind: PairKind; onSuccess: () => void }) {
  const [st, setSt] = useState<PairState>({ state: 'starting' })
  const [img, setImg] = useState<string | null>(null)
  const [left, setLeft] = useState(0)
  const [copied, setCopied] = useState(false)
  const [err, setErr] = useState<string | null>(null)
  const gen = useRef(0)
  const done = useRef(false)

  const start = useCallback(async () => {
    const my = ++gen.current
    done.current = false
    setSt({ state: 'starting' }); setImg(null); setErr(null)
    try { const s = await pair.start(kind, getPrefs().relayUrl); if (my === gen.current) setSt(s) }
    catch (e) { if (my === gen.current) setErr(e instanceof Error ? e.message : String(e)) }
  }, [kind])

  useEffect(() => { void start(); return () => { gen.current++; void pair.cancel().catch(() => undefined) } }, [start])

  // опрос состояния, пока ждём телефон
  useEffect(() => {
    if (st.state !== 'starting' && st.state !== 'ready') return
    const my = gen.current
    const t = setInterval(() => { void pair.state().then((s) => { if (my === gen.current && s.state !== 'idle') setSt(s) }).catch(() => undefined) }, 1000)
    return () => clearInterval(t)
  }, [st.state])

  useEffect(() => {
    if (st.state === 'success' && !done.current) { done.current = true; onSuccess() }
  }, [st.state, onSuccess])

  const url = st.state === 'ready' ? st.url : null
  useEffect(() => {
    if (!url) return
    let off = false
    void QRCode.toString(url, { type: 'svg', margin: 1, errorCorrectionLevel: 'M', color: { dark: '#000000', light: '#ffffff' } }).then((svg) => { if (!off) setImg(`data:image/svg+xml;charset=utf-8,${encodeURIComponent(svg)}`) })    // SVG: чёткий на любом масштабе и без canvas
    return () => { off = true }
  }, [url])

  const ttl = st.state === 'ready' ? st.ttl : 0
  useEffect(() => {
    if (!url) return
    const end = Date.now() + ttl * 1000
    const tick = () => setLeft(Math.max(0, Math.round((end - Date.now()) / 1000)))
    tick()
    const t = setInterval(tick, 1000)
    return () => clearInterval(t)
  }, [url, ttl])

  if (err) return <div className="space-y-3 text-sm"><p className="rounded-md border border-destructive/40 bg-destructive/10 p-2 text-xs">{err}</p><Button variant="outline" onClick={() => void start()}><RefreshCw />Повторить</Button></div>
  if (st.state === 'success') return <p className="flex items-center gap-2 rounded-md bg-secondary p-3 text-sm"><Check className="size-4 text-primary" />Вход выполнен.</p>
  if (st.state === 'failed') {
    return (
      <div className="space-y-3 text-sm">
        <p className="flex items-start gap-2 rounded-md border border-destructive/40 bg-destructive/10 p-2 text-xs"><WifiOff className="mt-0.5 size-3.5 shrink-0" />{st.message}</p>
        <Button onClick={() => void start()}><RefreshCw />Новый QR-код</Button>
      </div>
    )
  }
  const mm = String(Math.floor(left / 60)), ss = String(left % 60).padStart(2, '0')
  return (
    <div className="space-y-3 text-sm">
      <div className="flex flex-col items-center gap-2 sm:flex-row sm:items-start">
        <div className="flex size-[232px] shrink-0 items-center justify-center rounded-md bg-white ring-1 ring-black/10" aria-label="QR-код для входа с телефона">
          {img ? <img src={img} alt="QR-код входа" width={232} height={232} /> : <Loader2 className="size-6 animate-spin text-neutral-500" />}
        </div>
        <ol className="list-decimal space-y-1.5 pl-5 text-muted-foreground">{(st.state === 'ready' && st.steps?.length ? st.steps : STEPS[kind]).map((s) => <li key={s}>{s}</li>)}</ol>
      </div>
      {st.state === 'ready' && (
        <>
          <p className="text-xs text-muted-foreground">{st.hint}</p>
          <div className="flex items-center justify-between gap-2 text-xs text-muted-foreground">
            <span className="truncate font-mono" title="Адрес и код сеанса">{st.label}</span>
            <span aria-live="off">{left > 0 ? `Ссылка действует ${mm}:${ss}` : 'Время истекает…'}</span>
          </div>
          <div className="flex gap-2">
            <Button variant="outline" size="sm" onClick={() => void navigator.clipboard?.writeText(st.url).then(() => { setCopied(true); setTimeout(() => setCopied(false), 1500) })}>{copied ? <Check /> : <Copy />}{copied ? 'Скопировано' : 'Скопировать ссылку'}</Button>
            <Button variant="ghost" size="sm" onClick={() => void start()}><RefreshCw />Новый QR</Button>
          </div>
        </>
      )}
    </div>
  )
}
