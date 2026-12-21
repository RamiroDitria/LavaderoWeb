import { useEffect, useState } from 'react'

export function Home() {
  const [estadoBackend, setEstadoBackend] = useState<'cargando' | 'ok' | 'error'>('cargando')

  useEffect(() => {
    fetch('/api/health')
      .then((respuesta) => (respuesta.ok ? respuesta.json() : Promise.reject()))
      .then(() => setEstadoBackend('ok'))
      .catch(() => setEstadoBackend('error'))
  }, [])

  return (
    <div className="text-center space-y-2">
      <p className="text-slate-600">
        Backend:{' '}
        {estadoBackend === 'cargando' && 'consultando...'}
        {estadoBackend === 'ok' && <span className="text-green-600">conectado</span>}
        {estadoBackend === 'error' && <span className="text-red-600">sin conexión</span>}
      </p>
    </div>
  )
}
