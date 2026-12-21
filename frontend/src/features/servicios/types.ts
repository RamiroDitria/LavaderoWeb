export type TipoVehiculo = 'AUTO' | 'CAMIONETA' | 'MOTO'

export interface Servicio {
  id: number
  nombre: string
  activo: boolean
  precios: Partial<Record<TipoVehiculo, number>>
}

export interface GuardarServicioInput {
  nombre: string
  precios: Partial<Record<TipoVehiculo, number>>
}
