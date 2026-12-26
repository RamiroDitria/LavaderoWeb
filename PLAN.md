# Plan de WashCarCBA web

Este repo es la versión web de WashCarCBA: un lavadero de autos (registro de clientes y
vehículos, seguimiento del lavado, cobro, avisos y reportes), pero para **muchos lavaderos**
(multi-tenant), con suscripción mensual, pensada primero para el celular del dueño.

Es un proyecto **aparte** de la app de escritorio (repo `Lavadero-de-autos`, que sigue existiendo
para el lavadero actual, solo con arreglos de errores). Acá no vive nada de esa app: la lógica de
negocio se vuelve a escribir, adaptada a multi-tenant y a Spring Security web, usando el código de
escritorio como **referencia**, no como algo que se copia tal cual.

> Si estás armando esto en la misma máquina donde está `Lavadero-de-autos`, probablemente sea un
> repo hermano (`../Lavadero-de-autos`). Ahí está el dominio del negocio ya resuelto: qué es una
> orden, un cliente, un servicio, cómo se calculan los precios, etc. (`Dominio.dm` y
> `src/main/java/com/lavadero/gestor/`). Convíene abrirlo para mirar cómo está resuelta cada
> funcionalidad antes de escribirla acá.

## Cómo seguir una sesión nueva

Al abrir una sesión nueva en esta carpeta, decile a Claude: **"Leé PLAN.md y seguimos"**. Este
archivo se va actualizando a medida que se completa cada paso (marcando el checkbox y agregando
la fecha), así una sesión nueva sabe exactamente dónde está parado el proyecto.

**Qué archivo es cuál**, para no buscar en el equivocado:

| Archivo | Qué tiene |
|---|---|
| `PLAN.md` (este) | Lo que **ya se hizo**, paso por paso, y las convenciones de estructura. |
| `ESTADO.md` | Lo que **falta**. Arranca con "Lo próximo, en orden" (§0) y sigue con el detalle por tema. Es el que hay que abrir para saber qué sigue. |
| `DOCUMENTACION_TECNICA.md` | La referencia: esquema de base, inventario de la API, convenciones. |
| `PROMPT_LANDING.md` | Cómo está hecha la landing pública. |

**Última actualización:** 25/12/2026.

## Estado actual

- [x] **Paso 1: base del proyecto** (21/12/2026). Ver estructura y decisiones abajo.
- [x] **Paso 2: lavaderos y login** (21/12/2026). Login por usuario y contraseña (no mail, no
  cuenta de Google). Ver "Paso a paso" más abajo.
- [x] **Paso 3: servicios y precios** (21/12/2026). Solo el Dueño gestiona servicios. Ver "Paso a
  paso" más abajo.
- [x] **Paso 4: tablero** (21/12/2026). 3 columnas (en espera/en lavado/listo), contadores del día,
  SSE en vivo y fondo animado de agua con espuma. Ver "Paso a paso" más abajo.
- [x] **Paso 5: historial, sugerencias y usuarios** (21/12/2026). Ver "Paso a paso" más abajo.
- [x] **Paso 6: reportes** (22/12/2026). Vista previa, PDF, mail y automáticos por lavadero.
- [x] **Paso 7: QR propio** (22/12/2026). Formulario público en `/r/<slug>`.
- [x] **Paso 8: WhatsApp** (22/12/2026). Credenciales por lavadero; simula si no están cargadas.
- [x] **Paso 9: vista del dueño en el celular** (22/12/2026). Mobile-first + PWA instalable.
- [x] **Paso 10: importador del escritorio** (22/12/2026). Lee la base H2, con modo simulación.
- [x] **Paso 11: publicarla** (22/12/2026). Docker/compose/nginx y backups listos; **falta
  ejecutar el despliegue** en un servidor real.

**Etapa 1 completa en código.** Lo que falta para que esté 100% operativa (credenciales, QA en
dispositivos reales, despliegue) está detallado en `ESTADO.md`.

### Después de la Etapa 1

Trabajo hecho después de cerrar los 11 pasos. No son pasos nuevos del plan: son la cara pública, la
documentación y el despliegue del frontend.

- [x] **Landing pública "Vidrio mojado"** (23/12/2026). Hero de una pantalla en three.js: la página
  queda quebrada en cascos de vidrio mojado con el contenido impreso encima, y "Ver cómo funciona"
  los hace estallar para revelar las cinco cosas que hace el sistema. HTML autónomo en
  `frontend/public/landing/`, así three.js **no** entra al bundle del tablero. Incluye versión
  estática para `prefers-reduced-motion` o navegadores sin WebGL. Ver `PROMPT_LANDING.md`.
- [x] **Intro de esponja y burbujas antes del login** (23/12/2026). Dibujada en canvas, no es un
  `.mp4`: pesa unos KB en vez de varios MB que habría que bajar antes de poder loguearse, y queda
  nítida en cualquier resolución. Se muestra una vez por sesión del navegador (`sessionStorage`)
  para que un empleado que entra todos los días no la vea en cada login; se saltea con un clic, una
  tecla o el botón "Saltear", y no se muestra con `prefers-reduced-motion`.
- [x] **Documentación técnica** (24/12/2026). `DOCUMENTACION_TECNICA.md`: stack con versiones,
  arquitectura, esquema de base de datos tabla por tabla, estrategia multi-tenant, seguridad,
  inventario de la API, frontend, procesos programados, integraciones, configuración, testing,
  despliegue y convenciones, más las decisiones no obvias (precio congelado por orden, 404 en vez de
  403 para recursos de otro lavadero, el service worker que no cachea `/api`) y las limitaciones
  conocidas (token de WhatsApp en texto plano, sin rate limiting, schedulers y SSE atados a una sola
  instancia).
- [x] **Fondo de agua con espuma** (25/12/2026). Animación generativa en canvas en el tablero, el
  login y la landing, en reemplazo del video de MotionSites (era un preview con marca de agua y el
  plan nunca se activó). Loopea sin corte, pesa unos KB, no arrastra marca de agua de terceros y se
  congela con la pestaña oculta o con `prefers-reduced-motion`. Ya no queda ninguna referencia a
  MotionSites en el código.
- [x] **Frontend en Vercel** (25/12/2026). `frontend/vercel.json` con el rewrite de `/api/:path*`
  hacia el backend en Render y el catch-all al `index.html` para que React Router resuelva las rutas
  del SPA. El `:path*` del destino faltaba en el primer intento y toda la API caía en la raíz del
  backend (401). El Docker/compose/nginx del Paso 11 queda como alternativa de autohospedaje.
- [x] **Gestión de usuarios exclusiva del Dueño** (25/12/2026). El ABM pasa de Dueño/Encargado a
  solo Dueño: quien gestiona usuarios puede darse cualquier permiso, así que un Encargado podría
  crearse un segundo Dueño y quedarse con el lavadero. Suma editar nombre/rol/estado
  (`PUT /api/usuarios/{id}`, que reemplaza al viejo `PUT /{id}/rol` y permite reactivar a alguien
  dado de baja) y cambiar la contraseña de cualquiera (`PUT /api/usuarios/{id}/password`, sin pedir
  la anterior). Migración `V9__password_admin.sql` para la contraseña de `admin`.
  `UsuarioControllerTest` pasa de 4 a 17 tests; suite completa 55/55.

## Decisiones de estructura (fijas antes de seguir)

Para que el código no quede desprolijo a medida que se agregan pasos, estas convenciones se
siguen **desde el paso 2 en adelante**, sin excepción:

### Backend (`backend/`)

- **Paquete por funcionalidad**, no por capa. Cada paquete de negocio (`lavaderos`, `auth`,
  `clientes`, `vehiculos`, `servicios`, `ordenes`, `notificaciones`, `reportes`, `tablero`) tiene
  adentro su `Entity`, `Repository`, `Service`, `Controller`, DTOs y excepciones propias. Es la
  misma idea que ya usa `Lavadero-de-autos` (ver sus paquetes en
  `src/main/java/com/lavadero/gestor/`), sumando un `Controller` por paquete (la versión de
  escritorio no lo necesita porque la UI llama directo al `Service`).
- **Multi-tenant con una sola base.** Toda tabla de negocio tiene columna `lavadero_id`. Un
  `TenantContext` (bean de alcance "request") resuelve el lavadero del usuario autenticado.
  Los repositorios/queries de cada funcionalidad **siempre** filtran por ese lavadero — nunca se
  expone un método que devuelva datos de todos los lavaderos salvo que sea explícitamente para un
  admin de la plataforma (Etapa 2).
  **Cada paquete de negocio nuevo necesita su test de aislamiento**: crear datos para dos
  lavaderos distintos y verificar que uno no ve los del otro. Sin este test, el paso no se da por
  terminado.
- **Login con sesión y cookie** (Spring Security, no JWT). El `UserDetails` carga rol
  (Dueño/Encargado/Empleado) y `lavadero_id`. Replica `requerirRol(...)` de
  `com.lavadero.gestor.auth.AuthService`, pero resolviendo el usuario de la sesión HTTP en vez de
  "el usuario de esta PC" (`SesionActual` desaparece).
- **Controllers devuelven DTOs**, nunca entidades JPA directamente (evita problemas de
  serialización con relaciones lazy y filtra qué se expone).
- **Tests contra Postgres real** (no H2, no Testcontainers). El `docker-compose.yml` ya deja
  armada `lavadero_test` aparte de `lavadero` (ver `db-init/01-test-db.sql`); hay que tener
  `docker compose up -d` corriendo antes de `./mvnw test`.
  *(Se probó Testcontainers en el paso 1 pero el Docker Desktop del entorno donde se armó este
  plan tenía un problema de socket que impedía arrancar contenedores efímeros desde Java. Vale la
  pena reintentarlo en la máquina real más adelante si se vuelve una limitación.)*

### Frontend (`frontend/`)

- **Carpetas por funcionalidad** dentro de `src/features/<nombre>/` (por ejemplo
  `src/features/ordenes/`), cada una con sus componentes, hooks y tipos. Nada de un `components/`
  gigante con todo mezclado.
- **React Router** (`react-router-dom`) para las rutas/pantallas.
- **TanStack Query** (`@tanstack/react-query`) para pedir datos al backend, cachearlos y
  revalidarlos. Evita manejar a mano loading/error en cada pantalla.
- **Un cliente HTTP fino** en `src/lib/api.ts`: una función `api(path, opciones)` que agrega la
  base `/api`, maneja JSON y los errores del backend en un formato consistente. Todo el resto del
  código lo usa, nadie llama `fetch` directo.
- **Tailwind** con clases utilitarias directo en los componentes (ya anda desde el paso 1). Sin
  librería de componentes todavía — si hace falta, se decide puntualmente cuando aparezca la
  necesidad (ej. un selector de fecha para Historial).

## Paso a paso (Etapa 1 — con lo que ya existe en el escritorio)

Cada paso: implementar, probar manualmente con `./dev.sh`, correr `./mvnw test`, y recién ahí
marcarlo. Avisar al terminar cada uno antes de seguir con el próximo (así se revisa en el medio).

- [x] **1. Base del proyecto.** Hecho. `backend/` (Spring Boot 3 + Java 17 + Postgres + Flyway) y
  `frontend/` (React + TS + Vite + Tailwind). `docker-compose.yml` con Postgres (puerto 5433) y
  `lavadero_test` para tests. `dev.sh` levanta todo. `/api/health` responde y el frontend lo
  muestra en pantalla.

- [x] **2. Lavaderos y login.** (21/12/2026)
  - Tabla `lavaderos` (nombre, datos básicos) y `usuarios` (usuario, contraseña hasheada con
    BCrypt, rol, `lavadero_id`). Migración Flyway.
  - Spring Security: login por usuario + contraseña (no mail, no cuenta de Google — es un
    programa interno), sesión con cookie. Logout. Hoy un usuario pertenece a un solo lavadero; un
    mismo dueño con varios lavaderos/sucursales y un usuario con acceso a todos ellos queda para
    más adelante ("varias sucursales", Etapa 3).
  - `TenantContext` que resuelve el lavadero del usuario logueado en cada request.
  - Pantallas de login y logout en el frontend. Un layout base que ya muestre el nombre del
    lavadero y del usuario logueado.
  - **Test de aislamiento obligatorio**: dos lavaderos, cada uno con su usuario, verificar que
    las consultas de uno no traen nada del otro.
  - Referencia en el escritorio: `auth/` (`Usuario`, `RolUsuario`, `AuthService`).
  - Usuario de prueba para desarrollo (`DevDataSeeder`, perfil `!test`): `admin` / `admin123`.

- [x] **3. Servicios y precios.** (21/12/2026)
  - Puerto de `servicios/` (escritorio): `Servicio`, precio por tipo de vehículo
    (`vehiculos/TipoVehiculo`). Nombre único por lavadero (no global, a diferencia del escritorio).
  - Pantalla de ABM de servicios (alta/baja/modificación), con precio por tipo de vehículo. Solo
    el rol **Dueño** puede escribir (en el escritorio podía el Encargado); Encargado y Empleado
    solo listan, para poder asignar servicios a una orden en el Paso 4.
  - Test de aislamiento.

- [x] **4. Tablero.** (21/12/2026)
  - Puerto de `ordenes/` (`OrdenLavado`, `EstadoOrdenLavado`, `MedioPago`) y `vehiculos/`,
    `clientes/`.
  - Es ahora la pantalla de inicio (`/`), reemplaza el placeholder del Paso 1. 3 columnas en vez
    de 4 (en espera → en lavado → listo para entregar); al cobrar, el auto **sale del tablero**
    en vez de mostrarse en una cuarta columna de "cobrado". Alta de auto (cliente + vehículo,
    nuevo o existente), cambio de estado, cobro (efectivo/transferencia) obligatorio al salir de
    "listo" (para no perder el dato de cara a reportes, Paso 6). Sin WhatsApp, sugerencias,
    historial ni ingreso por QR todavía (quedan para sus pasos correspondientes).
  - Contadores arriba: autos ingresados hoy, servicios realizados hoy (= órdenes cobradas hoy).
  - Actualización en vivo con Server-Sent Events: cuando alguien cambia un estado, los demás que
    tienen el tablero abierto lo ven sin refrescar. Verificado a mano con dos pestañas.
  - Fondo animado de agua con espuma de detergente, dibujado en canvas
    (`components/AguaEspuma.tsx`). Reemplazó al video de MotionSites, que era un preview con
    marca de agua: al ser generativo no tiene punto de empalme, pesa unos KB y no depende de
    un servicio externo. Corre a 30 fps y al 70 % de resolución.
  - Cualquier usuario autenticado puede operar el tablero (no solo Dueño, a diferencia del ABM de
    servicios) — es la herramienta de trabajo diario.
  - Test de aislamiento.

- [x] **5. Historial, sugerencias y usuarios.** (21/12/2026)
  - Historial de órdenes filtrable por fecha y patente, solo Dueño/Encargado (igual que el
    escritorio, donde era exclusivo del Encargado).
  - Sugerencias (`SugerenciaOrden`, `TipoSugerencia`, `EstadoSugerencia`): a partir de este paso
    **modificar servicios de una orden y eliminarla** quedan restringidos a Dueño/Encargado; el
    Empleado (que antes podía operar todo el tablero) ahora deja una sugerencia con motivo para
    esas dos acciones, que el Dueño/Encargado aplica o descarta. El resto del tablero (ingreso,
    iniciar, finalizar, cobrar) sigue abierto a los tres roles.
  - ABM de usuarios (alta, roles, baja = desactivar), solo visible para Encargado/Dueño. No se
    puede auto-desactivar ni desactivar al último Dueño activo. *(Desde el 25/12/2026 la gestión de
    usuarios pasó a ser exclusiva del Dueño y suma editar y cambiar contraseñas; ver la matriz de
    permisos en `DOCUMENTACION_TECNICA.md`.)* Se mantienen los 3 roles
    (Dueño/Encargado/Empleado) tal cual estaban, sin renombrar ni sacar ninguno (confirmado con
    el usuario).

- [x] **6. Reportes.** (22/12/2026)
  - Puerto de `reportes/` (`ReporteService`, `ReportePdf`, `ReporteMailer`,
    `ReporteAutomaticoService`): vista previa, descarga en PDF, envío por mail.
  - Reporte diario y semanal automáticos: un `@Scheduled` cada hora recorre los lavaderos cuya
    hora de cierre configurada es la hora actual. Cada lavadero tiene su mail y su horario
    (`config_reportes`); el SMTP es uno solo de la plataforma.
  - Sin carpeta local de PDFs (el escritorio los guardaba en disco): se generan on-demand y se
    adjuntan al mail. Se persiste el registro del envío, no el archivo.

- [x] **7. QR propio.** (22/12/2026)
  - Formulario público en `/r/<slug>`, sin Google Sheets ni Apps Script: el auto cae directo en
    el tablero del lavadero, marcado con `origen = QR`.
  - El QR se genera en el backend (`GET /api/lavadero/qr.png`) listo para imprimir.
  - El cliente elige sus servicios y ve el precio antes de confirmar (en el escritorio el QR
    entraba sin servicios y los cargaba el empleado después).

- [x] **8. WhatsApp.** (22/12/2026)
  - Puerto de `notificaciones/` (`WhatsAppClient`, `NotificacionService`, `ReintentoScheduler`),
    con token y phone-number-id por lavadero en la pantalla de Configuración.
  - Se dispara al pasar una orden a LISTO. Si no hay credenciales, el envío se simula y queda
    registrado; si falla, se reintenta cada 5 minutos sin frenar la orden.
  - El token nunca vuelve al frontend: solo se informa si hay uno cargado.

- [x] **9. Vista del dueño en el celular.** (22/12/2026)
  - Resumen del día en el tablero: facturado, autos ingresados, servicios realizados, efectivo y
    transferencia.
  - En celular la barra lateral se reemplaza por un encabezado + barra inferior de navegación.
  - PWA instalable (manifest + íconos + service worker que cachea el cascarón). El service worker
    **no cachea `/api`** a propósito: mostrar un tablero viejo sería peor que no abrir. Offline
    real sigue siendo Etapa 3.

- [x] **10. Importador de datos del lavadero actual.** (22/12/2026)
  - `POST /api/importador` lee la base H2 del escritorio (solo lectura) y carga clientes,
    vehículos, servicios con precios e historial de órdenes en el lavadero de la sesión.
  - Arranca siempre en **modo simulación**: muestra qué entraría sin escribir nada.
  - Idempotente por clave natural (teléfono / patente / nombre de servicio). No trae usuarios,
    notificaciones ni sugerencias viejas.

- [x] **11. Publicarla.** (22/12/2026) — *artefactos listos, despliegue pendiente de ejecutar*
  - `backend/Dockerfile` (multi-stage, usuario sin privilegios), `frontend/Dockerfile` + nginx
    (SPA, proxy a /api con SSE sin buffer, cache correcto del service worker).
  - `docker-compose.prod.yml`: Postgres sin puerto expuesto, backend, frontend y un contenedor de
    backup que hace `pg_dump` diario con retención de 14 días.
  - `.env.example` con todo lo que hay que completar. Cookie de sesión `Secure` vía `COOKIE_SECURE`.
  - **Falta**: contratar el servidor, apuntar el dominio y poner HTTPS delante. Ver `ESTADO.md`.

## Etapa 2 y 3

Quedan igual que se definieron en el plan original (`PLAN_WEB.md`, en el repo `Lavadero-de-autos`):
alta de lavaderos con suscripción (Mercado Pago), exportar datos, términos de uso, mails
transaccionales, y después diferenciarse (link para el cliente final, turnos, fidelización, caja
por empleado, varias sucursales, aguantar cortes de internet). No hay nada que planificar en
detalle todavía: se retoma cuando la Etapa 1 esté cerrada y validada con el lavadero actual.
