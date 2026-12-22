import type { ReactNode } from 'react'

type Tono = 'neutral' | 'ambar' | 'azul' | 'verde' | 'rojo' | 'indigo'

const TONOS: Record<Tono, string> = {
  neutral: 'bg-zinc-100 text-zinc-600 ring-zinc-200',
  ambar: 'bg-amber-50 text-amber-700 ring-amber-200',
  azul: 'bg-sky-50 text-sky-700 ring-sky-200',
  verde: 'bg-emerald-50 text-emerald-700 ring-emerald-200',
  rojo: 'bg-red-50 text-red-700 ring-red-200',
  indigo: 'bg-indigo-50 text-indigo-700 ring-indigo-200',
}

export function Badge({ tono = 'neutral', children }: { tono?: Tono; children: ReactNode }) {
  return (
    <span
      className={`inline-flex items-center rounded-full px-2 py-0.5 text-xs font-medium ring-1 ring-inset ${TONOS[tono]}`}
    >
      {children}
    </span>
  )
}
