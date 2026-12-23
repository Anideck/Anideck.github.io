import { useEffect, useState } from 'react'
import { Download, Loader2 } from 'lucide-react'
import { installNow, later, mb, skipVersion, startUpdates, useUpdateOffer } from '@/lib/updates'
import { Button } from './ui/button'

/** Плашка «Обновление готово» в правом нижнем углу. Само обновление уже скачано и распаковано: кнопка только перезапускает. */
export function UpdateBanner() {
  useEffect(() => startUpdates(), [])
  const a = useUpdateOffer()
  const [busy, setBusy] = useState(false)
  if (!a) return null
  const go = async () => { setBusy(true); try { await installNow() } finally { setBusy(false) } }
  return (
    <div role="dialog" aria-label="Обновление Anideck" className="fixed bottom-4 right-4 z-50 w-[22rem] max-w-[calc(100vw-2rem)] rounded-xl border border-border bg-card p-4 text-card-foreground shadow-2xl">
      <div className="flex items-center gap-2 font-semibold"><Download className="size-4 text-primary" />Обновление {a.version}{a.mandatory && <span className="ml-auto rounded bg-primary/15 px-1.5 py-0.5 text-xs font-medium text-primary">важное</span>}</div>
      {a.notes.length > 0 && <ul className="mt-2 max-h-40 list-disc space-y-0.5 overflow-auto pl-5 text-sm text-muted-foreground">{a.notes.map((n, i) => <li key={i}>{n}</li>)}</ul>}
      <p className="mt-2 text-xs text-muted-foreground">Уже скачано ({mb(a.sizeBytes)}). Приложение закроется на несколько секунд и откроется новой версией; настройки и списки не затрагиваются.</p>
      <div className="mt-3 flex flex-wrap gap-2">
        <Button size="sm" disabled={busy} onClick={go}>{busy && <Loader2 className="size-3.5 animate-spin" />}Перезапустить и обновить</Button>
        {!a.mandatory && <Button size="sm" variant="ghost" disabled={busy} onClick={later}>Позже</Button>}
        {!a.mandatory && <Button size="sm" variant="ghost" disabled={busy} onClick={() => skipVersion(a.versionCode)}>Пропустить</Button>}
      </div>
    </div>)
}
