import { useMemo, useState } from 'react'
import { Trash2 } from 'lucide-react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { api, useSettings, type AiModel, type AiProfile } from '@/api'
import { toast } from '@/lib/toast'
import { Dropdown, type Option } from '../ui'
import { block, note, row, type SectionDef } from '../schema'
import { errMsg, useSaveSettings } from '../save'
import { SegText } from '../ui'
import { GemHelp } from '../GemHelp'

const PRESETS: { id: string; label: string; provider: 'openai' | 'gemini'; baseUrl: string; model: string; hint: string }[] = [
  { id: 'openrouter', label: 'OpenRouter', provider: 'openai', baseUrl: 'https://openrouter.ai/api/v1', model: 'google/gemini-2.5-flash',
    hint: 'Модель в формате автор/модель (список на openrouter.ai/models). Не ставьте auto: стиль будет плавать от пачки к пачке. Модели с :free режут лимитами.' },
  { id: 'groq', label: 'Groq', provider: 'openai', baseUrl: 'https://api.groq.com/openai/v1', model: '',
    hint: 'Бесплатные лимиты Groq небольшие: пачки могут упираться в 429, тогда остаётся машинный перевод.' },
  { id: 'ollama', label: 'Ollama (локально)', provider: 'openai', baseUrl: 'http://localhost:11434/v1', model: '',
    hint: 'Локальная модель без ключа: впишите любой текст в поле ключа. Качество русского зависит от модели.' },
  { id: 'gemini', label: 'Gemini', provider: 'gemini', baseUrl: '', model: 'gemini-2.5-flash',
    hint: 'Ключ из Google AI Studio. Адрес API не нужен.' },
]

const fmtCtx = (n?: number) => (n ? (n >= 1_000_000 ? `${+(n / 1_000_000).toFixed(1)}M` : `${Math.round(n / 1000)}K`) : '')
const fmtUsd = (v: number) => (v >= 10 ? v.toFixed(0) : v.toFixed(2))
const fmtPrice = (m: AiModel) => (m.promptPrice == null || m.completionPrice == null ? ''
  : m.promptPrice === 0 && m.completionPrice === 0 ? 'бесплатно' : `$${fmtUsd(m.promptPrice)} / $${fmtUsd(m.completionPrice)} за 1M`)

/** Список моделей провайдера с поиском и сортировкой: цена «вход / выход» за 1M токенов, контекст — чтобы сравнивать модели при подборе. */
function ModelPicker({ models, current, onPick }: { models: AiModel[]; current: string; onPick: (name: string) => void }) {
  const [q, setQ] = useState('')
  const [sort, setSort] = useState<'name' | 'price'>('name')
  const shown = useMemo(() => {
    const t = q.trim().toLowerCase()
    const list = models.filter((m) => !t || m.name.toLowerCase().includes(t) || m.displayName.toLowerCase().includes(t))
    if (sort === 'price') list.sort((a, b) => (a.completionPrice ?? Infinity) - (b.completionPrice ?? Infinity) || a.name.localeCompare(b.name))
    return list.slice(0, 200)
  }, [models, q, sort])
  return (
    <div className="tr-edit">
      <div className="row">
        <input className="input" style={{ flex: 1 }} placeholder={`Поиск среди ${models.length} моделей: claude, gemini, deepseek…`} value={q} onChange={(e) => setQ(e.target.value)} />
        <select className="input" value={sort} onChange={(e) => setSort(e.target.value as 'name' | 'price')} aria-label="Сортировка">
          <option value="name">По названию</option><option value="price">Сначала дешёвые</option></select>
      </div>
      <div className="list" style={{ maxHeight: 260, overflowY: 'auto' }}>
        {shown.map((m) => (
          <button key={m.name} type="button" className="tr-item" style={{ textAlign: 'left', width: '100%', cursor: 'pointer', outline: m.name === current ? '2px solid var(--accent, currentColor)' : undefined }}
            onClick={() => onPick(m.name)}>
            <div className="row"><b>{m.name}</b><span className="sp" />{m.name === current && <span className="badge ok">выбрана</span>}</div>
            <div className="sub">{[m.displayName !== m.name ? m.displayName : '', fmtCtx(m.context) && `контекст ${fmtCtx(m.context)}`, fmtPrice(m)].filter(Boolean).join(' · ')}</div>
          </button>))}
        {!shown.length && <div className="sub">Ничего не найдено</div>}
      </div>
      {models.length > shown.length && !q && <div className="sub">Показаны первые {shown.length}: уточни поиск.</div>}
    </div>)
}

const EMPTY = { name: '', provider: 'openai' as 'openai' | 'gemini', baseUrl: '', model: '', apiKey: '' }

/** Профили ИИ: ключ уходит на бэкенд, там хранится зашифрованным; назад приходит только маска «…abcd». */
function ProfilesBlock() {
  const qc = useQueryClient()
  const { data: profiles = [], isLoading } = useQuery({ queryKey: ['aiProfiles'], queryFn: () => api.getAiProfiles() })
  const [f, setF] = useState(EMPTY)
  const [preset, setPreset] = useState('')
  const [busy, setBusy] = useState(false)
  const [res, setRes] = useState<{ ok: boolean; text: string } | null>(null)
  const [formModels, setFormModels] = useState<AiModel[] | null>(null)      // список для формы «Добавить профиль»
  const [editing, setEditing] = useState<{ name: string; models: AiModel[] } | null>(null)   // выбор модели у готового профиля
  const [loadingList, setLoadingList] = useState('')
  const set = (p: Partial<typeof f>) => { setF((x) => ({ ...x, ...p })); setRes(null); if ('baseUrl' in p || 'apiKey' in p || 'provider' in p) setFormModels(null) }
  const pick = (id: string) => {
    setPreset(id)
    const p = PRESETS.find((x) => x.id === id)
    if (p) set({ provider: p.provider, baseUrl: p.baseUrl, model: p.model, name: f.name || p.label })
  }
  const hint = PRESETS.find((x) => x.id === preset)?.hint
  const done = (list: AiProfile[]) => { qc.setQueryData(['aiProfiles'], list); void qc.invalidateQueries({ queryKey: ['aiReady'] }) }
  const ready = !!f.name.trim() && !!f.apiKey.trim() && !!f.model.trim() && (f.provider === 'gemini' || !!f.baseUrl.trim())

  const add = async () => {
    setBusy(true)
    try { done(await api.addAiProfile(f)); setF(EMPTY); setPreset(''); setRes(null); toast('Профиль добавлен', 'ok') }
    catch (e) { toast(`Не добавилось: ${errMsg(e)}`, 'error') }
    setBusy(false)
  }
  const test = async () => {
    setBusy(true); setRes(null)
    try { const r = await api.testAiProfile(f); setRes({ ok: r.ok, text: r.ok ? 'Модель отвечает' : (r.error ?? 'Не отвечает') }) }
    catch (e) { setRes({ ok: false, text: errMsg(e) }) }
    setBusy(false)
  }
  const loadForm = async () => {
    setLoadingList('form')
    try {
      const r = await api.listAiModels(f)
      if (r.ok) setFormModels(r.models); else toast(`Список не загрузился: ${r.error ?? 'ошибка'}`, 'error')
    } catch (e) { toast(`Список не загрузился: ${errMsg(e)}`, 'error') }
    setLoadingList('')
  }
  const toggleEdit = async (name: string) => {
    if (editing?.name === name) { setEditing(null); return }
    setLoadingList(name)
    try {
      const r = await api.listAiModels({ name })          // ключ берётся у сохранённого профиля, наружу не отдаётся
      if (r.ok) setEditing({ name, models: r.models }); else toast(`Список не загрузился: ${r.error ?? 'ошибка'}`, 'error')
    } catch (e) { toast(`Список не загрузился: ${errMsg(e)}`, 'error') }
    setLoadingList('')
  }
  const changeModel = async (name: string, model: string) => {
    try { done(await api.setAiProfileModel(name, model)); setEditing(null); toast(`Модель профиля «${name}»: ${model}`, 'ok') }
    catch (e) { toast(`Не сменилось: ${errMsg(e)}`, 'error') }
  }
  const del = async (name: string) => {
    if (!window.confirm(`Удалить профиль «${name}»?`)) return
    try { done(await api.removeAiProfile(name)) } catch (e) { toast(`Не удалилось: ${errMsg(e)}`, 'error') }
  }

  return (
    <>
      <div className="sc-block">
        {isLoading ? <div className="sub">Загрузка…</div>
          : !profiles.length ? <div className="sub">Профилей нет. Без профиля с ключом улучшение молча пропускается. Добавьте первый ниже.</div>
          : <div className="list">{profiles.map((p, i) => (
            <div key={p.name} className="tr-item">
              <div className="row">
                <span className="tr-num">{i + 1}</span><b>{p.name}</b><span className="badge">{p.provider === 'gemini' ? 'Gemini' : 'OpenAI-совместимый'}</span>
                <span className={`badge ${p.keyOk ? 'ok' : 'err'}`}>{p.keyOk ? 'ключ есть' : 'нет ключа'}</span>
                <span className="sub">{p.model || 'модель не задана'}{p.apiKeyHint ? ` · ${p.apiKeyHint}` : ''}</span><span className="sp" />
                {p.provider === 'openai' && <button className="btn" disabled={!!loadingList} onClick={() => void toggleEdit(p.name)}>{loadingList === p.name ? 'Загрузка…' : editing?.name === p.name ? 'Закрыть' : 'Сменить модель'}</button>}
                <button className="icon-btn danger" title="Удалить" aria-label={`Удалить ${p.name}`} onClick={() => void del(p.name)}><Trash2 size={16} /></button>
              </div>
              {p.baseUrl && <div className="sub" style={{ marginTop: 4 }}>{p.baseUrl}</div>}
              {editing?.name === p.name && <ModelPicker models={editing.models} current={p.model} onPick={(m) => void changeModel(p.name, m)} />}
            </div>))}</div>}
      </div>
      <div className="sc-block">
        <div className="sc-label">Добавить профиль</div>
        <div className="tr-edit">
          <label><span className="sub">Шаблон</span>
            <select className="input" value={preset} onChange={(e) => pick(e.target.value)}>
              <option value="">Свой вариант</option>
              {PRESETS.map((p) => <option key={p.id} value={p.id}>{p.label}</option>)}
            </select></label>
          <div className="row">
            <label style={{ flex: 1, flexDirection: 'column', alignItems: 'stretch' }}><span className="sub">Название</span>
              <input className="input" placeholder="например, router" value={f.name} onChange={(e) => set({ name: e.target.value })} /></label>
            <label style={{ flexDirection: 'column', alignItems: 'stretch' }}><span className="sub">Тип</span>
              <select className="input" value={f.provider} onChange={(e) => set({ provider: e.target.value as 'openai' | 'gemini' })}>
                <option value="openai">OpenAI-совместимый</option><option value="gemini">Gemini</option></select></label>
          </div>
          {f.provider === 'openai' && <label><span className="sub">Адрес API</span>
            <input className="input" placeholder="https://…/v1" value={f.baseUrl} onChange={(e) => set({ baseUrl: e.target.value })} /></label>}
          <label><span className="sub">Модель (конкретная, не auto)</span>
            <input className="input" placeholder="например, google/gemini-2.5-flash" value={f.model} onChange={(e) => set({ model: e.target.value })} /></label>
          {f.provider === 'openai' && <div className="row">
            <button className="btn" disabled={!!loadingList || !f.apiKey.trim() || !f.baseUrl.trim()} onClick={() => void loadForm()}>{loadingList === 'form' ? 'Загрузка…' : formModels ? 'Обновить список моделей' : 'Загрузить список моделей'}</button>
            <span className="sub">{f.apiKey.trim() ? 'Список придёт от провайдера, там же цены и контекст' : 'Сначала впишите API-ключ'}</span></div>}
          {formModels && <ModelPicker models={formModels} current={f.model} onPick={(m) => set({ model: m })} />}
          <label><span className="sub">API-ключ</span>
            <input className="input" type="password" autoComplete="off" placeholder="Ключ хранится на этом компьютере в зашифрованном виде" value={f.apiKey} onChange={(e) => set({ apiKey: e.target.value })} /></label>
          {hint && <div className="sub">{hint}</div>}
          {res && <div className={`badge ${res.ok ? 'ok' : 'err'}`}>{res.text}</div>}
          <div className="row"><span className="sp" />
            <button className="btn" disabled={busy || !f.apiKey.trim() || !f.model.trim()} onClick={() => void test()}>{busy ? 'Проверка…' : 'Проверить'}</button>
            <button className="btn primary" disabled={busy || !ready} onClick={() => void add()}>Добавить</button></div>
        </div>
      </div>
    </>)
}

export function useAiSection(): SectionDef {
  const { data: s } = useSettings()
  const save = useSaveSettings()
  const { data: profiles = [] } = useQuery({ queryKey: ['aiProfiles'], queryFn: () => api.getAiProfiles() })
  const opts: Option<string>[] = [{ value: '', label: 'Первый по порядку' }, ...profiles.map((p) => ({ value: p.name, label: p.name }))]
  return {
    id: 'ai', label: 'ИИ-улучшение', desc: 'Режим перевода и фоновая редактура машинного перевода моделью: имена, ты/вы, кальки',
    cards: [
      { key: 'refine', title: 'Улучшение перевода', items: [
        row({ key: 'sub-mode', title: 'Режим перевода субтитров', keywords: 'ии ai ручной авто режим редактура нейросеть gemini api чат',
          desc: 'Ручной: DeepL переводит, глоссарий и финальную правку вы делаете в своём чате (Gemini) через окно «Субтитры серии». Авто: после перевода ИИ по API сам разбирает серию и правит текст в фоне (нужен профиль с ключом и баланс). Машинная версия сохраняется, в панели субтитров есть «откатить»',
          off: !s, control: <SegText value={s?.subMode ?? 'manual'} options={[{ value: 'manual', label: 'Ручной' }, { value: 'auto', label: 'Авто (API)' }]} onChange={(v) => void save({ subMode: v })} /> }),
        row({ key: 'refine-profile', title: 'Профиль ИИ', desc: 'Какой профиль использовать. Лучше с конкретной моделью, а не auto: иначе стиль плавает от пачки к пачке', keywords: 'модель роутер ключ',
          off: !s || s.subMode !== 'auto', control: <Dropdown value={s?.refineProfile ?? ''} options={opts} onChange={(v) => void save({ refineProfile: v })} /> }),
        row({ key: 'songs-mode', title: 'Песни в субтитрах', keywords: 'опенинг эндинг караоке песня текст оп эд',
          desc: 'Опенинги, эндинги и строки в ♪…♪ в ASS: оставлять на языке оригинала или переводить (стиль «… English»)',
          off: !s, control: <Dropdown value={s?.songsMode ?? 'keep'} options={[{ value: 'keep', label: 'Не переводить' }, { value: 'translate', label: 'Переводить' }] as Option<string>[]}
            onChange={(v) => void save({ songsMode: v as 'keep' | 'translate' })} /> }),
        note('refine-note', 'Работает для ASS и SRT. Тайминги, теги и караоке не меняются, при любом сбое остаётся машинный текст.'),
      ] },
      { key: 'gemini', title: 'Инструкция для Gemini (ручной режим)', items: [
        note('gem-note', 'Один раз вставьте в свой Gem или в форму «Навыки» в Gemini: чат будет отвечать на запросы приложения (глоссарий и финальная правка) строго JSON.'),
        block('gem-help', 'gemini gem навык инструкция чат ручной промпт', <GemHelp />),
      ] },
      { key: 'profiles', title: 'Профили и ключи', items: [
        block('ai-profiles', 'профили ключи api openai gemini groq роутер модель добавить', <ProfilesBlock />),
      ] },
    ],
  }
}
