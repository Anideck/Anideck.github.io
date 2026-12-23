import { useEffect, useRef, useState } from 'react'
import { fmtDur } from '@/lib/format'
import type { YtChapter, YtStoryboard } from '@/api'
import { chapterAt } from './chapters'

interface Props { duration: number; current: number; bufferedEnd: number; availEnd: number; onSeek: (t: number) => void; chapters?: YtChapter[]; preview?: { sb: YtStoryboard; url: (sheet: number) => string } }

/** Какой кадр листа показать на секунде t: лист, колонка, строка. Шаг между кадрами одинаков у всех листов (последний лист просто короче). */
export function frameAt(sb: YtStoryboard, t: number) {
  const per = sb.cols * sb.rows, step = (sb.sheets[0] || 1) / per
  const k = Math.max(0, Math.min(Math.floor(t / step), sb.sheets.length * per - 1))
  const sheet = Math.floor(k / per), i = k % per
  return { sheet, col: i % sb.cols, row: Math.floor(i / sb.cols) }
}

/**
 * Полоса перемотки. Светлая заливка — то, что уже загружено; штриховка справа — часть, куда пока нельзя
 * перемотать (видео ещё перекодируется).
 */
export function Seekbar({ duration, current, bufferedEnd, availEnd, onSeek, chapters, preview }: Props) {
  const ref = useRef<HTMLDivElement>(null)
  const drag = useRef(false)   // ref, а не state: быстрый клик/тап присылает pointerup раньше, чем React применит state
  const [scrub, setScrub] = useState<number | null>(null)
  const [hover, setHover] = useState<{ x: number; t: number } | null>(null)
  const dur = duration || 1
  const warmed = useRef<string | null>(null)   // листы качаем целиком при первом наведении: это 2-10 картинок, не видео
  const [trackW, setTrackW] = useState(0)
  useEffect(() => { warmed.current = null }, [preview?.sb.formatId])
  const pct = (t: number) => `${Math.min(100, Math.max(0, (t / dur) * 100))}%`
  const locked = duration > 0 && availEnd > 0 && availEnd < duration - 1.5
  const shown = scrub ?? current
  const at = (clientX: number) => {
    const r = ref.current!.getBoundingClientRect()
    return { x: Math.min(r.width, Math.max(0, clientX - r.left)), t: Math.min(1, Math.max(0, (clientX - r.left) / r.width)) * dur }
  }
  return (
    <div className="seek" ref={ref} role="slider" aria-label="Перемотка" aria-valuemin={0} aria-valuemax={Math.round(duration)} aria-valuenow={Math.round(shown)}
      onPointerDown={(e) => { if (!duration) return; drag.current = true; ref.current!.setPointerCapture(e.pointerId); setScrub(at(e.clientX).t) }}
      onPointerMove={(e) => { const p = at(e.clientX); setHover(p); setTrackW(ref.current!.clientWidth); if (preview && warmed.current !== preview.sb.formatId) { warmed.current = preview.sb.formatId; preview.sb.sheets.forEach((_, n) => { new Image().src = preview.url(n) }) }; if (drag.current) setScrub(p.t) }}
      onPointerUp={(e) => { if (drag.current) { drag.current = false; onSeek(at(e.clientX).t); setScrub(null) } }}
      onPointerCancel={() => { drag.current = false; setScrub(null) }}
      onPointerLeave={() => setHover(null)}>
      <div className="seek-track">
        <i className="seek-buf" style={{ width: pct(bufferedEnd) }} />
        {locked && <i className="seek-lock" style={{ left: pct(availEnd) }} />}
        <i className="seek-played" style={{ width: pct(shown) }} />
        {chapters?.map((c) => c.start > 0.5 && <i key={c.start} className="seek-chap" style={{ left: pct(c.start) }} />)}
      </div>
      <span className="seek-thumb" style={{ left: pct(shown) }} />
      {hover && duration > 0 && (() => {
        const sb = preview?.sb, title = chapters?.length ? chapterAt(chapters, hover.t)?.title : undefined
        const half = Math.max(sb ? sb.width / 2 : 0, 40), left = trackW ? Math.min(Math.max(hover.x, half), trackW - half) : hover.x   // у краёв не вылезаем за полосу
        const f = sb ? frameAt(sb, hover.t) : null
        return <span className={`seek-tip${sb ? ' has-pic' : ''}`} style={{ left }}>
          {sb && f && <i className="seek-pic" style={{ width: sb.width, height: sb.height, backgroundImage: `url(${preview!.url(f.sheet)})`,
            backgroundSize: `${sb.cols * sb.width}px auto`, backgroundPosition: `${-f.col * sb.width}px ${-f.row * sb.height}px` }} />}
          {title && <b style={sb ? { maxWidth: sb.width } : undefined}>{title}</b>}{fmtDur(hover.t)}
        </span>
      })()}
    </div>)
}
