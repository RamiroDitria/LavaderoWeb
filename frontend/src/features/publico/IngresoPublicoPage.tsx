import { useMutation, useQuery } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { useParams } from 'react-router-dom'
import { Button } from '../../components/ui/Button'
import { Input, Select } from '../../components/ui/Field'
import { Skeleton } from '../../components/ui/Skeleton'
import { CheckIcon, SparklesIcon } from '../../components/ui/icons'
import { ApiError, api } from '../../lib/api'
import { formatearPrecio } from '../../lib/fechas'
import type { TipoVehiculo } from '../servicios/types'

interface ServicioPublico {
  id: number
  nombre: string
  precioAuto: number | null
  precioCamioneta: number | null
  precioMoto: number | null
}

interface LavaderoPublico {
  nombre: string
  slug: string
  servicios: ServicioPublico[]
}

const PRECIO_POR_TIPO: Record<TipoVehiculo, keyof ServicioPublico> = {
  AUTO: 'precioAuto',
  CAMIONETA: 'precioCamioneta',
  MOTO: 'precioMoto',
}

/** Formulario público del QR: lo usa el cliente del lavadero, sin cuenta ni login. */
export function IngresoPublicoPage() {
  const { slug = '' } = useParams()
  const { data: lavadero, isLoading, isError } = useQuery<LavaderoPublico>({
    queryKey: ['publico', slug],
    queryFn: () => api<LavaderoPublico>(`/publico/lavaderos/${slug}`),
    retry: false,
  })

  const [patente, setPatente] = useState('')
  const [tipo, setTipo] = useState<TipoVehiculo>('AUTO')
  const [nombre, setNombre] = useState('')
  const [apellido, setApellido] = useState('')
  const [telefono, setTelefono] = useState('')
  const [servicioIds, setServicioIds] = useState<number[]>([])
  const [error, setError] = useState<string | null>(null)

  const registrar = useMutation({
    mutationFn: () =>
      api<{ mensaje: string }>(`/publico/lavaderos/${slug}/ingresos`, {
        method: 'POST',
        body: JSON.stringify({ patente, tipo, nombre, apellido, telefono, servicioIds }),
      }),
  })

  function precioDe(servicio: ServicioPublico) {
    return servicio[PRECIO_POR_TIPO[tipo]] as number | null
  }

  const disponibles = (lavadero?.servicios ?? []).filter((s) => precioDe(s) != null)
  const total = disponibles
    .filter((s) => servicioIds.includes(s.id))
    .reduce((suma, s) => suma + (precioDe(s) ?? 0), 0)

  function toggleServicio(id: number) {
    setServicioIds((prev) => (prev.includes(id) ? prev.filter((s) => s !== id) : [...prev, id]))
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    if (servicioIds.length === 0) {
      setError('Elegí al menos un servicio')
      return
    }
    try {
      await registrar.mutateAsync()
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'No se pudo registrar tu auto')
    }
  }

  return (
    <div className="min-h-screen bg-zinc-50 px-4 py-8">
      <div className="mx-auto w-full max-w-md space-y-5">
        <div className="flex flex-col items-center gap-2 text-center">
          <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-indigo-600 text-white">
            <SparklesIcon className="h-6 w-6" />
          </div>
          {isLoading ? (
            <Skeleton className="h-6 w-40" />
          ) : (
            <h1 className="text-xl font-semibold tracking-tight text-zinc-900">
              {isError ? 'Lavadero no encontrado' : lavadero?.nombre}
            </h1>
          )}
          {!isError && <p className="text-sm text-zinc-500">Cargá tu auto y te avisamos cuando esté listo</p>}
        </div>

        {isError && (
          <div className="rounded-xl border border-zinc-200 bg-white p-6 text-center text-sm text-zinc-500">
            El link no es válido o el lavadero no está recibiendo autos por acá. Consultá en el mostrador.
          </div>
        )}

        {registrar.isSuccess && (
          <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-6 text-center">
            <div className="mx-auto mb-2 flex h-11 w-11 items-center justify-center rounded-full bg-emerald-600 text-white">
              <CheckIcon className="h-6 w-6" />
            </div>
            <p className="font-medium text-emerald-900">{registrar.data?.mensaje}</p>
            <p className="mt-1 text-sm text-emerald-700">Ya podés dejar el auto. Total estimado: {formatearPrecio(total)}</p>
          </div>
        )}

        {!isError && !registrar.isSuccess && !isLoading && (
          <form onSubmit={handleSubmit} className="space-y-4 rounded-xl border border-zinc-200 bg-white p-5 shadow-sm">
            <div className="grid grid-cols-2 gap-3">
              <Input
                label="Patente"
                value={patente}
                onChange={(e) => setPatente(e.target.value.toUpperCase())}
                placeholder="AB123CD"
                required
              />
              <Select label="Tipo" value={tipo} onChange={(e) => setTipo(e.target.value as TipoVehiculo)}>
                <option value="AUTO">Auto</option>
                <option value="CAMIONETA">Camioneta</option>
                <option value="MOTO">Moto</option>
              </Select>
            </div>

            <div className="grid grid-cols-2 gap-3">
              <Input label="Nombre" value={nombre} onChange={(e) => setNombre(e.target.value)} required />
              <Input label="Apellido" value={apellido} onChange={(e) => setApellido(e.target.value)} required />
            </div>
            <Input
              label="Teléfono"
              type="tel"
              value={telefono}
              onChange={(e) => setTelefono(e.target.value)}
              placeholder="Para avisarte cuando esté listo"
              required
            />

            <div className="space-y-2">
              <p className="text-xs font-medium text-zinc-600">Servicios</p>
              {disponibles.length === 0 ? (
                <p className="text-sm text-zinc-400">
                  No hay servicios disponibles para ese tipo de vehículo. Consultá en el mostrador.
                </p>
              ) : (
                <div className="space-y-1">
                  {disponibles.map((servicio) => (
                    <label
                      key={servicio.id}
                      className="flex cursor-pointer items-center justify-between gap-2 rounded-lg border border-zinc-200 px-3 py-2.5 text-sm transition-colors duration-150 hover:bg-zinc-50 has-[:checked]:border-indigo-300 has-[:checked]:bg-indigo-50"
                    >
                      <span className="flex items-center gap-2.5 text-zinc-700">
                        <input
                          type="checkbox"
                          checked={servicioIds.includes(servicio.id)}
                          onChange={() => toggleServicio(servicio.id)}
                          className="h-4 w-4 rounded border-zinc-300 text-indigo-600 focus:ring-indigo-500"
                        />
                        {servicio.nombre}
                      </span>
                      <span className="shrink-0 font-medium text-zinc-900 tabular-nums">
                        {formatearPrecio(precioDe(servicio) ?? 0)}
                      </span>
                    </label>
                  ))}
                </div>
              )}
            </div>

            {servicioIds.length > 0 && (
              <div className="flex items-center justify-between rounded-lg bg-zinc-50 px-3 py-2.5">
                <span className="text-sm text-zinc-500">Total</span>
                <span className="text-lg font-semibold text-zinc-900 tabular-nums">{formatearPrecio(total)}</span>
              </div>
            )}

            {error && (
              <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 ring-1 ring-inset ring-red-200">
                {error}
              </p>
            )}

            <Button type="submit" disabled={registrar.isPending} className="w-full">
              {registrar.isPending ? 'Registrando...' : 'Registrar mi auto'}
            </Button>
          </form>
        )}
      </div>
    </div>
  )
}
