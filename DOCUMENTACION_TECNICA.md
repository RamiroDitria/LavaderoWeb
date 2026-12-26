# Documentación técnica — WashCarCBA Web

**Versión:** 1.0.0 · **Última actualización:** 24/12/2026

Sistema web multi-inquilino (*multi-tenant*) para la gestión de lavaderos de autos: seguimiento
del vehículo desde que entra hasta que se lo llevan, cobro, avisos al cliente y reportes.

> **Documentos relacionados**
> - [`README.md`](README.md) — cómo levantar el entorno en 2 minutos.
> - [`PLAN.md`](PLAN.md) — plan de producto y estado de cada paso.
> - [`ESTADO.md`](ESTADO.md) — decisiones de diseño tomadas y qué falta para producción.

---

## Índice

1. [Panorama general](#1-panorama-general)
2. [Stack tecnológico](#2-stack-tecnológico)
3. [Arquitectura](#3-arquitectura)
4. [Base de datos](#4-base-de-datos)
5. [Multi-tenant: cómo se aíslan los datos](#5-multi-tenant-cómo-se-aíslan-los-datos)
6. [Seguridad y autenticación](#6-seguridad-y-autenticación)
7. [API REST](#7-api-rest)
8. [Frontend](#8-frontend)
9. [Procesos en segundo plano](#9-procesos-en-segundo-plano)
10. [Integraciones externas](#10-integraciones-externas)
11. [Dónde vive cada dato](#11-dónde-vive-cada-dato)
12. [Configuración](#12-configuración)
13. [Testing](#13-testing)
14. [Entorno de desarrollo](#14-entorno-de-desarrollo)
15. [Despliegue](#15-despliegue)
16. [Convenciones de código](#16-convenciones-de-código)

---

## 1. Panorama general

### Qué resuelve

Un lavadero recibe autos durante el día. Cada auto pasa por un ciclo —espera, lavado, listo,
cobrado— y el dueño necesita saber cuántos entraron, qué se hizo y cuánto se facturó. El sistema
reemplaza las planillas de papel por un tablero en vivo compartido entre el mostrador, los
empleados y el celular del dueño.

### Capacidades

| Módulo | Qué hace |
|---|---|
| **Tablero** | Tres columnas (en espera → en lavado → listo) actualizadas en vivo entre dispositivos |
| **Servicios** | Catálogo con precio diferenciado por tipo de vehículo (auto / camioneta / moto) |
| **Cobro** | Efectivo o transferencia, con el precio congelado al momento de aplicar el servicio |
| **QR público** | Formulario sin login donde el cliente carga su propio auto |
| **WhatsApp** | Aviso automático al cliente cuando el vehículo queda listo |
| **Reportes** | Resumen por período, PDF descargable y envío diario/semanal por mail |
| **Historial** | Órdenes filtrables por fecha y patente |
| **Usuarios** | Tres roles con permisos diferenciados |
| **Importador** | Migración única desde la app de escritorio (base H2) |

### Dimensiones del proyecto

| | Archivos | Líneas |
|---|---|---|
| Backend (Java) | 95 | ~3.900 |
| Frontend (TS/TSX) | 40 | ~3.800 |
| Migraciones SQL | 8 | — |
| Tests automatizados | 13 clases | 42 tests |

---

## 2. Stack tecnológico

### Backend

| Componente | Versión | Rol |
|---|---|---|
| **Java** | 17 | Lenguaje. **Obligatorio 17**: Lombok no funciona bien con JDK 21+ |
| **Spring Boot** | 3.3.13 | Framework base |
| **Spring Web MVC** | (starter) | API REST y Server-Sent Events |
| **Spring Data JPA** | (starter) | Persistencia (Hibernate 6.5) |
| **Spring Security** | (starter) | Autenticación por sesión, CSRF, control de roles |
| **Spring Validation** | (starter) | Validación declarativa de los request |
| **Spring Mail** | (starter) | Envío de reportes en PDF |
| **PostgreSQL Driver** | (gestionado) | Conexión a la base |
| **Flyway** | (gestionado) | Versionado del esquema |
| **Lombok** | (gestionado) | `@Getter`/`@Setter`/`@RequiredArgsConstructor` |
| **OpenPDF** | 1.3.43 | Generación de reportes PDF |
| **ZXing (javase)** | 3.5.3 | Generación del código QR |
| **H2** | 2.2.224 | **Solo lectura**, para el importador de la app de escritorio |

### Frontend

| Componente | Versión | Rol |
|---|---|---|
| **React** | 19.3 | Librería de UI |
| **TypeScript** | 7.1 | Tipado estático |
| **Vite** | 8.4 | Build y servidor de desarrollo |
| **React Router** | 7.18 | Ruteo |
| **TanStack Query** | 5.108 | Estado del servidor: caché, revalidación, mutaciones |
| **Tailwind CSS** | 4.3 | Estilos utilitarios (configuración CSS-first con `@theme`) |
| **oxlint** | 1.98 | Linter |
| **three.js** | 0.169 | **Solo en la landing**, vía CDN — no entra al bundle de la app |

### Infraestructura

| Componente | Versión | Rol |
|---|---|---|
| **PostgreSQL** | 16 (alpine) | Base de datos única, compartida por todos los lavaderos |
| **Docker / Compose** | — | Postgres en desarrollo; stack completo en producción |
| **nginx** | 1.27 (alpine) | Servidor estático del frontend y proxy inverso hacia el backend |
| **Maven** | 3.9.6 (wrapper) | Build del backend |
| **Node.js** | 18+ | Build del frontend |

### Por qué estas elecciones

- **Sesión con cookie en vez de JWT.** El sistema es un panel interno de uso continuo; una sesión
  del servidor se revoca al instante (dar de baja a un empleado lo expulsa ya) y evita el
  problema de dónde guardar el token en el cliente.
- **Server-Sent Events en vez de WebSocket.** El flujo es unidireccional —el servidor avisa que
  algo cambió—, SSE viaja sobre HTTP normal y reconecta solo. Un WebSocket sería más máquina de
  la necesaria.
- **PostgreSQL con una sola base para todos los lavaderos.** Ver [§5](#5-multi-tenant-cómo-se-aíslan-los-datos).
- **Flyway con migraciones versionadas y `ddl-auto: validate`.** Hibernate nunca modifica el
  esquema: si una entidad no coincide con la tabla, la aplicación **no arranca**. Es deliberado —
  un esquema que cambia solo es una fuente de pérdida de datos silenciosa.
- **TanStack Query en vez de estado global propio.** El 95 % del estado de esta app es estado del
  servidor; una caché con revalidación resuelve el problema mejor que un store manual.

---

## 3. Arquitectura

### Vista general

```
┌─────────────┐   ┌─────────────┐   ┌──────────────┐
│  Mostrador  │   │  Celular    │   │  Cliente     │
│  (tablero)  │   │  del dueño  │   │  (QR)        │
└──────┬──────┘   └──────┬──────┘   └──────┬───────┘
       │ HTTPS           │                 │
       └─────────────────┼─────────────────┘
                         ▼
              ┌─────────────────────┐
              │  nginx              │  estáticos + proxy /api
              └──────────┬──────────┘
                         ▼
              ┌─────────────────────┐      ┌──────────────────┐
              │  Spring Boot        │─────▶│  WhatsApp Cloud  │
              │  (API + SSE)        │      │  SMTP            │
              └──────────┬──────────┘      └──────────────────┘
                         ▼
              ┌─────────────────────┐
              │  PostgreSQL 16      │
              └─────────────────────┘
```

### Organización del backend: paquete por funcionalidad

El código se agrupa **por funcionalidad de negocio, no por capa técnica**. Cada paquete contiene
sus entidades, repositorios, servicios, controller y DTOs. Así, todo lo que hace falta tocar para
cambiar una funcionalidad está en una sola carpeta.

```
com.lavadero.web
├── auth/            Usuarios, login, roles, Spring Security
├── lavaderos/       El inquilino (tenant) y su configuración pública
├── clientes/        Clientes del lavadero
├── vehiculos/       Vehículos y tipos
├── servicios/       Catálogo y precios
├── ordenes/         Órdenes de lavado, tablero, SSE, sugerencias
├── reportes/        Resúmenes, PDF, mail, programación
├── notificaciones/  WhatsApp
├── publico/         Endpoints sin autenticación (QR)
├── importador/      Migración desde la app de escritorio
├── common/          TenantContext, ServiceException, Moneda
└── health/          Health check
```

### Capas dentro de cada paquete

```
Controller  ──▶  Service  ──▶  Repository  ──▶  PostgreSQL
    │               │
    │               └── TenantContext (filtra por lavadero + valida rol)
    └── DTO (record)
```

**Regla sin excepciones: los controllers devuelven DTOs, nunca entidades JPA.** Evita problemas de
serialización con relaciones *lazy* y da control explícito sobre qué se expone — por ejemplo, el
token de WhatsApp nunca sale del backend.

### Flujo de una orden

```
         registrarIngreso()         iniciarLavado()      finalizarLavado()        cobrar()
  (manual o QR) │                         │                     │                    │
                ▼                         ▼                     ▼                    ▼
           EN_ESPERA ───────────────▶ LAVANDO ───────────▶   LISTO ──────▶ COBRADO_RETIRADO
                                                                │                    │
                                                                │                    └─▶ sale del tablero
                                                                └─▶ dispara WhatsApp
```

Las transiciones las valida el propio enum `EstadoOrdenLavado.puedePasarA()`: la regla vive en el
dominio, no en el controller, y por eso no se puede saltear llamando a la API directamente.

---

## 4. Base de datos

### Motor y versionado

- **PostgreSQL 16**, una única base (`lavadero`) para todos los lavaderos.
- **Flyway** gestiona el esquema. Las migraciones están en
  `backend/src/main/resources/db/migration/` y se aplican solas al arrancar.
- Hibernate está en `ddl-auto: validate`: **nunca** modifica tablas.

| Migración | Contenido |
|---|---|
| `V1__inicial.sql` | Vacía (deja el mecanismo de Flyway funcionando) |
| `V2__lavaderos_usuarios.sql` | `lavaderos`, `usuarios` |
| `V3__servicios.sql` | `servicios`, `servicio_precios` |
| `V4__ordenes.sql` | `clientes`, `vehiculos`, `ordenes_lavado`, `orden_lavado_servicios` |
| `V5__sugerencias.sql` | `sugerencias_orden` |
| `V6__reportes.sql` | `config_reportes`, `reportes_enviados` |
| `V7__qr_publico.sql` | Columnas `slug` y `qr_habilitado`; columna `origen` en órdenes |
| `V8__notificaciones.sql` | `config_whatsapp`, `notificaciones` |
| `V9__password_admin.sql` | Cambia la contraseña del usuario `admin` (solo datos, sin esquema) |

> **Las migraciones aplicadas no se editan nunca.** Flyway guarda un checksum de cada una; si
> cambia, la aplicación falla al arrancar. Todo cambio de esquema va en un archivo `V10__...` nuevo.

### Diagrama de entidades

```
                      ┌──────────────┐
                      │  lavaderos   │ ◀── el inquilino: todo cuelga de acá
                      │  id, nombre  │
                      │  slug        │
                      └──────┬───────┘
          ┌──────────────────┼──────────────────┬─────────────────┐
          ▼                  ▼                  ▼                 ▼
    ┌──────────┐      ┌───────────┐      ┌────────────┐   ┌───────────────┐
    │ usuarios │      │ servicios │      │  clientes  │   │ config_*      │
    └──────────┘      └─────┬─────┘      └─────┬──────┘   │ (reportes,    │
                            │                  │          │  whatsapp)    │
                      ┌─────▼──────────┐       ▼          └───────────────┘
                      │servicio_precios│  ┌──────────┐
                      │(por tipo vehíc)│  │vehiculos │
                      └────────────────┘  └────┬─────┘
                                               ▼
                                     ┌──────────────────┐
                                     │  ordenes_lavado  │
                                     └─────────┬────────┘
                              ┌────────────────┼────────────────┐
                              ▼                ▼                ▼
                  ┌───────────────────────┐ ┌──────────────┐ ┌──────────────┐
                  │orden_lavado_servicios │ │sugerencias_  │ │notificaciones│
                  │  (precio congelado)   │ │   orden      │ └──────────────┘
                  └───────────────────────┘ └──────────────┘
```

### Tablas

#### `lavaderos` — el inquilino

| Columna | Tipo | Notas |
|---|---|---|
| `id` | BIGSERIAL PK | |
| `nombre` | VARCHAR(100) NOT NULL | |
| `slug` | VARCHAR(60) NOT NULL UNIQUE | Identificador público para `/r/{slug}` |
| `qr_habilitado` | BOOLEAN NOT NULL | Permite cerrar el formulario público |
| `creado_en` | TIMESTAMP NOT NULL | |

#### `usuarios`

| Columna | Tipo | Notas |
|---|---|---|
| `id` | BIGSERIAL PK | |
| `lavadero_id` | BIGINT NOT NULL FK | |
| `username` | VARCHAR(50) NOT NULL **UNIQUE global** | Login por usuario, no por mail |
| `password_hash` | VARCHAR(100) NOT NULL | **BCrypt** |
| `nombre` | VARCHAR(80) NOT NULL | |
| `rol` | VARCHAR(20) NOT NULL | `DUENO` / `ENCARGADO` / `EMPLEADO` |
| `activo` | BOOLEAN NOT NULL | La baja es lógica; bloquea el login |

#### `servicios` + `servicio_precios`

El precio depende del tipo de vehículo, así que vive en una tabla aparte
(`@ElementCollection` en JPA).

| `servicios` | Tipo | Notas |
|---|---|---|
| `id` | BIGSERIAL PK | |
| `lavadero_id` | BIGINT NOT NULL FK | |
| `nombre` | VARCHAR(40) NOT NULL | **UNIQUE (lavadero_id, nombre)** — único por lavadero |
| `activo` | BOOLEAN NOT NULL | Baja lógica: el historial conserva el servicio |

| `servicio_precios` | Tipo | Notas |
|---|---|---|
| `servicio_id` | BIGINT FK | PK compuesta |
| `tipo_vehiculo` | VARCHAR(20) | `AUTO` / `CAMIONETA` / `MOTO` |
| `precio` | NUMERIC(10,2) | Sin fila = el servicio no aplica a ese tipo |

#### `clientes` y `vehiculos`

| `clientes` | Tipo | Notas |
|---|---|---|
| `id` | BIGSERIAL PK | |
| `lavadero_id` | BIGINT NOT NULL FK | |
| `nombre`, `apellido` | VARCHAR(80) | |
| `telefono` | VARCHAR(20) NOT NULL | Clave natural; se normaliza sin espacios ni guiones |
| `email` | VARCHAR(120) | |

| `vehiculos` | Tipo | Notas |
|---|---|---|
| `id` | BIGSERIAL PK | |
| `lavadero_id` | BIGINT NOT NULL FK | |
| `patente` | VARCHAR(7) NOT NULL | **UNIQUE (lavadero_id, patente)**; normalizada a mayúsculas sin separadores |
| `tipo` | VARCHAR(20) NOT NULL | Determina qué precio se aplica |
| `cliente_id` | BIGINT NOT NULL FK | Un cliente puede tener varios vehículos |

#### `ordenes_lavado` + `orden_lavado_servicios`

| `ordenes_lavado` | Tipo | Notas |
|---|---|---|
| `id` | BIGSERIAL PK | |
| `lavadero_id` | BIGINT NOT NULL FK | |
| `vehiculo_id` | BIGINT NOT NULL FK | |
| `estado` | VARCHAR(20) NOT NULL | `EN_ESPERA` / `LAVANDO` / `LISTO` / `COBRADO_RETIRADO` |
| `origen` | VARCHAR(10) NOT NULL | `MANUAL` / `QR` |
| `fecha_ingreso` | TIMESTAMP NOT NULL | |
| `fecha_inicio`, `fecha_listo`, `fecha_cobro` | TIMESTAMP | Marcan cada transición; alimentan los reportes |
| `medio_pago` | VARCHAR(20) | `EFECTIVO` / `TRANSFERENCIA` |
| `operador_registro`, `encargado_cobro` | VARCHAR(50) | Username, **no FK**: si el empleado se borra, el historial conserva quién fue |

Índice compuesto `(lavadero_id, estado)`: es la consulta del tablero, la más frecuente del sistema.

| `orden_lavado_servicios` | Tipo | Notas |
|---|---|---|
| `id` | BIGSERIAL PK | |
| `orden_id` | BIGINT NOT NULL FK | |
| `servicio_id` | BIGINT NOT NULL FK | |
| `precio_aplicado` | NUMERIC(10,2) NOT NULL | **Precio congelado** |

> **Decisión de diseño importante:** `precio_aplicado` guarda el precio *del momento en que se
> aplicó el servicio*. Si mañana el dueño sube el lavado de $5.000 a $6.000, las órdenes de ayer
> siguen valiendo $5.000. Sin esto, cambiar un precio reescribiría la facturación histórica.

#### `sugerencias_orden`

Un empleado no puede modificar ni eliminar órdenes: deja una sugerencia que el dueño o encargado
aplica o descarta.

| Columna | Tipo | Notas |
|---|---|---|
| `id` | BIGSERIAL PK | |
| `orden_id` | BIGINT NOT NULL FK | **No tiene `lavadero_id`**: se hereda vía la orden |
| `tipo` | VARCHAR(15) | `MODIFICACION` / `ELIMINACION` |
| `motivo` | VARCHAR(500) NOT NULL | |
| `usuario`, `resuelto_por` | VARCHAR(50) | |
| `estado` | VARCHAR(15) | `PENDIENTE` / `APLICADA` / `DESCARTADA` |
| `fecha`, `fecha_resolucion` | TIMESTAMP | |

#### `config_reportes` y `config_whatsapp`

Configuración por lavadero; la PK **es** el `lavadero_id` (relación 1:1).

| `config_reportes` | Tipo | Notas |
|---|---|---|
| `lavadero_id` | BIGINT PK FK | |
| `mail_destino` | VARCHAR(200) | A dónde llegan los reportes |
| `hora_cierre` | INT NOT NULL (0–23) | Hora en la que se genera el reporte diario |
| `diario_habilitado`, `semanal_habilitado` | BOOLEAN | |

| `config_whatsapp` | Tipo | Notas |
|---|---|---|
| `lavadero_id` | BIGINT PK FK | |
| `habilitado` | BOOLEAN NOT NULL | |
| `token` | VARCHAR(500) | Token de Meta. ⚠️ **Hoy en texto plano** — ver [§6](#6-seguridad-y-autenticación) |
| `phone_number_id` | VARCHAR(50) | |
| `plantilla`, `idioma` | VARCHAR | Plantilla aprobada en Meta; por defecto `vehiculo_listo` / `es_AR` |

#### `notificaciones` y `reportes_enviados`

Bitácoras de lo enviado, con el error cuando falla.

| `notificaciones` | Tipo | Notas |
|---|---|---|
| `id` | BIGSERIAL PK | |
| `lavadero_id`, `orden_id` | BIGINT NOT NULL | |
| `telefono`, `nombre_cliente` | VARCHAR | Copiados al crear: si el cliente cambia, el log no miente |
| `estado` | VARCHAR(10) | `PENDIENTE` / `ENVIADA` / `FALLIDA` |
| `monto` | NUMERIC(10,2) | Monto comunicado |
| `intentos` | INT | Tras 5, pasa a `FALLIDA` |
| `ultimo_error` | VARCHAR(500) | |
| `fecha_creacion`, `fecha_envio` | TIMESTAMP | |

| `reportes_enviados` | Tipo | Notas |
|---|---|---|
| `id` | BIGSERIAL PK | |
| `lavadero_id`, `tipo`, `fecha_desde` | — | **UNIQUE** entre los tres: evita duplicar un envío |
| `fecha_hasta`, `fecha_generado` | — | |
| `enviado` | BOOLEAN | |
| `ultimo_error` | VARCHAR(1000) | |

---

## 5. Multi-tenant: cómo se aíslan los datos

### Estrategia: base compartida, discriminador por fila

Todos los lavaderos conviven en la misma base y las mismas tablas. Cada tabla de negocio tiene una
columna `lavadero_id` y **toda** consulta filtra por ella.

**Por qué así y no una base por lavadero:** una migración se aplica una sola vez, el costo de
infraestructura no crece con cada alta, y un lavadero nuevo es un `INSERT`, no un aprovisionamiento.
A cambio, el aislamiento depende de la disciplina del código, no del motor — por eso existe la
regla de tests de la sección siguiente.

### `TenantContext`

Bean de alcance *request* (`@RequestScope`) que resuelve el lavadero del usuario autenticado:

```java
public Long lavaderoId()                   // del UsuarioPrincipal en la sesión
public String username()
public RolUsuario rol()
public void requerirRol(RolUsuario... roles)   // lanza 403 si no cumple
```

Los servicios lo consultan en cada operación. El `lavadero_id` **nunca** llega desde el cliente:
sale siempre de la sesión del servidor, así que un usuario no puede pedir datos de otro lavadero
manipulando la petición.

### Los dos casos sin sesión

`TenantContext` es *request-scoped* y necesita un usuario autenticado. Hay dos lugares donde eso
no existe, y cada uno se resuelve de forma explícita:

1. **Formulario público del QR** — no hay sesión; el lavadero se resuelve por el `slug` de la URL.
2. **Tareas programadas** — corren fuera de toda petición.

Para ambos, los servicios exponen una sobrecarga que **recibe el `lavaderoId` como parámetro**:

```java
registrarIngreso(NuevoIngresoRequest)                              // usa TenantContext
registrarIngreso(Long lavaderoId, String operador, OrigenOrden, …) // explícito
```

### Regla: todo paquete de negocio tiene su test de aislamiento

Cada módulo incluye un test que crea datos para **dos** lavaderos y verifica que uno no ve los del
otro. Sin ese test, la funcionalidad no se considera terminada.

| Test | Verifica |
|---|---|
| `TenantIsolationTest` | Usuarios |
| `ServicioIsolationTest` | Servicios (incluye nombres repetidos entre lavaderos) |
| `OrdenIsolationTest` | Órdenes, tablero y contadores |
| `ReporteIsolationTest` | Resúmenes y facturación |

---

## 6. Seguridad y autenticación

### Autenticación

- **Usuario + contraseña**, sesión del servidor con cookie `JSESSIONID`.
- Contraseñas con **BCrypt** (`BCryptPasswordEncoder`).
- Cookie: `HttpOnly`, `SameSite=Lax`, y `Secure` controlado por `COOKIE_SECURE`
  (**debe ser `true` en producción**).
- `UsuarioPrincipal implements UserDetails` lleva `usuarioId`, `lavaderoId`, `rol` y `activo`.
  Dar de baja a un usuario lo bloquea en el siguiente intento de login.

### CSRF

Habilitado con `CookieCsrfTokenRepository.withHttpOnlyFalse()` y un `CsrfCookieFilter` que fuerza
la emisión de la cookie `XSRF-TOKEN`. El cliente (`lib/api.ts`) la lee y la reenvía como header
`X-XSRF-TOKEN` en todo método que no sea GET/HEAD/OPTIONS.

**Excepción deliberada:** `/api/publico/**` está exento. Es un endpoint sin sesión y sin cookies —
no hay nada que un atacante pueda secuestrar, y el cliente no tendría de dónde obtener el token.

### Matriz de permisos

| Acción | Dueño | Encargado | Empleado |
|---|:---:|:---:|:---:|
| Ver y operar el tablero (ingresar, iniciar, finalizar, cobrar) | ✅ | ✅ | ✅ |
| Ver el catálogo de servicios | ✅ | ✅ | ✅ |
| Crear / editar / dar de baja servicios | ✅ | ❌ | ❌ |
| Modificar los servicios de una orden | ✅ | ✅ | ❌ (sugiere) |
| Eliminar una orden | ✅ | ✅ | ❌ (sugiere) |
| Resolver sugerencias | ✅ | ✅ | ❌ |
| Historial y reportes | ✅ | ✅ | ❌ |
| Gestionar usuarios (alta, edición, contraseñas, baja) | ✅ | ❌ | ❌ |
| Configuración (QR, WhatsApp) | ✅ | ✅ | ❌ |
| Importar datos del escritorio | ✅ | ❌ | ❌ |

Reglas adicionales: un usuario no puede desactivarse a sí mismo ni cambiarse el rol, y no se puede
dejar al lavadero sin ningún Dueño activo.

**Por qué gestionar usuarios es solo del Dueño:** quien puede crear y editar usuarios puede darse a
sí mismo cualquier permiso del sistema. Un Encargado con esa facultad podría crearse un segundo
Dueño y quedarse con el lavadero, así que es una atribución del dueño del negocio y no se delega.

### Rutas públicas

| Ruta | Motivo |
|---|---|
| `/api/health` | Monitoreo |
| `/api/auth/login` | Punto de entrada |
| `/api/publico/**` | Formulario del QR |

Todo lo demás exige autenticación. El `authenticationEntryPoint` devuelve **401 con JSON**, nunca
un redirect a una página de login (esto es una API, no un sitio con formularios).

### Manejo de errores

`ServiceException` lleva un código de negocio y un status HTTP; `GlobalExceptionHandler` lo traduce
a `{ "codigo": "...", "mensaje": "..." }`. El frontend muestra el mensaje tal cual.

| Factory | HTTP | Uso |
|---|---|---|
| `noAutenticado` | 401 | Credenciales inválidas |
| `prohibido` | 403 | Rol insuficiente |
| `noEncontrado` | 404 | Recurso inexistente **o de otro lavadero** |
| `conflicto` | 409 | Duplicado, transición de estado inválida |
| `reglaNegocio` | 422 | Validación de dominio |

> Pedir un recurso de otro lavadero devuelve **404, no 403**: un 403 confirmaría que el recurso
> existe.

### Riesgos conocidos

| Riesgo | Estado | Mitigación pendiente |
|---|---|---|
| Token de WhatsApp en texto plano | ⚠️ Abierto | Cifrar con un `AttributeConverter` + AES |
| Sin rate limiting en `/api/publico/**` ni en login | ⚠️ Abierto | bucket4j o límite en nginx |
| Contraseña inicial por defecto (`admin123`) | ⚠️ Mitigado parcialmente | `ADMIN_PASSWORD` es obligatoria en el compose de producción; el log advierte si se usa la de por defecto |

Detalle completo en [`ESTADO.md` §3.1](ESTADO.md).

---

## 7. API REST

Base: `/api`. Todas las respuestas en JSON salvo el PDF y el PNG del QR.

### Autenticación — `/api/auth`

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| POST | `/login` | Público | Inicia sesión. Body `{username, password}` |
| GET | `/me` | Autenticado | Usuario actual + nombre del lavadero |
| POST | `/logout` | Autenticado | Gestionado por Spring Security |

### Órdenes — `/api/ordenes`

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| GET | `/tablero` | Autenticado | Órdenes en los tres estados activos |
| GET | `/contadores` | Autenticado | Métricas del día (autos, servicios, efectivo, transferencia) |
| GET | `/historial?desde&hasta&patente` | Dueño/Encargado | Historial filtrado |
| POST | `/` | Autenticado | Registra un ingreso |
| POST | `/{id}/iniciar` | Autenticado | EN_ESPERA → LAVANDO |
| POST | `/{id}/finalizar` | Autenticado | LAVANDO → LISTO (**dispara WhatsApp**) |
| POST | `/{id}/cobrar` | Autenticado | LISTO → COBRADO_RETIRADO |
| PUT | `/{id}/servicios` | Dueño/Encargado | Cambia los servicios y recalcula |
| DELETE | `/{id}` | Dueño/Encargado | Elimina la orden y sus avisos |
| POST | `/{id}/sugerencias` | Autenticado | Deja una sugerencia |
| GET | `/sugerencias/pendientes` | Dueño/Encargado | Sugerencias sin resolver |
| POST | `/sugerencias/{id}/descartar` | Dueño/Encargado | Descarta una sugerencia |
| GET | `/eventos` | Autenticado | **SSE**: notifica cambios en el tablero |

### Servicios, usuarios, reportes, configuración

| Método | Ruta | Acceso |
|---|---|---|
| GET / POST / PUT `{id}` / DELETE `{id}` | `/api/servicios` | GET: autenticado · resto: **Dueño** |
| GET / POST / PUT `{id}` / PUT `{id}/password` / DELETE `{id}` | `/api/usuarios` | **Dueño** |
| GET | `/api/reportes/resumen?desde&hasta` | Dueño/Encargado |
| GET | `/api/reportes/pdf?desde&hasta` | Dueño/Encargado (devuelve `application/pdf`) |
| POST | `/api/reportes/enviar?desde&hasta` | Dueño/Encargado |
| GET / PUT | `/api/reportes/config` | Dueño/Encargado |
| GET / PUT | `/api/lavadero` | Dueño/Encargado |
| GET | `/api/lavadero/qr.png?base=` | Dueño/Encargado (devuelve `image/png`) |
| GET | `/api/notificaciones` | Dueño/Encargado (últimos 50 avisos) |
| GET / PUT | `/api/notificaciones/config` | Dueño/Encargado |
| POST | `/api/importador` | **Dueño** |

### Público (sin autenticación) — `/api/publico`

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/lavaderos/{slug}` | Nombre del lavadero + servicios activos con precios |
| POST | `/lavaderos/{slug}/ingresos` | Registra un auto; cae en el tablero con `origen = QR` |

### Tiempo real: Server-Sent Events

`GET /api/ordenes/eventos` mantiene una conexión abierta (`SseEmitter` sin timeout).
`OrdenEventBroadcaster` guarda los emisores en un `ConcurrentHashMap<Long, List<SseEmitter>>`
indexado por lavadero: un evento **solo llega a los clientes de ese lavadero**.

El evento no transporta datos, es solo una señal (`actualizar`); el cliente reacciona invalidando
la caché de TanStack Query y recargando. Así no hay que mantener sincronizada la forma del payload
con la del endpoint.

> **Limitación conocida:** con varias instancias del backend, un emisor registrado en la instancia
> A no recibe eventos originados en la B. Hoy el despliegue es de una sola instancia. Escalar
> horizontalmente exigiría un bus (Redis pub/sub).

---

## 8. Frontend

### Estructura

```
frontend/src/
├── components/
│   ├── Layout.tsx          Sidebar (escritorio) + barra inferior (celular)
│   └── ui/                 Button, Card, Field, Badge, Modal, EmptyState, Skeleton, icons
├── features/
│   ├── auth/               Login, RequireAuth, useAuth, IntroEsponja
│   ├── ordenes/            TableroPage, hooks, SSE
│   ├── servicios/          ABM de servicios
│   ├── historial/          Historial filtrable
│   ├── reportes/           Resumen, PDF, configuración
│   ├── usuarios/           ABM de usuarios
│   ├── sugerencias/        Bandeja de sugerencias
│   ├── configuracion/      QR, WhatsApp, importador
│   └── publico/            Formulario del QR (sin login)
├── lib/
│   ├── api.ts              Cliente HTTP único
│   └── fechas.ts           Formato de fechas y moneda
└── App.tsx                 Rutas
```

### Cliente HTTP

`lib/api.ts` es el **único** lugar donde se llama a `fetch`. Centraliza la base `/api`, el envío de
cookies, el header CSRF y la traducción de errores a `ApiError` (con `codigo` y `mensaje`).

```ts
api<T>(path, opciones)                      // JSON
apiDescargar(path, nombreArchivo)           // blobs (PDF)
```

### Estado del servidor

TanStack Query con claves jerárquicas (`['ordenes','tablero']`, `['reportes','config']`). Las
mutaciones invalidan las claves afectadas, y el hook de SSE invalida `['ordenes']` cuando llega un
evento — por eso el tablero se actualiza solo entre dispositivos.

### Rutas

| Ruta | Acceso | Pantalla |
|---|---|---|
| `/r/:slug` | Público | Formulario del QR |
| `/login` | Público | Ingreso (con intro animada) |
| `/` | Autenticado | Tablero |
| `/servicios` | Autenticado | Catálogo |
| `/historial`, `/reportes`, `/sugerencias`, `/configuracion` | Dueño/Encargado | — |
| `/usuarios` | **Dueño** | ABM de usuarios |

El sidebar oculta lo que el rol no puede usar, pero **el permiso real lo aplica el backend**: la UI
solo evita mostrar acciones que fallarían.

### Diseño

- Tipografía **Inter**; acento **índigo** (`#4f46e5`) sobre base **zinc**.
- Semánticos consistentes: ámbar = en espera, celeste = en lavado, esmeralda = listo/éxito,
  rojo = peligro.
- Componentes compartidos en `components/ui/` — no se repiten estilos sueltos entre pantallas.
- *Skeletons* en vez de textos de carga; estados vacíos con ícono.

### Celular y PWA

- Barra lateral en escritorio; **encabezado + barra inferior** en celular.
- PWA instalable: `manifest.webmanifest` + íconos + service worker.
- **El service worker no cachea `/api`**, deliberadamente: un tablero desactualizado es peor que
  uno que no abre — podría llevar a cobrar dos veces. Solo cachea el *cascarón* (HTML/JS/CSS).

### Landing pública

`frontend/public/landing/index.html` es un HTML autónomo con un hero WebGL (three.js desde CDN).
**No entra al bundle de la aplicación**: three.js pesa ~600 KB y el tablero, que es la herramienta
de uso diario, no tiene por qué pagar ese costo. El bundle principal se mantiene en ~359 KB
(107 KB gzip).

En desarrollo, un middleware de Vite resuelve `/landing`; en producción lo hace una regla de nginx
ubicada **antes** del catch-all del SPA.

---

## 9. Procesos en segundo plano

`@EnableScheduling` está activo en la clase principal. Ambas tareas llevan `@Profile("!test")`
para no interferir con los tests.

### `ReporteScheduler`

```
cron: 0 0 * * * *   (cada hora en punto)
```

Recorre los lavaderos cuya `hora_cierre` coincide con la hora actual y genera el reporte diario; si
además es sábado, también el semanal. **Así cada lavadero tiene su propio horario sin necesitar un
cron por lavadero.** Los errores se registran por lavadero: uno con el mail mal configurado no
interrumpe la corrida de los demás.

### `ReintentoScheduler`

```
fixedDelay: 300000 ms (5 min)
```

Reintenta las notificaciones en estado `PENDIENTE`. Tras 5 intentos pasan a `FALLIDA`.

> **Limitación conocida:** con varias instancias del backend, ambas tareas correrían en paralelo y
> podrían duplicar envíos. Requeriría un *lock* distribuido (ShedLock).

---

## 10. Integraciones externas

### WhatsApp Cloud API (Meta)

- Credenciales **por lavadero** (`config_whatsapp`), cargadas desde la pantalla de Configuración.
- Cliente HTTP nativo de Java (`java.net.http.HttpClient`), sin dependencias extra.
- Envía una plantilla aprobada en Meta con dos parámetros: `{{1}}` nombre, `{{2}}` monto.
- **Sin credenciales, el envío se simula y se registra**: la aplicación funciona completa sin una
  cuenta de Meta.
- Un fallo nunca interrumpe la orden: queda `PENDIENTE` y se reintenta.

### SMTP (reportes por mail)

- **Una sola cuenta para toda la plataforma** (`spring.mail.*`); cada lavadero configura solo el
  mail de destino. Evita pedirle a cada dueño que genere contraseñas de aplicación.
- Sin SMTP configurado, el endpoint responde 422 con un mensaje claro y la descarga del PDF sigue
  funcionando.

### Generación de PDF y QR

- **OpenPDF** arma el reporte: encabezado, totales, desglose por servicio y recaudación. Se genera
  *on demand* y se transmite por HTTP; **no se almacena** — los datos están en la base y el PDF se
  puede regenerar.
- **ZXing** genera el QR (512×512 PNG) apuntando a `{base}/r/{slug}`.

### Importador desde la app de escritorio

Lee la base **H2** de `Lavadero-de-autos` en modo solo lectura (`ACCESS_MODE_DATA=r`) y migra
clientes, vehículos, servicios con precios e historial de órdenes.

- **Modo simulación por defecto**: informa qué entraría sin escribir nada.
- **Idempotente por clave natural** (teléfono, patente, nombre de servicio).
- ⚠️ Las órdenes **no** tienen clave natural: ejecutar la importación real dos veces las duplicaría.
- No migra usuarios (las contraseñas y los roles cambiaron) ni notificaciones/sugerencias viejas.

---

## 11. Dónde vive cada dato

| Dato | Dónde | Formato | Persistencia |
|---|---|---|---|
| Lavaderos, usuarios, clientes, vehículos, servicios, órdenes | PostgreSQL | Tablas relacionales | Permanente |
| Contraseñas | PostgreSQL · `usuarios.password_hash` | Hash **BCrypt** | Permanente, irreversible |
| Precios aplicados | PostgreSQL · `orden_lavado_servicios` | NUMERIC(10,2) **congelado** | Permanente |
| Token de WhatsApp | PostgreSQL · `config_whatsapp.token` | ⚠️ Texto plano | Permanente |
| Sesión de usuario | **Memoria del servidor** + cookie `JSESSIONID` | — | Se pierde al reiniciar |
| Conexiones SSE | **Memoria del servidor** (`ConcurrentHashMap`) | — | Se pierden al reiniciar |
| PDF de reportes | **No se almacenan** | — | Generados on demand |
| Bitácora de avisos y reportes | PostgreSQL · `notificaciones`, `reportes_enviados` | Tablas | Permanente |
| Cascarón del frontend | Caché del navegador (service worker) | — | Hasta el próximo deploy |
| Marca de intro vista | `sessionStorage` del navegador | Clave `washcarcba.intro` | Hasta cerrar la pestaña |
| Backups | Volumen `./backups` del servidor | `.sql.gz` (`pg_dump`) | 14 días de retención |

### Datos personales

El sistema almacena **nombre, apellido, teléfono y (opcional) email** de los clientes del lavadero.
El teléfono es necesario para el aviso por WhatsApp. No se almacenan datos de pago: el medio de
pago se registra como etiqueta (`EFECTIVO` / `TRANSFERENCIA`), nunca números de tarjeta ni cuentas.

### Qué pasa al reiniciar el backend

| Se conserva | Se pierde |
|---|---|
| Todo lo que está en PostgreSQL | Sesiones activas (hay que volver a iniciar sesión) |
| | Conexiones SSE (el navegador reconecta solo) |

---

## 12. Configuración

Toda la configuración sensible entra por **variables de entorno**. El repositorio no contiene
credenciales: `.env` está en `.gitignore` y existe un `.env.example` como plantilla.

| Variable | Por defecto | Descripción |
|---|---|---|
| `DB_HOST` / `DB_PORT` | `localhost` / `5433` | Postgres |
| `DB_NAME` / `DB_USER` / `DB_PASSWORD` | `lavadero` ×3 | Credenciales de la base |
| `SERVER_PORT` | `8080` | Puerto del backend |
| `COOKIE_SECURE` | `false` | **`true` en producción con HTTPS** |
| `SERVER_FORWARD_HEADERS_STRATEGY` | `none` | `framework` detrás de un proxy inverso |
| `ADMIN_USUARIO` / `ADMIN_PASSWORD` | `admin` / `admin123` | Usuario inicial (solo con la base vacía) |
| `LAVADERO_NOMBRE` | `Lavadero Demo` | Nombre del lavadero inicial |
| `SPRING_MAIL_HOST` / `_PORT` / `_USERNAME` / `_PASSWORD` | vacío | SMTP de la plataforma |
| `WHATSAPP_API_URL` | `https://graph.facebook.com/v21.0` | Endpoint de Meta |

Parámetros no sensibles en `application.yml`: `notificaciones.max-intentos` (5) y
`notificaciones.reintento-ms` (300000).

---

## 13. Testing

**42 tests en 13 clases**, todos de integración con Spring Boot y MockMvc.

### Enfoque: Postgres real, no H2 ni mocks

Los tests corren contra una base PostgreSQL real (`lavadero_test`), creada por
`db-init/01-test-db.sql` la primera vez que se levanta el contenedor. **Requiere Docker corriendo.**

La razón: H2 no reproduce el comportamiento de Postgres en constraints, tipos ni SQL específico;
un test verde contra H2 no demuestra que el código funcione en producción.

Cada clase lleva `@Transactional`, así que el rollback deja la base limpia entre tests.

### Cobertura

| Clase | Qué cubre |
|---|---|
| `GestorLavaderoWebApplicationTests` | Contexto y health |
| `AuthControllerTest` | Login, credenciales inválidas, 401 sin sesión, logout |
| `TenantIsolationTest` | **Aislamiento** de usuarios |
| `UsuarioControllerTest` | ABM, autodesactivación, último Dueño, permisos |
| `ServicioControllerTest` | ABM, duplicados (409), precio negativo (422), permisos |
| `ServicioIsolationTest` | **Aislamiento** de servicios |
| `OrdenControllerTest` | Ciclo completo, transición inválida (409), cobro sin medio de pago |
| `OrdenIsolationTest` | **Aislamiento** de órdenes y contadores |
| `OrdenHistorialTest` | Filtros por fecha y patente, permisos |
| `SugerenciaOrdenControllerTest` | Sugerir, aplicar, descartar, repetida (409), permisos |
| `ReporteControllerTest` | Métricas, PDF (`%PDF`), configuración, permisos |
| `ReporteIsolationTest` | **Aislamiento** de reportes |
| `PublicoControllerTest` | QR sin sesión, slug inexistente, QR deshabilitado, servicio ajeno |

```bash
cd backend && ./mvnw test          # requiere Docker levantado
```

### Brechas conocidas

- **Sin tests de frontend.** Todo el testing automatizado es de backend.
- Los schedulers no tienen tests propios (sí los servicios que invocan).
- SSE se verifica a mano con dos pestañas.

---

## 14. Entorno de desarrollo

### Requisitos

| | Versión | Nota |
|---|---|---|
| JDK | **17** | Obligatorio: Lombok falla con 21+ |
| Node.js | 18+ | |
| Docker | — | Para Postgres |

### Arranque

```bash
./dev.sh     # Postgres + backend (8080) + frontend (5173). Ctrl+C corta los tres.
```

O por separado:

```bash
docker compose up -d                                  # Postgres en el puerto 5433
cd backend  && ./mvnw spring-boot:run                 # con JDK 17 activo
cd frontend && npm install && npm run dev
```

El puerto **5433** evita chocar con un Postgres local en el 5432.

### Bases de datos

| Base | Uso |
|---|---|
| `lavadero` | Desarrollo |
| `lavadero_test` | Tests (creada por `db-init/01-test-db.sql`) |

Si se modifica `db-init/`, hay que recrear el contenedor:
`docker compose down -v && docker compose up -d`.

### Usuario inicial

En el primer arranque con la base vacía, `DevDataSeeder` crea un lavadero y un usuario Dueño
(`admin` / `admin123` por defecto). Si la contraseña es la de por defecto, el log emite una
advertencia visible.

---

## 15. Despliegue

### Artefactos

| Archivo | Contenido |
|---|---|
| `backend/Dockerfile` | Build multi-stage; imagen final solo con JRE y usuario sin privilegios |
| `frontend/Dockerfile` | Build con Node + nginx alpine |
| `frontend/nginx.conf` | SPA, proxy `/api`, **SSE sin buffer**, caché correcta del service worker |
| `docker-compose.prod.yml` | Postgres + backend + frontend + backup |
| `.env.example` | Plantilla de variables |

### Topología

```
Internet ──▶ Caddy/nginx (HTTPS) ──▶ frontend:80 (nginx)
                                          │  /api → backend:8080
                                          ▼
                                     PostgreSQL  ← sin puerto expuesto
                                          ▲
                                     backup (pg_dump diario)
```

Postgres **no expone puertos al exterior**: solo lo alcanza el backend por la red interna de Docker.

### Procedimiento

```bash
git clone <repo> && cd LavaderoWeb
cp .env.example .env
nano .env                       # DB_PASSWORD, ADMIN_PASSWORD, SMTP_*
docker compose -f docker-compose.prod.yml up -d --build
```

Después:
1. Apuntar el dominio al servidor.
2. Poner HTTPS delante (Caddy obtiene el certificado solo).
3. `COOKIE_SECURE=true` en el `.env` y volver a levantar.
4. Cambiar la contraseña del admin y cargar los servicios.

### Backups

Un contenedor dedicado ejecuta `pg_dump` diario comprimido en `./backups`, con retención de
14 días.

> ⚠️ **Los backups quedan en el mismo disco del servidor.** Si se pierde el servidor, se pierden
> con él. Copiarlos a almacenamiento externo (S3/R2) es un pendiente abierto —
> [`ESTADO.md` §3.2](ESTADO.md).

### Configuración de nginx relevante

- `proxy_buffering off` y `proxy_read_timeout 1h` en `/api/`: **sin esto el SSE no funciona**,
  porque nginx acumularía los eventos en un buffer en vez de transmitirlos.
- `/assets/` con caché de un año (nombres con hash); `index.html` y `sw.js` con `no-cache`, para
  que un deploy nuevo llegue de inmediato.

---

## 16. Convenciones de código

### Backend

- **Paquete por funcionalidad**, no por capa.
- **Controllers devuelven DTOs** (`record`), nunca entidades JPA.
- **Toda consulta filtra por `lavadero_id`** desde `TenantContext`.
- **Todo paquete de negocio nuevo necesita su test de aislamiento.**
- Errores de dominio con `ServiceException` + código de negocio.
- Nombres de clases, métodos y variables **en español** (el dominio es en español).
- `@Transactional` en los servicios, no en los controllers.

### Frontend

- **Carpeta por funcionalidad** en `src/features/`.
- **Nadie llama `fetch` directo**: todo pasa por `lib/api.ts`.
- Componentes compartidos en `components/ui/`.
- Estado del servidor con TanStack Query; `useState` solo para estado de UI local.

### Base de datos

- Nombres de tablas y columnas en **snake_case y español**.
- Toda tabla de negocio con `lavadero_id` e índice sobre esa columna.
- Las bajas son **lógicas** (`activo = false`) cuando el historial debe conservar la referencia.
- **Las migraciones aplicadas no se editan jamás**: siempre un archivo nuevo.
