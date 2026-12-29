#!/usr/bin/env bash
# Checks that an environment is what stack.yml says: replicas, routes, isolation, volumes and secrets.
# Read-only. Usage: verify.sh <development|staging|production>    Exit code 0 only when every check passes.
set -euo pipefail
source "$(dirname "$0")/lib.sh"
(( $# == 1 )) || { echo "Usage: $0 <development|staging|production>" >&2; exit 2; }
load_environment "$1"
failures=0
check() {                                                  # check <description> <expected> <actual>
  if [[ "$2" == "$3" ]]; then printf 'PASS  %s (%s)\n' "$1" "$3"
  else printf 'FAIL  %s: expected %s, got %s\n' "$1" "$2" "$3"; failures=$((failures + 1)); fi
}
stack_exists || die "not deployed"
printf '# %s, %s, Docker %s\n' "$STACK" "$(date -u +%Y-%m-%dT%H:%M:%SZ)" "$(docker version --format '{{.Server.Version}}')"

minimum=2; [[ "$ENVIRONMENT" == development ]] && minimum=1
container_of() { docker ps -q --filter "label=com.docker.swarm.service.name=${STACK}_$1" --filter health=healthy; }

echo; echo "## Replicas"
declared="$(docker service ls --filter "label=com.docker.stack.namespace=$STACK" --format '{{.Name}} {{.Replicas}} {{.Image}}')"
for s in "${APP_SERVICES[@]}"; do
  healthy="$(container_of "$s" | wc -l | tr -d ' ')"
  wanted="$(awk -v n="${STACK}_$s" '$1 == n { split($2, r, "/"); print r[2] }' <<< "$declared")"
  if [[ "$wanted" == 0 ]]; then echo "SKIP  $s: switched off (0 replicas)"; continue; fi
  check "$s: healthy containers" "$wanted" "$healthy"
  check "$s: at least $minimum" yes "$( (( healthy >= minimum )) && echo yes || echo no)"
done

echo; echo "## Routes ($GATEWAY_URL)"
http() { curl -s -m 15 -o /dev/null -w '%{http_code}' "$@" || true; }
token="$(curl -s -m 15 -D - -o /dev/null -H 'Content-Type: application/json' "$GATEWAY_URL/api/public/login" \
  -d "{\"username\":\"${LMS_LIBRARIAN_USER:-maria@gmail.com}\",\"password\":\"${LMS_LIBRARIAN_PASSWORD:-Mariaroberta!123}\"}" \
  | tr -d '\r' | sed -n 's/^[Aa]uthorization: *\(Bearer \)\{0,1\}//p')"
auth=(-H "Authorization: Bearer $token")
is_on() { [[ -n "$(container_of "$1")" ]]; }
check "authnusers: login returns a token" yes "$([[ -n "$token" ]] && echo yes || echo no)"
if is_on books-query; then check "books-query: GET /api/books/9789720706386" 200 "$(http "${auth[@]}" "$GATEWAY_URL/api/books/9789720706386")"; fi
if is_on books-command; then check "books-command: GET unknown consolidation" 404 \
  "$(http "${auth[@]}" "$GATEWAY_URL/api/genres/consolidations/00000000-0000-0000-0000-000000000000")"; fi
if is_on readers; then check "readers: GET /api/readers" 200 "$(http "${auth[@]}" "$GATEWAY_URL/api/readers")"; fi
if is_on lendings; then check "lendings: GET /api/lendings/avgDuration" 200 "$(http "${auth[@]}" "$GATEWAY_URL/api/lendings/avgDuration")"; fi
if is_on books-query; then check "without a token" 401 "$(http "$GATEWAY_URL/api/books/9789720706386")"; fi
check "actuator not exposed by the gateway" 404 "$(http "$GATEWAY_URL/actuator/health")"

echo; echo "## Isolation"
published="$(docker service ls --filter "label=com.docker.stack.namespace=$STACK" --format '{{.Name}} {{.Ports}}' | awk 'NF > 1 { print $1 }' | tr '\n' ' ')"
check "services with a published port" "${STACK}_gateway " "$published"
declare -A owner=([books]=books-command [users]=authnusers [readers]=readers [lendings]=lendings)
databases=(books users readers lendings)
# reached_by <service>: "<database> yes|no" per line. The lookup of a name that does not exist takes seconds, so the
# services are asked at the same time.
reached_by() {
  local c; c="$(container_of "$1" | head -1)"
  docker exec "$c" sh -c 'for db in "$@"; do getent hosts "postgres-$db" >/dev/null 2>&1 && echo "$db yes" || echo "$db no"; done' \
    sh "${databases[@]}"
}
results="$(mktemp -d)"; trap 'rm -rf "$results"' EXIT
for from in "${databases[@]}"; do
  if is_on "${owner[$from]}"; then reached_by "${owner[$from]}" > "$results/$from" & fi
done
wait
for from in "${databases[@]}"; do
  [[ -f "$results/$from" ]] || continue
  for db in "${databases[@]}"; do
    check "${owner[$from]} reaches postgres-$db" "$([[ "$from" == "$db" ]] && echo yes || echo no)" \
      "$(awk -v d="$db" '$1 == d { print $2 }' "$results/$from")"
  done
done

echo; echo "## Persistence"
check "volumes" 8 "$(docker volume ls -q --filter "label=com.docker.stack.namespace=$STACK" | wc -l | tr -d ' ')"

echo; echo "## Secrets"
check "secrets of the environment" "${#SECRETS[@]}" "$(docker secret ls -q --filter "label=lms.stack=$STACK" | wc -l | tr -d ' ')"
# Variables with a credential in their name must point to a file (or be a user name)
leaks="$(docker service ls -q --filter "label=com.docker.stack.namespace=$STACK" \
  | xargs docker service inspect --format '{{range .Spec.TaskTemplate.ContainerSpec.Env}}{{println .}}{{end}}' \
  | grep -iE '^[^=]*(PASSWORD|SECRET|KEY|TOKEN|URI)[^=]*=' | grep -vE '=(file:)?/run/' | wc -l | tr -d ' ' || true)"
check "credentials in environment variables" 0 "$leaks"
# The key of the repository is for development outside the containers: a token signed with it must not be accepted
repo_key="$ENV_DIR/../../services/lms-authnusers/src/main/resources/rsa.private.key"
b64url() { openssl base64 -A | tr '+/' '-_' | tr -d '='; }
payload="$(printf '%s' '{"alg":"RS256"}' | b64url).$(printf '{"iss":"example.io","sub":"1,maria@gmail.com","iat":%s,"exp":%s,"roles":"LIBRARIAN"}' "$(now_s)" "$(( $(now_s) + 600 ))" | b64url)"
forged="$payload.$(printf '%s' "$payload" | openssl dgst -sha256 -sign "$repo_key" -binary | b64url)"
if is_on books-query; then check "token signed with the key of the repository" 401 "$(http -H "Authorization: Bearer $forged" "$GATEWAY_URL/api/books/9789720706386")"; fi

echo; if (( failures > 0 )); then echo "RESULT: $failures checks failed"; exit 1; fi; echo "RESULT: all checks passed"
