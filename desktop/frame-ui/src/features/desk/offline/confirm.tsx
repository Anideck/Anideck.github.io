import { useEffect, useState } from 'react'
import { Button } from '../ui/button'
import { Dialog, DialogContent, DialogDescription, DialogTitle } from '../ui/dialog'

interface Ask { title: string; done: (ok: boolean) => void }
let show: ((a: Ask) => void) | null = null

/** Подтверждение удаления: фокус по умолчанию на «Отмена». */
export const askDelete = (title: string): Promise<boolean> => new Promise((done) => (show ? show({ title, done }) : done(window.confirm(title))))

export function ConfirmHost() {
  const [ask, setAsk] = useState<Ask | null>(null)
  useEffect(() => { show = setAsk; return () => { show = null } }, [])
  if (!ask) return null
  const close = (ok: boolean) => { ask.done(ok); setAsk(null) }
  return (
    <Dialog open onOpenChange={(o) => !o && close(false)}>
      <DialogContent className="max-w-sm">
        <DialogTitle>{ask.title}</DialogTitle>
        <DialogDescription>Файлы удалятся с устройства (в корзину).</DialogDescription>
        <div className="mt-4 flex justify-end gap-2"><Button variant="ghost" autoFocus onClick={() => close(false)}>Отмена</Button><Button variant="destructive" onClick={() => close(true)}>Удалить</Button></div>
      </DialogContent>
    </Dialog>
  )
}
