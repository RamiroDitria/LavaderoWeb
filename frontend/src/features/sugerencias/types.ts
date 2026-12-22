export type TipoSugerencia = 'MODIFICACION' | 'ELIMINACION'

export interface Sugerencia {
  id: number
  ordenId: number
  patente: string
  tipo: TipoSugerencia
  accion: string
  motivo: string
  usuario: string
  fecha: string
}
