import { useEffect, useRef, useState } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Loader2 } from 'lucide-react'
import { a365, A365Error } from '../anime365/a365api'
import { QrLoginPanel } from '../login/QrLoginPanel'
import { ShikiLogin } from './ShikiLogin'
import { usePrefs } from '@/lib/prefs'
import { GATE_ALLOW_SKIP, gateCopy, needsLogin } from './shikiAccess'
import { useDesk } from './store'
import { Button } from './ui/button'
import { Dialog, DialogContent, DialogDescription, DialogTitle } from './ui/dialog'
import { cn } from './cn'

const inp = 'h-9 w-full rounded-md border border-input bg-card px-3 text-sm outline-none focus:border-primary'
const msg = (e: unknown) => (e instanceof Error ? e.message : String(e))

/** Подключение Shikimori из настроек и со страниц, где нужен список: тот же вход, что на приветственной странице (см. ShikiLogin). */
export function ConnectDialog() {
  const { connectOpen, setConnectOpen, access, gate, closeGate } = useDesk()
  const open = connectOpen || gate
  const nag = needsLogin(access)                    // не вошли (или вход неполный/истёк): объясняем, чем это грозит
  const copy = gateCopy(access)
  const close = () => { if (gate) closeGate(false); else setConnectOpen(false) }
  return (
    <Dialog open={open} onOpenChange={(o) => { if (!o) close() }}>
      <DialogContent className="max-w-lg">
        <DialogTitle>{nag ? copy.title : 'Shikimori'}</DialogTitle>
        <DialogDescription>{nag ? copy.body : 'Списки аниме, оценки и прогресс берутся с вашего аккаунта Shikimori.'}</DialogDescription>
        {open && <ShikiLogin onDone={() => { if (gate) closeGate(true); else setConnectOpen(false) }} />}
        {gate && GATE_ALLOW_SKIP && (
          <Button variant="ghost" size="sm" className="self-start text-muted-foreground" onClick={() => closeGate(true)}>Смотреть без входа: серия не отметится, прогресс не сохранится</Button>
        )}
      </DialogContent>
    </Dialog>
  )
}

/** Напоминание о входе при каждом запуске приложения, пока вход в Shikimori не выполнен (первый запуск закрывает приветственная страница). */
export function LoginNag() {
  const { access, setConnectOpen } = useDesk()
  const { welcomed } = usePrefs()
  const done = useRef(false)
  useEffect(() => {
    if (welcomed && !done.current && needsLogin(access)) { done.current = true; setConnectOpen(true) }
  }, [welcomed, access, setConnectOpen])
  return null
}

/** Вход в Anime365 (нужен для просмотра: подписка). Пароль не сохраняется, хранится только сессия. */
export function A365LoginDialog() {
  const { a365LoginOpen, setA365LoginOpen } = useDesk()
  const qc = useQueryClient()
  const status = useQuery({ queryKey: ['a365', 'status'], queryFn: a365.status, retry: false })
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [mode, setMode] = useState<'qr' | 'keys'>('keys')   // по умолчанию ручной ввод; QR с телефона — вторая вкладка
  const [busy, setBusy] = useState(false)
  const [err, setErr] = useState<string | null>(null)
  const done = () => { void qc.invalidateQueries({ queryKey: ['a365'] }); void qc.invalidateQueries({ queryKey: ['desk'] }); setA365LoginOpen(false) }
  const submit = async () => {
    if (busy) return
    setBusy(true); setErr(null)
    try { await a365.login(email, password); setPassword(''); await qc.invalidateQueries({ queryKey: ['a365'] }); await qc.invalidateQueries({ queryKey: ['desk'] }); setA365LoginOpen(false) }
    catch (e) { setErr(e instanceof A365Error ? e.message : msg(e)) } finally { setBusy(false) }
  }
  return (
    <Dialog open={a365LoginOpen} onOpenChange={setA365LoginOpen}>
      <DialogContent className="max-w-md">
        <DialogTitle>Вход в Anime365</DialogTitle>
        <DialogDescription>Нужен для просмотра серий. Вход идёт на {status.data?.loginHost ?? 'сайт Anime365'}; пароль не сохраняется.</DialogDescription>
        <div className="flex gap-1 rounded-md bg-secondary p-0.5 text-xs" role="tablist">
          {([['keys', 'С клавиатуры'], ['qr', 'С телефона (QR)']] as const).map(([k, l]) => (
            <Button key={k} role="tab" aria-selected={mode === k} variant="ghost" size="sm" onClick={() => setMode(k)} className={cn('h-7 flex-1 rounded', mode === k ? 'bg-primary text-primary-foreground hover:bg-primary/90 hover:text-primary-foreground' : 'text-muted-foreground')}>{l}</Button>
          ))}
        </div>
        {mode === 'qr' ? a365LoginOpen && <QrLoginPanel kind="a365" onSuccess={done} /> : (
        <form className="space-y-3" onSubmit={(e) => { e.preventDefault(); void submit() }}>
          <input className={inp} type="email" autoComplete="username" placeholder="E-mail" value={email} onChange={(e) => setEmail(e.target.value)} />
          <input className={inp} type="password" autoComplete="current-password" placeholder="Пароль" value={password} onChange={(e) => setPassword(e.target.value)} />
          <Button type="submit" disabled={busy || !email.trim() || !password}>{busy && <Loader2 className="animate-spin" />}Войти</Button>
        </form>)}
        {err && <p className="rounded-md border border-destructive/40 bg-destructive/10 p-2 text-xs">{err}</p>}
      </DialogContent>
    </Dialog>
  )
}
