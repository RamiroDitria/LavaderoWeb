import { useState, type FormEvent } from 'react'
import { Badge } from '../../components/ui/Badge'
import { Button } from '../../components/ui/Button'
import { Card, CardHeader, CardTitle } from '../../components/ui/Card'
import { Input, Select } from '../../components/ui/Field'
import { SkeletonTabla } from '../../components/ui/Skeleton'
import { TrashIcon } from '../../components/ui/icons'
import { ApiError } from '../../lib/api'
import type { RolUsuario } from '../auth/types'
import { useCambiarRol, useCrearUsuario, useDesactivarUsuario, useUsuarios } from './useUsuarios'

const ROLES: RolUsuario[] = ['DUENO', 'ENCARGADO', 'EMPLEADO']
const ETIQUETAS: Record<RolUsuario, string> = {
  DUENO: 'Dueño',
  ENCARGADO: 'Encargado',
  EMPLEADO: 'Empleado',
}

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

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold tracking-tight text-zinc-900">Usuarios</h1>
        <p className="text-sm text-zinc-500">Quién puede entrar al sistema y con qué permisos</p>
      </div>

      {error && (
        <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 ring-1 ring-inset ring-red-200">{error}</p>
      )}

      <div className="grid grid-cols-1 gap-6 xl:grid-cols-[2fr_1fr]">
        <Card>
          <CardHeader>
            <CardTitle>Lista de usuarios</CardTitle>
          </CardHeader>
          {isLoading ? (
            <SkeletonTabla />
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="border-b border-zinc-100 text-xs uppercase tracking-wide text-zinc-400">
                    <th className="px-5 py-2.5 font-medium">Usuario</th>
                    <th className="px-5 py-2.5 font-medium">Nombre</th>
                    <th className="px-5 py-2.5 font-medium">Rol</th>
                    <th className="px-5 py-2.5 font-medium">Estado</th>
                    <th className="px-5 py-2.5" />
                  </tr>
                </thead>
                <tbody>
                  {usuarios?.map((u) => (
                    <tr
                      key={u.id}
                      className="border-b border-zinc-50 transition-colors duration-150 last:border-0 hover:bg-zinc-50/60"
                    >
                      <td className="px-5 py-3 font-medium text-zinc-900">{u.username}</td>
                      <td className="px-5 py-3 text-zinc-600">{u.nombre}</td>
                      <td className="px-5 py-3">
                        <select
                          value={u.rol}
                          onChange={(e) => {
                            setError(null)
                            cambiarRol.mutate(
                              { id: u.id, rol: e.target.value as RolUsuario },
                              { onError: (err) => mostrarError(err, 'No se pudo cambiar el rol') },
                            )
                          }}
                          className="rounded-lg border border-zinc-200 bg-white px-2.5 py-1.5 text-sm text-zinc-700 transition-colors duration-150 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20"
                        >
                          {ROLES.map((r) => (
                            <option key={r} value={r}>
                              {ETIQUETAS[r]}
                            </option>
                          ))}
                        </select>
                      </td>
                      <td className="px-5 py-3">
                        <Badge tono={u.activo ? 'verde' : 'neutral'}>{u.activo ? 'Activo' : 'Inactivo'}</Badge>
                      </td>
                      <td className="px-5 py-3 text-right">
                        {u.activo && (
                          <Button
                            variante="ghost"
                            tamano="sm"
                            onClick={() => {
                              setError(null)
                              desactivar.mutate(u.id, {
                                onError: (err) => mostrarError(err, 'No se pudo dar de baja'),
                              })
                            }}
                            className="hover:bg-red-50 hover:text-red-600"
                          >
                            <TrashIcon className="h-3.5 w-3.5" />
                            Dar de baja
                          </Button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>

        <Card className="h-fit">
          <CardHeader>
            <CardTitle>Nuevo usuario</CardTitle>
          </CardHeader>
          <form onSubmit={handleSubmit} className="space-y-4 p-5">
            <Input label="Usuario" value={username} onChange={(e) => setUsername(e.target.value)} required />
            <Input
              label="Contraseña"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
            />
            <Input label="Nombre" value={nombre} onChange={(e) => setNombre(e.target.value)} required />
            <Select label="Rol" value={rol} onChange={(e) => setRol(e.target.value as RolUsuario)}>
              {ROLES.map((r) => (
                <option key={r} value={r}>
                  {ETIQUETAS[r]}
                </option>
              ))}
            </Select>
            <Button type="submit" disabled={crear.isPending} className="w-full">
              Crear usuario
            </Button>
          </form>
        </Card>
      </div>
    </div>
  )
}
