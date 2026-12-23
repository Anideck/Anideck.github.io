import { useQueryClient } from '@tanstack/react-query'
import { Play, Trash2 } from 'lucide-react'
import { useDesk } from '../store'
import { useRates } from '../hooks'
import { Button } from '../ui/button'
import { plural, type LibTitle } from './api'
import { askDelete } from './confirm'
import { Poster, removeEpisodes } from './Downloaded'
import { playDownloaded } from './play'

/** Карточка тайтла без сети: только то, что лежит на диске. */
export function OfflineTitle({ t }: { t: LibTitle }) {
  const qc = useQueryClient()
  const { play } = useDesk()
  const watched = useRates().byAnime.get(t.malId)?.episodes ?? 0
  const next = t.episodes.find((e) => Number(e.number) > watched) ?? t.episodes[0]
  return (
    <div className="page-in p-6 md:p-10">
      <div className="mb-8 flex flex-wrap gap-6">
        <Poster t={t} className="aspect-[2/3] w-44 rounded-md" />
        <div>
          <h1 className="mb-2 text-3xl font-bold">{t.title}</h1>
          <p className="mb-4 text-sm text-muted-foreground">{navigator.onLine ? 'Нет связи с Shikimori' : 'Без сети'}. {t.episodes.length} {plural(t.episodes.length)} на устройстве</p>
          {next ? <Button onClick={() => void playDownloaded(t, next.number, play)}><Play />Смотреть серию {next.number}</Button> : <Button disabled>Нет скачанных серий</Button>}
        </div>
      </div>
      {t.episodes.map((e) => (
        <div key={e.path} className="flex max-w-xl items-center gap-1 border-b border-border">
          <Button variant="ghost" className="flex-1 justify-between" onClick={() => void playDownloaded(t, e.number, play)}><span>Серия {e.number}</span><span className="text-xs text-muted-foreground">{e.label}</span></Button>
          <Button variant="ghost" size="icon" aria-label={`Удалить серию ${e.number} с устройства`} onClick={async () => { if (await askDelete(`Удалить серию ${e.number}?`)) { await removeEpisodes([e]); void qc.invalidateQueries({ queryKey: ['dl'] }) } }}><Trash2 className="size-4" /></Button>
        </div>
      ))}
    </div>
  )
}
