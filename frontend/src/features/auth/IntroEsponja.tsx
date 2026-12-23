import { useEffect, useRef } from 'react'

/**
 * Intro del login: una esponja entra, golpea la pantalla, estallan burbujas y el jabón se
 * escurre dejando ver el formulario.
 *
 * Está dibujada en canvas y no es un archivo de video a propósito: un .mp4 de esta duración
 * son varios MB que hay que bajar ANTES de poder loguearse, y se ve borroso en pantallas
 * grandes. Dibujado pesa unos KB, queda nítido en cualquier resolución y se puede saltear.
 */

const DURACION = 2250          // ms de la animación completa
const T_IMPACTO = 380          // ms en los que la esponja toca el vidrio

interface Burbuja {
  x: number
  y: number
  r: number
  vx: number
  vy: number
  nacida: number
  vida: number
  fase: number
  tinte: number                // 0 = blanca, 1 = índigo
}

interface Gota {
  x: number
  y: number
  r: number
  v: number
  retardo: number
}

export function IntroEsponja({ onTerminar }: { onTerminar: () => void }) {
  const refCanvas = useRef<HTMLCanvasElement>(null)
  const refTerminar = useRef(onTerminar)
  // Se guarda en un ref dentro de un efecto (no durante el render) para que el bucle de
  // animación siempre llame a la última versión del callback sin reiniciarse.
  useEffect(() => {
    refTerminar.current = onTerminar
  }, [onTerminar])

  useEffect(() => {
    const canvas = refCanvas.current
    if (!canvas) return
    const c = canvas.getContext('2d')
    if (!c) return

    let W = 0
    let H = 0
    let dpr = 1

    function medir() {
      dpr = Math.min(devicePixelRatio || 1, 2)
      W = innerWidth
      H = innerHeight
      canvas!.width = Math.round(W * dpr)
      canvas!.height = Math.round(H * dpr)
      canvas!.style.width = W + 'px'
      canvas!.style.height = H + 'px'
      c!.setTransform(dpr, 0, 0, dpr, 0, 0)
    }
    medir()
    addEventListener('resize', medir)

    // La esponja golpea un poco arriba del centro, donde después aparece la tarjeta del login.
    const impactoX = W * 0.5
    const impactoY = H * 0.42
    const escalaBase = Math.min(W, H) / 820

    const burbujas: Burbuja[] = []
    const gotas: Gota[] = []
    let salteado = false
    let tSalto = 0

    function sembrarBurbujas(ahora: number) {
      const cantidad = 78
      for (let i = 0; i < cantidad; i++) {
        const ang = Math.random() * Math.PI * 2
        // Las burbujas salen en abanico desde el punto de impacto, con más fuerza hacia los lados
        const fuerza = (0.25 + Math.random() * 1) * (260 + Math.random() * 340) * escalaBase
        burbujas.push({
          x: impactoX + Math.cos(ang) * 30 * escalaBase,
          y: impactoY + Math.sin(ang) * 20 * escalaBase,
          r: (5 + Math.random() * 26) * escalaBase,
          vx: Math.cos(ang) * fuerza * 0.9,
          vy: Math.sin(ang) * fuerza * 0.55 - 90 * escalaBase,
          nacida: ahora + Math.random() * 90,
          vida: 900 + Math.random() * 950,
          fase: Math.random() * Math.PI * 2,
          tinte: Math.random() < 0.28 ? 1 : 0,
        })
      }
      for (let i = 0; i < 26; i++) {
        gotas.push({
          x: impactoX + (Math.random() - 0.5) * W * 0.5,
          y: impactoY + (Math.random() - 0.5) * H * 0.2,
          r: (3 + Math.random() * 7) * escalaBase,
          v: (40 + Math.random() * 120) * escalaBase,
          retardo: Math.random() * 500,
        })
      }
    }

    /** Esponja: cuerpo amarillo poroso + pad oscuro arriba. Se achata al golpear. */
    function dibujarEsponja(x: number, y: number, giro: number, escala: number, achate: number) {
      const w = 230 * escalaBase * escala
      const h = 150 * escalaBase * escala
      c!.save()
      c!.translate(x, y)
      c!.rotate(giro)
      c!.scale(1 + achate * 0.42, 1 - achate * 0.46)

      const r = 16 * escalaBase * escala

      // sombra proyectada sobre el vidrio
      c!.save()
      c!.filter = `blur(${18 * escalaBase}px)`
      c!.fillStyle = 'rgba(0,0,0,.45)'
      redondeado(c!, -w / 2, -h / 2 + 14 * escalaBase, w, h, r)
      c!.fill()
      c!.restore()

      // cuerpo
      const cuerpo = c!.createLinearGradient(0, -h / 2, 0, h / 2)
      cuerpo.addColorStop(0, '#f7dd6b')
      cuerpo.addColorStop(0.55, '#edc840')
      cuerpo.addColorStop(1, '#cfa524')
      c!.fillStyle = cuerpo
      redondeado(c!, -w / 2, -h / 2, w, h, r)
      c!.fill()

      // poros
      c!.save()
      redondeado(c!, -w / 2, -h / 2, w, h, r)
      c!.clip()
      c!.fillStyle = 'rgba(150,110,20,.30)'
      for (let i = 0; i < 46; i++) {
        const px = -w / 2 + ((i * 97) % 100) / 100 * w
        const py = -h / 2 + ((i * 53) % 100) / 100 * h
        const pr = (2 + ((i * 29) % 7)) * escalaBase * escala
        c!.beginPath()
        c!.arc(px, py, pr, 0, Math.PI * 2)
        c!.fill()
      }
      c!.restore()

      // pad de fregar (arriba)
      const pad = c!.createLinearGradient(0, -h / 2, 0, -h / 2 + h * 0.34)
      pad.addColorStop(0, '#4f46e5')
      pad.addColorStop(1, '#3b35b8')
      c!.fillStyle = pad
      redondeado(c!, -w / 2, -h / 2, w, h * 0.34, r, true)
      c!.fill()

      // brillo del borde mojado
      c!.strokeStyle = 'rgba(255,255,255,.30)'
      c!.lineWidth = 1.5 * escalaBase
      redondeado(c!, -w / 2, -h / 2, w, h, r)
      c!.stroke()

      c!.restore()
    }

    /** Mancha de jabón que queda pegada al vidrio tras el golpe. */
    function dibujarEspuma(alfa: number, expansion: number) {
      if (alfa <= 0) return
      c!.save()
      c!.globalAlpha = alfa
      const rad = (180 + expansion * 420) * escalaBase
      const g = c!.createRadialGradient(impactoX, impactoY, rad * 0.15, impactoX, impactoY, rad)
      g.addColorStop(0, 'rgba(255,255,255,.55)')
      g.addColorStop(0.45, 'rgba(226,232,255,.22)')
      g.addColorStop(1, 'rgba(226,232,255,0)')
      c!.fillStyle = g
      c!.beginPath()
      c!.arc(impactoX, impactoY, rad, 0, Math.PI * 2)
      c!.fill()
      c!.restore()
    }

    function dibujarBurbuja(b: Burbuja, vida: number) {
      // Se infla un poco al nacer y se desvanece al final
      const entrada = Math.min(1, vida * 5)
      const salida = 1 - Math.max(0, (vida - 0.75) / 0.25)
      const alfa = Math.max(0, entrada * salida) * 0.9
      if (alfa <= 0.01) return
      const r = b.r * (0.6 + entrada * 0.4) * (1 + vida * 0.25)

      c!.save()
      c!.globalAlpha = alfa

      const g = c!.createRadialGradient(b.x - r * 0.25, b.y - r * 0.3, r * 0.1, b.x, b.y, r)
      g.addColorStop(0, 'rgba(255,255,255,.05)')
      g.addColorStop(0.72, b.tinte ? 'rgba(165,180,252,.10)' : 'rgba(255,255,255,.08)')
      g.addColorStop(0.93, b.tinte ? 'rgba(165,180,252,.55)' : 'rgba(255,255,255,.52)')
      g.addColorStop(1, 'rgba(255,255,255,0)')
      c!.fillStyle = g
      c!.beginPath()
      c!.arc(b.x, b.y, r, 0, Math.PI * 2)
      c!.fill()

      // reflejo
      c!.fillStyle = 'rgba(255,255,255,.75)'
      c!.beginPath()
      c!.arc(b.x - r * 0.33, b.y - r * 0.36, Math.max(0.8, r * 0.13), 0, Math.PI * 2)
      c!.fill()

      c!.restore()
    }

    const t0 = performance.now()
    let sembrado = false
    let pedido = 0
    let terminado = false

    function fin() {
      if (terminado) return
      terminado = true
      refTerminar.current()
    }

    function cuadro(ahora: number) {
      pedido = requestAnimationFrame(cuadro)
      let t = ahora - t0
      // Al saltear, la animación corre acelerada hasta el final en vez de cortarse de golpe
      if (salteado) t = Math.max(t, DURACION - 260 + (ahora - tSalto) * 3)

      c!.clearRect(0, 0, W, H)

      // --- Telón: se abre al final para dejar ver el login ---
      const cierre = t < DURACION - 520 ? 1 : 1 - (t - (DURACION - 520)) / 520
      c!.globalAlpha = Math.max(0, cierre)
      c!.fillStyle = '#07070a'
      c!.fillRect(0, 0, W, H)
      c!.globalAlpha = 1

      // --- Sacudón del impacto ---
      let sacX = 0
      let sacY = 0
      const desdeImpacto = t - T_IMPACTO
      if (desdeImpacto > 0 && desdeImpacto < 320) {
        const f = 1 - desdeImpacto / 320
        sacX = Math.sin(desdeImpacto / 14) * 11 * f * escalaBase
        sacY = Math.cos(desdeImpacto / 11) * 8 * f * escalaBase
      }
      c!.save()
      c!.translate(sacX, sacY)

      // --- Espuma ---
      if (desdeImpacto > 0) {
        const p = Math.min(1, desdeImpacto / 1500)
        dibujarEspuma((1 - p) * 0.9, p)
      }

      // --- Burbujas ---
      if (!sembrado && t >= T_IMPACTO) {
        sembrado = true
        sembrarBurbujas(ahora)
      }
      for (const b of burbujas) {
        const edad = ahora - b.nacida
        if (edad < 0) continue
        const vida = edad / b.vida
        if (vida > 1) continue
        const s = edad / 1000
        const bx = b.x + b.vx * s * (1 - s * 0.45) + Math.sin(s * 3 + b.fase) * 9 * escalaBase
        const by = b.y + b.vy * s * (1 - s * 0.35) - 150 * escalaBase * s * s
        dibujarBurbuja({ ...b, x: bx, y: by }, vida)
      }

      // --- Gotas escurriéndose ---
      for (const g of gotas) {
        const edad = desdeImpacto - g.retardo
        if (edad < 0) continue
        const s = edad / 1000
        const alfa = Math.max(0, 1 - s / 1.5) * 0.5
        if (alfa <= 0.01) continue
        c!.save()
        c!.globalAlpha = alfa
        c!.fillStyle = 'rgba(214,226,255,.9)'
        c!.beginPath()
        c!.ellipse(g.x, g.y + g.v * s * s, g.r * 0.8, g.r, 0, 0, Math.PI * 2)
        c!.fill()
        c!.restore()
      }

      // --- Esponja ---
      if (t < T_IMPACTO + 520) {
        if (t < T_IMPACTO) {
          // Entra desde abajo a la derecha, creciendo (viene hacia la pantalla)
          const p = t / T_IMPACTO
          const e = p * p                                   // acelera al acercarse
          dibujarEsponja(
            impactoX + (1 - e) * W * 0.55,
            impactoY + (1 - e) * H * 0.75,
            (1 - e) * 1.15 - 0.08,
            0.25 + e * 0.75,
            0,
          )
        } else {
          // Golpea, se achata y se arrastra hacia arriba a la izquierda limpiando el vidrio
          const p = (t - T_IMPACTO) / 520
          const achate = Math.max(0, 1 - p * 3.2)           // el achatamiento dura poco
          const arrastre = p * p
          dibujarEsponja(
            impactoX - arrastre * W * 0.85,
            impactoY - arrastre * H * 0.5,
            -0.08 - arrastre * 0.5,
            1 - arrastre * 0.25,
            achate,
          )
        }
      }

      // --- Destello del golpe ---
      if (desdeImpacto > 0 && desdeImpacto < 180) {
        c!.save()
        c!.globalAlpha = (1 - desdeImpacto / 180) * 0.5
        c!.fillStyle = '#ffffff'
        c!.fillRect(-sacX, -sacY, W, H)
        c!.restore()
      }

      c!.restore()

      if (t >= DURACION) {
        cancelAnimationFrame(pedido)
        fin()
      }
    }

    pedido = requestAnimationFrame(cuadro)

    function saltear() {
      if (salteado) return
      salteado = true
      tSalto = performance.now()
    }
    addEventListener('pointerdown', saltear)
    addEventListener('keydown', saltear)

    return () => {
      cancelAnimationFrame(pedido)
      removeEventListener('resize', medir)
      removeEventListener('pointerdown', saltear)
      removeEventListener('keydown', saltear)
    }
  }, [])

  return (
    <div className="fixed inset-0 z-50">
      <canvas ref={refCanvas} className="block h-full w-full" aria-hidden="true" />
      <button
        type="button"
        onClick={() => refTerminar.current()}
        className="absolute bottom-6 right-6 rounded-lg px-3 py-1.5 text-xs text-white/40 transition-colors hover:text-white/80"
      >
        Saltear
      </button>
    </div>
  )
}

/** Rectángulo redondeado. Con `soloArriba` redondea nada más las dos esquinas de arriba. */
function redondeado(
  c: CanvasRenderingContext2D,
  x: number,
  y: number,
  w: number,
  h: number,
  r: number,
  soloArriba = false,
) {
  const rr = Math.min(r, w / 2, h / 2)
  c.beginPath()
  c.moveTo(x + rr, y)
  c.lineTo(x + w - rr, y)
  c.quadraticCurveTo(x + w, y, x + w, y + rr)
  if (soloArriba) {
    c.lineTo(x + w, y + h)
    c.lineTo(x, y + h)
  } else {
    c.lineTo(x + w, y + h - rr)
    c.quadraticCurveTo(x + w, y + h, x + w - rr, y + h)
    c.lineTo(x + rr, y + h)
    c.quadraticCurveTo(x, y + h, x, y + h - rr)
  }
  c.lineTo(x, y + rr)
  c.quadraticCurveTo(x, y, x + rr, y)
  c.closePath()
}
