import { NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../features/auth/useAuth'

const enlaceClase = ({ isActive }: { isActive: boolean }) =>
  `rounded px-3 py-1.5 text-sm ${isActive ? 'bg-slate-900 text-white' : 'text-slate-700 hover:bg-slate-100'}`

export function Layout() {
  const { usuario, logout } = useAuth()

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
