import { useState, type FormEvent } from 'react'
import { Badge } from '../../components/ui/Badge'
import { Button } from '../../components/ui/Button'
import { EmptyState } from '../../components/ui/EmptyState'
import { Input, Select, Textarea } from '../../components/ui/Field'
import { Modal } from '../../components/ui/Modal'
import { Skeleton } from '../../components/ui/Skeleton'
import { CarIcon, PencilIcon, PlusIcon, TrashIcon } from '../../components/ui/icons'
import { AguaEspuma } from '../../components/AguaEspuma'
import { ApiError } from '../../lib/api'
import { formatearPrecio } from '../../lib/fechas'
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

const COLUMNAS: { estado: EstadoOrden; titulo: string; acento: string; punto: string }[] = [
  { estado: 'EN_ESPERA', titulo: 'En espera', acento: 'bg-amber-400', punto: 'bg-amber-400' },
  { estado: 'LAVANDO', titulo: 'En lavado', acento: 'bg-sky-400', punto: 'bg-sky-400' },
  { estado: 'LISTO', titulo: 'Listo para entregar', acento: 'bg-emerald-400', punto: 'bg-emerald-400' },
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
      <div className="relative overflow-hidden rounded-2xl">
        <AguaEspuma className="absolute inset-0 h-full w-full" />
        {/* Velo: los numeros van en blanco sobre esto, asi que la izquierda queda bien oscura
            y el agua respira hacia la derecha, donde no hay texto. */}
        <div className="absolute inset-0 bg-gradient-to-r from-zinc-950/92 via-zinc-950/70 to-indigo-950/35" />
        <div className="relative space-y-5 px-5 py-6 sm:px-7 sm:py-8">
          <div className="flex items-start justify-between gap-4">
            <div>
              <p className="text-xs font-medium uppercase tracking-widest text-white/50">Facturado hoy</p>
              <p className="mt-1 text-3xl font-bold tracking-tight text-white tabular-nums sm:text-4xl">
                {contadores ? formatearPrecio(contadores.facturadoHoy) : '—'}
              </p>
            </div>
            <Button onClick={() => setMostrarForm(true)} className="shrink-0">
              <PlusIcon className="h-4 w-4" />
              <span className="hidden sm:inline">Nuevo ingreso</span>
              <span className="sm:hidden">Ingreso</span>
            </Button>
          </div>

          <div className="grid grid-cols-2 gap-x-6 gap-y-3 sm:flex sm:flex-wrap sm:gap-8">
            <Dato titulo="Autos ingresados" valor={contadores?.autosIngresadosHoy ?? '—'} />
            <Dato titulo="Servicios realizados" valor={contadores?.serviciosRealizadosHoy ?? '—'} />
            <Dato titulo="Efectivo" valor={contadores ? formatearPrecio(contadores.efectivoHoy) : '—'} />
            <Dato titulo="Transferencia" valor={contadores ? formatearPrecio(contadores.transferenciaHoy) : '—'} />
          </div>
        </div>
      </div>

      {isLoading ? (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-3 md:gap-5">
          {COLUMNAS.map(({ estado }) => (
            <div key={estado} className="space-y-3 rounded-xl border border-zinc-200/80 bg-white p-5">
              <Skeleton className="h-5 w-32" />
              <Skeleton className="h-24 w-full" />
              <Skeleton className="h-24 w-full" />
            </div>
          ))}
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-3 md:gap-5">
          {COLUMNAS.map(({ estado, titulo, acento, punto }) => {
            const items = ordenesDe(estado)
            return (
              <div
                key={estado}
                className="overflow-hidden rounded-xl border border-zinc-200/80 bg-white shadow-sm shadow-zinc-900/[0.03]"
              >
                <div className={`h-1 w-full ${acento}`} />
                <div className="flex items-center justify-between px-5 py-3.5">
                  <div className="flex items-center gap-2">
                    <span className={`h-2 w-2 rounded-full ${punto}`} />
                    <h2 className="text-sm font-semibold tracking-tight text-zinc-900">{titulo}</h2>
                  </div>
                  <span className="rounded-full bg-zinc-100 px-2 py-0.5 text-xs font-medium text-zinc-500 tabular-nums">
                    {items.length}
                  </span>
                </div>
                <div className="space-y-3 px-4 pb-4">
                  {items.map((orden) => (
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
                  {items.length === 0 && (
                    <EmptyState icono={<CarIcon className="h-7 w-7" />} mensaje="Sin autos" />
                  )}
                </div>
              </div>
            )
          })}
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

function Dato({ titulo, valor }: { titulo: string; valor: string | number }) {
  return (
    <div>
      <p className="text-[11px] font-medium uppercase tracking-wide text-white/40">{titulo}</p>
      <p className="text-lg font-semibold text-white tabular-nums">{valor}</p>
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
    <div className="group rounded-lg border border-zinc-200 bg-white p-3.5 transition-all duration-150 hover:border-zinc-300 hover:shadow-md hover:shadow-zinc-900/5">
      <div className="flex items-start justify-between gap-2">
        <div className="min-w-0">
          <p className="font-semibold tracking-tight text-zinc-900">{orden.patente}</p>
          <p className="truncate text-xs text-zinc-500">{orden.clienteNombre}</p>
        </div>
        <Badge tono="neutral">{orden.tipoVehiculo}</Badge>
      </div>

      <ul className="mt-3 space-y-0.5 border-t border-zinc-100 pt-2.5 text-xs text-zinc-500">
        {orden.servicios.map((servicio) => (
          <li key={servicio.servicioId} className="flex justify-between gap-2">
            <span className="truncate">{servicio.nombre}</span>
            <span className="shrink-0 tabular-nums">{formatearPrecio(servicio.precio)}</span>
          </li>
        ))}
      </ul>

      <div className="mt-3 flex items-center justify-between gap-2">
        <span className="text-sm font-semibold text-zinc-900 tabular-nums">{formatearPrecio(orden.total)}</span>
        {orden.estado === 'EN_ESPERA' && (
          <Button tamano="sm" onClick={onIniciar}>
            Empezar lavado
          </Button>
        )}
        {orden.estado === 'LAVANDO' && (
          <Button tamano="sm" onClick={onFinalizar}>
            Terminar
          </Button>
        )}
        {orden.estado === 'LISTO' && (
          <Button tamano="sm" variante="success" onClick={onCobrar}>
            Cobrar y entregar
          </Button>
        )}
      </div>

      <div className="mt-2.5 flex gap-1 border-t border-zinc-100 pt-2 opacity-0 transition-opacity duration-150 group-hover:opacity-100 focus-within:opacity-100">
        {puedeGestionar ? (
          <>
            <Button variante="ghost" tamano="sm" onClick={onEditarServicios}>
              <PencilIcon className="h-3.5 w-3.5" />
              Editar
            </Button>
            <Button variante="ghost" tamano="sm" onClick={onEliminar} className="hover:bg-red-50 hover:text-red-600">
              <TrashIcon className="h-3.5 w-3.5" />
              Eliminar
            </Button>
          </>
        ) : (
          <>
            <Button variante="ghost" tamano="sm" onClick={() => onSugerir('MODIFICACION')}>
              <PencilIcon className="h-3.5 w-3.5" />
              Sugerir cambio
            </Button>
            <Button
              variante="ghost"
              tamano="sm"
              onClick={() => onSugerir('ELIMINACION')}
              className="hover:bg-red-50 hover:text-red-600"
            >
              <TrashIcon className="h-3.5 w-3.5" />
              Sugerir eliminar
            </Button>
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
    <Modal
      titulo="Nuevo ingreso"
      onCerrar={onCancelar}
      pie={
        <>
          <Button variante="secondary" onClick={onCancelar}>
            Cancelar
          </Button>
          <Button form="form-ingreso" type="submit" disabled={enviando}>
            {enviando ? 'Registrando...' : 'Registrar'}
          </Button>
        </>
      }
    >
      <form id="form-ingreso" onSubmit={handleSubmit} className="space-y-4">
        <div className="grid grid-cols-2 gap-3">
          <Input label="Patente" value={patente} onChange={(e) => setPatente(e.target.value)} required />
          <Select label="Tipo" value={tipo} onChange={(e) => setTipo(e.target.value as TipoVehiculo)}>
            <option value="AUTO">Auto</option>
            <option value="CAMIONETA">Camioneta</option>
            <option value="MOTO">Moto</option>
          </Select>
        </div>

        <div className="space-y-3 rounded-lg bg-zinc-50 p-3">
          <p className="text-xs text-zinc-500">
            Si la patente ya está registrada, estos datos del cliente no hacen falta.
          </p>
          <div className="grid grid-cols-2 gap-3">
            <Input placeholder="Nombre" value={nombre} onChange={(e) => setNombre(e.target.value)} />
            <Input placeholder="Apellido" value={apellido} onChange={(e) => setApellido(e.target.value)} />
          </div>
          <Input placeholder="Teléfono" value={telefono} onChange={(e) => setTelefono(e.target.value)} />
        </div>

        <div className="space-y-2">
          <p className="text-xs font-medium text-zinc-600">Servicios</p>
          <ListaServicios servicios={servicios} seleccionados={servicioIds} onToggle={toggleServicio} />
        </div>

        {error && (
          <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 ring-1 ring-inset ring-red-200">{error}</p>
        )}
      </form>
    </Modal>
  )
}

function ListaServicios({
  servicios,
  seleccionados,
  onToggle,
}: {
  servicios: Servicio[]
  seleccionados: number[]
  onToggle: (id: number) => void
}) {
  if (servicios.length === 0) {
    return <p className="text-sm text-zinc-400">No hay servicios activos cargados.</p>
  }
  return (
    <div className="space-y-1">
      {servicios.map((servicio) => (
        <label
          key={servicio.id}
          className="flex cursor-pointer items-center gap-2.5 rounded-lg px-2.5 py-2 text-sm text-zinc-700 transition-colors duration-150 hover:bg-zinc-50"
        >
          <input
            type="checkbox"
            checked={seleccionados.includes(servicio.id)}
            onChange={() => onToggle(servicio.id)}
            className="h-4 w-4 rounded border-zinc-300 text-indigo-600 focus:ring-indigo-500"
          />
          {servicio.nombre}
        </label>
      ))}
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
    <Modal
      titulo="Cobrar y entregar"
      onCerrar={onCancelar}
      ancho="max-w-sm"
      pie={
        <>
          <Button variante="secondary" onClick={onCancelar}>
            Cancelar
          </Button>
          <Button variante="success" onClick={handleConfirmar} disabled={enviando}>
            Confirmar
          </Button>
        </>
      }
    >
      <Select label="Medio de pago" value={medioPago} onChange={(e) => setMedioPago(e.target.value as MedioPago)}>
        <option value="EFECTIVO">Efectivo</option>
        <option value="TRANSFERENCIA">Transferencia</option>
      </Select>
    </Modal>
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
    <Modal
      titulo="Editar servicios"
      onCerrar={onCancelar}
      ancho="max-w-sm"
      pie={
        <>
          <Button variante="secondary" onClick={onCancelar}>
            Cancelar
          </Button>
          <Button onClick={handleConfirmar} disabled={enviando}>
            Guardar
          </Button>
        </>
      }
    >
      <ListaServicios servicios={servicios} seleccionados={servicioIds} onToggle={toggleServicio} />
      {error && (
        <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 ring-1 ring-inset ring-red-200">{error}</p>
      )}
    </Modal>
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
    <Modal
      titulo={titulo}
      onCerrar={onCancelar}
      ancho="max-w-sm"
      pie={
        <>
          <Button variante="secondary" onClick={onCancelar}>
            Cancelar
          </Button>
          <Button variante="danger" onClick={handleConfirmar} disabled={enviando}>
            Confirmar
          </Button>
        </>
      }
    >
      <p className="text-sm text-zinc-600">{mensaje}</p>
    </Modal>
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
    <Modal
      titulo={tipo === 'MODIFICACION' ? 'Sugerir cambio' : 'Sugerir eliminar'}
      onCerrar={onCancelar}
      ancho="max-w-sm"
      pie={
        <>
          <Button variante="secondary" onClick={onCancelar}>
            Cancelar
          </Button>
          <Button onClick={handleConfirmar} disabled={enviando}>
            Enviar
          </Button>
        </>
      }
    >
      <Textarea
        label="Motivo"
        value={motivo}
        onChange={(e) => setMotivo(e.target.value)}
        placeholder="Contá qué hay que cambiar o por qué eliminarla"
        rows={3}
      />
      {error && (
        <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 ring-1 ring-inset ring-red-200">{error}</p>
      )}
    </Modal>
  )
}
