import { useState, type FormEvent } from 'react'
import { Badge } from '../../components/ui/Badge'
import { Button } from '../../components/ui/Button'
import { Card, CardHeader, CardTitle } from '../../components/ui/Card'
import { EmptyState } from '../../components/ui/EmptyState'
import { Input } from '../../components/ui/Field'
import { SkeletonTabla } from '../../components/ui/Skeleton'
import { PencilIcon, TrashIcon, WrenchIcon } from '../../components/ui/icons'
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

function formatearPrecio(valor: number) {
  return `$${valor.toLocaleString('es-AR')}`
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

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold tracking-tight text-zinc-900">Servicios</h1>
        <p className="text-sm text-zinc-500">Precios por tipo de vehículo</p>
      </div>

      <div className="grid grid-cols-1 gap-6 xl:grid-cols-[2fr_1fr]">
        <Card>
          <CardHeader>
            <CardTitle>Lista de servicios</CardTitle>
          </CardHeader>
          {isLoading ? (
            <SkeletonTabla />
          ) : servicios?.length === 0 ? (
            <EmptyState icono={<WrenchIcon className="h-7 w-7" />} mensaje="Todavía no hay servicios cargados." />
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="border-b border-zinc-100 text-xs uppercase tracking-wide text-zinc-400">
                    <th className="px-5 py-2.5 font-medium">Nombre</th>
                    {TIPOS.map((tipo) => (
                      <th key={tipo} className="px-5 py-2.5 font-medium">
                        {ETIQUETAS[tipo]}
                      </th>
                    ))}
                    <th className="px-5 py-2.5 font-medium">Estado</th>
                    {esDueno && <th className="px-5 py-2.5" />}
                  </tr>
                </thead>
                <tbody>
                  {servicios?.map((servicio) => (
                    <tr
                      key={servicio.id}
                      className="border-b border-zinc-50 transition-colors duration-150 last:border-0 hover:bg-zinc-50/60"
                    >
                      <td className="px-5 py-3 font-medium text-zinc-900">{servicio.nombre}</td>
                      {TIPOS.map((tipo) => (
                        <td key={tipo} className="px-5 py-3 text-zinc-600 tabular-nums">
                          {servicio.precios[tipo] != null ? formatearPrecio(servicio.precios[tipo]!) : '—'}
                        </td>
                      ))}
                      <td className="px-5 py-3">
                        <Badge tono={servicio.activo ? 'verde' : 'neutral'}>
                          {servicio.activo ? 'Activo' : 'Inactivo'}
                        </Badge>
                      </td>
                      {esDueno && (
                        <td className="px-5 py-3">
                          <div className="flex justify-end gap-1">
                            <Button variante="ghost" tamano="sm" onClick={() => editarServicio(servicio)}>
                              <PencilIcon className="h-3.5 w-3.5" />
                              Editar
                            </Button>
                            {servicio.activo && (
                              <Button
                                variante="ghost"
                                tamano="sm"
                                onClick={() => desactivar.mutate(servicio.id)}
                                className="hover:bg-red-50 hover:text-red-600"
                              >
                                <TrashIcon className="h-3.5 w-3.5" />
                                Baja
                              </Button>
                            )}
                          </div>
                        </td>
                      )}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>

        {esDueno && (
          <Card className="h-fit">
            <CardHeader>
              <CardTitle>{editandoId ? 'Editar servicio' : 'Nuevo servicio'}</CardTitle>
            </CardHeader>
            <form onSubmit={handleSubmit} className="space-y-4 p-5">
              <Input label="Nombre" value={nombre} onChange={(e) => setNombre(e.target.value)} required />

              <div className="grid grid-cols-3 gap-2">
                {TIPOS.map((tipo) => (
                  <Input
                    key={tipo}
                    label={ETIQUETAS[tipo]}
                    type="number"
                    min="0"
                    step="0.01"
                    value={precios[tipo]}
                    onChange={(e) => setPrecios((prev) => ({ ...prev, [tipo]: e.target.value }))}
                  />
                ))}
              </div>

              {error && (
                <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 ring-1 ring-inset ring-red-200">
                  {error}
                </p>
              )}

              <div className="flex gap-2">
                <Button type="submit" disabled={crear.isPending || editar.isPending}>
                  {editandoId ? 'Guardar cambios' : 'Crear servicio'}
                </Button>
                {editandoId && (
                  <Button type="button" variante="secondary" onClick={limpiarFormulario}>
                    Cancelar
                  </Button>
                )}
              </div>
            </form>
          </Card>
        )}
      </div>
    </div>
  )
}
