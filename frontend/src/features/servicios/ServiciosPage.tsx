import { useState, type FormEvent } from 'react'
import { ApiError } from '../../lib/api'
import { useAuth } from '../auth/useAuth'
import { useCrearServicio, useDesactivarServicio, useEditarServicio, useServicios } from './useServicios'
import type { Servicio, TipoVehiculo } from './types'

const TIPOS: TipoVehiculo[] = ['AUTO', 'CAMIONETA', 'MOTO']
const ETIQUETAS: Record<TipoVehiculo, string> = {
  AUTO: 'Auto',
  CAMIONETA: 'Camioneta',
  MOTO: 'Moto',
}

export function ServiciosPage() {
  const { usuario } = useAuth()
  const esDueno = usuario?.rol === 'DUENO'
  const { data: servicios, isLoading } = useServicios()
  const crear = useCrearServicio()
  const editar = useEditarServicio()
  const desactivar = useDesactivarServicio()

  const [editandoId, setEditandoId] = useState<number | null>(null)
  const [nombre, setNombre] = useState('')
  const [precios, setPrecios] = useState<Record<TipoVehiculo, string>>({ AUTO: '', CAMIONETA: '', MOTO: '' })
  const [error, setError] = useState<string | null>(null)

  function limpiarFormulario() {
    setEditandoId(null)
    setNombre('')
    setPrecios({ AUTO: '', CAMIONETA: '', MOTO: '' })
    setError(null)
  }

  function editarServicio(servicio: Servicio) {
    setEditandoId(servicio.id)
    setNombre(servicio.nombre)
    setPrecios({
      AUTO: servicio.precios.AUTO?.toString() ?? '',
      CAMIONETA: servicio.precios.CAMIONETA?.toString() ?? '',
      MOTO: servicio.precios.MOTO?.toString() ?? '',
    })
    setError(null)
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    const input = {
      nombre,
      precios: Object.fromEntries(
        TIPOS.filter((tipo) => precios[tipo].trim() !== '').map((tipo) => [tipo, Number(precios[tipo])]),
      ),
    }
    try {
      if (editandoId) {
        await editar.mutateAsync({ id: editandoId, input })
      } else {
        await crear.mutateAsync(input)
      }
      limpiarFormulario()
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'No se pudo guardar el servicio')
    }
  }

  if (isLoading) {
    return <p className="text-slate-600">Cargando servicios...</p>
  }

  return (
    <div className="space-y-6">
      <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white">
        <table className="w-full text-left text-sm">
          <thead className="border-b border-slate-200 bg-slate-50 text-slate-600">
            <tr>
              <th className="px-4 py-2">Nombre</th>
              {TIPOS.map((tipo) => (
                <th key={tipo} className="px-4 py-2">
                  {ETIQUETAS[tipo]}
                </th>
              ))}
              <th className="px-4 py-2">Estado</th>
              {esDueno && <th className="px-4 py-2">Acciones</th>}
            </tr>
          </thead>
          <tbody>
            {servicios?.map((servicio) => (
              <tr key={servicio.id} className="border-b border-slate-100 last:border-0">
                <td className="px-4 py-2 text-slate-900">{servicio.nombre}</td>
                {TIPOS.map((tipo) => (
                  <td key={tipo} className="px-4 py-2 text-slate-600">
                    {servicio.precios[tipo] != null ? `$${servicio.precios[tipo]}` : '—'}
                  </td>
                ))}
                <td className="px-4 py-2">
                  {servicio.activo ? (
                    <span className="text-green-600">Activo</span>
                  ) : (
                    <span className="text-slate-400">Inactivo</span>
                  )}
                </td>
                {esDueno && (
                  <td className="px-4 py-2 space-x-3">
                    <button onClick={() => editarServicio(servicio)} className="text-slate-700 underline">
                      Editar
                    </button>
                    {servicio.activo && (
                      <button onClick={() => desactivar.mutate(servicio.id)} className="text-red-600 underline">
                        Dar de baja
                      </button>
                    )}
                  </td>
                )}
              </tr>
            ))}
            {servicios?.length === 0 && (
              <tr>
                <td colSpan={TIPOS.length + (esDueno ? 3 : 2)} className="px-4 py-6 text-center text-slate-500">
                  Todavía no hay servicios cargados.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>

      {esDueno && (
        <form onSubmit={handleSubmit} className="max-w-md space-y-3 rounded-lg border border-slate-200 bg-white p-4">
          <h2 className="font-semibold text-slate-900">{editandoId ? 'Editar servicio' : 'Nuevo servicio'}</h2>

          <div className="space-y-1">
            <label htmlFor="nombre" className="block text-sm font-medium text-slate-700">
              Nombre
            </label>
            <input
              id="nombre"
              type="text"
              value={nombre}
              onChange={(e) => setNombre(e.target.value)}
              className="w-full rounded border border-slate-300 px-3 py-2 text-slate-900"
              required
            />
          </div>

          <div className="grid grid-cols-3 gap-2">
            {TIPOS.map((tipo) => (
              <div key={tipo} className="space-y-1">
                <label htmlFor={`precio-${tipo}`} className="block text-sm font-medium text-slate-700">
                  {ETIQUETAS[tipo]}
                </label>
                <input
                  id={`precio-${tipo}`}
                  type="number"
                  min="0"
                  step="0.01"
                  value={precios[tipo]}
                  onChange={(e) => setPrecios((prev) => ({ ...prev, [tipo]: e.target.value }))}
                  className="w-full rounded border border-slate-300 px-3 py-2 text-slate-900"
                />
              </div>
            ))}
          </div>

          {error && <p className="text-sm text-red-600">{error}</p>}

          <div className="flex gap-2">
            <button
              type="submit"
              disabled={crear.isPending || editar.isPending}
              className="rounded bg-slate-900 px-4 py-2 text-white disabled:opacity-50"
            >
              {editandoId ? 'Guardar cambios' : 'Crear servicio'}
            </button>
            {editandoId && (
              <button
                type="button"
                onClick={limpiarFormulario}
                className="rounded border border-slate-300 px-4 py-2 text-slate-700"
              >
                Cancelar
              </button>
            )}
          </div>
        </form>
      )}
    </div>
  )
}
