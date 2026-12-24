import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  // Сборка попадает прямо в jar Spring Boot
  build: { outDir: '../target/classes/static', emptyOutDir: true },
  server: { proxy: { '/api': process.env.API_URL ?? 'http://localhost:8080' } },
})
