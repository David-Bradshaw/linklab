import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    host: '0.0.0.0',
    port: 3001,
    proxy: {
      // Vite runs inside the "frontend" Docker container (see docker-compose.yml),
      // where "localhost" refers to that container itself — not the host machine
      // running ./gradlew bootRun. host.docker.internal resolves to the host from
      // inside a container (works out of the box on Docker Desktop; the frontend
      // service's extra_hosts entry in docker-compose.yml makes it work on Linux
      // Docker Engine too).
      '/api': {
        target: 'http://host.docker.internal:8080',
        changeOrigin: true
      }
    }
  }
})
