#!/usr/bin/env bash
# Official campaign (protocol v1.0-frozen) of the canary (ISSUE-20 / #49) and of the beta release (ISSUE-22 / #51):
# every scenario REPETITIONS times on the canary stack. It goes on where it stopped: a run with the frozen protocol, from
# a clean repository and with the expected outcome is not repeated.
# Usage: run-official.sh <stable-image> <candidate-image> [filter]      filter: regular expression on "<campaign> <scenario>"
# The candidate has the beta feature and is also the image of the beta runs. About 2 h, and 4 GB free in Docker.
# Env:   REPETITIONS (3), AUTHN_IMAGE, and the ones of run-canary.sh and run-beta.sh
set -uo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
(( $# >= 2 )) || { sed -n '5p' "$0" | sed 's/^# *//' >&2; exit 2; }
export STABLE_IMAGE="$1"; candidate="$2"; filter="${3:-.}"; failed=0
outcome="$(mktemp)"; trap 'rm -f "$outcome"' EXIT; export OUTCOME_FILE="$outcome"

measured() {                                               # measured <campaign> <scenario> <repetition>
  local dir
  for dir in "$here/$1/results/"*_"$1-$2_r$3"; do
    [[ -f "$dir/summary.md" && ! -f "$dir/unexpected" ]] && grep -q '"protocol_version": "v1.0-frozen"' "$dir/run-meta.json" \
      && grep -q '"dirty": false' "$dir/run-meta.json" && return 0
  done
  return 1
}

for r in $(seq 1 "${REPETITIONS:-3}"); do
  # The success comes last: it leaves the candidate live, and the stack has to be created again
  for item in "canary induced-failure" "canary not-ready" "canary success" "beta low-usage" "beta guardrail-breach" "beta success"; do
    [[ "$item" =~ $filter ]] || continue
    read -r campaign scenario <<< "$item"
    measured "$campaign" "$scenario" "$r" && continue
    echo "[official] $(date -u +%H:%M:%SZ) $item r$r"
    : > "$outcome"                                           # a run that does not start must not mark the one before it
    if ! "$here/$campaign/run-$campaign.sh" "$scenario" "$candidate" "$r"; then
      failed=1; echo "[official] $(date -u +%H:%M:%SZ) UNEXPECTED $item r$r"
      dir="$(sed -n 's/^run_dir=//p' "$outcome")"; [[ -z "$dir" ]] || touch "$here/../../$dir/unexpected"
    fi
  done
done
exit "$failed"
