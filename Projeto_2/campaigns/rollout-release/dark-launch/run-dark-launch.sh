#!/usr/bin/env bash
# One measured run of the dark launch and of the kill switch of lms-lendings, with real lendings going on (ISSUE-21 /
# #50, ODSOFT 4.3). About 1.5 minutes. What is checked is in dark_launch.py. The feature ends as it started: dark and on.
#   run-dark-launch.sh <environment> [repetition]
# Env: AUTHOR, LMS_LIBRARIAN_USER / LMS_LIBRARIAN_PASSWORD. Exit 0 when every check passes.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"; infra="$here/../../../infra/environments"
source "$infra/lib.sh"
(( $# >= 1 )) || { sed -n '4p' "$0" | sed 's/^# *//' >&2; exit 2; }
environment="$1"; rep="${2:-1}"; load_environment "$environment"
RUN_DIR="$here/results/$(date -u +%Y%m%d-%H%M%S)_dark-launch_r$rep"; mkdir -p "$RUN_DIR"
source "$here/../lending-lib.sh"
prepare_copies
"$CAMPAIGNS/common/collect-meta.sh" --campaign rollout-release --scenario dark-launch-kill-switch --env "$environment" \
  --repetition "$rep" --orchestrator swarm --filter "$STACK" --author "${AUTHOR:-Gonçalo Neto}" \
  --output "$RUN_DIR/run-meta.json" >/dev/null
trap '"$infra/replica-probe.sh" down "$environment"; docker rm -f "$STACK-k6" >/dev/null 2>&1 || true' EXIT
replicas="$("$infra/replica-probe.sh" up "$environment" lms-lendings)"
start_traffic; sleep 8
result=0
# 127.0.0.1: "localhost" tries ::1 first, and on Windows that adds time to each new connection
"$PY" "$here/dark_launch.py" --gateway-url "${GATEWAY_URL/localhost/127.0.0.1}" --service "${STACK}_lendings" \
  --run-dir "$(host_path "$RUN_DIR")" $(sed 's/^lms-lendings=/--replica /' <<< "$replicas") | tee "$RUN_DIR/dark-launch.log" || result=1
stop_traffic
"$PY" "$CAMPAIGNS/common/summarize-run.py" --run-dir "$RUN_DIR" >/dev/null
exit "$result"
