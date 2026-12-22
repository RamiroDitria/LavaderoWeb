import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../../lib/api'
import type { Contadores, MedioPago, NuevoIngresoInput, Orden } from './types'

const TABLERO_QUERY_KEY = ['ordenes', 'tablero']
const CONTADORES_QUERY_KEY = ['ordenes', 'contadores']

export function useTablero() {
  return useQuery<Orden[]>({
    queryKey: TABLERO_QUERY_KEY,
    queryFn: () => api<Orden[]>('/ordenes/tablero'),
  })
}

export function useContadores() {
  return useQuery<Contadores>({
    queryKey: CONTADORES_QUERY_KEY,
    queryFn: () => api<Contadores>('/ordenes/contadores'),
  })
}

function useInvalidarOrdenes() {
  const queryClient = useQueryClient()
  return () => {
    queryClient.invalidateQueries({ queryKey: TABLERO_QUERY_KEY })
    queryClient.invalidateQueries({ queryKey: CONTADORES_QUERY_KEY })
  }
}

export function useCrearOrden() {
  const invalidar = useInvalidarOrdenes()
  return useMutation({
    mutationFn: (input: NuevoIngresoInput) => api<Orden>('/ordenes', { method: 'POST', body: JSON.stringify(input) }),
    onSuccess: invalidar,
  })
}

export function useIniciarLavado() {
  const invalidar = useInvalidarOrdenes()
  return useMutation({
    mutationFn: (id: number) => api<Orden>(`/ordenes/${id}/iniciar`, { method: 'POST' }),
    onSuccess: invalidar,
  })
}

export function useFinalizarLavado() {
  const invalidar = useInvalidarOrdenes()
  return useMutation({
    mutationFn: (id: number) => api<Orden>(`/ordenes/${id}/finalizar`, { method: 'POST' }),
    onSuccess: invalidar,
  })
}

export function useCobrarOrden() {
  const invalidar = useInvalidarOrdenes()
  return useMutation({
    mutationFn: ({ id, medioPago }: { id: number; medioPago: MedioPago }) =>
      api<Orden>(`/ordenes/${id}/cobrar`, { method: 'POST', body: JSON.stringify({ medioPago }) }),
    onSuccess: invalidar,
  })
}

export function useModificarServicios() {
  const invalidar = useInvalidarOrdenes()
  return useMutation({
    mutationFn: ({ id, servicioIds }: { id: number; servicioIds: number[] }) =>
      api<Orden>(`/ordenes/${id}/servicios`, { method: 'PUT', body: JSON.stringify({ servicioIds }) }),
    onSuccess: invalidar,
  })
}

export function useEliminarOrden() {
  const invalidar = useInvalidarOrdenes()
  return useMutation({
    mutationFn: (id: number) => api<void>(`/ordenes/${id}`, { method: 'DELETE' }),
    onSuccess: invalidar,
  })
}
