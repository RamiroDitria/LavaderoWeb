import { useEffect, useState, type FormEvent } from 'react'
import { Badge } from '../../components/ui/Badge'
import { Button } from '../../components/ui/Button'
import { Card, CardHeader, CardTitle } from '../../components/ui/Card'
import { EmptyState } from '../../components/ui/EmptyState'
import { Input } from '../../components/ui/Field'
import { ChatIcon } from '../../components/ui/icons'
import { ApiError } from '../../lib/api'
import { formatearFechaHora } from '../../lib/fechas'
import { useAuth } from '../auth/useAuth'
import {
  useConfigWhatsapp,
  useGuardarConfigWhatsapp,
  useGuardarLavadero,
  useImportar,
  useLavadero,
  useNotificaciones,
  type ResultadoImportacion,
} from './useConfiguracion'

type Aviso = { tipo: 'ok' | 'error'; texto: string } | null

function AvisoBanner({ aviso }: { aviso: Aviso }) {
  if (!aviso) return null
  return (
    <p
      className={`rounded-lg px-3 py-2 text-sm ring-1 ring-inset ${
        aviso.tipo === 'ok'
          ? 'bg-emerald-50 text-emerald-700 ring-emerald-200'
          : 'bg-red-50 text-red-700 ring-red-200'
      }`}
    >
      {aviso.texto}
    </p>
  )
}

export function ConfiguracionPage() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-semibold tracking-tight text-zinc-900">Configuración</h1>
        <p className="text-sm text-zinc-500">Datos del lavadero, QR para clientes y avisos por WhatsApp</p>
      </div>

      <div className="grid grid-cols-1 gap-6 xl:grid-cols-2">
        <QrCard />
        <WhatsappCard />
      </div>

      <ImportadorCard />
      <HistorialAvisos />
    </div>
  )
}

/**
 * Migración única desde la app de escritorio. Arranca siempre en modo simulación para que el
 * dueño vea qué va a entrar antes de escribir nada.
 */
function ImportadorCard() {
  const { usuario } = useAuth()
  const importar = useImportar()
  const [rutaBase, setRutaBase] = useState('')
  const [resultado, setResultado] = useState<ResultadoImportacion | null>(null)
  const [aviso, setAviso] = useState<Aviso>(null)

  if (usuario?.rol !== 'DUENO') {
    return null
  }

  async function ejecutar(simulacion: boolean) {
    setAviso(null)
    setResultado(null)
    try {
      const r = await importar.mutateAsync({ rutaBase, simulacion })
      setResultado(r)
      if (!simulacion) {
        setAviso({ tipo: 'ok', texto: 'Importación terminada.' })
      }
    } catch (err) {
      setAviso({ tipo: 'error', texto: err instanceof ApiError ? err.message : 'No se pudo importar' })
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>Importar datos de la app de escritorio</CardTitle>
      </CardHeader>
      <div className="space-y-4 p-5">
        <p className="text-sm text-zinc-500">
          Trae clientes, vehículos, servicios e historial desde la base del sistema viejo. Probá primero la
          simulación: muestra qué entraría sin tocar nada.
        </p>

        <Input
          label="Ruta de la base (sin el .mv.db)"
          value={rutaBase}
          onChange={(e) => setRutaBase(e.target.value)}
          placeholder="/Users/tuusuario/GestorLavadero/data/lavadero"
        />

        <div className="flex flex-wrap gap-2">
          <Button variante="secondary" onClick={() => ejecutar(true)} disabled={!rutaBase || importar.isPending}>
            Simular
          </Button>
          <Button
            variante="danger"
            onClick={() => ejecutar(false)}
            disabled={!rutaBase || importar.isPending || !resultado?.simulacion}
          >
            Importar de verdad
          </Button>
        </div>

        {resultado && (
          <div className="space-y-2 rounded-lg border border-zinc-200 bg-zinc-50 p-4 text-sm">
            <p className="font-medium text-zinc-900">
              {resultado.simulacion ? 'Simulación: esto entraría' : 'Importado'}
            </p>
            <div className="grid grid-cols-2 gap-2 text-zinc-600 sm:grid-cols-4">
              <span>Clientes: <strong className="tabular-nums">{resultado.clientes}</strong></span>
              <span>Vehículos: <strong className="tabular-nums">{resultado.vehiculos}</strong></span>
              <span>Servicios: <strong className="tabular-nums">{resultado.servicios}</strong></span>
              <span>Órdenes: <strong className="tabular-nums">{resultado.ordenes}</strong></span>
            </div>
            {resultado.avisos.length > 0 && (
              <ul className="list-inside list-disc space-y-0.5 pt-1 text-xs text-amber-700">
                {resultado.avisos.slice(0, 10).map((a, i) => (
                  <li key={i}>{a}</li>
                ))}
                {resultado.avisos.length > 10 && <li>...y {resultado.avisos.length - 10} avisos más</li>}
              </ul>
            )}
          </div>
        )}

        <AvisoBanner aviso={aviso} />
      </div>
    </Card>
  )
}

function QrCard() {
  const { data: lavadero } = useLavadero()
  const guardar = useGuardarLavadero()

  const [nombre, setNombre] = useState('')
  const [slug, setSlug] = useState('')
  const [aviso, setAviso] = useState<Aviso>(null)

  useEffect(() => {
    if (lavadero) {
      setNombre(lavadero.nombre)
      setSlug(lavadero.slug)
    }
  }, [lavadero])

  const url = lavadero ? `${window.location.origin}/r/${lavadero.slug}` : ''

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setAviso(null)
    try {
      await guardar.mutateAsync({ nombre, slug })
      setAviso({ tipo: 'ok', texto: 'Guardado.' })
    } catch (err) {
      setAviso({ tipo: 'error', texto: err instanceof ApiError ? err.message : 'No se pudo guardar' })
    }
  }

  async function toggleQr() {
    if (!lavadero) return
    setAviso(null)
    try {
      await guardar.mutateAsync({ qrHabilitado: !lavadero.qrHabilitado })
    } catch (err) {
      setAviso({ tipo: 'error', texto: err instanceof ApiError ? err.message : 'No se pudo cambiar' })
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>Formulario público (QR)</CardTitle>
        {lavadero && (
          <Badge tono={lavadero.qrHabilitado ? 'verde' : 'neutral'}>
            {lavadero.qrHabilitado ? 'Activo' : 'Desactivado'}
          </Badge>
        )}
      </CardHeader>
      <div className="space-y-4 p-5">
        <p className="text-sm text-zinc-500">
          Imprimí este QR y pegalo en el mostrador. El cliente escanea, carga su auto y los servicios que quiere, y
          la orden cae sola en el tablero.
        </p>

        {lavadero && (
          <div className="flex flex-col items-center gap-3 rounded-lg border border-zinc-200 bg-zinc-50 p-4">
            <img
              src={`/api/lavadero/qr.png?base=${encodeURIComponent(window.location.origin)}`}
              alt="QR del lavadero"
              className="h-44 w-44 rounded-lg bg-white p-2"
            />
            <a
              href={`/r/${lavadero.slug}`}
              target="_blank"
              rel="noreferrer"
              className="break-all text-center text-xs text-indigo-600 underline"
            >
              {url}
            </a>
            <div className="flex gap-2">
              <Button
                variante="secondary"
                tamano="sm"
                onClick={() => window.open(`/api/lavadero/qr.png?base=${encodeURIComponent(window.location.origin)}`, '_blank')}
              >
                Abrir para imprimir
              </Button>
              <Button variante={lavadero.qrHabilitado ? 'secondary' : 'primary'} tamano="sm" onClick={toggleQr}>
                {lavadero.qrHabilitado ? 'Desactivar' : 'Activar'}
              </Button>
            </div>
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-3">
          <Input label="Nombre del lavadero" value={nombre} onChange={(e) => setNombre(e.target.value)} />
          <Input
            label="Link del formulario (lo que va después de /r/)"
            value={slug}
            onChange={(e) => setSlug(e.target.value)}
          />
          <AvisoBanner aviso={aviso} />
          <Button type="submit" disabled={guardar.isPending}>
            Guardar
          </Button>
        </form>
      </div>
    </Card>
  )
}

function WhatsappCard() {
  const { data: config } = useConfigWhatsapp()
  const guardar = useGuardarConfigWhatsapp()

  const [habilitado, setHabilitado] = useState(false)
  const [token, setToken] = useState('')
  const [phoneNumberId, setPhoneNumberId] = useState('')
  const [plantilla, setPlantilla] = useState('vehiculo_listo')
  const [idioma, setIdioma] = useState('es_AR')
  const [aviso, setAviso] = useState<Aviso>(null)

  useEffect(() => {
    if (config) {
      setHabilitado(config.habilitado)
      setPhoneNumberId(config.phoneNumberId ?? '')
      setPlantilla(config.plantilla)
      setIdioma(config.idioma)
    }
  }, [config])

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setAviso(null)
    try {
      await guardar.mutateAsync({ habilitado, token: token || undefined, phoneNumberId, plantilla, idioma })
      setToken('')
      setAviso({ tipo: 'ok', texto: 'Guardado.' })
    } catch (err) {
      setAviso({ tipo: 'error', texto: err instanceof ApiError ? err.message : 'No se pudo guardar' })
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>Avisos por WhatsApp</CardTitle>
        {config && (
          <Badge tono={config.listoParaEnviar ? 'verde' : 'ambar'}>
            {config.listoParaEnviar ? 'Activo' : 'Simulado'}
          </Badge>
        )}
      </CardHeader>
      <form onSubmit={handleSubmit} className="space-y-4 p-5">
        <p className="text-sm text-zinc-500">
          Cuando marcás un auto como "listo para entregar", el cliente recibe un WhatsApp con el monto a pagar.
          Mientras no cargues las credenciales de Meta, el aviso se simula y queda registrado abajo.
        </p>

        <label className="flex cursor-pointer items-center gap-2.5 rounded-lg px-2.5 py-2 text-sm text-zinc-700 transition-colors duration-150 hover:bg-zinc-50">
          <input
            type="checkbox"
            checked={habilitado}
            onChange={(e) => setHabilitado(e.target.checked)}
            className="h-4 w-4 rounded border-zinc-300 text-indigo-600 focus:ring-indigo-500"
          />
          Mandar avisos de verdad (requiere cuenta de WhatsApp Cloud API)
        </label>

        <Input
          label={config?.tokenCargado ? 'Token (ya hay uno cargado, dejalo vacío para no cambiarlo)' : 'Token de Meta'}
          type="password"
          value={token}
          onChange={(e) => setToken(e.target.value)}
          placeholder={config?.tokenCargado ? '••••••••' : 'EAAG...'}
        />
        <Input
          label="Phone number ID"
          value={phoneNumberId}
          onChange={(e) => setPhoneNumberId(e.target.value)}
          placeholder="1234567890"
        />
        <div className="grid grid-cols-2 gap-3">
          <Input label="Plantilla" value={plantilla} onChange={(e) => setPlantilla(e.target.value)} />
          <Input label="Idioma" value={idioma} onChange={(e) => setIdioma(e.target.value)} />
        </div>

        <AvisoBanner aviso={aviso} />
        <Button type="submit" disabled={guardar.isPending}>
          Guardar
        </Button>
      </form>
    </Card>
  )
}

function HistorialAvisos() {
  const { data: notificaciones } = useNotificaciones()

  const TONOS = { ENVIADA: 'verde', PENDIENTE: 'ambar', FALLIDA: 'rojo' } as const

  return (
    <Card>
      <CardHeader>
        <CardTitle>Últimos avisos enviados</CardTitle>
      </CardHeader>
      {!notificaciones || notificaciones.length === 0 ? (
        <EmptyState icono={<ChatIcon className="h-7 w-7" />} mensaje="Todavía no se mandó ningún aviso." />
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead>
              <tr className="border-b border-zinc-100 text-xs uppercase tracking-wide text-zinc-400">
                <th className="px-5 py-2.5 font-medium">Cliente</th>
                <th className="px-5 py-2.5 font-medium">Teléfono</th>
                <th className="px-5 py-2.5 font-medium">Estado</th>
                <th className="px-5 py-2.5 font-medium">Enviado</th>
                <th className="px-5 py-2.5 font-medium">Detalle</th>
              </tr>
            </thead>
            <tbody>
              {notificaciones.map((n) => (
                <tr key={n.id} className="border-b border-zinc-50 last:border-0 hover:bg-zinc-50/60">
                  <td className="px-5 py-3 font-medium text-zinc-900">{n.nombreCliente ?? '—'}</td>
                  <td className="px-5 py-3 text-zinc-600 tabular-nums">{n.telefono}</td>
                  <td className="px-5 py-3">
                    <Badge tono={TONOS[n.estado]}>{n.estado}</Badge>
                  </td>
                  <td className="px-5 py-3 text-zinc-500 tabular-nums">{formatearFechaHora(n.fechaEnvio)}</td>
                  <td className="px-5 py-3 text-xs text-zinc-400">{n.ultimoError ?? `${n.intentos} intento(s)`}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </Card>
  )
}
