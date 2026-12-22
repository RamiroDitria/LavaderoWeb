import type { TipoVehiculo } from '../servicios/types'

export type EstadoOrden = 'EN_ESPERA' | 'LAVANDO' | 'LISTO' | 'COBRADO_RETIRADO'
export type MedioPago = 'EFECTIVO' | 'TRANSFERENCIA'

export interface ServicioAplicado {
  servicioId: number
  nombre: string
  precio: number
}

export interface Orden {
  id: number
  patente: string
  tipoVehiculo: TipoVehiculo
  clienteNombre: string
  estado: EstadoOrden
  fechaIngreso: string
  fechaCobro: string | null
  medioPago: MedioPago | null
  servicios: ServicioAplicado[]
  total: number
}

export interface NuevoIngresoInput {
  patente: string
  tipo?: TipoVehiculo
  nombre?: string
  apellido?: string
  telefono?: string
  email?: string
  servicioIds: number[]
}

export interface Contadores {
  autosIngresadosHoy: number
  serviciosRealizadosHoy: number
  efectivoHoy: number
  transferenciaHoy: number
  facturadoHoy: number
}
