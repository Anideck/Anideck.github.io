import { useState } from 'react'
import { Search, X } from 'lucide-react'
import { cn } from '../cn'
import { filterSections, row, type SectionDef } from './schema'
import { useAiSection } from './sections/AiSection'
import { useAppSection } from './sections/AppSection'
import { useControlSection } from './sections/ControlSection'
import { usePlaybackSection } from './sections/PlaybackSection'
import { useSourcesSection } from './sections/SourcesSection'
import { useSpeechSection } from './sections/SpeechSection'
import { useSubtitlesSection } from './sections/SubtitlesSection'
import { useTranslationSection } from './sections/TranslationSection'
import { Card } from './ui'

/** Вкладки: Приложение · Воспроизведение · Источники и аккаунты · Управление · Распознавание речи · Перевод. */
const TABS: { id: string; label: string; sections: string[] }[] = [
  { id: 'app', label: 'Приложение', sections: ['app'] },
  { id: 'playback', label: 'Воспроизведение', sections: ['playback'] },
  { id: 'sources', label: 'Источники и аккаунты', sections: ['sources'] },
  { id: 'keys', label: 'Управление', sections: ['deskkeys', 'control'] },
  { id: 'asr', label: 'Распознавание речи', sections: ['speech'] },
  { id: 'tr', label: 'Перевод', sections: ['subtitles', 'translation', 'ai'] },
]

const Kbd = ({ children }: { children: string }) => <kbd className="rounded border border-border bg-secondary px-1.5 py-0.5 font-mono text-[11px] text-muted-foreground">{children}</kbd>

/** Горячие клавиши самого десктопа (клавиши плеера настраиваются в карточках ниже). */
const deskKeys = (): SectionDef => ({
  id: 'deskkeys', label: 'Десктоп', desc: 'Вкладки и поиск',
  cards: [{ key: 'desk', title: 'Десктоп', items: [
    row({ key: 'k', title: 'Быстрый поиск', keywords: 'найти тайтл', control: <Kbd>Ctrl + K</Kbd> }),
    row({ key: 't', title: 'Новая вкладка', control: <Kbd>Ctrl + T</Kbd> }),
    row({ key: 'w', title: 'Закрыть вкладку', control: <Kbd>Ctrl + W</Kbd> }),
    row({ key: 'tab', title: 'Переключить вкладку', desc: 'С Shift: в обратную сторону', control: <Kbd>Ctrl + Tab</Kbd> }),
    row({ key: 'comma', title: 'Настройки', control: <Kbd>Ctrl + ,</Kbd> }),
  ] }],
})

/** Страница «Настройки» внутри десктопа: слева вкладки, справа карточки. Поиск ищет по всем разделам сразу. Всё сохраняется сразу. */
export function SettingsPage() {
  // Хуки разделов вызываются всегда и в одном порядке (правило хуков), показывается только нужное.
  const sections = [deskKeys(), useAppSection(), usePlaybackSection(), useSourcesSection(), useControlSection(), useSpeechSection(), useSubtitlesSection(), useTranslationSection(), useAiSection()]
  const [tab, setTab] = useState(TABS[0]!.id)
  const [q, setQ] = useState('')
  const searching = q.trim().length > 0
  const cur = TABS.find((t) => t.id === tab) ?? TABS[0]!
  const pool = searching ? sections : cur.sections.map((id) => sections.find((s) => s.id === id)).filter((s): s is SectionDef => !!s)
  const visible = filterSections(pool, q)

  return (
    <div className="ds flex h-full">
      <nav aria-label="Разделы настроек" className="w-56 shrink-0 border-r border-border p-3">
        <h2 className="px-3 pb-3 pt-2 text-lg font-semibold">Настройки</h2>
        {TABS.map((t) => (
          <button key={t.id} type="button" aria-current={!searching && t.id === tab ? 'page' : undefined} onClick={() => { setQ(''); setTab(t.id) }}
            className={cn('mb-0.5 block w-full rounded-md px-3 py-2 text-left text-sm transition', !searching && t.id === tab ? 'bg-secondary text-foreground' : 'text-muted-foreground hover:bg-secondary/60 hover:text-foreground')}>{t.label}</button>))}
      </nav>
      <div className="scroll-thin min-w-0 flex-1 overflow-y-auto">
        <div className="px-8 py-6">
          <label className="mb-6 flex h-9 items-center gap-2 rounded-md border border-border bg-input px-3 text-sm focus-within:border-ring">
            <Search size={15} className="shrink-0 text-muted-foreground" />
            <input aria-label="Найти настройку" placeholder="Найти настройку" autoComplete="off" value={q} onChange={(e) => setQ(e.target.value)}
              onKeyDown={(e) => { if (e.key === 'Escape' && q) { e.stopPropagation(); setQ('') } }} className="min-w-0 flex-1 bg-transparent outline-none placeholder:text-muted-foreground" />
            {q && <button type="button" aria-label="Очистить" onClick={() => setQ('')} className="text-muted-foreground hover:text-foreground"><X size={14} /></button>}
          </label>
          {visible.map((s) => (
            <div key={s.id} id={`sg-${s.id}`} className="mb-4">
              {(searching || cur.sections.length > 1) && <div className="mb-3 mt-4 text-sm font-semibold">{s.label}<span className="ml-2 text-xs font-normal text-muted-foreground">{s.desc}</span></div>}
              {s.cards.map((c) => <Card key={c.key} title={c.title} aside={c.aside} items={c.items} />)}
            </div>))}
          {!visible.length && <div className="py-10 text-center text-sm text-muted-foreground">Ничего не найдено по «{q}». <button type="button" className="underline" onClick={() => setQ('')}>Сбросить поиск</button></div>}
        </div>
      </div>
    </div>)
}
