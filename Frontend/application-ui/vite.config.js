import { defineConfig, loadEnv } from 'vite'
import react from '@vitejs/plugin-react'

// Le front appelle toujours /api/... : Vite redirige vers la Gateway (si GATEWAY_URL est défini)
// (GATEWAY_URL=http://localhost:8080 dans .env.local) ou directement vers chaque microservice.
// Pas de souci de CORS en développement.
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const gateway = env.GATEWAY_URL
  const target = (direct) => ({ target: gateway || direct, changeOrigin: true })
  return {
    plugins: [react()],
    server: {
      port: 5173,
      proxy: {
        '/api/applications': target('http://localhost:8085'),
        '/api/offers': target('http://localhost:8084'),
        '/api/cvs': target('http://localhost:8082'),
        '/api/interviews': target('http://localhost:8086'),
        '/api/ai': target('http://localhost:8087'),
        '/api/users': target('http://localhost:8081'),
        '/api/companies': target('http://localhost:8083'),
      },
    },
  }
})
