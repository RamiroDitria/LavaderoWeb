# Estado de la Etapa 1 — decisiones tomadas y qué falta

**Fecha:** 22/12/2026
**Resumen:** los 11 pasos del `PLAN.md` están implementados. 42 tests de backend en verde, build
de producción del frontend limpio, y el flujo completo verificado a mano en el navegador
(login → QR → tablero → cobro → reporte en PDF). **Todavía no está en producción**: faltan
credenciales reales, QA en dispositivos y el despliegue en sí. Eso está detallado al final.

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
| **Docker Compose en un VPS**, no PaaS (Railway/Render) | Es lo más barato y portable, y no ata el proyecto a un proveedor. | Los `Dockerfile` sirven igual en cualquier PaaS. |
| **Postgres sin puerto expuesto** a internet | Solo lo ve el backend por la red interna de Docker. | — |
| **Backup diario con `pg_dump`**, retención 14 días, en un contenedor aparte | Simple y suficiente. | **Importante:** el backup queda en el mismo disco del servidor. Hay que copiarlo afuera (ver §3.2). |
| **La cookie `Secure` se activa por variable** (`COOKIE_SECURE`) | Si se activara siempre, no podrías entrar por HTTP mientras configurás el dominio. | — |

### 1.7 Transversales

- **El usuario inicial (`admin`) ahora se configura por entorno** (`ADMIN_PASSWORD`). Si arranca con
  la contraseña por defecto, el log tira una advertencia grande. En el `docker-compose.prod.yml`
  la variable es obligatoria: el stack no levanta sin ella.
- **Se extrajeron helpers compartidos** (`lib/fechas.ts` en el front, `common/Moneda.java` en el
  back) porque el formato de precio y fecha estaba duplicado en 4 pantallas.
- **Patentes normalizadas** (mayúsculas, sin espacios ni guiones) para que `AB 123 CD` y `ab123cd`
  no creen dos vehículos distintos.

---

## 2. Un bug que encontré y corregí en el camino

El filtro de fechas del Historial usaba `toISOString()`, que calcula en UTC. En Argentina (UTC-3),
después de las 21:00 eso devolvía *mañana*, así que el historial mostraba "sin resultados" para
órdenes cargadas ese mismo día. Está corregido y centralizado en `lib/fechas.ts`.

---

## 3. Qué falta para que funcione a la perfección

### 3.1 Seguridad — antes de salir a producción

| # | Qué | Por qué importa | Esfuerzo |
|---|---|---|---|
| 1 | **Cambiar la contraseña de `admin`** y no usar `admin123` | Es la credencial de un usuario Dueño, con acceso a toda la facturación. | 1 min |
| 2 | **Rate limiting en `/api/publico/**` y `/api/auth/login`** | Hoy cualquiera puede llenar el tablero de autos falsos desde el formulario del QR, o probar contraseñas sin límite. | ~2 h |
| 3 | **Cifrar el token de WhatsApp** en la base | Está en texto plano; si alguien accede a la base, puede mandar mensajes en nombre del lavadero. | ~2 h |
| 4 | **Poner `COOKIE_SECURE=true`** una vez que haya HTTPS | Sin esto la cookie de sesión puede viajar en claro. | 1 min |
| 5 | **Revisar permisos de Encargado** | Hoy el Encargado puede crear usuarios Dueño y ver toda la facturación. Puede estar bien, pero conviene decidirlo explícitamente. | decisión |

### 3.2 Operación — para que no se pierdan datos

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
| 14 | **PWA instalada** | El manifest y el service worker están, pero **la instalación real en un celular no se probó** (requiere HTTPS, no anda en `localhost` desde otro dispositivo). |
| 15 | **QA en celular real** | El layout mobile se verificó por estructura, no en un teléfono físico. |

### 3.4 Producto — decisiones que te quedan a vos

| # | Qué | Detalle |
|---|---|---|
| 16 | ~~Video de fondo con marca de agua~~ | **Resuelto (25/12/2026).** Se reemplazó por una animación generativa de agua con espuma en canvas (`components/AguaEspuma.tsx` en la app, portada al HTML de la landing). Sin marca de agua, sin dependencia externa, loopea sin corte. |
| 17 | **Nombre e identidad visual** | Hoy dice "WashCarCBA" con íconos genéricos. |
| 18 | **Alta de lavaderos nuevos** | No existe: el primer lavadero lo crea el seeder y no hay pantalla para dar de alta otro. Es explícitamente **Etapa 2** (va con la suscripción de Mercado Pago). |
| 19 | **Un dueño con varias sucursales** | Hoy un usuario pertenece a un solo lavadero. Está anotado como Etapa 3. |

### 3.5 Deuda técnica menor

- **El bundle del frontend es un solo archivo de 359 KB** (107 KB gzip). Está bien, pero cuando
  crezca conviene partirlo por ruta con `React.lazy`.
- **El SSE no reconecta solo** si el backend se reinicia: hay que recargar la página. `EventSource`
  reconecta solo en caídas de red, pero no si el servidor cierra limpio.
- **Sin tests de frontend.** Todo el testing automatizado es de backend; el front se verificó a
  mano. Si la app va a crecer, conviene al menos tests de los flujos críticos (login, cobro).
- **`ReporteScheduler` y `ReintentoScheduler` no están testeados** (sí los servicios que invocan).
  Con varias instancias del backend correrían en paralelo y duplicarían envíos — hoy es una sola
  instancia, así que no es problema, pero hay que tenerlo en cuenta si se escala horizontalmente.

---

## 4. Cómo desplegarlo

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
