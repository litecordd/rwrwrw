#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
ENV_FILE="$ROOT/REALLYWORLD.env"
ACTION=${1:-start}
command -v docker >/dev/null 2>&1 || { echo 'Install and start Docker Desktop (or Docker Engine with Compose v2).' >&2; exit 1; }
docker info >/dev/null 2>&1 || { echo 'Docker is not ready.' >&2; exit 1; }
docker compose version >/dev/null 2>&1 || { echo 'Docker Compose v2 is required.' >&2; exit 1; }
MCDEV_UID=$(id -u)
MCDEV_GID=$(id -g)
MCDEV_PROJECT_KEY=$(printf '%s' "$ROOT" | cksum | awk '{print $1}')
HEAP=$(sed -n 's/^MEMORY_MB=//p' "$ENV_FILE" | tr -d '\r')
case "$HEAP" in ''|*[!0-9]*) echo 'Invalid MEMORY_MB in REALLYWORLD.env.' >&2; exit 1;; esac
MCDEV_DOCKER_MEMORY=$((HEAP + 2048))m
export MCDEV_UID MCDEV_GID MCDEV_PROJECT_KEY MCDEV_DOCKER_MEMORY
case "$ACTION" in
 start)
  tr -d '\r' < "$ENV_FILE" | grep -qx 'ACCEPT_EULA=true' || { echo 'Read https://www.minecraft.net/eula and set ACCEPT_EULA=true in REALLYWORLD.env if you agree.' >&2; exit 1; }
  exec docker compose --project-directory "$ROOT" --env-file "$ENV_FILE" -f "$ROOT/.mcdev-compose.yml" up --build --abort-on-container-exit --exit-code-from server ;;
 stop) exec docker compose --project-directory "$ROOT" --env-file "$ENV_FILE" -f "$ROOT/.mcdev-compose.yml" stop --timeout 180 ;;
 *) echo 'Use start or stop.' >&2; exit 2 ;;
esac
