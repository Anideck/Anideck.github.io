import { useEffect, useMemo, useRef, useState, useLayoutEffect } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Download, Check, ChevronDown, ChevronLeft, ChevronRight, Film, ListChecks, MoreHorizontal, Play, Plus, Star, Subtitles, Trash2 } from 'lucide-react'
import {
  a365, A365Error, A365_TYPE_LABEL, bestFor, clearTitleType, saveTitleType, titleTypeOf, typesPresent,
  type A365EpisodeProgress, type A365Type,
} from '../anime365/a365api'
import { useAnime, useDeleteRate, useRates, useSetRate, useShikiStatus } from './hooks'
import { useWatchToggle } from './watchToggle'
import { useEpisodes, warmEpisodeTranslations, loadTranslationsForDownload } from './episodesLoader'
import { episodesToVerify, tileTranslation } from './episodesPlan'
import { DlBadge } from './DlBadge'
import { useEpisodeDownloads, useFreeDownloads } from './downloads'
import { DownloadDialog, enqueue, type DlRequest } from './offline/DownloadDialog'
import { useLibrary, useOnline } from './offline/hooks'
import { OfflineTitle } from './offline/OfflineTitle'
import { askDelete } from './offline/confirm'
import { LOW_SPACE } from './offline/api'
import { toast } from '@/lib/toast'
import { shikiAccess } from './shikiAccess'
import { freeWatchedCount } from '../free/watchedRules'
import { LaunchOverlay, useLaunch, useTrailerLaunch } from './launch'
import { mainTrailer, warmTrailer } from './trailer'
import { FreeSourceSwitch } from '../free/FreeSourceSwitch'
import { FREE_WATCHED_EVENT, readFreeWatched, sourceLabel, writeFreeWatched } from '../free/freeApi'
import { useFreePanel } from '../free/useFreePanel'
import { usePrefs } from '@/lib/prefs'
import { countdown, episodeRanges, LIST_KEYS, LIST_LABEL, listOf, augmentProgress, resumeIndex, heroWatch, latestOf, STATUS_LABEL } from './rules'
import { shikiWatchedBy } from './queue'
import { seenCount } from './cardLabel'
import { TabIdCtx, useDesk } from './store'
import { BackButton } from './BackButton'
import { ErrorNote, PosterArt, useListAction } from './Poster'
import { Dialog, DialogContent, DialogDescription, DialogTitle } from './ui/dialog'
import { Button } from './ui/button'
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuSeparator, DropdownMenuTrigger } from './ui/dropdown-menu'
import { cn } from './cn'
import { useContext } from 'react'
import type { GenTarget } from '../anime/SubsGen'


const RANGE_SIZE = 24   // серий в одном диапазоне ленты (тот же размер, что у episodeRanges по умолчанию)

export function TitlePage({ id }: { id: number }) {
  const tabId = useContext(TabIdCtx)
  const { open, rename, play, setConnectOpen, setA365LoginOpen } = useDesk()
  const qc = useQueryClient()
  const detail = useAnime(id)
  const d = detail.data
  const ratesQ = useRates()
  const { byAnime } = ratesQ
  const shikiSt = useShikiStatus().data
  const canWrite = !!shikiSt?.canWrite
  const access = shikiAccess(shikiSt)
  const ratesComplete = !ratesQ.isLoading && !ratesQ.partial          // список оценок загружен целиком (иначе «нет записи» может значить «ещё не догрузили»)
  const setRate = useSetRate()
  const freeMode = usePrefs().source === 'free'     // один источник на всё приложение (Настройки → Источники): интерфейс карточки один и тот же, меняются только серии и несколько переключателей; второй набор не грузится и не показывается
  const delRate = useDeleteRate()
  const setList = useListAction()
  const rate = byAnime.get(id)
  useEffect(() => { if (d) rename(tabId, d.title) }, [d?.title]) // eslint-disable-line react-hooks/exhaustive-deps
  useEffect(() => { if (d) warmTrailer(qc, d.videos) }, [d?.id]) // eslint-disable-line react-hooks/exhaustive-deps   // основной трейлер прогреваем в фоне: клик открывает плеер без ожидания
  const T = useTrailerLaunch(play, d?.title ?? '')
  // бесплатные источники: один хук на страницу (его снимок нужен и списку серий, и главной кнопке)
  const [localW, setLocalW] = useState(() => readFreeWatched(id))     // отметки просмотра на этом компьютере: работают и без входа в Shikimori
  useEffect(() => {
    setLocalW(readFreeWatched(id))
    const on = () => setLocalW(readFreeWatched(id))                   // серию досмотрели в плеере поверх карточки
    window.addEventListener(FREE_WATCHED_EVENT, on)
    return () => window.removeEventListener(FREE_WATCHED_EVENT, on)
  }, [id])
  const fp = useFreePanel({ title: d ? { id, names: [d.title, d.jp].filter(Boolean), year: d.year, episodes: d.episodes, aired: d.aired } : null, name: d?.title ?? '', poster: d?.poster || d?.posterPreview || '', watchedEps: freeWatchedCount({ access, complete: ratesComplete, rateEpisodes: rate?.episodes, local: localW }), play }, freeMode)

  // ── серии из Anime365 (по MAL id) ──
  const malId = freeMode ? 0 : d?.malId ?? 0     // malId <= 0: серии Anime365 не грузятся (в режиме «бесплатные» они не нужны)
  // Серии и переводы: из дискового кэша сразу, иначе по этапам (список серий → переводы ближайшей серии → все переводы), см. episodesLoader.ts
  const ep = useEpisodes(malId, () => (rate ? shikiWatchedBy(rate) : null))
  const { series, eps, by } = ep
  const sid = series?.id ?? 0
  const progQ = useQuery({ queryKey: ['a365', 'progress', sid], queryFn: () => a365.progress(sid), enabled: sid > 0, staleTime: 0, retry: false })
  // Тип перевода привязан к тайтлу: выбор на карточке запоминается только для него и не трогает общую настройку (а с ней уведомления и другие тайтлы)
  const prefsAll = usePrefs()
  const wanted: A365Type = titleTypeOf(prefsAll, id)
  const ownType = !!prefsAll.a365TypeBy?.[String(id)]
  const globalType = titleTypeOf({ a365Type: prefsAll.a365Type }, null)
  const prog: Record<string, A365EpisodeProgress> = progQ.data?.episodes ?? {}
  const present = useMemo(() => typesPresent(by), [by])
  const playable = useMemo(() => eps.filter((e) => bestFor(by[String(e.id)], wanted)), [eps, by, wanted])
  // Пока переводы известны не все, серия без записи о переводе не «без перевода», а «ещё не знаем»: перевод спросим при клике.
  const untried = (e: (typeof eps)[number]) => !by[String(e.id)] && !ep.trKnown
  const pool = useMemo(() => (ep.trKnown ? playable : eps.filter((e) => !by[String(e.id)] || bestFor(by[String(e.id)], wanted))), [ep.trKnown, playable, eps, by, wanted])
  // Тайтл есть в списке Shikimori: следующая серия идёт от его отметки, офлайн-история её не перебивает
  const shikiBy = rate ? shikiWatchedBy(rate) : 0
  const aug = useMemo(() => augmentProgress(eps, prog, shikiBy, !!rate), [eps, prog, shikiBy, rate]) // eslint-disable-line react-hooks/exhaustive-deps
  const isWatched = (e: (typeof eps)[number]) => !!aug[String(e.id)]?.watched   // плитки и «следующая серия» считаются одинаково: тайтл в списке Shikimori, значит по его отметке
  const ri = useMemo(() => resumeIndex(pool, aug), [pool, aug])
  const nextEp = pool[ri]
  const hasPos = !!nextEp && (prog[String(nextEp.id)]?.positionSec ?? 0) >= 1 && !aug[String(nextEp.id)]?.watched
  const allWatched = pool.length > 0 && pool.every((e) => isWatched(e))
  const hero = heroWatch({ nextEp: nextEp ?? null, resume: !!nextEp && (hasPos || !!aug[String(nextEp.id)]?.positionSec), anyWatched: pool.some((e) => isWatched(e)), allWatched, lastNumber: latestOf(pool), ongoing: d?.status === 'ongoing', aired: d?.aired ?? 0, nextAtIso: d?.nextEpisodeAt ?? null })
  const launchEp = hero.last ? pool[pool.length - 1] : nextEp   // «ждём серию»: открываем последнюю, а не первую
  const [range, setRange] = useState<number | null>(null)
  const fEps = freeMode ? fp.current?.episodes ?? [] : []      // серии выбранного бесплатного источника (в режиме Anime365 пусто)
  const ranges = episodeRanges(freeMode ? fEps.length : eps.length)
  // Умная лента. Точка интереса — серия, с которой продолжит главная кнопка (недосмотренная, иначе первая непросмотренная).
  // Всё просмотрено или смотреть нечего — точки нет: лента у крайней серии, туда же приходят новые.
  const nextOpen = !!nextEp && !aug[String(nextEp.id)]?.watched
  const focusIdx = freeMode ? (fp.upNext !== undefined ? fEps.findIndex((e) => e.number === fp.upNext) : -1) : nextOpen ? eps.findIndex((e) => e.id === nextEp!.id) : -1
  const rangeIdx = range ?? (focusIdx >= 0 ? Math.floor(focusIdx / RANGE_SIZE) : Math.max(0, ranges.length - 1))   // диапазон с точкой интереса, иначе последний
  const shown = eps.slice(rangeIdx * RANGE_SIZE, rangeIdx * RANGE_SIZE + RANGE_SIZE)
  const shownFree = fEps.slice(rangeIdx * RANGE_SIZE, rangeIdx * RANGE_SIZE + RANGE_SIZE)
  // Сверка плиток: у видимых серий, где нужного типа в таблице нет, переводы спрашиваем целиком заранее (см. episodesLoader, п. 5), пока таблица может быть неполной.
  // До сверки плитка не подписывает запасной тип (озвучку под вкладкой «Рус. сабы»), а после неё подпись уже верная.
  const verifyIds = useMemo(() => (malId > 0 && ep.phase === 'done' && !ep.trKnown ? episodesToVerify(shown, by, wanted, ep.checked) : []), [malId, ep.phase, ep.trKnown, shown, by, wanted, ep.checked])
  const verifyKey = verifyIds.join(',')
  useEffect(() => { if (verifyIds.length) void warmEpisodeTranslations(malId, verifyIds) }, [malId, verifyKey])   // eslint-disable-line react-hooks/exhaustive-deps
  const shownLen = freeMode ? shownFree.length : shown.length
  const rail = useRef<HTMLDivElement>(null)
  const moved = useRef(false)   // пользователь сам листает ленту: сами её больше не двигаем
  const pin = () => { moved.current = true; setRange((r) => r ?? rangeIdx) }   // и фиксируем диапазон, чтобы он не сменился под рукой, когда обновится прогресс
  const progWait = sid > 0 && progQ.isLoading   // пока прогресс не пришёл, точка интереса ещё не известна: не дёргаем ленту дважды
  useLayoutEffect(() => {
    const r = rail.current
    if (!r || !shownLen || moved.current || progWait) return
    const i = focusIdx - rangeIdx * RANGE_SIZE
    const tile = i >= 0 && i < shownLen ? (r.children[i] as HTMLElement | undefined) : undefined   // shownLen, не shown.length: в режиме «бесплатные» список Anime365 пуст, и лента всегда уезжала в конец
    if (tile) r.scrollLeft += tile.getBoundingClientRect().left - r.getBoundingClientRect().left   // нужная серия — первой слева
    else r.scrollLeft = range === null ? r.scrollWidth : 0   // авто: нет точки интереса — край ленты; диапазон выбран вручную и точки в нём нет — его начало
  }, [rangeIdx, shownLen, focusIdx, progWait]) // eslint-disable-line react-hooks/exhaustive-deps
  const freeSource = fp.current?.source
  useEffect(() => { moved.current = false; setRange(null) }, [freeMode, freeSource])   // сменили источник: у нового своя лента, начинаем с «точки интереса»

  const L = useLaunch(ep, { nextId: launchEp?.id ?? null, prog, play })     // клик до готовности: «Ищем серию…» и запуск сам
  const refresh = () => { void qc.invalidateQueries({ queryKey: ['a365', 'progress', sid] }); void qc.invalidateQueries({ queryKey: ['a365', 'continue'] }) }
  const toggleWatched = useWatchToggle({ sid, id, anime: d, rate, canWrite, isWatched, refresh })   // мисклик: тост «Отменить»; снятие двигает счётчик Shikimori (watchToggle.ts)
  const pickType = (t: A365Type) => saveTitleType(id, t)
  /**
   * Бесплатные серии: просмотренность живёт только в Shikimori (счётчик серий: так серия, отмеченная на одном устройстве, видна на остальных),
   * поэтому отметка двигает счётчик. Снятие галочки с серии N опускает счётчик до N-1 и для всех серий после неё, поэтому, как у Anime365,
   * показываем тост «Отменить» с прежним числом. Без полного входа писать некуда: просим войти (только когда Shikimori вовсе не подключён,
   * число хранится на этом устройстве).
   */
  const toggleFreeWatched = (n: number, was: boolean) => {
    if (!Number.isInteger(n)) return
    const to = was ? Math.max(0, n - 1) : n
    if (access === 'none' || access === 'unknown') { writeFreeWatched(id, to); setConnectOpen(true); return }
    if (access !== 'write') { setConnectOpen(true); return }
    const prev = fp.watchedEps
    setRate.mutate({ id, episodes: to })
    toast(was ? `Серия ${n} снята: просмотрено ${to} из ${prev}` : `Серия ${n} отмечена просмотренной`, 'ok', 7000, { label: 'Отменить', onClick: () => setRate.mutate({ id, episodes: prev }) })
  }

  const a365Err = ep.error ?? ep.trError
  const failed = a365Err != null                       // не `a365Err &&` в JSX: ошибка имеет тип unknown
  const needLogin = a365Err instanceof A365Error && (a365Err.code === 'auth' || a365Err.code === 'subscription')

  // Скачивание серий (нужно для субтитров): эмблема на плитке и режим выбора нескольких серий. Общего индикатора нет: события пишутся в «Историю».
  // Скачивание бесплатных серий (AniLiberty, AnimeVost, Unimay): та же очередь, значок на плитке и быстрое удаление
  const fdl = useFreeDownloads({ malId: id, seriesTitle: d?.title ?? '', poster: d?.poster || d?.posterPreview || '', source: fp.current?.source ?? '' }, freeMode)
  const deleteFree = async (n: number) => {
    if (!(await askDelete(`Удалить серию ${n}?`))) return
    const k = await fdl.remove([n])
    if (k) toast(`Серия ${n} удалена с диска (лежит в корзине)`, 'info')
  }
  const dl = useEpisodeDownloads({ seriesId: sid, seriesTitle: series?.title ?? d?.title ?? '', malId, poster: d?.poster || d?.posterPreview || '' }, sid > 0)
  const [selecting, setSelecting] = useState(false)
  const [sel, setSel] = useState<Set<number>>(new Set())
  const lastSel = useRef(-1)
  const stopSelecting = () => { setSelecting(false); setSel(new Set()); lastSel.current = -1 }
  const toggleSel = (e: (typeof eps)[number], range: boolean) => {      // Shift — диапазон от прошлой отмеченной серии
    const i = eps.findIndex((x) => x.id === e.id), last = lastSel.current      // прошлую отметку читаем до setSel: апдейтер выполняется позже
    setSel((cur) => {
      const next = new Set(cur), on = !cur.has(e.id), ranged = range && last >= 0
      for (let k = ranged ? Math.min(last, i) : i; k <= (ranged ? Math.max(last, i) : i); k++) { if (on) next.add(eps[k].id); else next.delete(eps[k].id) }
      return next
    })
    lastSel.current = i
  }
  const pickBy = (f: (e: (typeof eps)[number]) => boolean) => setSel(new Set(eps.filter(f).map((e) => e.id)))   // быстрые выборы идут по всем сериям, не только по видимому диапазону
  /** Страница серии: из меню карточки и с эмблемы загрузки (одна серия) или из режима выбора («Скачать N…»: стрелки листают выбранные). */
  const openEpisode = (e: (typeof eps)[number], batch?: GenTarget[]) =>
    open({ kind: 'episode', id: e.id, animeId: id, seriesId: sid, seriesTitle: series?.title ?? d?.title ?? '', number: e.number, batch, title: d?.title, poster: d?.poster || d?.posterPreview })
  const openBatch = () => {
    const list = eps.filter((e) => sel.has(e.id)).map((e): GenTarget => ({ seriesId: sid, seriesTitle: series?.title ?? d?.title ?? '', episodeId: e.id, number: e.number, malId: d?.malId || id, poster: d?.poster || d?.posterPreview }))
    const first = eps.find((e) => sel.has(e.id))
    if (first) { stopSelecting(); openEpisode(first, list) }
  }

  const selDone = eps.filter((e) => sel.has(e.id) && dl.stateOf(e).kind === 'done')      // из выбранных — уже лежащие на диске: только их можно удалить
  const deleteSelected = async () => {
    if (!selDone.length) return
    if (!window.confirm(`Удалить скачанные серии: ${selDone.length}?\nФайлы уйдут в корзину вместе с субтитрами и позицией просмотра.`)) return
    const n = await dl.remove(selDone.map((e) => e.number))
    if (n) toast(`Удалено серий: ${n}`, 'info')
    stopSelecting()
  }

  /** Удаление одной серии с эмблемы или из меню: с подтверждением, файл уходит в корзину системы. */
  const deleteOne = async (e: (typeof eps)[number]) => {
    if (!(await askDelete(`Удалить серию ${e.number}?`))) return
    const n = await dl.remove([e.number])
    if (n) toast(`Серия ${e.number} удалена с диска (лежит в корзине)`, 'info')
  }

  // ── скачивание: окно выбора озвучки, быстрое и массовое ──
  const online = useOnline()
  const lib = useLibrary().data
  const local = lib?.titles.find((t) => t.malId === id || (!!d?.malId && t.malId === d.malId))
  const [dlReq, setDlReq] = useState<DlRequest | null>(null)
  const a365Req = (list: typeof eps): DlRequest => ({ kind: 'a365', seriesId: sid, seriesTitle: series?.title ?? d?.title ?? '', malId: d?.malId || id, poster: d?.poster || d?.posterPreview || '', current: wanted, episodes: list.map((e) => ({ id: e.id, number: e.number })) })
  const freeReq = (numbers: number[]): DlRequest => ({ kind: 'free', malId: id, seriesTitle: d?.title ?? '', poster: d?.poster || d?.posterPreview || '', source: fp.current?.source ?? '', variants: fp.current?.variants ?? [], numbers })
  const open4 = (k: string) => k === 'none' || k === 'error'      // повторять можно только серии без состояния или с ошибкой
  /** «Скачать» без окна: озвучка карточки и лучшее качество; окно открывается, если так нельзя. */
  const quick = async (e: (typeof eps)[number]) => {
    const full = { ...by, ...(await loadTranslationsForDownload(malId, [e.id])) }
    const tr = (full[String(e.id)]?.[wanted] ?? []).filter((x) => x.isActive).sort((a, b) => b.height - a.height)[0]
    const low = !!lib && lib.freeBytes < LOW_SPACE
    if (!tr || low) {
      toast(low ? 'Мало места на устройстве: проверьте перед загрузкой' : `У серии ${e.number} нет озвучки «${A365_TYPE_LABEL[wanted]}»`, 'warn')
      setDlReq(a365Req([e])); return
    }
    try { await enqueue(a365Req([e]), full, `${wanted}:${tr.authors}`, 0); toast(`Добавлено в загрузки: ${tr.authors || A365_TYPE_LABEL[wanted]}`, 'ok'); dl.refresh() }
    catch (err) { toast(err instanceof Error ? err.message : 'Не удалось поставить в очередь', 'error') }
  }
  const nextFive = (e: (typeof eps)[number]) => eps.slice(eps.findIndex((x) => x.id === e.id)).filter((x) => open4(dl.stateOf(x).kind)).slice(0, 5)
  const unwatched = eps.filter((x) => !isWatched(x) && open4(dl.stateOf(x).kind))
  const nextFiveFree = (n: number) => shownFreeAll.filter((k) => k >= n && open4(fdl.stateOf(k).kind)).slice(0, 5)
  const shownFreeAll = fp.current?.episodes.map((x) => x.number) ?? []
  const unwatchedFree = shownFreeAll.filter((k) => k > fp.watchedEps && open4(fdl.stateOf(k).kind))

  if (!online && local) return <OfflineTitle t={local} />
  if (detail.error && local) return <OfflineTitle t={local} />
  if (detail.isLoading) return <div className="page-in p-10"><div className="sk h-72 rounded-xl" /><div className="sk mt-6 h-6 w-1/3 rounded" /></div>
  if (detail.error || !d) return <div className="page-in p-8"><ErrorNote error={detail.error ?? new Error('Тайтл не найден')} onRetry={() => void detail.refetch()} /></div>
  const aired = d.aired, backdrop = d.screenshots[0]?.original || d.poster
  const nextAir = d.status === 'ongoing' ? countdown(d.nextEpisodeAt) : null
  const trailer = mainTrailer(d.videos)   // только YouTube: нет таких роликов, нет и кнопки
  const curList = rate ? listOf(rate.status) : null
  // «Просмотрено X из Y»: то же, что на карточке в списках, плюс отметки на этом компьютере и серии Anime365 (работает и без Shikimori)
  const totalEps = d.episodes || (d.status === 'ongoing' ? 0 : aired)
  const seen = seenCount({ total: totalEps, shikiStatus: rate?.status, shikiEpisodes: rate?.episodes, local: localW, a365: freeMode ? 0 : eps.filter((e) => isWatched(e)).length })
  const showSeen = seen > 0 || !!rate
  // Серии известны, переводы ещё нет: подпись строится по сериям и прогрессу и потом не прыгает («Смотреть» → «Продолжить: Серия 5»)
  const noEps = !ep.epsLoading && (!series || !eps.length || (ep.trKnown && !playable.length))
  const watchLabel = noEps ? (aired ? 'Нет серий в Anime365' : 'Ждём серию') : hero.text

  return (
    <div className="page-in pb-12">
      <section className="cinema-hero flex items-end px-6 pb-8 pt-5 md:px-10">
        {backdrop && <img src={backdrop} alt="" decoding="async" referrerPolicy="no-referrer" className="absolute inset-0 -z-20 h-full w-full object-cover object-top" />}
        <div className="flex max-w-3xl items-end gap-6">
          <PosterZoom src={d.poster} preview={d.posterPreview} title={d.title} />
          <div className="min-w-0 max-w-xl">
            <BackButton fallback={{ kind: 'catalog' }} className="mb-5 text-on-video/70 hover:text-on-video" />
            <div className="mb-3 flex items-center gap-2 text-xs font-medium text-on-video/80"><span className="rounded border border-on-video/25 px-1.5 py-0.5">{d.kind}</span>{d.year || ''}<span>·</span>{STATUS_LABEL[d.status]}{nextAir && !(hero.last && !noEps && !freeMode) && <><span>·</span><span>серия {Math.min(aired + 1, d.episodes || aired + 1)} {nextAir}</span></>}</div>
            <h1 className="text-3xl font-bold leading-tight text-on-video md:text-4xl">{d.title}</h1>
            <p className="mt-2 text-sm text-on-video/60">{d.jp}{d.kanji ? ` · ${d.kanji}` : ''}</p>
            <div className="mt-4 flex flex-wrap items-center gap-3 text-xs text-on-video/85">
              {d.score > 0 && <span className="flex items-center gap-1 rounded bg-warning px-2 py-1 font-semibold text-warning-foreground"><Star className="size-3 fill-current" />{d.score.toFixed(2)}</span>}
              {showSeen && <span className="flex items-center gap-2 rounded bg-on-video/15 px-2 py-1 font-semibold text-on-video" title="Сколько серий просмотрено">
                <Check className="size-3" />Просмотрено {seen} из {totalEps || '?'}
                {totalEps > 0 && <span aria-hidden className="h-1 w-12 overflow-hidden rounded-full bg-on-video/25"><span className="block h-full bg-primary" style={{ width: `${Math.min(100, (seen / totalEps) * 100)}%` }} /></span>}
              </span>}
              <span>{d.genres.map((g) => g.name).join(' · ')}</span>
              {d.url && <a href={d.url} target="_blank" rel="noreferrer" title="Открыть на сайте Shikimori" className="text-on-video/45 transition-colors hover:text-on-video/85 hover:underline">Shikimori</a>}
            </div>
            <div className="mt-6 flex flex-wrap items-center gap-2">
              <Button size="lg" variant={!freeMode && !noEps && hero.quiet ? 'secondary' : 'default'} disabled={freeMode ? !fp.canPlay : noEps || failed} onClick={() => (freeMode ? fp.launchNext() : L.launchNext())} className="h-11 max-w-full px-5 font-semibold"><Play className="shrink-0 fill-current" /><span className="truncate">{freeMode ? fp.heroLabel : watchLabel}</span></Button>
              {trailer && <Button variant="outline" onClick={() => T.launch(trailer, d.videos)}><Film />Трейлер</Button>}
              <DropdownMenu>
                <DropdownMenuTrigger asChild><Button variant="secondary" className="h-11 border border-success/30 bg-success-tint text-success hover:bg-success-tint/80">{curList ? <Check /> : <Plus />}{curList ? LIST_LABEL[curList] : 'В список'}<ChevronDown /></Button></DropdownMenuTrigger>
                <DropdownMenuContent>
                  {LIST_KEYS.map((k) => <DropdownMenuItem key={k} onSelect={() => setList(id, k, d)}>{curList === k && <Check />}{LIST_LABEL[k]}</DropdownMenuItem>)}
                  {rate && canWrite && <><DropdownMenuSeparator /><DropdownMenuItem onSelect={() => delRate.mutate(id)}>Удалить из списка</DropdownMenuItem></>}
                </DropdownMenuContent>
              </DropdownMenu>
            </div>
          </div>
        </div>
      </section>

      <section className="px-6 md:px-10" aria-label="Эпизоды">
        <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-baseline gap-3"><h2 className="section-heading text-xl font-semibold">Серии</h2><span className="text-xs text-muted-foreground">{freeMode ? (fp.current ? `${fEps.length} · ${sourceLabel(fp.current.source)}${fp.current.fromCache ? ' · из кэша, обновляется' : ''}` : `${aired} вышло`) : `${eps.length ? `${eps.length} в Anime365` : `${aired} вышло`}${d.studios[0] ? ` · ${d.studios[0]}` : ''}`}</span></div>
          <div className="flex items-center gap-2">
            {!freeMode && ep.trLoading && !ep.trError && eps.length > 0 && <span className="text-[11px] text-muted-foreground">Загружаем переводы…</span>}
            {freeMode && fp.loading && !fp.current && <div aria-hidden className="sk h-8 w-80 rounded-md" />}   {/* пока серии не показаны, переключатель студий не рисуем: иначе он дёргается по мере ответов источников */}
            {freeMode && (fp.current || !fp.loading) && <FreeSourceSwitch fp={fp} />}
            {!freeMode && present.length > 0 && <div className="flex rounded-md bg-secondary p-0.5" role="group" aria-label="Тип перевода">{present.map((t) => <Button key={t} variant="ghost" size="sm" aria-pressed={t === wanted} onClick={() => pickType(t)} className={cn('h-7 rounded px-2.5 text-xs', t === wanted ? 'bg-primary text-primary-foreground hover:bg-primary/90 hover:text-primary-foreground' : 'text-muted-foreground')}>{A365_TYPE_LABEL[t]}</Button>)}</div>}
            {!freeMode && ownType && wanted !== globalType && <Button variant="ghost" size="sm" className="h-7 px-2 text-xs text-muted-foreground" title={`Для этого тайтла выбран другой тип. Вернуть общий из настроек: ${A365_TYPE_LABEL[globalType]}`} onClick={() => clearTitleType(id)}>Как в настройках</Button>}
            {ranges.length > 1 && <select aria-label="Диапазон серий" value={rangeIdx} onChange={(e) => { moved.current = false; setRange(Number(e.target.value)) }} className="h-8 max-w-36 rounded border border-border bg-secondary px-2 text-xs">{ranges.map((r, i) => <option key={i} value={i}>{r.from}–{r.to}</option>)}</select>}
            {!freeMode && series && eps.length > 0 && <Button variant={selecting ? 'secondary' : 'outline'} size="sm" aria-pressed={selecting} onClick={() => (selecting ? stopSelecting() : setSelecting(true))} className="h-8"><ListChecks />{selecting ? 'Готово' : 'Выбрать'}</Button>}
            <Button variant="ghost" size="icon" aria-label="Предыдущие эпизоды" onClick={() => { pin(); rail.current?.scrollBy({ left: -640, behavior: 'smooth' }) }} className="size-8 rounded-full"><ChevronLeft /></Button>
            <Button variant="ghost" size="icon" aria-label="Следующие эпизоды" onClick={() => { pin(); rail.current?.scrollBy({ left: 640, behavior: 'smooth' }) }} className="size-8 rounded-full"><ChevronRight /></Button>
          </div>
        </div>
        {freeMode && fp.loading && !fp.current && <div className="flex gap-4 pb-4">{[0, 1, 2, 3].map((i) => <div key={i} className="sk aspect-video w-72 shrink-0 rounded-md" />)}</div>}
        {freeMode && fp.error && <ErrorNote error={new Error(fp.error)} onRetry={fp.reload} />}
        {freeMode && fp.nothing && !fp.error && <div className="flex flex-wrap items-center gap-3 py-8 text-muted-foreground"><p>В бесплатных источниках этого тайтла нет{aired ? '' : ' или серии ещё не вышли'}.</p><Button variant="ghost" size="sm" onClick={fp.reload}>Повторить</Button></div>}
        {!freeMode && ep.epsLoading && <div className="flex gap-4 pb-4">{[0, 1, 2, 3].map((i) => <div key={i} className="sk aspect-video w-72 shrink-0 rounded-md" />)}</div>}
        {!freeMode && needLogin && <div className="mb-4 rounded-md border border-border bg-card p-4 text-sm"><p className="mb-3 text-muted-foreground">Чтобы смотреть серии, войдите в Anime365 (нужна подписка).</p><Button onClick={() => setA365LoginOpen(true)}>Войти в Anime365</Button></div>}
        {!freeMode && failed && !needLogin && <ErrorNote error={a365Err} onRetry={ep.reload} />}
        {!freeMode && ep.launchError && <p className="mb-3 text-sm text-destructive">{ep.launchError}</p>}
        {!freeMode && ep.noSeries && !failed && <p className="py-8 text-muted-foreground">Этого тайтла нет в Anime365: смотреть негде{aired ? '' : ', серии ещё не вышли'}.</p>}
        {!freeMode && series && ep.phase === 'done' && !eps.length && !failed && <p className="py-8 text-muted-foreground">В Anime365 серий пока нет.</p>}
        <div ref={rail} onWheel={(e) => { if (Math.abs(e.deltaX) > Math.abs(e.deltaY)) pin() }} onPointerDown={pin} onKeyDown={pin} className="episode-rail scroll-thin grid auto-cols-[min(280px,80vw)] grid-flow-col gap-4 overflow-x-auto pb-4 pt-1">
          {freeMode && shownFree.map((e) => {
            // Плитка бесплатной серии: номер, название, «Следующая», полоска и «Просмотрено». Типа перевода и качества нет: качество известно лишь при открытии серии, студия видна на переключателе.
            const n = e.number, cont = fp.cont?.number === n ? fp.cont : null
            const done = n <= fp.watchedEps, isNext = n === fp.upNext && !done
            const pct = cont && !done && (cont.dur ?? 0) > 0 && cont.sec >= 1 ? Math.min(100, (cont.sec / cont.dur!) * 100) : 0
            return (
              <div key={n} className="group relative">
                <Button variant="ghost" aria-label={`Смотреть серию ${n}`} onClick={() => fp.open(n, cont?.sec ?? 0)} className="block h-auto w-full whitespace-normal rounded-md p-0 text-left hover:bg-transparent">
                  <div className="relative aspect-video overflow-hidden rounded-md ring-1 ring-border transition group-hover:ring-primary/60">
                    <div className="episode-tile absolute inset-0 flex items-center justify-center"><span className="text-6xl font-bold">{String(n).padStart(2, '0')}</span></div>
                    {isNext && <span className="absolute left-2 top-2 rounded bg-success-tint px-2 py-1 text-[10px] text-success">Следующая</span>}
                    <span className="absolute left-1/2 top-1/2 flex size-10 -translate-x-1/2 -translate-y-1/2 items-center justify-center rounded-full bg-primary text-primary-foreground opacity-0 transition-opacity group-focus-within:opacity-100 group-hover:opacity-100"><Play className="fill-current" /></span>
                    <div className="absolute inset-x-0 bottom-0 h-0.5 bg-on-video/20"><div className={cn('h-full bg-primary', done ? 'w-full' : 'w-0')} style={!done && pct ? { width: `${pct}%` } : undefined} /></div>
                  </div>
                  <div className="mt-3 flex items-center justify-between gap-2 text-sm font-semibold"><span>Серия {n}</span><span className="text-[11px] font-normal text-muted-foreground">{done ? 'Просмотрено' : pct ? 'Недосмотрено' : ''}</span></div>
                  {e.title && <p className="mt-1 line-clamp-1 text-xs font-normal text-muted-foreground">{e.title}</p>}
                </Button>
                {fdl.supported && <DlBadge state={fdl.stateOf(n)} number={String(n)} can ready onStart={() => setDlReq(freeReq([n]))} onCancel={(jid) => void fdl.cancel(jid)} onDelete={() => void deleteFree(n)} />}
                {canWrite && <>
                  <Button variant="ghost" size="icon" title={done ? 'Снять отметку «просмотрено»' : 'Отметить просмотренной'} aria-label="Просмотрено" onClick={() => toggleFreeWatched(n, done)} className={cn('absolute right-2 top-2 size-7 rounded-full', done ? 'bg-success-tint text-success' : 'bg-glass text-on-video opacity-0 group-hover:opacity-100')}><Check className="size-4" /></Button>
                  <DropdownMenu>
                    <DropdownMenuTrigger asChild><Button variant="ghost" size="icon" aria-label={`Серия ${n}: действия`} title="Действия с серией" className="absolute right-2 top-10 size-7 rounded-full bg-glass text-on-video opacity-0 focus-visible:opacity-100 group-hover:opacity-100 data-[state=open]:opacity-100"><MoreHorizontal className="size-4" /></Button></DropdownMenuTrigger>
                    <DropdownMenuContent align="end">
                      <DropdownMenuItem onSelect={() => fp.open(n, cont?.sec ?? 0)}><Play />Смотреть</DropdownMenuItem>
                      <DropdownMenuItem onSelect={() => toggleFreeWatched(n, done)}><Check />{done ? 'Снять «просмотрено»' : 'Отметить просмотренной'}</DropdownMenuItem>
                      {fdl.supported && open4(fdl.stateOf(n).kind) && <DropdownMenuItem onSelect={() => setDlReq(freeReq([n]))}><Download />Скачать</DropdownMenuItem>}
                      {fdl.supported && nextFiveFree(n).length > 1 && <DropdownMenuItem onSelect={() => setDlReq(freeReq(nextFiveFree(n)))}><Download />Скачать эту и следующие {nextFiveFree(n).length - 1}</DropdownMenuItem>}
                      {fdl.supported && unwatchedFree.length > 1 && <DropdownMenuItem onSelect={() => setDlReq(freeReq(unwatchedFree))}><Download />Скачать все непросмотренные ({unwatchedFree.length})</DropdownMenuItem>}
                      {fdl.supported && fdl.stateOf(n).kind === 'done' && <DropdownMenuItem className="text-destructive focus:text-destructive" onSelect={() => void deleteFree(n)}><Trash2 />Удалить с устройства</DropdownMenuItem>}
                    </DropdownMenuContent>
                  </DropdownMenu>
                </>}
              </div>)
          })}
          {!freeMode && shown.map((e) => {
            const best = bestFor(by[String(e.id)], wanted), p = prog[String(e.id)], done = isWatched(e), isNext = e.id === nextEp?.id && !done
            const tt = tileTranslation(by[String(e.id)], wanted, ep.checked[e.id], ep.trKnown)   // подпись плитки: запасной тип только после сверки
            const pct = p && !p.watched && p.durationSec > 0 ? Math.min(100, (p.positionSec / p.durationSec) * 100) : 0
            return (
              <div key={e.id} className="group relative">
                <Button variant="ghost" disabled={!selecting && !best && !untried(e)} aria-label={selecting ? `Выбрать серию ${e.number}` : `Смотреть серию ${e.number}`} aria-pressed={selecting ? sel.has(e.id) : undefined} onClick={(ev) => (selecting ? toggleSel(e, ev.shiftKey) : L.launch(e.id))} className="block h-auto w-full whitespace-normal rounded-md p-0 text-left hover:bg-transparent disabled:opacity-60">
                  <div className="relative aspect-video overflow-hidden rounded-md ring-1 ring-border transition group-hover:ring-primary/60">
                    <div className="episode-tile absolute inset-0 flex items-center justify-center"><span className="text-6xl font-bold">{e.number.padStart(2, '0')}</span></div>
                    {tt.tr && <span title={tt.fallback ? `Нет «${A365_TYPE_LABEL[wanted]}»: откроется «${A365_TYPE_LABEL[tt.tr.type]}»` : undefined} className="absolute bottom-2 right-2 rounded bg-glass px-1.5 py-0.5 text-[10px] text-on-video">{A365_TYPE_LABEL[tt.tr.type]}{tt.tr.height ? ` · ${tt.tr.height}p` : ''}</span>}
                    {tt.pending && <span aria-hidden className="absolute bottom-2 right-2 h-[18px] w-20 animate-pulse rounded bg-glass" />}
                    {selecting && <span aria-hidden className={cn('absolute left-2 top-2 flex size-5 items-center justify-center rounded border', sel.has(e.id) ? 'border-primary bg-primary text-primary-foreground' : 'border-on-video/60 bg-glass')}>{sel.has(e.id) && <Check className="size-3.5" />}</span>}
                    {isNext && !selecting && <span className="absolute left-2 top-2 rounded bg-success-tint px-2 py-1 text-[10px] text-success">Следующая</span>}
                    <span className={cn('absolute left-1/2 top-1/2 flex size-10 -translate-x-1/2 -translate-y-1/2 items-center justify-center rounded-full bg-primary text-primary-foreground opacity-0 transition-opacity group-focus-within:opacity-100 group-hover:opacity-100', selecting && 'hidden')}><Play className="fill-current" /></span>
                    <div className="absolute inset-x-0 bottom-0 h-0.5 bg-on-video/20"><div className={cn('h-full bg-primary', done ? 'w-full' : 'w-0')} style={!done && pct ? { width: `${pct}%` } : undefined} /></div>
                  </div>
                  <div className="mt-3 flex items-center justify-between gap-2 text-sm font-semibold"><span>Серия {e.number}</span><span className="text-[11px] font-normal text-muted-foreground">{done ? 'Просмотрено' : pct ? 'Недосмотрено' : best ? '' : 'нет перевода'}</span></div>
                  {(e.title || e.fullTitle) && <p className="mt-1 line-clamp-1 text-xs font-normal text-muted-foreground">{e.title || e.fullTitle}</p>}
                </Button>
                <Button variant="ghost" size="icon" title={done ? 'Снять отметку «просмотрено»' : 'Отметить просмотренной'} aria-label="Просмотрено" onClick={() => void toggleWatched(e)} className={cn('absolute right-2 top-2 size-7 rounded-full', done ? 'bg-success-tint text-success' : 'bg-glass text-on-video opacity-0 group-hover:opacity-100')}><Check className="size-4" /></Button>
                <DlBadge state={dl.stateOf(e)} number={e.number} can={!!best} ready onStart={() => void quick(e)} onCancel={(jid) => void dl.cancel(jid)} onDelete={() => void deleteOne(e)} />
                <DropdownMenu>
                  <DropdownMenuTrigger asChild><Button variant="ghost" size="icon" aria-label={`Серия ${e.number}: действия`} title="Смотреть, перевод и субтитры серии" className="absolute right-2 top-10 size-7 rounded-full bg-glass text-on-video opacity-0 focus-visible:opacity-100 group-hover:opacity-100 data-[state=open]:opacity-100"><MoreHorizontal className="size-4" /></Button></DropdownMenuTrigger>
                  <DropdownMenuContent align="end">
                    <DropdownMenuItem disabled={!best && !untried(e)} onSelect={() => L.launch(e.id)}><Play />Смотреть{tt.tr ? ` · ${A365_TYPE_LABEL[tt.tr.type]}` : ''}</DropdownMenuItem>
                    <DropdownMenuSeparator />
                    {open4(dl.stateOf(e).kind) && <>
                      <DropdownMenuItem disabled={!series} onSelect={() => void quick(e)}><Download />Скачать</DropdownMenuItem>
                      <DropdownMenuItem disabled={!series} onSelect={() => setDlReq(a365Req([e]))}><Download />Скачать с выбором озвучки…</DropdownMenuItem>
                    </>}
                    {nextFive(e).length > 1 && <DropdownMenuItem disabled={!series} onSelect={() => setDlReq(a365Req(nextFive(e)))}><Download />Скачать эту и следующие {nextFive(e).length - 1}</DropdownMenuItem>}
                    {unwatched.length > 1 && <DropdownMenuItem disabled={!series} onSelect={() => setDlReq(a365Req(unwatched))}><Download />Скачать все непросмотренные ({unwatched.length})</DropdownMenuItem>}
                    <DropdownMenuItem disabled={!series} onSelect={() => openEpisode(e)}><Subtitles />Серия и субтитры…</DropdownMenuItem>
                    <DropdownMenuItem onSelect={() => void toggleWatched(e)}><Check />{done ? 'Снять «просмотрено»' : 'Отметить просмотренной'}</DropdownMenuItem>
                    {dl.stateOf(e).kind === 'done' && <DropdownMenuItem className="text-destructive focus:text-destructive" onSelect={() => void deleteOne(e)}><Trash2 />Удалить с устройства</DropdownMenuItem>}
                  </DropdownMenuContent>
                </DropdownMenu>
              </div>)
          })}
        </div>
        {!freeMode && selecting && (
          <div className="sticky bottom-4 z-30 mt-2 flex justify-center">
            <div role="toolbar" aria-label="Выбор серий" className="flex flex-wrap items-center gap-1.5 rounded-lg border border-border bg-card px-3 py-2 shadow-lg">
              <span className="mr-1 text-sm font-semibold">Выбрано: {sel.size}</span>
              <Button variant="ghost" size="sm" className="h-7 px-2 text-xs" onClick={() => pickBy(() => true)}>Все</Button>
              <Button variant="ghost" size="sm" className="h-7 px-2 text-xs" onClick={() => pickBy((e) => !isWatched(e))}>Непросмотренные</Button>
              <Button variant="ghost" size="sm" className="h-7 px-2 text-xs" onClick={() => pickBy((e) => dl.stateOf(e).kind !== 'done')}>Нескачанные</Button>
              <Button variant="ghost" size="sm" className="h-7 px-2 text-xs" onClick={() => pickBy((e) => dl.stateOf(e).kind === 'done')}>Скачанные</Button>
              <Button variant="ghost" size="sm" className="h-7 px-2 text-xs" disabled={!sel.size} onClick={() => setSel(new Set())}>Сбросить</Button>
              <Button size="sm" className="ml-1 h-8" disabled={!sel.size} title="Выбрать перевод и скачать выбранные серии" onClick={openBatch}>Скачать {sel.size || ''}…</Button>
              {selDone.length > 0 && <Button variant="ghost" size="sm" className="h-8 text-muted-foreground hover:text-destructive" title="Удалить с диска выбранные скачанные серии (в корзину)" onClick={() => void deleteSelected()}>Удалить скачанные {selDone.length}</Button>}
              <Button variant="ghost" size="sm" className="h-8" onClick={stopSelecting}>Отмена</Button>
            </div>
          </div>
        )}
      </section>

      <div className="mx-6 mt-8 border-t border-border pt-8 md:mx-10">
        <div className="grid gap-8 lg:grid-cols-[2fr_1fr]">
          <section><h2 className="mb-3 text-xl font-semibold">О сериале</h2><Synopsis text={d.description || 'Описания пока нет.'} /></section>
          <section>
            <h2 className="mb-3 text-base font-semibold">Ваша оценка</h2>
            <RatingStars score={rate?.score ?? 0} onPick={(n) => (canWrite ? setRate.mutate({ id, score: rate?.score === n ? 0 : n, anime: d }) : setConnectOpen(true))} />
            {!canWrite && <p className="mt-2 text-xs text-muted-foreground">Чтобы ставить оценки, войдите в Shikimori.</p>}
          </section>
        </div>
        {/* Всё остальное (кадры, персонажи, связанное, похожее, студия, порядок просмотра) на отдельной странице: карточка не грузит это заранее */}
        <div className="mt-8 flex justify-center">
          <Button variant="outline" aria-label="Детали" onClick={(e) => open({ kind: 'details', id, title: d.title, poster: d.poster }, e.ctrlKey || e.metaKey)} className="h-10 px-8"><ChevronDown />Детали</Button>
        </div>
      </div>
      {dlReq && <DownloadDialog req={dlReq} by={by} loaderId={malId} loading={ep.phase !== 'done'} onClose={() => setDlReq(null)} />}
      {L.pending && <LaunchOverlay onCancel={L.cancel} />}
      {T.shown && <LaunchOverlay onCancel={T.cancel} label="Загружаем трейлер…" />}
    </div>
  )
}

/** «О сериале»: 5 строк, а если текст длиннее, под ним кнопка «Показать полностью / Свернуть» (раньше хвост просто обрезался многоточием). */
function Synopsis({ text }: { text: string }) {
  const ref = useRef<HTMLParagraphElement>(null)
  const [open, setOpen] = useState(false)
  const [long, setLong] = useState(false)
  useLayoutEffect(() => {
    const el = ref.current; if (!el) return
    const check = () => { if (!open) setLong(el.scrollHeight > el.clientHeight + 1) }   // меряем только в свёрнутом виде
    check()
    const ro = new ResizeObserver(check); ro.observe(el)
    return () => ro.disconnect()
  }, [text, open])
  return (
    <div className="max-w-3xl">
      <p ref={ref} className={cn('whitespace-pre-line text-sm leading-7 text-muted-foreground', !open && 'line-clamp-5')}>{text}</p>
      {(long || open) && <button type="button" className="mt-2 inline-flex cursor-pointer items-center gap-1 text-sm font-medium text-primary hover:underline" aria-expanded={open} onClick={() => setOpen(!open)}>{open ? 'Свернуть' : 'Показать полностью'}<ChevronDown className={cn('size-4 transition-transform', open && 'rotate-180')} /></button>}
    </div>
  )
}

/** Постер на карточке: клик открывает его крупно в таком же окне, как просмотр кадров (закрыть: крестик, Esc или клик мимо). */
function PosterZoom({ src, preview, title }: { src: string; preview?: string | undefined; title: string }) {
  const [open, setOpen] = useState(false)
  const [big, setBig] = useState(src || preview || '')
  return (
    <>
      <button type="button" onClick={() => { setBig(src || preview || ''); setOpen(true) }} aria-label="Открыть постер крупно" title="Открыть крупно"
        className="poster-shadow hidden aspect-[2/3] w-36 shrink-0 cursor-zoom-in overflow-hidden rounded-md ring-1 ring-on-video/20 md:block"><PosterArt src={src} alt={title} className="h-full w-full" /></button>
      <Dialog open={open} onOpenChange={setOpen}>
        <DialogContent className="max-w-lg">
          <DialogTitle className="pr-8">{title}</DialogTitle>
          <DialogDescription>Постер</DialogDescription>
          {big && <img src={big} alt={title} referrerPolicy="no-referrer" onError={() => { if (preview && big !== preview) setBig(preview) }} className="mx-auto max-h-[75vh] w-auto max-w-full rounded-md object-contain" />}
        </DialogContent>
      </Dialog>
    </>
  )
}

/** Десять звёзд оценки: при наведении звёзды подсвечиваются до курсора и рядом показывается число (7 из 10); без наведения число — текущая оценка. */
function RatingStars({ score, onPick }: { score: number; onPick: (n: number) => void }) {
  const [hover, setHover] = useState(0)
  const shown = hover || score
  return (
    <div className="flex flex-wrap items-center gap-1" onMouseLeave={() => setHover(0)}>
      {Array.from({ length: 10 }, (_, i) => (
        <Button key={i} variant="ghost" size="icon" aria-label={`Оценка ${i + 1}`} aria-pressed={score === i + 1} title={String(i + 1)}
          onMouseEnter={() => setHover(i + 1)} onFocus={() => setHover(i + 1)} onBlur={() => setHover(0)} onClick={() => onPick(i + 1)}
          className={cn('h-7 w-6', shown > i ? 'text-warning' : 'text-muted-foreground/40')}><Star className="size-3 fill-current" /></Button>
      ))}
      <span className={cn('ml-2 min-w-[3.5rem] text-sm font-semibold tabular-nums', hover ? 'text-warning' : 'text-muted-foreground')} aria-live="polite">{shown > 0 ? `${shown} / 10` : ''}</span>
    </div>
  )
}
