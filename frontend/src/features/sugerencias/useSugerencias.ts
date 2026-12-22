import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../../lib/api'
import type { Sugerencia, TipoSugerencia } from './types'

const PENDIENTES_QUERY_KEY = ['sugerencias', 'pendientes']

export function usePendientes(habilitado = true) {
  return useQuery<Sugerencia[]>({
    queryKey: PENDIENTES_QUERY_KEY,
    queryFn: () => api<Sugerencia[]>('/ordenes/sugerencias/pendientes'),
    enabled: habilitado,
  })
}

export function useSugerir() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ ordenId, tipo, motivo }: { ordenId: number; tipo: TipoSugerencia; motivo: string }) =>
      api<Sugerencia>(`/ordenes/${ordenId}/sugerencias`, { method: 'POST', body: JSON.stringify({ tipo, motivo }) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: PENDIENTES_QUERY_KEY }),
  })
}

export function useDescartarSugerencia() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => api<void>(`/ordenes/sugerencias/${id}/descartar`, { method: 'POST' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: PENDIENTES_QUERY_KEY }),
  })
}
