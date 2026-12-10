import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  // API_PROXY pode vir do ambiente ou de um arquivo .env.local (ex.: API_PROXY=http://localhost:8081)
  const env = loadEnv(mode, process.cwd(), '')
  return {
    plugins: [react()],
    server: {
      port: 5173,
      // Em desenvolvimento, /api vai para o Spring Boot: sem CORS e mesma URL de produção
      proxy: {
        '/api': env.API_PROXY || 'http://localhost:8080',
      },
    },
  }
})
