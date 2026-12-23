import { useMemo } from 'react'
import { loadTitleType } from '../anime365/a365api'
import type { GenTarget } from '../anime/useSubsGen'
import { BackButton } from './BackButton'
import { EpisodeStudio } from './EpisodeStudio'
import { useDesk, type Page } from './store'

/**
 * Страница серии: слева «Источник» (серия на диске, выбор перевода, скачивание), справа «Субтитры» (оригинал, русский перевод)
 * и «Расширенно» (глоссарий, ИИ-правка). Из режима выбора на странице тайтла открывается со всеми выбранными сериями:
 * стрелки листают их, «Скачать все» ставит их в очередь.
 */
export function EpisodePage({ page }: { page: Extract<Page, { kind: 'episode' }> }) {
  const { back } = useDesk()
  const wanted = useMemo(() => loadTitleType(page.animeId), [page.animeId])      // вкладка перевода со страницы тайтла («Озвучка», «Рус. сабы»…): список открывается сразу на нём
  const fallback: Page = page.animeId > 0 ? { kind: 'title', id: page.animeId } : { kind: 'catalog' }
  const target: GenTarget = { seriesId: page.seriesId, seriesTitle: page.seriesTitle, episodeId: page.id, number: page.number, malId: page.animeId > 0 ? page.animeId : undefined, poster: page.poster }   // animeId = id Shikimori = MAL id
  return (
    <div className="page-in mx-auto flex w-full max-w-[1120px] flex-col gap-4 px-6 pb-14 pt-4 md:px-10">
      <BackButton fallback={fallback} />
      <EpisodeStudio target={target} batch={page.batch} wanted={wanted} onClose={() => back(fallback)} />
    </div>
  )
}
