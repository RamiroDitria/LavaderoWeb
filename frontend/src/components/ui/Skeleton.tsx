export function Skeleton({ className = '' }: { className?: string }) {
  return <div className={`animate-pulse rounded-md bg-zinc-100 ${className}`} />
}

export function SkeletonTabla({ filas = 4 }: { filas?: number }) {
  return (
    <div className="space-y-2 p-5">
      {Array.from({ length: filas }).map((_, i) => (
        <Skeleton key={i} className="h-10 w-full" />
      ))}
    </div>
  )
}
