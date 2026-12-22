export interface ReporteServicio {
  servicio: string
  cantidad: number
  total: number
}

export interface Resumen {
  desde: string
  hasta: string
  periodo: string
  vehiculosIngresados: number
  serviciosRealizados: number
  ordenesCobradas: number
  totalEfectivo: number
  totalTransferencia: number
  total: number
  porServicio: ReporteServicio[]
}

export interface ConfigReporte {
  mailDestino: string | null
  horaCierre: number
  diarioHabilitado: boolean
  semanalHabilitado: boolean
  mailDePlataformaConfigurado: boolean
}

export interface GuardarConfigInput {
  mailDestino?: string | null
  horaCierre?: number
  diarioHabilitado?: boolean
  semanalHabilitado?: boolean
}
