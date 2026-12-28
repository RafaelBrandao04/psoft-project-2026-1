#!/usr/bin/env bash
# Checks the health check and rollback policy of stack.yml with releases of lms-authnusers that fail in different ways,
# under continuous traffic (ISSUE-16 / #45, ODSOFT 3.7). It changes the environment only during the test: at the end
# the service runs the image it had.
#   rollback-test.sh <environment> [scenario ...]      results as CSV in stdout, progress in stderr
#
# crash       exits at start: must be rolled back
# hangs       ready, then stops answering for good: must be rolled back
# never-ready runs, but listens on another port: must be rolled back
# slow-blip   30 s slower to start and, once ready, 15 s without answering: must be accepted (false positive?)
# healthy     a good version: must be accepted. When it runs last, it is the original one, put back
# About 25 minutes in all: the times being measured are the ones of the policy.
set -euo pipefail
source "$(dirname "$0")/lib.sh"
(( $# >= 1 )) || { echo "Usage: $0 <environment> [crash|hangs|never-ready|slow-blip|healthy ...]" >&2; exit 2; }
load_environment "$1"; environment="$1"; shift
scenarios=("$@"); (( $# > 0 )) || scenarios=(crash hangs never-ready slow-blip healthy)
service="${STACK}_authnusers"
work="$(mktemp -d)"
traffic=""; trap 'touch "$work/stop"; wait; rm -rf "$work"' EXIT

image() { docker service inspect --format '{{.Spec.TaskTemplate.ContainerSpec.Image}}' "$service"; }
state() { docker service inspect --format '{{with .UpdateStatus}}{{.State}} {{.StartedAt}}{{end}}' "$service"; }
original="$(image)"
java="java org.springframework.boot.loader.launch.JarLauncher"
ready="until wget -qO- http://localhost:8080/actuator/health/readiness | grep -q UP; do sleep 1; done"

build() {                                                  # build <scenario>
  local start
  case "$1" in
    healthy) start="exec $java" ;;
    slow-blip) start="sleep 30; $java & $ready; sleep 5; kill -STOP \$!; sleep 15; kill -CONT \$!; wait" ;;
    crash) start="echo 'invalid configuration' >&2; exit 1" ;;
    never-ready) start="exec java -Dserver.port=9090 org.springframework.boot.loader.launch.JarLauncher" ;;
    hangs) start="$java & $ready; sleep 5; kill -STOP \$!; wait" ;;
    *) die "unknown scenario '$1'" ;;
  esac
  printf 'FROM %s\nENTRYPOINT ["sh", "-c", "%s"]\n' "$original" "$start" | docker build -q -t "lms-authnusers:test-$1" - >/dev/null
}

login() {
  curl -s -m 10 -o /dev/null -w '%{http_code}\n' -H 'Content-Type: application/json' \
    -d "{\"username\":\"${LMS_LIBRARIAN_USER:-maria@gmail.com}\",\"password\":\"${LMS_LIBRARIAN_PASSWORD:-Mariaroberta!123}\"}" \
    "$GATEWAY_URL/api/public/login" || true
}

echo "scenario,expected,outcome,seconds_to_verdict,seconds_to_stable,requests,failed_requests,as_expected"
unexpected=0
for scenario in "${scenarios[@]}"; do
  expected=accepted; [[ "$scenario" =~ ^(crash|never-ready|hangs)$ ]] && expected=rolled_back
  candidate="lms-authnusers:test-$scenario"
  if [[ "$scenario" == healthy && "$(image)" != "$original" ]]; then candidate="$original"; else build "$scenario"; fi
  previous="$(image)"; before="$(state)"; codes="$work/$scenario"; rm -f "$work/stop"
  (while [[ ! -f "$work/stop" ]]; do login >> "$codes"; sleep 0.2; done) & traffic=$!
  t0="$(now_s)"; verdict=""
  "$ENV_DIR/environment.sh" deploy "$environment" lms-authnusers "$candidate" > "$work/log" 2>&1 & deploy=$!
  while kill -0 "$deploy" 2>/dev/null; do
    now="$(state)"
    if [[ -z "$verdict" && "$now" != "$before" && "$now" =~ ^(rollback|completed) ]]; then verdict=$(( $(now_s) - t0 )); fi
    sleep 1
  done
  outcome=accepted; wait "$deploy" || outcome=rolled_back
  stable=$(( $(now_s) - t0 )); touch "$work/stop"; wait "$traffic" || true
  [[ "$outcome" == accepted || "$(image)" == "$previous" ]] || outcome=broken
  echo "== $scenario" >&2; sed 's/^/  /' "$work/log" >&2
  docker service ps "$service" --format '  {{.Name}} {{.Image}}: {{.CurrentState}} {{.Error}}' | head -8 >&2
  ok=yes; [[ "$outcome" == "$expected" ]] || { ok=no; unexpected=$((unexpected + 1)); }
  echo "$scenario,$expected,$outcome,${verdict:-$stable},$stable,$(wc -l < "$codes" | tr -d ' '),$(grep -cv '^200$' "$codes" || true),$ok"
done
# The versions of the accepted scenarios stay until here: they all have the code of the original
if [[ "$(image)" != "$original" ]]; then "$ENV_DIR/environment.sh" deploy "$environment" lms-authnusers "$original" >&2; fi
exit "$(( unexpected > 0 ))"
