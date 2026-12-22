import { useEffect, useState, type FormEvent } from 'react'
import { Button } from '../../components/ui/Button'
import { Card, CardHeader, CardTitle } from '../../components/ui/Card'
import { Input, Select } from '../../components/ui/Field'
import { Skeleton, SkeletonTabla } from '../../components/ui/Skeleton'
import { ApiError } from '../../lib/api'
import { formatearPrecio, hoyISO, lunesDeEstaSemana, primerDiaDelMes } from '../../lib/fechas'
import {
  descargarPdf,
  useConfigReportes,
  useEnviarReporte,
  useGuardarConfigReportes,
  useResumen,
} from './useReportes'

export function ReportesPage() {
  const [desde, setDesde] = useState(hoyISO())
  const [hasta, setHasta] = useState(hoyISO())
  const [aviso, setAviso] = useState<{ tipo: 'ok' | 'error'; texto: string } | null>(null)

  const { data: resumen, isFetching } = useResumen(desde, hasta, true)
  const enviar = useEnviarReporte()

  function aplicarAtajo(nuevoDesde: string) {
    setDesde(nuevoDesde)
    setHasta(hoyISO())
  }

  async function handleDescargar() {
    setAviso(null)
    try {
      await descargarPdf(desde, hasta)
    } catch (err) {
      setAviso({ tipo: 'error', texto: err instanceof ApiError ? err.message : 'No se pudo descargar el PDF' })
    }
  }

  async function handleEnviar() {
    setAviso(null)
    try {
      await enviar.mutateAsync({ desde, hasta })
      setAviso({ tipo: 'ok', texto: 'Reporte enviado por mail.' })
    } catch (err) {
      setAviso({ tipo: 'error', texto: err instanceof ApiError ? err.message : 'No se pudo enviar el reporte' })
    }
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold tracking-tight text-zinc-900">Reportes</h1>
        <p className="text-sm text-zinc-500">Resumen del negocio por período</p>
      </div>

      <Card>
        <div className="flex flex-wrap items-end gap-3 p-5">
          <Input label="Desde" type="date" value={desde} onChange={(e) => setDesde(e.target.value)} />
          <Input label="Hasta" type="date" value={hasta} onChange={(e) => setHasta(e.target.value)} />
          <div className="flex gap-1.5">
            <Button variante="secondary" tamano="sm" onClick={() => aplicarAtajo(hoyISO())}>
              Hoy
            </Button>
            <Button variante="secondary" tamano="sm" onClick={() => aplicarAtajo(lunesDeEstaSemana())}>
              Esta semana
            </Button>
            <Button variante="secondary" tamano="sm" onClick={() => aplicarAtajo(primerDiaDelMes())}>
              Este mes
            </Button>
          </div>
          <div className="ml-auto flex gap-2">
            <Button variante="secondary" onClick={handleDescargar}>
              Descargar PDF
            </Button>
            <Button onClick={handleEnviar} disabled={enviar.isPending}>
              {enviar.isPending ? 'Enviando...' : 'Enviar por mail'}
            </Button>
          </div>
        </div>
      </Card>

      {aviso && (
        <p
          className={`rounded-lg px-3 py-2 text-sm ring-1 ring-inset ${
            aviso.tipo === 'ok'
              ? 'bg-emerald-50 text-emerald-700 ring-emerald-200'
              : 'bg-red-50 text-red-700 ring-red-200'
          }`}
        >
          {aviso.texto}
        </p>
      )}

      {isFetching || !resumen ? (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
          <Skeleton className="h-24 w-full" />
          <Skeleton className="h-24 w-full" />
          <Skeleton className="h-24 w-full" />
        </div>
      ) : (
        <>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <Metrica titulo="Vehículos ingresados" valor={String(resumen.vehiculosIngresados)} />
            <Metrica titulo="Servicios realizados" valor={String(resumen.serviciosRealizados)} />
            <Metrica titulo="Total recaudado" valor={formatearPrecio(resumen.total)} destacado />
          </div>

          <div className="grid grid-cols-1 gap-6 xl:grid-cols-[2fr_1fr]">
            <Card>
              <CardHeader>
                <CardTitle>Servicios por tipo</CardTitle>
                <span className="text-xs text-zinc-400">{resumen.periodo}</span>
              </CardHeader>
              {isFetching ? (
                <SkeletonTabla />
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-left text-sm">
                    <thead>
                      <tr className="border-b border-zinc-100 text-xs uppercase tracking-wide text-zinc-400">
                        <th className="px-5 py-2.5 font-medium">Servicio</th>
                        <th className="px-5 py-2.5 text-right font-medium">Cantidad</th>
                        <th className="px-5 py-2.5 text-right font-medium">Monto</th>
                      </tr>
                    </thead>
                    <tbody>
                      {resumen.porServicio.map((servicio) => (
                        <tr
                          key={servicio.servicio}
                          className="border-b border-zinc-50 transition-colors duration-150 last:border-0 hover:bg-zinc-50/60"
                        >
                          <td className="px-5 py-3 font-medium text-zinc-900">{servicio.servicio}</td>
                          <td className="px-5 py-3 text-right text-zinc-600 tabular-nums">{servicio.cantidad}</td>
                          <td className="px-5 py-3 text-right text-zinc-600 tabular-nums">
                            {formatearPrecio(servicio.total)}
                          </td>
                        </tr>
                      ))}
                      {resumen.porServicio.length === 0 && (
                        <tr>
                          <td colSpan={3} className="px-5 py-6 text-center text-sm text-zinc-400">
                            No hay servicios cargados.
                          </td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>
              )}
            </Card>

            <Card className="h-fit">
              <CardHeader>
                <CardTitle>Recaudación</CardTitle>
              </CardHeader>
              <div className="space-y-3 p-5 text-sm">
                <Linea etiqueta="Efectivo" valor={formatearPrecio(resumen.totalEfectivo)} />
                <Linea etiqueta="Transferencia" valor={formatearPrecio(resumen.totalTransferencia)} />
                <div className="border-t border-zinc-100 pt-3">
                  <Linea etiqueta="Total" valor={formatearPrecio(resumen.total)} destacado />
                </div>
                <Linea etiqueta="Órdenes cobradas" valor={String(resumen.ordenesCobradas)} />
              </div>
            </Card>
          </div>
        </>
      )}

      <ConfigCard />
    </div>
  )
}

function Metrica({ titulo, valor, destacado }: { titulo: string; valor: string; destacado?: boolean }) {
  return (
    <Card className="p-5">
      <p className="text-xs font-medium uppercase tracking-wide text-zinc-400">{titulo}</p>
      <p className={`mt-1 text-3xl font-bold tracking-tight tabular-nums ${destacado ? 'text-indigo-600' : 'text-zinc-900'}`}>
        {valor}
      </p>
    </Card>
  )
}

function Linea({ etiqueta, valor, destacado }: { etiqueta: string; valor: string; destacado?: boolean }) {
  return (
    <div className="flex items-center justify-between">
      <span className="text-zinc-500">{etiqueta}</span>
      <span className={`tabular-nums ${destacado ? 'text-base font-semibold text-zinc-900' : 'text-zinc-700'}`}>
        {valor}
      </span>
    </div>
  )
}

function ConfigCard() {
  const { data: config } = useConfigReportes()
  const guardar = useGuardarConfigReportes()

  const [mailDestino, setMailDestino] = useState('')
  const [horaCierre, setHoraCierre] = useState(20)
  const [diarioHabilitado, setDiarioHabilitado] = useState(true)
  const [semanalHabilitado, setSemanalHabilitado] = useState(true)
  const [aviso, setAviso] = useState<{ tipo: 'ok' | 'error'; texto: string } | null>(null)

  useEffect(() => {
    if (config) {
      setMailDestino(config.mailDestino ?? '')
      setHoraCierre(config.horaCierre)
      setDiarioHabilitado(config.diarioHabilitado)
      setSemanalHabilitado(config.semanalHabilitado)
    }
  }, [config])

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setAviso(null)
    try {
      await guardar.mutateAsync({ mailDestino, horaCierre, diarioHabilitado, semanalHabilitado })
      setAviso({ tipo: 'ok', texto: 'Configuración guardada.' })
    } catch (err) {
      setAviso({ tipo: 'error', texto: err instanceof ApiError ? err.message : 'No se pudo guardar' })
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>Reportes automáticos</CardTitle>
      </CardHeader>
      <form onSubmit={handleSubmit} className="space-y-4 p-5">
        {config && !config.mailDePlataformaConfigurado && (
          <p className="rounded-lg bg-amber-50 px-3 py-2 text-sm text-amber-700 ring-1 ring-inset ring-amber-200">
            El servidor de mail de la plataforma todavía no está configurado, así que los envíos no van a salir.
            La descarga del PDF funciona igual.
          </p>
        )}

        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
          <Input
            label="Mail al que llegan los reportes"
            type="email"
            value={mailDestino}
            onChange={(e) => setMailDestino(e.target.value)}
            placeholder="dueño@ejemplo.com"
          />
          <Select label="Hora de cierre" value={horaCierre} onChange={(e) => setHoraCierre(Number(e.target.value))}>
            {Array.from({ length: 24 }).map((_, hora) => (
              <option key={hora} value={hora}>
                {String(hora).padStart(2, '0')}:00
              </option>
            ))}
          </Select>
        </div>

        <div className="space-y-1">
          <label className="flex cursor-pointer items-center gap-2.5 rounded-lg px-2.5 py-2 text-sm text-zinc-700 transition-colors duration-150 hover:bg-zinc-50">
            <input
              type="checkbox"
              checked={diarioHabilitado}
              onChange={(e) => setDiarioHabilitado(e.target.checked)}
              className="h-4 w-4 rounded border-zinc-300 text-indigo-600 focus:ring-indigo-500"
            />
            Mandar el reporte diario al cierre de la jornada
          </label>
          <label className="flex cursor-pointer items-center gap-2.5 rounded-lg px-2.5 py-2 text-sm text-zinc-700 transition-colors duration-150 hover:bg-zinc-50">
            <input
              type="checkbox"
              checked={semanalHabilitado}
              onChange={(e) => setSemanalHabilitado(e.target.checked)}
              className="h-4 w-4 rounded border-zinc-300 text-indigo-600 focus:ring-indigo-500"
            />
            Mandar el reporte semanal los sábados (lunes a sábado)
          </label>
        </div>

        {aviso && (
          <p
            className={`rounded-lg px-3 py-2 text-sm ring-1 ring-inset ${
              aviso.tipo === 'ok'
                ? 'bg-emerald-50 text-emerald-700 ring-emerald-200'
                : 'bg-red-50 text-red-700 ring-red-200'
            }`}
          >
            {aviso.texto}
          </p>
        )}

        <Button type="submit" disabled={guardar.isPending}>
          Guardar configuración
        </Button>
      </form>
    </Card>
  )
}
