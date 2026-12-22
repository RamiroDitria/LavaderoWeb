import { useState } from 'react'
import { useHistorial } from './useHistorial'

function hoyISO() {
  const hoy = new Date()
  const mes = String(hoy.getMonth() + 1).padStart(2, '0')
  const dia = String(hoy.getDate()).padStart(2, '0')
  return `${hoy.getFullYear()}-${mes}-${dia}`
}

export function HistorialPage() {
  const [desde, setDesde] = useState(hoyISO())
  const [hasta, setHasta] = useState(hoyISO())
  const [patente, setPatente] = useState('')
  const [buscado, setBuscado] = useState(false)

  const { data: ordenes, isLoading, isFetching } = useHistorial(desde, hasta, patente, buscado)

  return (
    <div className="space-y-4">
      <form
        onSubmit={(e) => {
          e.preventDefault()
          setBuscado(true)
        }}
        className="flex flex-wrap items-end gap-3 rounded-lg border border-slate-200 bg-white p-4"
      >
        <div className="space-y-1">
          <label className="block text-sm font-medium text-slate-700">Desde</label>
          <input
            type="date"
            value={desde}
            onChange={(e) => setDesde(e.target.value)}
            className="rounded border border-slate-300 px-3 py-2"
          />
        </div>
        <div className="space-y-1">
          <label className="block text-sm font-medium text-slate-700">Hasta</label>
          <input
            type="date"
            value={hasta}
            onChange={(e) => setHasta(e.target.value)}
            className="rounded border border-slate-300 px-3 py-2"
          />
        </div>
        <div className="space-y-1">
          <label className="block text-sm font-medium text-slate-700">Patente</label>
          <input
            value={patente}
            onChange={(e) => setPatente(e.target.value)}
            placeholder="Opcional"
            className="rounded border border-slate-300 px-3 py-2"
          />
        </div>
        <button type="submit" className="rounded bg-slate-900 px-4 py-2 text-white">
          Buscar
        </button>
      </form>

      {buscado && (isLoading || isFetching) && <p className="text-slate-600">Buscando...</p>}

      {buscado && ordenes && !isFetching && (
        <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-slate-600">
              <tr>
                <th className="px-4 py-2">Patente</th>
                <th className="px-4 py-2">Cliente</th>
                <th className="px-4 py-2">Estado</th>
                <th className="px-4 py-2">Ingreso</th>
                <th className="px-4 py-2">Cobro</th>
                <th className="px-4 py-2">Medio de pago</th>
                <th className="px-4 py-2">Total</th>
              </tr>
            </thead>
            <tbody>
              {ordenes.map((orden) => (
                <tr key={orden.id} className="border-b border-slate-100 last:border-0">
                  <td className="px-4 py-2 text-slate-900">{orden.patente}</td>
                  <td className="px-4 py-2 text-slate-600">{orden.clienteNombre}</td>
                  <td className="px-4 py-2 text-slate-600">{orden.estado}</td>
                  <td className="px-4 py-2 text-slate-600">{new Date(orden.fechaIngreso).toLocaleString()}</td>
                  <td className="px-4 py-2 text-slate-600">
                    {orden.fechaCobro ? new Date(orden.fechaCobro).toLocaleString() : '—'}
                  </td>
                  <td className="px-4 py-2 text-slate-600">{orden.medioPago ?? '—'}</td>
                  <td className="px-4 py-2 text-slate-900">${orden.total}</td>
                </tr>
              ))}
              {ordenes.length === 0 && (
                <tr>
                  <td colSpan={7} className="px-4 py-6 text-center text-slate-500">
                    Sin resultados para el filtro elegido.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
