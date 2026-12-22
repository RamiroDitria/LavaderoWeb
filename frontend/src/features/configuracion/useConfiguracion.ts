import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '../../lib/api'

export interface Lavadero {
  id: number
  nombre: string
  slug: string
  qrHabilitado: boolean
}

export interface ConfigWhatsapp {
  habilitado: boolean
  tokenCargado: boolean
  phoneNumberId: string | null
  plantilla: string
  idioma: string
  listoParaEnviar: boolean
}

export interface Notificacion {
  id: number
  ordenId: number
  telefono: string
  nombreCliente: string | null
  estado: 'PENDIENTE' | 'ENVIADA' | 'FALLIDA'
  intentos: number
  ultimoError: string | null
  fechaCreacion: string
  fechaEnvio: string | null
}

const LAVADERO_KEY = ['lavadero']
const WHATSAPP_KEY = ['notificaciones', 'config']

export function useLavadero() {
  return useQuery<Lavadero>({ queryKey: LAVADERO_KEY, queryFn: () => api<Lavadero>('/lavadero') })
}

export function useGuardarLavadero() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (input: { nombre?: string; slug?: string; qrHabilitado?: boolean }) =>
      api<Lavadero>('/lavadero', { method: 'PUT', body: JSON.stringify(input) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: LAVADERO_KEY }),
  })
}

export function useConfigWhatsapp() {
  return useQuery<ConfigWhatsapp>({
    queryKey: WHATSAPP_KEY,
    queryFn: () => api<ConfigWhatsapp>('/notificaciones/config'),
  })
}

export function useGuardarConfigWhatsapp() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (input: {
      habilitado?: boolean
      token?: string
      phoneNumberId?: string
      plantilla?: string
      idioma?: string
    }) => api<ConfigWhatsapp>('/notificaciones/config', { method: 'PUT', body: JSON.stringify(input) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: WHATSAPP_KEY }),
  })
}

export interface ResultadoImportacion {
  simulacion: boolean
  clientes: number
  vehiculos: number
  servicios: number
  ordenes: number
  avisos: string[]
}

export function useImportar() {
  return useMutation({
    mutationFn: (input: { rutaBase: string; simulacion: boolean }) =>
      api<ResultadoImportacion>('/importador', { method: 'POST', body: JSON.stringify(input) }),
  })
}

export function useNotificaciones() {
  return useQuery<Notificacion[]>({
    queryKey: ['notificaciones'],
    queryFn: () => api<Notificacion[]>('/notificaciones'),
  })
}
