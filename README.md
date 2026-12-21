# WashCarCBA web

App web de WashCarCBA para gestionar un lavadero de autos: registro de clientes y vehículos,
seguimiento del lavado (en espera → lavando → listo → cobrado), cobro, avisos y reportes.
Pensada para muchos lavaderos (multi-tenant), pensada para el celular del dueño.

Backend en `backend/` (Spring Boot 3 + Java 17 + Postgres + Flyway) y frontend en `frontend/`
(React + TypeScript + Vite + Tailwind), instalable como PWA.

## Requisitos

- **JDK 17** (Spring Boot usa Lombok, que no anda bien con JDK 21+). En macOS, instalado vía
  Homebrew en `/opt/homebrew/opt/openjdk@17` (`brew install openjdk@17`).
- **Docker**, para levantar Postgres en desarrollo.
- **Node.js** (18+).

## Levantar todo para desarrollar

```bash
./dev.sh
```

Levanta Postgres (Docker, puerto **5433** — no choca con un Postgres local en 5432), el backend
en `http://localhost:8080` y el frontend en `http://localhost:5173`. Ctrl+C corta los tres.

## Comandos por separado

```bash
# Postgres
docker compose up -d

# Backend (desde backend/, con JDK 17 activo)
./mvnw spring-boot:run
./mvnw test

# Frontend (desde frontend/)
npm install
npm run dev
```

## Bases de datos

El contenedor de Postgres crea dos bases la primera vez (`db-init/01-test-db.sql`):
- `lavadero`: la de desarrollo, usada por `application.yml`.
- `lavadero_test`: la que usan los tests (`application-test.yml`), para no pisar los datos de
  desarrollo. Si cambiás ese script, hay que recrear el contenedor: `docker compose down -v && docker compose up -d`.
