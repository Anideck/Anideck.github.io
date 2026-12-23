import { useState } from 'react'
import { createPortal } from 'react-dom'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { AlertTriangle, Check, ChevronLeft, ChevronRight, Download, Languages, Loader2, Mic, PenLine, X } from 'lucide-react'
import { api, type VideoItem } from '@/api'
import { A365_TYPE_LABEL, isDub, type A365Type } from '@/features/anime365/a365api'
import { JobLine, SubsWizard } from './SubsWizard'
import { dirOf, mb, SUBS_NOTE, useSubsGen, type GenTarget } from './useSubsGen'
import { useGenSteps } from './useGenSteps'

export type { GenTarget } from './useSubsGen'

const host = () => document.fullscreenElement ?? document.body

/**
 * Модальное окно «Серия и субтитры» (из плеера и из плитки серии): серия на диске → оригинал → русский перевод и одна главная кнопка, которая делает следующий нужный шаг.
 * Пока серии нет на диске, здесь выбирают, какой перевод скачать (тип, автор, качество). Тонкая работа (глоссарий, правка, режим «Авто», откат) остаётся
 * в полном мастере: «Расширенно…». Окно не знает про плеер: оно работает с файлом серии на диске.
 * batch: несколько серий (из режима выбора), стрелки листают их; выбор перевода по умолчанию действует на все серии сразу («Для всех выбранных»).
 * Страница серии десктопа (features/desk/EpisodeStudio) берёт то же состояние из useSubsGen, но рисует его своей разметкой на Tailwind.
 */
export function SubsGen({ target, batch, wanted, onClose, onShow }: { target: GenTarget; batch?: GenTarget[]; wanted?: A365Type; onClose: () => void; onShow?: () => void }) {
  const {
    list, many, idx, setIdx, cur, forAll, setForAll, showDl, setShowDl, file, trs, best, choose, starting, job, busy, failedDl,
    present, active, trList, pickType, openPicker, todo, download, downloadAll,
  } = useSubsGen({ target, batch, wanted, onClose })
  const header = (
    <div className="wiz-top">
      <h3 className="dlg-title" title={cur.seriesTitle}>{`Серия и субтитры · ${cur.seriesTitle}, серия ${cur.number}`}</h3>
      {many && <div className="dl-nav">
        <button className="icon-btn" aria-label="Предыдущая серия" disabled={idx <= 0} onClick={() => setIdx(idx - 1)}><ChevronLeft size={16} /></button>
        <span className="sub">{idx + 1} из {list.length}</span>
        <button className="icon-btn" aria-label="Следующая серия" disabled={idx >= list.length - 1} onClick={() => setIdx(idx + 1)}><ChevronRight size={16} /></button>
      </div>}
      <button className="icon-btn" aria-label="Закрыть" title="Закрыть (Esc)" onClick={onClose}><X size={16} /></button>
    </div>)
  const sourceNode = (
    <>
          {openPicker && (
            <div className="wiz-card">
              <div className="dl-head">
                <b><Download size={14} /> {file ? 'Скачать другой перевод' : 'Скачать серию'}</b>
                <span className="sub">{file ? 'Серия скачается заново вместе с субтитрами выбранного перевода и заменит файл на диске.' : 'Выберите перевод: сабы скачаются вместе с серией. Свои субтитры делаются из звука серии, поэтому её сначала нужно скачать.'}</span>
              </div>
              {trs.isLoading && <div className="wiz-job"><Loader2 size={14} className="spin" /><span>Загружаю список переводов…</span></div>}
              {present.length > 0 && !busy && (
                <div className="dl-types" role="group" aria-label="Тип перевода">
                  {present.map((t) => <button key={t} type="button" className={`dl-type${t === active ? ' on' : ''}`} aria-pressed={t === active} onClick={() => pickType(t)}>{A365_TYPE_LABEL[t]}</button>)}
                </div>)}
              {trList.length > 0 && !busy && (
                <div className="dl-list" role="radiogroup" aria-label="Какой перевод скачать">
                  {trList.map((t) => (
                    <label key={t.id} className={`dl-opt${best?.id === t.id ? ' on' : ''}`}>
                      <input type="radio" name="a365-tr" checked={best?.id === t.id} onChange={() => choose(t)} />
                      <span className="dl-dot" aria-hidden />
                      <span className="dl-main"><b title={t.authors || undefined}>{t.authors || A365_TYPE_LABEL[t.type]}</b><span className="sub">{A365_TYPE_LABEL[t.type]}{t.lang ? ` · ${t.lang}` : ''}</span></span>
                      {t.height > 0 && <span className="dl-q">{t.height}p</span>}
                    </label>))}
                </div>)}
              {many && !file && !busy && <label className="sub" style={{ display: 'flex', gap: 6, alignItems: 'center' }}><input type="checkbox" checked={forAll} onChange={(e) => setForAll(e.target.checked)} /> Выбор действует на все выбранные серии (тот же тип и автор)</label>}
              {best && isDub(best.type) && <div className="badge warn"><AlertTriangle size={13} /> У серии нет оригинальной озвучки, только русская: распознавание японской речи даст мусор.</div>}
              {trs.isFetched && !trList.length && <div className="badge err">У этой серии нет ни одного перевода на сайте.</div>}
              {failedDl && <div className="badge err">{failedDl.error ?? 'Скачивание не удалось'}</div>}
              {busy
                ? <div className="wiz-job"><Loader2 size={14} className="spin" /><span>Скачиваю{job?.totalBytes ? ` · ${mb(job.doneBytes)} из ${mb(job.totalBytes)}` : ''}</span>{job?.progress != null && <span className="ep-prog"><i style={{ width: `${Math.round(job.progress * 100)}%` }} /></span>}</div>
                : <div className="row">
                  <button className={many && !file ? 'btn' : 'btn primary'} disabled={!best || starting} onClick={download}><Download size={14} /> {failedDl ? 'Повторить скачивание' : file ? 'Скачать и заменить' : many ? 'Скачать эту серию' : 'Скачать серию'}</button>
                  {many && !file && <button className="btn primary" disabled={!todo.length || starting} onClick={() => void downloadAll()}><Download size={14} /> Скачать все ({todo.length})</button>}
                </div>}
            </div>)}
          {file && !showDl && <div className="row"><button className="btn" onClick={() => setShowDl(true)}><Download size={14} /> Скачать другой перевод…</button></div>}
          {file && job?.state === 'done' && job.subs && (
            <div className={`badge ${job.subs === 'failed' ? 'err' : job.subs === 'saved' ? 'ok' : 'warn'}`}>
              {job.subs === 'failed' ? `Субтитры сайта не загрузились${job.subsNote ? `: ${job.subsNote}` : ''}` : SUBS_NOTE[job.subs] ?? ''}
            </div>)}
    </>)
  /** Субтитры: шаги всегда на месте. Пока серии нет на диске, они приглушены: свои субтитры делаются из звука серии. */
  const subsNode = file ? <GenBody file={file} onShow={onShow} onClose={onClose} /> : (
    <div className="wiz-card dim" aria-label="Субтитры (нужна скачанная серия)">
      <div className="wiz-row"><b><Mic size={14} /> Оригинал (распознанная речь)</b><span className="sub">нет</span></div>
      <div className="wiz-row"><b><Languages size={14} /> Русский перевод</b><span className="sub">нет</span></div>
      <p className="sub">Субтитры делаются из звука серии: сначала скачайте её (выше).</p>
    </div>)

  return createPortal(
    <div className="modal dlg-modal" onMouseDown={(e) => { if (e.target === e.currentTarget) onClose() }}>
      <div className="dlg dlg-guide gl-dlg wiz" role="dialog" aria-label="Серия и субтитры" onKeyDown={(e) => { if (e.key === 'Escape') { e.stopPropagation(); onClose() } }}>
        {header}
        <div className="wiz-body">
          {file ? <>{subsNode}{sourceNode}</> : <>{sourceNode}{subsNode}</>}
        </div>
      </div>
    </div>, host())
}

function GenBody({ file, onShow, onClose }: { file: string; onShow?: () => void; onClose: () => void }) {
  const qc = useQueryClient()
  const folder = dirOf(file)
  const opened = useQuery({ queryKey: ['a365', 'local', file], queryFn: () => api.openFile(file), staleTime: 5 * 60_000, retry: 0 })
  const video: VideoItem | undefined = opened.data?.video
  const [advanced, setAdvanced] = useState(false)
  if (opened.isError) return <div className="badge err">Не удалось открыть скачанный файл: {opened.error instanceof Error ? opened.error.message : 'ошибка'}</div>
  if (!video) return <div className="wiz-job"><Loader2 size={14} className="spin" /><span>Открываю файл серии…</span></div>
  return <>
    <GenSteps video={video} folder={folder} onShow={onShow} onClose={onClose} onAdvanced={() => setAdvanced(true)} />
    {advanced && <SubsWizard path={folder} video={video} onClose={() => { setAdvanced(false); void qc.invalidateQueries({ queryKey: ['subs', video.id] }); void qc.invalidateQueries({ queryKey: ['animeStatus', folder] }) }} />}
  </>
}

function GenSteps({ video, folder, onShow, onClose, onAdvanced }: { video: VideoItem; folder: string; onShow?: () => void; onClose: () => void; onAdvanced: () => void }) {
  const { hasSource, ruKind, job, failed, enqueue, recognize, translate, stageJob } = useGenSteps(video, folder)
  const Row = ({ ok, icon, title, note }: { ok: boolean; icon: React.ReactNode; title: string; note: string }) =>
    <div className="wiz-row"><b>{ok ? <Check size={14} strokeWidth={3} /> : icon} {title}</b><span className="sub">{note}</span></div>

  return <div className="wiz-card">
    <Row ok icon={<Download size={14} />} title="Серия на диске" note="есть" />
    <Row ok={hasSource} icon={<Mic size={14} />} title="Оригинал (распознанная речь)" note={hasSource ? 'есть' : 'нет'} />
    <Row ok={!!ruKind} icon={<Languages size={14} />} title="Русский перевод" note={ruKind === 'external' ? 'скачанный с сайта' : ruKind ? 'перевод приложения' : 'нет'} />
    {job && <JobLine job={job} />}
    {failed && !job && <div className="badge err">{failed.error ?? 'Задача не удалась'}</div>}
    <div className="row">
      {!hasSource && <button className="btn primary" disabled={!!job || enqueue.isPending} onClick={recognize}><Mic size={14} /> Создать субтитры</button>}
      {hasSource && !ruKind && <button className="btn primary" disabled={!!job || enqueue.isPending} onClick={translate}><Languages size={14} /> Перевести на русский</button>}
      {hasSource && !!ruKind && onShow && <button className="btn primary" onClick={() => { onShow(); onClose() }}>Показать в плеере</button>}
      {hasSource && !!ruKind && !onShow && <button className="btn primary" onClick={onClose}>Готово</button>}
      {hasSource && ruKind === 'external' && <button className="btn" disabled={!!job || enqueue.isPending} onClick={translate}>Сделать свой перевод</button>}
      <button className="btn" onClick={onAdvanced}><PenLine size={14} /> Расширенно…</button>
    </div>
    {stageJob === 'orig' && <p className="sub">Распознавание идёт локально и может занять несколько минут.</p>}
  </div>
}
