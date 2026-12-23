import { useSettings } from '@/api'
import { Dropdown, type Option } from '../ui'
import { note, row, type SectionDef } from '../schema'
import { useSaveSettings } from '../save'

const SIZES: Option<string>[] = [
  { value: '70', label: 'Мелкий' }, { value: '84', label: 'Небольшой' }, { value: '104', label: 'Обычный' },
  { value: '124', label: 'Крупный' }, { value: '150', label: 'Очень крупный' },
]
const MARGINS: Option<string>[] = [
  { value: '30', label: 'У самого низа' }, { value: '48', label: 'Обычный' }, { value: '80', label: 'Выше' }, { value: '120', label: 'Ещё выше' }, { value: '170', label: 'Максимально выше' },
]
// значение из файла настроек, которого нет в списке (правили руками), показываем как есть
const withCurrent = (opts: Option<string>[], v: number | undefined) => (v === undefined || opts.some((o) => o.value === String(v)) ? opts : [...opts, { value: String(v), label: String(v) }])

export function useSubtitlesSection(): SectionDef {
  const { data: s } = useSettings()
  const save = useSaveSettings()
  return {
    id: 'subtitles', label: 'Субтитры', desc: 'Вид субтитров, которые создаёт приложение',
    cards: [
      { key: 'look', title: 'Вид', items: [
        row({ key: 'sub-size', title: 'Размер текста', desc: 'Для субтитров, созданных приложением. Применяется сразу ко всем сериям, файлы пересоздавать не нужно. Быстро подстроить можно прямо в плеере клавишами + и −',
          keywords: 'шрифт размер крупнее мельче', off: !s,
          control: <Dropdown value={String(s?.subSize ?? 104)} options={withCurrent(SIZES, s?.subSize)} onChange={(v) => void save({ subSize: Number(v) })} /> }),
        row({ key: 'sub-margin', title: 'Отступ снизу', desc: 'Насколько высоко над нижним краем стоят реплики', keywords: 'положение расположение позиция выше ниже', off: !s,
          control: <Dropdown value={String(s?.subMarginV ?? 48)} options={withCurrent(MARGINS, s?.subMarginV)} onChange={(v) => void save({ subMarginV: Number(v) })} /> }),
        row({ key: 'sub-format', title: 'Формат новых переводов', desc: 'ASS: со стилем, размер и положение из этого раздела. SRT: простой текст, как раньше',
          keywords: 'ass srt формат', off: !s,
          control: <Dropdown value={s?.subFormat ?? 'ass'} options={[{ value: 'ass', label: 'ASS (со стилем)' }, { value: 'srt', label: 'SRT (простой текст)' }] as Option<string>[]}
            onChange={(v) => void save({ subFormat: v as 'ass' | 'srt' })} /> }),
        note('sub-note', 'Субтитры из чужих .ass файлов (с караоке, надписями, своими стилями) не меняются: настройки касаются только файлов, созданных приложением.'),
      ] },
    ],
  }
}
