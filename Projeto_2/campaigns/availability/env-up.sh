#!/usr/bin/env bash
# Brings up the environment of the availability campaign (stack.yml) and seeds the databases once.
#
# Usage: env-up.sh <lms-books-image>     env: AUTHN_IMAGE, READERS_IMAGE, REPLICAS (2), RESILIENCE (on|off), RECREATE=1
#                                             (removes the stack and its volumes first)
#        env-up.sh down [--volumes]      removes the stack (and its volumes)
# The stack keeps the label lms.avail.config, so run-availability.sh knows whether it has the configuration it needs.
set -euo pipefail
source "$(dirname "$0")/lib.sh"

remove_stack() {                                           # remove_stack [--volumes]
  docker stack rm "$AVAIL_STACK" >/dev/null 2>&1 || true
  until [[ -z "$(docker ps -aq --filter "label=com.docker.stack.namespace=$AVAIL_STACK")" ]]; do sleep 1; done
  until ! docker network inspect "${AVAIL_STACK}_net" >/dev/null 2>&1; do sleep 1; done
  if [[ "${1:-}" == "--volumes" ]]; then
    docker volume ls -q --filter "label=com.docker.stack.namespace=$AVAIL_STACK" | xargs -r docker volume rm >/dev/null
  fi
}

if [[ "${1:-}" == "down" ]]; then remove_stack "${2:-}"; exit 0; fi

export BOOKS_IMAGE="${1:-${BOOKS_IMAGE:-}}"
[[ -n "$BOOKS_IMAGE" ]] || { echo "Usage: $0 <lms-books-image> | down [--volumes]" >&2; exit 2; }
export AUTHN_IMAGE="${AUTHN_IMAGE:-ghcr.io/rafaelbrandao04/lms-authnusers:0.0.1-SNAPSHOT-c0c29b8}"
export READERS_IMAGE="${READERS_IMAGE:-ghcr.io/rafaelbrandao04/lms-readers:0.0.1-SNAPSHOT-c0c29b8}"
REPLICAS="${REPLICAS:-2}"; RESILIENCE="${RESILIENCE:-on}"
resilience_env "$RESILIENCE"

[[ "$(docker info --format '{{.Swarm.LocalNodeState}}')" == "active" ]] || die "Docker Swarm is not active (docker swarm init)"
if [[ "${RECREATE:-0}" == "1" ]]; then log "Removing stack $AVAIL_STACK and its volumes"; remove_stack --volumes; fi

seeded=no
docker volume inspect "${AVAIL_STACK}_postgres_data" >/dev/null 2>&1 && seeded=yes
log "Deploying $AVAIL_STACK: lms-books $BOOKS_IMAGE, resilience $RESILIENCE, $REPLICAS replica(s) per service"
docker stack deploy --detach=true --resolve-image never -c "$(host_path "$AVAIL_DIR/stack.yml")" "$AVAIL_STACK" >/dev/null

wait_infra() {
  local s t0; t0="$(date +%s)"
  for s in postgres rabbitmq mongo traefik; do
    until [[ "$(docker service ls --filter "name=${AVAIL_STACK}_$s" --format '{{.Replicas}}' | head -1)" == "1/1" ]]; do
      (( $(date +%s) - t0 < 180 )) || die "${AVAIL_STACK}_$s did not start"
      sleep 1
    done
  done
}
wait_infra

seed() {                                                   # seed <name> <image> <profiles> <database>
  docker rm -f "${AVAIL_STACK}-seed-$1" >/dev/null 2>&1 || true
  docker run -d --name "${AVAIL_STACK}-seed-$1" --network "${AVAIL_STACK}_net" --network-alias "seed-$1" \
    -e "SPRING_PROFILES_ACTIVE=$3" -e "SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/$4" \
    -e SPRING_RABBITMQ_HOST=rabbitmq -e SERVER_PORT=8080 -e FILE_UPLOAD_DIR=/tmp/uploads \
    -e LMS_AUTHNUSERS_BASE_URL=http://seed-authnusers:8080 \
    --health-cmd 'wget -qO- http://localhost:8080/actuator/health/readiness | grep -q UP' \
    --health-interval 2s --health-retries 90 "$2" >/dev/null
}
seed_done() {                                              # seed_done <name>
  local t0; t0="$(date +%s)"
  until [[ "$(docker inspect --format '{{.State.Health.Status}}' "${AVAIL_STACK}-seed-$1")" == "healthy" ]]; do
    (( $(date +%s) - t0 < 240 )) || { docker logs --tail 40 "${AVAIL_STACK}-seed-$1"; die "the seed of $1 did not end"; }
    sleep 1
  done
}
if [[ "$seeded" == "no" ]]; then
  log "Seeding users_1, books_1 and readers_1"
  seed authnusers "$AUTHN_IMAGE" instance1,bootstrap users_1
  seed books "$BOOKS_IMAGE" command,instance1,bootstrap books_1
  seed_done authnusers
  seed readers "$READERS_IMAGE" instance1,bootstrap readers_1
  seed_done books; seed_done readers
  sleep 3                                                  # lets the outbox relays publish what the seed wrote
  docker rm -f "${AVAIL_STACK}"-seed-{authnusers,books,readers} >/dev/null
fi

scale=(); for s in "${APPS[@]}"; do scale+=("${AVAIL_STACK}_$s=$REPLICAS"); done
docker service scale --detach "${scale[@]}" >/dev/null
wait_ready "$REPLICAS" 150 || { docker service ls --filter "name=$AVAIL_STACK"; die "the services did not become ready"; }
docker service update --detach --quiet --label-add "lms.avail.config=$BOOKS_IMAGE|$REPLICAS|$AVAIL_CONFIG" \
  "${AVAIL_STACK}_mongo" >/dev/null
log "Environment up: gateway $GATEWAY_URL, Traefik $TRAEFIK_API"
