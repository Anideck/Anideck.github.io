import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { ChevronRight } from 'lucide-react'
import { a365 } from '@/features/anime365/a365api'
import { setPrefs, usePrefs } from '@/lib/prefs'
import { useShikiStatus } from '../hooks'
import { savedToast } from './save'

/** «Дополнительно»: адрес relay и текущие хосты Shikimori и Anime365. Только для диагностики, поэтому свёрнуто. */
export function AdvancedBlock() {
  const p = usePrefs()
  const sh = useShikiStatus().data
  const a3 = useQuery({ queryKey: ['a365', 'status'], queryFn: a365.status, retry: false }).data
  const [relay, setRelay] = useState(p.relayUrl)
  const commit = () => { const v = relay.trim(); if (v !== p.relayUrl) { setPrefs({ relayUrl: v }); savedToast() } }
  const dd = 'select-text break-all font-mono text-xs'
  return (
    <details className="group">
      <summary className="flex cursor-pointer list-none items-center gap-2 text-sm outline-none [&::-webkit-details-marker]:hidden"><ChevronRight className="size-4 transition group-open:rotate-90" />Адреса и диагностика</summary>
      <div className="mt-3 space-y-3">
        <label className="block text-sm">Адрес relay
          <input value={relay} onChange={(e) => setRelay(e.target.value)} onBlur={commit} onKeyDown={(e) => { if (e.key === 'Enter') commit() }} placeholder="https://" spellCheck={false} aria-label="Адрес relay"
            className="mt-1 block h-8 w-full max-w-md rounded-md border border-border bg-input px-3 text-xs outline-none focus:border-ring" />
          <span className="mt-1 block text-[11px] text-muted-foreground">Пока без эффекта: relay в десктопе не используется. Значение сохраняется.</span>
        </label>
        <dl className="grid max-w-md grid-cols-[8rem_1fr] gap-x-3 gap-y-1.5 text-sm">
          <dt className="text-muted-foreground">Shikimori</dt><dd className={dd}>{sh?.host ?? '—'}</dd>
          <dt className="text-muted-foreground">Anime365</dt><dd className={dd}>{a3?.siteHost ?? '—'}</dd>
          <dt className="text-muted-foreground">Anime365, вход</dt><dd className={dd}>{a3?.loginHost ?? '—'}</dd>
        </dl>
      </div>
    </details>)
}
