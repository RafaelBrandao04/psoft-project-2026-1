#!/usr/bin/env bash
# Brings up the Blue/Green stack of lms-authnusers (ISSUE-19 / #48) with <stable-image> live in the blue slot
# (2 replicas by default). Idempotent: if a live slot already exists it reports it. RECREATE=1 removes the stack
# and volumes first so the database is seeded from a clean state.
#
# Usage: stack-up.sh <stable-image>     env: STABLE_REPLICAS (2), BG_STACK (lmsbg), BG_GATEWAY_PORT (8130),
#                                            BG_TRAEFIK_PORT (8192), RESOLVE_IMAGE (never|always), RECREATE (0|1)
#        stack-up.sh down               removes the stack (volumes are kept)
set -euo pipefail
source "$(dirname "$0")/lib.sh"

if [[ "${1:-}" == "down" ]]; then
  docker stack rm "$STACK"
  exit 0
fi

STABLE_IMAGE="${1:-${STABLE_IMAGE:-}}"
[[ -n "$STABLE_IMAGE" ]] || { echo "Usage: $0 <stable-image> | down" >&2; exit 2; }
REPLICAS="${STABLE_REPLICAS:-2}"
RELEASE="$(release_of "$STABLE_IMAGE")"
RESOLVE="${RESOLVE_IMAGE:-never}"
VALIDATION_CMD="${VALIDATION_CMD:-$BG_DIR/../../../ci/validation/blue-green-validation.sh}"

if [[ "$(docker info --format '{{.Swarm.LocalNodeState}}')" != "active" ]]; then
  log "Initialising Docker Swarm (single manager)"
  docker swarm init >/dev/null 2>&1 || docker swarm init --advertise-addr 127.0.0.1 >/dev/null
fi

if [[ "${RECREATE:-0}" == "1" ]] && docker stack ls --format '{{.Name}}' | grep -qx "$STACK"; then
  log "RECREATE=1: removing stack $STACK and its volumes"
  docker stack rm "$STACK" >/dev/null
  until [[ -z "$(docker ps -aq --filter "label=com.docker.stack.namespace=$STACK")" ]]; do sleep 2; done
  docker network rm "${STACK}_net" >/dev/null 2>&1 || true
  docker volume ls -q --filter "label=com.docker.stack.namespace=$STACK" | xargs -r docker volume rm >/dev/null
fi

if docker stack ls --format '{{.Name}}' | grep -qx "$STACK" && [[ -n "$(live_slot)" ]]; then
  live="$(live_slot)"
  log "Stack $STACK already up: live slot $live, release $(label_of "$(svc "$live")" lms.release), gateway $GATEWAY_URL"
  exit 0
fi

log "Deploying stack $STACK (blue/green slots at 0 replicas)"
AUTHN_BLUE_IMAGE="$STABLE_IMAGE" AUTHN_GREEN_IMAGE="$STABLE_IMAGE" \
  docker stack deploy --detach=true --resolve-image "$RESOLVE" -c "$(host_path "$BG_DIR/stack.yml")" "$STACK" >/dev/null

wait_running() {                                           # wait_running <service> <timeout-s>
  local t0; t0="$(now_s)"
  until [[ "$(docker service ls --filter "name=${STACK}_$1" --format '{{.Name}} {{.Replicas}}' \
              | awk -v n="${STACK}_$1" '$1 == n { print $2 }')" == "1/1" ]]; do
    (( $(now_s) - t0 < $2 )) || die "${STACK}_$1 did not start in $2 s"
    sleep 2
  done
}
for s in postgres rabbitmq traefik; do wait_running "$s" 240; done
log "Infrastructure (PostgreSQL, RabbitMQ, Traefik) running"

# One-off seed of users_1 (the bootstrap profile uses ddl-auto=create, so it must never run inside a live slot)
log "Seeding users_1 bootstrap dataset (one-off container)"
docker rm -f "${STACK}-seed" >/dev/null 2>&1 || true
docker run -d --name "${STACK}-seed" --network "${STACK}_net" \
  -e SERVER_PORT=8080 \
  -e SPRING_PROFILES_ACTIVE=instance1,bootstrap \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/users_1 \
  -e SPRING_DATASOURCE_USERNAME=postgres \
  -e SPRING_DATASOURCE_PASSWORD=password \
  -e SPRING_RABBITMQ_HOST=rabbitmq \
  -e JAVA_TOOL_OPTIONS="${BG_JAVA_OPTIONS:--Xmx256m -XX:+UseSerialGC -XX:TieredStopAtLevel=1}" \
  --health-cmd 'wget -qO- -T 3 http://localhost:8080/actuator/health/readiness | grep -q UP' \
  --health-interval 5s --health-retries 40 "$STABLE_IMAGE" >/dev/null

t0="$(now_s)"
until [[ "$(docker inspect --format '{{.State.Health.Status}}' "${STACK}-seed")" == "healthy" ]]; do
  (( $(now_s) - t0 < 240 )) || { docker logs --tail 40 "${STACK}-seed"; docker rm -f "${STACK}-seed" >/dev/null 2>&1 || true; die "seed container did not become healthy"; }
  sleep 3
done
docker rm -f "${STACK}-seed" >/dev/null
log "users_1 seeded (maria@gmail.com LIBRARIAN, manuel@gmail.com READER)"

no_resolve=()
[[ "$RESOLVE" == "never" ]] && no_resolve=(--no-resolve-image)
docker service update --detach --quiet "${no_resolve[@]}" --image "$STABLE_IMAGE" \
  --env-add "INFO_LMS_RELEASE=$RELEASE" \
  --label-add "lms.release=$RELEASE" \
  --label-add lms.slot.state=live \
  --label-add "lms.extra.env=" \
  --replicas "$REPLICAS" "$(svc blue)" >/dev/null

write_dynamic routes.yml < "$BG_DIR/routes.yml"
log "Waiting for $REPLICAS healthy replicas in blue slot ($RELEASE)"
wait_slot_ready blue "$REPLICAS" 300 || die "blue slot did not become ready"
apply_active_slot blue
log "Blue slot live behind Traefik ($GATEWAY_URL)"

log "Validating live blue slot via post-deploy suite (#46)"
TARGET_URL="$GATEWAY_URL" SLOT_HEADER="$SLOT_HEADER_NAME: blue" EXPECTED_RELEASE="$RELEASE" \
  "$VALIDATION_CMD" || die "live blue slot failed post-deploy validation"

log "Stack $STACK ready: live=blue release=$RELEASE replicas=$REPLICAS gateway=$GATEWAY_URL traefik=$TRAEFIK_API"
