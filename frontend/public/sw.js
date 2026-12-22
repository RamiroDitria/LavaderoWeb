/*
 * Service worker mínimo: hace la app instalable y cachea el "cascarón" (HTML/JS/CSS) para que
 * abra rápido. NO cachea respuestas de /api: el tablero tiene que mostrar datos frescos siempre,
 * y mostrar un estado viejo sería peor que no abrir. El soporte offline real es Etapa 3.
 */
const CACHE = 'washcarcba-v1'
const BASICOS = ['/', '/index.html', '/manifest.webmanifest', '/icon-192.png', '/icon-512.png']

self.addEventListener('install', (evento) => {
  evento.waitUntil(caches.open(CACHE).then((cache) => cache.addAll(BASICOS)).then(() => self.skipWaiting()))
})

self.addEventListener('activate', (evento) => {
  evento.waitUntil(
    caches
      .keys()
      .then((claves) => Promise.all(claves.filter((c) => c !== CACHE).map((c) => caches.delete(c))))
      .then(() => self.clients.claim()),
  )
})

self.addEventListener('fetch', (evento) => {
  const url = new URL(evento.request.url)

  // La API y los eventos en vivo siempre van a la red.
  if (evento.request.method !== 'GET' || url.pathname.startsWith('/api/')) {
    return
  }

  // Navegaciones: red primero (para tomar deploys nuevos), con el cascarón cacheado de respaldo.
  if (evento.request.mode === 'navigate') {
    evento.respondWith(fetch(evento.request).catch(() => caches.match('/index.html')))
    return
  }

  evento.respondWith(
    caches.match(evento.request).then(
      (cacheada) =>
        cacheada ||
        fetch(evento.request).then((respuesta) => {
          if (respuesta.ok && url.origin === self.location.origin) {
            const copia = respuesta.clone()
            caches.open(CACHE).then((cache) => cache.put(evento.request, copia))
          }
          return respuesta
        }),
    ),
  )
})
