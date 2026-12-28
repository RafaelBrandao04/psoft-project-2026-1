#!/usr/bin/env bash
# The whole availability campaign (ISSUE-27 / #56): every scenario, REPETITIONS times, before and after the resilient
# configuration where the campaign compares them. A run that already has a result.json is skipped, so an interrupted
# campaign continues where it stopped. Ends with results/campaign-summary.md.
#
# Usage: run-campaign.sh <lms-books-image> [scenario-filter-regex]
# Env:   IMAGE_BEFORE (lms-books without the drain, whose query replicas consume events they cannot write), REPETITIONS (2)
set -uo pipefail
source "$(dirname "$0")/lib.sh"
IMAGE="${1:-}"; FILTER="${2:-.}"
[[ -n "$IMAGE" ]] || { sed -n '6,7p' "$0" >&2; exit 2; }
IMAGE_BEFORE="${IMAGE_BEFORE:-ghcr.io/rafaelbrandao04/lms-books:2.0.2-c0c29b8}"
REPS="${REPETITIONS:-2}"
PY="$(command -v python3 || command -v python)"; "$PY" -c '' 2>/dev/null || PY="$(command -v python)"
export PYTHONIOENCODING=utf-8
failed=0

run() {                                                    # run <label> <scenario> <image> [VAR=value]...
  local label="$1" scenario="$2" image="$3" r; shift 3
  [[ "$label" =~ $FILTER ]] || return 0
  for r in $(seq 1 "$REPS"); do
    compgen -G "$AVAIL_DIR/results/*_${label}_r$r/result.json" >/dev/null && continue
    env "$@" "$AVAIL_DIR/run-availability.sh" "$scenario" "$image" "$r" || { log "FAILED $label r$r"; failed=1; }
    sleep 10                                               # with the environment check and the warm-up, the cool-down
  done
}

# Before: the published images and the gateway as they were
run replica-kill-books-query-1replica-before replica-kill "$IMAGE_BEFORE" RESILIENCE=off REPLICAS=1
run replica-kill-books-query-before          replica-kill "$IMAGE_BEFORE" RESILIENCE=off
run auth-down-before                         auth-down "$IMAGE_BEFORE" RESILIENCE=off
run mongo-down-before                        mongo-down "$IMAGE_BEFORE" RESILIENCE=off
run health-rollback-before                   health-rollback "$IMAGE_BEFORE" RESILIENCE=off
run service-update-before                    service-update "$IMAGE_BEFORE" RESILIENCE=off "UPDATE_IMAGE=$IMAGE"
# After: read retry, short dial timeout, more frequent health checks, drain, and a query replica that only consumes
# events while it reaches its MongoDB
run replica-kill-books-query replica-kill       "$IMAGE"
run replica-kill-readers     replica-kill       "$IMAGE" TARGET=readers
run broker-down              broker-down        "$IMAGE"
run auth-down                auth-down          "$IMAGE"
run mongo-down               mongo-down         "$IMAGE"
run mongo-empty              mongo-empty        "$IMAGE"
run health-rollback          health-rollback    "$IMAGE"
run undetected-release       undetected-release "$IMAGE"
run service-update           service-update     "$IMAGE"
# The supplied lms-books, without the Outbox
if [[ "broker-down-dual-write" =~ $FILTER ]]; then
  for r in $(seq 1 "$REPS"); do
    compgen -G "$AVAIL_DIR/results/*_broker-down-dual-write_r$r/result.json" >/dev/null && continue
    "$PY" "$(host_path "$AVAIL_DIR/baseline_dual_write.py")" --gateway "$GATEWAY_URL" --repetition "$r" \
      || { log "FAILED dual write r$r"; failed=1; }
  done
fi
# Last: Docker Desktop can keep the published port of the gateway stalled for minutes after it
run gateway-kill             gateway-kill       "$IMAGE"
"$PY" "$(host_path "$AVAIL_DIR/aggregate.py")"
exit "$failed"
