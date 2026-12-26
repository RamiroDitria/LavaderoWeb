> **Versión vieja del plan, guardada tal cual estaba.**
> Copia del `PLAN.md` del 21/12/2026, recuperada del historial local del editor
> el 26/12/2026. Marca los pasos 6 a 11 como pendientes y no incluye la sección
> "Después de la Etapa 1". El estado real del proyecto está en `PLAN.md`.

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

**Última actualización:** 21/12/2026.

## Estado actual

- [x] **Paso 1: base del proyecto** (21/12/2026). Ver estructura y decisiones abajo.
- [x] **Paso 2: lavaderos y login** (21/12/2026). Login por usuario y contraseña (no mail, no
  cuenta de Google). Ver "Paso a paso" más abajo.
- [x] **Paso 3: servicios y precios** (21/12/2026). Solo el Dueño gestiona servicios. Ver "Paso a
  paso" más abajo.
- [x] **Paso 4: tablero** (21/12/2026). 3 columnas (en espera/en lavado/listo), contadores del día,
  SSE en vivo, animación de fondo (MotionSites, preview sin plan pago). Ver "Paso a paso" más abajo.
- [x] **Paso 5: historial, sugerencias y usuarios** (21/12/2026). Ver "Paso a paso" más abajo.
- [ ] Paso 6 en adelante: ver "Paso a paso" más abajo.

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
  - Animación de fondo con MotionSites (`list_backgrounds`, sin plan de Studio ni membresía
    activos): es un video de **preview** público (con marca de agua), no el asset final —
    `get_background_video` devuelve `plan_required` sin plan pago. Si se quiere la versión limpia
    hay que contratar un plan en motionsites.ai y cambiar la URL en `TableroPage.tsx`.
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
    puede auto-desactivar ni desactivar al último Dueño activo. Se mantienen los 3 roles
    (Dueño/Encargado/Empleado) tal cual estaban, sin renombrar ni sacar ninguno (confirmado con
    el usuario).

- [ ] **6. Reportes.**
  - Puerto de `reportes/` (`ReporteService`, `ReportePdf`, `ReporteMailer`,
    `ReporteAutomaticoService`): vista previa, descarga en PDF, envío por mail.
  - Reporte diario y semanal automáticos, con su scheduler, recorriendo **todos los lavaderos**
    (cada uno con su propio horario/mail de configuración, no uno fijo global como en el
    escritorio).

- [ ] **7. QR propio.**
  - Un formulario público por lavadero (`/r/<nombre-del-lavadero>`), sin Google Sheets ni Apps
    Script: el auto cae directo en el tablero del lavadero correspondiente.
  - Reemplaza completamente `sheets/` del escritorio (no se porta esa lógica).

- [ ] **8. WhatsApp.**
  - Puerto de `notificaciones/` (`WhatsAppClient`, `NotificacionService`,
    `ReintentoScheduler`), con la configuración (token, phone-number-id) ahora por lavadero, en
    una pantalla de Configuración en vez de un `application.yml` local.

- [ ] **9. Vista del dueño en el celular.**
  - Resumen del día (autos, facturado, efectivo/transferencia), tablero en vivo y reportes.
  - Pensada primero para pantalla de celular (mobile-first), ya que es lo que va a usar el dueño.
  - PWA instalable (manifest + ícono; service worker simple, sin soporte offline todavía — eso es
    Etapa 3).

- [ ] **10. Importador de datos del lavadero actual.**
  - Script/endpoint que lee la base H2 de `Lavadero-de-autos` y carga clientes, vehículos,
    servicios e historial acá, bajo el lavadero correspondiente.

- [ ] **11. Publicarla.**
  - Servidor (a definir: VPS, Railway, Render, etc.), Postgres con backups automáticos, dominio
    con HTTPS.

## Etapa 2 y 3

Quedan igual que se definieron en el plan original (`PLAN_WEB.md`, en el repo `Lavadero-de-autos`):
alta de lavaderos con suscripción (Mercado Pago), exportar datos, términos de uso, mails
transaccionales, y después diferenciarse (link para el cliente final, turnos, fidelización, caja
por empleado, varias sucursales, aguantar cortes de internet). No hay nada que planificar en
detalle todavía: se retoma cuando la Etapa 1 esté cerrada y validada con el lavadero actual.