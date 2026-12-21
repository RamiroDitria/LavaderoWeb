import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, ApiError } from '../../lib/api'
import type { Usuario } from './types'

const AUTH_QUERY_KEY = ['auth', 'me']

export function useAuth() {
  const queryClient = useQueryClient()

  const { data: usuario, isLoading } = useQuery<Usuario | null>({
    queryKey: AUTH_QUERY_KEY,
    queryFn: async () => {
      try {
        return await api<Usuario>('/auth/me')
      } catch (error) {
        if (error instanceof ApiError) {
          return null
        }
        throw error
      }
    },
    retry: false,
  })

  const login = useMutation({
    mutationFn: (credenciales: { username: string; password: string }) =>
      api<Usuario>('/auth/login', { method: 'POST', body: JSON.stringify(credenciales) }),
    onSuccess: (usuarioLogueado) => queryClient.setQueryData(AUTH_QUERY_KEY, usuarioLogueado),
  })

  const logout = useMutation({
    mutationFn: () => api<void>('/auth/logout', { method: 'POST' }),
    onSuccess: () => queryClient.setQueryData(AUTH_QUERY_KEY, null),
  })

  return { usuario: usuario ?? null, isLoading, login, logout }
}
