import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, apiDescargar } from '../../lib/api'
import type { ConfigReporte, GuardarConfigInput, Resumen } from './types'

const CONFIG_QUERY_KEY = ['reportes', 'config']

export function useResumen(desde: string, hasta: string, habilitado: boolean) {
  return useQuery<Resumen>({
    queryKey: ['reportes', 'resumen', desde, hasta],
    queryFn: () => api<Resumen>(`/reportes/resumen?desde=${desde}&hasta=${hasta}`),
    enabled: habilitado,
  })
}

export function useConfigReportes() {
  return useQuery<ConfigReporte>({
    queryKey: CONFIG_QUERY_KEY,
    queryFn: () => api<ConfigReporte>('/reportes/config'),
  })
}

export function useGuardarConfigReportes() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (input: GuardarConfigInput) =>
      api<ConfigReporte>('/reportes/config', { method: 'PUT', body: JSON.stringify(input) }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: CONFIG_QUERY_KEY }),
  })
}

export function useEnviarReporte() {
  return useMutation({
    mutationFn: ({ desde, hasta }: { desde: string; hasta: string }) =>
      api<void>(`/reportes/enviar?desde=${desde}&hasta=${hasta}`, { method: 'POST' }),
  })
}

export function descargarPdf(desde: string, hasta: string) {
  const nombre = desde === hasta ? `reporte-${desde}.pdf` : `reporte-${desde}_${hasta}.pdf`
  return apiDescargar(`/reportes/pdf?desde=${desde}&hasta=${hasta}`, nombre)
}
