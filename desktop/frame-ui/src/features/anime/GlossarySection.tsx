import { useCallback, useEffect, useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { BookOpen, ChevronDown, Copy } from 'lucide-react'
import { api, type AnimeStatus, type GlossaryState, type VideoItem } from '@/api'
import { toast } from '@/lib/toast'

const errMsg = (e: unknown) => (e instanceof Error ? e.message : String(e))
const fmtK = (n: number) => (n >= 1000 ? `${(n / 1000).toFixed(1).replace('.', ',')} тыс.` : String(n))

async function copy(text: string) {
  try { await navigator.clipboard.writeText(text); return true } catch {
    const t = document.createElement('textarea'); t.value = text; document.body.appendChild(t); t.select()
    const ok = document.execCommand('copy'); t.remove(); return ok
  }
}

/**
 * Глоссарий аниме (общий на папку) и разбор серий вручную через чат с подпиской: серия целиком → ответ чата → словарь.
 * Что попало в словарь, потом использует перевод через DeepL: японские написания имён идут в глоссарий DeepL, остальное в контекст.
 */
export function GlossarySection({ path, eps, status, embedded = false }: { path: string; eps: VideoItem[]; status: AnimeStatus | undefined; embedded?: boolean }) {
  const qc = useQueryClient()
  const flags = new Map(status?.episodes.map((e) => [e.id, e]) ?? [])
  const withSource = eps.filter((v) => flags.get(v.id)?.hasSource)
  const done = withSource.filter((v) => flags.get(v.id)?.analysed).length
  const nextId = (withSource.find((v) => !flags.get(v.id)?.analysed) ?? withSource[0])?.id ?? ''
  const [open, setOpen] = useState(embedded)       // embedded: внутри окна «Субтитры серии» (один шаг, без шапки и выбора серии)
  const [sel, setSel] = useState('')
  const [st, setSt] = useState<GlossaryState | null>(null)
  const [answer, setAnswer] = useState('')
  const [text, setText] = useState('')
  const [dirty, setDirty] = useState(false)
  const [busy, setBusy] = useState(false)
  const [err, setErr] = useState<string | null>(null)

  useEffect(() => { if (!sel && nextId) setSel(nextId) }, [nextId, sel])
  const take = useCallback((s: GlossaryState, keepText = false) => { setSt(s); if (!keepText) { setText(s.text); setDirty(false) } }, [])
  useEffect(() => {
    if (!open || !sel) return
    let live = true
    setErr(null)
    api.getGlossary(sel).then((s) => { if (live) take(s, dirty) }).catch((e) => { if (live) setErr(errMsg(e)) })
    return () => { live = false }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, sel, take])

  const run = async (fn: () => Promise<GlossaryState>, after?: () => void) => {
    setBusy(true); setErr(null)
    try {
      const s = await fn(); take(s); after?.(); if (s.summary) toast(s.summary, 'ok')
      void qc.invalidateQueries({ queryKey: ['animeStatus', path] })
    } catch (e) { setErr(errMsg(e)) } finally { setBusy(false) }
  }
  const copyPart = async (i: number) => { toast(await copy(st!.parts[i]!) ? `Запрос${st!.parts.length > 1 ? ` ${i + 1}/${st!.parts.length}` : ''} скопирован: вставь в чат` : 'Не удалось скопировать', 'ok') }
  const nextAfterApply = () => { setAnswer(''); const rest = withSource.filter((v) => v.id !== sel && !flags.get(v.id)?.analysed); if (rest[0]) setSel(rest[0].id) }

  return (
    <section className={embedded ? 'gl-card embedded' : 'gl-card'}>
      {!embedded && <button className="gl-head" onClick={() => setOpen((o) => !o)} aria-expanded={open}>
        <BookOpen size={16} /><b>Глоссарий</b>
        <span className="sub">{status ? `${status.characters} персонажей · ${status.terms} терминов · разобрано серий: ${done} из ${withSource.length}` : 'Загрузка…'}</span>
        <span className="sp" /><ChevronDown size={16} className={open ? 'gl-chev up' : 'gl-chev'} />
      </button>}
      {open && <div className="gl-body">
        {!withSource.length && <div className="sub">Сначала распознайте речь хотя бы у одной серии: глоссарий строится по её тексту.</div>}
        {err && <div className="badge err">{err}</div>}
        {!!withSource.length && <>
          <div className="row gl-meta">
            {!embedded && <select className="input gl-sel" value={sel} onChange={(e) => { setSel(e.target.value); setAnswer('') }} aria-label="Серия для разбора">
              {withSource.map((v) => <option key={v.id} value={v.id}>{flags.get(v.id)?.analysed ? '✓ ' : ''}{v.title}</option>)}</select>}
            {st && <span className="sub">Серия целиком: {st.linesTotal} реплик · ≈ {fmtK(st.tokens)} токенов</span>}
          </div>
          <div className="sc-label">1. Запрос для чата</div>
          <div className="row">{st?.parts.map((_, i) => <button key={i} className="btn primary" onClick={() => void copyPart(i)}><Copy size={14} /> Скопировать запрос{st.parts.length > 1 ? ` ${i + 1}/${st.parts.length}` : ''}</button>)}</div>
          <details><summary className="sub">Показать запрос</summary><textarea className="input gl-ta" readOnly rows={6} value={st?.parts.join('\n\n=====\n\n') ?? ''} spellCheck={false} /></details>
          <div className="sc-label">2. Ответ чата</div>
          <textarea className="input gl-ta" rows={5} placeholder="Вставь ответ целиком: JSON можно в ```-блоке и с пояснениями вокруг" value={answer} disabled={busy}
            onChange={(e) => { setAnswer(e.target.value); setErr(null) }} spellCheck={false} />
          <div className="row"><span className="sp" />
            <button className="btn primary" disabled={busy || !answer.trim() || !sel} onClick={() => void run(() => api.applyGlossaryAnswer(sel, answer, st?.lang), nextAfterApply)}>{busy ? 'Подождите…' : 'Применить ответ'}</button></div>
          <div className="sc-label">3. Словарь (можно править руками)</div>
          <textarea className="input gl-ta gl-mono" rows={12} value={text} disabled={busy} spellCheck={false} onChange={(e) => { setText(e.target.value); setDirty(true); setErr(null) }} />
          <div className="row"><span className="sub gl-fmt">Персонаж: <code>Имя = Перевод | m или f | написания в оригинале | неверные русские написания</code></span><span className="sp" />
            <button className="btn primary" disabled={busy || !dirty} onClick={() => void run(() => api.saveGlossaryText(sel, text, st?.lang))}>Сохранить словарь</button></div>
        </>}
      </div>}
    </section>)
}
