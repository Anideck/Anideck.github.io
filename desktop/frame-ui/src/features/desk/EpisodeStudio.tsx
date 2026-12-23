import { useState, type ReactNode } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { AlertTriangle, Check, ChevronLeft, ChevronRight, Download, Languages, Loader2, Mic, PenLine, Sparkles } from 'lucide-react'
import { api, type Job, type SubMode, type VideoItem } from '@/api'
import { stageRu } from '@/lib/format'
import { toast } from '@/lib/toast'
import { useSaveSettings } from '@/features/settings/save'
import { RefineBadge } from '@/features/player/RefineBadge'
import { A365_TYPE_LABEL, isDub, type A365Type } from '../anime365/a365api'
import { SubsWizard } from '../anime/SubsWizard'
import { useGenSteps } from '../anime/useGenSteps'
import { dirOf, mb, SUBS_NOTE, useSubsGen, type GenTarget, type SubsGenModel } from '../anime/useSubsGen'
import { Button } from './ui/button'
import { cn } from './cn'

type Tone = 'warn' | 'err' | 'ok' | 'info'
const TONE_BOX: Record<Tone, string> = {
  warn: 'border-warning/35 bg-warning/10',
  err: 'border-destructive/35 bg-destructive/10',
  ok: 'border-success/35 bg-success-tint',
  info: 'border-border bg-muted/60',
}
const TONE_ICON: Record<Tone, string> = { warn: 'text-warning', err: 'text-destructive', ok: 'text-success', info: 'text-muted-foreground' }

/** Плашка с пояснением или ошибкой: иконка слева, текст справа. */
function Notice({ tone, icon, children }: { tone: Tone; icon?: ReactNode; children: ReactNode }) {
  return (
    <div role={tone === 'err' ? 'alert' : undefined} className={cn('flex items-start gap-2.5 rounded-lg border px-3 py-2.5 text-[13px] leading-snug', TONE_BOX[tone])}>
      {icon && <span className={cn('mt-px shrink-0 [&_svg]:size-4', TONE_ICON[tone])}>{icon}</span>}
      <span className="min-w-0">{children}</span>
    </div>
  )
}

/** Полоса прогресса; percent = 0…100, без значения полоса «дышит». */
function Bar({ percent }: { percent: number | null | undefined }) {
  const known = percent != null
  return (
    <div className="h-1.5 overflow-hidden rounded-full bg-muted" role="progressbar" aria-valuemin={0} aria-valuemax={100} aria-valuenow={known ? Math.round(percent) : undefined}>
      <div className={cn('h-full rounded-full bg-primary transition-[width] duration-300', !known && 'w-1/3 animate-pulse')} style={known ? { width: `${Math.max(2, Math.min(100, Math.round(percent)))}%` } : undefined} />
    </div>
  )
}

function Card({ children, className }: { children: ReactNode; className?: string }) {
  return <section className={cn('flex min-w-0 flex-col gap-4 rounded-xl border border-border bg-card p-5 shadow-sm', className)}>{children}</section>
}

function CardHead({ icon, title, hint, aside }: { icon: ReactNode; title: string; hint?: string; aside?: ReactNode }) {
  return (
    <div className="flex items-start gap-3">
      <span className="grid size-9 shrink-0 place-items-center rounded-lg bg-primary/10 text-primary [&_svg]:size-[18px]">{icon}</span>
      <div className="min-w-0 flex-1">
        <h2 className="text-base font-semibold leading-tight">{title}</h2>
        {hint && <p className="mt-1 text-[13px] leading-snug text-muted-foreground">{hint}</p>}
      </div>
      {aside}
    </div>
  )
}

/**
 * Страница серии: слева «Источник» (серия на диске, выбор перевода, скачивание), справа «Субтитры» (оригинал, русский перевод)
 * и блок «Расширенно» (глоссарий и ИИ-правка прямо на странице). Состояние то же, что у окна «Серия и субтитры» (useSubsGen, useGenSteps),
 * но разметка своя, на Tailwind: старые стили Anideck внутри `.desk` сбрасываются, поэтому окно на них больше не опирается.
 */
export function EpisodeStudio({ target, batch, wanted, onClose }: { target: GenTarget; batch?: GenTarget[]; wanted?: A365Type; onClose: () => void }) {
  const m = useSubsGen({ target, batch, wanted, page: true, onClose })
  const { cur, many, idx, setIdx, list } = m
  return (
    <div className="flex flex-col gap-6">
      <header className="flex items-center gap-4">
        <div className="episode-tile grid size-14 shrink-0 place-items-center rounded-xl text-xl font-bold" aria-hidden>{cur.number.padStart(2, '0')}</div>
        <div className="min-w-0 flex-1">
          <p className="text-xs font-medium uppercase tracking-wider text-muted-foreground">Серия {cur.number}</p>
          <h1 className="line-clamp-2 break-words text-2xl font-bold leading-tight tracking-tight" title={cur.seriesTitle}>{cur.seriesTitle}<span className="sr-only">, серия {cur.number}</span></h1>
        </div>
        {many && (
          <div className="flex shrink-0 items-center gap-1 rounded-lg border border-border bg-card p-1">
            <Button variant="ghost" size="icon" className="size-8" aria-label="Предыдущая серия" disabled={idx <= 0} onClick={() => setIdx(idx - 1)}><ChevronLeft /></Button>
            <span className="min-w-14 text-center text-xs text-muted-foreground">{idx + 1} из {list.length}</span>
            <Button variant="ghost" size="icon" className="size-8" aria-label="Следующая серия" disabled={idx >= list.length - 1} onClick={() => setIdx(idx + 1)}><ChevronRight /></Button>
          </div>
        )}
      </header>
      <div className="grid items-start gap-5 lg:grid-cols-2">
        <SourceCard m={m} />
        <SubsCard file={m.file} onClose={onClose} />
      </div>
    </div>
  )
}

/* ───────────── Источник ───────────── */

function SourceCard({ m }: { m: SubsGenModel }) {
  const { file, many, forAll, setForAll, trs, trList, present, active, best, busy, job, failedDl, starting, todo } = m
  const fileName = file?.split(/[\\/]/).pop()
  const batchLeft = many && todo.length > 0   // в пакете есть нескачанные серии (текущая может быть уже на диске)
  const label = failedDl ? 'Повторить скачивание' : file ? 'Скачать и заменить' : many ? 'Скачать эту серию' : 'Скачать серию'
  return (
    <Card>
      <CardHead
        icon={<Download />}
        title={file ? 'Скачать другой перевод' : 'Скачать серию'}
        hint={file ? 'Серия скачается заново вместе с субтитрами выбранного перевода и заменит файл на диске.' : 'Выберите перевод: сабы скачаются вместе с серией. Свои субтитры делаются из звука серии, поэтому её сначала нужно скачать.'}
      />
      {file && (
        <Notice tone="ok" icon={<Check />}>
          Серия уже на диске{fileName ? <>: <span className="break-all font-medium">{fileName}</span></> : null}
        </Notice>
      )}
      {trs.isLoading && <div className="space-y-2" aria-label="Загружаю список переводов"><div className="sk h-9 w-2/3 rounded-lg" /><div className="sk h-14 rounded-lg" /><div className="sk h-14 rounded-lg" /></div>}
      {present.length > 0 && !busy && (
        <div role="group" aria-label="Тип перевода" className="flex flex-wrap gap-1 self-start rounded-lg bg-muted p-1">
          {present.map((t) => (
            <button
              key={t} type="button" aria-pressed={t === active} onClick={() => m.pickType(t)}
              className={cn('h-8 rounded-md px-3 text-xs font-semibold transition-colors', t === active ? 'bg-primary text-primary-foreground shadow-sm' : 'text-muted-foreground hover:bg-foreground/5 hover:text-foreground')}
            >{A365_TYPE_LABEL[t]}</button>
          ))}
        </div>
      )}
      {trList.length > 0 && !busy && (
        <div role="radiogroup" aria-label="Какой перевод скачать" className="scroll-thin flex max-h-80 flex-col gap-2 overflow-y-auto p-0.5 pr-1.5">
          {trList.map((t) => {
            const on = best?.id === t.id
            return (
              <label key={t.id} className={cn('flex cursor-pointer items-center gap-3 rounded-lg border px-3.5 py-3 transition-colors focus-within:ring-2 focus-within:ring-ring', on ? 'border-primary bg-primary/10' : 'border-border hover:bg-foreground/5')}>
                <input type="radio" name="a365-tr" className="sr-only" checked={on} onChange={() => m.choose(t)} />
                <span aria-hidden className={cn('grid size-4 shrink-0 place-items-center rounded-full border-2', on ? 'border-primary' : 'border-muted-foreground/50')}>{on && <span className="size-2 rounded-full bg-primary" />}</span>
                <span className="min-w-0 flex-1">
                  <span className="block truncate text-sm font-semibold" title={t.authors || undefined}>{t.authors || A365_TYPE_LABEL[t.type]}</span>
                  <span className="block text-xs text-muted-foreground">{A365_TYPE_LABEL[t.type]}{t.lang ? ` · ${t.lang}` : ''}</span>
                </span>
                {t.height > 0 && <span className={cn('shrink-0 rounded-md px-2 py-0.5 text-[11px] font-semibold', on ? 'bg-primary text-primary-foreground' : 'bg-muted text-muted-foreground')}>{t.height}p</span>}
              </label>
            )
          })}
        </div>
      )}
      {batchLeft && !busy && (
        <label className="flex cursor-pointer items-center gap-2 text-xs text-muted-foreground">
          <input type="checkbox" className="size-4 accent-primary" checked={forAll} onChange={(e) => setForAll(e.target.checked)} />
          Выбор действует на все выбранные серии (тот же тип и автор)
        </label>
      )}
      {best && isDub(best.type) && <Notice tone="warn" icon={<AlertTriangle />}>У серии нет оригинальной озвучки, только русская: распознавание японской речи даст мусор.</Notice>}
      {trs.isFetched && !trList.length && <Notice tone="err" icon={<AlertTriangle />}>У этой серии нет ни одного перевода на сайте.</Notice>}
      {failedDl && <Notice tone="err" icon={<AlertTriangle />}>{failedDl.error ?? 'Скачивание не удалось'}</Notice>}
      {busy ? (
        <div className="space-y-2 rounded-lg bg-muted/60 px-3.5 py-3">
          <div className="flex items-center gap-2 text-sm"><Loader2 className="size-4 animate-spin text-primary" /><span>Скачиваю{job?.totalBytes ? ` · ${mb(job.doneBytes)} из ${mb(job.totalBytes)}` : ''}</span></div>
          <Bar percent={job?.progress != null ? job.progress * 100 : null} />
        </div>
      ) : (
        <div className="flex flex-col gap-2 sm:flex-row">
          <Button variant={batchLeft ? 'secondary' : 'default'} className="h-10 flex-1 px-5" disabled={!best || starting} onClick={m.download}><Download />{label}</Button>
          {batchLeft && <Button className="h-10 flex-1 px-5" disabled={starting} onClick={() => void m.downloadAll()}><Download />Скачать все ({todo.length})</Button>}
        </div>
      )}
      {file && job?.state === 'done' && job.subs && (
        <Notice tone={job.subs === 'failed' ? 'err' : job.subs === 'saved' ? 'ok' : 'warn'}>
          {job.subs === 'failed' ? `Субтитры сайта не загрузились${job.subsNote ? `: ${job.subsNote}` : ''}` : SUBS_NOTE[job.subs] ?? ''}
        </Notice>
      )}
    </Card>
  )
}

/* ───────────── Субтитры ───────────── */

type StepState = 'done' | 'todo' | 'busy' | 'locked'

function Steps({ rows }: { rows: { state: StepState; icon: ReactNode; title: string; note: string }[] }) {
  return (
    <ol className="divide-y divide-border overflow-hidden rounded-lg border border-border bg-background/40">
      {rows.map((r) => (
        <li key={r.title} className="flex items-center gap-3 px-3.5 py-3">
          <span className={cn('grid size-7 shrink-0 place-items-center rounded-full border-2 [&_svg]:size-3.5', r.state === 'done' ? 'border-primary bg-primary text-primary-foreground' : r.state === 'busy' ? 'border-primary text-primary' : 'border-border text-muted-foreground')}>
            {r.state === 'done' ? <Check strokeWidth={3} /> : r.state === 'busy' ? <Loader2 className="animate-spin" /> : r.icon}
          </span>
          <span className={cn('min-w-0 flex-1 text-sm font-medium', r.state === 'locked' && 'text-muted-foreground')}>{r.title}</span>
          <span className={cn('shrink-0 text-xs', r.state === 'done' ? 'font-medium text-success' : 'text-muted-foreground')}>{r.note}</span>
        </li>
      ))}
    </ol>
  )
}

function JobStatus({ job }: { job: Job }) {
  return (
    <div className="space-y-2 rounded-lg bg-muted/60 px-3.5 py-3">
      <div className="flex items-center gap-2 text-sm">
        <Loader2 className="size-4 animate-spin text-primary" />
        <span>{job.status === 'queued' ? 'В очереди' : job.stage ? stageRu[job.stage] ?? 'Работаю' : 'Работаю'}</span>
      </div>
      {job.status !== 'queued' && <Bar percent={job.progress} />}
    </div>
  )
}

function SubsCard({ file, onClose }: { file: string | undefined; onClose: () => void }) {
  return (
    <Card>
      <CardHead icon={<Languages />} title="Субтитры" hint="Оригинал распознаётся из звука серии, русский перевод делается с него." />
      {file ? <SubsOpen file={file} onClose={onClose} /> : (
        <>
          <div className="opacity-60" aria-label="Субтитры (нужна скачанная серия)">
            <Steps rows={[
              { state: 'locked', icon: <Download />, title: 'Серия на диске', note: 'нет' },
              { state: 'locked', icon: <Mic />, title: 'Оригинал (распознанная речь)', note: 'нет' },
              { state: 'locked', icon: <Languages />, title: 'Русский перевод', note: 'нет' },
            ]} />
          </div>
          <Notice tone="info" icon={<Download />}>Субтитры делаются из звука серии: сначала скачайте её в блоке «Источник».</Notice>
          <div className="flex items-center gap-3 rounded-lg border border-dashed border-border px-3.5 py-3 opacity-60" aria-disabled>
            <PenLine className="size-4 shrink-0 text-muted-foreground" />
            <span className="min-w-0 flex-1"><span className="block text-sm font-semibold">Сгенерировать всё</span><span className="block text-xs text-muted-foreground">Кнопка и пошаговый мастер откроются, когда серия будет на диске</span></span>
          </div>
        </>
      )}
    </Card>
  )
}

/** Серия на диске: открываем файл как видео приложения, дальше работаем с ним. */
function SubsOpen({ file, onClose }: { file: string; onClose: () => void }) {
  const opened = useQuery({ queryKey: ['a365', 'local', file], queryFn: () => api.openFile(file), staleTime: 5 * 60_000, retry: 0 })
  const video: VideoItem | undefined = opened.data?.video
  if (opened.isError) return <Notice tone="err" icon={<AlertTriangle />}>Не удалось открыть скачанный файл: {opened.error instanceof Error ? opened.error.message : 'ошибка'}</Notice>
  if (!video) return <div className="space-y-2" aria-label="Открываю файл серии"><div className="sk h-36 rounded-lg" /><div className="sk h-10 rounded-lg" /></div>
  return <SubsReady video={video} folder={dirOf(file)} onClose={onClose} />
}

function SubsReady({ video, folder, onClose }: { video: VideoItem; folder: string; onClose: () => void }) {
  const st = useGenSteps(video, folder)
  const { hasSource, ruKind, job, failed, enqueue, recognize, translate, stageJob, srcLangs, from, picked, setPicked, status } = st
  const recogBusy = stageJob === 'orig', trBusy = stageJob === 'tr'
  const busy = !!job || enqueue.isPending
  const fromTag = from ? from.toUpperCase() : ''
  return (
    <>
      {status.isError && <Notice tone="err" icon={<AlertTriangle />}>Не удалось получить состояние субтитров: {status.error instanceof Error ? status.error.message : 'ошибка'}</Notice>}
      <Steps rows={[
        { state: 'done', icon: <Download />, title: 'Серия на диске', note: 'есть' },
        { state: hasSource ? 'done' : recogBusy ? 'busy' : 'todo', icon: <Mic />, title: 'Оригинал (субтитры)', note: hasSource ? srcLangs.map((l) => l.toUpperCase()).join(' · ') || 'есть' : recogBusy ? 'идёт' : 'нет' },
        { state: ruKind ? 'done' : trBusy ? 'busy' : 'todo', icon: <Languages />, title: 'Русский перевод', note: ruKind === 'external' ? 'скачанный с сайта' : ruKind ? 'перевод приложения' : trBusy ? 'идёт' : 'нет' },
      ]} />
      {job && <JobStatus job={job} />}
      {failed && !job && <Notice tone="err" icon={<AlertTriangle />}>{failed.error ?? 'Задача не удалась'}</Notice>}
      {hasSource && srcLangs.length > 1 && !job && (
        <div className="flex flex-wrap items-center gap-2 text-xs text-muted-foreground">
          <span>Переводить с:</span>
          <div role="group" aria-label="Язык, с которого переводить" className="flex gap-1 rounded-lg bg-muted p-1">
            {srcLangs.map((l) => (
              <button key={l} type="button" aria-pressed={l === from} onClick={() => setPicked(l)}
                className={cn('h-7 rounded-md px-2.5 text-xs font-semibold transition-colors', l === from ? 'bg-primary text-primary-foreground shadow-sm' : 'text-muted-foreground hover:bg-foreground/5 hover:text-foreground')}>{l.toUpperCase()}</button>
            ))}
          </div>
        </div>
      )}
      <div className="flex flex-col gap-2 sm:flex-row">
        {!hasSource && <Button className="h-10 flex-1 px-5" disabled={busy} onClick={recognize}><Mic />Создать субтитры</Button>}
        {hasSource && !ruKind && <Button className="h-10 flex-1 px-5" disabled={busy} onClick={translate}><Languages />Перевести {fromTag} на русский</Button>}
        {hasSource && !!ruKind && <Button className="h-10 flex-1 px-5" onClick={onClose}><Check />Готово</Button>}
        {hasSource && !!ruKind && <Button variant="secondary" className="h-10 flex-1 px-5" disabled={busy} onClick={translate}><Languages />{ruKind === 'external' ? `Заменить своим переводом (${fromTag})` : `Перевести ${fromTag} заново`}</Button>}
      </div>
      {recogBusy && <p className="text-xs text-muted-foreground">Распознавание идёт локально и может занять несколько минут.</p>}
      {hasSource && !ruKind && !job && <p className="text-xs text-muted-foreground">Перевод делается с готовых субтитров{picked ? '' : ' серии'}: распознавать речь заново не нужно.</p>}
      <GenerateAll video={video} folder={folder} st={st} busy={busy} />
    </>
  )
}

/* ───────────── «Сгенерировать всё» и пошаговый мастер ───────────── */

/**
 * Один блок вместо прежнего «Расширенно…». В режиме «Авто (API)» это кнопка «Сгенерировать всё / Перегенерировать всё»:
 * нет субтитров оригинала: распознаёт речь и переводит; есть (скачанные с сайта или распознанные): переводит их, дальше ИИ правит перевод по API.
 * В режиме «Ручной» кнопка сразу открывает пошаговый мастер (оригинал, глоссарий, перевод, правка через свой чат).
 */
function GenerateAll({ video, folder, st, busy }: { video: VideoItem; folder: string; st: ReturnType<typeof useGenSteps>; busy: boolean }) {
  const qc = useQueryClient()
  const save = useSaveSettings()
  const aiReady = useQuery({ queryKey: ['refineStatus'], queryFn: () => api.refineStatus() })
  const subsQ = useQuery({
    queryKey: ['subs', video.id], queryFn: () => api.listSubtitles(video.id), initialData: video.subtitles,
    refetchInterval: (q) => { const r = q.state.data?.find((x) => x.lang === 'ru')?.refine; return r && (r.state === 'pending' || r.state === 'running') ? 2500 : false },
  })
  const [wizard, setWizard] = useState(false)
  const mode: SubMode = st.settings?.subMode ?? 'manual'
  const { hasSource, ruKind, from } = st
  const refine = (subsQ.data ?? video.subtitles).find((x) => x.lang === 'ru')?.refine
  const again = !!ruKind

  const setMode = (v: SubMode) => {
    if (v === 'auto' && !aiReady.data?.ready) { toast('Для режима «Авто» нужен профиль ИИ с ключом: добавьте его в Настройки → ИИ-улучшение', 'warn', 4000); return }
    void save({ subMode: v })
  }
  const closeWizard = () => { setWizard(false); void qc.invalidateQueries({ queryKey: ['subs', video.id] }); void qc.invalidateQueries({ queryKey: ['animeStatus', folder] }) }
  const plan = from ? `Переведу готовые субтитры (${from.toUpperCase()}) на русский` : 'Распознаю речь серии и переведу на русский'

  return (
    <div className="flex flex-col gap-3 rounded-lg border border-border bg-muted/30 p-3.5">
      <div className="flex flex-wrap items-center gap-x-3 gap-y-2">
        <Sparkles className="size-4 shrink-0 text-primary" />
        <span className="min-w-0 flex-1 text-sm font-semibold">{again ? 'Перегенерировать всё' : 'Сгенерировать всё'}</span>
        <div role="radiogroup" aria-label="Режим" className="flex gap-1 rounded-lg bg-muted p-1">
          {([['manual', 'Ручной'], ['auto', 'Авто (API)']] as const).map(([v, label]) => (
            <button key={v} type="button" role="radio" aria-checked={mode === v} onClick={() => setMode(v)}
              className={cn('h-8 rounded-md px-3 text-xs font-semibold transition-colors', mode === v ? 'bg-primary text-primary-foreground shadow-sm' : 'text-muted-foreground hover:bg-foreground/5 hover:text-foreground')}>{label}</button>
          ))}
        </div>
      </div>
      <p className="text-xs leading-snug text-muted-foreground">
        {mode === 'auto'
          ? `${plan}, затем ИИ по API разберёт серию и поправит текст (имена, «ты/вы», род).`
          : 'Пошагово: оригинал, глоссарий, перевод, правка. DeepL переводит, глоссарий и правку вы делаете в своём чате.'}
      </p>
      {mode === 'auto' && aiReady.data && !aiReady.data.ready && <Notice tone="warn" icon={<AlertTriangle />}>Нет профиля ИИ с ключом: добавьте его в Настройки → ИИ-улучшение.</Notice>}
      {mode === 'auto'
        ? <Button className="h-10 px-5" disabled={busy} onClick={st.generateAll}><Sparkles />{again ? 'Перегенерировать всё' : 'Сгенерировать всё'}</Button>
        : <Button className="h-10 px-5" onClick={() => setWizard(true)}><PenLine />Открыть пошаговый мастер</Button>}
      {mode === 'auto' && refine && <div className="frame-scope [&_.p-refine]:p-0"><RefineBadge videoId={video.id} lang="ru" info={refine} /></div>}
      {mode === 'auto' && (
        <button type="button" onClick={() => setWizard(true)} className="self-start rounded-md px-1 text-xs text-muted-foreground underline underline-offset-4 transition-colors hover:text-foreground">
          Пошаговый мастер: глоссарий, правка, пометка происхождения перевода…
        </button>
      )}
      {!hasSource && mode === 'manual' && <p className="text-xs text-muted-foreground">Мастер начнёт с распознавания речи: готовых субтитров у серии нет.</p>}
      {wizard && <SubsWizard path={folder} video={video} onClose={closeWizard} />}
    </div>
  )
}
