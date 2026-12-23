import { Maximize, Minimize, MoreHorizontal, Pause, Play, SkipBack, SkipForward, Volume1, Volume2, VolumeX } from 'lucide-react'
import { fmtDur } from '@/lib/format'

export type A3Panel = 'tracks' | 'subs' | 'quality' | 'speed' | 'queue'

/** Нижняя строка плеера серий аниме (полоса перемотки остаётся общей, её рисует Player). */
export function AnimeRow({ paused, onToggle, hasPrev, hasNext, onPrev, onNext, volume, muted, onMute, onVolume, cur, dur, panel, onPanel, subsAvail, qualityLabel, speedLabel, hasQueue, onMore, full, onFull, fixedQuality = false, hideTracks = false, voice = null }: {
  paused: boolean; onToggle: () => void; hasPrev: boolean; hasNext: boolean; onPrev: () => void; onNext: () => void
  volume: number; muted: boolean; onMute: () => void; onVolume: (n: number) => void
  cur: number; dur: number; panel: A3Panel | null; onPanel: (p: A3Panel | null) => void
  subsAvail: boolean; qualityLabel: string; speedLabel: string; hasQueue: boolean; onMore: (btn: HTMLElement) => void; full: boolean; onFull: () => void; hideTracks?: boolean; fixedQuality?: boolean
  voice?: string | null            // бесплатная серия: название текущей озвучки (кнопка есть, только если есть из чего выбирать)
}) {
  const tog = (p: A3Panel) => () => onPanel(panel === p ? null : p)
  const vol = muted ? 0 : volume
  const pill = (p: A3Panel) => `a3b a3-tog ${panel === p ? 'on' : ''}`
  return (
    <div className="a3-row-bar">
      <button className="a3b icon" title="Предыдущая серия" aria-label="Предыдущая серия" disabled={!hasPrev} onClick={onPrev}><SkipBack size={18} /></button>
      <button className="a3b icon" title="Пауза / воспроизведение (Пробел)" aria-label={paused ? 'Воспроизвести' : 'Пауза'} onClick={onToggle}>{paused ? <Play size={18} fill="currentColor" /> : <Pause size={18} fill="currentColor" />}</button>
      <button className="a3b icon" title="Следующая серия" aria-label="Следующая серия" disabled={!hasNext} onClick={onNext}><SkipForward size={18} /></button>
      <span className="a3-vols">
        <button className="a3b icon" title="Без звука (M)" aria-label="Без звука" onClick={onMute}>{vol === 0 ? <VolumeX size={17} /> : vol < 0.5 ? <Volume1 size={17} /> : <Volume2 size={17} />}</button>
        <input className="p-vol" type="range" min={0} max={1} step={0.01} aria-label="Громкость" value={vol} style={{ '--v': `${vol * 100}%` } as React.CSSProperties} onChange={(e) => onVolume(Number(e.target.value))} />
      </span>
      <span className="a3-time">{fmtDur(cur)}<i> / </i>{dur ? fmtDur(dur) : '--:--'}</span>
      <span className="sp" />
      {!hideTracks && <button className={pill('tracks')} aria-haspopup="dialog" aria-expanded={panel === 'tracks'} onClick={tog('tracks')}>Озвучка и сабы</button>}
      {hideTracks && voice && <button className={pill('tracks')} title="Озвучка" aria-haspopup="dialog" aria-expanded={panel === 'tracks'} onClick={tog('tracks')}>{voice}</button>}
      {subsAvail && <button className={pill('subs')} title="Субтитры (C)" aria-haspopup="dialog" aria-expanded={panel === 'subs'} onClick={tog('subs')}>Субтитры</button>}
      {fixedQuality
        ? <span className="a3b a3-fixed" title="Качество скачанной серии">{qualityLabel}</span>
        : <button className={pill('quality')} title="Качество" aria-haspopup="dialog" aria-expanded={panel === 'quality'} onClick={tog('quality')}>{qualityLabel}</button>}
      <button className={pill('speed')} title="Скорость воспроизведения" aria-label="Скорость воспроизведения" aria-haspopup="dialog" aria-expanded={panel === 'speed'} onClick={tog('speed')}>{speedLabel}</button>
      {hasQueue && <button className={pill('queue')} aria-haspopup="dialog" aria-expanded={panel === 'queue'} onClick={tog('queue')}>Очередь</button>}
      <button className="a3b icon" title="Ещё" aria-label="Ещё" aria-haspopup="menu" onClick={(e) => onMore(e.currentTarget)}><MoreHorizontal size={18} /></button>
      <button className="a3b icon" title="На весь экран (F)" aria-label="На весь экран" onClick={onFull}>{full ? <Minimize size={17} /> : <Maximize size={17} />}</button>
    </div>)
}
