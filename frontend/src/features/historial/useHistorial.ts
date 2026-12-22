import { useQuery } from '@tanstack/react-query'
import { api } from '../../lib/api'
import type { Orden } from '../ordenes/types'

export function useHistorial(desde: string, hasta: string, patente: string, habilitado: boolean) {
  return useQuery<Orden[]>({
    queryKey: ['historial', desde, hasta, patente],
    queryFn: () => {
      const params = new URLSearchParams({ desde, hasta })
      if (patente.trim()) {
        params.set('patente', patente.trim())
      }
      return api<Orden[]>(`/ordenes/historial?${params.toString()}`)
    },
    enabled: habilitado,
  })
}
