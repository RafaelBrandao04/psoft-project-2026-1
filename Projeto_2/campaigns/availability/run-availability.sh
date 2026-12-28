#!/usr/bin/env bash
# One measured run of the availability campaign (ISSUE-27 / #56, C-AVAIL): environment, metadata, telemetry, continuous
# k6 traffic, one failure or update (scenario.py) and the analysis. Results in results/<date>_<scenario>_r<n>/.
#
# Usage: run-availability.sh <scenario> <lms-books-image> [repetition]
#   replica-kill        SIGKILL of one replica of TARGET (books-query, books-command, readers, authnusers)
#   service-update      rolling update of both roles of lms-books to UPDATE_IMAGE (default: the same image, new revision)
#   health-rollback     update to a version that never passes its health check: Swarm has to roll back
#   undetected-release  the same broken version with a readiness that does not see the problem
#   broker-down         RabbitMQ down for FAULT_SECONDS, with writes and one RF1 Saga
#   auth-down           every replica of lms-authnusers down for FAULT_SECONDS
#   mongo-down          MongoDB down for FAULT_SECONDS and back with its data
#   mongo-empty         MongoDB down for FAULT_SECONDS and back without its data
#   gateway-kill        SIGKILL of the only Traefik instance
# Env:   REPLICAS (2), RESILIENCE (on|off, see stack.yml), TARGET, UPDATE_IMAGE, FAULT_SECONDS (40), PRE_SECONDS (30),
#        POST_SECONDS (30), RECREATE=1, and the images of env-up.sh.
# Exit:  0 when the run was measured, whether or not the criteria were met (criteria.csv); not 0 when it broke.
set -euo pipefail
source "$(dirname "$0")/lib.sh"
COMMON="$P2/campaigns/common"

SCENARIO="${1:-}"; IMAGE="${2:-}"; REP="${3:-1}"
[[ -n "$SCENARIO" && -n "$IMAGE" ]] || { sed -n '5,17p' "$0" >&2; exit 2; }
REPLICAS="${REPLICAS:-2}"; RESILIENCE="${RESILIENCE:-on}"; TARGET="${TARGET:-books-query}"
PRE="${PRE_SECONDS:-30}"; POST="${POST_SECONDS:-30}"; FAULT_SECONDS="${FAULT_SECONDS:-40}"
UPDATE_IMAGE="${UPDATE_IMAGE:-$IMAGE}"
K6_IMAGE="${K6_IMAGE:-grafana/k6:0.54.0}"
PY="$(command -v python3 || command -v python)" || die "Python 3.8+ is needed"
"$PY" -c '' 2>/dev/null || PY="$(command -v python)"
export PYTHONIOENCODING=utf-8

label="$SCENARIO"
[[ "$SCENARIO" == "replica-kill" ]] && label="$SCENARIO-$TARGET"
[[ "$REPLICAS" == "2" ]] || label="$label-${REPLICAS}replica"
[[ "$RESILIENCE" == "on" ]] || label="$label-before"

# Every run starts from a whole environment with the configuration it needs
resilience_env "$RESILIENCE"
wanted="$IMAGE|$REPLICAS|$AVAIL_CONFIG"
current="$(docker service inspect --format '{{index .Spec.Labels "lms.avail.config"}}' "${AVAIL_STACK}_mongo" 2>/dev/null || true)"
if [[ "${RECREATE:-0}" == "1" || "$current" != "$wanted" ]] || ! wait_ready "$REPLICAS" 60; then
  REPLICAS="$REPLICAS" RESILIENCE="$RESILIENCE" "$AVAIL_DIR/env-up.sh" "$IMAGE"
fi
docker exec "$(docker ps -q --filter "label=com.docker.swarm.service.name=${AVAIL_STACK}_rabbitmq")" bash -c \
  'for q in $(rabbitmqctl -q list_queues name --no-table-headers | grep "\.dlq$"); do rabbitmqctl -q purge_queue "$q"; done' >/dev/null

SEED="$(printf '%05d' $(( $(date +%s) / 10 % 100000 )))"
RUN_ID="$(date -u +%Y%m%d-%H%M%S)_${label}_r${REP}"
RUN_DIR="$AVAIL_DIR/results/$RUN_ID"
mkdir -p "$RUN_DIR"
log "Run $RUN_ID (lms-books $IMAGE, $REPLICAS replica(s), resilience $RESILIENCE)"

cleanup() {
  if [[ -d "$RUN_DIR" ]]; then touch "$RUN_DIR/.stop"; fi
  docker rm -f "${AVAIL_STACK}-k6" >/dev/null 2>&1 || true
  sleep 1; rm -f "$RUN_DIR/.stop"
}
trap cleanup EXIT

"$COMMON/collect-meta.sh" --campaign availability --scenario "$label" --env avail-swarm-local --repetition "$REP" \
  --filter "$AVAIL_STACK" --author "Rafael Brandão" --notes "replicas=$REPLICAS resilience=$RESILIENCE" \
  --output "$RUN_DIR/run-meta.json" >/dev/null

# After the gateway restarts, Docker Desktop can take minutes to forward its published port again. That is not the system
# under test, so in this scenario the requests come from inside the overlay network
K6_NET=(--add-host host.docker.internal:host-gateway); BASE_URL="http://host.docker.internal:$AVAIL_GATEWAY_PORT"
if [[ "$SCENARIO" == "gateway-kill" ]]; then
  # By address: Tomcat refuses the name of the service, which has "_", as a Host header
  net_id="$(docker network inspect "${AVAIL_STACK}_net" --format '{{.Id}}')"
  vip="$(docker service inspect "${AVAIL_STACK}_traefik" --format '{{range .Endpoint.VirtualIPs}}{{.NetworkID}} {{.Addr}} {{end}}' \
    | tr ' ' '\n' | grep -A1 "^$net_id$" | tail -1)"
  K6_NET=(--network "${AVAIL_STACK}_net"); BASE_URL="http://${vip%/*}"
fi

k6() {                                                     # k6 <docker args> -- <k6 args>
  local args=(); while [[ "$1" != "--" ]]; do args+=("$1"); shift; done; shift
  docker run "${args[@]}" "${K6_NET[@]}" -v "$(host_path "$P2/campaigns"):/scripts" \
    -e "BASE_URL=$BASE_URL" -e K6_CSV_TIME_FORMAT=unix_milli "$K6_IMAGE" run --quiet "$@"
}
# Warm-up in its own process, so that its requests stay out of the results (protocol, section 4.3)
warm_seed="$(printf '%05d' $(( (10#$SEED + 50000) % 100000 )))"
k6 --rm --name "${AVAIL_STACK}-k6" -e DURATION=30s -e "RUN_SEED=$warm_seed" -- /scripts/availability/availability-traffic.js \
  > /dev/null 2>&1 || die "The warm-up failed: the environment does not serve the requests of the test"

"$COMMON/collect-metrics.sh" --output "$RUN_DIR/container-metrics.csv" --interval 1 --mode swarm --filter "$AVAIL_STACK" \
  --stop-file "$RUN_DIR/.stop" > "$RUN_DIR/collect-metrics.log" 2>&1 &
METRICS_PID=$!
results="/scripts/availability/results/$RUN_ID"
k6 -d --name "${AVAIL_STACK}-k6" -e "RUN_SEED=$SEED" -- --summary-trend-stats="avg,min,med,max,p(90),p(95),p(99)" \
  --summary-export="$results/k6-summary.json" --out "csv=$results/k6-timeseries.csv" \
  /scripts/availability/availability-traffic.js >/dev/null

args=("$SCENARIO" --run-dir "$(host_path "$RUN_DIR")" --stack "$AVAIL_STACK" --gateway "$GATEWAY_URL" --traefik-api "$TRAEFIK_API"
  --target "$TARGET" --replicas "$REPLICAS" --resilience "$RESILIENCE" --repetition "$REP" --seed "$SEED"
  --fault-seconds "$FAULT_SECONDS" --update-image "$UPDATE_IMAGE" --pre "$PRE" --post "$POST")
"$PY" "$(host_path "$AVAIL_DIR/scenario.py")" inject "${args[@]}" 2>&1 | tee "$RUN_DIR/scenario.log"

# An update leaves the services with another image or environment than the one in the label
case "$SCENARIO" in service-update|health-rollback|undetected-release)
  docker service update --detach --quiet --label-rm lms.avail.config "${AVAIL_STACK}_mongo" >/dev/null ;;
esac

docker stop -t 30 "${AVAIL_STACK}-k6" >/dev/null
docker logs "${AVAIL_STACK}-k6" > "$RUN_DIR/k6.log" 2>&1 || true
docker rm "${AVAIL_STACK}-k6" >/dev/null
touch "$RUN_DIR/.stop"; wait "$METRICS_PID" || true; rm -f "$RUN_DIR/.stop"
# k6 exports what setup() returned, which includes the JWTs of the test users: they never go to Git
sed -i -E 's/eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+/[redacted]/g' "$RUN_DIR/k6-summary.json" "$RUN_DIR/k6.log"

"$PY" "$(host_path "$AVAIL_DIR/scenario.py")" analyze "${args[@]}" 2>&1 | tee -a "$RUN_DIR/scenario.log"
"$PY" "$(host_path "$COMMON/summarize-run.py")" --run-dir "$(host_path "$RUN_DIR")" >/dev/null || log "WARNING: summarize-run.py failed"
log "Measured; evidence in $RUN_DIR"
