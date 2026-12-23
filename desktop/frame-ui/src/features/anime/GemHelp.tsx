import { useState } from 'react'
import { Copy, ScrollText, Wand2 } from 'lucide-react'
import { api, type GemRole } from '@/api'
import { copyText } from '@/lib/clipboard'
import { toast } from '@/lib/toast'

/** Инструкция для Gemini в двух видах: целиком для Gem и тремя полями для формы «Навыки» (название, описание, инструкции). */
export function GemHelp() {
  const [role, setRole] = useState<GemRole | null>(null)
  const [open, setOpen] = useState(false)
  const load = async () => { if (role) return role; const r = await api.getGemRole(); setRole(r); return r }
  const copyGem = async () => {
    try { toast(await copyText((await load()).text) ? 'Инструкция для Gem скопирована' : 'Не удалось скопировать', 'ok') } catch { toast('Не удалось получить инструкцию', 'error') }
  }
  const toggle = async () => { try { await load(); setOpen((o) => !o) } catch { toast('Не удалось получить инструкцию', 'error') } }
  const fields = role ? [
    { key: 'name', label: 'Название', value: role.skill.name, rows: 1 },
    { key: 'description', label: 'Описание', value: role.skill.description, rows: 5 },
    { key: 'instructions', label: 'Инструкции', value: role.skill.instructions, rows: 10 },
  ] : []
  return (
    <div className="gem-help">
      <div className="row">
        <button className="btn" onClick={() => void copyGem()} title="Один раз вставь в настройки своего Gem в Gemini"><ScrollText size={14} /> Для Gem</button>
        <button className="btn" onClick={() => void toggle()} aria-expanded={open} title="Форма «Навыки» в Gemini: три поля отдельно"><Wand2 size={14} /> Для Навыков</button>
      </div>
      {open && <div className="gem-skill">
        {fields.map((f) => (
          <div key={f.key}>
            <div className="row"><span className="sc-label">{f.label}</span><span className="sp" />
              <button className="btn" onClick={() => void copyText(f.value).then((ok) => toast(ok ? `${f.label}: скопировано` : 'Не удалось скопировать', ok ? 'ok' : 'warn', 1500))}><Copy size={13} /> Копировать</button></div>
            <textarea className="input gl-ta" readOnly rows={f.rows} value={f.value} spellCheck={false} />
          </div>))}
      </div>}
    </div>)
}
