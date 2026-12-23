import { useState } from 'react'
import { useSettings } from '@/api'
import { A365_TYPES, loadWantedType, saveWantedType, type A365Type } from '@/features/anime365/a365api'
import { SOURCE_LANGS } from '@/lib/langs'
import { setPrefs, usePrefs } from '@/lib/prefs'
import { block, note, row, type SectionDef } from '../schema'
import { savedToast, useSaveSettings } from '../save'
import { Chips, Dropdown, SegText, Slider, Switch, type Option } from '../ui'

const TYPE_LABEL: Record<A365Type, string> = {
  voice_ru: 'Русская озвучка', sub_ru: 'Русские субтитры', voice_ua: 'Украинская озвучка', sub_ua: 'Украинские субтитры',
  voice_en: 'Английская озвучка', sub_en: 'Английские субтитры', sub_jp: 'Японские субтитры', raw: 'RAW (оригинал)',
}
const TYPES: Option<A365Type>[] = A365_TYPES.map((t) => ({ value: t, label: TYPE_LABEL[t] }))
const QUALITY: Option<string>[] = [{ value: '0', label: 'Авто' }, { value: '1080', label: '1080p' }, { value: '720', label: '720p' }, { value: '480', label: '480p' }, { value: '360', label: '360p' }]
const SCALE_MIN = 80, SCALE_MAX = 160

/** Вкладка «Воспроизведение»: перевод и качество серий Anime365, размер субтитров, автопереход, дорожки по умолчанию. */
export function usePlaybackSection(): SectionDef {
  const p = usePrefs()
  const { data: s } = useSettings()
  const save = useSaveSettings()
  const [type, setTypeState] = useState<A365Type>(loadWantedType)   // общий выбор; тайтл с собственным выбором на карточке его не меняет
  const setType = (t: A365Type) => { saveWantedType(t); setTypeState(t); savedToast() }
  const langs: Option<string>[] = SOURCE_LANGS.filter((l) => l.value !== 'auto').map((l) => ({ value: l.value, label: l.label }))
  const subOptions: Option<string>[] = [{ value: 'auto', label: 'Авто' }, { value: 'off', label: 'Выключены' }, ...langs]
  const quality = QUALITY.some((o) => o.value === String(p.a365Height)) ? QUALITY : [...QUALITY, { value: String(p.a365Height), label: `${p.a365Height}p` }]
  return {
    id: 'playback', label: 'Воспроизведение', desc: 'Перевод, качество, субтитры и автопереход',
    cards: [
      { key: 'a365', title: 'Перевод и качество', items: [
        block('a365type', 'тип перевода по умолчанию озвучка субтитры русская украинская английская японская raw anime365',
          <div><div className="text-sm">Тип перевода по умолчанию</div>
            <div className="mb-3 mt-0.5 text-[11px] leading-snug text-muted-foreground">Какой перевод выбирать по умолчанию и по какому типу приходят уведомления о новых сериях. На карточке тайтла можно выбрать другой тип только для него: эта настройка и другие тайтлы от этого не меняются. Если нужного перевода у серии нет, берётся ближайший (озвучка ↔ субтитры, затем RAW)</div>
            <Chips value={type} options={TYPES} onChange={setType} label="Тип перевода по умолчанию" /></div>),
        row({ key: 'quality', title: 'Качество', desc: '«Авто» — лучшее из доступных. Иначе выбирается не выше указанного. Меняется и в плеере', keywords: 'разрешение 1080 720 480 360 высота видео',
          control: <SegText value={String(p.a365Height)} options={quality} onChange={(v) => { setPrefs({ a365Height: Number(v) }); savedToast() }} /> }),
      ] },
      { key: 'subs', title: 'Субтитры', items: [
        row({ key: 'sub-scale', title: 'Размер субтитров', desc: 'Размер по умолчанию для всего приложения: серии, локальные видео. В плеере размер можно подстроить (кнопки или + и −), но это запомнится только для этого сериала и перевода, настройка здесь не меняется. YouTube настраивается отдельно в плеере', keywords: 'масштаб шрифт крупнее мельче множитель',
          control: <Slider label="Размер субтитров" value={p.subScale} min={SCALE_MIN} max={SCALE_MAX} step={10} format={(v) => `${(v / 100).toFixed(1)}×`} onChange={(v) => { setPrefs({ subScale: v }); savedToast() }} /> }),
        row({ key: 'sublang', title: 'Субтитры по умолчанию', keywords: 'язык саб дорожка',
          desc: '«Авто» — по запасному языку ниже. Выбор дорожки в плеере обновляет это значение',
          control: <Dropdown value={p.subLang === '' ? 'auto' : p.subLang} options={subOptions} onChange={(v) => { setPrefs({ subLang: v === 'auto' ? '' : v }); savedToast() }} /> }),
        row({ key: 'sublang-fallback', title: 'Запасной язык субтитров', keywords: 'язык саб',
          desc: 'Какие субтитры включать при «Авто» или когда у видео нет выбранного языка',
          off: p.subLang === 'off' || !s,
          control: <Dropdown value={s?.preferredSubLang ?? 'ru'} options={langs} onChange={(v) => void save({ preferredSubLang: v })} /> }),
      ] },
      { key: 'flow', title: 'Ход просмотра', items: [
        row({ key: 'autonext', title: 'Автопереход на следующую серию', keywords: 'следующее серия дальше плейлист автовоспроизведение автоплей autoplay next',
          desc: 'Когда серия или видео закончились, плеер сам включает следующую. В папках: в том порядке, как они показаны в каталоге',
          control: <Switch label="Автопереход на следующую серию" checked={p.autoNext} onChange={(v) => { setPrefs({ autoNext: v }); savedToast() }} /> }),
        row({ key: 'ruaudio', title: 'Русская озвучка по умолчанию', keywords: 'звук дорожка дубляж русский язык озвучка аудио перевод',
          desc: 'Если у видео есть русская звуковая дорожка, включать её сразу. На YouTube без задержки; у файлов дорожка готовится в фоне: сначала играет оригинал, потом звук переключится. Дорожка, выбранная в плеере, главнее',
          control: <Switch label="Русская озвучка по умолчанию" checked={p.preferRuAudio} onChange={(v) => { setPrefs({ preferRuAudio: v }); savedToast() }} /> }),
        note('flow-note', 'Здесь собрано всё про просмотр. Горячие клавиши плеера — во вкладке «Управление».'),
      ] },
    ],
  }
}
