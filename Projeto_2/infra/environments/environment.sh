#!/usr/bin/env bash
# Creates, updates and removes the environments of the LMS (ISSUE-14 / #43). Run with no arguments for the usage.
set -euo pipefail
source "$(dirname "$0")/lib.sh"

usage() {
  cat <<'U'
Usage: environment.sh <command> <development|staging|production> [...]
  images                          builds the four images from this checkout as lms-<service>:local (needs JDK 21)
  up <env>                        creates or updates the environment (idempotent)
  deploy <env> <service> <image>  updates one service; goes back to the previous image if it does not get healthy
  rollback <env> <service> <image>  back to <image>, the one before the last update, without the watch of "deploy"
  status <env>                    services, replicas and images
  down <env>                      removes the containers; data and secrets stay
  destroy <env>                   removes everything, data and secrets included. Production needs CONFIRM=lms-production
Images of "up": BOOKS_IMAGE, AUTHNUSERS_IMAGE, READERS_IMAGE, LENDINGS_IMAGE; without them, the image that is running,
or lms-<service>:local in a new environment.
Optional secrets of the first "up" (from Jenkins credentials): LMS_GOOGLE_BOOKS_API_KEY, LMS_API_NINJAS_KEY,
LMS_MAIL_PASSWORD. The passwords and the JWT key pair are generated.
U
  exit 2
}

# ------------------------------------------------------------------------------------------- images
build_images() {
  local services="$ENV_DIR/../../services" s
  for s in lms-books lms-authnusers lms-readers lms-lendings; do
    log "Building $s:local"
    (cd "$services/$s" && ./mvnw -B -q package -DskipTests && docker build -q -t "$s:local" . >/dev/null)
  done
}

# ------------------------------------------------------------------------------------------- secrets
ensure_swarm() {
  [[ "$(docker info --format '{{.Swarm.LocalNodeState}}')" == "active" ]] && return
  log "Initialising Docker Swarm (single manager)"
  docker swarm init >/dev/null 2>&1 || docker swarm init --advertise-addr 127.0.0.1 >/dev/null
}

# create_secret <name>, value in stdin: never in an argument, a file or the log
create_secret() { docker secret create --label "lms.stack=$STACK" "${STACK}_$1" - >/dev/null; }
# tr: the openssl of Git Bash ends its lines with CRLF
random_password() { openssl rand -hex 24 | tr -d '\r\n'; }

# Docker secrets cannot be read back, so the ones that repeat a value (the MongoDB URI, the configuration of the
# broker) are created together with it: all of them or none.
ensure_secrets() {
  local existing missing=() s
  existing="$(docker secret ls --format '{{.Name}}')"
  for s in "${SECRETS[@]}"; do grep -qx "${STACK}_$s" <<< "$existing" || missing+=("$s"); done
  if (( ${#missing[@]} == 0 )); then log "Secrets: the ${#SECRETS[@]} exist"; return; fi
  (( ${#missing[@]} == ${#SECRETS[@]} )) \
    || die "missing secrets: ${missing[*]}. Incomplete set: recreate the environment (destroy, up)"
  # Databases of a previous environment keep the old passwords
  [[ -z "$(docker volume ls -q --filter "label=com.docker.stack.namespace=$STACK")" ]] \
    || die "there are volumes of $STACK but not their secrets: restore the secrets or destroy the environment"

  local db value key
  for db in books users readers lendings; do random_password | create_secret "postgres_${db}_password"; done
  value="$(random_password)"
  printf '%s' "$value" | create_secret mongo_password
  printf 'mongodb://lms:%s@mongo-books:27017/books_query?authSource=admin&serverSelectionTimeoutMS=3000&connectTimeoutMS=1000' "$value" \
    | create_secret mongo_uri
  value="$(random_password)"
  printf '%s' "$value" | create_secret rabbitmq_password
  printf 'default_user = lms\ndefault_pass = %s\n' "$value" | create_secret rabbitmq_conf
  key="$(openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 2>/dev/null | tr -d '\r')"
  printf '%s\n' "$key" | create_secret jwt_private_key
  printf '%s\n' "$key" | openssl pkey -pubout 2>/dev/null | tr -d '\r' | create_secret jwt_public_key
  # Optional: a secret cannot be empty, and Spring removes the final line break
  printf '%s\n' "${LMS_GOOGLE_BOOKS_API_KEY:-}" | create_secret google_books_api_key
  printf '%s\n' "${LMS_API_NINJAS_KEY:-}" | create_secret api_ninjas_key
  printf '%s\n' "${LMS_MAIL_PASSWORD:-}" | create_secret mail_password
  log "Secrets: ${#SECRETS[@]} created"
}

# ------------------------------------------------------------------------------------------- up
image_of() { docker service inspect --format '{{.Spec.TaskTemplate.ContainerSpec.Image}}' "${STACK}_$1" 2>/dev/null || true; }

# choose_image <variable> <swarm-service> <default>: chosen by the caller > running now > default
choose_image() {
  local running
  if [[ -z "${!1:-}" ]]; then
    running="$(image_of "$2")"
    export "$1=${running:-$3}"
  fi
}

# deploy_stack [VARIABLE=value ...]: applies stack.yml with some parameters replaced
deploy_stack() {
  local files=(-c "$(host_path "$ENV_DIR/stack.yml")") resolve=never
  [[ -f "$ENV_DIR/stack.$ENVIRONMENT.yml" ]] && files+=(-c "$(host_path "$ENV_DIR/stack.$ENVIRONMENT.yml")")
  # Images with a registry host are resolved to their digest; local ones have none
  [[ "$BOOKS_IMAGE $AUTHNUSERS_IMAGE $READERS_IMAGE $LENDINGS_IMAGE" == *.*/* ]] && resolve=always
  GATEWAY_FALLBACK_HASH="$(sha256sum < "$ENV_DIR/gateway-fallback.yml" | cut -c1-12)"; export GATEWAY_FALLBACK_HASH
  note_updates
  (
    local assignment; for assignment in "$@"; do export "${assignment?}"; done
    docker stack deploy --detach=true --prune --with-registry-auth --resolve-image "$resolve" "${files[@]}" "$STACK" >/dev/null
  )
}

# First start. The consumers' queues must exist before the seed data is published, and each schema must be created by
# a single replica: lendings first, then one replica of the others with the bootstrap profile.
seed() {
  local none=(BOOKS_COMMAND_REPLICAS=0 BOOKS_QUERY_REPLICAS=0 AUTHNUSERS_REPLICAS=0 READERS_REPLICAS=0)
  log "New environment: databases and broker"
  deploy_stack "${none[@]}" LENDINGS_REPLICAS=0; wait_ready 300 || die "infrastructure not ready"
  log "New environment: schema and queues of lms-lendings"
  deploy_stack "${none[@]}" LENDINGS_REPLICAS=1; wait_ready 300 || die "lms-lendings not ready"
  log "New environment: schemas and seed data of the other services"
  deploy_stack SEED_PROFILE=,bootstrap BOOKS_COMMAND_REPLICAS=1 AUTHNUSERS_REPLICAS=1 READERS_REPLICAS=1 \
    BOOKS_QUERY_REPLICAS=0 LENDINGS_REPLICAS=1; wait_ready 300 || die "seed not ready"
  printf 'seeded %s\n' "$(date -u +%Y-%m-%dT%H:%M:%SZ)" \
    | docker config create --label "lms.stack=$STACK" "${STACK}_seeded" - >/dev/null
}

check_image() {                                            # check_image <swarm-service> <image>
  local running; running="$(image_of "$1")"
  [[ "$running" == "$2" || "$running" == "$2@"* ]] || die "$1 runs $running and not $2"
}

up() {
  local t0; t0="$(now_s)"
  ensure_swarm
  choose_image BOOKS_IMAGE books-command lms-books:local
  choose_image AUTHNUSERS_IMAGE authnusers lms-authnusers:local
  choose_image READERS_IMAGE readers lms-readers:local
  choose_image LENDINGS_IMAGE lendings lms-lendings:local
  ensure_secrets
  is_seeded || seed
  log "Deploying $BOOKS_IMAGE, $AUTHNUSERS_IMAGE, $READERS_IMAGE, $LENDINGS_IMAGE"
  deploy_stack
  wait_ready 1200 || die "environment not ready"
  check_image books-command "$BOOKS_IMAGE"; check_image books-query "$BOOKS_IMAGE"
  check_image authnusers "$AUTHNUSERS_IMAGE"
  check_image readers "$READERS_IMAGE"; check_image lendings "$LENDINGS_IMAGE"
  log "Ready in $(( $(now_s) - t0 )) s: $GATEWAY_URL"
}

# ------------------------------------------------------------------------------------------- deploy
deploy_service() {                                         # deploy_service <service> <image>
  local s previous updated=() resolve=() result targets
  targets="$(swarm_services_of "$1")"
  stack_exists || die "the environment is not up"
  [[ "$2" == *.*/* ]] || resolve=(--no-resolve-image)
  for s in $targets; do
    previous="$(image_of "$s")"
    log "$s: $previous -> $2"
    note_updates
    # The label is what the next "docker stack deploy" compares: without it, going back to an image would be ignored
    docker service update --detach --quiet --with-registry-auth "${resolve[@]}" --image "$2" \
      --label-add "com.docker.stack.image=$2" "${STACK}_$s" >/dev/null
    result=0; wait_ready 1200 || result=$?
    if (( result != 0 )); then
      (( result == 2 )) || docker service rollback --detach --quiet "${STACK}_$s" >/dev/null
      # The parts of a service that were already updated go back too: they are one release
      for s in "${updated[@]}"; do
        log "$s: back to the previous image"
        note_updates; docker service rollback --detach --quiet "${STACK}_$s" >/dev/null
        wait_ready 300 >/dev/null || true
      done
      die "$1 not updated: the previous image stays"
    fi
    updated+=("$s")
  done
  log "$1 updated to $2"
}

# wait_replicas <swarm-service> <timeout-s>. Swarm says "rollback_completed" while the last old replica still drains, and
# counts it (3/2) until it stops, so one look at the number of replicas is not enough.
wait_replicas() {
  local t0 replicas; t0="$(now_s)"
  while true; do
    replicas="$(docker service inspect "${STACK}_$1" --format '{{.Spec.Mode.Replicated.Replicas}}' || true)"
    [[ -z "$replicas" || "$(docker service ls --format '{{.Name}} {{.Replicas}}' --filter "name=${STACK}_$1" \
      | awk -v s="${STACK}_$1" '$1 == s { print $2 }')" != "$replicas/$replicas" ]] || return 0
    (( $(now_s) - t0 < $2 )) || return 1
    sleep 2
  done
}

# rollback_service <service> <image>: for a version that is healthy but answers wrong, which Swarm does not see. The
# image already ran here, so there is no need to watch each replica for UPDATE_SOAK while the bad version serves.
rollback_service() {
  local s previous targets
  targets="$(swarm_services_of "$1")"
  stack_exists || die "the environment is not up"
  for s in $targets; do
    [[ "$(image_of "$s")" != "$2" ]] || continue
    previous="$(docker service inspect \
      --format '{{with .PreviousSpec}}{{.TaskTemplate.ContainerSpec.Image}}{{end}}' "${STACK}_$s")"
    if [[ "$previous" != "$2" ]]; then
      log "$s: the last update did not start from $2, so this is a normal update"
      deploy_service "$1" "$2"; return
    fi
    log "$s: back to $2"
    note_updates
    docker service rollback --detach --quiet "${STACK}_$s" >/dev/null
    wait_ready 600 >/dev/null || true                      # it reports every rollback as an update that was refused
    check_image "$s" "$2"
    wait_replicas "$s" 180 || die "$s went back to $2, but not all its replicas are healthy"
  done
  log "$1 is back to $2"
}

# ------------------------------------------------------------------------------------------- down / destroy
down() {
  # The container of replica-probe.sh is not part of the stack, and the network cannot be removed while it is connected
  docker rm -f "$STACK-probe" >/dev/null 2>&1 || true
  if stack_exists; then docker stack rm "$STACK" >/dev/null; fi
  local t0; t0="$(now_s)"
  until [[ -z "$(docker ps -aq --filter "label=com.docker.stack.namespace=$STACK")" \
        && -z "$(docker network ls -q --filter "label=com.docker.stack.namespace=$STACK")" ]]; do
    if (( $(now_s) - t0 > 60 )); then
      # Swarm can forget containers that never started (after a failure of the engine)
      docker ps -aq --filter "label=com.docker.stack.namespace=$STACK" --filter status=created --filter status=exited \
        --filter status=dead | xargs -r docker rm >/dev/null || true
    fi
    (( $(now_s) - t0 < 180 )) || die "containers or networks of $STACK were not removed"
    sleep 2
  done
  log "Containers and networks removed"
}

destroy() {
  [[ "$ENVIRONMENT" != production || "${CONFIRM:-}" == "$STACK" ]] \
    || die "this deletes the production data; to go on: CONFIRM=$STACK $0 destroy production"
  down
  docker volume ls -q --filter "label=com.docker.stack.namespace=$STACK" | xargs -r docker volume rm >/dev/null
  docker secret ls -q --filter "label=lms.stack=$STACK" | xargs -r docker secret rm >/dev/null
  docker config ls -q --filter "label=lms.stack=$STACK" | xargs -r docker config rm >/dev/null
  log "Volumes and secrets removed"
}

status() {
  stack_exists || { log "not deployed"; return; }
  docker stack services "$STACK" --format 'table {{.Name}}\t{{.Replicas}}\t{{.Image}}\t{{.Ports}}'
}

command="${1:-}"
[[ "$command" == images ]] && { build_images; exit 0; }
(( $# >= 2 )) || usage
load_environment "$2"
case "$command" in
  up | down | destroy | status) "$command" ;;
  deploy) (( $# == 4 )) || usage; deploy_service "$3" "$4" ;;
  rollback) (( $# == 4 )) || usage; rollback_service "$3" "$4" ;;
  *) usage ;;
esac
