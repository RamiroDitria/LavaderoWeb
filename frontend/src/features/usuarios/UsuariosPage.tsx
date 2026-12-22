import { useState, type FormEvent } from 'react'
import { ApiError } from '../../lib/api'
import type { RolUsuario } from '../auth/types'
import { useCambiarRol, useCrearUsuario, useDesactivarUsuario, useUsuarios } from './useUsuarios'

const ROLES: RolUsuario[] = ['DUENO', 'ENCARGADO', 'EMPLEADO']

export function UsuariosPage() {
  const { data: usuarios, isLoading } = useUsuarios()
  const crear = useCrearUsuario()
  const cambiarRol = useCambiarRol()
  const desactivar = useDesactivarUsuario()

  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [nombre, setNombre] = useState('')
  const [rol, setRol] = useState<RolUsuario>('EMPLEADO')
  const [error, setError] = useState<string | null>(null)

  function mostrarError(err: unknown, fallback: string) {
    setError(err instanceof ApiError ? err.message : fallback)
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    try {
      await crear.mutateAsync({ username, password, nombre, rol })
      setUsername('')
      setPassword('')
      setNombre('')
      setRol('EMPLEADO')
    } catch (err) {
      mostrarError(err, 'No se pudo crear el usuario')
    }
  }

  if (isLoading) {
    return <p className="text-slate-600">Cargando usuarios...</p>
  }

  return (
    <div className="space-y-6">
      <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white">
        <table className="w-full text-left text-sm">
          <thead className="border-b border-slate-200 bg-slate-50 text-slate-600">
            <tr>
              <th className="px-4 py-2">Usuario</th>
              <th className="px-4 py-2">Nombre</th>
              <th className="px-4 py-2">Rol</th>
              <th className="px-4 py-2">Estado</th>
              <th className="px-4 py-2">Acciones</th>
            </tr>
          </thead>
          <tbody>
            {usuarios?.map((u) => (
              <tr key={u.id} className="border-b border-slate-100 last:border-0">
                <td className="px-4 py-2 text-slate-900">{u.username}</td>
                <td className="px-4 py-2 text-slate-600">{u.nombre}</td>
                <td className="px-4 py-2">
                  <select
                    value={u.rol}
                    onChange={(e) =>
                      cambiarRol.mutate(
                        { id: u.id, rol: e.target.value as RolUsuario },
                        { onError: (err) => mostrarError(err, 'No se pudo cambiar el rol') },
                      )
                    }
                    className="rounded border border-slate-300 px-2 py-1 text-sm"
                  >
                    {ROLES.map((r) => (
                      <option key={r} value={r}>
                        {r}
                      </option>
                    ))}
                  </select>
                </td>
                <td className="px-4 py-2">
                  {u.activo ? (
                    <span className="text-green-600">Activo</span>
                  ) : (
                    <span className="text-slate-400">Inactivo</span>
                  )}
                </td>
                <td className="px-4 py-2">
                  {u.activo && (
                    <button
                      onClick={() =>
                        desactivar.mutate(u.id, { onError: (err) => mostrarError(err, 'No se pudo dar de baja') })
                      }
                      className="text-red-600 underline"
                    >
                      Dar de baja
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
        {error && <p className="px-4 py-2 text-sm text-red-600">{error}</p>}
      </div>

      <form onSubmit={handleSubmit} className="max-w-md space-y-3 rounded-lg border border-slate-200 bg-white p-4">
        <h2 className="font-semibold text-slate-900">Nuevo usuario</h2>

        <div className="space-y-1">
          <label className="block text-sm font-medium text-slate-700">Usuario</label>
          <input
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            required
            className="w-full rounded border border-slate-300 px-3 py-2"
          />
        </div>
        <div className="space-y-1">
          <label className="block text-sm font-medium text-slate-700">Contraseña</label>
          <input
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
            className="w-full rounded border border-slate-300 px-3 py-2"
          />
        </div>
        <div className="space-y-1">
          <label className="block text-sm font-medium text-slate-700">Nombre</label>
          <input
            value={nombre}
            onChange={(e) => setNombre(e.target.value)}
            required
            className="w-full rounded border border-slate-300 px-3 py-2"
          />
        </div>
        <div className="space-y-1">
          <label className="block text-sm font-medium text-slate-700">Rol</label>
          <select
            value={rol}
            onChange={(e) => setRol(e.target.value as RolUsuario)}
            className="w-full rounded border border-slate-300 px-3 py-2"
          >
            {ROLES.map((r) => (
              <option key={r} value={r}>
                {r}
              </option>
            ))}
          </select>
        </div>

        <button
          type="submit"
          disabled={crear.isPending}
          className="rounded bg-slate-900 px-4 py-2 text-white disabled:opacity-50"
        >
          Crear usuario
        </button>
      </form>
    </div>
  )
}
