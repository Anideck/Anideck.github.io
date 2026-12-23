import { useState } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { GripVertical, Pencil, Trash2 } from 'lucide-react'
import { api, useCheckTranslator, useTranslators, type CheckResult, type TranslatorKind, type TranslatorProfile } from '@/api'
import { toast } from '@/lib/toast'
import { errMsg } from './save'
import { Switch } from './ui'

const statusRu = { unknown: 'Не проверен', ok: 'Работает', error: 'Ошибка', quota: 'Квота исчерпана' } as const

interface KindInfo { label: string; defaultName: string; hint: string; keyLabel: string | null; keyRequired: boolean; url: boolean; ai?: boolean }
const KINDS: Record<TranslatorKind, KindInfo> = {
  deepl: { label: 'DeepL', defaultName: 'DeepL', keyLabel: 'Ключ API', keyRequired: true, url: false,
    hint: 'Лучшее качество. Нужен ключ из личного кабинета DeepL (бесплатный заканчивается на :fx — 500 000 символов в месяц).' },
  google: { label: 'Google (бесплатный)', defaultName: 'Google (бесплатный)', keyLabel: null, keyRequired: false, url: false,
    hint: 'Без ключа. Неофициальная точка: при частых запросах может временно отказать — поэтому годится как запасной.' },
  mymemory: { label: 'MyMemory (бесплатный)', defaultName: 'MyMemory (бесплатный)', keyLabel: 'Email (необязательно)', keyRequired: false, url: false,
    hint: 'Без ключа, дневной лимит небольшой. Если указать email, лимит вырастет.' },
  llm: { label: 'ИИ (OpenRouter и др.)', defaultName: 'ИИ-перевод', keyLabel: null, keyRequired: false, url: false, ai: true,
    hint: 'Переводит серию целиком, с контекстом сцены: держит род, «ты/вы» и имена по общему глоссарию. Ключ и модель берутся из выбранного ИИ-профиля (Настройки → ИИ), модель там можно сменить кнопкой «Сменить модель». Платный, поэтому ставьте первым в списке только если готовы платить за токены; DeepL и бесплатные останутся запасными.' },
  libre: { label: 'LibreTranslate', defaultName: 'LibreTranslate', keyLabel: 'Ключ API (если сервер требует)', keyRequired: false, url: true,
    hint: 'Свой сервер или публичный. Адрес вида http://localhost:5000; без адреса используется libretranslate.com (там нужен ключ).' },
}
const kindList = Object.keys(KINDS) as TranslatorKind[]

/** Выбор ИИ-профиля для переводчика kind=llm: берём профили из «Настройки → ИИ», у которых есть ключ. */
function AiProfilePick({ value, onChange }: { value: string; onChange: (v: string) => void }) {
  const { data: profiles = [] } = useQuery({ queryKey: ['aiProfiles'], queryFn: () => api.getAiProfiles() })
  const ok = profiles.filter((p) => p.keyOk)
  return (
    <label><span className="sub">ИИ-профиль{value && !ok.some((p) => p.name === value) ? ' · выбранного профиля больше нет' : ''}</span>
      <select className="input" value={value} onChange={(e) => onChange(e.target.value)}>
        <option value="">{ok.length ? 'Выберите профиль…' : 'Сначала добавьте профиль с ключом в Настройки → ИИ'}</option>
        {ok.map((p) => <option key={p.name} value={p.name}>{p.name} · {p.model || 'модель не задана'}</option>)}
      </select></label>)
}

/** Форма правки одного переводчика. Ключ в интерфейс не приходит, поэтому пустое поле = «не менять». */
function EditForm({ t, onDone }: { t: TranslatorProfile; onDone: (changed: boolean) => void }) {
  const info = KINDS[t.kind]
  const [name, setName] = useState(t.name)
  const [key, setKey] = useState('')
  const [url, setUrl] = useState(t.baseUrl ?? '')
  const [clear, setClear] = useState(false)
  const [aiProfile, setAiProfile] = useState(t.aiProfile ?? '')
  const [busy, setBusy] = useState(false)
  const save = async () => {
    const patch: { name?: string; apiKey?: string; baseUrl?: string; aiProfile?: string } = {}
    if (name.trim() && name.trim() !== t.name) patch.name = name.trim()
    if (clear) patch.apiKey = ''
    else if (key.trim()) patch.apiKey = key.trim()
    if (info.url && url.trim() !== (t.baseUrl ?? '')) patch.baseUrl = url.trim()
    if (info.ai && aiProfile !== (t.aiProfile ?? '')) patch.aiProfile = aiProfile
    if (!Object.keys(patch).length) { onDone(false); return }
    setBusy(true)
    try { await api.updateTranslator(t.id, patch); toast('Сохранено', 'ok'); onDone(true) }
    catch (e) { toast(`Не удалось сохранить: ${errMsg(e)}`, 'error') }
    finally { setBusy(false) }
  }
  return (
    <div className="tr-edit">
      <label><span className="sub">Название</span><input className="input" value={name} onChange={(e) => setName(e.target.value)} /></label>
      {info.keyLabel && <label><span className="sub">{info.keyLabel}{t.hasKey && !clear ? ` · сейчас ${t.keyMask}` : ''}</span>
        <input className="input" type="password" autoComplete="off" disabled={clear} value={key} onChange={(e) => setKey(e.target.value)}
          placeholder={t.hasKey ? 'Оставьте пустым, чтобы не менять' : 'Вставьте ключ'} /></label>}
      {info.ai && <AiProfilePick value={aiProfile} onChange={setAiProfile} />}
      {info.url && <label><span className="sub">Адрес сервера</span><input className="input" value={url} onChange={(e) => setUrl(e.target.value)} placeholder="http://localhost:5000" /></label>}
      <div className="row">
        {info.keyLabel && t.hasKey && <label className="row sub"><input type="checkbox" checked={clear} onChange={(e) => setClear(e.target.checked)} />Стереть ключ</label>}
        <span className="sp" />
        <button className="btn" disabled={busy} onClick={() => onDone(false)}>Отмена</button>
        <button className="btn primary" disabled={busy || !name.trim()} onClick={() => void save()}>{busy ? 'Сохранение…' : 'Сохранить'}</button>
      </div>
    </div>)
}

/** Список переводчиков (перетаскивание = приоритет), правка и добавление. Живёт внутри карточки раздела «Перевод». */
export function TranslatorsBlock() {
  const { data, isLoading, isError, error, refetch } = useTranslators()
  const qc = useQueryClient()
  const check = useCheckTranslator()
  const [res, setRes] = useState<Record<string, CheckResult>>({})
  const [drag, setDrag] = useState<number | null>(null)
  const [editing, setEditing] = useState<string | null>(null)
  const [kind, setKind] = useState<TranslatorKind>('deepl'); const [name, setName] = useState(''); const [key, setKey] = useState(''); const [url, setUrl] = useState(''); const [aiProfile, setAiProfile] = useState('')
  const info = KINDS[kind]
  const reload = () => void qc.invalidateQueries({ queryKey: ['translators'] })
  const act = async (fn: () => Promise<unknown>, fail: string) => {
    try { await fn(); reload() } catch (e) { toast(`${fail}: ${errMsg(e)}`, 'error') }
  }
  const run = async (id: string) => {
    try { setRes((r) => ({ ...r, [id]: { ok: false, latencyMs: null, sample: null, error: null, quota: null } })); const r = await check.mutateAsync(id); setRes((x) => ({ ...x, [id]: r })) }
    catch (e) { setRes((x) => ({ ...x, [id]: { ok: false, latencyMs: null, sample: null, error: errMsg(e), quota: null } })) }
  }
  const add = () => act(async () => {
    await api.addTranslator({ kind, name: name.trim() || info.defaultName, apiKey: key.trim() || undefined, baseUrl: url.trim() || undefined, aiProfile: info.ai ? aiProfile || undefined : undefined })
    setName(''); setKey(''); setUrl(''); setAiProfile('')
  }, 'Не удалось добавить')

  return (<>
    <div className="sc-block">
      {isLoading ? <div className="sub">Загрузка…</div>
        : isError ? <div className="row"><span className="badge err">{errMsg(error)}</span><button className="btn" onClick={() => void refetch()}>Повторить</button></div>
        : !data?.length ? <div className="sub">Переводчиков нет. Добавьте первого ниже.</div> :
        <div className="list">{data.map((t, i) => { const r = res[t.id]; const pending = r && !r.ok && !r.error && check.isPending && check.variables === t.id; return (
          <div key={t.id} className={`tr-item${t.enabled ? '' : ' off'}`} draggable={editing !== t.id} onDragStart={() => setDrag(i)} onDragOver={(e) => e.preventDefault()}
            onDrop={() => { if (drag !== null && drag !== i) { const ids = data.map((x) => x.id); ids.splice(i, 0, ids.splice(drag, 1)[0]!); void act(() => api.reorderTranslators(ids), 'Не удалось изменить порядок') } setDrag(null) }}>
            <div className="row">
              <GripVertical size={16} className="tr-grip" aria-label="Перетащить, чтобы изменить приоритет" />
              <span className="tr-num">{i + 1}</span><b>{t.name}</b><span className="badge">{KINDS[t.kind].label}</span>
              <span className={`badge ${t.status === 'ok' ? 'ok' : t.status === 'unknown' ? '' : t.status === 'quota' ? 'warn' : 'err'}`}>{statusRu[t.status]}</span>
              <span className="sub">{KINDS[t.kind].ai ? (t.aiProfile ? `профиль: ${t.aiProfile}` : 'профиль не выбран') : t.keyMask ?? (KINDS[t.kind].keyRequired ? 'ключ не указан' : 'без ключа')}</span><span className="sp" />
              <Switch label={`Включить ${t.name}`} checked={t.enabled} onChange={(v) => void act(() => api.updateTranslator(t.id, { enabled: v }), 'Не удалось переключить')} />
              <button className="btn" disabled={pending} onClick={() => void run(t.id)}>{pending ? 'Проверка…' : 'Проверить'}</button>
              <button className="icon-btn" title="Изменить" onClick={() => setEditing(editing === t.id ? null : t.id)}><Pencil size={16} /></button>
              <button className="icon-btn danger" title="Удалить" onClick={() => { if (window.confirm(`Удалить переводчика «${t.name}»?`)) void act(() => api.removeTranslator(t.id), 'Не удалось удалить') }}><Trash2 size={16} /></button>
            </div>
            {t.kind === 'llm' && !t.aiProfile && <div className="sub" style={{ marginTop: 6 }}>Без ИИ-профиля переводчик пропускается. Нажмите ✎ и выберите профиль.</div>}
            {t.kind === 'deepl' && !t.hasKey && <div className="sub" style={{ marginTop: 6 }}>Без ключа DeepL пропускается. Нажмите ✎ и вставьте ключ — он включится сам.</div>}
            {t.quota && <div style={{ marginTop: 8 }}><div className="bar"><i style={{ width: `${Math.min(100, (t.quota.used / t.quota.limit) * 100)}%` }} /></div><div className="sub">{t.quota.used.toLocaleString('ru')} из {t.quota.limit.toLocaleString('ru')} символов</div></div>}
            {t.lastError && !r && <div className="badge err" style={{ marginTop: 6 }}>{t.lastError}</div>}
            {r && (r.ok || r.error) && <div className={`badge ${r.ok ? 'ok' : 'err'}`} style={{ marginTop: 6 }}>{r.ok ? `${r.sample?.from} → ${r.sample?.to} · ${r.latencyMs} мс` : r.error}</div>}
            {editing === t.id && <EditForm t={t} onDone={(changed) => { setEditing(null); if (changed) reload() }} />}
          </div>)})}</div>}
    </div>
    <div className="sc-block">
      <div className="sc-label">Добавить переводчика</div>
      <div className="tr-edit">
        <div className="row">
          <select className="input" value={kind} onChange={(e) => setKind(e.target.value as TranslatorKind)}>{kindList.map((k) => <option key={k} value={k}>{KINDS[k].label}</option>)}</select>
          <input className="input" style={{ flex: 1 }} placeholder={`Название (по умолчанию: ${info.defaultName})`} value={name} onChange={(e) => setName(e.target.value)} />
        </div>
        {info.keyLabel && <input className="input" type="password" autoComplete="off" placeholder={info.keyLabel} value={key} onChange={(e) => setKey(e.target.value)} />}
        {info.url && <input className="input" placeholder="Адрес сервера, например http://localhost:5000" value={url} onChange={(e) => setUrl(e.target.value)} />}
        {info.ai && <AiProfilePick value={aiProfile} onChange={setAiProfile} />}
        <div className="sub">{info.hint}</div>
        <div className="row"><span className="sp" /><button className="btn primary" disabled={(info.keyRequired && !key.trim()) || (!!info.ai && !aiProfile)} onClick={() => void add()}>Добавить</button></div>
      </div>
    </div>
  </>)
}
