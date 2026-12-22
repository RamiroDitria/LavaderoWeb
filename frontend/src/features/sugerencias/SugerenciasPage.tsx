import { Link } from 'react-router-dom'
import { Badge } from '../../components/ui/Badge'
import { Button } from '../../components/ui/Button'
import { Card } from '../../components/ui/Card'
import { EmptyState } from '../../components/ui/EmptyState'
import { Skeleton } from '../../components/ui/Skeleton'
import { LightbulbIcon, TrashIcon, XIcon } from '../../components/ui/icons'
import { useEliminarOrden } from '../ordenes/useOrdenes'
import { useDescartarSugerencia, usePendientes } from './useSugerencias'

export function SugerenciasPage() {
  const { data: sugerencias, isLoading } = usePendientes()
  const eliminar = useEliminarOrden()
  const descartar = useDescartarSugerencia()

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold tracking-tight text-zinc-900">Sugerencias</h1>
        <p className="text-sm text-zinc-500">Pedidos del equipo sobre órdenes del tablero</p>
      </div>

      {isLoading ? (
        <div className="space-y-3">
          <Skeleton className="h-28 w-full" />
          <Skeleton className="h-28 w-full" />
        </div>
      ) : sugerencias?.length === 0 ? (
        <Card>
          <EmptyState icono={<LightbulbIcon className="h-7 w-7" />} mensaje="No hay sugerencias pendientes." />
        </Card>
      ) : (
        <div className="space-y-3">
          {sugerencias?.map((sugerencia) => (
            <Card key={sugerencia.id} className="p-5">
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div className="min-w-0 space-y-1.5">
                  <div className="flex items-center gap-2">
                    <Badge tono={sugerencia.tipo === 'ELIMINACION' ? 'rojo' : 'ambar'}>{sugerencia.accion}</Badge>
                    <span className="font-semibold tracking-tight text-zinc-900">{sugerencia.patente}</span>
                  </div>
                  <p className="text-sm text-zinc-600">"{sugerencia.motivo}"</p>
                  <p className="text-xs text-zinc-400">
                    {sugerencia.usuario} ·{' '}
                    {new Date(sugerencia.fecha).toLocaleString('es-AR', { dateStyle: 'short', timeStyle: 'short' })}
                  </p>
                </div>
                <div className="flex shrink-0 gap-2">
                  {sugerencia.tipo === 'ELIMINACION' ? (
                    <Button variante="danger" tamano="sm" onClick={() => eliminar.mutate(sugerencia.ordenId)}>
                      <TrashIcon className="h-3.5 w-3.5" />
                      Eliminar orden
                    </Button>
                  ) : (
                    <Link
                      to="/"
                      className="inline-flex h-8 items-center justify-center gap-1.5 rounded-lg bg-indigo-600 px-3 text-xs font-medium text-white shadow-sm shadow-indigo-600/20 transition-all duration-150 hover:bg-indigo-700"
                    >
                      Ir al tablero
                    </Link>
                  )}
                  <Button variante="secondary" tamano="sm" onClick={() => descartar.mutate(sugerencia.id)}>
                    <XIcon className="h-3.5 w-3.5" />
                    Descartar
                  </Button>
                </div>
              </div>
            </Card>
          ))}
        </div>
      )}
    </div>
  )
}
