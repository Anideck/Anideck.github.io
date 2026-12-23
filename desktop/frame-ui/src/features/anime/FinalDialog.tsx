import { useEffect, useRef, useState } from 'react'
import { createPortal } from 'react-dom'
import { AlertTriangle, Check, ChevronDown, Copy, Loader2, RotateCcw } from 'lucide-react'
import { api, type FinalState, type VideoItem } from '@/api'
import { toast } from '@/lib/toast'

const host = () => document.fullscreenElement ?? document.body
const errMsg = (e: unknown) => (e instanceof Error ? e.message : String(e))
const fmtK = (n: number) => (n >= 1000 ? `${(n / 1000).toFixed(1).replace('.', ',')} тыс.` : String(n))

async function copy(text: string) {
  try { await navigator.clipboard.writeText(text); return true } catch {
    const t = document.createElement('textarea'); t.value = text; document.body.appendChild(t); t.select()
    const ok = document.execCommand('copy'); t.remove(); return ok
  }
}

type PartStatus = 'idle' | 'copied' | 'busy' | 'done' | 'error'
interface PartState { status: PartStatus; applied?: number; skipped?: number; err?: string }

// Прогресс по частям переживает закрытие окна и переход между шагами; привязан к файлу и числу реплик, чтобы после перевода заново не врал
const progKey = (id: string) => `frame.final.parts.${id}`
function loadProg(id: string, sig: string): Record<number, PartState> {
  try {
    const o = JSON.parse(localStorage.getItem(progKey(id)) ?? 'null') as { sig: string; parts: Record<string, { s: 'copied' | 'done'; a?: number; k?: number }> } | null
    if (!o || o.sig !== sig) return {}
    return Object.fromEntries(Object.entries(o.parts).map(([i, v]) => [Number(i), { status: v.s, applied: v.a, skipped: v.k } as PartState]))
  } catch { return {} }
}
function saveProg(id: string, sig: string, parts: Record<number, PartState>) {
  const out: Record<string, { s: 'copied' | 'done'; a?: number; k?: number }> = {}
  for (const [i, p] of Object.entries(parts)) if (p.status === 'copied' || p.status === 'done') out[i] = { s: p.status, a: p.applied, k: p.skipped }
  try { localStorage.setItem(progKey(id), JSON.stringify({ sig, parts: out })) } catch { /* хранилище недоступно: живём без сохранения */ }
}
const dropProg = (id: string) => { try { localStorage.removeItem(progKey(id)) } catch { /* ничего */ } }
const fixesWord = (n: number) => `${n} ${n % 10 === 1 && n % 100 !== 11 ? 'правка' : n % 10 >= 2 && n % 10 <= 4 && (n % 100 < 10 || n % 100 >= 20) ? 'правки' : 'правок'}`

function PartIcon({ status, n }: { status: PartStatus; n: number }) {
  if (status === 'done') return <span className="fp-ico done"><Check size={13} strokeWidth={3} /></span>
  if (status === 'busy') return <span className="fp-ico busy"><Loader2 size={13} className="spin" /></span>
  if (status === 'error') return <span className="fp-ico err"><AlertTriangle size={12} /></span>
  return <span className={`fp-ico ${status === 'copied' ? 'wait' : ''}`}>{n}</span>
}

/** Финальная правка серии (содержимое): запрос разбит на части, у каждой своя карточка со статусом, кнопкой «Скопировать» и полем для ответа.
 *  Ответ применяется сразу, по своей части (правки ложатся в файл по номерам строк), остальные части можно делать в любом порядке.
 *  Используется шагом «Правка» окна «Субтитры серии». */
export function FinalPanel({ video, onRetranslate, onChanged }: { video: VideoItem; onRetranslate: () => void; onChanged?: () => void }) {
  const [st, setSt] = useState<FinalState | null>(null)
  const [parts, setParts] = useState<Record<number, PartState>>({})
  const [answers, setAnswers] = useState<Record<number, string>>({})
  const [open, setOpen] = useState<number | null>(null)
  const [flash, setFlash] = useState<number | null>(null)
  const [busy, setBusy] = useState(false)
  const [err, setErr] = useState<string | null>(null)
  const sigRef = useRef('')

  useEffect(() => {
    let live = true
    setSt(null); setErr(null); setAnswers({}); setParts({}); setOpen(null)
    api.getFinal(video.id).then((s) => {
      if (!live) return
      const sig = `${s.track}|${s.total}|${s.parts.length}`
      sigRef.current = sig
      const prog = loadProg(video.id, sig)
      setSt(s); setParts(prog)
      const first = s.parts.findIndex((_, i) => prog[i]?.status !== 'done')
      setOpen(first < 0 ? null : first)
    }).catch((e) => { if (live) setErr(errMsg(e)) })
    return () => { live = false }
  }, [video.id])

  const patch = (i: number, p: PartState) => setParts((cur) => {
    const next = { ...cur, [i]: p }
    if (sigRef.current) saveProg(video.id, sigRef.current, next)
    return next
  })
  const label = (i: number) => (st!.parts.length > 1 ? `Часть ${i + 1}/${st!.parts.length}` : 'Запрос')
  const range = (i: number) => `реплики ${i * st!.partLines + 1}–${Math.min(st!.total, (i + 1) * st!.partLines)}`

  const copyPart = async (i: number) => {
    if (!(await copy(st!.parts[i]!))) { toast('Не удалось скопировать', 'warn'); return }
    if (parts[i]?.status !== 'done') patch(i, { status: 'copied' })
    setFlash(i); setTimeout(() => setFlash((f) => (f === i ? null : f)), 1600)
  }
  const applyPart = async (i: number) => {
    patch(i, { status: 'busy' })
    try {
      const s = await api.applyFinalAnswer(video.id, answers[i] ?? '', i)
      setSt(s)
      patch(i, { status: 'done', applied: s.applied, skipped: s.skipped })
      setAnswers((a) => ({ ...a, [i]: '' }))
      onChanged?.()
      toast(s.summary, 'ok')
      const next = st!.parts.findIndex((_, k) => k > i && parts[k]?.status !== 'done')
      const any = next >= 0 ? next : st!.parts.findIndex((_, k) => k !== i && parts[k]?.status !== 'done')
      setOpen(any >= 0 ? any : null)
    } catch (e) { patch(i, { status: 'error', err: errMsg(e) }) }
  }
  const revert = async () => {
    setBusy(true); setErr(null)
    try { const s = await api.revertFinal(video.id); setSt(s); setParts({}); dropProg(video.id); setOpen(0); onChanged?.(); if (s.summary) toast(s.summary, 'ok') } catch (e) { setErr(errMsg(e)) } finally { setBusy(false) }
  }
  const retranslate = () => {
    if (window.confirm('Перевести серию заново через DeepL? Текущий русский файл будет заменён, правки из чата пропадут.')) { dropProg(video.id); onRetranslate() }
  }

  const total = st?.parts.length ?? 0
  const doneN = st ? st.parts.filter((_, i) => parts[i]?.status === 'done').length : 0
  const fixed = Object.values(parts).reduce((n, p) => n + (p.status === 'done' ? p.applied ?? 0 : 0), 0)
  const stateText = (p: PartState) => p.status === 'done' ? `принято · ${fixesWord(p.applied ?? 0)}` : p.status === 'copied' ? 'скопировано · жду ответ' : p.status === 'busy' ? 'применяю…' : p.status === 'error' ? 'ответ не принят' : 'не начато'

  return (<>
    <p className="sub dlg-hint">Gemini видит оригинал и перевод DeepL рядом и возвращает только исправленные строки. Тайминги и стиль он не видит и сломать не может.</p>
    {err && <div className="badge err dlg-err">{err}</div>}
    {!st && !err && <div className="sub">Загрузка…</div>}
    {st && <>
      <div className="row gl-meta"><span className="sub">{st.track} · {st.total} реплик · ≈ {fmtK(st.tokens)} токенов{total > 1 ? ` · частей: ${total}` : ''}</span></div>
      {total > 6 && <div className="fp-dots" aria-hidden>{st.parts.map((_, i) => <i key={i} className={`${parts[i]?.status ?? 'idle'} ${open === i ? 'cur' : ''}`} title={`${label(i)}: ${stateText(parts[i] ?? { status: 'idle' })}`} onClick={() => setOpen(i)} />)}</div>}
      <div className="fp-list">
        {st.parts.map((_, i) => {
          const p = parts[i] ?? { status: 'idle' as PartStatus }
          const isOpen = open === i
          const ans = answers[i] ?? ''
          return (
            <section key={i} className={`fp-card ${p.status} ${isOpen ? 'open' : ''}`}>
              <button className="fp-head" aria-expanded={isOpen} onClick={() => setOpen(isOpen ? null : i)}>
                <PartIcon status={p.status} n={i + 1} />
                <b>{label(i)}</b><span className="sub">{range(i)}</span>
                <span className="sp" /><span className="fp-state">{stateText(p)}</span><ChevronDown size={15} className="fp-chev" />
              </button>
              <div className="fp-body"><div className="fp-inner" {...(isOpen ? {} : ({ inert: '' } as object))}>
                <div className="row">
                  <button className={`btn ${p.status === 'done' ? '' : 'primary'} ${flash === i ? 'fp-flash' : ''}`} onClick={() => void copyPart(i)}>
                    {flash === i ? <><Check size={14} /> Скопировано</> : <><Copy size={14} /> Скопировать запрос</>}</button>
                  {p.status === 'copied' && <span className="sub fp-hint">Вставьте запрос в чат, ответ внесите ниже</span>}
                </div>
                <details><summary className="sub">Показать запрос</summary><textarea className="input gl-ta" readOnly rows={6} value={st.parts[i]} spellCheck={false} /></details>
                <textarea className="input gl-ta" rows={5} disabled={p.status === 'busy'} spellCheck={false}
                  placeholder={`Ответ чата на ${total > 1 ? `часть ${i + 1}` : 'запрос'}: {"fixes":{"12":"…"}}, можно в \`\`\`-блоке и с пояснениями вокруг`}
                  value={ans} onChange={(e) => { setAnswers((a) => ({ ...a, [i]: e.target.value })); if (p.status === 'error') patch(i, { status: 'idle' }) }} />
                {p.status === 'error' && p.err && <div className="badge err dlg-err">{p.err}</div>}
                <div className="row">
                  {p.status === 'done' && <span className="sub">Принято{p.skipped ? ` · пропущено: ${p.skipped}` : ''}. Можно вставить ответ ещё раз.</span>}
                  <span className="sp" />
                  <button className="btn primary" disabled={p.status === 'busy' || !ans.trim()} onClick={() => void applyPart(i)}>{p.status === 'busy' ? 'Применяю…' : `Применить ${total > 1 ? `часть ${i + 1}` : 'правки'}`}</button>
                </div>
              </div></div>
            </section>)
        })}
      </div>
      <div className="row"><span className="sub">{total > 1 ? `Принято частей: ${doneN} из ${total}${fixed ? ` · исправлено строк: ${fixed}` : ''}. ` : ''}Субтитры в плеере обновятся при следующем открытии серии.</span></div>
    </>}
    <div className="row dlg-actions">
      <button className="btn" disabled={busy} onClick={retranslate}>Перевести заново</button>
      {st?.hasBackup && <button className="btn" disabled={busy} onClick={() => void revert()}><RotateCcw size={14} /> Откатить к машинному переводу</button>}
    </div>
  </>)
}

/** Отдельное окно финальной правки (то же содержимое, что у шага мастера). */
export function FinalDialog({ video, onClose, onRetranslate }: { video: VideoItem; onClose: () => void; onRetranslate: () => void }) {
  return createPortal(
    <div className="modal dlg-modal" onMouseDown={(e) => { if (e.target === e.currentTarget) onClose() }}>
      <div className="dlg dlg-guide gl-dlg" role="dialog" aria-label="Финальная правка" onKeyDown={(e) => { if (e.key === 'Escape') { e.stopPropagation(); onClose() } }}>
        <h3 className="dlg-title">Финальная правка · {video.title}</h3>
        <FinalPanel video={video} onRetranslate={() => { onRetranslate(); onClose() }} />
        <div className="row dlg-actions"><span className="sp" /><button className="btn" onClick={onClose}>Закрыть</button></div>
      </div>
    </div>, host())
}
