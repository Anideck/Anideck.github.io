import { useEffect, useRef } from 'react'
import JASSUB from 'jassub'
import workerUrl from './assWorker?worker&url'                                   // воркер JASSUB с защитой от чёрного экрана на Windows (assSyncGuard.ts)
import wasmUrl from 'jassub/dist/wasm/jassub-worker.wasm?url'                    // запасной вариант без SIMD
import modernWasmUrl from 'jassub/dist/wasm/jassub-worker-modern.wasm?url'       // SIMD
import wasmWorkerUrl from 'jassub/dist/wasm/jassub-worker.js?url'                // JS-обвязка wasm (без SIMD)
import modernWasmWorkerUrl from 'jassub/dist/wasm/jassub-worker-modern.js?url'   // JS-обвязка wasm (SIMD)
import defaultFontUrl from 'jassub/dist/default.woff2?url'                       // запасной шрифт (с кириллицей)
import { clog } from '@/lib/clog'

/**
 * Нативный рендер .ass/.ssa: libass (WebAssembly) рисует файл поверх видео как есть: шрифты, цвета, обводка,
 * \pos/\move, анимации, караоке, рисунки. Ничего не конвертируется в WebVTT.
 *
 * JASSUB сам создаёт слой после <video> и следит за его размером (в том числе в полноэкранном режиме).
 * Слой получает класс .ass-layer (для CSS). Размер реплик задаёт сам файл: его масштабирует бэкенд (?scale=, см. Player и assscale.py).
 * instanceKey: <video> в плеере пересоздаётся (смена видео, «Повторить», перекодирование), вместе с ним пересоздаём и рендер.
 */
export function AssSubs({ video, url, instanceKey, onReady }: { video: React.RefObject<HTMLVideoElement>; url: string | null; instanceKey: string; onReady?: () => void }) {
  const ready = useRef(onReady); ready.current = onReady   // рендер готов (слой получил .ass-layer): Player снимает временный сдвиг после перетаскивания
  useEffect(() => {
    const v = video.current
    const parent = v?.parentElement
    if (!v || !parent || !url) return
    let dead = false
    let inst: JASSUB | null = null
    const before = new Set(Array.from(parent.children))
    try {
      inst = new JASSUB({
        video: v, subUrl: url,
        workerUrl, wasmUrl, modernWasmUrl, wasmWorkerUrl, modernWasmWorkerUrl,
        availableFonts: { 'liberation sans': defaultFontUrl },
      })
      void inst.ready.then(() => {
        if (dead) return
        Array.from(parent.children).filter((c) => !before.has(c)).forEach((c) => c.classList.add('ass-layer'))
        ready.current?.()
      }).catch((e: unknown) => clog.warn('player', 'ASS: рендер не запустился', { url, error: String(e) }))
    } catch (e) {
      clog.warn('player', 'ASS: не удалось создать рендер', { url, error: String(e) })
    }
    return () => {
      dead = true
      const i = inst
      if (i) void Promise.resolve(i.ready).then(() => i.destroy()).catch(() => undefined)
    }
  }, [video, url, instanceKey])
  return null
}
