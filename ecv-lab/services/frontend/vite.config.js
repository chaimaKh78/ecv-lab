import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// "npm run dev" for local development: forward API calls to a gateway on localhost:8080
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': 'http://localhost:8080',
      '/auth': 'http://localhost:8080',
    },
  },
})
