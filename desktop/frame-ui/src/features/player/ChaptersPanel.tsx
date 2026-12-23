import { useEffect, useRef, useState } from 'react'
import { ClipboardPaste, Loader2, RotateCcw, X } from 'lucide-react'
import type { YtChapters } from '@/api'
import { fmtDur } from '@/lib/format'
import { chapterAt } from './chapters'

interface Props {
  data: YtChapters | undefined; loading: boolean; failed: boolean; cur: number
  onSeek: (t: number) => void; onSave: (text: string) => Promise<void>; onReset: () => Promise<void>; onRetry: () => void; onClose: () => void
}

/** Таймкоды ролика. Если они пришли с видео (yt-dlp), показываем список; если нет, даём вставить текст из комментария.
 *  Свои таймкоды можно поправить или сбросить (тогда вернутся родные, если они есть). */
export function ChaptersPanel({ data, loading, failed, cur, onSeek, onSave, onReset, onRetry, onClose }: Props) {
  const has = !!data?.chapters.length
  const [editing, setEditing] = useState(false)
  const [text, setText] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const active = chapterAt(data?.chapters, cur)
  const rowRef = useRef<HTMLButtonElement>(null)
  useEffect(() => { rowRef.current?.scrollIntoView({ block: 'nearest' }) }, [active?.start])
  const showEditor = editing || (!has && !loading && !failed)

  const startEdit = () => { setText(data?.source === 'manual' ? data.text : ''); setError(''); setEditing(true) }
  const run = async (fn: () => Promise<void>) => {
    setBusy(true); setError('')
    try { await fn(); setEditing(false) } catch (e) { setError(e instanceof Error ? e.message : 'Не получилось') } finally { setBusy(false) }
  }

  return (
    <aside className="p-panel p-chapters" aria-label="Таймкоды">
      <div className="p-panel-head"><b>Таймкоды</b><button className="icon-btn" title="Закрыть" onClick={onClose}><X size={18} /></button></div>
      {loading && <div className="p-qnote"><Loader2 size={14} className="spin" />Ищу таймкоды…</div>}
      {failed && <div className="p-empty"><div><b>Не удалось получить таймкоды</b>Можно вставить их самому.</div></div>}
      {failed && <div className="p-cacts"><button className="btn" onClick={onRetry}><RotateCcw size={14} />Повторить</button></div>}

      {has && !showEditor && <>
        <div className="p-chlist" role="list">
          {data!.chapters.map((c) => {
            const on = active?.start === c.start
            return (
              <button key={c.start} ref={on ? rowRef : undefined} role="listitem" className={`p-ch ${on ? 'on' : ''}`} onClick={() => onSeek(c.start)}>
                <span className="t">{fmtDur(c.start)}</span><span className="n">{c.title}</span>
              </button>)
          })}
        </div>
        <div className="p-cfoot">
          <span>{data!.source === 'manual' ? 'Добавлены вами' : 'Из видео на YouTube'}</span>
          <span className="sp" />
          <button className="btn" onClick={startEdit}>{data!.source === 'manual' ? 'Изменить' : 'Заменить своими'}</button>
          {data!.source === 'manual' && <button className="btn" disabled={busy} onClick={() => void run(onReset)}>Сбросить</button>}
        </div>
      </>}

      {showEditor && <div className="p-cedit">
        {!has && !editing && <p className="p-chint">У этого видео нет таймкодов. Откройте видео на YouTube, скопируйте таймкоды из комментария или описания и вставьте сюда: по строке вида «0:00 Название».</p>}
        <textarea value={text} onChange={(e) => setText(e.target.value)} rows={9} spellCheck={false} placeholder={'0:00 Вступление\n1:30 Обзор\n5:12 Итоги'} autoFocus />
        {error && <div className="badge err">{error}</div>}
        <div className="p-cacts">
          <button className="btn primary" disabled={busy || !text.trim()} onClick={() => void run(() => onSave(text))}>{busy ? <Loader2 size={14} className="spin" /> : <ClipboardPaste size={14} />}Применить</button>
          {editing && <button className="btn" disabled={busy} onClick={() => setEditing(false)}>Отмена</button>}
        </div>
      </div>}
    </aside>)
}
