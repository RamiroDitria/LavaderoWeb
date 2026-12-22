import { useEffect, type ReactNode } from 'react'
import { Button } from './Button'
import { XIcon } from './icons'

interface ModalProps {
  titulo: string
  onCerrar: () => void
  children: ReactNode
  pie?: ReactNode
  ancho?: string
}

export function Modal({ titulo, onCerrar, children, pie, ancho = 'max-w-md' }: ModalProps) {
  useEffect(() => {
    const alPresionar = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        onCerrar()
      }
    }
    document.addEventListener('keydown', alPresionar)
    return () => document.removeEventListener('keydown', alPresionar)
  }, [onCerrar])

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-zinc-900/50 p-4 backdrop-blur-sm">
      <div className={`w-full ${ancho} overflow-hidden rounded-xl bg-white shadow-2xl shadow-zinc-900/20`}>
        <div className="flex items-center justify-between border-b border-zinc-100 px-5 py-4">
          <h2 className="text-base font-semibold tracking-tight text-zinc-900">{titulo}</h2>
          <Button variante="ghost" tamano="sm" onClick={onCerrar} aria-label="Cerrar">
            <XIcon className="h-4 w-4" />
          </Button>
        </div>
        <div className="space-y-4 px-5 py-4">{children}</div>
        {pie && <div className="flex justify-end gap-2 border-t border-zinc-100 bg-zinc-50/60 px-5 py-3.5">{pie}</div>}
      </div>
    </div>
  )
}
