import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    // Proxy the API so the browser sees one origin in development and CORS
    // never comes into play.
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
