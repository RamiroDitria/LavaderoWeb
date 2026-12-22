import { useId, type InputHTMLAttributes, type ReactNode, type SelectHTMLAttributes, type TextareaHTMLAttributes } from 'react'

const CONTROL =
  'w-full rounded-lg border border-zinc-200 bg-white px-3 py-2 text-sm text-zinc-900 placeholder:text-zinc-400 transition-colors duration-150 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500/20 disabled:bg-zinc-50'

function Etiqueta({ htmlFor, children }: { htmlFor: string; children: ReactNode }) {
  return (
    <label htmlFor={htmlFor} className="block text-xs font-medium text-zinc-600">
      {children}
    </label>
  )
}

interface InputProps extends InputHTMLAttributes<HTMLInputElement> {
  label?: string
}

export function Input({ label, className = '', ...props }: InputProps) {
  const id = useId()
  return (
    <div className="space-y-1.5">
      {label && <Etiqueta htmlFor={id}>{label}</Etiqueta>}
      <input id={id} className={`${CONTROL} ${className}`} {...props} />
    </div>
  )
}

interface SelectProps extends SelectHTMLAttributes<HTMLSelectElement> {
  label?: string
  children: ReactNode
}

export function Select({ label, className = '', children, ...props }: SelectProps) {
  const id = useId()
  return (
    <div className="space-y-1.5">
      {label && <Etiqueta htmlFor={id}>{label}</Etiqueta>}
      <select id={id} className={`${CONTROL} ${className}`} {...props}>
        {children}
      </select>
    </div>
  )
}

interface TextareaProps extends TextareaHTMLAttributes<HTMLTextAreaElement> {
  label?: string
}

export function Textarea({ label, className = '', ...props }: TextareaProps) {
  const id = useId()
  return (
    <div className="space-y-1.5">
      {label && <Etiqueta htmlFor={id}>{label}</Etiqueta>}
      <textarea id={id} className={`${CONTROL} resize-none ${className}`} {...props} />
    </div>
  )
}
