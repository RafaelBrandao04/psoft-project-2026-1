#!/usr/bin/env bash
# One measured Rolling Update of lms-lendings, under continuous traffic (ISSUE-21 / #50, ODSOFT 3.8). The update is the
# one of every deployment: environment.sh deploy, with the policy of infra/environments/stack.yml.
#
#   run-rolling.sh <environment> <update|faulty|back> <from-image> <to-image> [repetition]
#     update   from -> to; expected: accepted
#     faulty   from -> to, with a <to-image> that answers for 20 s and then hangs; expected: rolled back
#     back     from -> to, an older version put back on purpose, with the database already changed by the newer one
# Env: PRE_SECONDS, POST_SECONDS (30), AUTHOR. Exit 0 when the outcome is the expected one.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"; infra="$here/../../../infra/environments"
source "$infra/lib.sh"
(( $# >= 4 )) && [[ "$2" =~ ^(update|faulty|back)$ ]] || { sed -n '5,9p' "$0" | sed 's/^# \{0,1\}//' >&2; exit 2; }
environment="$1"; scenario="$2"; from="$3"; to="$4"; rep="${5:-1}"; load_environment "$environment"
service="${STACK}_lendings"
image() { docker service inspect --format '{{.Spec.TaskTemplate.ContainerSpec.Image}}' "$service"; }
expected=accepted
if [[ "$scenario" == faulty ]]; then
  expected=rolled_back; good="$to"; to="${to%%:*}:${to##*:}-hangs"
  start='java org.springframework.boot.loader.launch.JarLauncher & until wget -qO- http://localhost:8080/actuator/health/readiness | grep -q UP; do sleep 1; done; sleep 20; kill -STOP $!; wait'
  printf 'FROM %s\nENTRYPOINT ["sh", "-c", "%s"]\n' "$good" "$start" | docker build -q -t "$to" - >/dev/null
fi
[[ "$(image)" == "$from" ]] || "$infra/environment.sh" deploy "$environment" lms-lendings "$from"

run="$(date -u +%Y%m%d-%H%M%S)_rolling-${scenario}-${from##*:}-${to##*:}_r$rep"; RUN_DIR="$here/results/$run"; mkdir -p "$RUN_DIR"
source "$here/../lending-lib.sh"
prepare_copies
started=no
cleanup() {
  touch "$RUN_DIR/.stop"; wait || true; rm -f "$RUN_DIR/.stop"
  [[ "$started" == no ]] || docker rm -f "$STACK-k6" >/dev/null 2>&1 || true
}
trap cleanup EXIT
"$CAMPAIGNS/common/collect-meta.sh" --campaign rollout-release --scenario "rolling-$scenario" --env "$environment" \
  --repetition "$rep" --orchestrator swarm --filter "$STACK" --author "${AUTHOR:-Gonçalo Neto}" \
  --notes "from $from to $to; UPDATE_SOAK=$UPDATE_SOAK" --output "$RUN_DIR/run-meta.json" >/dev/null
"$CAMPAIGNS/common/collect-metrics.sh" --output "$RUN_DIR/container-metrics.csv" --interval 5 --mode swarm \
  --filter "$service" --stop-file "$RUN_DIR/.stop" > "$RUN_DIR/collect-metrics.log" 2>&1 &
"$PY" "$here/rolling_update.py" watch --service "$service" --run-dir "$RUN_DIR" --stop-file "$RUN_DIR/.stop" &
before="$(lendings_in_database)"; event lendings_before "$before"; since="$(date -u +%Y-%m-%dT%H:%M:%SZ)"
started=yes; start_traffic
log "Traffic started; ${PRE_SECONDS:-30} s before the update"; sleep "$(( ${PRE_SECONDS:-30} + 5 ))"

event update_started "$from -> $to"
outcome=accepted
"$infra/environment.sh" deploy "$environment" lms-lendings "$to" > "$RUN_DIR/deploy.log" 2>&1 || outcome=rolled_back
[[ "$outcome" == accepted && "$(image)" == "$to" ]] || [[ "$outcome" == rolled_back && "$(image)" == "$from" ]] \
  || outcome=broken
event update_finished "$outcome"
sleep "${POST_SECONDS:-30}"
stop_traffic; started=no
touch "$RUN_DIR/.stop"; wait; rm -f "$RUN_DIR/.stop"
# One container at a time: "docker service logs" of the two replicas can block for ever in the middle of the output
for c in $(docker ps -aq --filter "label=com.docker.swarm.service.name=${STACK}_gateway"); do
  timeout 60 docker logs --since "$since" "$c" 2>/dev/null | grep '/api/lendings' || true
done > "$RUN_DIR/gateway-access.log"
"$PY" "$here/rolling_update.py" analyse --run-dir "$RUN_DIR" --from-image "$from" --to-image "$to" --expected "$expected" \
  --outcome "$outcome" --lendings-before "$before" --lendings-after "$(lendings_in_database)"
"$PY" "$CAMPAIGNS/common/summarize-run.py" --run-dir "$RUN_DIR" >/dev/null
gzip -f "$RUN_DIR/gateway-access.log"
log "$run: $outcome (expected $expected)"
[[ "$outcome" == "$expected" ]]
