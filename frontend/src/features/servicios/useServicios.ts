import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../../lib/api'
import type { GuardarServicioInput, Servicio } from './types'

const SERVICIOS_QUERY_KEY = ['servicios']

export function useServicios() {
  return useQuery<Servicio[]>({
    queryKey: SERVICIOS_QUERY_KEY,
    queryFn: () => api<Servicio[]>('/servicios'),
  })
}

export function useCrearServicio() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (input: GuardarServicioInput) =>
      api<Servicio>('/servicios', { method: 'POST', body: JSON.stringify(input) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: SERVICIOS_QUERY_KEY }),
  })
}

export function useEditarServicio() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, input }: { id: number; input: GuardarServicioInput }) =>
      api<Servicio>(`/servicios/${id}`, { method: 'PUT', body: JSON.stringify(input) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: SERVICIOS_QUERY_KEY }),
  })
}

export function useDesactivarServicio() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => api<Servicio>(`/servicios/${id}`, { method: 'DELETE' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: SERVICIOS_QUERY_KEY }),
  })
}
