import { useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { Check, ExternalLink, Loader2, Smartphone, UserRound } from 'lucide-react'
import { bridge } from '@/api/http'
import { clog } from '@/lib/clog'
import { QrLoginPanel } from '../login/QrLoginPanel'
import { shiki } from './api'
import { useShikiStatus } from './hooks'
import { Button } from './ui/button'

const inp = 'h-10 w-full rounded-md border border-input bg-card px-3 text-sm outline-none focus:border-primary'
const msg = (e: unknown) => (e instanceof Error ? e.message : String(e))

/**
 * Вход в Shikimori одним экраном, без вкладок и вложенных страниц: сразу кнопки входа (окно сайта Shikimori, QR с телефона, ник).
 * Один и тот же компонент стоит на приветственной странице и в окне «Подключить Shikimori» из настроек.
 * `onDone`: вход (или «только список по нику») выполнен.
 */
export function ShikiLogin({ onDone }: { onDone: () => void }) {
  const qc = useQueryClient()
  const st = useShikiStatus().data
  const [cid, setCid] = useState('')
  const [secret, setSecret] = useState('')
  const [code, setCode] = useState('')
  const [nick, setNick] = useState('')
  const [showNick, setShowNick] = useState(false)
  const [busy, setBusy] = useState(false)
  const [err, setErr] = useState<string | null>(null)
  const [opened, setOpened] = useState(false)
  const [qr, setQr] = useState(false)

  const run = async (fn: () => Promise<unknown>, done?: () => void) => {
    if (busy) return
    setBusy(true); setErr(null)
    try { await fn(); await qc.invalidateQueries({ queryKey: ['shiki'] }); done?.() } catch (e) { setErr(msg(e)) } finally { setBusy(false) }
  }
  const connected = !!st && st.mode !== 'none'
  const nativeLogin = bridge()?.shikiLogin   // в Electron вход идёт в окне сайта Shikimori, код перехватывается сам
  const signIn = () => run(async () => {
    clog.info('shiki', 'вход: нажата кнопка, запрашиваю адрес авторизации')
    try {
      const { url, redirectUri } = await shiki.authUrl('app')
      clog.info('shiki', 'вход: адрес получен, открываю окно', { redirectUri })
      const res = await nativeLogin!(url, redirectUri)
      clog.info('shiki', 'вход: окно вернуло результат', { code: !!res.code, error: res.error, cancelled: !!res.cancelled })
      if (res.cancelled) return
      if (!res.code) throw new Error(res.error || 'Shikimori не вернул код')
      await shiki.authCode(res.code, 'app')
      clog.info('shiki', 'вход: код обменян на токен')
      onDone()
    } catch (e) {
      clog.error('shiki', 'вход: ошибка', { message: msg(e) })
      throw e
    }
  })
  const nickBlock = (
    <div className="space-y-2">
      {showNick ? (
        <>
          <p className="text-xs text-muted-foreground">Для открытого списка: можно смотреть списки и прогресс, менять их нельзя.</p>
          <div className="flex gap-2">
            <input className={inp} placeholder="Ник на Shikimori" value={nick} aria-label="Ник на Shikimori" onChange={(e) => setNick(e.target.value)}
              onKeyDown={(e) => { if (e.key === 'Enter' && nick.trim()) void run(() => shiki.setNick(nick), onDone) }} />
            <Button variant="outline" className="h-10 shrink-0" disabled={busy || !nick.trim()} onClick={() => void run(() => shiki.setNick(nick), onDone)}>Показать список</Button>
          </div>
        </>
      ) : (
        <Button variant="ghost" size="sm" className="text-muted-foreground" onClick={() => setShowNick(true)}><UserRound />Только список по нику, без входа</Button>
      )}
    </div>
  )

  return (
    <div className="space-y-4 text-sm">
      {connected && (
        <div className="flex items-center justify-between rounded-md bg-secondary px-3 py-2">
          <span className="flex items-center gap-2"><Check className="size-4 text-primary" />{st.nickname ?? 'Аккаунт'} · {st.mode === 'oauth' ? 'вход выполнен' : 'только чтение'}</span>
          <Button variant="ghost" size="sm" disabled={busy} onClick={() => void run(() => shiki.logout())}>Отключить</Button>
        </div>
      )}
      {!st?.appConfigured ? (
        <div className="space-y-3">
          <p className="text-muted-foreground">Создайте своё приложение на Shikimori (раздел «OAuth-приложения»): <b>Redirect URI</b> — <code className="rounded bg-secondary px-1">urn:ietf:wg:oauth:2.0:oob</code>, права <b>user_rates</b>. Ключи хранятся только на этом компьютере, в зашифрованном виде.</p>
          <input className={inp} placeholder="Client ID" value={cid} onChange={(e) => setCid(e.target.value)} />
          <input className={inp} placeholder="Client Secret" type="password" autoComplete="off" value={secret} onChange={(e) => setSecret(e.target.value)} />
          <Button disabled={busy || !cid.trim() || !secret.trim()} onClick={() => void run(() => shiki.setApp(cid, secret))}>{busy && <Loader2 className="animate-spin" />}Сохранить ключи</Button>
        </div>
      ) : qr ? (
        <div className="space-y-3">
          <QrLoginPanel kind="shiki" onSuccess={() => { void qc.invalidateQueries({ queryKey: ['shiki'] }); setQr(false); onDone() }} />
          <Button variant="ghost" size="sm" onClick={() => setQr(false)}>Назад</Button>
        </div>
      ) : (
        <div className="space-y-3">
          {nativeLogin ? (
            <>
              <Button className="h-12 w-full text-base" disabled={busy} onClick={() => void signIn()}>{busy ? <Loader2 className="animate-spin" /> : <ExternalLink />}Войти через Shikimori</Button>
              <p className="text-xs text-muted-foreground">Откроется сайт Shikimori: войдите там и разрешите доступ. Пароль приложению не передаётся.</p>
            </>
          ) : (
            <>
              <Button className="h-12 w-full text-base" disabled={busy} onClick={() => void run(async () => { window.open((await shiki.authUrl('oob')).url, '_blank'); setOpened(true) })}><ExternalLink />Открыть страницу авторизации</Button>
              <div className="flex gap-2">
                <input className={inp} placeholder="Код авторизации" aria-label="Код авторизации" value={code} onChange={(e) => setCode(e.target.value)} disabled={!opened && !code} />
                <Button className="h-10 shrink-0" disabled={busy || !code.trim()} onClick={() => void run(() => shiki.authCode(code, 'oob'), () => { setCode(''); onDone() })}>{busy && <Loader2 className="animate-spin" />}Войти</Button>
              </div>
            </>
          )}
          <Button variant="outline" className="h-11 w-full" onClick={() => setQr(true)}><Smartphone />Войти с телефона (QR)</Button>
          {nickBlock}
        </div>
      )}
      {err && <p className="rounded-md border border-destructive/40 bg-destructive/10 p-2 text-xs">{err}</p>}
    </div>
  )
}
