#!/usr/bin/env bash
# One measured run of the Blue/Green rollout of lms-authnusers (ISSUE-19 / #48, ODSOFT 3.8 + complementary 4.1,
# campaign C-ROLLOUT-REL of measurement-protocol.md):
#   - collects metadata (run-meta.json) and 1 s container telemetry (container-metrics.csv);
#   - runs a separate 30 s warm-up (excluded from k6-summary.json per protocol §4.3);
#   - sustains continuous open-loop k6 traffic from PRE_SECONDS before until POST_SECONDS after the rollout;
#   - executes infra/rollout/blue-green/blue-green.sh (dark validation #46, atomic cutover, warm standby / rollback);
#   - summarizes results (summary.md / summary.json) and redacts any JWT from k6-summary.json.
#
# Usage: run-blue-green.sh [--dry-run] <success|dark-validation-failure|not-ready|post-switch-rollback> <candidate-image> [repetition]
# Scenarios:
#   success                  clean Blue -> Green cutover + drain (expected: blue-green.sh exit 0)
#   dark-validation-failure  candidate gets SERVER_MAXHTTPREQUESTHEADERSIZE=768B (health checks UP, JWT requests 400);
#                            rejected in dark validation before cutover -> 0 user requests affected (expected: exit 1)
#   not-ready                candidate gets SPRING_DATASOURCE_DRIVER_CLASS_NAME=invalid.Driver; never becomes ready ->
#                            aborted before cutover -> 0 user requests affected (expected: exit 1)
#   post-switch-rollback     clean cutover to Green (Blue kept warm in standby), followed by induced post-switch
#                            validation failure -> immediate switch-back to warm Blue (expected: exit 1)
#
# Env: STABLE_IMAGE (default lms-authnusers:local), RATE (10 req/s), WARMUP_SECONDS (30), PRE_SECONDS (30),
#      POST_SECONDS (30), COOL_DOWN_SECONDS (30), FAULT_ENV, K6_IMAGE (grafana/k6:0.54.0), PROTOCOL_VERSION (v1.0-frozen),
#      ENV_NAME (blue-green-swarm-local), AUTHOR ("Daniel Silva"), OUTCOME_FILE (optional, for Jenkins).
# Exit: 0 when outcome matches the scenario expectation; 1 on unexpected outcome; 2 on usage/setup error.
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
P2="$(cd "$HERE/../../.." && pwd)"
BG="$P2/infra/rollout/blue-green"
COMMON="$P2/campaigns/common"
source "$BG/lib.sh"

DRY_RUN=0
if [[ "${1:-}" == "--dry-run" ]]; then
  DRY_RUN=1
  shift
fi

SCENARIO="${1:-}"
IMAGE="${2:-}"
REP="${3:-1}"

usage() {
  echo "Usage: $0 [--dry-run] <success|dark-validation-failure|not-ready|post-switch-rollback> <candidate-image> [repetition]" >&2
  exit 2
}

case "$SCENARIO" in
  success)
    expected=0
    fault=""
    post_inject="none"
    ;;
  dark-validation-failure)
    expected=1
    fault="${FAULT_ENV:-SERVER_MAXHTTPREQUESTHEADERSIZE=768B}"
    post_inject="none"
    ;;
  not-ready)
    expected=1
    fault="${FAULT_ENV:-SPRING_DATASOURCE_DRIVER_CLASS_NAME=invalid.Driver}"
    post_inject="none"
    export READY_TIMEOUT="${READY_TIMEOUT:-90}"
    ;;
  post-switch-rollback)
    expected=1
    fault=""
    post_inject="${POST_SWITCH_INJECT_FAILURE:-functional-mismatch}"
    ;;
  *)
    usage
    ;;
esac
[[ -n "$IMAGE" ]] || usage

STABLE_IMAGE="${STABLE_IMAGE:-lms-authnusers:local}"
STABLE_REPLICAS="${STABLE_REPLICAS:-2}"
RATE="${RATE:-10}"
WARMUP_SECONDS="${WARMUP_SECONDS:-30}"
PRE_SECONDS="${PRE_SECONDS:-30}"
POST_SECONDS="${POST_SECONDS:-30}"
K6_IMAGE="${K6_IMAGE:-grafana/k6:0.54.0}"
K6_RUNNER="${K6_RUNNER:-auto}"
PROTOCOL_VERSION="${PROTOCOL_VERSION:-v1.0-frozen}"
ENV_NAME="${ENV_NAME:-blue-green-swarm-local}"
AUTHOR="${AUTHOR:-Daniel Silva}"
RUN_ID="$(date -u +%Y%m%d-%H%M%S)_blue-green-${SCENARIO}_r${REP}"
RUN_DIR="${RUN_DIR_OVERRIDE:-$HERE/results/$RUN_ID}"

resolve_k6_mode() {
  case "$K6_RUNNER" in
    docker|native) echo "$K6_RUNNER"; return 0 ;;
    auto)
      # On Windows Git Bash, kill -INT terminates native k6.exe without flushing k6-summary.json;
      # running k6 in Docker lets `docker stop -t 60` flush summary and CSV cleanly.
      case "$(uname -s 2>/dev/null || echo unknown)" in
        MINGW*|MSYS*|CYGWIN*) echo docker ;;
        *)
          # Native only in the version of K6_IMAGE: runs made with different k6 versions are not comparable
          if [[ "$(k6 version 2>/dev/null)" == *"v${K6_IMAGE##*:} "* ]]; then echo native; else echo docker; fi
          ;;
      esac
      ;;
    *) die "Invalid K6_RUNNER '$K6_RUNNER' (expected auto|docker|native)" ;;
  esac
}

K6_MODE="$(resolve_k6_mode)"
# On Linux the k6 user of the image cannot write to a folder of the host user
K6_USER=()
[[ "$(uname -s)" == Linux ]] && K6_USER=(--user "$(id -u):$(id -g)")

if [[ "$DRY_RUN" == "1" ]]; then
  echo "[dry-run] scenario=$SCENARIO expected_exit=$expected rep=$REP env=$ENV_NAME protocol=$PROTOCOL_VERSION"
  echo "[dry-run] stable=$STABLE_IMAGE candidate=$IMAGE gateway=$GATEWAY_URL rate=${RATE}rps k6_mode=$K6_MODE"
  echo "[dry-run] warmup=${WARMUP_SECONDS}s pre=${PRE_SECONDS}s post=${POST_SECONDS}s"
  echo "[dry-run] fault=${fault:-none} post_switch_inject=$post_inject run_dir=$RUN_DIR"
  exit 0
fi

# Detect Python 3.8+ portably (skips dead Windows Store alias)
PYTHON_CMD=()
for candidate in python3 python "py -3"; do
  read -r -a cmd <<< "$candidate"
  if "${cmd[@]}" -c 'import sys; raise SystemExit(sys.version_info < (3, 8))' >/dev/null 2>&1; then
    PYTHON_CMD=("${cmd[@]}")
    break
  fi
done

if [[ -n "${OUTCOME_FILE:-}" ]]; then rm -f "$OUTCOME_FILE"; fi

# Ensure identical starting state in every repetition: stable image live in blue slot (N/N) and green at 0/0
live="$(live_slot || true)"
if [[ "$live" != "blue" \
   || "$(label_of "$(svc blue)" lms.release)" != "$(release_of "$STABLE_IMAGE")" \
   || "$(replicas_of blue)" != "${STABLE_REPLICAS}/${STABLE_REPLICAS}" \
   || "$(replicas_of green)" != "0/0" ]]; then
  log "Recreating Blue/Green stack with $STABLE_IMAGE live in blue slot (${STABLE_REPLICAS} replicas, green 0)"
  RECREATE=1 STABLE_REPLICAS="$STABLE_REPLICAS" "$BG/stack-up.sh" "$STABLE_IMAGE"
fi

mkdir -p "$RUN_DIR"
CANDIDATE_IMAGE_ID="$(docker image inspect --format '{{.Id}}' "$IMAGE" 2>/dev/null || true)"
CANDIDATE_IMAGE_ID="${CANDIDATE_IMAGE_ID:-unknown}"
log "Run $RUN_ID (scenario=$SCENARIO, stable=$STABLE_IMAGE, candidate=$IMAGE, candidate_image_id=$CANDIDATE_IMAGE_ID${fault:+, fault=$fault})"

redact_jwt_file() {                                        # redact_jwt_file <path>
  local target="$1"
  [[ -f "$target" ]] || return 0
  sed -E 's/eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+/[redacted]/g' "$target" > "${target}.tmp" \
    && mv "${target}.tmp" "$target"
}

# Separate warm-up phase excluded from k6-summary.json (measurement-protocol.md §4.3)
run_k6_warmup() {
  (( WARMUP_SECONDS > 0 )) || return 0
  log "Running separate ${WARMUP_SECONDS}s warm-up (mode=$K6_MODE, excluded from k6-summary.json)"
  if [[ "$K6_MODE" == "native" ]]; then
    BASE_URL="$GATEWAY_URL" RATE="$RATE" DURATION="${WARMUP_SECONDS}s" \
      k6 run --quiet "$HERE/blue-green-traffic.js" >/dev/null
  else
    docker run --rm --add-host host.docker.internal:host-gateway \
      -v "$(host_path "$P2/campaigns"):/scripts:ro" \
      -e "BASE_URL=http://host.docker.internal:${GATEWAY_PORT}" \
      -e "RATE=$RATE" -e "DURATION=${WARMUP_SECONDS}s" \
      "$K6_IMAGE" run --quiet /scripts/rollout-release/blue-green/blue-green-traffic.js >/dev/null
  fi
}

run_k6_warmup

METRICS_PID=""
K6_PID=""

cleanup() {
  local rc=$?
  if [[ "$K6_MODE" == "native" && -n "$K6_PID" ]] && kill -0 "$K6_PID" 2>/dev/null; then
    kill -INT "$K6_PID" 2>/dev/null || true
    wait "$K6_PID" 2>/dev/null || true
  elif [[ "$K6_MODE" == "docker" ]]; then
    docker rm -f "${STACK}-k6" >/dev/null 2>&1 || true
  fi
  if [[ -n "$METRICS_PID" ]] && kill -0 "$METRICS_PID" 2>/dev/null; then
    touch "$RUN_DIR/.stop"
    wait "$METRICS_PID" 2>/dev/null || true
    rm -f "$RUN_DIR/.stop"
  fi
  redact_jwt_file "$RUN_DIR/k6-summary.json"
  redact_jwt_file "$RUN_DIR/k6.log"
  exit "$rc"
}
trap cleanup EXIT

if [[ ${#PYTHON_CMD[@]} -gt 0 ]]; then
  K6_VERSION_USED="$([[ "$K6_MODE" == native ]] && k6 version | head -1 || echo "$K6_IMAGE (Docker)")" \
  "$COMMON/collect-meta.sh" \
    --campaign rollout-release \
    --scenario "blue-green-$SCENARIO" \
    --env "$ENV_NAME" \
    --repetition "$REP" \
    --filter "$STACK" \
    --protocol-version "$PROTOCOL_VERSION" \
    --author "$AUTHOR" \
    --notes "candidate=$IMAGE; candidate_image_id=$CANDIDATE_IMAGE_ID" \
    --output "$RUN_DIR/run-meta.json" >/dev/null || log "WARNING: collect-meta.sh failed"

  "$COMMON/collect-metrics.sh" \
    --output "$RUN_DIR/container-metrics.csv" \
    --interval 1 \
    --mode swarm \
    --filter "$STACK" \
    --probe "gateway=$TRAEFIK_API/ping" \
    --stop-file "$RUN_DIR/.stop" > "$RUN_DIR/collect-metrics.log" 2>&1 &
  METRICS_PID=$!
else
  log "WARNING: Python 3.8+ not found; skipping run-meta.json, container-metrics.csv and summary.md"
fi

# Start continuous k6 measurement traffic (open-loop constant-arrival-rate)
if [[ "$K6_MODE" == "native" ]]; then
  BASE_URL="$GATEWAY_URL" RATE="$RATE" DURATION=20m \
    k6 run --quiet --summary-trend-stats="avg,min,med,max,p(90),p(95),p(99)" \
      --summary-export="$RUN_DIR/k6-summary.json" \
      --out "csv=$RUN_DIR/k6-timeseries.csv" \
      "$HERE/blue-green-traffic.js" > "$RUN_DIR/k6.log" 2>&1 &
  K6_PID=$!
else
  docker rm -f "${STACK}-k6" >/dev/null 2>&1 || true
  docker run -d --name "${STACK}-k6" ${K6_USER[@]+"${K6_USER[@]}"} --add-host host.docker.internal:host-gateway \
    -v "$(host_path "$P2/campaigns"):/scripts:ro" \
    -v "$(host_path "$RUN_DIR"):/results" \
    -e "BASE_URL=http://host.docker.internal:${GATEWAY_PORT}" \
    -e "RATE=$RATE" -e DURATION=20m \
    "$K6_IMAGE" run --quiet --summary-trend-stats="avg,min,med,max,p(90),p(95),p(99)" \
    --summary-export="/results/k6-summary.json" \
    --out "csv=/results/k6-timeseries.csv" \
    /scripts/rollout-release/blue-green/blue-green-traffic.js >/dev/null
fi

log "k6 measurement started ($RATE req/s, mode=$K6_MODE); waiting ${PRE_SECONDS}s pre-transition window"
sleep "$PRE_SECONDS"

set +e
CANDIDATE_ENV="$fault" \
POST_SWITCH_INJECT_FAILURE="$post_inject" \
RUN_DIR="$RUN_DIR" \
  "$BG/blue-green.sh" deploy "$IMAGE" 2>&1 | tee "$RUN_DIR/blue-green.log"
rc=${PIPESTATUS[0]}
set -e

log "Blue/Green rollout finished (exit $rc); waiting ${POST_SECONDS}s post-transition window"
sleep "$POST_SECONDS"

# Stop k6 cleanly so summary-export is flushed
if [[ "$K6_MODE" == "native" ]]; then
  kill -INT "$K6_PID" 2>/dev/null || true
  wait "$K6_PID" || true
  K6_PID=""
else
  docker stop -t 60 "${STACK}-k6" >/dev/null
  docker logs "${STACK}-k6" > "$RUN_DIR/k6.log" 2>&1 || true
  docker rm "${STACK}-k6" >/dev/null
fi

if [[ -n "$METRICS_PID" ]]; then
  touch "$RUN_DIR/.stop"
  wait "$METRICS_PID" || true
  rm -f "$RUN_DIR/.stop"
  METRICS_PID=""
fi

# Redact JWTs returned by setup() before committing results to Git
redact_jwt_file "$RUN_DIR/k6-summary.json"
redact_jwt_file "$RUN_DIR/k6.log"

# Keep only http_reqs rows in k6-timeseries.csv so the repository stays compact
if [[ -f "$RUN_DIR/k6-timeseries.csv" ]]; then
  awk -F, 'NR == 1 || $1 == "http_reqs"' "$RUN_DIR/k6-timeseries.csv" > "$RUN_DIR/k6-timeseries.tmp" \
    && mv "$RUN_DIR/k6-timeseries.tmp" "$RUN_DIR/k6-timeseries.csv"
fi

if [[ ${#PYTHON_CMD[@]} -gt 0 ]]; then
  "${PYTHON_CMD[@]}" "$COMMON/summarize-run.py" --run-dir "$RUN_DIR" >/dev/null \
    || log "WARNING: summarize-run.py failed"
fi

# Write machine-readable outcome for Jenkinsfile
if [[ -n "${OUTCOME_FILE:-}" ]]; then
  ev="$RUN_DIR/events.csv"
  outcome="failed before rollout"
  if grep -qs ',promoted,' "$ev"; then
    outcome="promoted"
  elif grep -qs ',switchback_completed,' "$ev"; then
    outcome="rolled-back"
  elif grep -qs ',dark_validation_failed,' "$ev"; then
    outcome="aborted (dark validation failed)"
  elif grep -qs ',dark_not_ready,' "$ev"; then
    outcome="aborted (dark not ready)"
  fi
  reason="$(grep -s -m1 -E ',(fault_detected|dark_validation_failed|dark_not_ready),' "$ev" | cut -d, -f3- | tr -d '"' || true)"
  mkdir -p "$(dirname "$OUTCOME_FILE")"
  printf 'run_dir=%s\nscenario=%s\nexpected=%s\noutcome=%s\nreason=%s\n' \
    "campaigns/rollout-release/blue-green/results/$RUN_ID" \
    "$SCENARIO" \
    "$([[ $rc -eq $expected ]] && echo yes || echo no)" \
    "$outcome" \
    "$reason" > "$OUTCOME_FILE"
fi

sleep "${COOL_DOWN_SECONDS:-30}"                             # protocol, section 4.3
if [[ "$rc" -eq "$expected" ]]; then
  log "Outcome matched expectation (exit $rc); evidence saved in $RUN_DIR"
  exit 0
fi
log "UNEXPECTED outcome: blue-green.sh exited $rc (expected $expected); evidence in $RUN_DIR"
exit 1
