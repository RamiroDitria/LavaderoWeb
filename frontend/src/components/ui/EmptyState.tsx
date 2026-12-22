import type { ReactNode } from 'react'

export function EmptyState({ icono, mensaje }: { icono?: ReactNode; mensaje: string }) {
  return (
    <div className="flex flex-col items-center justify-center gap-2 px-4 py-10 text-center">
      {icono && <div className="text-zinc-300">{icono}</div>}
      <p className="text-sm text-zinc-400">{mensaje}</p>
    </div>
  )
}
