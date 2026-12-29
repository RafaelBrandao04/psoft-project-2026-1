#!/usr/bin/env bash
# Runs the post-deploy suite (ISSUE-17 / #46) as the dark and post-switch validation of blue-green.sh
# (ISSUE-19 / #48, ODSOFT 3.8): translates the variables set by blue-green.sh into arguments of
# post_deploy_validation.py for lms-authnusers.
#
# Usage: blue-green-validation.sh
# Env:   TARGET_URL, SLOT_HEADER ("X-LMS-Slot: green", optional for public checks), EXPECTED_RELEASE,
#        PROBE_COUNT (default 2), MAX_LATENCY_MS (optional), JUNIT_XML (optional), JSON_REPORT (optional),
#        LMS_READER_USER/PASSWORD, LMS_LIBRARIAN_USER/PASSWORD
# Exit:  0 all checks passed · 1 a check of the target release failed · 2 invalid config or Python unavailable
set -uo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"

# Detect Python 3.8+ portably (Linux / macOS / Windows Git Bash; skips the Windows Store alias)
PYTHON_CMD=()
for candidate in python3 python "py -3"; do
  read -r -a cmd <<< "$candidate"
  if "${cmd[@]}" -c 'import sys; raise SystemExit(sys.version_info < (3, 8))' >/dev/null 2>&1; then
    PYTHON_CMD=("${cmd[@]}")
    break
  fi
done
if [[ ${#PYTHON_CMD[@]} -eq 0 ]]; then
  echo "[blue-green-validation] ERROR: Python 3.8+ is required to run post_deploy_validation.py" >&2
  exit 2
fi

# Accept both PASSWORD (rollout convention) and PASS (validation suite convention)
if [[ -n "${LMS_READER_PASSWORD:-}" ]]; then export LMS_READER_PASS="$LMS_READER_PASSWORD"; fi
if [[ -n "${LMS_LIBRARIAN_PASSWORD:-}" ]]; then export LMS_LIBRARIAN_PASS="$LMS_LIBRARIAN_PASSWORD"; fi

args=(
  --env "${VALIDATION_ENV:-blue-green}"
  --service lms-authnusers
  --no-default-service-urls
  --probe-count "${PROBE_COUNT:-2}"
  --retries "${VALIDATION_RETRIES:-5}"
  --retry-interval "${VALIDATION_RETRY_INTERVAL:-1}"
  --gateway-url "${TARGET_URL:-http://localhost:${BG_GATEWAY_PORT:-8130}}"
)

if [[ -n "${SLOT_HEADER:-}" ]]; then args+=(--header "$SLOT_HEADER"); fi
if [[ -n "${EXPECTED_RELEASE:-}" ]]; then args+=(--expected-release "$EXPECTED_RELEASE"); fi
if [[ -n "${MAX_LATENCY_MS:-}" ]]; then args+=(--max-latency-ms "$MAX_LATENCY_MS"); fi
if [[ -n "${INJECT_FAILURE:-}" ]]; then args+=(--inject-failure "$INJECT_FAILURE"); fi
if [[ -n "${JUNIT_XML:-}" ]]; then args+=(--junit-xml "$JUNIT_XML"); fi
if [[ -n "${JSON_REPORT:-}" ]]; then args+=(--json-report "$JSON_REPORT"); fi

exec "${PYTHON_CMD[@]}" "$HERE/post_deploy_validation.py" "${args[@]}"
