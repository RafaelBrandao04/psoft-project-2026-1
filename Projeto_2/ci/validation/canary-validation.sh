#!/usr/bin/env bash
# Runs the post-deploy suite (ISSUE-17 / #46) as the release validation of canary.sh (ISSUE-20 / #49): translates the
# variables that canary.sh sets into arguments of post_deploy_validation.py.
#
# Usage: canary-validation.sh           env: TARGET_URL, CANARY_HEADER ("Name: value"), EXPECTED_RELEASE,
#                                            PROBE_ISBN, LMS_READER_USER/PASSWORD, LMS_LIBRARIAN_USER/PASSWORD
# Exit:  0 all checks passed · 1 a check of the release failed · 2 the suite could not run (login failed)
#
# Without Python 3.8+ it runs validate-release.sh, which has the same contract.
set -uo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"

# Each candidate is executed: on Windows 'python3' may be only the Microsoft Store shortcut, which does not run
PYTHON_CMD=()
for candidate in python3 python "py -3"; do
  read -r -a cmd <<< "$candidate"
  if "${cmd[@]}" -c 'import sys; raise SystemExit(sys.version_info < (3, 8))' >/dev/null 2>&1; then
    PYTHON_CMD=("${cmd[@]}")
    break
  fi
done
if [[ ${#PYTHON_CMD[@]} -eq 0 ]]; then
  echo "[validate] no Python 3.8+ here: running validate-release.sh instead of the post-deploy suite"
  exec "$HERE/../../infra/rollout/canary/validate-release.sh"
fi

# canary.sh and validate-release.sh say PASSWORD, the suite says PASS
if [[ -n "${LMS_READER_PASSWORD:-}" ]]; then export LMS_READER_PASS="$LMS_READER_PASSWORD"; fi
if [[ -n "${LMS_LIBRARIAN_PASSWORD:-}" ]]; then export LMS_LIBRARIAN_PASS="$LMS_LIBRARIAN_PASSWORD"; fi

# One copy is added to the book reserved for it (created by stack-up.sh): database and Outbox of the command side.
# Two probes per check, one for each replica of the candidate.
args=(--env canary --service lms-books --no-default-service-urls --probe-count 2 --retries 5 --retry-interval 1
      --gateway-url "${TARGET_URL:-http://localhost:${CANARY_GATEWAY_PORT:-8100}}"
      --write-probe-isbn "${PROBE_ISBN:-9780306406157}")
if [[ -n "${CANARY_HEADER:-}" ]]; then args+=(--header "$CANARY_HEADER"); fi
if [[ -n "${EXPECTED_RELEASE:-}" ]]; then args+=(--expected-release "$EXPECTED_RELEASE"); fi

exec "${PYTHON_CMD[@]}" "$HERE/post_deploy_validation.py" "${args[@]}"
