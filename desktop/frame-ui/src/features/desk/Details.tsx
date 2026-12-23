import { useEffect, useState } from 'react'
import { ArrowDown, ChevronLeft, ChevronRight, Loader2, Play } from 'lucide-react'
import { useAnime, useFranchise, useRates, useRelated, useRoles, useSimilar } from './hooks'
import { useDesk } from './store'
import { BackButton } from './BackButton'
import { LaunchOverlay, useTrailerLaunch } from './launch'
import { kindLabel, trailerQueue } from './trailer'
import { AnimeCard, ErrorNote } from './Poster'
import { Button } from './ui/button'
import { Dialog, DialogContent, DialogDescription, DialogTitle } from './ui/dialog'
import { cn } from './cn'
import type { Anime, Person } from './types'

const SECTIONS = [['creators', 'Студия и создатели'], ['characters', 'Персонажи'], ['order', 'Порядок просмотра'], ['videos', 'Видео'], ['stills', 'Кадры'], ['related', 'Связанное'], ['similar', 'Похожее']] as const

/**
 * Детали тайтла отдельной страницей (кнопка «Детали» внизу карточки): тот же длинный список, что раньше был на самой карточке.
 * Описание здесь не повторяется, оно на карточке.
 */
export function DetailsPage({ id, title }: { id: number; title?: string }) {
  const { open, play } = useDesk()
  const detail = useAnime(id)
  const d = detail.data
  const { byAnime } = useRates()
  const roles = useRoles(id), related = useRelated(id), similar = useSimilar(id), franchise = useFranchise(id)
  const [shot, setShot] = useState<number | null>(null)   // индекс открытого кадра
  const name = title || d?.title || `Тайтл ${id}`
  // «Связанное» прячем целиком, когда загрузка закончилась и связанных тайтлов нет
  const shots = d?.screenshots ?? []
  const step = (delta: number) => setShot((i) => (i === null || !shots.length ? i : (i + delta + shots.length) % shots.length))
  useEffect(() => {   // соседние кадры подгружаются заранее, чтобы переключение было мгновенным
    if (shot === null || shots.length < 2) return
    for (const j of [shot + 1, shot - 1]) {
      const n = shots[(j + shots.length) % shots.length]
      if (n) { const im = new Image(); im.referrerPolicy = 'no-referrer'; im.src = n.original }
    }
  }, [shot, shots])
  const hasRelated = related.isLoading || (related.data?.length ?? 0) > 0
  // «Видео»: только ролики YouTube (остальные хостинги не показываем нигде). Один ролик запускает кнопка «Трейлер» на карточке, раздел нужен от двух
  const trailers = trailerQueue(d?.videos ?? [])
  const hasVideos = trailers.length >= 2
  const T = useTrailerLaunch(play, d?.title ?? name)
  // студия: имя из карточки, значок из GraphQL (приходит вместе с ролями); нет значка: буква
  const studio = (d?.studios ?? []).slice(0, 1).map((n) => ({ name: n, image: roles.data?.studios?.find((x) => x.name === n)?.image ?? '' }))

  if (detail.isLoading) return <div className="page-in p-10"><div className="sk h-8 w-1/3 rounded" /><div className="sk mt-6 h-40 rounded-xl" /></div>
  if (detail.error || !d) return <div className="page-in p-8"><ErrorNote error={detail.error ?? new Error('Тайтл не найден')} onRetry={() => void detail.refetch()} /></div>

  return (
    <div className="page-in pb-12">
      <div className="px-6 pt-4 md:px-10">
        <BackButton fallback={{ kind: 'title', id, title: name, poster: d.poster }} className="mb-3" />
        <h1 className="text-2xl font-bold leading-tight">{name}</h1>
      </div>

      <nav aria-label="Разделы тайтла" className="mx-6 mt-2 flex flex-wrap items-center gap-x-4 gap-y-1 border-b border-border pb-2 md:mx-10">
        {SECTIONS.filter(([k]) => (k !== 'order' || (franchise.data?.items.length ?? 0) > 1) && (k !== 'related' || hasRelated) && (k !== 'videos' || hasVideos)).map(([target, label]) => <Button key={target} variant="link" size="sm" className="h-7 px-0 text-success" onClick={(e) => e.currentTarget.closest('.page-in')?.querySelector(`#${target}-${id}`)?.scrollIntoView({ behavior: 'smooth', block: 'start' })}><ArrowDown className="size-3" />{label}</Button>)}
      </nav>

      <div className="mx-6 mt-3 md:mx-10">
        <section>
          <h2 className="mb-2 text-xl font-semibold">Детали</h2>
          <div className="grid grid-cols-2 gap-4 text-sm md:grid-cols-4">
            <div><p className="mb-1 text-xs text-muted-foreground">Студия</p>{d.studios.join(', ') || '—'}</div>
            <div><p className="mb-1 text-xs text-muted-foreground">Год выпуска</p>{d.year || '—'}</div>
            <div><p className="mb-1 text-xs text-muted-foreground">Формат</p>{d.kind}{d.duration ? ` · ${d.duration} мин` : ''}</div>
            <div><p className="mb-1 text-xs text-muted-foreground">Жанры</p>{d.genres.map((g) => g.name).join(', ') || '—'}</div>
          </div>
        </section>
        <People id={`creators-${id}`} title="Студия и создатели" who="person" items={[...studio.map((s) => ({ id: -1, name: s.name, nameRu: s.name, image: s.image, roles: ['Студия'] })), ...(roles.data?.people ?? [])].slice(0, 14)} loading={roles.isLoading} />
        <People id={`characters-${id}`} title="Персонажи" who="character" items={roles.data?.characters ?? []} loading={roles.isLoading} />
        <Chain id={id} items={franchise.data?.items ?? []} />
        {hasVideos && (
          <section id={`videos-${id}`} className="mt-3 scroll-mt-5">
            <h3 className="section-heading mb-2 text-lg font-semibold">Видео</h3>
            <div className="grid grid-cols-[repeat(auto-fill,minmax(220px,260px))] gap-3">
              {trailers.map((v) => (
                <button key={v.ytId} type="button" onClick={() => T.launch(v, d.videos)} aria-label={`${v.name || kindLabel(v.kind)}: смотреть`} className="group text-left">
                  <span className="relative block aspect-video overflow-hidden rounded-md bg-secondary ring-1 ring-border">
                    {v.image && <img src={v.image} alt="" referrerPolicy="no-referrer" loading="lazy" decoding="async" className="h-full w-full object-cover transition-transform group-hover:scale-105" />}
                    <span className="absolute inset-0 flex items-center justify-center bg-black/25 opacity-80 transition-opacity group-hover:opacity-100"><Play className="size-9 fill-white text-white drop-shadow" /></span>
                  </span>
                  <span className="mt-1 flex items-baseline gap-2 text-sm"><span className="min-w-0 flex-1 truncate font-medium">{v.name || kindLabel(v.kind)}</span><span className="shrink-0 text-[11px] text-primary">{kindLabel(v.kind)}</span></span>
                </button>))}
            </div>
          </section>
        )}
        <section id={`stills-${id}`} className="mt-3 scroll-mt-5">
          <h3 className="section-heading mb-2 text-lg font-semibold">Кадры</h3>
          {!d.screenshots.length && <p className="text-sm text-muted-foreground">Кадров нет</p>}
          <div className="scroll-rail flex gap-3 overflow-x-auto pb-1">{d.screenshots.map((s, i) => <button key={s.original} onClick={() => setShot(i)} className="shrink-0"><img src={s.preview || s.original} alt={`Кадр ${i + 1}`} loading="lazy" decoding="async" referrerPolicy="no-referrer" className="aspect-video w-80 rounded-md object-cover" /></button>)}</div>
        </section>
        {hasRelated && (
          <section id={`related-${id}`} className="mt-3 scroll-mt-5">
            <h3 className="section-heading mb-2 text-lg font-semibold">Связанное</h3>
            <div className="grid grid-cols-[repeat(auto-fill,minmax(180px,220px))] gap-3">{related.data?.map((r) => <div key={r.anime.id}><AnimeCard a={r.anime} rate={byAnime.get(r.anime.id)} /><p className="mt-1 text-[11px] text-primary">{r.relation}</p></div>)}</div>
          </section>
        )}
        <section id={`similar-${id}`} className="mt-3 scroll-mt-5">
          <h3 className="section-heading mb-2 text-lg font-semibold">Похожее</h3>
          {!similar.isLoading && !similar.data?.length && <p className="text-sm text-muted-foreground">Похожих тайтлов нет</p>}
          <div className="grid grid-cols-[repeat(auto-fill,minmax(180px,220px))] gap-3">{similar.data?.slice(0, 10).map((a) => <AnimeCard key={a.id} a={a} rate={byAnime.get(a.id)} />)}</div>
        </section>
      </div>
      {T.shown && <LaunchOverlay onCancel={T.cancel} label="Загружаем трейлер…" />}
      <Dialog open={shot !== null} onOpenChange={(o) => { if (!o) setShot(null) }}>
        <DialogContent
          className="max-w-5xl"
          onKeyDown={(e) => {
            if (e.key === 'ArrowLeft') { e.preventDefault(); step(-1) }
            else if (e.key === 'ArrowRight') { e.preventDefault(); step(1) }
          }}
        >
          <DialogTitle className="pr-8">{d.title}</DialogTitle>
          <DialogDescription>Кадр {shot !== null ? shot + 1 : 0} из {shots.length} (Shikimori)</DialogDescription>
          {shot !== null && shots[shot] && (
            <div className="relative">
              <ShotView key={shot} shot={shots[shot]!} alt={`Кадр ${shot + 1} из ${shots.length}`} />
              {shots.length > 1 && (
                <>
                  <Button variant="secondary" size="icon" aria-label="Предыдущий кадр" title="Предыдущий кадр (←)" onClick={() => step(-1)} className="absolute left-2 top-1/2 size-10 -translate-y-1/2 rounded-full opacity-80 hover:opacity-100"><ChevronLeft className="size-5" /></Button>
                  <Button variant="secondary" size="icon" aria-label="Следующий кадр" title="Следующий кадр (→)" onClick={() => step(1)} className="absolute right-2 top-1/2 size-10 -translate-y-1/2 rounded-full opacity-80 hover:opacity-100"><ChevronRight className="size-5" /></Button>
                </>
              )}
            </div>
          )}
        </DialogContent>
      </Dialog>
    </div>
  )
}

/**
 * Кадр в просмотрщике. Оригиналы тяжёлые, и браузер держит прежнюю картинку, пока не загрузится новая, поэтому после клика «Следующий кадр» ничего
 * не менялось секундами. Здесь сразу показывается превью (оно уже в кэше от ленты кадров) со спиннером, а оригинал плавно проявляется поверх, когда загрузился.
 * Не загрузился оригинал: остаётся превью. Когда оригинал загрузился, превью гаснет: оно растянуто под 16:9 и иначе торчало по бокам узкого кадра (4:3), вместо обычного фона окна.
 */
function ShotView({ shot, alt }: { shot: { original: string; preview: string }; alt: string }) {
  const [state, setState] = useState<'loading' | 'done' | 'failed'>('loading')
  return (
    <>
      <img src={shot.preview || shot.original} alt="" aria-hidden referrerPolicy="no-referrer" className={cn('max-h-[75vh] w-full rounded-md object-contain transition-opacity duration-200', state === 'done' && 'opacity-0')} />
      <img src={shot.original} alt={alt} referrerPolicy="no-referrer" onLoad={() => setState('done')} onError={() => setState('failed')}
        className={cn('absolute inset-0 h-full w-full rounded-md object-contain transition-opacity duration-200', state === 'done' ? 'opacity-100' : 'opacity-0')} />
      {state === 'loading' && <Loader2 aria-label="Загрузка кадра" className="absolute left-1/2 top-1/2 size-8 -translate-x-1/2 -translate-y-1/2 animate-spin text-white/90 drop-shadow" />}
    </>
  )
}

/** Круглая картинка персонажа/человека. pending: настоящий адрес ещё догружается, временный REST-путь не рисуем (у новых записей там заглушка), вместо него плитка-ожидание. */
function PersonArt({ src, pending, name }: { src: string; pending: boolean | undefined; name: string }) {
  const [bad, setBad] = useState(false)
  useEffect(() => setBad(false), [src])
  if (pending) return <div className="sk size-full" />
  return src && !bad
    ? <img src={src} alt="" loading="lazy" decoding="async" referrerPolicy="no-referrer" onError={() => setBad(true)} className="size-full object-cover" />
    : <>{name.charAt(0)}</>
}

function People({ id, title, who, items, loading }: { id: string; title: string; who: 'person' | 'character'; items: Person[]; loading: boolean }) {
  const { open } = useDesk()
  return (
    <section id={id} className="mt-3 scroll-mt-5">
      <h3 className="section-heading mb-2 text-lg font-semibold">{title}</h3>
      {!loading && !items.length && <p className="text-sm text-muted-foreground">Нет данных</p>}
      <div className="scroll-rail flex gap-3 overflow-x-auto pb-1">
        {items.map((p) => {
          const body = (
            <>
              <div className="mb-1.5 flex size-[88px] items-center justify-center overflow-hidden rounded-full border border-border bg-secondary text-2xl transition group-hover:border-primary/60"><PersonArt src={p.image} pending={p.imagePending} name={p.nameRu} /></div>
              <p className="line-clamp-2 text-xs font-medium">{p.nameRu}</p><p className="mt-0.5 line-clamp-2 text-[11px] leading-tight text-muted-foreground">{p.roles.join(', ')}</p>
            </>)
          // у студии (id -1) своей страницы нет
          return p.id > 0
            ? <button key={`${p.id}-${p.roles[0]}`} title="Открыть страницу" onClick={(e) => open({ kind: 'person', id: p.id, who, title: p.nameRu, poster: p.imagePending ? undefined : p.image }, e.ctrlKey || e.metaKey)} className="group w-[104px] shrink-0 text-left outline-none focus-visible:ring-2 focus-visible:ring-primary">{body}</button>
            : <div key={`${p.id}-${p.roles[0]}`} className="w-[104px] shrink-0">{body}</div>
        })}
      </div>
    </section>
  )
}

/** Порядок просмотра: вся франшиза по дате выхода (Shikimori). Показывается, если в ней больше одного тайтла. */
function Chain({ id, items }: { id: number; items: Anime[] }) {
  const { open } = useDesk()
  if (items.length < 2) return null
  return (
    <section id={`order-${id}`} className="mt-3 scroll-mt-5"><h2 className="section-heading mb-2 text-lg font-semibold">Порядок просмотра</h2>
      <div className="scroll-rail flex items-center gap-2 overflow-x-auto pb-1">
        {items.map((a, i) => (
          <div key={a.id} className="flex shrink-0 items-center gap-2">
            {i > 0 && <ChevronRight className="size-4 text-muted-foreground" />}
            <Button variant="outline" onClick={() => open({ kind: 'title', id: a.id, title: a.title, poster: a.poster || a.posterPreview })} className={cn('h-auto max-w-64 justify-start whitespace-normal px-3 py-2 text-left', a.id === id && 'border-primary bg-primary/10')}>
              <span className="text-primary">{i + 1}</span><span><span className="block text-xs text-primary">{a.kind}{a.year ? ` · ${a.year}` : ''}</span><span className="line-clamp-2 text-xs">{a.title}</span></span>
            </Button>
          </div>))}
      </div>
    </section>
  )
}
