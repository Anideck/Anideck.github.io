import { useCallback, useState } from 'react'
import { useApiEvents, type ApiEvent, type VideoItem } from '@/api'
import { Desk } from '@/features/desk/Desk'
import type { PlayFn } from '@/features/desk/play'
import { UpdateBanner } from '@/features/desk/UpdateBanner'
import { Player } from '@/features/player/Player'
import { Toasts, toast } from '@/lib/toast'

/** Главный экран приложения — десктоп Anime365/Shikimori (features/desk). Серии играет штатный плеер Anideck поверх него. */
export function App() {
  const [video, setVideo] = useState<VideoItem | null>(null)
  const [playlist, setPlaylist] = useState<VideoItem[]>([])   // очередь серий — для «следующей»
  const [trailer, setTrailer] = useState(false)             // трейлер YouTube: плеер без прогресса, таймкодов, VOT и плейлистов
  const [playKey, setPlayKey] = useState(0)                   // новый запуск при открытом плеере пересоздаёт плеер
  const play = useCallback<PlayFn>((v, list, opts) => { setPlaylist(list); setTrailer(typeof opts === 'object' && !!opts.trailer); setVideo(v); setPlayKey((k) => k + 1) }, [])
  const onNotice = useCallback((e: Extract<ApiEvent, { type: 'notice' }>) => toast(e.message, e.level === 'error' ? 'error' : e.level === 'warn' ? 'warn' : 'info'), [])
  useApiEvents(onNotice)
  return (
    <>
      <Desk playerOpen={!!video} onPlay={play} />
      {video && <Player key={playKey} anime trailer={trailer} video={video} playlist={playlist} onClose={() => { setVideo(null); setPlaylist([]); setTrailer(false) }} />}
      <UpdateBanner />
      <Toasts />
    </>)
}
