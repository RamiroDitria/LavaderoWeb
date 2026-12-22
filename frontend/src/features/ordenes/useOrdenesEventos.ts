import { useEffect } from 'react'
import { useQueryClient } from '@tanstack/react-query'

/** Escucha los eventos en vivo del tablero (SSE) y refresca los datos cuando algo cambia. */
export function useOrdenesEventos() {
  const queryClient = useQueryClient()

  useEffect(() => {
    const eventSource = new EventSource('/api/ordenes/eventos')
    const invalidar = () => queryClient.invalidateQueries({ queryKey: ['ordenes'] })
    eventSource.addEventListener('actualizar', invalidar)
    return () => eventSource.close()
  }, [queryClient])
}
