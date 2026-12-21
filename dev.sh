#!/usr/bin/env bash
# Levanta todo el entorno de desarrollo de la web: Postgres (Docker), backend (Spring Boot)
# y frontend (Vite). Ctrl+C corta los tres.
set -euo pipefail
cd "$(dirname "$0")"

JAVA17_HOME="/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home"
if [ ! -d "$JAVA17_HOME" ]; then
  echo "No se encontró el JDK 17 en $JAVA17_HOME. Instalalo con: brew install openjdk@17" >&2
  exit 1
fi

echo "==> Levantando Postgres (Docker)..."
docker compose up -d

echo "==> Esperando a que Postgres esté listo..."
until docker compose exec -T db pg_isready -U lavadero >/dev/null 2>&1; do
  sleep 1
done

pids=()
cleanup() {
  echo "==> Deteniendo backend y frontend..."
  for pid in "${pids[@]}"; do
    kill "$pid" 2>/dev/null || true
  done
}
trap cleanup EXIT INT TERM

echo "==> Levantando backend (Spring Boot, puerto 8080)..."
(cd backend && JAVA_HOME="$JAVA17_HOME" PATH="$JAVA17_HOME/bin:$PATH" ./mvnw -q spring-boot:run) &
pids+=($!)

echo "==> Levantando frontend (Vite, puerto 5173)..."
(cd frontend && npm run dev) &
pids+=($!)

wait
