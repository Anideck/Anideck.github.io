import { useSettings, type Lang } from '@/api'
import { Dropdown, type Option } from '../ui'
import { SOURCE_LANGS } from '@/lib/langs'
import { block, note, row, type SectionDef } from '../schema'
import { useSaveSettings } from '../save'
import { Switch } from '../ui'
import { TranslatorsBlock } from '../TranslatorsPanel'

export function useTranslationSection(): SectionDef {
  const { data: s } = useSettings()
  const save = useSaveSettings()
  const targets: Option<string>[] = SOURCE_LANGS.filter((l) => l.value !== 'auto')
  if (s && s.targetLang === null) targets.unshift({ value: 'none', label: 'Не выбран' })
  return {
    id: 'translation', label: 'Перевод', desc: 'Перевод субтитров после распознавания и сервисы-переводчики',
    cards: [
      { key: 'after', title: 'Перевод субтитров', items: [
        row({ key: 'translate-after', title: 'Переводить после распознавания', desc: 'Готовые субтитры сразу переводятся на выбранный язык', keywords: 'автоперевод',
          off: !s, control: <Switch label="Переводить после распознавания" checked={s?.translateAfter ?? false} onChange={(v) => void save({ translateAfter: v })} /> }),
        row({ key: 'target', title: 'Язык перевода', desc: 'На какой язык переводить субтитры', keywords: 'целевой',
          off: !s || !s.translateAfter,
          control: <Dropdown value={s?.targetLang ?? 'none'} options={targets} onChange={(v) => { if (v !== 'none') void save({ targetLang: v as Lang }) }} /> }),
      ] },
      { key: 'translators', title: 'Переводчики', items: [
        note('translators-note', 'Порядок в списке — приоритет автоперебора. Перетащите, чтобы изменить.'),
        block('translators', 'переводчики deepl google mymemory libre ключ api квота проверить добавить приоритет', <TranslatorsBlock />),
      ] },
    ],
  }
}
