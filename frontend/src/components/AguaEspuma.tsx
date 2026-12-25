import { useEffect, useRef } from 'react'

/**
 * Fondo animado: agua con espuma de detergente flotando arriba, como el balde del lavadero.
 *
 * Está dibujado en canvas y no es un archivo de video a propósito: loopea sin corte (es
 * generativo, no tiene punto de empalme), pesa unos KB en vez de varios MB, queda nítido en
 * cualquier resolución y no arrastra marca de agua de terceros.
 *
 * Va DETRÁS de texto, así que es deliberadamente lento y de bajo contraste: movimientos de 2 a
 * 10 px/s y oscilaciones de 7 a 15 segundos. Tiene que leerse como ambiente, no competir con los
 * números del tablero.
 *
 * Presupuesto de rendimiento (esto corre todo el día en el mostrador):
 *  - 30 fps, no 60: a esta velocidad de movimiento no se nota la diferencia.
 *  - Resolución de render al 70 %: es un fondo difuso, nadie le va a ver los píxeles.
 *  - Las burbujas son UN sprite pre-renderizado que se reescala, no un gradiente por burbuja
 *    por cuadro.
 *  - Se congela con la pestaña en segundo plano y con prefers-reduced-motion.
 */

const FPS = 30
const ESCALA_RENDER = 0.7

/** Alto de la franja de espuma por defecto, como fracción del alto total. */
const ALTO_ESPUMA = 0.34

interface Burbuja {
  x: number          // 0..1 (fracción del ancho)
  y: number          // 0..1 dentro de la franja de espuma
  r: number          // radio en px a 1000 px de ancho
  deriva: number     // px/s horizontales
  faseBob: number
  periodoBob: number // segundos
  alfa: number
}

interface Pompa {
  x: number
  y: number          // 0..1 del alto total, sube hacia 0
  r: number
  v: number          // fracción del alto por segundo
  fase: number
}

/** Sprite de burbuja: se dibuja una sola vez y después se reescala. */
function crearSprite(lado: number): HTMLCanvasElement {
  const s = document.createElement('canvas')
  s.width = s.height = lado
  const c = s.getContext('2d')!
  const m = lado / 2

  const g = c.createRadialGradient(m * 0.78, m * 0.74, m * 0.05, m, m, m)
  g.addColorStop(0, 'rgba(255,255,255,.72)')
  g.addColorStop(0.55, 'rgba(240,248,255,.42)')
  g.addColorStop(0.86, 'rgba(230,243,255,.24)')
  g.addColorStop(1, 'rgba(230,243,255,0)')
  c.fillStyle = g
  c.beginPath()
  c.arc(m, m, m, 0, Math.PI * 2)
  c.fill()

  // Brillo: lo que hace que se lea como burbuja y no como mancha
  c.fillStyle = 'rgba(255,255,255,.60)'
  c.beginPath()
  c.arc(m * 0.72, m * 0.66, m * 0.14, 0, Math.PI * 2)
  c.fill()

  return s
}

export function AguaEspuma({
  className = '',
  espuma = ALTO_ESPUMA,
}: {
  className?: string
  /** Fracción del alto que ocupa la espuma. Más alto en superficies verticales. */
  espuma?: number
}) {
  const refCanvas = useRef<HTMLCanvasElement>(null)

  useEffect(() => {
    const canvas = refCanvas.current
    if (!canvas) return
    const c = canvas.getContext('2d', { alpha: false })
    if (!c) return

    const quieto = matchMedia('(prefers-reduced-motion: reduce)').matches
    const sprite = crearSprite(128)

    let W = 1
    let H = 1
    let pedido = 0
    let ultimo = 0
    let t = 0                    // segundos de animación acumulados

    // El tamaño lo da el contenedor, no la ventana: el banner no ocupa toda la pantalla.
    function medir() {
      const caja = canvas!.getBoundingClientRect()
      W = Math.max(1, Math.round(caja.width * ESCALA_RENDER))
      H = Math.max(1, Math.round(caja.height * ESCALA_RENDER))
      canvas!.width = W
      canvas!.height = H
    }
    medir()

    const observador = new ResizeObserver(medir)
    observador.observe(canvas)

    // --- Espuma: cúmulos irregulares, no una nube pareja -------------------
    const burbujas: Burbuja[] = []
    const CUMULOS = 7
    for (let k = 0; k < CUMULOS; k++) {
      const centro = (k + 0.5) / CUMULOS + (Math.random() - 0.5) * 0.08
      const cuantas = 9 + Math.floor(Math.random() * 8)
      for (let i = 0; i < cuantas; i++) {
        burbujas.push({
          x: centro + (Math.random() - 0.5) * 0.3,
          y: Math.random() ** 1.6,                       // se amontonan arriba
          r: 7 + Math.random() ** 2 * 34,
          deriva: 2 + Math.random() * 8,                 // px/s: muy lento
          faseBob: Math.random() * Math.PI * 2,
          periodoBob: 7 + Math.random() * 8,
          alfa: 0.4 + Math.random() * 0.5,
        })
      }
    }

    // --- Pompas que suben del fondo y se integran a la espuma --------------
    const pompas: Pompa[] = Array.from({ length: 22 }, () => ({
      x: Math.random(),
      y: 0.45 + Math.random() * 0.75,
      r: 2 + Math.random() * 7,
      v: 0.02 + Math.random() * 0.045,
      fase: Math.random() * Math.PI * 2,
    }))

    function dibujar() {
      const k = W / 1000                                  // escala relativa al ancho
      const yEspuma = H * espuma

      // --- Agua ---
      const agua = c!.createLinearGradient(0, 0, 0, H)
      agua.addColorStop(0, '#15394a')
      agua.addColorStop(0.42, '#0f2b3c')
      agua.addColorStop(1, '#091a26')
      c!.fillStyle = agua
      c!.fillRect(0, 0, W, H)

      // Luz filtrándose: elipses enormes y suaves que se cruzan despacio
      c!.save()
      c!.globalCompositeOperation = 'lighter'
      for (let i = 0; i < 3; i++) {
        const fase = t * (0.055 + i * 0.022) + i * 2.1
        const cx = W * (0.5 + Math.sin(fase) * 0.42)
        const cy = yEspuma + (H - yEspuma) * (0.3 + 0.35 * Math.sin(fase * 0.8 + i))
        const rx = W * (0.3 + 0.1 * Math.sin(fase * 1.3))
        const ry = H * 0.3

        const radio = Math.max(rx, ry)
        c!.save()
        c!.translate(cx, cy)
        c!.scale(rx / radio, ry / radio)
        // El gradiente se crea DESPUES de la transformacion y centrado en el origen: si se
        // creara en coordenadas de mundo quedaria corrido respecto del circulo y se veria
        // el borde duro.
        const g = c!.createRadialGradient(0, 0, 0, 0, 0, radio)
        g.addColorStop(0, 'rgba(120,186,222,.10)')
        g.addColorStop(0.6, 'rgba(110,175,210,.04)')
        g.addColorStop(1, 'rgba(96,165,200,0)')
        c!.fillStyle = g
        c!.beginPath()
        c!.arc(0, 0, radio, 0, Math.PI * 2)
        c!.fill()
        c!.restore()
      }
      c!.restore()

      // --- Pompas subiendo ---
      for (const p of pompas) {
        const px = (p.x + Math.sin(t * 0.5 + p.fase) * 0.012) * W
        const py = p.y * H
        if (py > yEspuma) {
          const r = p.r * k
          c!.globalAlpha = Math.min(1, (py - yEspuma) / (H * 0.25)) * 0.62
          c!.drawImage(sprite, px - r, py - r, r * 2, r * 2)
        }
      }
      c!.globalAlpha = 1

      // --- Superficie: la línea donde el agua toca la espuma ---
      c!.beginPath()
      c!.moveTo(0, yEspuma)
      for (let x = 0; x <= W; x += 14) {
        const onda =
          Math.sin(x / (W * 0.22) + t * 0.32) * H * 0.016 +
          Math.sin(x / (W * 0.085) - t * 0.21) * H * 0.009
        c!.lineTo(x, yEspuma + onda)
      }
      c!.lineTo(W, 0)
      c!.lineTo(0, 0)
      c!.closePath()
      c!.fillStyle = 'rgba(214,234,248,.07)'
      c!.fill()

      // --- Espuma ---
      for (const b of burbujas) {
        // Deriva continua con envolvente: nunca hay un salto visible
        const x = (((b.x * W + b.deriva * k * t) % (W + 120 * k)) + W + 120 * k) % (W + 120 * k) - 60 * k
        const bob = Math.sin((t / b.periodoBob) * Math.PI * 2 + b.faseBob)
        const y = b.y * yEspuma * 0.92 + bob * H * 0.014
        const r = b.r * k

        c!.globalAlpha = b.alfa
        c!.drawImage(sprite, x - r, y - r, r * 2, r * 2)
      }
      c!.globalAlpha = 1

      // Velo que funde el borde inferior de la espuma con el agua
      const funde = c!.createLinearGradient(0, yEspuma * 0.55, 0, yEspuma * 1.25)
      funde.addColorStop(0, 'rgba(255,255,255,.05)')
      funde.addColorStop(1, 'rgba(255,255,255,0)')
      c!.fillStyle = funde
      c!.fillRect(0, 0, W, yEspuma * 1.25)
    }

    function cuadro(ahora: number) {
      pedido = requestAnimationFrame(cuadro)
      if (ahora - ultimo < 1000 / FPS) return
      const dt = Math.min((ahora - ultimo) / 1000, 0.1)
      ultimo = ahora
      t += dt

      for (const p of pompas) {
        p.y -= p.v * dt
        if (p.y < espuma * 0.7) {
          p.y = 1.05 + Math.random() * 0.2
          p.x = Math.random()
        }
      }
      dibujar()
    }

    if (quieto) {
      dibujar()                                   // un solo cuadro, sin movimiento
    } else {
      pedido = requestAnimationFrame(cuadro)
    }

    // Con la pestaña oculta no tiene sentido seguir dibujando
    function alCambiarVisibilidad() {
      if (quieto) return
      cancelAnimationFrame(pedido)
      if (!document.hidden) {
        ultimo = performance.now()
        pedido = requestAnimationFrame(cuadro)
      }
    }
    document.addEventListener('visibilitychange', alCambiarVisibilidad)

    return () => {
      cancelAnimationFrame(pedido)
      observador.disconnect()
      document.removeEventListener('visibilitychange', alCambiarVisibilidad)
    }
  }, [espuma])

  return <canvas ref={refCanvas} className={className} aria-hidden="true" />
}
