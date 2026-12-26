import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../../lib/api'
import type { CrearUsuarioInput, EditarUsuarioInput, UsuarioAdmin } from './types'

const USUARIOS_QUERY_KEY = ['usuarios']

export function useUsuarios(habilitado = true) {
  return useQuery<UsuarioAdmin[]>({
    queryKey: USUARIOS_QUERY_KEY,
    queryFn: () => api<UsuarioAdmin[]>('/usuarios'),
    enabled: habilitado,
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

/** Nombre, rol y estado. Lo que no se manda no se toca. */
export function useEditarUsuario() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, ...input }: EditarUsuarioInput & { id: number }) =>
      api<UsuarioAdmin>(`/usuarios/${id}`, { method: 'PUT', body: JSON.stringify(input) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: USUARIOS_QUERY_KEY }),
  })
}

export function useCambiarPassword() {
  return useMutation({
    mutationFn: ({ id, password }: { id: number; password: string }) =>
      api<void>(`/usuarios/${id}/password`, { method: 'PUT', body: JSON.stringify({ password }) }),
  })
}

export function useDesactivarUsuario() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => api<void>(`/usuarios/${id}`, { method: 'DELETE' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: USUARIOS_QUERY_KEY }),
  })
}
