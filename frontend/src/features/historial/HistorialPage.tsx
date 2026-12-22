import { useState } from 'react'
import { Badge } from '../../components/ui/Badge'
import { Button } from '../../components/ui/Button'
import { Card, CardHeader, CardTitle } from '../../components/ui/Card'
import { EmptyState } from '../../components/ui/EmptyState'
import { Input } from '../../components/ui/Field'
import { SkeletonTabla } from '../../components/ui/Skeleton'
import { ClockIcon } from '../../components/ui/icons'
import type { EstadoOrden } from '../ordenes/types'
import { useHistorial } from './useHistorial'

const ESTADOS: Record<EstadoOrden, { texto: string; tono: 'ambar' | 'azul' | 'verde' | 'neutral' }> = {
  EN_ESPERA: { texto: 'En espera', tono: 'ambar' },
  LAVANDO: { texto: 'En lavado', tono: 'azul' },
  LISTO: { texto: 'Listo', tono: 'verde' },
  COBRADO_RETIRADO: { texto: 'Cobrado', tono: 'neutral' },
}

function hoyISO() {
  const hoy = new Date()
  const mes = String(hoy.getMonth() + 1).padStart(2, '0')
  const dia = String(hoy.getDate()).padStart(2, '0')
  return `${hoy.getFullYear()}-${mes}-${dia}`
}

function formatearFecha(valor: string | null) {
  return valor ? new Date(valor).toLocaleString('es-AR', { dateStyle: 'short', timeStyle: 'short' }) : '—'
}

export function HistorialPage() {
  const [desde, setDesde] = useState(hoyISO())
  const [hasta, setHasta] = useState(hoyISO())
  const [patente, setPatente] = useState('')
  const [buscado, setBuscado] = useState(false)

  const { data: ordenes, isFetching } = useHistorial(desde, hasta, patente, buscado)

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold tracking-tight text-zinc-900">Historial</h1>
        <p className="text-sm text-zinc-500">Órdenes por fecha de ingreso</p>
      </div>

      <Card>
        <form
          onSubmit={(e) => {
            e.preventDefault()
            setBuscado(true)
          }}
          className="flex flex-wrap items-end gap-3 p-5"
        >
          <Input label="Desde" type="date" value={desde} onChange={(e) => setDesde(e.target.value)} />
          <Input label="Hasta" type="date" value={hasta} onChange={(e) => setHasta(e.target.value)} />
          <Input
            label="Patente"
            value={patente}
            onChange={(e) => setPatente(e.target.value)}
            placeholder="Opcional"
          />
          <Button type="submit">Buscar</Button>
        </form>
      </Card>

      {buscado && (
        <Card>
          <CardHeader>
            <CardTitle>Resultados</CardTitle>
            {ordenes && !isFetching && (
              <span className="text-xs text-zinc-400 tabular-nums">{ordenes.length} órdenes</span>
            )}
          </CardHeader>
          {isFetching ? (
            <SkeletonTabla />
          ) : ordenes?.length === 0 ? (
            <EmptyState icono={<ClockIcon className="h-7 w-7" />} mensaje="Sin resultados para el filtro elegido." />
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="border-b border-zinc-100 text-xs uppercase tracking-wide text-zinc-400">
                    <th className="px-5 py-2.5 font-medium">Patente</th>
                    <th className="px-5 py-2.5 font-medium">Cliente</th>
                    <th className="px-5 py-2.5 font-medium">Estado</th>
                    <th className="px-5 py-2.5 font-medium">Ingreso</th>
                    <th className="px-5 py-2.5 font-medium">Cobro</th>
                    <th className="px-5 py-2.5 font-medium">Pago</th>
                    <th className="px-5 py-2.5 text-right font-medium">Total</th>
                  </tr>
                </thead>
                <tbody>
                  {ordenes?.map((orden) => (
                    <tr
                      key={orden.id}
                      className="border-b border-zinc-50 transition-colors duration-150 last:border-0 hover:bg-zinc-50/60"
                    >
                      <td className="px-5 py-3 font-medium text-zinc-900">{orden.patente}</td>
                      <td className="px-5 py-3 text-zinc-600">{orden.clienteNombre}</td>
                      <td className="px-5 py-3">
                        <Badge tono={ESTADOS[orden.estado].tono}>{ESTADOS[orden.estado].texto}</Badge>
                      </td>
                      <td className="px-5 py-3 text-zinc-500 tabular-nums">{formatearFecha(orden.fechaIngreso)}</td>
                      <td className="px-5 py-3 text-zinc-500 tabular-nums">{formatearFecha(orden.fechaCobro)}</td>
                      <td className="px-5 py-3 text-zinc-600">
                        {orden.medioPago ? (
                          <Badge tono="indigo">{orden.medioPago === 'EFECTIVO' ? 'Efectivo' : 'Transferencia'}</Badge>
                        ) : (
                          '—'
                        )}
                      </td>
                      <td className="px-5 py-3 text-right font-medium text-zinc-900 tabular-nums">
                        ${orden.total.toLocaleString('es-AR')}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>
      )}
    </div>
  )
}
