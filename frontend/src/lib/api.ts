const METODOS_SIN_CSRF = new Set(['GET', 'HEAD', 'OPTIONS'])

export class ApiError extends Error {
  codigo: string

  constructor(codigo: string, mensaje: string) {
    super(mensaje)
    this.codigo = codigo
  }
}

function leerCookie(nombre: string): string | null {
  const match = document.cookie.match(new RegExp(`(?:^|; )${nombre}=([^;]*)`))
  return match ? decodeURIComponent(match[1]) : null
}

export async function api<T>(path: string, opciones: RequestInit = {}): Promise<T> {
  const metodo = (opciones.method ?? 'GET').toUpperCase()
  const headers = new Headers(opciones.headers)

  if (opciones.body) {
    headers.set('Content-Type', 'application/json')
  }
  if (!METODOS_SIN_CSRF.has(metodo)) {
    const csrf = leerCookie('XSRF-TOKEN')
    if (csrf) {
      headers.set('X-XSRF-TOKEN', csrf)
    }
  }

  const respuesta = await fetch(`/api${path}`, {
    ...opciones,
    headers,
    credentials: 'include',
  })

  if (respuesta.status === 204) {
    return undefined as T
  }

  const texto = await respuesta.text()
  const datos = texto ? JSON.parse(texto) : undefined

  if (!respuesta.ok) {
    throw new ApiError(datos?.codigo ?? 'ERROR', datos?.mensaje ?? 'Ocurrió un error inesperado')
  }

  return datos as T
}

/** Descarga un archivo del backend (PDF, etc.) disparando el "guardar como" del navegador. */
export async function apiDescargar(path: string, nombreArchivo: string): Promise<void> {
  const respuesta = await fetch(`/api${path}`, { credentials: 'include' })

  if (!respuesta.ok) {
    const texto = await respuesta.text()
    const datos = texto ? JSON.parse(texto) : undefined
    throw new ApiError(datos?.codigo ?? 'ERROR', datos?.mensaje ?? 'No se pudo descargar el archivo')
  }

  const blob = await respuesta.blob()
  const url = URL.createObjectURL(blob)
  const enlace = document.createElement('a')
  enlace.href = url
  enlace.download = nombreArchivo
  document.body.appendChild(enlace)
  enlace.click()
  enlace.remove()
  URL.revokeObjectURL(url)
}
