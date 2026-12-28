#!/usr/bin/env bash
# Brings up the environment of the Gradual Release campaign (stack.yml): 2 replicas of lms-authnusers behind Traefik,
# with the database seeded once. Needs an active Docker Swarm (docker swarm init).
#
# Usage: env-up.sh <lms-authnusers-image>     then run-gradual-release.sh with the options it prints
#        env-up.sh down                       removes the stack, its volume and the probe container
#
# Each replica also gets its own port on localhost (9121, 9122), only for the readiness and Prometheus telemetry: the
# gateway chooses a replica on each request, so through it the metrics of the two would be mixed.
set -euo pipefail

DIR="$(cd "$(dirname "$0")" && pwd)"
export GRADUAL_STACK="${GRADUAL_STACK:-lmsgradual}"
export GRADUAL_GATEWAY_PORT="${GRADUAL_GATEWAY_PORT:-8120}"
PROBE_PORT="${GRADUAL_PROBE_PORT:-9120}"
REPLICAS=2
GATEWAY_URL="http://localhost:$GRADUAL_GATEWAY_PORT"

log() { printf '[gradual] %s\n' "$*"; }
die() { log "ERROR: $*" >&2; exit 2; }
# Git Bash turns /etc/... arguments into Windows paths: off for docker only, and local files go through host_path
docker() { MSYS_NO_PATHCONV=1 command docker "$@"; }
host_path() { if command -v cygpath >/dev/null 2>&1; then cygpath -m "$1"; else echo "$1"; fi; }
wait_for() {                                               # wait_for <timeout-s> <description> <command...>
  local limit=$(( SECONDS + $1 )) what="$2"; shift 2
  until "$@" >/dev/null 2>&1; do (( SECONDS < limit )) || die "timeout waiting for $what"; sleep 1; done
}
replicas_are() { [[ "$(docker service ls --filter "name=${GRADUAL_STACK}_$1" --format '{{.Replicas}}')" == "$2/$2" ]]; }
is_healthy() { [[ "$(docker inspect --format '{{.State.Health.Status}}' "$1")" == "healthy" ]]; }
stack_is_gone() { [[ -z "$(docker ps -aq --filter "label=com.docker.stack.namespace=$GRADUAL_STACK")" ]]; }

if [[ "${1:-}" == "down" ]]; then
  docker rm -f "$GRADUAL_STACK-probe" "$GRADUAL_STACK-seed" >/dev/null 2>&1 || true
  docker stack rm "$GRADUAL_STACK" >/dev/null 2>&1 || true
  wait_for 90 "the containers to stop" stack_is_gone
  docker volume rm "${GRADUAL_STACK}_postgres_data" >/dev/null 2>&1 || true
  log "Environment removed"
  exit 0
fi

export AUTHN_IMAGE="${1:-}"
[[ -n "$AUTHN_IMAGE" ]] || { echo "Usage: $0 <lms-authnusers-image> | down" >&2; exit 2; }
[[ "$(docker info --format '{{.Swarm.LocalNodeState}}')" == "active" ]] || die "Docker Swarm is not active (docker swarm init)"
docker volume inspect "${GRADUAL_STACK}_postgres_data" >/dev/null 2>&1 && die "already up: run '$0 down' first"

log "Deploying $GRADUAL_STACK with $AUTHN_IMAGE"
docker stack deploy --detach=true --resolve-image never -c "$(host_path "$DIR/stack.yml")" "$GRADUAL_STACK" >/dev/null
for s in postgres rabbitmq traefik; do wait_for 180 "$s" replicas_are "$s" 1; done

log "Seeding the database"
docker run -d --name "$GRADUAL_STACK-seed" --network "${GRADUAL_STACK}_net" \
  -e SPRING_PROFILES_ACTIVE=instance1,bootstrap -e SERVER_PORT=8080 -e SPRING_RABBITMQ_HOST=rabbitmq \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/users_1 \
  --health-cmd 'wget -qO- http://localhost:8080/actuator/health/readiness | grep -q UP' \
  --health-interval 2s --health-retries 90 "$AUTHN_IMAGE" >/dev/null
wait_for 240 "the seed" is_healthy "$GRADUAL_STACK-seed"
docker rm -f "$GRADUAL_STACK-seed" >/dev/null

log "Starting $REPLICAS replicas"
docker service scale --detach "${GRADUAL_STACK}_authnusers=$REPLICAS" >/dev/null
wait_for 180 "the replicas" replicas_are authnusers "$REPLICAS"

# One entry point per replica, by the address of its container in the stack network
config="http:"$'\n'"  routers:"$'\n'; services="  services:"$'\n'; args=(); ports=(); options=""
for slot in $(seq "$REPLICAS"); do
  id="$(docker ps -q --filter "name=${GRADUAL_STACK}_authnusers.$slot.")"
  ip="$(docker inspect --format "{{(index .NetworkSettings.Networks \"${GRADUAL_STACK}_net\").IPAddress}}" "$id")"
  port=$(( PROBE_PORT + slot ))
  config+="    r$slot: { rule: 'PathPrefix(\`/actuator\`)', entryPoints: [r$slot], service: r$slot }"$'\n'
  services+="    r$slot: { loadBalancer: { servers: [ { url: 'http://$ip:8080' } ] } }"$'\n'
  args+=("--entrypoints.r$slot.address=:$port"); ports+=(-p "127.0.0.1:$port:$port")
  options+=" --service-url http://localhost:$port"
done
# Starts in the default bridge network, because on Docker Desktop a port published from an overlay network only does not
# answer on 127.0.0.1
docker run -d --name "$GRADUAL_STACK-probe" "${ports[@]}" -e "CONFIG=$config$services" \
  --entrypoint sh traefik:v3.6.2 -c 'printf "%s" "$CONFIG" > /routes.yml && exec traefik --providers.file.filename=/routes.yml "$@"' \
  sh "${args[@]}" >/dev/null
docker network connect "${GRADUAL_STACK}_net" "$GRADUAL_STACK-probe"
for slot in $(seq "$REPLICAS"); do
  wait_for 30 "the telemetry of replica $slot" curl -sf --max-time 2 "http://localhost:$(( PROBE_PORT + slot ))/actuator/health/readiness"
done
# 401 = the route exists and a replica answered; Traefik alone would answer 404 or 503
gateway_ready() { [[ "$(curl -s -o /dev/null -w '%{http_code}' "$GATEWAY_URL/api/users/me")" == "401" ]]; }
wait_for 60 "the gateway" gateway_ready

log "Ready. Campaign options: --gateway-url $GATEWAY_URL$options"
