import { ExternalLink } from 'lucide-react'
import { useRates, usePersonPage } from './hooks'
import { useDesk } from './store'
import { AnimeCard, ErrorNote, PosterArt } from './Poster'
import { BackButton } from './BackButton'
import { SpoilerDescription } from './Spoilers'
import type { Person, Work } from './types'

/**
 * Страница человека (режиссёр, автор, сэйю…) или персонажа (клик по карточке в «Деталях»):
 * информация (имена), роли в аниме и манге, ряд тайтлов. У персонажа вместо ролей: описание и кто озвучивает.
 */
export function PersonDetailsPage({ id, who, title }: { id: number; who: 'person' | 'character'; title?: string }) {
  const q = usePersonPage(who, id)
  const d = q.data
  const { byAnime } = useRates()
  const fallbackTitle = title || (who === 'character' ? `Персонаж ${id}` : `Человек ${id}`)

  if (q.isLoading) return <div className="page-in p-10"><div className="sk h-8 w-1/3 rounded" /><div className="sk mt-6 h-40 rounded-xl" /></div>
  if (q.error || !d) return <div className="page-in p-8"><ErrorNote error={q.error ?? new Error('Не найдено')} onRetry={() => void q.refetch()} /></div>

  const info: [string, string][] = [
    ['По-английски', d.name], ['По-японски', d.japanese], ['Другое имя', d.altname],
    ['Деятельность', d.jobTitle], ['Дата рождения', d.birthOn],
  ].filter((r): r is [string, string] => !!r[1])

  return (
    <div className="page-in pb-12">
      <div className="px-6 pt-6 md:px-10">
        <BackButton fallback={{ kind: 'catalog' }} className="mb-3" />
        <div className="flex items-center gap-5">
          <PosterArt src={d.image} alt={d.nameRu || fallbackTitle} className="size-20 shrink-0 rounded-full border border-border" />
          <div className="min-w-0">
            <h1 className="text-2xl font-bold leading-tight">{d.nameRu || fallbackTitle}</h1>
            <p className="mt-1 text-xs text-muted-foreground">{d.kind === 'character' ? 'Персонаж' : 'Создатель, сэйю'}</p>
          </div>
        </div>
      </div>

      <div className="mx-6 mt-3 grid gap-4 md:mx-10 md:grid-cols-2">
        <section>
          <h2 className="section-heading mb-2 text-lg font-semibold">Информация</h2>
          <dl className="space-y-1.5 text-sm">
            {info.map(([k, v]) => <div key={k}><dt className="text-xs text-muted-foreground">{k}:</dt><dd>{v}</dd></div>)}
            {d.website && <div><dt className="text-xs text-muted-foreground">Сайт:</dt><dd><a href={d.website} target="_blank" rel="noreferrer" className="inline-flex items-center gap-1 text-primary hover:underline">{d.website}<ExternalLink className="size-3" /></a></dd></div>}
          </dl>
        </section>
        {d.groupedRoles.length > 0 && (
          <section>
            <h2 className="section-heading mb-2 text-lg font-semibold">Роли в аниме и манге</h2>
            <dl className="space-y-1.5 text-sm">{d.groupedRoles.map((r) => <div key={r.role}><dt className="text-xs text-muted-foreground">{r.role}:</dt><dd>{r.count}</dd></div>)}</dl>
          </section>
        )}
      </div>

      {d.description && <section className="mx-6 mt-3 md:mx-10"><h2 className="section-heading mb-2 text-lg font-semibold">Описание</h2><SpoilerDescription text={d.description} parts={d.descriptionParts} /></section>}
      {d.voice.length > 0 && <VoiceRow items={d.voice} />}

      <Row title="Аниме" count={d.anime.length} empty="Аниме нет">
        {d.anime.map((a) => <div key={a.id} className="w-44 shrink-0"><AnimeCard a={a} rate={byAnime.get(a.id)} />{a.roles.length > 0 && <p className="mt-1 line-clamp-2 text-[11px] text-primary">{a.roles.join(', ')}</p>}</div>)}
      </Row>
      {d.manga.length > 0 && <Row title="Манга" count={d.manga.length} empty="">{d.manga.map((m) => <MangaCard key={m.id} m={m} />)}</Row>}
    </div>
  )
}

/** Ряд карточек в одну строку с горизонтальной прокруткой. */
function Row({ title, count, empty, children }: { title: string; count: number; empty: string; children: React.ReactNode }) {
  return (
    <section className="mx-6 mt-3 md:mx-10">
      <h2 className="section-heading mb-2 text-lg font-semibold">{title} <span className="text-sm font-normal text-muted-foreground">{count || ''}</span></h2>
      {!count && empty && <p className="text-sm text-muted-foreground">{empty}</p>}
      <div className="scroll-rail flex gap-3 overflow-x-auto pb-1">{children}</div>
    </section>
  )
}

/** Манга: страницы тайтла в приложении нет (оно про аниме), карточка открывает Shikimori в браузере. */
function MangaCard({ m }: { m: Work }) {
  return (
    <a href={m.url} target="_blank" rel="noreferrer" title="Открыть на Shikimori" className="group w-44 shrink-0 text-left outline-none">
      <div className="poster-shadow aspect-[2/3] overflow-hidden rounded-md ring-1 ring-border transition group-hover:ring-primary/50 group-focus-visible:ring-2 group-focus-visible:ring-primary"><PosterArt src={m.poster || m.posterPreview} alt={m.title} className="h-full w-full" /></div>
      <div className="mt-1.5 line-clamp-2 text-[13px] font-medium leading-tight">{m.title}</div>
      <div className="mt-0.5 text-[11px] text-muted-foreground">{[m.kind, m.year || null].filter(Boolean).join(' · ')}</div>
      {m.roles.length > 0 && <p className="mt-1 line-clamp-2 text-[11px] text-primary">{m.roles.join(', ')}</p>}
    </a>
  )
}

function VoiceRow({ items }: { items: Person[] }) {
  const { open } = useDesk()
  return (
    <section className="mx-6 mt-3 md:mx-10">
      <h2 className="section-heading mb-2 text-lg font-semibold">Озвучивают</h2>
      <div className="scroll-rail flex gap-3 overflow-x-auto pb-1">
        {items.map((p) => (
          <button key={p.id} onClick={(e) => open({ kind: 'person', id: p.id, who: 'person', title: p.nameRu, poster: p.image }, e.ctrlKey || e.metaKey)} className="w-[104px] shrink-0 text-left">
            <PosterArt src={p.image} alt={p.nameRu} className="mb-1.5 size-[88px] rounded-full border border-border" />
            <p className="line-clamp-2 text-xs font-medium">{p.nameRu}</p>
          </button>))}
      </div>
    </section>
  )
}
