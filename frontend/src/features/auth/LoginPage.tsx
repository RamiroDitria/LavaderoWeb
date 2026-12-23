import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { Button } from '../../components/ui/Button'
import { Input } from '../../components/ui/Field'
import { SparklesIcon } from '../../components/ui/icons'
import { ApiError } from '../../lib/api'
import { HERO_VIDEO_URL } from '../ordenes/video'
import { IntroEsponja } from './IntroEsponja'
import { useAuth } from './useAuth'

/* La intro se muestra una vez por sesión del navegador: un empleado que entra todos los días no
   se la tiene que bancar en cada login. Además se puede saltear con un clic o una tecla. */
const CLAVE_INTRO = 'washcarcba.intro'

function correspondeIntro() {
  if (typeof window === 'undefined') return false
  if (matchMedia('(prefers-reduced-motion: reduce)').matches) return false
  try {
    return sessionStorage.getItem(CLAVE_INTRO) !== 'vista'
  } catch {
    return false          // modo incógnito con storage bloqueado: mejor no mostrarla
  }
}

export function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [intro, setIntro] = useState(correspondeIntro)

  function terminarIntro() {
    try {
      sessionStorage.setItem(CLAVE_INTRO, 'vista')
    } catch {
      /* storage bloqueado: no pasa nada, la intro simplemente se vuelve a ver */
    }
    setIntro(false)
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    try {
      await login.mutateAsync({ username, password })
      navigate('/')
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'No se pudo iniciar sesión')
    }
  }

  return (
    <div className="relative flex min-h-screen items-center justify-center overflow-hidden bg-zinc-900 p-4">
      <video autoPlay loop muted playsInline className="absolute inset-0 h-full w-full object-cover" src={HERO_VIDEO_URL} />
      <div className="absolute inset-0 bg-gradient-to-br from-zinc-950/90 via-zinc-900/80 to-indigo-950/80" />

      <form
        onSubmit={handleSubmit}
        className={`relative w-full max-w-sm space-y-5 rounded-2xl bg-white/95 p-8 shadow-2xl shadow-black/30 backdrop-blur transition-all duration-500 ${
          intro ? 'translate-y-3 scale-95 opacity-0' : 'translate-y-0 scale-100 opacity-100'
        }`}
      >
        <div className="space-y-3 text-center">
          <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-xl bg-indigo-600 text-white">
            <SparklesIcon className="h-6 w-6" />
          </div>
          <div>
            <h1 className="text-xl font-semibold tracking-tight text-zinc-900">WashCarCBA</h1>
            <p className="text-sm text-zinc-500">Ingresá para gestionar el lavadero</p>
          </div>
        </div>

        <div className="space-y-3">
          <Input
            label="Usuario"
            type="text"
            autoComplete="username"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            required
          />
          <Input
            label="Contraseña"
            type="password"
            autoComplete="current-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
          />
        </div>

        {error && (
          <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 ring-1 ring-inset ring-red-200">{error}</p>
        )}

        <Button type="submit" disabled={login.isPending} className="w-full">
          {login.isPending ? 'Ingresando...' : 'Ingresar'}
        </Button>

        {/* La landing es un HTML aparte (carga three.js), así que va como enlace normal. */}
        <a href="/landing" className="block text-center text-xs text-zinc-400 transition-colors hover:text-zinc-600">
          ¿Qué es WashCarCBA?
        </a>
      </form>

      {intro && <IntroEsponja onTerminar={terminarIntro} />}
    </div>
  )
}
