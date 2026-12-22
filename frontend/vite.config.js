import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// API calls use relative /api URLs, avoiding hardcoded hosts in the browser.
export default defineConfig({
  plugins: [react()],
  server: {
    host: '127.0.0.1',
    port: 5173,
    proxy: {
      '/api': {
        target: process.env.VITE_BACKEND_TARGET || 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})
