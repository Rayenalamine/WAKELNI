import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  // MapLibre GL uses a web worker that Vite's dependency pre-bundler breaks in
  // production builds.  Excluding it from optimizeDeps preserves the worker
  // URL paths that maplibre-gl resolves at runtime.
  optimizeDeps: {
    exclude: ['maplibre-gl'],
  },
  worker: {
    format: 'es',
  },
})
