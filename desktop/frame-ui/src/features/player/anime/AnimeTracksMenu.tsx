import { useMemo, useState } from 'react'
import { Check, ChevronDown, ChevronRight, Loader2 } from 'lucide-react'
import type { A365EpTranslation } from '@/features/anime365/a365api'
import type { SubOption } from '../subtracks'
import { groupTranslations, TRACK_TOP, teamsWord, visibleTranslations } from './logic'
import { useDismiss } from './useDismiss'

const LOCAL = 'local'

/**
 * «Озвучка и сабы»: переводы серии из Anime365 по группам (аккордеон, раскрыта одна), в каждой сначала первые из тех, что отдал сайт.
 * Внизу «Мои и локальные»: скачанная серия (файл как источник видео) и свои субтитры рядом с ней.
 * Выбор перевода меняет видео (серия продолжится с того же места), выбор файла переключает стрим на файл, выбор своих субтитров только накладывает их.
 */
export function AnimeTracksMenu({ list, loading, failed, currentId, fileMode, file, localSubs, selectedSub, onPickTr, onPickFile, onPickSub, onClose }: {
  list: A365EpTranslation[] | undefined; loading: boolean; failed: boolean; currentId: number
  fileMode: boolean; file: { height: number } | null
  localSubs: SubOption[]; selectedSub: SubOption | null
  onPickTr: (t: A365EpTranslation) => void; onPickFile: () => void; onPickSub: (o: SubOption) => void; onClose: () => void
}) {
  const ref = useDismiss(onClose)
  const groups = useMemo(() => groupTranslations(list ?? []), [list])
  const localCount = (file ? 1 : 0) + localSubs.length
  const curKey: string | null = fileMode ? LOCAL : groups.find((g) => g.items.some((x) => x.id === currentId))?.key ?? groups[0]?.key ?? (localCount ? LOCAL : null)
  const [open, setOpen] = useState<string | null>(curKey)
  const [all, setAll] = useState(false)
  const [q, setQ] = useState('')
  const toggle = (k: string) => { setOpen(open === k ? null : k); setAll(false); setQ('') }

  return (
    <div className="a3-pop a3-tracks" ref={ref} role="dialog" aria-label="Озвучка и субтитры">
      <div className="a3-h first">Озвучка и субтитры</div>
      {loading && <div className="a3-note"><Loader2 size={14} className="spin" />Загружаю переводы…</div>}
      {failed && <div className="a3-note">Не удалось получить список переводов</div>}
      {!loading && !failed && !groups.length && !localCount && <div className="a3-note">Других переводов нет</div>}

      {groups.map((g) => {
        const isOpen = open === g.key, has = !fileMode && g.items.some((x) => x.id === currentId)
        const shown = visibleTranslations(g.items, { all, query: q, currentId })
        return (
          <div key={g.key}>
            <button className={`a3-acc ${has ? 'has' : ''}`} aria-expanded={isOpen} onClick={() => toggle(g.key)}>
              <span>{g.title}</span><small>{g.items.length} {teamsWord(g.items.length)}{isOpen ? <ChevronDown size={13} /> : <ChevronRight size={13} />}</small>
            </button>
            {isOpen && <>
              {all && g.items.length > TRACK_TOP && <input className="a3-search" placeholder="Поиск по командам…" value={q} onChange={(e) => setQ(e.target.value)} autoFocus />}
              {shown.map((x) => (
                <button key={x.id} className={`a3-row ${!fileMode && x.id === currentId ? 'on' : ''}`} onClick={() => onPickTr(x)}>
                  <span className="ell">{x.authors || '—'}</span>
                  <span className="a3-tag">{x.height ? `${x.height}p` : 'Anime365'}</span>
                  {!fileMode && x.id === currentId && <i className="a3-dot" />}
                </button>))}
              {all && q && !shown.length && <div className="a3-note">Никого не нашлось</div>}
              {g.items.length > TRACK_TOP && !q && <button className="a3-row a3-more" onClick={() => setAll(!all)}>{all ? `Свернуть до первых ${TRACK_TOP}` : `Показать все (${g.items.length})`}</button>}
            </>}
          </div>)
      })}

      {localCount > 0 && (
        <div>
          <button className={`a3-acc ${fileMode ? 'has' : ''}`} aria-expanded={open === LOCAL} onClick={() => toggle(LOCAL)}>
            <span>Мои и локальные</span><small>{localCount}{open === LOCAL ? <ChevronDown size={13} /> : <ChevronRight size={13} />}</small>
          </button>
          {open === LOCAL && <>
            {file && <button className={`a3-row ${fileMode ? 'on' : ''}`} onClick={onPickFile}>
              <span className="ell">Скачанная серия</span><span className="a3-tag">{file.height ? `${file.height}p · ` : ''}файл</span>{fileMode && <i className="a3-dot" />}</button>}
            {localSubs.map((o) => (
              <button key={o.key} className={`a3-row ${selectedSub?.key === o.key ? 'on' : ''}`} onClick={() => onPickSub(o)}>
                <span className="ell">{o.name}</span><span className="a3-tag">{o.tag}</span>{selectedSub?.key === o.key && <Check size={14} className="a3-chk" />}</button>))}
          </>}
        </div>)}
    </div>)
}
