import { NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../features/auth/useAuth'
import { usePendientes } from '../features/sugerencias/useSugerencias'

const enlaceClase = ({ isActive }: { isActive: boolean }) =>
  `rounded px-3 py-1.5 text-sm ${isActive ? 'bg-slate-900 text-white' : 'text-slate-700 hover:bg-slate-100'}`

export function Layout() {
  const { usuario, logout } = useAuth()
  const puedeGestionar = usuario?.rol === 'DUENO' || usuario?.rol === 'ENCARGADO'
  const { data: pendientes } = usePendientes(puedeGestionar)

  return (
    <div className="min-h-screen bg-slate-50">
      <header className="flex items-center justify-between border-b border-slate-200 bg-white px-4 py-3">
        <div className="flex items-center gap-4">
          <div>
            <p className="font-semibold text-slate-900">{usuario?.lavaderoNombre}</p>
            <p className="text-sm text-slate-500">
              {usuario?.nombre} · {usuario?.rol}
            </p>
          </div>
          <nav className="flex gap-1">
            <NavLink to="/" end className={enlaceClase}>
              Inicio
            </NavLink>
            <NavLink to="/servicios" className={enlaceClase}>
              Servicios
            </NavLink>
            {puedeGestionar && (
              <>
                <NavLink to="/historial" className={enlaceClase}>
                  Historial
                </NavLink>
                <NavLink to="/usuarios" className={enlaceClase}>
                  Usuarios
                </NavLink>
                <NavLink to="/sugerencias" className={enlaceClase}>
                  Sugerencias
                  {!!pendientes?.length && (
                    <span className="ml-1 rounded-full bg-red-600 px-1.5 py-0.5 text-xs text-white">
                      {pendientes.length}
                    </span>
                  )}
                </NavLink>
              </>
            )}
          </nav>
        </div>
        <button
          onClick={() => logout.mutate()}
          className="rounded border border-slate-300 px-3 py-1.5 text-sm text-slate-700 hover:bg-slate-100"
        >
          Cerrar sesión
        </button>
      </header>
      <main className="p-4">
        <Outlet />
      </main>
    </div>
  )
}
