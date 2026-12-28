#!/usr/bin/env bash
# Shared functions of environment.sh and verify.sh. Sourced, not run. Same scripts in Git Bash and on Linux;
# DOCKER_HOST or the Docker context select the Swarm manager (local by default).

ENV_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
APP_SERVICES=(lendings books-command books-query authnusers readers)
SECRETS=(postgres_books_password postgres_users_password postgres_readers_password postgres_lendings_password
         mongo_password mongo_uri rabbitmq_password rabbitmq_conf jwt_private_key jwt_public_key
         google_books_api_key api_ninjas_key mail_password)

log() { printf '[%s] %s %s\n' "${STACK:-environment}" "$(date -u +%H:%M:%SZ)" "$*"; }
die() { log "ERROR: $*" >&2; exit 1; }
now_s() { date +%s; }
# Git Bash would turn /run/... arguments into Windows paths
docker() { MSYS_NO_PATHCONV=1 command docker "$@"; }
host_path() { if command -v cygpath >/dev/null 2>&1; then cygpath -m "$1"; else echo "$1"; fi; }

# load_environment <development|staging|production>: the values already in the shell win over the file
load_environment() {
  local file="$ENV_DIR/$1.env" line key value
  [[ "$1" =~ ^(development|staging|production)$ && -f "$file" ]] || die "unknown environment '$1'"
  while IFS= read -r line || [[ -n "$line" ]]; do
    line="${line%$'\r'}"
    [[ "$line" =~ ^[A-Z_]+= ]] || continue
    key="${line%%=*}"; value="${line#*=}"; value="${value#\"}"; value="${value%\"}"
    [[ -n "${!key+x}" ]] || export "$key=$value"
  done < "$file"
  GATEWAY_URL="${GATEWAY_URL:-http://localhost:$GATEWAY_PORT}"
}

stack_exists() { docker stack ls --format '{{.Name}}' | grep -qx "$STACK"; }
is_seeded() { docker config inspect "${STACK}_seeded" >/dev/null 2>&1; }

# Swarm services of a microservice: lms-books is deployed as two (CQRS)
swarm_services_of() {
  case "$1" in
    lms-books) echo books-command books-query ;;
    lms-authnusers) echo authnusers ;;
    lms-readers) echo readers ;;
    lms-lendings) echo lendings ;;
    *) die "unknown service '$1' (lms-books, lms-authnusers, lms-readers, lms-lendings)" ;;
  esac
}

# last_errors: why the replicas of the services in stdin ("<service> <replicas>" lines) stopped
last_errors() {
  local s rest
  while read -r s rest; do
    [[ -z "$s" ]] || docker service ps "$s" --no-trunc --format '  {{.Name}}: {{.CurrentState}} {{.Error}}' </dev/null | head -3
  done
}

# update_states: "<service> <state> <start>" of the last update of each service. Swarm keeps the state of an update
# until the next one, so a service rolled back yesterday still says so: note_updates, called before a change, marks
# the ones that wait_ready must ignore.
update_states() {
  docker service ls -q --filter "label=com.docker.stack.namespace=$STACK" \
    | xargs -r docker service inspect --format '{{.Spec.Name}} {{with .UpdateStatus}}{{.State}} {{.StartedAt}}{{end}}' \
    2>/dev/null || true
}
note_updates() { NOTED_UPDATES="$(update_states)"; }

# wait_ready <timeout-s>: every service of the stack has all its replicas healthy (Swarm only counts a replica as
# running after its health check passes) and no update is in progress. Returns 1 on timeout, 2 when an update was
# rolled back or paused.
wait_ready() {
  local t0 pending states refused; t0="$(now_s)"
  sleep 3                                                  # the managers take a moment to start an update
  while true; do
    states="$(update_states)"
    refused="$(grep -E ' (rollback_completed|rollback_paused|paused) ' <<< "$states" \
      | grep -vxF -- "${NOTED_UPDATES:-none}" | cut -d' ' -f1,2 || true)"
    if [[ -n "$refused" ]]; then log "update not applied: ${refused//$'\n'/, }"; return 2; fi
    # A failed query (a remote connection that dropped) must not look like "nothing pending"
    pending="$(docker service ls --filter "label=com.docker.stack.namespace=$STACK" --format '{{.Name}} {{.Replicas}}' \
      || echo 'no answer/from-docker')"
    pending="$(awk '{ split($2, r, "/"); if (r[1] != r[2]) print $1 " " $2 }' <<< "$pending")"
    if [[ -n "$states" && -z "$pending" ]] && ! grep -qE ' (updating|rollback_started) ' <<< "$states"; then return 0; fi
    if (( $(now_s) - t0 >= $1 )); then log "not ready after $1 s: ${pending//$'\n'/, }"; last_errors <<< "$pending"; return 1; fi
    sleep 3
  done
}
