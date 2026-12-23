import { useEffect, useState } from 'react'
import { Plus, RotateCcw, X } from 'lucide-react'
import { comboLabel, DEFAULT_HOTKEYS, eventCombo, HOTKEY_ACTIONS, useHotkeys, type HotkeyAction } from '@/lib/hotkeys'
import { setPrefs, usePrefs } from '@/lib/prefs'
import { toast } from '@/lib/toast'
import { row, type CardDef, type SectionDef } from '../schema'
import { savedToast } from '../save'

/** Одно действие: список сочетаний, «+» ждёт нажатия новой комбинации, × убирает, стрелка возвращает умолчание. */
function HotkeyField({ action }: { action: HotkeyAction }) {
  const keys = useHotkeys()
  const { hotkeys } = usePrefs()
  const [listening, setListening] = useState(false)
  const list = keys[action]
  const group = HOTKEY_ACTIONS.find((a) => a.id === action)?.group

  const commit = (next: string[]) => {
    const def = DEFAULT_HOTKEYS[action]
    const same = next.length === def.length && next.every((c, i) => c === def[i])
    const nh = { ...hotkeys }
    if (same) delete nh[action]; else nh[action] = next
    setPrefs({ hotkeys: nh }); savedToast()
  }

  useEffect(() => {
    if (!listening) return
    const down = (e: KeyboardEvent) => {
      e.preventDefault(); e.stopPropagation()
      if (e.repeat) return
      const eatUp = (ev: KeyboardEvent) => { if (ev.code !== e.code) return; ev.preventDefault(); ev.stopPropagation(); removeEventListener('keyup', eatUp, true) }
      if (e.code === 'Escape') { addEventListener('keyup', eatUp, true); setListening(false); return }
      const combo = eventCombo(e)
      if (!combo) return                                   // только модификатор — ждём остальное
      addEventListener('keyup', eatUp, true)               // иначе отпускание Пробела/Enter нажмёт кнопку «+» ещё раз
      setListening(false)
      if (list.includes(combo)) return
      const clash = HOTKEY_ACTIONS.find((a) => a.id !== action && a.group === group && keys[a.id].includes(combo))
      if (clash) { toast(`«${comboLabel(combo)}» уже занято: ${clash.label}`, 'warn'); return }
      commit([...list, combo])
    }
    addEventListener('keydown', down, true)
    return () => removeEventListener('keydown', down, true)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [listening, list, keys, action, hotkeys])

  return (
    <div className="hk-list">
      {list.length === 0 && !listening && <span className="sr-unit">Не назначено</span>}
      {list.map((c) => <span key={c} className="hk">{comboLabel(c)}<button aria-label={`Убрать ${comboLabel(c)}`} onClick={() => commit(list.filter((x) => x !== c))}><X size={10} /></button></span>)}
      <button className={`hk-add${listening ? ' on' : ''}`} title="Добавить сочетание" aria-label="Добавить сочетание" onClick={() => setListening(true)} onBlur={() => setListening(false)}>
        {listening ? 'Нажмите сочетание · Esc — отмена' : <Plus size={13} />}</button>
      {action in hotkeys && <button className="hk-reset" title="Вернуть по умолчанию" aria-label="Вернуть по умолчанию" onClick={() => commit(DEFAULT_HOTKEYS[action])}><RotateCcw size={12} /></button>}
    </div>)
}

export function useControlSection(): SectionDef {
  const p = usePrefs()
  const resetAll = () => { setPrefs({ hotkeys: {} }); savedToast() }

  const keyCards: CardDef[] = (['Плеер', 'Каталог'] as const).map((group) => ({
    key: `hk-${group}`, title: `Горячие клавиши · ${group}`,
    aside: group === 'Плеер' && Object.keys(p.hotkeys).length > 0 ? <button className="btn" onClick={resetAll}><RotateCcw size={13} />Сбросить все</button> : undefined,
    items: HOTKEY_ACTIONS.filter((a) => a.group === group).map((a) => row({ key: a.id, title: a.label, keywords: 'клавиши сочетание горячие hotkey shortcut', control: <HotkeyField action={a.id} /> })),
  }))

  return {
    id: 'control', label: 'Управление', desc: 'Горячие клавиши плеера и каталога',
    cards: [
      ...keyCards,
    ],
  }
}
