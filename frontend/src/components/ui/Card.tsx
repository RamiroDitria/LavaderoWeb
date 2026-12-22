import type { ReactNode } from 'react'

export function Card({ className = '', children }: { className?: string; children: ReactNode }) {
  return (
    <div className={`rounded-xl border border-zinc-200/80 bg-white shadow-sm shadow-zinc-900/[0.03] ${className}`}>
      {children}
    </div>
  )
}

export function CardHeader({ className = '', children }: { className?: string; children: ReactNode }) {
  return (
    <div className={`flex items-center justify-between border-b border-zinc-100 px-5 py-3.5 ${className}`}>
      {children}
    </div>
  )
}

export function CardTitle({ children }: { children: ReactNode }) {
  return <h2 className="text-sm font-semibold tracking-tight text-zinc-900">{children}</h2>
}
