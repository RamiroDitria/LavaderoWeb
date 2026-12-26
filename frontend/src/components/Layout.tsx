import { NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../features/auth/useAuth'
import { usePendientes } from '../features/sugerencias/useSugerencias'
import {
  ChartIcon,
  ClockIcon,
  HomeIcon,
  LightbulbIcon,
  LogoutIcon,
  SettingsIcon,
  SparklesIcon,
  UsersIcon,
  WrenchIcon,
} from './ui/icons'

const ROLES_LEGIBLES: Record<string, string> = {
  DUENO: 'Dueño',
  ENCARGADO: 'Encargado',
  EMPLEADO: 'Empleado',
}

interface ItemNav {
  to: string
  texto: string
  Icono: (props: { className?: string }) => React.ReactElement
  soloGestion?: boolean
  /** Más restrictivo que `soloGestion`: ni siquiera el Encargado lo ve. */
  soloDueno?: boolean
  /** Se muestra en la barra inferior del celular (hay lugar para 4). */
  enMovil?: boolean
}

const ITEMS: ItemNav[] = [
  { to: '/', texto: 'Tablero', Icono: HomeIcon, enMovil: true },
  { to: '/servicios', texto: 'Servicios', Icono: WrenchIcon },
  { to: '/historial', texto: 'Historial', Icono: ClockIcon, soloGestion: true },
  { to: '/reportes', texto: 'Reportes', Icono: ChartIcon, soloGestion: true, enMovil: true },
  { to: '/usuarios', texto: 'Usuarios', Icono: UsersIcon, soloDueno: true },
  { to: '/sugerencias', texto: 'Sugerencias', Icono: LightbulbIcon, soloGestion: true, enMovil: true },
  { to: '/configuracion', texto: 'Configuración', Icono: SettingsIcon, soloGestion: true },
]

function claseEscritorio({ isActive }: { isActive: boolean }) {
  return `flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors duration-150 ${
    isActive ? 'bg-indigo-50 text-indigo-700' : 'text-zinc-600 hover:bg-zinc-100 hover:text-zinc-900'
  }`
}

function claseMovil({ isActive }: { isActive: boolean }) {
  return `flex flex-1 flex-col items-center gap-0.5 py-2 text-[11px] font-medium transition-colors duration-150 ${
    isActive ? 'text-indigo-600' : 'text-zinc-400'
  }`
}

export function Layout() {
  const { usuario, logout } = useAuth()
  const esDueno = usuario?.rol === 'DUENO'
  const puedeGestionar = esDueno || usuario?.rol === 'ENCARGADO'
  const { data: pendientes } = usePendientes(puedeGestionar)

  // Gestionar usuarios es solo del dueño: quien puede crearlos puede darse cualquier permiso.
  const visibles = ITEMS.filter((item) => (!item.soloGestion || puedeGestionar) && (!item.soloDueno || esDueno))
  const enMovil = visibles.filter((item) => item.enMovil)

  function badge(to: string) {
    return to === '/sugerencias' && !!pendientes?.length ? pendientes.length : null
  }

  return (
    <div className="flex min-h-screen bg-zinc-50">
      {/* Escritorio/tablet: barra lateral. En celular desaparece a favor de la barra inferior. */}
      <aside className="sticky top-0 hidden h-screen w-16 shrink-0 flex-col border-r border-zinc-200 bg-white sm:flex lg:w-60">
        <div className="flex items-center gap-2.5 px-3 py-5 lg:px-4">
          <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-indigo-600 text-white">
            <SparklesIcon className="h-5 w-5" />
          </div>
          <div className="hidden min-w-0 lg:block">
            <p className="truncate text-sm font-semibold tracking-tight text-zinc-900">{usuario?.lavaderoNombre}</p>
            <p className="text-xs text-zinc-400">WashCarCBA</p>
          </div>
        </div>

        <nav className="flex-1 space-y-0.5 px-2 lg:px-3">
          {visibles.map(({ to, texto, Icono }) => (
            <NavLink key={to} to={to} end={to === '/'} className={claseEscritorio} title={texto}>
              <span className="relative shrink-0">
                <Icono className="h-5 w-5" />
                {badge(to) && (
                  <span className="absolute -right-1.5 -top-1.5 flex h-4 min-w-4 items-center justify-center rounded-full bg-red-500 px-1 text-[10px] font-semibold text-white lg:hidden">
                    {badge(to)}
                  </span>
                )}
              </span>
              <span className="hidden flex-1 lg:inline">{texto}</span>
              {badge(to) && (
                <span className="hidden h-5 min-w-5 items-center justify-center rounded-full bg-red-500 px-1.5 text-xs font-semibold text-white lg:flex">
                  {badge(to)}
                </span>
              )}
            </NavLink>
          ))}
        </nav>

        <div className="border-t border-zinc-100 p-2 lg:p-3">
          <div className="hidden px-2 pb-2 lg:block">
            <p className="truncate text-sm font-medium text-zinc-900">{usuario?.nombre}</p>
            <p className="text-xs text-zinc-400">{ROLES_LEGIBLES[usuario?.rol ?? ''] ?? usuario?.rol}</p>
          </div>
          <button
            onClick={() => logout.mutate()}
            title="Cerrar sesión"
            className="flex w-full items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium text-zinc-500 transition-colors duration-150 hover:bg-red-50 hover:text-red-600"
          >
            <LogoutIcon className="h-5 w-5 shrink-0" />
            <span className="hidden lg:inline">Cerrar sesión</span>
          </button>
        </div>
      </aside>

      <div className="flex min-w-0 flex-1 flex-col">
        {/* Celular: encabezado con el lavadero y el logout. */}
        <header className="sticky top-0 z-30 flex items-center justify-between border-b border-zinc-200 bg-white px-4 py-3 sm:hidden">
          <div className="flex items-center gap-2.5">
            <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-indigo-600 text-white">
              <SparklesIcon className="h-4 w-4" />
            </div>
            <div className="min-w-0">
              <p className="truncate text-sm font-semibold tracking-tight text-zinc-900">
                {usuario?.lavaderoNombre}
              </p>
              <p className="truncate text-xs text-zinc-400">{usuario?.nombre}</p>
            </div>
          </div>
          <button
            onClick={() => logout.mutate()}
            aria-label="Cerrar sesión"
            className="rounded-lg p-2 text-zinc-400 transition-colors duration-150 hover:bg-red-50 hover:text-red-600"
          >
            <LogoutIcon className="h-5 w-5" />
          </button>
        </header>

        <main className="min-w-0 flex-1 p-4 pb-24 sm:p-5 sm:pb-5 lg:p-8">
          <Outlet />
        </main>

        {/* Celular: barra inferior, el patrón que espera cualquiera en un teléfono. */}
        <nav className="fixed inset-x-0 bottom-0 z-30 flex border-t border-zinc-200 bg-white pb-[env(safe-area-inset-bottom)] sm:hidden">
          {enMovil.map(({ to, texto, Icono }) => (
            <NavLink key={to} to={to} end={to === '/'} className={claseMovil}>
              <span className="relative">
                <Icono className="h-5 w-5" />
                {badge(to) && (
                  <span className="absolute -right-2 -top-1.5 flex h-4 min-w-4 items-center justify-center rounded-full bg-red-500 px-1 text-[10px] font-semibold text-white">
                    {badge(to)}
                  </span>
                )}
              </span>
              {texto}
            </NavLink>
          ))}
          <NavLink to="/configuracion" className={claseMovil}>
            <SettingsIcon className="h-5 w-5" />
            Más
          </NavLink>
        </nav>
      </div>
    </div>
  )
}
