#!/usr/bin/env bash
# Shared settings of the availability campaign (env-up.sh, run-availability.sh). Sourced, not run.
AVAIL_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
P2="$(cd "$AVAIL_DIR/../.." && pwd)"
export AVAIL_STACK="${AVAIL_STACK:-lmsavail}"
export AVAIL_GATEWAY_PORT="${AVAIL_GATEWAY_PORT:-8110}"
export AVAIL_TRAEFIK_PORT="${AVAIL_TRAEFIK_PORT:-8210}"
GATEWAY_URL="http://localhost:$AVAIL_GATEWAY_PORT"
TRAEFIK_API="http://localhost:$AVAIL_TRAEFIK_PORT"
APPS=(authnusers readers books-command books-query)

log() { printf '[avail] %s %s\n' "$(date -u +%Y-%m-%dT%H:%M:%SZ)" "$*"; }
die() { log "ERROR: $*"; exit 2; }

# Git Bash turns /etc/... arguments into Windows paths: off for docker only, and local files go through host_path
docker() { MSYS_NO_PATHCONV=1 command docker "$@"; }
host_path() { if command -v cygpath >/dev/null 2>&1; then cygpath -m "$1"; else echo "$1"; fi; }

# off = the gateway and the services as they were before the campaign; on = read retry, short dial timeout,
# more frequent health checks and drain
resilience_env() {                                         # resilience_env <on|off>
  case "$1" in
    off) export READ_ATTEMPTS=1 DIAL_TIMEOUT=30s HEALTH_INTERVAL=5s DRAIN_DELAY=0s \
                MONGO_OPTIONS= FALLBACK_ROUTE=false ;;
    on)  export READ_ATTEMPTS=4 DIAL_TIMEOUT=500ms HEALTH_INTERVAL=2s DRAIN_DELAY=10s \
                MONGO_OPTIONS="&connectTimeoutMS=1000" FALLBACK_ROUTE=true ;;
    *) die "RESILIENCE must be on or off" ;;
  esac
  AVAIL_CONFIG="$1|$READ_ATTEMPTS|$DIAL_TIMEOUT|$HEALTH_INTERVAL|$DRAIN_DELAY|$MONGO_OPTIONS|$FALLBACK_ROUTE"
}

servers_up() {                                             # from the published port, or else inside the container
  local path="/api/http/services/$1@swarm"
  { curl -sf --max-time 5 "$TRAEFIK_API$path" \
      || docker exec "$(docker ps -q --filter "label=com.docker.swarm.service.name=${AVAIL_STACK}_traefik" | head -1)" \
           wget -qO- -T 5 "http://localhost:8080$path" 2>/dev/null || true; } | grep -o '":"UP"' | wc -l | tr -d ' '
}

wait_ready() {                                             # wait_ready <replicas> <timeout-s>
  local t0 s ok seen=0; t0="$(date +%s)"
  while true; do
    ok=1
    for s in "${APPS[@]}"; do
      # During an update the old replicas still count as 2/2: the service is not the one that was asked for yet
      case "$(docker service inspect --format '{{if .UpdateStatus}}{{.UpdateStatus.State}}{{end}}' "${AVAIL_STACK}_$s" 2>/dev/null)" in
        updating|rollback_started) ok=0; break ;; esac
      [[ "$(docker service ls --filter "name=${AVAIL_STACK}_$s" --format '{{.Replicas}}' | head -1)" == "$1/$1" \
         && "$(servers_up "$s")" == "$1" ]] || { ok=0; break; }
    done
    # Ready in two checks in a row: Swarm takes a moment to start the update that a deploy asked for
    if (( ok )); then (( ++seen >= 2 )) && return 0; else seen=0; fi
    # A task that Swarm rejects (image not found, bad mount) never gets ready: no point in waiting
    if docker stack ps "$AVAIL_STACK" --filter desired-state=ready --format '{{.CurrentState}} {{.Error}}' 2>/dev/null | grep -i rejected; then
      return 1
    fi
    (( $(date +%s) - t0 < $2 )) || return 1
    sleep 2
  done
}
