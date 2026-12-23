import { useQuery, useQueryClient } from '@tanstack/react-query'
import { setPrefs, usePrefs, type Prefs, type ThemePref } from '@/lib/prefs'
import { toast } from '@/lib/toast'
import { checkNow, describe, useUpdateState } from '@/lib/updates'
import { sys } from '../../api'
import { Button } from '../../ui/button'
import { AdvancedBlock } from '../AdvancedBlock'
import { ContinueStatusesEditor } from '../ContinueStatusesEditor'
import { ListOrderEditor } from '../ListOrderEditor'
import { block, note, row, type SectionDef } from '../schema'
import { errMsg, savedToast } from '../save'
import { SegText, Switch, type Option } from '../ui'

const THEMES: Option<ThemePref>[] = [{ value: 'light', label: 'Светлая' }, { value: 'dark', label: 'Тёмная' }, { value: 'system', label: 'Как в системе' }]

const START: Option<Prefs['startPage']>[] = [{ value: 'home', label: 'Главная' }, { value: 'catalog', label: 'Каталог' }, { value: 'lists', label: 'Мои списки' }, { value: 'history', label: 'История' }]
/** Ключи кэша react-query, которые «Очистить кэш» сбрасывает вместе с кэшами бэкенда. */
const CACHED = new Set(['shiki', 'a365', 'desk'])

export function useAppSection(): SectionDef {
  const p = usePrefs()
  const set = (patch: Partial<Prefs>) => { setPrefs(patch); savedToast() }
  const qc = useQueryClient()
  const upd = useUpdateState()
  const busyUpd = upd.phase === 'checking' || upd.phase === 'downloading' || upd.phase === 'installing'
  const version = useQuery({ queryKey: ['app', 'version'], queryFn: sys.version, staleTime: Infinity, retry: false }).data?.version
  const clearCache = async () => {
    try {
      await sys.clearCache()
      const cached = (q: { queryKey: readonly unknown[] }) => CACHED.has(String(q.queryKey[0]))
      qc.removeQueries({ predicate: (q) => cached(q) && q.getObserversCount() === 0 })   // неоткрытое забываем совсем
      await qc.invalidateQueries({ predicate: cached })                                   // открытое грузим заново
      toast('Кэш очищен', 'ok')
    } catch (e) { toast(`Не удалось очистить кэш: ${errMsg(e)}`, 'error') }
  }
  return {
    id: 'app', label: 'Приложение', desc: 'Внешний вид, запуск, обновления, кэш и поведение окна',
    cards: [
      { key: 'look', title: 'Внешний вид', items: [
        row({ key: 'theme', title: 'Тема', desc: 'Светлая, тёмная или как в системе', keywords: 'оформление цвет тёмная темная светлая dark light',
          control: <SegText value={p.theme} options={THEMES} onChange={(v) => set({ theme: v })} /> }),
      ] },
      { key: 'start', title: 'Запуск', items: [
        row({ key: 'start-page', title: 'Начальный экран', keywords: 'открывать при запуске стартовая страница главная каталог списки история',
          desc: 'Раздел, на котором всегда открывается приложение. Открытые вкладки и место, где вы остановились, при перезапуске не запоминаются',
          control: <SegText value={p.startPage} options={START} onChange={(v) => set({ startPage: v })} /> }),
      ] },
      { key: 'continue', title: 'Продолжить просмотр', items: [block('continue-statuses', 'продолжить просмотр главная ряд статусы смотрю пересматриваю отложено в планах брошено что показывать', <ContinueStatusesEditor />)] },
      { key: 'lists', title: 'Мои списки', items: [block('list-order', 'порядок секций категорий списков смотрю в планах просмотрено отложено брошено перетаскивание', <ListOrderEditor />)] },
      { key: 'updates', title: 'Обновления', items: [
        row({ key: 'version', title: 'Версия', desc: upd.installed || version ? describe(upd, version) : 'Не удалось получить версию', keywords: 'обновить проверить новая версия обновление по воздуху',
          control: <Button variant="outline" size="sm" disabled={busyUpd} onClick={() => void checkNow()}>Проверить обновления</Button> }),
        row({ key: 'auto-update', title: 'Проверять обновления при запуске', keywords: 'автообновление автопроверка',
          control: <Switch label="Проверять обновления при запуске" checked={p.autoUpdate} onChange={(v) => set({ autoUpdate: v })} /> }),
        note('update-note', 'Обновление скачивается в фоне и ставится по кнопке «Перезапустить и обновить»: приложение закроется на несколько секунд. Если новая версия не запустится, вернётся прежняя. Папка data (настройки, списки, кэш) не затрагивается.'),
      ] },
      { key: 'privacy', title: 'Анонимная статистика', items: [
        row({ key: 'telemetry', title: 'Отправлять анонимную статистику', keywords: 'телеметрия аналитика данные приватность отправка',
          desc: 'Когда заработает: версия приложения, система и сведения об ошибках без личных данных. Не отправляются названия тайтлов, ссылки, имена, логины и содержимое списков',
          control: <Switch label="Отправлять анонимную статистику" checked={p.telemetry} onChange={(v) => set({ telemetry: v })} /> }),
        note('telemetry-note', 'Сейчас ничего не отправляется, даже при включённом переключателе. По умолчанию выключено.'),
      ] },
      { key: 'cache', title: 'Кэш', items: [
        row({ key: 'clear-cache', title: 'Очистить кэш', keywords: 'кэш сбросить обновить данные каталог списки',
          desc: 'Забывает сохранённые ответы Shikimori (каталог, списки, детали) и ссылки и субтитры Anime365. Данные загрузятся заново. Аккаунты, настройки и позиции просмотра не затрагиваются',
          control: <Button variant="outline" size="sm" onClick={() => void clearCache()}>Очистить</Button> }),
      ] },
      { key: 'advanced', title: 'Дополнительно', items: [block('advanced', 'relay адрес хост shikimori anime365 диагностика дополнительно', <AdvancedBlock />)] },
    ],
  }
}
