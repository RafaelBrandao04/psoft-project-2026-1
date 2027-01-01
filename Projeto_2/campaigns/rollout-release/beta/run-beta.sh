#!/usr/bin/env bash
# One measured run of the beta release of the related books of lms-books (ISSUE-22 / #51, campaign C-REL-TEAM of
# the protocol): metadata, container telemetry, continuous k6 traffic of the three cohorts from PRE_SECONDS before
# until POST_SECONDS after the progression, the progression itself (infra/release/beta/beta.sh) and summary.md.
#
# Usage: run-beta.sh <success|low-usage|guardrail-breach> <image> [repetition]
#   success           every cohort with its usual traffic; expected: released to everyone (beta.sh exit 0)
#   low-usage         the beta cohort sends 6 requests/min, so its sample (MIN_REQUESTS) is not reached in the BETA
#                     window; expected: held in BETA (exit 3)
#   guardrail-breach  the latency guardrail of the BETA stage set to 1 ms (MAX_P95_MS_BETA, a forced limit: the
#                     product and the infrastructure are unchanged); expected: reduced to INTERNAL (exit 1)
# The image (with the feature) must be the live release of the canary stack; the stack is recreated when another one
# is live, so each run starts from the same dataset with the release OFF.
# Env:   WARMUP_SECONDS (30), PRE_SECONDS (30), POST_SECONDS (30), COOL_DOWN_SECONDS (30), RPM_INTERNAL / RPM_BETA / RPM_PUBLIC, K6_IMAGE, the variables of beta.sh
#        and criteria.env, OUTCOME_FILE (written at the end: run_dir, scenario, expected, outcome, reason).
# Exit:  0 when the outcome is the expected one.
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
P2="$(cd "$HERE/../../.." && pwd)"
BETA="$P2/infra/release/beta"
COMMON="$P2/campaigns/common"
source "$P2/infra/rollout/canary/lib.sh"
source "$BETA/audience.env"
log() { printf '[beta] %s %s\n' "$(date -u +%Y-%m-%dT%H:%M:%SZ)" "$*"; }

SCENARIO="${1:-}"; IMAGE="${2:-}"; REP="${3:-1}"
RPM_INTERNAL="${RPM_INTERNAL:-120}"; RPM_BETA="${RPM_BETA:-180}"; RPM_PUBLIC="${RPM_PUBLIC:-180}"
case "$SCENARIO" in
  success) expected=0 ;;
  low-usage) expected=3; RPM_BETA="${LOW_RPM_BETA:-6}" ;;
  guardrail-breach) expected=1; export MAX_P95_MS_BETA="${MAX_P95_MS_BETA:-1}" ;;
  *) echo "Usage: $0 <success|low-usage|guardrail-breach> <image> [repetition]" >&2; exit 2 ;;
esac
[[ -n "$IMAGE" ]] || { echo "Usage: $0 <success|low-usage|guardrail-breach> <image> [repetition]" >&2; exit 2; }
PRE_SECONDS="${PRE_SECONDS:-30}"
POST_SECONDS="${POST_SECONDS:-30}"
K6_IMAGE="${K6_IMAGE:-grafana/k6:0.54.0}"
PY="$(command -v python3 || command -v python || true)"
if [[ -n "${OUTCOME_FILE:-}" ]]; then rm -f "$OUTCOME_FILE"; fi

live="$(live_slot || true)"
if [[ -z "$live" || "$(label_of "$(svc query "$live")" lms.release)" != "$(release_of "$IMAGE")" ]]; then
  log "Recreating the stack with $IMAGE live"
  RECREATE=1 "$P2/infra/rollout/canary/stack-up.sh" "$IMAGE"
fi

RUN_ID="$(date -u +%Y%m%d-%H%M%S)_beta-${SCENARIO}_r${REP}"
RUN_DIR="$HERE/results/$RUN_ID"
log "Run $RUN_ID ($SCENARIO, release $(release_of "$IMAGE"), requests/min internal $RPM_INTERNAL beta $RPM_BETA public $RPM_PUBLIC)"

# The users of the audiences exist and the release starts OFF, whatever the previous run left
"$BETA/beta.sh" users
if ! reset_log="$(RUN_DIR="" "$BETA/beta.sh" set OFF "reset before run $RUN_ID" 2>&1)"; then
  printf '%s\n' "$reset_log"
  log "ERROR: the release could not be reset to OFF; run not started"
  exit 2
fi

# Traffic users: the librarian is only the operator of the release
internal_traffic=""; for u in $INTERNAL_USERS; do [[ "$u" == "${LMS_LIBRARIAN_USER:-maria@gmail.com}" ]] || internal_traffic+="$u "; done
docker rm -f "${STACK}-k6-beta" >/dev/null 2>&1 || true
k6_container=(--name "${STACK}-k6-beta" --add-host host.docker.internal:host-gateway -v "$(host_path "$P2/campaigns"):/scripts"
  -e "BASE_URL=http://host.docker.internal:${CANARY_GATEWAY_PORT:-8100}"
  -e "PASSWORD=${TEST_USER_PASSWORD:-Beta-Release!2026}" -e "INTERNAL_USERS=$internal_traffic"
  -e "BETA_USERS=$BETA_USERS" -e "PUBLIC_USERS=$PUBLIC_USERS"
  -e "RPM_INTERNAL=$RPM_INTERNAL" -e "RPM_BETA=$RPM_BETA" -e "RPM_PUBLIC=$RPM_PUBLIC")
# Warm-up in its own process, so that its requests stay out of the results (protocol, section 4.3)
if (( ${WARMUP_SECONDS:=30} > 0 )); then
  docker run --rm "${k6_container[@]}" -e "DURATION=${WARMUP_SECONDS}s" "$K6_IMAGE" run --quiet \
    /scripts/rollout-release/beta/beta-traffic.js >/dev/null 2>&1 \
    || { log "ERROR: the warm-up failed: the live release does not serve the traffic; run not started"; exit 2; }
fi
mkdir -p "$RUN_DIR"

if [[ -n "$PY" ]]; then
  "$COMMON/collect-meta.sh" --campaign rollout-release --scenario "beta-$SCENARIO" --env canary-swarm-local \
    --repetition "$REP" --filter "$STACK" --author "Rafael Brandão" --output "$RUN_DIR/run-meta.json" >/dev/null \
    || log "WARNING: collect-meta.sh failed"
  "$COMMON/collect-metrics.sh" --output "$RUN_DIR/container-metrics.csv" --interval 1 --mode swarm --filter "$STACK" \
    --probe "gateway=$TRAEFIK_API/ping" --stop-file "$RUN_DIR/.stop" > "$RUN_DIR/collect-metrics.log" 2>&1 &
  METRICS_PID=$!
else
  log "WARNING: no Python, so no run-meta.json, container-metrics.csv or summary.md"
fi

results="/scripts/rollout-release/beta/results/$RUN_ID"
docker run -d "${k6_container[@]}" -e DURATION=30m \
  "$K6_IMAGE" run --quiet --summary-trend-stats="avg,min,med,max,p(90),p(95),p(99)" \
  --summary-export="$results/k6-summary.json" --out "csv=$results/k6-timeseries.csv" \
  /scripts/rollout-release/beta/beta-traffic.js >/dev/null
log "k6 started; $PRE_SECONDS s of traffic with the release OFF"
sleep "$PRE_SECONDS"

set +e
RUN_DIR="$RUN_DIR" "$BETA/beta.sh" run 2>&1 | tee "$RUN_DIR/beta.log"
rc=${PIPESTATUS[0]}
set -e

log "Progression finished (exit $rc); $POST_SECONDS s of traffic after it"
sleep "$POST_SECONDS"
docker stop -t 60 "${STACK}-k6-beta" >/dev/null
docker logs "${STACK}-k6-beta" > "$RUN_DIR/k6.log" 2>&1 || true
docker rm "${STACK}-k6-beta" >/dev/null

if [[ -n "${METRICS_PID:-}" ]]; then
  touch "$RUN_DIR/.stop"; wait "$METRICS_PID" || true; rm -f "$RUN_DIR/.stop"
  "$PY" "$COMMON/summarize-run.py" --run-dir "$RUN_DIR" >/dev/null || log "WARNING: summarize-run.py failed"
fi
# k6 exports what setup() returned, which includes the JWTs of the test users: they never go to Git
if [[ -f "$RUN_DIR/k6-summary.json" ]]; then
  sed -i -E 's/eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+/[redacted]/g' "$RUN_DIR/k6-summary.json"
fi
# Only the request rows of the time series, tagged per cohort, are kept (the run stays small in Git)
if [[ -f "$RUN_DIR/k6-timeseries.csv" ]]; then
  awk -F, 'NR == 1 || $1 == "http_reqs" || $1 == "related_exposed"' "$RUN_DIR/k6-timeseries.csv" > "$RUN_DIR/k6-timeseries.tmp" \
    && mv "$RUN_DIR/k6-timeseries.tmp" "$RUN_DIR/k6-timeseries.csv"
fi

case "$rc" in
  0) outcome="released" ;;
  1) outcome="reduced" ;;
  3) outcome="held" ;;
  *) outcome="failed" ;;
esac
reason="$(grep -s -m1 -E ',(held|guardrail_broken|audience_mismatch|released),' "$RUN_DIR/events.csv" | cut -d, -f3- | tr -d '"' || true)"
if [[ -n "${OUTCOME_FILE:-}" ]]; then
  mkdir -p "$(dirname "$OUTCOME_FILE")"
  printf 'run_dir=%s\nscenario=%s\nexpected=%s\noutcome=%s\nreason=%s\n' \
    "campaigns/rollout-release/beta/results/$RUN_ID" "$SCENARIO" \
    "$([[ $rc -eq $expected ]] && echo yes || echo no)" "$outcome" "$reason" > "$OUTCOME_FILE"
fi

sleep "${COOL_DOWN_SECONDS:-30}"                             # protocol, section 4.3
if [[ "$rc" -eq "$expected" ]]; then
  log "Outcome as expected ($outcome); evidence in $RUN_DIR"
  exit 0
fi
log "UNEXPECTED outcome: beta.sh exit $rc ($outcome), expected $expected; evidence in $RUN_DIR"
exit 1
