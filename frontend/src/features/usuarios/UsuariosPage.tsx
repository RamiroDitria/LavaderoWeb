import { useState, type FormEvent } from 'react'
import { Badge } from '../../components/ui/Badge'
import { Button } from '../../components/ui/Button'
import { Card, CardHeader, CardTitle } from '../../components/ui/Card'
import { Input, Select } from '../../components/ui/Field'
import { Modal } from '../../components/ui/Modal'
import { SkeletonTabla } from '../../components/ui/Skeleton'
import { CheckIcon, PencilIcon, TrashIcon } from '../../components/ui/icons'
import { ApiError } from '../../lib/api'
import { useAuth } from '../auth/useAuth'
import type { RolUsuario } from '../auth/types'
import type { UsuarioAdmin } from './types'
import {
  useCambiarPassword,
  useCrearUsuario,
  useDesactivarUsuario,
  useEditarUsuario,
  useUsuarios,
} from './useUsuarios'

const ROLES: RolUsuario[] = ['DUENO', 'ENCARGADO', 'EMPLEADO']
const ETIQUETAS: Record<RolUsuario, string> = {
  DUENO: 'Dueño',
  ENCARGADO: 'Encargado',
  EMPLEADO: 'Empleado',
}
const TONO_ROL: Record<RolUsuario, 'indigo' | 'azul' | 'neutral'> = {
  DUENO: 'indigo',
  ENCARGADO: 'azul',
  EMPLEADO: 'neutral',
}

export function UsuariosPage() {
  const { usuario: actual } = useAuth()
  const esDueno = actual?.rol === 'DUENO'

  const { data: usuarios, isLoading } = useUsuarios(esDueno)
  const crear = useCrearUsuario()
  const editar = useEditarUsuario()
  const desactivar = useDesactivarUsuario()

  const [editando, setEditando] = useState<UsuarioAdmin | null>(null)
  const [cambiandoPassword, setCambiandoPassword] = useState<UsuarioAdmin | null>(null)
  const [dandoDeBaja, setDandoDeBaja] = useState<UsuarioAdmin | null>(null)
  const [error, setError] = useState<string | null>(null)

  function mostrarError(err: unknown, fallback: string) {
    setError(err instanceof ApiError ? err.message : fallback)
  }

  // La gestión de usuarios es exclusiva del Dueño: quien la tiene puede darse cualquier permiso.
  if (!esDueno) {
    return (
      <div className="space-y-6">
        <div>
          <h1 className="text-xl font-semibold tracking-tight text-zinc-900">Usuarios</h1>
        </div>
        <Card className="p-8 text-center text-sm text-zinc-500">
          Solo el dueño del lavadero puede gestionar los usuarios.
        </Card>
      </div>
    )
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
                  {usuarios?.map((u) => {
                    const propio = u.username === actual?.username
                    return (
                      <tr
                        key={u.id}
                        className="border-b border-zinc-50 transition-colors duration-150 last:border-0 hover:bg-zinc-50/60"
                      >
                        <td className="px-5 py-3 font-medium text-zinc-900">
                          {u.username}
                          {propio && <span className="ml-2 text-xs font-normal text-zinc-400">(vos)</span>}
                        </td>
                        <td className="px-5 py-3 text-zinc-600">{u.nombre}</td>
                        <td className="px-5 py-3">
                          <Badge tono={TONO_ROL[u.rol]}>{ETIQUETAS[u.rol]}</Badge>
                        </td>
                        <td className="px-5 py-3">
                          <Badge tono={u.activo ? 'verde' : 'neutral'}>{u.activo ? 'Activo' : 'Inactivo'}</Badge>
                        </td>
                        <td className="px-5 py-3">
                          <div className="flex justify-end gap-1">
                            <Button
                              variante="ghost"
                              tamano="sm"
                              onClick={() => { setError(null); setEditando(u) }}
                            >
                              <PencilIcon className="h-3.5 w-3.5" />
                              Editar
                            </Button>
                            <Button
                              variante="ghost"
                              tamano="sm"
                              onClick={() => { setError(null); setCambiandoPassword(u) }}
                            >
                              Contraseña
                            </Button>
                            {u.activo ? (
                              <Button
                                variante="ghost"
                                tamano="sm"
                                disabled={propio}
                                title={propio ? 'No podés darte de baja a vos mismo' : undefined}
                                onClick={() => { setError(null); setDandoDeBaja(u) }}
                                className="hover:bg-red-50 hover:text-red-600"
                              >
                                <TrashIcon className="h-3.5 w-3.5" />
                                Baja
                              </Button>
                            ) : (
                              <Button
                                variante="ghost"
                                tamano="sm"
                                onClick={() => {
                                  setError(null)
                                  editar.mutate(
                                    { id: u.id, activo: true },
                                    { onError: (err) => mostrarError(err, 'No se pudo reactivar') },
                                  )
                                }}
                                className="hover:bg-emerald-50 hover:text-emerald-700"
                              >
                                <CheckIcon className="h-3.5 w-3.5" />
                                Reactivar
                              </Button>
                            )}
                          </div>
                        </td>
                      </tr>
                    )
                  })}
                </tbody>
              </table>
            </div>
          )}
        </Card>

        <NuevoUsuarioCard
          onCrear={async (input) => {
            setError(null)
            try {
              await crear.mutateAsync(input)
              return true
            } catch (err) {
              mostrarError(err, 'No se pudo crear el usuario')
              return false
            }
          }}
          enviando={crear.isPending}
        />
      </div>

      {editando && (
        <EditarModal
          usuario={editando}
          esPropio={editando.username === actual?.username}
          onCerrar={() => setEditando(null)}
          onGuardar={async (cambios) => {
            await editar.mutateAsync({ id: editando.id, ...cambios })
            setEditando(null)
          }}
        />
      )}

      {cambiandoPassword && (
        <PasswordModal
          usuario={cambiandoPassword}
          onCerrar={() => setCambiandoPassword(null)}
        />
      )}

      {dandoDeBaja && (
        <ConfirmarBaja
          usuario={dandoDeBaja}
          onCerrar={() => setDandoDeBaja(null)}
          onConfirmar={async () => {
            try {
              await desactivar.mutateAsync(dandoDeBaja.id)
              setDandoDeBaja(null)
            } catch (err) {
              mostrarError(err, 'No se pudo dar de baja')
              setDandoDeBaja(null)
            }
          }}
        />
      )}
    </div>
  )
}

function NuevoUsuarioCard({
  onCrear,
  enviando,
}: {
  onCrear: (input: { username: string; password: string; nombre: string; rol: RolUsuario }) => Promise<boolean>
  enviando: boolean
}) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [nombre, setNombre] = useState('')
  const [rol, setRol] = useState<RolUsuario>('EMPLEADO')

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    const ok = await onCrear({ username, password, nombre, rol })
    if (ok) {
      setUsername('')
      setPassword('')
      setNombre('')
      setRol('EMPLEADO')
    }
  }

  return (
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
          minLength={8}
          placeholder="Mínimo 8 caracteres"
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
        <Button type="submit" disabled={enviando} className="w-full">
          Crear usuario
        </Button>
      </form>
    </Card>
  )
}

function EditarModal({
  usuario,
  esPropio,
  onCerrar,
  onGuardar,
}: {
  usuario: UsuarioAdmin
  esPropio: boolean
  onCerrar: () => void
  onGuardar: (cambios: { nombre?: string; rol?: RolUsuario }) => Promise<void>
}) {
  const [nombre, setNombre] = useState(usuario.nombre)
  const [rol, setRol] = useState<RolUsuario>(usuario.rol)
  const [error, setError] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)

  async function guardar() {
    setError(null)
    setEnviando(true)
    try {
      await onGuardar({ nombre, rol: rol === usuario.rol ? undefined : rol })
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'No se pudo guardar')
    } finally {
      setEnviando(false)
    }
  }

  return (
    <Modal
      titulo={`Editar ${usuario.username}`}
      onCerrar={onCerrar}
      ancho="max-w-sm"
      pie={
        <>
          <Button variante="secondary" onClick={onCerrar}>
            Cancelar
          </Button>
          <Button onClick={guardar} disabled={enviando}>
            Guardar
          </Button>
        </>
      }
    >
      <Input label="Nombre" value={nombre} onChange={(e) => setNombre(e.target.value)} />
      <Select
        label="Rol"
        value={rol}
        onChange={(e) => setRol(e.target.value as RolUsuario)}
        disabled={esPropio}
      >
        {ROLES.map((r) => (
          <option key={r} value={r}>
            {ETIQUETAS[r]}
          </option>
        ))}
      </Select>
      {esPropio && <p className="text-xs text-zinc-400">No podés cambiarte el rol a vos mismo.</p>}
      <p className="text-xs text-zinc-400">
        El usuario <strong>{usuario.username}</strong> no se puede cambiar: queda registrado como autor en el
        historial de órdenes.
      </p>
      {error && (
        <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 ring-1 ring-inset ring-red-200">{error}</p>
      )}
    </Modal>
  )
}

function PasswordModal({ usuario, onCerrar }: { usuario: UsuarioAdmin; onCerrar: () => void }) {
  const cambiar = useCambiarPassword()
  const [password, setPassword] = useState('')
  const [repetida, setRepetida] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [listo, setListo] = useState(false)

  async function guardar() {
    setError(null)
    if (password !== repetida) {
      setError('Las contraseñas no coinciden')
      return
    }
    try {
      await cambiar.mutateAsync({ id: usuario.id, password })
      setListo(true)
      setTimeout(onCerrar, 1200)
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'No se pudo cambiar la contraseña')
    }
  }

  return (
    <Modal
      titulo={`Contraseña de ${usuario.username}`}
      onCerrar={onCerrar}
      ancho="max-w-sm"
      pie={
        <>
          <Button variante="secondary" onClick={onCerrar}>
            {listo ? 'Cerrar' : 'Cancelar'}
          </Button>
          <Button onClick={guardar} disabled={cambiar.isPending || listo || !password}>
            Cambiar
          </Button>
        </>
      }
    >
      {listo ? (
        <p className="rounded-lg bg-emerald-50 px-3 py-2 text-sm text-emerald-700 ring-1 ring-inset ring-emerald-200">
          Contraseña cambiada. Pasásela a {usuario.nombre} por un canal seguro.
        </p>
      ) : (
        <>
          <Input
            label="Contraseña nueva"
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            minLength={8}
            placeholder="Mínimo 8 caracteres"
            autoComplete="new-password"
          />
          <Input
            label="Repetir contraseña"
            type="password"
            value={repetida}
            onChange={(e) => setRepetida(e.target.value)}
            autoComplete="new-password"
          />
          {error && (
            <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 ring-1 ring-inset ring-red-200">
              {error}
            </p>
          )}
        </>
      )}
    </Modal>
  )
}

function ConfirmarBaja({
  usuario,
  onCerrar,
  onConfirmar,
}: {
  usuario: UsuarioAdmin
  onCerrar: () => void
  onConfirmar: () => Promise<void>
}) {
  const [enviando, setEnviando] = useState(false)

  return (
    <Modal
      titulo="Dar de baja"
      onCerrar={onCerrar}
      ancho="max-w-sm"
      pie={
        <>
          <Button variante="secondary" onClick={onCerrar}>
            Cancelar
          </Button>
          <Button
            variante="danger"
            disabled={enviando}
            onClick={async () => {
              setEnviando(true)
              try {
                await onConfirmar()
              } finally {
                setEnviando(false)
              }
            }}
          >
            Dar de baja
          </Button>
        </>
      }
    >
      <p className="text-sm text-zinc-600">
        <strong>{usuario.nombre}</strong> ({usuario.username}) no va a poder entrar más al sistema.
      </p>
      <p className="text-sm text-zinc-500">
        Su trabajo en el historial se conserva, y lo podés reactivar cuando quieras.
      </p>
    </Modal>
  )
}
