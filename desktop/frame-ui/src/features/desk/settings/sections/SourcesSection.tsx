import { useQuery, useQueryClient } from '@tanstack/react-query'
import { a365 } from '@/features/anime365/a365api'
import { setPrefs, usePrefs } from '@/lib/prefs'
import { toast } from '@/lib/toast'
import { shiki } from '../../api'
import { useShikiStatus } from '../../hooks'
import { useDesk } from '../../store'
import { Button } from '../../ui/button'
import { note, row, type SectionDef } from '../schema'
import { errMsg, savedToast } from '../save'
import { SegText, type Option } from '../ui'

const SOURCES: Option<'anime365' | 'free'>[] = [{ value: 'anime365', label: 'Anime365' }, { value: 'free', label: 'Бесплатные источники' }]
const STUDIOS: Option<'auto' | 'aniliberty' | 'animevost' | 'animeon' | 'mikai' | 'unimay'>[] = [{ value: 'auto', label: 'Авто' }, { value: 'aniliberty', label: 'AniLiberty' }, { value: 'animevost', label: 'AnimeVost' }, { value: 'animeon', label: 'AnimeON (UA)' }, { value: 'mikai', label: 'Mikai (UA)' }, { value: 'unimay', label: 'Unimay (UA)' }]

/** Вкладка «Источники и аккаунты»: откуда брать видео, студия по умолчанию и статус входа в Anime365 и Shikimori. */
export function useSourcesSection(): SectionDef {
  const p = usePrefs()
  const qc = useQueryClient()
  const { setConnectOpen, setA365LoginOpen } = useDesk()
  const sh = useShikiStatus().data
  const a3 = useQuery({ queryKey: ['a365', 'status'], queryFn: a365.status, retry: false }).data

  const logoutA365 = async () => {
    try { await a365.logout(); await qc.invalidateQueries({ queryKey: ['a365'] }); await qc.invalidateQueries({ queryKey: ['desk'] }); toast('Вы вышли из Anime365', 'ok') }
    catch (e) { toast(`Не удалось выйти: ${errMsg(e)}`, 'error') }
  }
  const logoutShiki = async () => {
    try { await shiki.logout(); await qc.invalidateQueries({ queryKey: ['shiki'] }); toast('Вы вышли из Shikimori', 'ok') }
    catch (e) { toast(`Не удалось выйти: ${errMsg(e)}`, 'error') }
  }
  const shConnected = !!sh && sh.mode !== 'none'
  const shDesc = !sh ? 'Проверяем…' : sh.mode === 'oauth' ? `${sh.nickname ?? 'Аккаунт'}: чтение и запись списков` : sh.mode === 'nick' ? `${sh.nickname ?? 'Ник'}: только чтение списков` : 'Не подключён'

  return {
    id: 'sources', label: 'Источники и аккаунты', desc: 'Откуда брать видео и под какими аккаунтами вы вошли',
    cards: [
      { key: 'source', title: 'Источник видео', items: [
        row({ key: 'source', title: 'Откуда брать видео', keywords: 'сайт anime365 бесплатные источники',
          control: <SegText value={p.source} options={SOURCES} onChange={(v) => { setPrefs({ source: v }); savedToast() }} /> }),
        row({ key: 'studio', title: 'Студия по умолчанию', desc: 'Только для бесплатных источников', keywords: 'озвучка студия aniliberty animevost анилиберти анимевост', off: p.source !== 'free',
          control: <SegText value={p.freeStudio} options={STUDIOS} onChange={(v) => { setPrefs({ freeStudio: v }); savedToast() }} /> }),
        note('source-note', 'Источник выбирается один раз: есть подписка на Anime365 — оставьте его, нет — включите «Бесплатные источники» (AniLiberty, AnimeVost, AnimeON, Mikai, Unimay), входить никуда не нужно. Карточка тайтла при этом одна и та же, меняются только серии и пара переключателей: в бесплатном режиме над сериями стоит переключатель источников (студия по умолчанию открывается первой), а тип перевода, выбор и скачивание серий и субтитры остаются только у Anime365. Вход в Anime365 на выбор источника не влияет.'),
      ] },
      { key: 'accounts', title: 'Аккаунты', items: [
        row({ key: 'a365', title: 'Anime365', desc: a3 ? (a3.loggedIn ? `Вы вошли (${a3.siteHost})` : 'Вход не выполнен: серии не воспроизводятся') : 'Проверяем…', keywords: 'аккаунт вход выйти логин',
          control: a3?.loggedIn ? <Button variant="outline" size="sm" onClick={() => void logoutA365()}>Выйти</Button> : <Button size="sm" onClick={() => setA365LoginOpen(true)}>Войти</Button> }),
        row({ key: 'shiki', title: 'Shikimori', desc: shDesc, keywords: 'аккаунт вход выйти списки оценки ник',
          control: shConnected ? <Button variant="outline" size="sm" onClick={() => void logoutShiki()}>Выйти</Button> : <Button size="sm" onClick={() => setConnectOpen(true)}>Подключить</Button> }),
      ] },
    ],
  }
}
