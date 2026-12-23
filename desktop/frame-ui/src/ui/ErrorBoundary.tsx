import { Component, type ErrorInfo, type ReactNode } from 'react'

// Без перехвата любая ошибка отрисовки превращает окно в пустую страницу («вылет»).
// Здесь показываем текст ошибки и даём продолжить работу.
export class ErrorBoundary extends Component<{ children: ReactNode }, { error: Error | null }> {
  state = { error: null as Error | null }

  static getDerivedStateFromError(error: Error) { return { error } }

  componentDidCatch(error: Error, info: ErrorInfo) { console.error('[frame] ошибка интерфейса:', error, info.componentStack) }

  render() {
    const { error } = this.state
    if (!error) return this.props.children
    return (
      <div style={{ padding: 32, maxWidth: 820, margin: '0 auto', fontFamily: 'system-ui, sans-serif' }}>
        <h2>Интерфейс упал</h2>
        <p>Скопируйте текст ниже и пришлите его — по нему видно, где именно.</p>
        <pre style={{ whiteSpace: 'pre-wrap', wordBreak: 'break-word', fontSize: 12, background: '#0001', padding: 12, borderRadius: 8 }}>
          {error.message}{'\n\n'}{error.stack}
        </pre>
        <button className="btn primary" onClick={() => this.setState({ error: null })}>Продолжить</button>{' '}
        <button className="btn" onClick={() => location.reload()}>Перезагрузить окно</button>
      </div>
    )
  }
}
