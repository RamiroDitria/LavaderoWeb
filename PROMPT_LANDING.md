# Prompt: landing "Vidrio mojado" de WashCarCBA

> Adaptación del prompt del hero WebGL de vidrio al producto real. **Dónde va:** la landing
> pública de WashCarCBA (`/landing`, o `/` para visitantes no logueados), **no** el tablero: el
> tablero es la herramienta de trabajo diario y no puede costar ni un frame. Esta pieza es para
> vender el sistema — encaja con la Etapa 2 del `PLAN.md` (alta de lavaderos con suscripción).

---

## Qué cambió respecto del prompt original

| Original (Facet) | Acá (WashCarCBA) |
|---|---|
| Estudio de materiales ficticio | Producto real: gestión de lavaderos |
| Vidrio ahumado sobre negro plano | **Vidrio mojado** sobre el video del lavadero, visible entre las grietas |
| Lavanda `#4f46e5`-ish inventado | Índigo `#4f46e5` de la marca, que ya usa toda la app |
| Verde `#36d67e` del pill | Esmeralda `#059669`, el mismo del botón "Cobrar y entregar" |
| "Read paper →" → 5 términos de material | "Ver cómo funciona →" → **5 cosas que hace la app** |
| Contenido en inglés | Español rioplatense, como el resto del producto |
| Sin relación con el producto | Los 3 acentos de los cascos citan las 3 columnas del tablero |

---

## Encargo

Construí un **hero WebGL de una sola pantalla para WashCarCBA**, un sistema de gestión de
lavaderos de autos. La página es un sitio oscuro **quebrado en cascos gruesos de vidrio mojado**
flotando sobre el video de un lavadero. El contenido está impreso sobre los cascos. La placa
entera se inclina hacia el cursor, el casco bajo el puntero se levanta y se ladea, y
"Ver cómo funciona →" hace estallar la página para revelar una segunda vista.

HTML, CSS y JS planos con three.js 0.169.0 desde jsDelivr (import map, más `RoomEnvironment` de
los addons). Sin build step y sin imágenes: todo el contenido se dibuja por código. Tipografía:
**Inter** (variable woff2, 400–650) — es la que ya usa la app.

---

## Escena y escala

- **Fondo:** el video del lavadero (ver §"La capa de video"), con `#050507` debajo por si no carga.
- **Cámara:** perspectiva, fov 30°, ubicada de modo que 1 unidad de mundo = 1 px CSS en z = 0.
- **Renderer:** tone mapping ACES filmic, DPR topeado en 2.
- **Entorno:** PMREM `RoomEnvironment`, `environmentIntensity` .42, más una luz key blanco-azulada
  suave desde arriba a la izquierda.
- **Bloque de página:** centrado, márgenes laterales de 5.5 % del ancho y superior/inferior de
  8.5 % del alto (16 px en teléfonos).
  - El bloque es una **barra de nav** (10.8 % del alto del bloque) sobre un **gap de 14 px** y un
    **panel de cascos** (el resto).
  - Escala de layout: S = anchoBloque / 1730.

---

## La capa de video (lo nuevo)

Reemplaza el negro plano del original. Es lo que hace que el vidrio se lea como **mojado** y no
como una maqueta abstracta.

- **Fuente:** `HERO_VIDEO_URL` de `frontend/src/features/ordenes/video.ts` (hoy el preview de
  MotionSites). Un `<video>` oculto con `autoplay loop muted playsinline`, envuelto en
  `THREE.VideoTexture` (`colorSpace = SRGBColorSpace`).
- **Tres usos simultáneos:**
  1. **Fondo de escena** (`scene.background`), oscurecido al ~22 % de luminancia y desaturado al
     40 %. Solo se ve **entre las grietas** de los cascos: las juntas negras del original pasan a
     ser rendijas por donde se cuela el movimiento del agua.
  2. **Reflejo en el vidrio**: el video entra al PMREM como parte del entorno, así los cascos
     recogen su color y movimiento en los bordes y chaflanes. Ese es el efecto "mojado".
  3. **Gotas**: una normal map procedural de gotas sobre la cara superior del vidrio (ruido de
     Worley, escala 180·S, intensidad .12). Se desplaza muy lento, ±.015 UV en ~24 s.
- **Degradado de protección:** un gradiente radial oscuro desde el centro, para que el texto
  impreso siempre tenga contraste contra el video. Opacidad .55 en el centro, .15 en los bordes.
- **Si el video no carga o `prefers-reduced-motion`:** se cae a `#050507` plano y las gotas quedan
  estáticas. Nada se rompe.

> **Nota:** el video actual es el *preview* de MotionSites y tiene marca de agua. Oscurecido al
> 22 % y visto solo por las rendijas entre cascos queda prácticamente ilegible — mucho menos
> visible que en el hero actual del tablero. Igual, si se contrata el plan, se cambia una sola
> constante.

---

## El vidrio

- **Construcción:** cada pieza es un `ExtrudeGeometry` de un polígono redondeado.
  - Radio de esquina 20·S, profundidad 13·S, bisel 2.6·S con 3 segmentos.
  - El contorno se achica media junta, así las piezas quedan a 14·S de distancia.
- **Material:** `MeshPhysicalMaterial`.
  - color `#101014`, roughness .30 (más pulido que el original: está mojado), clearcoat .85,
    clearcoatRoughness .08, specularIntensity .75.
  - `transmission` .18 y `thickness` 13·S: el video de atrás se insinúa a través del vidrio, no
    solo por las grietas.
  - Iridescencia .55 (IOR 1.3, espesor 250–650 nm), subiendo a 1.0 junto con `envMapIntensity`
    1 → 1.9 mientras la pieza está bajo el cursor.
  - Resultado: caras carbón oscuro, degradados de estudio suaves, filos brillantes, y un brillo
    verde/violeta cuando una pieza se inclina hacia la luz.
- **Acentos del tablero:** los tres cascos del medio llevan un tinte casi imperceptible en el
  `sheenColor` — ámbar `#fbbf24`, celeste `#38bdf8` y esmeralda `#34d399`, al 8 %. Son los mismos
  tres colores de las columnas "En espera / En lavado / Listo" del tablero: quien ya usó el
  sistema los reconoce, quien no, solo ve que el vidrio tiene vida.
- **Brillo del cursor:** una emisión índigo suave inyectada en el shader del vidrio vía
  `onBeforeCompile`: `vec3(.31,.27,.90) · .16 · exp(−1.6·(d/300S)²)` alrededor de la posición de
  mundo del puntero. Entra y sale con el puntero.

---

## El patrón de corte (vivo)

- **Celdas:** cinco celdas en coordenadas normalizadas del panel (x derecha, y abajo).
  - Puntos de borde: arriba .22, .515, .84; abajo .34, .865.
  - Uniones internas: J0 (.385,.72), J1 (.48,.62), J2 (.716,.49).
  - A = TL·tAB·J0·bAD·BL (la principal), B = tAB·tBC·J1·J0, C = tBC·tCE·J2·J1,
    D = J0·J1·J2·bDE·bAD, E = tCE·TR·BR·bDE·J2.
- **Deriva:** cada punto deriva en su propio seno lento (x ±.03; las uniones también y ±.05;
  períodos ≈10–20 s).
- **Empuje del cursor:** los puntos a menos de .6 del puntero se alejan hasta .05, así la celda
  bajo el cursor crece.
- **Reconstrucción:** la geometría se rearma ~45 veces por segundo.
- **Pantallas verticales:** el patrón se transpone para que la celda principal quede arriba.

---

## Contenido impreso sobre el vidrio

- **Imagen de página:** un canvas (DPR ≥1.5) de todo el panel. Cada celda lleva un
  `ShapeGeometry` de su propio contorno justo encima de su cara superior, con UVs mapeadas a su
  posición original en la página. Un casco levantado o volando se lleva su pedazo de texto, y las
  juntas se leen como refracción.

- **Contenido del panel:**
  - **Eyebrow** "GESTIÓN DE LAVADEROS EN TIEMPO REAL": 11·S px, tracking .2em, blanco 38 %, al
    13.5 % del alto.
  - **Titular** "Tu lavadero / bajo control.": Inter 500, tamaño min(7.8 % del ancho del panel,
    20 % del alto), tracking −.045em, interlineado .97, degradado vertical `#dcdce0`→`#bdbdc3`.
  - **Bajada de dos líneas:** "Cada auto, desde que entra hasta que se lo llevan. Tablero en vivo,
    / avisos al cliente y la caja del día, sin planillas." — blanco 55 %.
  - **Pill "Probar gratis"** (116×40·S, radio 6), clara. **Pasa a esmeralda `#059669` al hover**
    (el mismo verde de "Cobrar y entregar" en el tablero).
  - **Link "Ver cómo funciona →"** (se subraya al hover).
  - "© WashCarCBA" abajo a la izquierda y "Córdoba, Argentina" abajo a la derecha, 11·S px al
    34 % de blanco.

- **Barra de nav:** marca cuadrada índigo con las burbujas del ícono + "WashCarCBA"; links
  "Funciones · Precios · Contacto" (blanco 60 %, se aclaran al hover); **"Ingresar"** a la derecha,
  que lleva a `/login`.

- **Capa de texto:** una copia DOM transparente de todo el texto, mapeada sobre el panel inclinado
  con una homografía (`matrix3d` desde las cuatro esquinas proyectadas del panel). El texto es
  seleccionable y los botones y links son áreas clicables de verdad — esto importa para SEO y
  accesibilidad: un buscador tiene que poder leer el titular.

---

## Interacción

- **Inclinación global:** el bloque rota como si lo presionaran en el puntero:
  rotateY = x·7° − 1.2°, rotateX = −y·5.5° + .8°. Suavizado con una exponencial de 0.3 s, y vuelve
  solo cuando el puntero sale de la ventana.
- **Hover:** un raycast toma la pieza bajo el puntero (celdas y nav). Salta (k 170, c 19) hasta
  50·S hacia la cámara (nav 32·S) y se ladea hasta ±.24 rad, con el borde más cercano al puntero
  hundiéndose. Los vecinos no se mueven.

- **Estallido (clic en "Ver cómo funciona →"):**
  - Cada pieza, la nav primero, sale volando en 0.72 s con ease-in cúbico, con un pequeño
    escalonado por pieza.
  - Cada pieza recibe velocidad hacia afuera y hacia abajo, más 420–800·S hacia la cámara,
    gravedad, y 2.0–3.6 rad de giro sobre un eje al azar. El texto impreso viaja con ellas.
  - A partir de 0.28 s entra la **vista de funciones** sobre el video (ahora visible completo, sin
    cascos tapándolo, al 35 % de luminancia), con fundido de 0.4 s. La tipografía escala con el
    ancho del viewport:
    - La columna empieza al 32.4 % W y mide 33.9 % W de ancho. La línea base del título va al
      35.9 % H.
    - **Título** "Todo el lavadero, en cinco cosas.": Inter 650, 1.36 vw, tracking −.022em, blanco.
    - **Cinco párrafos**, .73 vw con interlineado 1.72, blanco 60 %, con el término en negrita
      blanca + raya:
      - **Tablero en vivo** — Tres columnas: en espera, en lavado, listo para entregar. Si un
        empleado mueve un auto, la pantalla del mostrador se actualiza sola.
      - **QR para tus clientes** — El cliente escanea, carga su auto y elige los servicios desde
        el celular. El auto aparece en el tablero sin que nadie lo tipee.
      - **Avisos por WhatsApp** — Cuando el auto queda listo, el cliente recibe un mensaje con el
        monto a pagar. Si falla, se reintenta solo.
      - **Reportes automáticos** — El resumen del día y de la semana te llegan al mail en PDF:
        autos, servicios, efectivo y transferencia.
      - **Cobro y caja** — Efectivo o transferencia, con el historial filtrable por fecha y
        patente. Sabés siempre cuánto entró.
    - Separación entre párrafos: 1.05 vw.

  - El **sliver "← Volver"** es un casco fino de vidrio mojado, el mismo material que las celdas
    con iridescencia .35 y sin brillo de cursor.
    - Contorno en fracciones del viewport: (.147,.243) (.252,.169) (.287,.277) (.151,.258), con
      esquinas redondeadas, extrusión de 11·k y bisel brillante (k = W/1918).
    - Se inclina en 3D: rotateY −.16 (la punta izquierda más lejos) y rotateX .08. Tiene un
      bamboleo lento de reposo (±.03–.04 rad a ≈1 Hz) y se ladea hasta .14 rad hacia el puntero al
      hover.
    - "← Volver" en .66 vw Inter 500, blanco, centrado en (.219 W, .238 H). Pasa a índigo claro
      `#a5b4fc` al hover.
    - Crece desde los .3 s del clic y se achica al volver.

- **Volver:** las funciones se funden en 0.25 s y el sliver se achica. Las piezas vuelven por el
  mismo camino en 0.72 s con ease-out-back (un leve rebote), la nav primero, después 30 ms de
  escalonado.
- **Carga:** la página entra con el mismo vuelo.
- **Movimiento reducido / sin WebGL:** una versión HTML estática con el mismo contenido, el video
  reemplazado por un frame fijo oscurecido, y los cinco puntos como una lista normal. Tiene que
  verse bien, no "rota".

---

## Chequeo de aceptación (1440×960)

- Los cascos de vidrio y la barra de nav se ven gruesos, con filos finos brillantes, y **entre las
  grietas se ve el agua moviéndose**.
- El titular está impreso cruzando los cortes.
- Mover el mouse inclina la placa entera; el casco bajo el cursor se levanta, se ladea, gana
  brillo y se enciende en índigo.
- Las líneas de corte respiran despacio.
- "Ver cómo funciona →" hace estallar todo, con el texto volando sobre los cascos, hacia la vista
  de las cinco funciones. "← Volver" lo rearma.
- "Ingresar" lleva a `/login` y funciona también sin JS.
- El titular y la bajada son texto real seleccionable (no solo pixeles en un canvas).
- **Contenido:** nada de marcas o logos de terceros.

---

## Notas de integración con la app

- **Ruta:** `/landing` en el React Router, fuera de `RequireAuth`. Cuando esté lista, `/` puede
  decidir: visitante anónimo → landing, usuario logueado → tablero.
- **Peso:** three.js son ~600 KB gzip. **No** meterlo en el bundle principal: cargar la landing
  con `React.lazy` o, más simple, servirla como un HTML aparte desde `frontend/public/`. El
  tablero no puede pagar ese costo.
- **Reutilizables que ya existen:** la constante del video (`features/ordenes/video.ts`), la
  paleta (`index.css`), Inter (ya cargada), y el ícono de burbujas (`public/icon-512.png`) para la
  marca cuadrada de la nav.
