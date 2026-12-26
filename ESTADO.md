# Estado de la Etapa 1 — decisiones tomadas y qué falta

**Fecha:** 26/12/2026
**Resumen:** los 11 pasos del `PLAN.md` están implementados, más la cara pública y el deploy
(ver "Después de la Etapa 1" en `PLAN.md`). 57 tests de backend en verde, build de producción del
frontend limpio (372 KB, 111 KB gzip) y el flujo completo verificado a mano en el navegador
(login → QR → tablero → cobro → reporte en PDF). **Ya está desplegada**: frontend en Vercel y
backend en Render (`/api/health` responde 200). Lo que falta para que esté 100% operativa son
credenciales reales (SMTP, WhatsApp), QA en dispositivos y repasar la seguridad del entorno de
Render.

> **Este es el archivo de "qué falta".** El `PLAN.md` cuenta lo que ya se hizo, paso por paso; acá
> están las decisiones que se tomaron en el camino (§1) y todo lo pendiente (§3). Si abrís una
> sesión nueva y querés saber qué sigue, arrancá por la lista de acá abajo.

---

## 0. Lo próximo, en orden

Los números entre paréntesis son los puntos de §3, donde está el detalle de cada uno.

### Ahora — la app está en internet y esto está abierto

1. [ ] **Cargar `COOKIE_SECURE=true` en Render** y redeployar (§3.1 #4). **Verificado el 26/12/2026:
   no está puesta**, así que la cookie de sesión sale sin el flag `Secure`. Es un minuto en el panel
   y es lo único de esta lista que no se puede hacer desde el código. Para comprobarlo después:
   `curl -sI https://lavaderoweb-re04.onrender.com/ | grep -i set-cookie` tiene que mostrar `Secure`
   en `JSESSIONID` y en `XSRF-TOKEN`.
2. [ ] **Ver qué backups hace Render** de la base y cuánto los retiene (§3.2). El `pg_dump` que está
   documentado es del stack de Docker, que hoy no corre: si Render no hace backups en el plan que
   tenés, **no hay ningún backup**.
3. [ ] **Rate limiting** en `/api/publico/**` y `/api/auth/login` (§3.1 #2, ~2 h). Con el QR público
   en internet, hoy cualquiera puede llenar el tablero de autos falsos o probar contraseñas sin
   límite.

### Después — para que el lavadero la pueda usar de verdad

4. [ ] **Cargar las variables de SMTP** y mandar un reporte real por mail (§3.3 #10). Hasta que no
   pase, los reportes automáticos no le llegan a nadie.
5. [ ] **Probarla en un celular** (§3.3 #14 y #15): abrir la URL de Vercel en un teléfono, instalar
   la PWA y hacer el circuito completo (ingreso → lavado → cobro). Es la pantalla de uso diario y
   nunca se vio en un teléfono físico.
6. [ ] **Ver si Render duerme el backend** (§3.3 #16). Si el plan es gratuito, el primer login
   después de un rato puede tardar bastante, y eso lo sufre el empleado todas las mañanas.
7. [ ] **Correr el importador contra la base real** del escritorio, primero en simulación
   (§3.3 #13). Necesita el archivo `.mv.db`.
8. [ ] **WhatsApp real** (§3.3 #11): cuenta de WhatsApp Cloud API con la plantilla `vehiculo_listo`
   aprobada. Mientras tanto la app funciona igual, simulando los envíos.

### Cuando haya aire

9. [ ] **Cifrar el token de WhatsApp** en la base (§3.1 #3, ~2 h). Recién pesa cuando haya tokens
   reales cargados: hoy no hay ninguno.
10. [ ] **Monitoreo** al `/api/health` (§3.2 #8, ~30 min), aunque sea UptimeRobot.
11. [ ] **Nombre e identidad visual** e íconos definitivos de la PWA (§3.4 #18). Hoy dice
    "WashCarCBA" con íconos generados por código.
12. [ ] **Deuda técnica** (§3.5): el SSE no reconecta solo si el backend se reinicia — con Render
    reiniciando deploys, esto se nota más que en un VPS —, no hay tests de frontend y los dos
    schedulers no están testeados.

**Etapa 2** (alta de lavaderos + suscripción de Mercado Pago) y **Etapa 3** (offline, varias
sucursales) no entran en esta lista: son proyectos aparte, no pendientes de la Etapa 1.

---

## 1. Decisiones que tomé sin consultar

Las ordeno por impacto. Para cada una: qué decidí, por qué, y qué habría que hacer si querés lo
contrario.

### 1.1 Reportes

| Decisión | Por qué | Si querés cambiarlo |
|---|---|---|
| **Un solo SMTP para toda la plataforma**, y cada lavadero solo configura a qué mail le llega | Es lo estándar en SaaS: el dueño no tiene que generar contraseñas de aplicación de Gmail. Además no guardamos credenciales de terceros. | Habría que agregar host/usuario/password por lavadero en `config_reportes` y cambiar `ReporteMailer` para construir un `JavaMailSender` por lavadero. |
| **Los PDF no se guardan**: se generan cuando se piden | El escritorio los escribía en una carpeta local; en un servidor eso es estado que hay que respaldar y limpiar. Los datos siguen en la base, así que un reporte viejo se regenera igual. | Agregar una tabla con el `bytea` del PDF, o subirlos a S3/R2. |
| **Se eliminó el "ponerse al día" al arrancar** | Existía porque la app de escritorio podía estar cerrada a la hora del cierre. Un servidor está siempre encendido. | Si el servidor llega a estar caído a la hora de cierre de algún lavadero, ese reporte no se manda. Se podría agregar un chequeo al arranque comparando `reportes_enviados` con los días hábiles. |
| **El scheduler corre cada hora en punto** y procesa los lavaderos cuya hora de cierre coincide | Evita tener un cron por lavadero y escala a cientos de lavaderos sin cambios. | — |
| **La hora de cierre es un entero (0–23)**, no un horario con minutos | Un lavadero cierra "a las 8", no "a las 20:15". Simplifica mucho el scheduler. | Cambiar `hora_cierre` a `TIME` y correr el scheduler cada 15 minutos. |

### 1.2 QR público (Paso 7)

| Decisión | Por qué | Si querés cambiarlo |
|---|---|---|
| **El cliente elige los servicios y ve el precio** antes de confirmar | En el escritorio el auto entraba por QR sin servicios y el empleado los cargaba después. Que el cliente vea lo que va a pagar es mejor experiencia y evita discusiones al retirar. | Permitir `servicioIds` vacío en `PublicoController` y que `iniciarLavado` acepte cargar servicios. |
| **Slug autogenerado** del nombre + sufijo aleatorio (`lavadero-demo-1`), editable desde Configuración | Que un lavadero nuevo tenga link usable desde el minuto cero. El sufijo evita choques entre lavaderos del mismo nombre. | — |
| **CSRF desactivado solo en `/api/publico/**`** | Es un endpoint sin sesión: no hay cookie que robar, así que CSRF no aplica. Y el cliente no tendría de dónde sacar el token. | — |
| **Sin captcha ni rate limiting** | Lo marco como pendiente de seguridad (ver §3.1). | Agregar rate limiting por IP (bucket4j) o un captcha. |

### 1.3 WhatsApp (Paso 8)

| Decisión | Por qué | Si querés cambiarlo |
|---|---|---|
| **Credenciales por lavadero**, cargadas desde Configuración | Lo pedía el `PLAN.md`: cada lavadero tiene su propia cuenta de Meta. | — |
| **Si no hay credenciales, el envío se simula** y queda registrado | La app funciona completa sin cuenta de Meta; se ve en el log y en la tabla de avisos qué se habría mandado. | — |
| **El token nunca vuelve al frontend**: solo se informa `tokenCargado: true/false` | Un token de Meta en una respuesta JSON es un riesgo innecesario. | — |
| **El token se guarda en texto plano en la base** | Lo marco como pendiente de seguridad (ver §3.1). | Cifrarlo con una clave del servidor (`@Converter` de JPA + AES). |
| **El aviso no frena la orden**: si falla, queda pendiente y se reintenta cada 5 min | Que no ande WhatsApp no puede impedir terminar un lavado. | — |

### 1.4 Celular y PWA (Paso 9)

| Decisión | Por qué | Si querés cambiarlo |
|---|---|---|
| **Barra inferior en celular** con Tablero / Reportes / Sugerencias / Más, y barra lateral desde tablet | Es el patrón que cualquiera espera en un teléfono. | — |
| **El service worker NO cachea `/api`** | Mostrar un tablero desactualizado es peor que no abrir: el empleado podría cobrar dos veces o perder un auto. | El soporte offline real está planificado como Etapa 3. |
| **Íconos de la PWA generados por código** (burbujas de jabón sobre índigo) | No había ícono de marca disponible. | Reemplazar `frontend/public/icon-192.png` y `icon-512.png` por los definitivos. |

### 1.5 Importador (Paso 10)

| Decisión | Por qué | Si querés cambiarlo |
|---|---|---|
| **Arranca siempre en modo simulación** | Es una operación destructiva de una sola vez; ver antes qué entra evita sorpresas. | — |
| **Idempotente por clave natural** (teléfono, patente, nombre de servicio) | Correrlo dos veces no duplica clientes ni vehículos. | **Ojo:** las órdenes sí se duplicarían, porque no tienen clave natural. Por eso hay que correr la importación real una sola vez. |
| **No se traen usuarios, notificaciones ni sugerencias viejas** | Las contraseñas del escritorio no sirven acá (distinto esquema de roles) y las notificaciones/sugerencias son operativas, no historial. | — |
| **Lee la base H2 en modo solo lectura** (`ACCESS_MODE_DATA=r`) | No se puede corromper la base del sistema viejo, que sigue en uso. | — |
| **Solo el Dueño puede importar** | Trae historial de facturación completo. | — |

### 1.6 Despliegue (Paso 11)

| Decisión | Por qué | Si querés cambiarlo |
|---|---|---|
| ~~**Docker Compose en un VPS**, no PaaS (Railway/Render)~~ → **revertido el 25/12/2026** | Se decidió así por precio y portabilidad, pero el despliegue real terminó siendo PaaS: frontend en **Vercel**, backend en **Render**. Arrancar sin pagar un VPS ni administrar servidor pesó más. | El `docker-compose.prod.yml` sigue entero y sirve para autohospedar cuando convenga: los `Dockerfile` son los mismos. |
| **El frontend llama a `/api` relativo**, y Vercel lo reescribe al backend en Render | Para el navegador es el mismo origen, así que la cookie de sesión funciona sin `SameSite=None` ni CORS. Ver `frontend/vercel.json`. | — |
| **Postgres sin puerto expuesto** a internet | Solo lo ve el backend por la red interna de Docker. | — |
| **Backup diario con `pg_dump`**, retención 14 días, en un contenedor aparte | Simple y suficiente. | **Importante:** el backup queda en el mismo disco del servidor. Hay que copiarlo afuera (ver §3.2). |
| **La cookie `Secure` se activa por variable** (`COOKIE_SECURE`) | Si se activara siempre, no podrías entrar por HTTP mientras configurás el dominio. | — |

### 1.7 Transversales

- **El usuario inicial (`admin`) ahora se configura por entorno** (`ADMIN_PASSWORD`). Si arranca con
  la contraseña por defecto, el log tira una advertencia grande. En el `docker-compose.prod.yml`
  la variable es obligatoria: el stack no levanta sin ella. Para las bases **que ya existían**, la
  migración `V9__password_admin.sql` (25/12/2026) pisa el hash de `admin` con uno nuevo: en una
  instalación nueva ese `UPDATE` no afecta ninguna fila, porque `DevDataSeeder` crea el usuario
  *después* de las migraciones, y ahí la contraseña sigue saliendo de `ADMIN_PASSWORD`.
- **Se extrajeron helpers compartidos** (`lib/fechas.ts` en el front, `common/Moneda.java` en el
  back) porque el formato de precio y fecha estaba duplicado en 4 pantallas.
- **Patentes normalizadas** (mayúsculas, sin espacios ni guiones) para que `AB 123 CD` y `ab123cd`
  no creen dos vehículos distintos.

### 1.8 Cara pública y documentación (después de la Etapa 1)

| Decisión | Por qué | Si querés cambiarlo |
|---|---|---|
| **La landing es un HTML autónomo** en `frontend/public/landing/`, no una ruta de React | three.js pesa más que toda la app: metido en el bundle del tablero, la pantalla de uso diario cargaría más lento por una página que el empleado nunca ve. | Ver `PROMPT_LANDING.md`. |
| **Las animaciones se dibujan en canvas, no son videos** (intro del login, agua con espuma) | Un `.mp4` de esa duración son varios MB que habría que bajar *antes* de poder loguearse, se ve borroso en pantallas grandes y, si sale de un banco de videos, puede traer marca de agua. Dibujado pesa unos KB y es nítido en cualquier resolución. | — |
| **Todas respetan `prefers-reduced-motion`** y se congelan con la pestaña oculta; la intro del login se muestra una vez por sesión del navegador | Un empleado que entra todos los días no se banca la animación en cada login. | — |
| **La documentación técnica vive aparte**, en `DOCUMENTACION_TECNICA.md` | Este archivo es el estado y lo que falta; aquel es la referencia (esquema de base, API, convenciones). Mezclarlos hacía que ninguno se leyera. | — |

---

## 2. Un bug que encontré y corregí en el camino

El filtro de fechas del Historial usaba `toISOString()`, que calcula en UTC. En Argentina (UTC-3),
después de las 21:00 eso devolvía *mañana*, así que el historial mostraba "sin resultados" para
órdenes cargadas ese mismo día. Está corregido y centralizado en `lib/fechas.ts`.

---

## 3. Qué falta para que funcione a la perfección

### 3.1 Seguridad — ya está en producción, así que esto corre

| # | Qué | Por qué importa | Esfuerzo |
|---|---|---|---|
| 1 | ~~**Cambiar la contraseña de `admin`**~~ | **Resuelto (25/12/2026).** La migración `V9__password_admin.sql` pisa el hash en las bases existentes; en instalaciones nuevas sale de `ADMIN_PASSWORD`. | hecho |
| 2 | **Rate limiting en `/api/publico/**` y `/api/auth/login`** | Hoy cualquiera puede llenar el tablero de autos falsos desde el formulario del QR, o probar contraseñas sin límite. | ~2 h |
| 3 | **Cifrar el token de WhatsApp** en la base | Está en texto plano; si alguien accede a la base, puede mandar mensajes en nombre del lavadero. | ~2 h |
| 4 | **Poner `COOKIE_SECURE=true` en Render** | **Verificado el 26/12/2026: no está.** La raíz del backend devuelve `JSESSIONID=...; Path=/; HttpOnly; SameSite=Lax`, sin `Secure`, así que la cookie de sesión puede viajar en claro. Hay que cargar la variable en Environment, en el panel de Render, y redeployar. Del lado del código ya no falta nada: la cookie `XSRF-TOKEN` tampoco tomaba el flag (lo escribe `SecurityConfig`, no el contenedor) y se corrigió el 26/12/2026, con `CookieSeguraTest` cuidándolo. | 1 min, en el panel |
| 5 | ~~**Revisar permisos de Encargado**~~ | **Resuelto (25/12/2026).** El ABM de usuarios pasó a ser exclusivo del Dueño: quien gestiona usuarios puede darse cualquier permiso, así que un Encargado podría haberse creado un segundo Dueño y quedarse con el lavadero. El Encargado sigue viendo la facturación (eso se dejó a propósito). | hecho |

### 3.2 Operación — para que no se pierdan datos

> **Ojo:** los puntos 6, 7 y 9 describen el contenedor de `pg_dump` y los logs de Docker, que son
> del stack autohospedado (§5) y **hoy no están corriendo**. Con Render, los backups y los logs los
> maneja el proveedor, así que lo que hay que verificar es otra cosa: que el plan de Render incluya
> backups automáticos de Postgres, cada cuánto los hace y cuánto los retiene. La pregunta de fondo
> (punto 7: ¿alguna vez se restauró uno?) sigue valiendo igual.

| # | Qué | Por qué importa | Esfuerzo |
|---|---|---|---|
| 6 | **Copiar los backups fuera del servidor** (S3/R2/Backblaze o `rsync` a otra máquina) | Hoy el `pg_dump` queda en el mismo disco: si se pierde el servidor, se pierde todo. | ~1 h |
| 7 | **Probar una restauración** del backup | Un backup que nunca se restauró no es un backup. | ~30 min |
| 8 | **Monitoreo/alertas** (aunque sea UptimeRobot al `/api/health`) | Si el servidor se cae un sábado, nadie se entera hasta el lunes. | ~30 min |
| 9 | **Rotar/limitar los logs** de Docker | Sin `max-size` los logs llenan el disco con el tiempo. | ~10 min |

### 3.3 Funcionalidad — no probado end-to-end con credenciales reales

| # | Qué | Estado |
|---|---|---|
| 10 | **Envío de mail de reportes** | Implementado y con aviso claro cuando falta SMTP, pero **nunca se mandó un mail real**. Falta cargar `SMTP_*` y probar. |
| 11 | **WhatsApp real** | Implementado contra la API de Meta, pero **solo probado en modo simulado**. Hace falta una cuenta de WhatsApp Cloud API con la plantilla `vehiculo_listo` aprobada (`{{1}}` = nombre, `{{2}}` = monto). |
| 12 | **Reportes automáticos** | El método que genera y manda está testeado, pero **el disparo horario no se vio correr en vivo** (habría que esperar a la hora de cierre o cambiarla temporalmente). |
| 13 | **Importador** | La lógica está completa, pero **no se corrió contra la base real** del escritorio: no tengo el archivo `.mv.db` con datos. Correr primero la simulación. |
| 14 | **PWA instalada** | El manifest y el service worker están, pero **la instalación real en un celular no se probó**. Ya no hay excusa de infraestructura: Vercel sirve HTTPS, así que se puede abrir la URL en un teléfono y probar "Agregar a la pantalla de inicio". |
| 15 | **QA en celular real** | El layout mobile se verificó por estructura, no en un teléfono físico. Con el deploy en Vercel ya se puede hacer desde el celular. |
| 16 | **Backend en Render con plan gratuito** | Si el servicio duerme por inactividad, el primer login después de un rato puede tardar bastante. Hay que ver si pasa en la práctica o si conviene el plan pago. |

### 3.4 Producto — decisiones que te quedan a vos

| # | Qué | Detalle |
|---|---|---|
| 17 | ~~Video de fondo con marca de agua~~ | **Resuelto (25/12/2026).** Se reemplazó por una animación generativa de agua con espuma en canvas (`components/AguaEspuma.tsx` en la app, portada al HTML de la landing). Sin marca de agua, sin dependencia externa, loopea sin corte. |
| 18 | **Nombre e identidad visual** | Hoy dice "WashCarCBA" con íconos genéricos. |
| 19 | **Alta de lavaderos nuevos** | No existe: el primer lavadero lo crea el seeder y no hay pantalla para dar de alta otro. Es explícitamente **Etapa 2** (va con la suscripción de Mercado Pago). |
| 20 | **Un dueño con varias sucursales** | Hoy un usuario pertenece a un solo lavadero. Está anotado como Etapa 3. |

### 3.5 Deuda técnica menor

- **El bundle del frontend es un solo archivo de 372 KB** (111 KB gzip, medido el 26/12/2026). Está
  bien, pero viene creciendo, y cuando moleste conviene partirlo por ruta con `React.lazy`. La
  landing no entra acá: es un HTML aparte con su propio three.js.
- **El SSE no reconecta solo** si el backend se reinicia: hay que recargar la página. `EventSource`
  reconecta solo en caídas de red, pero no si el servidor cierra limpio.
- **Sin tests de frontend.** Todo el testing automatizado es de backend; el front se verificó a
  mano. Si la app va a crecer, conviene al menos tests de los flujos críticos (login, cobro).
- **`ReporteScheduler` y `ReintentoScheduler` no están testeados** (sí los servicios que invocan).
  Con varias instancias del backend correrían en paralelo y duplicarían envíos — hoy es una sola
  instancia, así que no es problema, pero hay que tenerlo en cuenta si se escala horizontalmente.

---

## 4. Cómo está desplegado hoy

- **Frontend:** Vercel, construido desde `frontend/`. El `frontend/vercel.json` tiene dos rewrites:
  `/api/:path*` va al backend en Render, y el catch-all manda todo lo demás al `index.html` para que
  React Router resuelva las rutas del SPA.
- **Backend:** Render, en `https://lavaderoweb-re04.onrender.com` (`/api/health` → 200, la raíz →
  401, que es lo esperado).
- **Base:** Postgres administrado por Render.

> Si el login empieza a fallar con 401 en todas las llamadas, lo primero a mirar es el rewrite: la
> primera versión capturaba `/api/:path*` pero el destino no usaba el `:path*`, así que toda la API
> caía en la raíz del backend (corregido en `e537146`).

## 5. Cómo autohospedarlo (alternativa con Docker)

El stack de Docker sigue entero y es la salida si en algún momento conviene dejar el PaaS.

```bash
# En el servidor, con Docker instalado:
git clone <el repo> && cd LavaderoWeb
cp .env.example .env
nano .env          # completar DB_PASSWORD, ADMIN_PASSWORD y, si hay, SMTP_*
docker compose -f docker-compose.prod.yml up -d --build
```

Después:
1. Apuntar el dominio al IP del servidor.
2. Poner HTTPS delante — lo más simple es Caddy, que saca el certificado solo:
   ```
   lavadero.tudominio.com {
       reverse_proxy localhost:80
   }
   ```
3. Cambiar `COOKIE_SECURE=true` en el `.env` y `docker compose -f docker-compose.prod.yml up -d`.
4. Entrar, cambiar la contraseña del admin, cargar los servicios con sus precios y configurar el
   mail de reportes.
5. Si venís del escritorio: copiar el `.mv.db` al servidor y correr el importador en simulación
   antes de importar de verdad.
