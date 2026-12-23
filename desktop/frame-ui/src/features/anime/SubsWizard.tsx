import { useEffect, useRef, useState, type ReactNode } from 'react'
import { createPortal } from 'react-dom'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { AlertTriangle, BookOpen, Check, ChevronLeft, ChevronRight, Languages, Loader2, Mic, PenLine, Sparkles, X } from 'lucide-react'
import { api, useAnimeStatus, useEnqueue, useJobs, useSettings, type Job, type SubMode, type VideoItem } from '@/api'
import { stageRu } from '@/lib/format'
import { toast } from '@/lib/toast'
import { SegText } from '@/features/settings/ui'
import { useSaveSettings } from '@/features/settings/save'
import { RefineBadge } from '@/features/player/RefineBadge'
import { FinalPanel } from './FinalDialog'
import { GemHelp } from './GemHelp'
import { GlossarySection } from './GlossarySection'
import { ACTIVE, ruLabel, ruTitle, sourceLangOf, translateSource } from './helpers'

export type WizStep = 1 | 2 | 3 | 4
const STEPS: { n: WizStep; label: string; icon: ReactNode }[] = [
  { n: 1, label: 'Оригинал', icon: <Mic size={14} /> }, { n: 2, label: 'Глоссарий', icon: <BookOpen size={14} /> },
  { n: 3, label: 'Перевод', icon: <Languages size={14} /> }, { n: 4, label: 'Правка', icon: <PenLine size={14} /> },
]
const host = () => document.fullscreenElement ?? document.body
const errMsg = (e: unknown) => (e instanceof Error ? e.message : String(e))

export function JobLine({ job }: { job: Job }) {
  return <div className="wiz-job"><Loader2 size={14} className="spin" /><span>{job.status === 'queued' ? 'В очереди' : job.stage ? stageRu[job.stage] ?? 'Работаю' : 'Работаю'}</span>
    {job.status !== 'queued' && <span className="ep-prog"><i style={{ width: `${job.progress}%` }} /></span>}</div>
}

/**
 * Окно «Субтитры серии»: четыре шага (оригинал → глоссарий → перевод → правка). Открывается на первом незавершённом шаге.
 * Каждый шаг применяется сразу, а когда задача очереди заканчивается, окно само переходит к следующему. Сверху режим:
 * «Ручной» (DeepL, глоссарий и правка через свой чат) или «Авто» (то же через ИИ по API-ключу).
 */
export function SubsWizard({ path, video, startStep, onClose }: { path: string; video: VideoItem; startStep?: WizStep; onClose: () => void }) {
  const qc = useQueryClient()
  const status = useAnimeStatus(path)
  const { data: s } = useSettings()
  const save = useSaveSettings()
  const { data: jobs } = useJobs()
  const enqueue = useEnqueue()
  const aiReady = useQuery({ queryKey: ['refineStatus'], queryFn: () => api.refineStatus() })
  const subsQ = useQuery({
    queryKey: ['subs', video.id], queryFn: () => api.listSubtitles(video.id), initialData: video.subtitles,
    refetchInterval: (q) => { const r = q.state.data?.find((x) => x.lang === 'ru')?.refine; return r && (r.state === 'pending' || r.state === 'running') ? 2500 : false },
  })
  const subs = subsQ.data ?? video.subtitles
  const f = status.data?.episodes.find((e) => e.id === video.id)
  const hasSource = !!f?.hasSource, analysed = !!f?.analysed, ruKind = f?.ruKind ?? null
  const mode: SubMode = s?.subMode ?? 'manual'
  const lang = sourceLangOf(s)
  const mine = jobs.filter((j) => j.videoId === video.id)
  const job = mine.find((j) => ACTIVE.includes(j.status))
  const failed = !job ? [...mine].filter((j) => j.status === 'error').sort((a, b) => b.createdAt - a.createdAt)[0] : undefined
  const done: Record<WizStep, boolean> = { 1: hasSource, 2: analysed, 3: !!ruKind, 4: !!f?.hasBackup }
  const [step, setStep] = useState<WizStep>(startStep ?? (!hasSource ? 1 : ruKind ? 4 : analysed ? 3 : 2))
  const origLangs = [...new Set(subs.filter((x) => x.lang !== 'ru').map((x) => x.lang.toUpperCase()))]
  const refresh = () => { void qc.invalidateQueries({ queryKey: ['dir'] }); void qc.invalidateQueries({ queryKey: ['animeStatus', path] }); void qc.invalidateQueries({ queryKey: ['subs', video.id] }) }

  // Задача закончилась: перечитываем данные и идём дальше (после распознавания к глоссарию, после перевода к правке), если она не упала
  const had = useRef(!!job)
  useEffect(() => {
    if (had.current && !job) { refresh(); setStep((n) => (n === 1 ? 2 : n === 3 ? 4 : n)) }
    had.current = !!job
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [!!job])
  useEffect(() => { if (failed) refresh() }, [failed?.id]) // eslint-disable-line react-hooks/exhaustive-deps

  // Esc закрывает окно, даже если фокус не внутри него (после клика по кнопке в таблице)
  useEffect(() => {
    const h = (e: KeyboardEvent) => { if (e.key === 'Escape') { e.stopPropagation(); onClose() } }
    addEventListener('keydown', h)
    return () => removeEventListener('keydown', h)
  }, [onClose])

  const fail = (e: unknown, fallback: string) => toast(e instanceof Error ? e.message : fallback, 'error')
  const recognize = (overwrite: boolean) => {
    if (overwrite && !window.confirm('Распознать речь заново? Файл с оригиналом будет заменён.')) return
    enqueue.mutate({ videoId: video.id, model: s?.model, sourceLang: lang, targetLang: null, overwrite }, { onSuccess: () => toast('Распознавание поставлено в очередь', 'ok'), onError: (e) => fail(e, 'Не удалось поставить задачу') })
  }
  const translate = (overwrite: boolean) => {
    const from = translateSource(video, lang)
    if (!from) { toast('Нет субтитров оригинала: сначала шаг «Оригинал»', 'warn'); return }
    if (status.data && status.data.characters + status.data.terms === 0) toast('Глоссарий пока пуст: имена и термины перевод не учтёт', 'warn')
    enqueue.mutate({ videoId: video.id, translateFrom: from, targetLang: 'ru', overwrite }, { onSuccess: () => toast('Перевод в очереди', 'ok'), onError: (e) => fail(e, 'Не удалось поставить перевод') })
  }
  const retranslate = () => {
    if (ruKind === 'external' && !window.confirm('Это внешние субтитры. Они будут заменены переводом приложения (копия останется в папке данных приложения). Продолжить?')) return
    translate(true)
  }
  const mark = async (kind: 'machine' | 'external') => {
    try { await api.setRuOrigin(video.id, kind); refresh(); toast(kind === 'machine' ? 'Помечено: машинный перевод' : 'Помечено: внешние субтитры', 'ok', 1600) } catch (e) { fail(e, 'Не удалось сохранить пометку') }
  }
  const setMode = (m: SubMode) => {
    if (m === 'auto' && !aiReady.data?.ready) { toast('Для режима «Авто» нужен профиль ИИ с ключом: добавьте его в Настройки → ИИ-улучшение', 'warn', 4000); return }
    void save({ subMode: m })
  }

  const ruTrack = subs.find((x) => x.lang === 'ru')
  const body = (() => {
    if (step === 1) return (
      <div className="wiz-card">
        <div className={hasSource ? 'wiz-ok' : 'sub'}>{hasSource ? <><Check size={15} /> Субтитры оригинала есть{origLangs.length ? `: ${origLangs.join(' · ')}` : ''}</> : `Субтитров оригинала нет. Распознаем речь: язык ${lang.toUpperCase()}, модель ${s?.model ?? '…'}.`}</div>
        {job ? <JobLine job={job} /> : <div className="row">
          <button className="btn primary" disabled={enqueue.isPending} onClick={() => recognize(hasSource)}><Mic size={14} /> {hasSource ? 'Распознать заново' : 'Создать субтитры'}</button>
          {hasSource && <button className="btn" onClick={() => setStep(2)}>Дальше</button>}
        </div>}
        {failed?.error && <div className="badge err">{failed.error}</div>}
      </div>)
    if (step === 2) return mode === 'auto' ? (
      <div className="wiz-card">
        <div className="sub">В режиме «Авто» серию разбирает ИИ по API прямо при переводе (персонажи, пол, кто говорит), отдельно делать ничего не нужно.</div>
        <div className="row"><button className="btn primary" onClick={() => setStep(3)}>К переводу</button></div>
      </div>)
      : !hasSource ? (
        <div className="wiz-card"><div className="sub">Глоссарий строится по тексту серии: сначала нужен оригинал.</div><div className="row"><button className="btn primary" onClick={() => setStep(1)}>К шагу «Оригинал»</button></div></div>)
      : (<>
        <div className="sub wiz-note">Необязательный шаг: разбор серии в чате даёт переводу имена, пол и «ты/вы». Можно пропустить кнопкой «Далее».</div>
        <GlossarySection path={path} eps={[video]} status={status.data} embedded />
      </>)
    if (step === 3) return (
      <div className="wiz-card">
        {!hasSource ? <><div className="sub">Переводить не с чего: сначала нужен оригинал.</div><div className="row"><button className="btn primary" onClick={() => setStep(1)}>К шагу «Оригинал»</button></div></>
          : job ? <JobLine job={job} />
          : ruKind === null ? <>
            <div className="sub">Перевод через DeepL{mode === 'auto' ? ', затем ИИ по API разберёт серию и поправит текст' : ' с глоссарием папки'}. Результат ляжет рядом с видео как ASS со стилем.</div>
            <div className="row"><button className="btn primary" disabled={enqueue.isPending} onClick={() => translate(false)}><Languages size={14} /> Перевести</button></div></>
          : ruKind === 'external' ? <>
            <div className="wiz-warn"><AlertTriangle size={15} /> Уже есть внешние русские субтитры{f?.ruFile ? ` (${f.ruFile})` : ''}. Автоматически они не заменяются.</div>
            <div className="row"><button className="btn" disabled={enqueue.isPending} onClick={retranslate}>Всё равно перевести</button>
              <button className="btn" onClick={() => void mark('machine')} title="Если это на самом деле старый машинный перевод">Это машинный перевод</button>
              <span className="sp" /><button className="btn primary" onClick={() => setStep(4)}>Дальше</button></div></>
          : <>
            <div className="wiz-ok"><Check size={15} /> Машинный перевод готов{ruKind === 'frame-srt' ? ' (старый формат SRT: «Перевести заново» создаст ASS со стилем)' : ''}</div>
            <div className="row"><button className="btn" disabled={enqueue.isPending} onClick={() => { if (window.confirm('Перевести серию заново? Текущий русский файл будет заменён, правки из чата пропадут.')) translate(true) }}>Перевести заново</button>
              <button className="btn" onClick={() => void mark('external')} title="Если это на самом деле скачанные субтитры">Это внешние субтитры</button>
              <span className="sp" /><button className="btn primary" onClick={() => setStep(4)}>Дальше</button></div></>}
        {failed?.error && <div className="badge err">{failed.error}</div>}
      </div>)
    // step 4
    if (!ruKind) return <div className="wiz-card"><div className="sub">Править пока нечего: сначала нужен русский перевод.</div><div className="row"><button className="btn primary" onClick={() => setStep(3)}>К шагу «Перевод»</button></div></div>
    if (mode === 'auto') {
      const r = ruTrack?.refine
      return (
        <div className="wiz-card">
          <div className="sub">ИИ по API исправляет перевод в фоне: имена, «ты/вы», род, кальки. Машинная версия сохраняется, откат возможен.</div>
          {aiReady.data && !aiReady.data.ready && <div className="wiz-warn"><AlertTriangle size={15} /> Нет профиля ИИ с ключом: добавьте его в Настройки → ИИ-улучшение.</div>}
          {r ? <RefineBadge videoId={video.id} lang="ru" info={r} /> : null}
          {(!r || r.state === 'skipped') && <div className="row"><button className="btn primary" disabled={!aiReady.data?.ready}
            onClick={() => void api.refineStart(video.id, 'ru').then(() => { void qc.invalidateQueries({ queryKey: ['subs', video.id] }); toast('ИИ-улучшение запущено', 'ok') }, (e) => fail(e, 'Не удалось запустить'))}><Sparkles size={14} /> Улучшить ИИ</button></div>}
        </div>)
    }
    return <FinalPanel video={video} onRetranslate={() => { translate(true); setStep(3) }} onChanged={refresh} />
  })()

  return createPortal(
    <div className="modal dlg-modal" onMouseDown={(e) => { if (e.target === e.currentTarget) onClose() }}>
      <div className="dlg dlg-guide gl-dlg wiz" role="dialog" aria-label="Субтитры серии" onKeyDown={(e) => { if (e.key === 'Escape') { e.stopPropagation(); onClose() } }}>
        <div className="wiz-top">
          <h3 className="dlg-title" title={video.title}>Субтитры серии · {video.title}</h3>
          <button className="icon-btn" aria-label="Закрыть" title="Закрыть (Esc)" onClick={onClose}><X size={16} /></button>
        </div>
        <div className="wiz-modes">
          <SegText<SubMode> value={mode} options={[{ value: 'manual', label: 'Ручной' }, { value: 'auto', label: 'Авто (API)' }]} onChange={setMode} />
          <span className="sub">{mode === 'manual' ? 'DeepL переводит, глоссарий и правку вы делаете в своём чате' : 'Разбор серии и правку делает ИИ по API-ключу'}</span>
          {ruKind && <span className={`ruk ${ruKind}`} title={ruTitle[ruKind]}>RU · {ruLabel[ruKind]}</span>}
        </div>
        <div className="wiz-steps" role="tablist">
          {STEPS.map((st, i) => (
            <button key={st.n} role="tab" aria-selected={step === st.n} className={`wiz-step ${step === st.n ? 'on' : ''} ${done[st.n] ? 'done' : ''}`} onClick={() => setStep(st.n)}>
              <span className="wiz-dot">{done[st.n] ? <Check size={12} strokeWidth={3} /> : i + 1}</span><span className="wiz-lbl">{st.icon}{st.label}</span></button>))}
        </div>
        {status.isError && <div className="badge err">{errMsg(status.error)}</div>}
        <div className="wiz-body">{body}{mode === 'manual' && (step === 2 || step === 4) && <GemHelp />}</div>
        <div className="wiz-foot">
          <button className="btn" disabled={step === 1} onClick={() => setStep((n) => (n - 1) as WizStep)}><ChevronLeft size={15} /> Назад</button>
          <span className="sp wiz-count">Шаг {step} из 4</span>
          {step < 4 ? <button className="btn primary" onClick={() => setStep((n) => (n + 1) as WizStep)}>Далее <ChevronRight size={15} /></button> : <button className="btn primary" onClick={onClose}>Готово</button>}
        </div>
      </div>
    </div>, host())
}
