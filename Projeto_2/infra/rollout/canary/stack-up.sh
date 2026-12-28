#!/usr/bin/env bash
# Brings up the canary stack of lms-books with <stable-image> live in the blue slot (2 replicas per CQRS role).
# Idempotent: if the stack already has a live slot it only reports it. RECREATE=1 removes the stack and its
# volumes first (the dataset is seeded again).
#
# Usage: stack-up.sh <stable-image>     env: AUTHN_IMAGE, STABLE_REPLICAS (2), CANARY_STACK (lmscanary),
#                                            CANARY_GATEWAY_PORT (8100), CANARY_TRAEFIK_PORT (8190),
#                                            RESOLVE_IMAGE (never|always), PROBE_ISBN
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
PROBE_ISBN="${PROBE_ISBN:-9780306406157}"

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
  log "Stack $STACK is up: live slot $live, release $(label_of "$(svc query "$live")" lms.release), gateway $GATEWAY_URL"
  exit 0
fi

log "Deploying stack $STACK (slots with 0 replicas)"
BOOKS_BLUE_IMAGE="$STABLE_IMAGE" BOOKS_GREEN_IMAGE="$STABLE_IMAGE" \
  docker stack deploy --detach=true --resolve-image "$RESOLVE" -c "$(host_path "$CANARY_DIR/stack.yml")" "$STACK" >/dev/null

wait_running() {                                           # wait_running <service> <timeout-s>
  local t0; t0="$(now_s)"
  until [[ "$(docker service ls --filter "name=${STACK}_$1" --format '{{.Name}} {{.Replicas}}' \
              | awk -v n="${STACK}_$1" '$1 == n { print $2 }')" == "1/1" ]]; do
    (( $(now_s) - t0 < $2 )) || die "${STACK}_$1 did not start in $2 s"
    sleep 3
  done
}
for s in postgres rabbitmq mongo traefik authnusers; do wait_running "$s" 300; done
log "Infrastructure, gateway and lms-authnusers running"

# One-off seed of the bootstrap dataset (the bootstrap profile recreates the schema, so never in a slot)
log "Seeding the bootstrap dataset of lms-books"
docker rm -f "${STACK}-seed" >/dev/null 2>&1 || true
docker run -d --name "${STACK}-seed" --network "${STACK}_net" \
  -e SPRING_PROFILES_ACTIVE=command,instance1,bootstrap \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/books_1 \
  -e SPRING_RABBITMQ_HOST=rabbitmq -e SERVER_PORT=8080 -e FILE_UPLOAD_DIR=/uploads \
  -v "${STACK}_books_uploads:/uploads" \
  --health-cmd 'wget -qO- http://localhost:8080/actuator/health/readiness | grep -q UP' \
  --health-interval 5s --health-retries 40 "$STABLE_IMAGE" >/dev/null
t0="$(now_s)"
until [[ "$(docker inspect --format '{{.State.Health.Status}}' "${STACK}-seed")" == "healthy" ]]; do
  (( $(now_s) - t0 < 240 )) || { docker logs --tail 40 "${STACK}-seed"; die "the seed did not become ready"; }
  sleep 3
done
docker rm -f "${STACK}-seed" >/dev/null
log "Dataset seeded"

no_resolve=(); [[ "$RESOLVE" == "never" ]] && no_resolve=(--no-resolve-image)
for role in "${ROLES[@]}"; do
  docker service update --detach --quiet "${no_resolve[@]}" --image "$STABLE_IMAGE" \
    --env-add "INFO_LMS_RELEASE=$RELEASE" --label-add "lms.release=$RELEASE" --label-add lms.slot.state=live \
    --replicas "$REPLICAS" "$(svc "$role" blue)" >/dev/null
done
write_dynamic routes.yml < "$CANARY_DIR/routes.yml"
log "Waiting for $REPLICAS replicas per role of the blue slot ($RELEASE)"
wait_slot_ready blue "$REPLICAS" 300 || die "the blue slot did not become ready"
apply_weights blue
log "Blue slot live behind the gateway"

# Probe book of the write check of validate-release.sh
token="$(curl -s -D - -o /dev/null -X POST "$GATEWAY_URL/api/public/login" -H 'Content-Type: application/json' \
  -d "{\"username\":\"${LMS_LIBRARIAN_USER:-maria@gmail.com}\",\"password\":\"${LMS_LIBRARIAN_PASSWORD:-Mariaroberta!123}\"}" \
  | tr -d '\r' | sed -n 's/^[Aa]uthorization: *\(Bearer \)\{0,1\}//p')"
code="$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $token" "$GATEWAY_URL/api/books/$PROBE_ISBN")"
if [[ "$code" == "404" ]]; then
  curl -s -o /dev/null -w '' -X PUT -H "Authorization: Bearer $token" \
    -F 'title=Canary probe (validation of releases)' -F genre=Infantil -F authors=1 \
    -F 'description=Reserved for the write check of the release validation' "$GATEWAY_URL/api/books/$PROBE_ISBN"
fi
t0="$(now_s)"
until [[ "$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $token" \
            "$GATEWAY_URL/api/books/$PROBE_ISBN")" == "200" ]]; do
  (( $(now_s) - t0 < 90 )) || die "the probe book $PROBE_ISBN is not in the catalogue"
  sleep 3
done

log "Validating the live release through the public route"
TARGET_URL="$GATEWAY_URL" "$CANARY_DIR/validate-release.sh" || die "the live release failed the validation"
log "Stack $STACK up: live slot blue, release $RELEASE, gateway $GATEWAY_URL, Traefik $TRAEFIK_API"
