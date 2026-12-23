import { useEffect, useLayoutEffect, useRef, useState } from 'react'
import { A365LoginDialog, ConnectDialog, LoginNag } from './Connect'
import { Welcome } from './Welcome'
import { CatalogPage } from './Catalog'
import { HistoryPage } from './History'
import { HomePage } from './Home'
import { ListsPage } from './Lists'
import { SettingsPage } from './settings/SettingsPage'
import { QuickSearch, SideNav, TabBar } from './Shell'
import { DeskProvider, ROOT_KINDS, TabIdCtx, useDesk, type Page, type Tab } from './store'
import { PageScrollCtx, pruneTabState, savedScroll, saveScroll } from './pageState'
import { DetailsPage } from './Details'
import { useRatesAutoRefresh } from './hooks'
import { PersonDetailsPage } from './PersonPage'
import { TitlePage } from './Title'
import { EpisodePage } from './EpisodePage'
import { OpenGate } from './OpenGate'
import { PortalRoot } from './ui/portal'
import type { PlayFn } from './play'
import { signalWindowReady } from '@/lib/windowReady'
import { NetStatus } from './offline/Net'
import { ConfirmHost } from './offline/confirm'

/** Прокрутка хранится по странице вкладки: у каталога, у каждого тайтла своя. */
const pageKey = (p: Page) => `${p.kind}:${'id' in p ? p.id : 0}:${'who' in p ? p.who : ''}`

function TabContent({ tab }: { tab: Tab }) {
  const p = tab.page
  const box = useRef<HTMLDivElement>(null)
  const restoring = useRef(false)
  const key = `${tab.id}:scroll:${pageKey(p)}`
  const ownScroll = p.kind !== 'catalog' && p.kind !== 'lists'   // у этих двух прокручивается только левая часть, внутри FilterLayout
  const onScroll = (e: React.UIEvent<HTMLDivElement>) => { if (!restoring.current) saveScroll(key, e.currentTarget.scrollTop) }
  // Сменилась страница вкладки: «Назад» возвращает туда, где были, новая страница открывается сверху (иначе она наследовала бы чужую прокрутку).
  // Окно прокручивается мгновенно (у .scroll-thin плавная прокрутка), второй проход в следующем кадре: к нему страница уже дорисовалась и не обрезает позицию.
  useLayoutEffect(() => {
    const el = box.current
    if (!el) return
    const y = savedScroll(key)
    const jump = () => el.scrollTo({ top: y, behavior: 'instant' as ScrollBehavior })
    restoring.current = true      // пока возвращаем, события прокрутки (в том числе от обрезки позиции на неполной странице) не пишем
    jump()
    const raf = requestAnimationFrame(() => { jump(); restoring.current = false })
    return () => cancelAnimationFrame(raf)
  }, [key])
  return (
    <TabIdCtx.Provider value={tab.id}>
      {/* каталог и «Мои списки» сами делят окно на страницу и панель фильтров: прокручивается только страница (FilterLayout), ref и onScroll она берёт из PageScrollCtx */}
      <PageScrollCtx.Provider value={{ ref: box, onScroll }}>
      <div ref={ownScroll ? box : undefined} onScroll={ownScroll ? onScroll : undefined} className={ownScroll ? 'scroll-thin h-full overflow-y-auto' : 'h-full overflow-hidden'}>
        {p.kind === 'home' && <HomePage />}
        {p.kind === 'catalog' && <CatalogPage />}
        {p.kind === 'lists' && <ListsPage />}
        {p.kind === 'history' && <HistoryPage />}
        {p.kind === 'settings' && <SettingsPage />}
        {p.kind === 'title' && <TitlePage key={p.id} id={p.id} />}
        {p.kind === 'episode' && <EpisodePage key={p.id} page={p} />}
        {p.kind === 'details' && <DetailsPage key={p.id} id={p.id} title={p.title} />}
        {p.kind === 'person' && <PersonDetailsPage key={`${p.who}-${p.id}`} id={p.id} who={p.who} title={p.title} />}
      </div>
      </PageScrollCtx.Provider>
    </TabIdCtx.Provider>
  )
}

function Inner({ live }: { live: boolean }) {
  const { tabs, active, newTab, close, activate, openSettings } = useDesk()
  const [search, setSearch] = useState(false)
  const cur = tabs.find((t) => t.id === active) ?? tabs[0]
  useEffect(() => { pruneTabState(new Set(tabs.map((t) => t.id))) }, [tabs])   // закрытая вкладка забывает свои фильтры и прокрутку
  // Горячие клавиши работают, только пока десктоп на экране и не открыт плеер.
  useEffect(() => {
    if (!live) return
    const k = (e: KeyboardEvent) => {
      if (!e.ctrlKey || e.defaultPrevented) return
      const key = e.key.toLowerCase()
      if (key === 'k') { e.preventDefault(); setSearch(true) }
      else if (key === 't') { e.preventDefault(); newTab() }
      else if (key === 'w') { e.preventDefault(); close(active) }
      else if (e.key === ',') { e.preventDefault(); openSettings() }
      else if (e.key === 'Tab') { e.preventDefault(); const i = tabs.findIndex((t) => t.id === active); const n = tabs[(i + (e.shiftKey ? -1 : 1) + tabs.length) % tabs.length]; if (n) activate(n.id) }
    }
    addEventListener('keydown', k)
    return () => removeEventListener('keydown', k)
  }, [live, tabs, active, newTab, close, activate, openSettings])
  // Стартовая страница не главная: у неё нет «Продолжить просмотр», показываем окно сразу после первой отрисовки (у главной сигнал даёт сама HomePage).
  const startKind = cur?.page.kind
  useEffect(() => {
    if (!startKind || startKind === 'home') return
    const t = setTimeout(signalWindowReady, 60)
    return () => clearTimeout(t)
  }, [startKind])
  if (!cur) return null
  return (
    <>
      <TabBar />
      <div className="flex min-h-0 flex-1">
        <SideNav page={cur.page} from={[...(cur.back ?? [])].reverse().find((b) => (ROOT_KINDS as readonly string[]).includes(b.kind))?.kind} onSearch={() => setSearch(true)} />
        <main className="relative min-h-0 flex-1 overflow-hidden border-l border-border bg-background">
          {tabs.map((t) => <div key={t.id} className="absolute inset-0" style={{ display: t.id === cur.id ? 'block' : 'none' }}><TabContent tab={t} /></div>)}
          <OpenGate />
          <NetStatus />
        </main>
      </div>
      {search && <QuickSearch onClose={() => setSearch(false)} />}
      <Welcome />
      <ConnectDialog />
      <LoginNag />
      <A365LoginDialog />
      <ConfirmHost />
    </>
  )
}

/** Десктоп Anime365/Shikimori: главный экран приложения. Вкладки, каталог, списки, настройки. Плеер — штатный плеер Anideck поверх (onPlay). */
export function Desk({ playerOpen, onPlay }: { playerOpen: boolean; onPlay: PlayFn }) {
  const [root, setRoot] = useState<HTMLDivElement | null>(null)
  useRatesAutoRefresh()
  return (
    <div ref={setRoot} className="desk fixed inset-0 z-10 flex flex-col bg-mica text-foreground">
      <PortalRoot.Provider value={root}>
        <DeskProvider onPlay={onPlay}><Inner live={!playerOpen} /></DeskProvider>
      </PortalRoot.Provider>
    </div>
  )
}
