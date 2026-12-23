import { useState } from 'react'
import { Loader2, Sparkles, Undo2, RotateCw } from 'lucide-react'
import { useQueryClient } from '@tanstack/react-query'
import { api, type RefineInfo } from '@/api'
import { toast } from '@/lib/toast'

/** Строка под дорожкой перевода: что сделало фоновое ИИ-улучшение. Субтитры работают и без него — это только статус и откат. */
export function RefineBadge({ videoId, lang, info }: { videoId: string; lang: string; info: RefineInfo }) {
  const qc = useQueryClient()
  const [busy, setBusy] = useState(false)
  const reload = () => { void qc.invalidateQueries({ queryKey: ['subs', videoId] }) }
  const run = async (fn: () => Promise<unknown>, fail: string) => {
    setBusy(true)
    try { await fn(); reload() } catch (e) { toast(e instanceof Error ? e.message : fail, 'error') }
    setBusy(false)
  }
  const rollback = () => run(async () => {
    try { await api.refineRollback(videoId, lang) }
    catch (e) {
      // 409: файл правили руками после улучшения. Спрашиваем, а не стираем молча.
      if (e instanceof Error && /изменён/.test(e.message) && window.confirm(`${e.message}\n\nВсё равно откатить?`)) await api.refineRollback(videoId, lang, true)
      else throw e
    }
  }, 'Не удалось откатить')
  const retry = () => run(() => api.refineRetry(videoId, lang), 'Не удалось повторить')

  const { state } = info
  if (state === 'pending' || state === 'running') {
    const n = state === 'running' ? (info.batch ?? 0) : 0
    return <div className="p-refine wrap" title={info.lastError ?? ''}><Loader2 size={12} className="spin" />
      <span>Улучшение ИИ{info.total ? ` · ${n}/${info.total}` : ''}</span>
      {info.step && <span className="step">{info.step}</span>}
      {info.lastError && <span className="err">{info.lastError}</span>}
      {state === 'pending' && !info.step && <span className="step">В очереди</span>}</div>
  }
  if (state === 'done') {
    return <div className="p-refine ok"><Sparkles size={12} />
      <span>{info.changed ? `ИИ · исправлено ${info.changed}` : 'ИИ · правок не потребовалось'}{info.error ? ` (${info.error})` : ''}</span>
      {info.canRollback && <button className="link" disabled={busy} onClick={() => void rollback()}><Undo2 size={12} />откатить</button>}</div>
  }
  if (state === 'failed') {
    return <div className="p-refine bad" title={info.error ?? ''}><Sparkles size={12} /><span>ИИ: не удалось{info.error ? ` (${info.error})` : ''}</span>
      <button className="link" disabled={busy} onClick={() => void retry()}><RotateCw size={12} />повторить</button></div>
  }
  if (state === 'rolled_back') {
    return <div className="p-refine"><Undo2 size={12} /><span>Возвращён машинный перевод</span>
      <button className="link" disabled={busy} onClick={() => void retry()}><RotateCw size={12} />улучшить снова</button></div>
  }
  return <div className="p-refine muted" title={info.error ?? ''}><Sparkles size={12} /><span>ИИ не применялся{info.error ? ` · ${info.error}` : ''}</span></div>
}
