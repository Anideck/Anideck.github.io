import { useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { CheckCircle2, XCircle } from 'lucide-react'
import { api, useGpuInfo, useModels, useSettings, type GpuSelftest, type Lang } from '@/api'
import { Dropdown } from '../ui'
import { SOURCE_LANGS } from '@/lib/langs'
import { toast } from '@/lib/toast'
import { note, row, type SectionDef } from '../schema'
import { errMsg, useSaveSettings } from '../save'

const fmtMb = (mb: number) => (mb >= 1000 ? `${(mb / 1000).toFixed(1).replace('.', ',')} ГБ` : `${mb} МБ`)

/** Список моделей Whisper: выбрать можно только скачанную; у загружаемой — полоса прогресса (события model_download обновляют список). */
function ModelList() {
  const { data: models, isLoading, isError, error, refetch } = useModels()
  const { data: s } = useSettings()
  const save = useSaveSettings()
  const qc = useQueryClient()
  const download = async (id: string) => {
    try { await api.downloadModel(id); void qc.invalidateQueries({ queryKey: ['models'] }) }
    catch (e) { toast(`Не удалось начать загрузку: ${errMsg(e)}`, 'error') }
  }
  if (isLoading) return <div className="sc-block sr-unit">Загрузка списка моделей…</div>
  if (isError || !models) return (
    <div className="sc-block"><div className="row"><span className="badge err">Не удалось получить список моделей: {errMsg(error)}</span><span className="sp" />
      <button className="btn" onClick={() => void refetch()}>Повторить</button></div></div>)
  return (
    <div className="sc-block">
      <div className="ml" role="radiogroup" aria-label="Модель распознавания">
        {models.map((m) => {
          const cur = s?.model === m.id
          const loading = m.downloadProgress !== null
          return (
            <div key={m.id} className={`mi${cur ? ' cur' : ''}`}>
              <button className="mi-main" role="radio" aria-checked={cur} disabled={!m.downloaded || !s} title={m.downloaded ? 'Использовать эту модель' : 'Сначала скачайте модель'} onClick={() => { if (!cur) void save({ model: m.id }) }}>
                <span className="mi-dot" />
                <span>
                  <span className="mi-name">{m.label}</span>{m.sizeMb > 0 && <>{' '}<span className="mi-meta">{fmtMb(m.sizeMb)}</span></>}
                  {m.warning && <span className="mi-warn">{m.warning}</span>}
                </span>
              </button>
              <div className="mi-act">
                {loading ? <><div className="bar mi-prog"><i style={{ width: `${m.downloadProgress}%` }} /></div><span className="mi-meta">{Math.round(m.downloadProgress ?? 0)}%</span></>
                  : cur ? <span className="badge ok">Используется</span>
                  : m.downloaded ? <span className="badge">Скачана</span>
                  : <button className="btn" onClick={() => void download(m.id)}>Скачать</button>}
              </div>
            </div>)
        })}
      </div>
    </div>)
}

/** Кнопка «Проверить» + результат короткой тестовой транскрипции (бэкенд делает её несколько секунд). */
function GpuTest() {
  const [state, setState] = useState<'idle' | 'run' | GpuSelftest>('idle')
  const run = async () => {
    setState('run')
    try { setState(await api.runGpuSelftest()) }
    catch (e) { setState({ ok: false, device: 'cpu', computeType: '', seconds: null, error: errMsg(e) }) }
  }
  return (
    <>
      {state !== 'idle' && state !== 'run' && (state.ok
        ? <span className="badge ok"><CheckCircle2 size={12} />{state.device === 'cuda' ? 'GPU' : 'CPU'} · {state.computeType}{state.seconds !== null ? ` · ${state.seconds.toLocaleString('ru')} с` : ''}</span>
        : <span className="badge err" title={state.error ?? undefined}><XCircle size={12} />{state.error ?? 'Не прошла'}</span>)}
      <button className="btn" disabled={state === 'run'} onClick={() => void run()}>{state === 'run' ? 'Проверка…' : 'Проверить'}</button>
    </>)
}

export function useSpeechSection(): SectionDef {
  const { data: s } = useSettings()
  const { data: g, isLoading: gLoading, isError: gError } = useGpuInfo()
  const save = useSaveSettings()
  const vram = g?.vramMb ? ` · ${(g.vramMb / 1024).toFixed(0)} ГБ видеопамяти` : ''
  return {
    id: 'speech', label: 'Распознавание речи', desc: 'Модель Whisper, язык звука и устройство',
    cards: [
      { key: 'model', title: 'Модель', items: [
        { kind: 'block', key: 'models', text: 'модель whisper base small medium large скачать загрузка размер', node: <ModelList /> },
        note('model-note', 'Чем больше модель, тем точнее распознавание и тем больше нужно видеопамяти и времени. Выбрать можно только скачанную модель — у остальных есть кнопка «Скачать». Модели хранятся в папке models рядом с проектом; готовую папку можно просто положить туда как есть: для движка Faster-Whisper-XXL она называется faster-whisper-<модель> (например faster-whisper-kotoba-v1), понимаются и прежние форматы. «Авто» берёт Kotoba для японского (выберите язык «ja») и Turbo для остальных.'),
      ] },
      { key: 'lang', title: 'Язык', items: [
        row({ key: 'source', title: 'Язык речи в видео', desc: '«Авто» — Whisper определит язык сам', keywords: 'звук распознавание источник',
          off: !s,
          control: <Dropdown value={s?.sourceLang ?? 'auto'} options={SOURCE_LANGS} onChange={(v) => void save({ sourceLang: v as Lang })} /> }),
      ] },
      { key: 'device', title: 'Устройство', items: [
        row({ key: 'gpu', title: 'Что считает распознавание', keywords: 'gpu cuda видеокарта процессор cpu nvidia',
          desc: gLoading ? 'Определяю устройство…' : gError || !g ? 'Не удалось определить устройство' : g.available ? `${g.name ?? 'Видеокарта'}${vram}` : 'Видеокарта не найдена — распознавание на процессоре',
          control: g ? <span className={`badge${g.device === 'cuda' ? ' ok' : ''}`}>{g.device === 'cuda' ? 'GPU' : 'CPU'} · {g.computeType}</span> : <span className="sr-unit">—</span> }),
        ...(g?.note ? [note('gpu-note', g.note)] : []),
        row({ key: 'gpu-test', title: 'Проверка устройства', desc: 'Короткая тестовая транскрипция — занимает несколько секунд', keywords: 'selftest проверить gpu', control: <GpuTest /> }),
      ] },
    ],
  }
}
