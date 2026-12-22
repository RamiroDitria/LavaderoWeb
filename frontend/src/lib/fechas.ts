/** Fecha en formato ISO (yyyy-MM-dd) en hora LOCAL — `toISOString()` usaría UTC y corre el día. */
export function aISO(fecha: Date): string {
  const mes = String(fecha.getMonth() + 1).padStart(2, '0')
  const dia = String(fecha.getDate()).padStart(2, '0')
  return `${fecha.getFullYear()}-${mes}-${dia}`
}

export function hoyISO(): string {
  return aISO(new Date())
}

/** Lunes de la semana que contiene a hoy (la semana laboral del lavadero es lunes a sábado). */
export function lunesDeEstaSemana(): string {
  const hoy = new Date()
  const diasDesdeLunes = (hoy.getDay() + 6) % 7
  const lunes = new Date(hoy)
  lunes.setDate(hoy.getDate() - diasDesdeLunes)
  return aISO(lunes)
}

export function primerDiaDelMes(): string {
  const hoy = new Date()
  return aISO(new Date(hoy.getFullYear(), hoy.getMonth(), 1))
}

export function formatearFechaHora(valor: string | null): string {
  return valor ? new Date(valor).toLocaleString('es-AR', { dateStyle: 'short', timeStyle: 'short' }) : '—'
}

export function formatearPrecio(valor: number): string {
  return `$${valor.toLocaleString('es-AR')}`
}
