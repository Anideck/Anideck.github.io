import { defineConfig } from 'vitest/config'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import { fileURLToPath } from 'node:url'
export default defineConfig({
  base: './',
  plugins: [react(), tailwindcss()],
  worker: { format: 'es' },
  test: { setupFiles: ['./src/test/setup.ts'] },   // подставляет localStorage, если Node его не даёт (см. файл)
  resolve: { alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) } },
  server: { proxy: {
    '/api': 'http://127.0.0.1:8765', '/media': 'http://127.0.0.1:8765',
    '/thumbs': 'http://127.0.0.1:8765', '/auth': 'http://127.0.0.1:8765',
    '/ws': { target: 'ws://127.0.0.1:8765', ws: true },
  } },
})
