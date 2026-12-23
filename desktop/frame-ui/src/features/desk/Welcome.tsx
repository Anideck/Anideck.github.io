import { useState, type CSSProperties } from 'react'
import { Check, Gift, KeyRound } from 'lucide-react'
import { setPrefs, usePrefs } from '@/lib/prefs'
import { ShikiLogin } from './ShikiLogin'
import { useShikiStatus } from './hooks'
import { useDesk } from './store'
import { Button } from './ui/button'

/** Белое «облачко» светлой темы в любой теме приложения: внутри него все цвета берутся из светлой палитры. */
const CLOUD: CSSProperties & Record<string, string> = {
  '--background': 'oklch(0.957 0.006 154)', '--foreground': 'oklch(0.232 0.018 158)', '--card': 'oklch(1 0 0)', '--card-foreground': 'oklch(0.232 0.018 158)',
  '--popover': 'oklch(1 0 0)', '--popover-foreground': 'oklch(0.232 0.018 158)', '--primary': 'oklch(0.523 0.135 144)', '--primary-foreground': 'oklch(1 0 0)',
  '--secondary': 'oklch(0.925 0.026 145)', '--secondary-foreground': 'oklch(0.232 0.018 158)', '--muted': 'oklch(0.925 0.026 145)', '--muted-foreground': 'oklch(0.399 0.021 153)',
  '--accent': 'oklch(0.881 0.043 147)', '--accent-foreground': 'oklch(0.232 0.018 158)', '--border': 'oklch(0.909 0.012 145)', '--input': 'oklch(0.85 0.015 145)', '--ring': 'oklch(0.629 0.154 144)',
  '--destructive': 'oklch(0.55 0.2 25)', '--destructive-foreground': 'oklch(0.98 0 0)', color: 'oklch(0.232 0.018 158)',
}

/**
 * Приветствие первого запуска: страница с названием приложения сверху, фоном как у страниц тайтлов и крупным белым облаком по центру.
 * Шаг 1: «Вход в Shikimori», все способы входа сразу в облаке, без отдельных окон. Шаг 2: «Откуда смотреть?» (Anime365 или бесплатные источники).
 * Выбор пишется в настройки (`source`, потом меняется в Настройки → Источники), `welcomed` больше страницу не показывает.
 * Окно входа в Anime365 открывается поверх (у него z-50, у приветствия z-40).
 */
export function Welcome() {
  const { welcomed } = usePrefs()
  const { setA365LoginOpen } = useDesk()
  const st = useShikiStatus().data
  const [step, setStep] = useState<1 | 2>(1)
  if (welcomed) return null
  const connected = !!st && st.mode !== 'none'
  const finish = (source: 'anime365' | 'free') => {
    setPrefs({ source, welcomed: true })
    if (source === 'anime365') setA365LoginOpen(true)   // подписка у Anime365: сразу предлагаем войти
  }
  const choice = 'flex h-auto flex-1 flex-col items-start gap-1 whitespace-normal rounded-2xl border border-input bg-card p-5 text-left text-foreground hover:border-primary hover:bg-card'
  return (
    <div role="dialog" aria-label="Добро пожаловать" className="absolute inset-0 z-40 flex flex-col items-center overflow-auto bg-background px-4 py-10">
      <div className="mb-8 mt-auto text-center">
        <h1 className="text-5xl font-black tracking-tight text-foreground"><span className="text-primary">Ani</span>deck</h1>
      </div>
      <div style={CLOUD} className="mb-auto w-[min(600px,100%)] rounded-[2rem] bg-white p-8 shadow-2xl sm:p-10">
        <p className="text-xs text-muted-foreground">Шаг {step} из 2</p>
        <h2 className="mt-1 text-3xl font-bold">{step === 1 ? 'Вход в Shikimori' : 'Откуда смотреть?'}</h2>
        <p className="mb-6 mt-2 text-sm text-muted-foreground">
          {step === 1 ? 'Списки аниме, оценки и прогресс берутся с вашего аккаунта.' : 'Источник можно сменить потом: Настройки → Источники и аккаунты.'}
        </p>
        {step === 1 ? (
          <div className="space-y-4">
            <ShikiLogin onDone={() => setStep(2)} />
            <div className="flex items-center justify-between border-t border-border pt-4">
              <span className="flex items-center gap-1.5 text-xs text-muted-foreground">{connected && <><Check className="size-3.5 text-primary" />Аккаунт подключён</>}</span>
              {connected
                ? <Button variant="default" size="sm" onClick={() => setStep(2)}>Далее</Button>
                : <span className="max-w-[16rem] text-right text-xs text-muted-foreground">Без входа дальше нельзя: отметки серий и прогресс живут в аккаунте и идут на все ваши устройства.</span>}
            </div>
          </div>
        ) : (
          <div className="flex flex-col gap-3 sm:flex-row">
            <Button variant="ghost" className={choice} onClick={() => finish('anime365')}>
              <KeyRound className="size-5 text-primary" />
              <span className="text-sm font-semibold">Anime365</span>
              <span className="text-xs font-normal text-muted-foreground">Нужна подписка. Выбор перевода, субтитры и скачивание серий.</span>
            </Button>
            <Button variant="ghost" className={choice} onClick={() => finish('free')}>
              <Gift className="size-5 text-primary" />
              <span className="text-sm font-semibold">Бесплатные источники</span>
              <span className="text-xs font-normal text-muted-foreground">AniLiberty, AnimeVost, AnimeON, Mikai и Unimay (русские и украинские озвучки). Вход в сам источник не нужен.</span>
            </Button>
          </div>
        )}
      </div>
    </div>
  )
}
