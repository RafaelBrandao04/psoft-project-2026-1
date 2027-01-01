#!/usr/bin/env bash
# One measured run of the canary rollout of lms-books (ISSUE-20 / #49, campaign C-REL-TEAM of the protocol):
# metadata, container telemetry, continuous k6 traffic from PRE_SECONDS before until POST_SECONDS after the
# rollout, the rollout itself (infra/rollout/canary/canary.sh) and summary.md.
#
# Usage: run-canary.sh <success|induced-failure|not-ready> <candidate-image> [repetition]
#   success          the candidate as built; expected: promoted (canary.sh exit 0)
#   induced-failure  the candidate with FAULT_ENV (default: request headers limited to 768 bytes, so the health
#                    checks pass and every authenticated request gets 400); expected: revoked (exit 1)
#   not-ready        the command side of the candidate logs in to PostgreSQL with a user that does not exist, so it
#                    never gets ready; expected: aborted before any exposure (exit 1, READY_TIMEOUT 120 s by default)
# Env:   STABLE_IMAGE (release live before each run; the stack is recreated when another one is live),
#        RATE (10 req/s), WARMUP_SECONDS (30), PRE_SECONDS (30), POST_SECONDS (30), COOL_DOWN_SECONDS (30), FAULT_ENV, K6_IMAGE, the variables of canary.sh,
#        OUTCOME_FILE (written at the end: run_dir, scenario, expected, outcome, reason; used by the Jenkinsfile).
# Exit:  0 when the outcome is the expected one.
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
P2="$(cd "$HERE/../../.." && pwd)"
CANARY="$P2/infra/rollout/canary"
COMMON="$P2/campaigns/common"
source "$CANARY/lib.sh"

SCENARIO="${1:-}"; IMAGE="${2:-}"; REP="${3:-1}"
case "$SCENARIO" in
  success) expected=0; fault="" ;;
  induced-failure) expected=1; fault="${FAULT_ENV:-SERVER_MAXHTTPREQUESTHEADERSIZE=768B}" ;;
  not-ready) expected=1; fault="SPRING_DATASOURCE_USERNAME=missing_user"
             export READY_TIMEOUT="${READY_TIMEOUT:-120}" ;;
  *) echo "Usage: $0 <success|induced-failure|not-ready> <candidate-image> [repetition]" >&2; exit 2 ;;
esac
[[ -n "$IMAGE" ]] || { echo "Usage: $0 <success|induced-failure|not-ready> <candidate-image> [repetition]" >&2; exit 2; }
STABLE_IMAGE="${STABLE_IMAGE:-ghcr.io/rafaelbrandao04/lms-books:2.0.2-d9afa3b}"
RATE="${RATE:-10}"
PRE_SECONDS="${PRE_SECONDS:-30}"
POST_SECONDS="${POST_SECONDS:-30}"
K6_IMAGE="${K6_IMAGE:-grafana/k6:0.54.0}"
PY="$(command -v python3 || command -v python || true)"
if [[ -n "${OUTCOME_FILE:-}" ]]; then rm -f "$OUTCOME_FILE"; fi

# Same starting point in every repetition: the stable release live and nothing else
live="$(live_slot || true)"
if [[ -z "$live" || "$(label_of "$(svc query "$live")" lms.release)" != "$(release_of "$STABLE_IMAGE")" ]]; then
  log "Recreating the stack with $STABLE_IMAGE live"
  RECREATE=1 "$CANARY/stack-up.sh" "$STABLE_IMAGE"
fi

RUN_ID="$(date -u +%Y%m%d-%H%M%S)_canary-${SCENARIO}_r${REP}"
RUN_DIR="$HERE/results/$RUN_ID"
mkdir -p "$RUN_DIR"
log "Run $RUN_ID ($SCENARIO, candidate $IMAGE${fault:+, fault $fault})"

# k6 runs in a container and reaches the gateway as an outside client would
docker rm -f "${STACK}-k6" >/dev/null 2>&1 || true
k6_container=(--name "${STACK}-k6" --add-host host.docker.internal:host-gateway -v "$(host_path "$P2/campaigns"):/scripts"
  -e "BASE_URL=http://host.docker.internal:${CANARY_GATEWAY_PORT:-8100}" -e "RATE=$RATE")
# Warm-up in its own process, so that its requests stay out of the results (protocol, section 4.3)
if (( ${WARMUP_SECONDS:=30} > 0 )); then
  docker run --rm "${k6_container[@]}" -e "DURATION=${WARMUP_SECONDS}s" "$K6_IMAGE" run --quiet \
    /scripts/rollout-release/canary/canary-traffic.js >/dev/null 2>&1 \
    || { log "ERROR: the warm-up failed: the live release does not serve the traffic; run not started"; rmdir "$RUN_DIR"; exit 2; }
fi

if [[ -n "$PY" ]]; then
  "$COMMON/collect-meta.sh" --campaign rollout-release --scenario "canary-$SCENARIO" --env canary-swarm-local \
    --repetition "$REP" --filter "$STACK" --author "Rafael Brandão" --output "$RUN_DIR/run-meta.json" >/dev/null \
    || log "WARNING: collect-meta.sh failed"
  "$COMMON/collect-metrics.sh" --output "$RUN_DIR/container-metrics.csv" --interval 1 --mode swarm --filter "$STACK" \
    --probe "gateway=$TRAEFIK_API/ping" --stop-file "$RUN_DIR/.stop" > "$RUN_DIR/collect-metrics.log" 2>&1 &
  METRICS_PID=$!
else
  log "WARNING: no Python, so no run-meta.json, container-metrics.csv or summary.md"
fi

results="/scripts/rollout-release/canary/results/$RUN_ID"
docker run -d "${k6_container[@]}" -e DURATION=30m \
  "$K6_IMAGE" run --quiet --summary-trend-stats="avg,min,med,max,p(90),p(95),p(99)" \
  --summary-export="$results/k6-summary.json" --out "csv=$results/k6-timeseries.csv" \
  /scripts/rollout-release/canary/canary-traffic.js >/dev/null
log "k6 started ($RATE req/s); $PRE_SECONDS s of traffic before the rollout"
sleep "$PRE_SECONDS"

set +e
CANARY_ENV="$fault" RUN_DIR="$RUN_DIR" "$CANARY/canary.sh" "$IMAGE" 2>&1 | tee "$RUN_DIR/canary.log"
rc=${PIPESTATUS[0]}
set -e

log "Rollout finished (exit $rc); $POST_SECONDS s of traffic after it"
sleep "$POST_SECONDS"
docker stop -t 60 "${STACK}-k6" >/dev/null
docker logs "${STACK}-k6" > "$RUN_DIR/k6.log" 2>&1 || true
docker rm "${STACK}-k6" >/dev/null

if [[ -n "${METRICS_PID:-}" ]]; then
  touch "$RUN_DIR/.stop"; wait "$METRICS_PID" || true; rm -f "$RUN_DIR/.stop"
  "$PY" "$COMMON/summarize-run.py" --run-dir "$RUN_DIR" >/dev/null || log "WARNING: summarize-run.py failed"
fi
# k6 exports what setup() returned, which includes the JWTs of the test users: they never go to Git
if [[ -f "$RUN_DIR/k6-summary.json" ]]; then
  sed -i -E 's/eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+/[redacted]/g' "$RUN_DIR/k6-summary.json"
fi
# The summary only reads the http_reqs rows: the other k6 metrics are dropped to keep the run small in Git
if [[ -f "$RUN_DIR/k6-timeseries.csv" ]]; then
  awk -F, 'NR == 1 || $1 == "http_reqs"' "$RUN_DIR/k6-timeseries.csv" > "$RUN_DIR/k6-timeseries.tmp" \
    && mv "$RUN_DIR/k6-timeseries.tmp" "$RUN_DIR/k6-timeseries.csv"
fi

# For a pipeline (OUTCOME_FILE): where the evidence is and what happened to the candidate
if [[ -n "${OUTCOME_FILE:-}" ]]; then
  ev="$RUN_DIR/events.csv"; outcome="failed before the rollout"
  if grep -qs ',promoted,' "$ev"; then outcome=promoted
  elif grep -qs ',exposure_withdrawn,' "$ev"; then outcome=revoked
  elif grep -qs ',candidate_not_ready,' "$ev"; then outcome="aborted (not ready)"; fi
  reason="$(grep -s -m1 -E ',(fault_detected|candidate_not_ready),' "$ev" | cut -d, -f3- | tr -d '"' || true)"
  mkdir -p "$(dirname "$OUTCOME_FILE")"
  printf 'run_dir=%s\nscenario=%s\nexpected=%s\noutcome=%s\nreason=%s\n' \
    "campaigns/rollout-release/canary/results/$RUN_ID" "$SCENARIO" \
    "$([[ $rc -eq $expected ]] && echo yes || echo no)" "$outcome" "$reason" > "$OUTCOME_FILE"
fi

sleep "${COOL_DOWN_SECONDS:-30}"                             # protocol, section 4.3
if [[ "$rc" -eq "$expected" ]]; then
  log "Outcome as expected ($([[ $rc -eq 0 ]] && echo promoted || echo "not promoted")); evidence in $RUN_DIR"
  exit 0
fi
log "UNEXPECTED outcome: canary.sh exit $rc, expected $expected; evidence in $RUN_DIR"
exit 1
