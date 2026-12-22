import { Link } from 'react-router-dom'
import { useEliminarOrden } from '../ordenes/useOrdenes'
import { useDescartarSugerencia, usePendientes } from './useSugerencias'

export function SugerenciasPage() {
  const { data: sugerencias, isLoading } = usePendientes()
  const eliminar = useEliminarOrden()
  const descartar = useDescartarSugerencia()

  if (isLoading) {
    return <p className="text-slate-600">Cargando sugerencias...</p>
  }

  return (
    <div className="space-y-3">
      {sugerencias?.length === 0 && <p className="text-slate-500">No hay sugerencias pendientes.</p>}
      {sugerencias?.map((sugerencia) => (
        <div key={sugerencia.id} className="rounded-lg border border-slate-200 bg-white p-4">
          <div className="flex items-center justify-between">
            <span className="font-semibold text-slate-900">
              {sugerencia.accion} — {sugerencia.patente}
            </span>
            <span className="text-xs text-slate-400">{new Date(sugerencia.fecha).toLocaleString()}</span>
          </div>
          <p className="mt-1 text-sm text-slate-600">
            {sugerencia.usuario}: "{sugerencia.motivo}"
          </p>
          <div className="mt-3 flex gap-2">
            {sugerencia.tipo === 'ELIMINACION' ? (
              <button
                onClick={() => eliminar.mutate(sugerencia.ordenId)}
                className="rounded bg-red-700 px-3 py-1.5 text-sm text-white"
              >
                Eliminar orden
              </button>
            ) : (
              <Link to="/" className="rounded bg-slate-900 px-3 py-1.5 text-sm text-white">
                Ir al tablero a editar servicios
              </Link>
            )}
            <button
              onClick={() => descartar.mutate(sugerencia.id)}
              className="rounded border border-slate-300 px-3 py-1.5 text-sm text-slate-700"
            >
              Descartar
            </button>
          </div>
        </div>
      ))}
    </div>
  )
}
