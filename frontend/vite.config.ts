import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig, type Plugin } from 'vite'

/**
 * La landing es un HTML aparte en `public/landing/` (no entra al bundle de la app: carga three.js
 * y el tablero no tiene por qué pagar ese peso). En dev, Vite no resuelve `/landing` al index del
 * directorio y la request termina cayendo en el catch-all del SPA; esto lo redirige a mano.
 * En producción lo resuelve nginx con `try_files $uri $uri/`.
 */
function landingEstatica(): Plugin {
  return {
    name: 'landing-estatica',
    configureServer(server) {
      server.middlewares.use((req, _res, next) => {
        if (req.url === '/landing' || req.url === '/landing/') {
          req.url = '/landing/index.html'
        }
        next()
      })
    },
  }
}

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), tailwindcss(), landingEstatica()],
  server: {
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
