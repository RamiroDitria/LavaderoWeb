import { NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../features/auth/useAuth'
import { usePendientes } from '../features/sugerencias/useSugerencias'
import { ClockIcon, HomeIcon, LightbulbIcon, LogoutIcon, SparklesIcon, UsersIcon, WrenchIcon } from './ui/icons'

const ROLES_LEGIBLES: Record<string, string> = {
  DUENO: 'Dueño',
  ENCARGADO: 'Encargado',
  EMPLEADO: 'Empleado',
}

function enlaceClase({ isActive }: { isActive: boolean }) {
  return `group flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors duration-150 ${
    isActive ? 'bg-indigo-50 text-indigo-700' : 'text-zinc-600 hover:bg-zinc-100 hover:text-zinc-900'
  }`
}

export function Layout() {
  const { usuario, logout } = useAuth()
  const puedeGestionar = usuario?.rol === 'DUENO' || usuario?.rol === 'ENCARGADO'
  const { data: pendientes } = usePendientes(puedeGestionar)

  return (
    <div className="flex min-h-screen bg-zinc-50">
      <aside className="sticky top-0 flex h-screen w-16 shrink-0 flex-col border-r border-zinc-200 bg-white lg:w-60">
        <div className="flex items-center gap-2.5 px-3 py-5 lg:px-4">
          <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-indigo-600 text-white">
            <SparklesIcon className="h-5 w-5" />
          </div>
          <div className="hidden min-w-0 lg:block">
            <p className="truncate text-sm font-semibold tracking-tight text-zinc-900">
              {usuario?.lavaderoNombre}
            </p>
            <p className="text-xs text-zinc-400">WashCarCBA</p>
          </div>
        </div>

        <nav className="flex-1 space-y-0.5 px-2 lg:px-3">
          <NavLink to="/" end className={enlaceClase} title="Tablero">
            <HomeIcon className="h-5 w-5 shrink-0" />
            <span className="hidden lg:inline">Tablero</span>
          </NavLink>
          <NavLink to="/servicios" className={enlaceClase} title="Servicios">
            <WrenchIcon className="h-5 w-5 shrink-0" />
            <span className="hidden lg:inline">Servicios</span>
          </NavLink>
          {puedeGestionar && (
            <>
              <NavLink to="/historial" className={enlaceClase} title="Historial">
                <ClockIcon className="h-5 w-5 shrink-0" />
                <span className="hidden lg:inline">Historial</span>
              </NavLink>
              <NavLink to="/usuarios" className={enlaceClase} title="Usuarios">
                <UsersIcon className="h-5 w-5 shrink-0" />
                <span className="hidden lg:inline">Usuarios</span>
              </NavLink>
              <NavLink to="/sugerencias" className={enlaceClase} title="Sugerencias">
                <span className="relative shrink-0">
                  <LightbulbIcon className="h-5 w-5" />
                  {!!pendientes?.length && (
                    <span className="absolute -right-1.5 -top-1.5 flex h-4 min-w-4 items-center justify-center rounded-full bg-red-500 px-1 text-[10px] font-semibold text-white lg:hidden">
                      {pendientes.length}
                    </span>
                  )}
                </span>
                <span className="hidden flex-1 lg:inline">Sugerencias</span>
                {!!pendientes?.length && (
                  <span className="hidden h-5 min-w-5 items-center justify-center rounded-full bg-red-500 px-1.5 text-xs font-semibold text-white lg:flex">
                    {pendientes.length}
                  </span>
                )}
              </NavLink>
            </>
          )}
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

      <main className="min-w-0 flex-1 p-5 lg:p-8">
        <Outlet />
      </main>
    </div>
  )
}
