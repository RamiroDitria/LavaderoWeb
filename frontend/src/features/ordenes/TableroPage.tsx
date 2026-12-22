import { useState, type FormEvent } from 'react'
import { ApiError } from '../../lib/api'
import { useAuth } from '../auth/useAuth'
import { useServicios } from '../servicios/useServicios'
import type { Servicio, TipoVehiculo } from '../servicios/types'
import type { TipoSugerencia } from '../sugerencias/types'
import { useSugerir } from '../sugerencias/useSugerencias'
import {
  useCobrarOrden,
  useContadores,
  useCrearOrden,
  useEliminarOrden,
  useFinalizarLavado,
  useIniciarLavado,
  useModificarServicios,
  useTablero,
} from './useOrdenes'
import { useOrdenesEventos } from './useOrdenesEventos'
import type { EstadoOrden, MedioPago, NuevoIngresoInput, Orden } from './types'

const HERO_VIDEO_URL = 'https://pub-86dc5b5484314368ac5436a674b0d919.r2.dev/avideo%20preview/n8zmeda5hr.mp4'

const COLUMNAS: { estado: EstadoOrden; titulo: string }[] = [
  { estado: 'EN_ESPERA', titulo: 'En espera' },
  { estado: 'LAVANDO', titulo: 'En lavado' },
  { estado: 'LISTO', titulo: 'Listo para entregar' },
]

export function TableroPage() {
  useOrdenesEventos()
  const { usuario } = useAuth()
  const puedeGestionar = usuario?.rol === 'DUENO' || usuario?.rol === 'ENCARGADO'
  const { data: ordenes, isLoading } = useTablero()
  const { data: contadores } = useContadores()
  const { data: servicios } = useServicios()
  const iniciar = useIniciarLavado()
  const finalizar = useFinalizarLavado()
  const cobrar = useCobrarOrden()
  const crear = useCrearOrden()
  const modificarServicios = useModificarServicios()
  const eliminar = useEliminarOrden()
  const sugerir = useSugerir()

  const [mostrarForm, setMostrarForm] = useState(false)
  const [cobrandoId, setCobrandoId] = useState<number | null>(null)
  const [editandoId, setEditandoId] = useState<number | null>(null)
  const [eliminandoId, setEliminandoId] = useState<number | null>(null)
  const [sugiriendo, setSugiriendo] = useState<{ ordenId: number; tipo: TipoSugerencia } | null>(null)

  const serviciosActivos = (servicios ?? []).filter((s) => s.activo)
  const ordenEditando = ordenes?.find((o) => o.id === editandoId) ?? null

  function ordenesDe(estado: EstadoOrden) {
    return (ordenes ?? []).filter((o) => o.estado === estado)
  }

  return (
    <div className="space-y-6">
      <div className="relative overflow-hidden rounded-lg">
        <video
          autoPlay
          loop
          muted
          playsInline
          className="absolute inset-0 h-full w-full object-cover"
          src={HERO_VIDEO_URL}
        />
        <div className="absolute inset-0 bg-slate-900/60" />
        <div className="relative flex flex-wrap gap-8 px-6 py-8 text-white">
          <div>
            <p className="text-sm uppercase tracking-wide text-slate-300">Autos ingresados hoy</p>
            <p className="text-3xl font-bold">{contadores?.autosIngresadosHoy ?? '—'}</p>
          </div>
          <div>
            <p className="text-sm uppercase tracking-wide text-slate-300">Servicios realizados hoy</p>
            <p className="text-3xl font-bold">{contadores?.serviciosRealizadosHoy ?? '—'}</p>
          </div>
        </div>
      </div>

      {isLoading ? (
        <p className="text-slate-600">Cargando tablero...</p>
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
          {COLUMNAS.map(({ estado, titulo }) => (
            <div key={estado} className="rounded-lg border border-slate-200 bg-white">
              <div className="flex items-center justify-between border-b border-slate-200 px-4 py-3">
                <h2 className="font-semibold text-slate-900">{titulo}</h2>
                {estado === 'EN_ESPERA' && (
                  <button
                    onClick={() => setMostrarForm(true)}
                    className="rounded bg-slate-900 px-2 py-1 text-xs text-white"
                  >
                    + Nuevo ingreso
                  </button>
                )}
              </div>
              <div className="space-y-3 p-4">
                {ordenesDe(estado).map((orden) => (
                  <TarjetaOrden
                    key={orden.id}
                    orden={orden}
                    puedeGestionar={puedeGestionar}
                    onIniciar={() => iniciar.mutate(orden.id)}
                    onFinalizar={() => finalizar.mutate(orden.id)}
                    onCobrar={() => setCobrandoId(orden.id)}
                    onEditarServicios={() => setEditandoId(orden.id)}
                    onEliminar={() => setEliminandoId(orden.id)}
                    onSugerir={(tipo) => setSugiriendo({ ordenId: orden.id, tipo })}
                  />
                ))}
                {ordenesDe(estado).length === 0 && <p className="text-sm text-slate-400">Sin autos</p>}
              </div>
            </div>
          ))}
        </div>
      )}

      {mostrarForm && (
        <NuevoIngresoForm
          servicios={serviciosActivos}
          onCancelar={() => setMostrarForm(false)}
          onConfirmar={async (input) => {
            await crear.mutateAsync(input)
            setMostrarForm(false)
          }}
        />
      )}

      {cobrandoId != null && (
        <CobrarModal
          onCancelar={() => setCobrandoId(null)}
          onConfirmar={async (medioPago) => {
            await cobrar.mutateAsync({ id: cobrandoId, medioPago })
            setCobrandoId(null)
          }}
        />
      )}

      {ordenEditando && (
        <EditarServiciosModal
          servicios={serviciosActivos}
          servicioIdsIniciales={ordenEditando.servicios.map((s) => s.servicioId)}
          onCancelar={() => setEditandoId(null)}
          onConfirmar={async (servicioIds) => {
            await modificarServicios.mutateAsync({ id: ordenEditando.id, servicioIds })
            setEditandoId(null)
          }}
        />
      )}

      {eliminandoId != null && (
        <ConfirmarModal
          titulo="Eliminar orden"
          mensaje="¿Seguro que querés eliminar esta orden? No se puede deshacer."
          onCancelar={() => setEliminandoId(null)}
          onConfirmar={async () => {
            await eliminar.mutateAsync(eliminandoId)
            setEliminandoId(null)
          }}
        />
      )}

      {sugiriendo && (
        <SugerirModal
          tipo={sugiriendo.tipo}
          onCancelar={() => setSugiriendo(null)}
          onConfirmar={async (motivo) => {
            await sugerir.mutateAsync({ ordenId: sugiriendo.ordenId, tipo: sugiriendo.tipo, motivo })
            setSugiriendo(null)
          }}
        />
      )}
    </div>
  )
}

function TarjetaOrden({
  orden,
  puedeGestionar,
  onIniciar,
  onFinalizar,
  onCobrar,
  onEditarServicios,
  onEliminar,
  onSugerir,
}: {
  orden: Orden
  puedeGestionar: boolean
  onIniciar: () => void
  onFinalizar: () => void
  onCobrar: () => void
  onEditarServicios: () => void
  onEliminar: () => void
  onSugerir: (tipo: TipoSugerencia) => void
}) {
  return (
    <div className="rounded border border-slate-200 p-3">
      <div className="flex items-center justify-between">
        <span className="font-semibold text-slate-900">{orden.patente}</span>
        <span className="text-sm text-slate-500">{orden.clienteNombre}</span>
      </div>
      <ul className="mt-1 text-sm text-slate-600">
        {orden.servicios.map((servicio) => (
          <li key={servicio.servicioId}>
            {servicio.nombre} — ${servicio.precio}
          </li>
        ))}
      </ul>
      <div className="mt-2 flex items-center justify-between">
        <span className="font-semibold text-slate-900">${orden.total}</span>
        {orden.estado === 'EN_ESPERA' && (
          <button onClick={onIniciar} className="rounded bg-slate-900 px-2 py-1 text-xs text-white">
            Empezar lavado
          </button>
        )}
        {orden.estado === 'LAVANDO' && (
          <button onClick={onFinalizar} className="rounded bg-slate-900 px-2 py-1 text-xs text-white">
            Terminar
          </button>
        )}
        {orden.estado === 'LISTO' && (
          <button onClick={onCobrar} className="rounded bg-green-700 px-2 py-1 text-xs text-white">
            Cobrar y entregar
          </button>
        )}
      </div>
      <div className="mt-2 flex gap-3 border-t border-slate-100 pt-2 text-xs">
        {puedeGestionar ? (
          <>
            <button onClick={onEditarServicios} className="text-slate-500 underline">
              Editar servicios
            </button>
            <button onClick={onEliminar} className="text-red-600 underline">
              Eliminar
            </button>
          </>
        ) : (
          <>
            <button onClick={() => onSugerir('MODIFICACION')} className="text-slate-500 underline">
              Sugerir cambio
            </button>
            <button onClick={() => onSugerir('ELIMINACION')} className="text-red-600 underline">
              Sugerir eliminar
            </button>
          </>
        )}
      </div>
    </div>
  )
}

function NuevoIngresoForm({
  servicios,
  onCancelar,
  onConfirmar,
}: {
  servicios: Servicio[]
  onCancelar: () => void
  onConfirmar: (input: NuevoIngresoInput) => Promise<void>
}) {
  const [patente, setPatente] = useState('')
  const [tipo, setTipo] = useState<TipoVehiculo>('AUTO')
  const [nombre, setNombre] = useState('')
  const [apellido, setApellido] = useState('')
  const [telefono, setTelefono] = useState('')
  const [servicioIds, setServicioIds] = useState<number[]>([])
  const [error, setError] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)

  function toggleServicio(id: number) {
    setServicioIds((prev) => (prev.includes(id) ? prev.filter((s) => s !== id) : [...prev, id]))
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    setEnviando(true)
    try {
      await onConfirmar({ patente, tipo, nombre, apellido, telefono, servicioIds })
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'No se pudo registrar el ingreso')
    } finally {
      setEnviando(false)
    }
  }

  return (
    <div className="fixed inset-0 flex items-center justify-center bg-black/40 p-4">
      <form onSubmit={handleSubmit} className="w-full max-w-md space-y-3 rounded-lg bg-white p-6">
        <h2 className="font-semibold text-slate-900">Nuevo ingreso</h2>

        <div className="grid grid-cols-2 gap-2">
          <div className="space-y-1">
            <label className="block text-sm font-medium text-slate-700">Patente</label>
            <input
              value={patente}
              onChange={(e) => setPatente(e.target.value)}
              required
              className="w-full rounded border border-slate-300 px-3 py-2"
            />
          </div>
          <div className="space-y-1">
            <label className="block text-sm font-medium text-slate-700">Tipo</label>
            <select
              value={tipo}
              onChange={(e) => setTipo(e.target.value as TipoVehiculo)}
              className="w-full rounded border border-slate-300 px-3 py-2"
            >
              <option value="AUTO">Auto</option>
              <option value="CAMIONETA">Camioneta</option>
              <option value="MOTO">Moto</option>
            </select>
          </div>
        </div>

        <p className="text-xs text-slate-500">
          Si la patente ya está registrada, estos datos del cliente no hacen falta.
        </p>
        <div className="grid grid-cols-2 gap-2">
          <input
            placeholder="Nombre"
            value={nombre}
            onChange={(e) => setNombre(e.target.value)}
            className="rounded border border-slate-300 px-3 py-2"
          />
          <input
            placeholder="Apellido"
            value={apellido}
            onChange={(e) => setApellido(e.target.value)}
            className="rounded border border-slate-300 px-3 py-2"
          />
        </div>
        <input
          placeholder="Teléfono"
          value={telefono}
          onChange={(e) => setTelefono(e.target.value)}
          className="w-full rounded border border-slate-300 px-3 py-2"
        />

        <div className="space-y-1">
          <p className="text-sm font-medium text-slate-700">Servicios</p>
          {servicios.map((servicio) => (
            <label key={servicio.id} className="flex items-center gap-2 text-sm text-slate-700">
              <input
                type="checkbox"
                checked={servicioIds.includes(servicio.id)}
                onChange={() => toggleServicio(servicio.id)}
              />
              {servicio.nombre}
            </label>
          ))}
          {servicios.length === 0 && <p className="text-sm text-slate-400">No hay servicios activos cargados.</p>}
        </div>

        {error && <p className="text-sm text-red-600">{error}</p>}

        <div className="flex justify-end gap-2">
          <button type="button" onClick={onCancelar} className="rounded border border-slate-300 px-4 py-2 text-slate-700">
            Cancelar
          </button>
          <button type="submit" disabled={enviando} className="rounded bg-slate-900 px-4 py-2 text-white disabled:opacity-50">
            Registrar
          </button>
        </div>
      </form>
    </div>
  )
}

function CobrarModal({
  onCancelar,
  onConfirmar,
}: {
  onCancelar: () => void
  onConfirmar: (medioPago: MedioPago) => Promise<void>
}) {
  const [medioPago, setMedioPago] = useState<MedioPago>('EFECTIVO')
  const [enviando, setEnviando] = useState(false)

  async function handleConfirmar() {
    setEnviando(true)
    try {
      await onConfirmar(medioPago)
    } finally {
      setEnviando(false)
    }
  }

  return (
    <div className="fixed inset-0 flex items-center justify-center bg-black/40 p-4">
      <div className="w-full max-w-xs space-y-3 rounded-lg bg-white p-6">
        <h2 className="font-semibold text-slate-900">Cobrar y entregar</h2>
        <select
          value={medioPago}
          onChange={(e) => setMedioPago(e.target.value as MedioPago)}
          className="w-full rounded border border-slate-300 px-3 py-2"
        >
          <option value="EFECTIVO">Efectivo</option>
          <option value="TRANSFERENCIA">Transferencia</option>
        </select>
        <div className="flex justify-end gap-2">
          <button onClick={onCancelar} className="rounded border border-slate-300 px-4 py-2 text-slate-700">
            Cancelar
          </button>
          <button
            onClick={handleConfirmar}
            disabled={enviando}
            className="rounded bg-green-700 px-4 py-2 text-white disabled:opacity-50"
          >
            Confirmar
          </button>
        </div>
      </div>
    </div>
  )
}

function EditarServiciosModal({
  servicios,
  servicioIdsIniciales,
  onCancelar,
  onConfirmar,
}: {
  servicios: Servicio[]
  servicioIdsIniciales: number[]
  onCancelar: () => void
  onConfirmar: (servicioIds: number[]) => Promise<void>
}) {
  const [servicioIds, setServicioIds] = useState<number[]>(servicioIdsIniciales)
  const [error, setError] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)

  function toggleServicio(id: number) {
    setServicioIds((prev) => (prev.includes(id) ? prev.filter((s) => s !== id) : [...prev, id]))
  }

  async function handleConfirmar() {
    setError(null)
    setEnviando(true)
    try {
      await onConfirmar(servicioIds)
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'No se pudieron guardar los servicios')
    } finally {
      setEnviando(false)
    }
  }

  return (
    <div className="fixed inset-0 flex items-center justify-center bg-black/40 p-4">
      <div className="w-full max-w-sm space-y-3 rounded-lg bg-white p-6">
        <h2 className="font-semibold text-slate-900">Editar servicios</h2>
        <div className="space-y-1">
          {servicios.map((servicio) => (
            <label key={servicio.id} className="flex items-center gap-2 text-sm text-slate-700">
              <input
                type="checkbox"
                checked={servicioIds.includes(servicio.id)}
                onChange={() => toggleServicio(servicio.id)}
              />
              {servicio.nombre}
            </label>
          ))}
        </div>
        {error && <p className="text-sm text-red-600">{error}</p>}
        <div className="flex justify-end gap-2">
          <button onClick={onCancelar} className="rounded border border-slate-300 px-4 py-2 text-slate-700">
            Cancelar
          </button>
          <button
            onClick={handleConfirmar}
            disabled={enviando}
            className="rounded bg-slate-900 px-4 py-2 text-white disabled:opacity-50"
          >
            Guardar
          </button>
        </div>
      </div>
    </div>
  )
}

function ConfirmarModal({
  titulo,
  mensaje,
  onCancelar,
  onConfirmar,
}: {
  titulo: string
  mensaje: string
  onCancelar: () => void
  onConfirmar: () => Promise<void>
}) {
  const [enviando, setEnviando] = useState(false)

  async function handleConfirmar() {
    setEnviando(true)
    try {
      await onConfirmar()
    } finally {
      setEnviando(false)
    }
  }

  return (
    <div className="fixed inset-0 flex items-center justify-center bg-black/40 p-4">
      <div className="w-full max-w-xs space-y-3 rounded-lg bg-white p-6">
        <h2 className="font-semibold text-slate-900">{titulo}</h2>
        <p className="text-sm text-slate-600">{mensaje}</p>
        <div className="flex justify-end gap-2">
          <button onClick={onCancelar} className="rounded border border-slate-300 px-4 py-2 text-slate-700">
            Cancelar
          </button>
          <button
            onClick={handleConfirmar}
            disabled={enviando}
            className="rounded bg-red-700 px-4 py-2 text-white disabled:opacity-50"
          >
            Confirmar
          </button>
        </div>
      </div>
    </div>
  )
}

function SugerirModal({
  tipo,
  onCancelar,
  onConfirmar,
}: {
  tipo: TipoSugerencia
  onCancelar: () => void
  onConfirmar: (motivo: string) => Promise<void>
}) {
  const [motivo, setMotivo] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)

  async function handleConfirmar() {
    setError(null)
    setEnviando(true)
    try {
      await onConfirmar(motivo)
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'No se pudo enviar la sugerencia')
    } finally {
      setEnviando(false)
    }
  }

  return (
    <div className="fixed inset-0 flex items-center justify-center bg-black/40 p-4">
      <div className="w-full max-w-sm space-y-3 rounded-lg bg-white p-6">
        <h2 className="font-semibold text-slate-900">
          {tipo === 'MODIFICACION' ? 'Sugerir cambio' : 'Sugerir eliminar'}
        </h2>
        <textarea
          value={motivo}
          onChange={(e) => setMotivo(e.target.value)}
          placeholder="Contá qué hay que cambiar o por qué eliminarla"
          rows={3}
          className="w-full rounded border border-slate-300 px-3 py-2"
        />
        {error && <p className="text-sm text-red-600">{error}</p>}
        <div className="flex justify-end gap-2">
          <button onClick={onCancelar} className="rounded border border-slate-300 px-4 py-2 text-slate-700">
            Cancelar
          </button>
          <button
            onClick={handleConfirmar}
            disabled={enviando}
            className="rounded bg-slate-900 px-4 py-2 text-white disabled:opacity-50"
          >
            Enviar
          </button>
        </div>
      </div>
    </div>
  )
}
