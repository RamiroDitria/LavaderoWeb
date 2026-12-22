import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../../lib/api'
import type { RolUsuario } from '../auth/types'
import type { CrearUsuarioInput, UsuarioAdmin } from './types'

const USUARIOS_QUERY_KEY = ['usuarios']

export function useUsuarios() {
  return useQuery<UsuarioAdmin[]>({
    queryKey: USUARIOS_QUERY_KEY,
    queryFn: () => api<UsuarioAdmin[]>('/usuarios'),
  })
}

export function useCrearUsuario() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (input: CrearUsuarioInput) =>
      api<UsuarioAdmin>('/usuarios', { method: 'POST', body: JSON.stringify(input) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: USUARIOS_QUERY_KEY }),
  })
}

export function useCambiarRol() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, rol }: { id: number; rol: RolUsuario }) =>
      api<UsuarioAdmin>(`/usuarios/${id}/rol`, { method: 'PUT', body: JSON.stringify({ rol }) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: USUARIOS_QUERY_KEY }),
  })
}

export function useDesactivarUsuario() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => api<void>(`/usuarios/${id}`, { method: 'DELETE' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: USUARIOS_QUERY_KEY }),
  })
}
