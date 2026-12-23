import React from 'react'
import { createRoot } from 'react-dom/client'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import '@fontsource/inter/400.css'
import '@fontsource/inter/500.css'
import '@fontsource/inter/600.css'
import '@fontsource/inter/700.css'
import './styles.css'
import './styles/desk.css'
import './styles/desk-legacy.css'
import { App } from './App'
import { installGlobalLogging } from './lib/clog'
import { initTheme } from './lib/prefs'
import { ErrorBoundary } from './ui/ErrorBoundary'

installGlobalLogging()   // журнал окна: ошибки, console.error/warn и сведения о кодеках уходят в бэкенд (youtube.log)
initTheme()
const qc = new QueryClient({ defaultOptions: { queries: { refetchOnWindowFocus: false, retry: 1, gcTime: 30 * 60_000 } } })
createRoot(document.getElementById('root')!).render(<React.StrictMode><ErrorBoundary><QueryClientProvider client={qc}><App /></QueryClientProvider></ErrorBoundary></React.StrictMode>)
