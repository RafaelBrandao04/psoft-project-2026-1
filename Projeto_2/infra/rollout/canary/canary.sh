#!/usr/bin/env bash
# Canary rollout of lms-books with automatic revocation (ISSUE-20 / #49, ODSOFT 3.8 and 4.2).
#
#   1. Deploys <candidate-image> to the idle slot (blue or green) with no exposure and waits until Swarm and
#      Traefik see every replica ready. A candidate that never gets ready is removed before any exposure.
#   2. For each step of STEPS (default 10 25 50 100 %): sets the weights of the live/candidate slots in Traefik,
#      runs the release validation against the candidate (canary header) and observes the real traffic for
#      OBSERVE_SECONDS, comparing the candidate with the live slot (guardrails on Traefik's metrics).
#   3. Any failed check revokes the release: weights back to 100 % live, verification that the candidate gets no
#      requests and that the live release passes the validation, candidate scaled to 0. Exit 1.
#   4. After the last step the candidate becomes the live slot and the previous one is drained and scaled to 0.
#
# Usage: canary.sh <candidate-image>
# Env:   STEPS ("10 25 50 100"), OBSERVE_SECONDS (30), CANARY_REPLICAS (2), READY_TIMEOUT (300),
#        MIN_REQUESTS (20, query side; the command side is judged from MIN_COMMAND_REQUESTS=5),
#        MAX_5XX_RATE (0.01), MAX_4XX_DELTA (0.05), MAX_LATENCY_RATIO (2.0), LATENCY_FLOOR_MS (200),
#        EXTENSIONS (2 extra windows when there is too little traffic), VALIDATION_CMD (the post-deploy suite of #46),
#        CANARY_ENV ("KEY=value ..." extra environment of the candidate, e.g. an induced fault),
#        DRAIN_SECONDS (10), RUN_DIR (evidence: events.csv, canary-steps.csv, validation logs),
#        RESOLVE_IMAGE (never|always) and the stack variables of lib.sh.
set -euo pipefail
source "$(dirname "$0")/lib.sh"

CANDIDATE_IMAGE="${1:-${CANDIDATE_IMAGE:-}}"
[[ -n "$CANDIDATE_IMAGE" ]] || { echo "Usage: $0 <candidate-image>" >&2; exit 2; }
read -r -a STEP_LIST <<<"${STEPS:-10 25 50 100}"
OBSERVE_SECONDS="${OBSERVE_SECONDS:-30}"
CANARY_REPLICAS="${CANARY_REPLICAS:-2}"
READY_TIMEOUT="${READY_TIMEOUT:-300}"
MIN_REQUESTS="${MIN_REQUESTS:-20}"
MIN_COMMAND_REQUESTS="${MIN_COMMAND_REQUESTS:-5}"
MAX_5XX_RATE="${MAX_5XX_RATE:-0.01}"
MAX_4XX_DELTA="${MAX_4XX_DELTA:-0.05}"
MAX_LATENCY_RATIO="${MAX_LATENCY_RATIO:-2.0}"
LATENCY_FLOOR_MS="${LATENCY_FLOOR_MS:-200}"
EXTENSIONS="${EXTENSIONS:-2}"
VALIDATION_CMD="${VALIDATION_CMD:-$CANARY_DIR/../../../ci/validation/canary-validation.sh}"
DRAIN_SECONDS="${DRAIN_SECONDS:-10}"
RESOLVE="${RESOLVE_IMAGE:-never}"
RUN_DIR="${RUN_DIR:-}"
MARK_EVENT="$CANARY_DIR/../../../campaigns/common/mark-event.sh"

RELEASE="$(release_of "$CANDIDATE_IMAGE")"
LIVE="$(live_slot)"
[[ -n "$LIVE" ]] || die "stack $STACK has no live slot: run stack-up.sh first"
CAND="$(other_slot "$LIVE")"
LIVE_RELEASE="$(label_of "$(svc query "$LIVE")" lms.release)"
EXPOSED=0                    # weight currently given to the candidate
DEPLOYED=0                   # the candidate slot was changed by this run
DONE=0                       # promoted, revoked or aborted on purpose
T_FIRST_EXPOSURE=""
WORK="$(mktemp -d)"

if [[ -n "$RUN_DIR" ]]; then
  mkdir -p "$RUN_DIR"
  STEPS_CSV="$RUN_DIR/canary-steps.csv"
  [[ -f "$STEPS_CSV" ]] || echo "timestamp_utc,step_pct,role,live_requests,candidate_requests,live_5xx_rate,candidate_5xx_rate,live_4xx_rate,candidate_4xx_rate,live_mean_ms,candidate_mean_ms,verdict" > "$STEPS_CSV"
fi
event() { [[ -n "$RUN_DIR" && -x "$MARK_EVENT" ]] && "$MARK_EVENT" "$RUN_DIR" "$1" "${2:-}" >/dev/null; log "event $1${2:+: $2}"; }

# --- Validation -------------------------------------------------------------------------------------------------

# run_validation <label> canary|public: 0 passed, 1 failed. Exit code 2 of the suite (it could not run, e.g. the
# login failed) is retried twice; if it persists the release is treated as failed (fail-safe).
run_validation() {
  local label="$1" mode="$2" rc attempt out
  local logf="$WORK/validation.log"; [[ -n "$RUN_DIR" ]] && logf="$RUN_DIR/validation-$label.log"
  for attempt in 1 2 3; do
    if [[ "$mode" == "canary" ]]; then
      TARGET_URL="$GATEWAY_URL" CANARY_HEADER="$CANARY_HEADER_NAME: $CANARY_HEADER_VALUE" \
        EXPECTED_RELEASE="$RELEASE" "$VALIDATION_CMD" > "$logf" 2>&1 && rc=0 || rc=$?
    else
      TARGET_URL="$GATEWAY_URL" CANARY_HEADER="" EXPECTED_RELEASE="" "$VALIDATION_CMD" > "$logf" 2>&1 && rc=0 || rc=$?
    fi
    sed 's/^/    /' "$logf"
    [[ "$rc" -eq 2 && "$attempt" -lt 3 ]] || break
    log "validation could not run (attempt $attempt), retrying in 5 s"; sleep 5
  done
  return $(( rc == 0 ? 0 : 1 ))
}

# --- Guardrails -------------------------------------------------------------------------------------------------

BASE_DIR="$WORK/baseline"; mkdir -p "$BASE_DIR"   # last rates of the live slot, for the 100 % step

# judge_role <role> <before> <after> <step>: prints the comparison; returns 0 pass, 1 fail, 3 too little traffic
judge_role() {
  local role="$1" before="$2" after="$3" step="$4" l c
  l="books-$role-$LIVE@swarm"; c="books-$role-$CAND@swarm"
  local lr cr l5 c5 l4 c4 ls cs
  lr="$(metric_delta "$before" "$after" traefik_service_requests_total "$l")"
  cr="$(metric_delta "$before" "$after" traefik_service_requests_total "$c")"
  l5="$(metric_delta "$before" "$after" traefik_service_requests_total "$l" '5[0-9][0-9]')"
  c5="$(metric_delta "$before" "$after" traefik_service_requests_total "$c" '5[0-9][0-9]')"
  l4="$(metric_delta "$before" "$after" traefik_service_requests_total "$l" '4[0-9][0-9]')"
  c4="$(metric_delta "$before" "$after" traefik_service_requests_total "$c" '4[0-9][0-9]')"
  ls="$(metric_delta "$before" "$after" traefik_service_request_duration_seconds_sum "$l")"
  cs="$(metric_delta "$before" "$after" traefik_service_request_duration_seconds_sum "$c")"
  local min="$MIN_REQUESTS"; [[ "$role" == "command" ]] && min="$MIN_COMMAND_REQUESTS"
  # At 100 % the live slot has no traffic: the candidate is compared with the live rates of the previous step
  local live_label="live"
  if [[ "$(awk -v n="$lr" 'BEGIN { print (n < 1) }')" == "1" && -f "$BASE_DIR/$role" ]]; then
    read -r lr l5 l4 ls < "$BASE_DIR/$role"; live_label="live (previous step)"
  fi
  local verdict
  verdict="$(awk -v lr="$lr" -v cr="$cr" -v l5="$l5" -v c5="$c5" -v l4="$l4" -v c4="$c4" -v ls="$ls" -v cs="$cs" \
      -v min="$min" -v m5="$MAX_5XX_RATE" -v d4="$MAX_4XX_DELTA" -v ratio="$MAX_LATENCY_RATIO" \
      -v floor="$LATENCY_FLOOR_MS" 'BEGIN {
        if (cr < min) { printf "INSUFFICIENT"; exit }
        l5r = (lr > 0) ? l5 / lr : 0; c5r = c5 / cr; l4r = (lr > 0) ? l4 / lr : 0; c4r = c4 / cr
        lms = (lr > 0) ? 1000 * ls / lr : 0; cms = 1000 * cs / cr
        why = ""
        lim5 = (2 * l5r > m5) ? 2 * l5r : m5
        if (c5r > lim5) why = why sprintf("5xx %.1f%% > %.1f%%; ", 100 * c5r, 100 * lim5)
        if (c4r > l4r + d4) why = why sprintf("4xx %.1f%% > live %.1f%% + %.0f pp; ", 100 * c4r, 100 * l4r, 100 * d4)
        if (cms > floor && lr > 0 && cms > ratio * lms) why = why sprintf("latency %.0f ms > %.1f x live %.0f ms; ", cms, ratio, lms)
        printf "%s|%.4f|%.4f|%.4f|%.4f|%.1f|%.1f", (why == "" ? "PASS" : "FAIL: " why), l5r, c5r, l4r, c4r, lms, cms
      }')"
  if [[ "$verdict" == "INSUFFICIENT" ]]; then
    log "  $role: candidate got ${cr%.*} requests (< $min): not judged"
    [[ -n "$RUN_DIR" ]] && echo "$(date -u +%Y-%m-%dT%H:%M:%SZ),$step,$role,${lr%.*},${cr%.*},,,,,,,insufficient" >> "$STEPS_CSV"
    return 3
  fi
  local result="${verdict%%|*}" rest="${verdict#*|}"
  IFS='|' read -r l5r c5r l4r c4r lms cms <<<"$rest"
  log "  $role: $live_label ${lr%.*} req (5xx $l5r, 4xx $l4r, ${lms} ms) | candidate ${cr%.*} req (5xx $c5r, 4xx $c4r, ${cms} ms) -> $result"
  [[ -n "$RUN_DIR" ]] && echo "$(date -u +%Y-%m-%dT%H:%M:%SZ),$step,$role,${lr%.*},${cr%.*},$l5r,$c5r,$l4r,$c4r,$lms,$cms,${result%%:*}" >> "$STEPS_CSV"
  [[ "$live_label" == "live" && "$(awk -v n="$lr" 'BEGIN { print (n >= 1) }')" == "1" ]] && echo "$lr $l5 $l4 $ls" > "$BASE_DIR/$role"
  [[ "$result" == PASS ]] && return 0
  GUARDRAIL_REASON="$role ${result#FAIL: }"
  return 1
}

# observe <step>: 0 pass, 1 fail (GUARDRAIL_REASON set)
observe() {
  local step="$1" window=0 before="$WORK/m-before" after="$WORK/m-after" rc_q rc_c
  metrics_snapshot "$before"
  while true; do
    sleep "$OBSERVE_SECONDS"
    metrics_snapshot "$after"
    log "Guardrails after $(( (window + 1) * OBSERVE_SECONDS )) s at $step %"
    judge_role query "$before" "$after" "$step" && rc_q=0 || rc_q=$?
    judge_role command "$before" "$after" "$step" && rc_c=0 || rc_c=$?
    (( rc_q == 1 || rc_c == 1 )) && return 1
    (( rc_q == 0 )) && return 0
    window=$((window + 1))
    if (( window > EXTENSIONS )); then
      GUARDRAIL_REASON="not enough traffic on the candidate to judge it after $(( window * OBSERVE_SECONDS )) s"
      return 1
    fi
    log "  extending the observation (too little traffic on the candidate)"
  done
}

# --- Revocation and promotion -----------------------------------------------------------------------------------

revoke() {
  local reason="$1" t_detect t_withdrawn t_verified
  EXPOSED=0; DONE=1
  t_detect="$(now_s)"
  event fault_detected "$reason"
  log "REVOKING release $RELEASE: $reason"
  apply_weights "$LIVE"
  t_withdrawn="$(now_s)"
  event exposure_withdrawn "weights 100 % $LIVE ($LIVE_RELEASE)"
  # Verify the safe state. Traefik's API shows a new configuration about a second before the routing uses it, so
  # the withdrawal counts when the candidate's request counter stops for VERIFY_QUIET_SECONDS while the live slot
  # keeps serving; t_zero is the last request the candidate got.
  local snap="$WORK/v-snap" c l c_prev=-1 l_at_change=0 t_zero t0 verified="" quiet="${VERIFY_QUIET_SECONDS:-5}"
  t0="$(now_s)"; t_zero="$t0"
  while (( $(now_s) - t0 < 60 )); do
    metrics_snapshot "$snap"
    c="$(slot_requests "$snap" "$CAND")"; l="$(slot_requests "$snap" "$LIVE")"
    if [[ "$c" != "$c_prev" ]]; then c_prev="$c"; t_zero="$(now_s)"; l_at_change="$l"; fi
    if (( $(now_s) - t_zero >= quiet )); then
      if (( l > l_at_change )); then verified="traffic"; else verified="no-traffic"; fi
      break
    fi
    sleep 1
  done
  case "$verified" in
    traffic)    log "Exposure withdrawn: last request on the candidate $(( t_zero - t_detect )) s after the detection; ${quiet} s without requests on it while $LIVE served $(( l - l_at_change ))" ;;
    no-traffic) log "WARNING: no user traffic, so the withdrawal is only confirmed by Traefik's configuration" ;;
    *)          log "WARNING: the candidate kept getting requests for 60 s after the withdrawal" ;;
  esac
  local live_ok=1
  run_validation "revoked-public" public || { live_ok=0; log "WARNING: the live release did not pass the validation after the revocation"; }
  t_verified="$(now_s)"
  if [[ "$verified" == "traffic" && "$live_ok" == 1 ]]; then
    event recovered "100 % on $LIVE: no requests on the candidate since +$(( t_zero - t_detect )) s, live release validated"
  else
    event revocation_unverified "withdrawal=${verified:-failed} live_validation=$live_ok"
  fi
  scale_slot "$CAND" 0
  set_slot_labels "$CAND" lms.slot.state=idle
  local exposed_for="n/a"; [[ -n "$T_FIRST_EXPOSURE" ]] && exposed_for="$(( t_detect - T_FIRST_EXPOSURE )) s"
  log "Release $RELEASE revoked. Exposure until detection: $exposed_for; detection -> weights withdrawn: $(( t_withdrawn - t_detect )) s; -> last request on the candidate: $(( t_zero - t_detect )) s; -> safe state verified: $(( t_verified - t_detect )) s"
}

promote() {
  log "Promoting $RELEASE: slot $CAND becomes live"
  apply_weights "$CAND"
  set_slot_labels "$CAND" lms.slot.state=live
  set_slot_labels "$LIVE" lms.slot.state=draining
  EXPOSED=0; DONE=1          # point of no return: from here a failure must not route back to the old slot
  run_validation "promoted-public" public || log "WARNING: the validation through the public route failed after the promotion"
  log "Draining $LIVE ($LIVE_RELEASE) for $DRAIN_SECONDS s"
  sleep "$DRAIN_SECONDS"
  scale_slot "$LIVE" 0
  set_slot_labels "$LIVE" lms.slot.state=idle
  event promoted "$RELEASE live on $CAND; $LIVE_RELEASE scaled to 0"
  log "Release $RELEASE live on slot $CAND"
}

# Any other way out (error, die, Ctrl+C, Jenkins abort) with the candidate exposed withdraws it (fail-safe); a
# candidate that was deployed but never exposed is scaled back to 0.
finish() {
  local rc=$?
  trap - EXIT
  if (( EXPOSED > 0 && DONE == 0 )); then
    revoke "unexpected stop (exit $rc) during the rollout"; rc=1
  elif (( DEPLOYED == 1 && DONE == 0 )); then
    log "Stopped before any exposure (exit $rc): scaling the candidate back to 0"
    scale_slot "$CAND" 0; set_slot_labels "$CAND" lms.slot.state=idle
  fi
  rm -rf "$WORK"
  exit "$rc"
}
trap finish EXIT
trap 'exit 130' INT TERM

# --- Rollout ----------------------------------------------------------------------------------------------------

log "Canary of $RELEASE on slot $CAND; live slot $LIVE ($LIVE_RELEASE); steps ${STEP_LIST[*]} %"
event canary_started "$RELEASE on $CAND, live $LIVE_RELEASE"

# Environment of the candidate: the extra keys of a previous release of this slot are removed first
prev_keys="$(label_of "$(svc query "$CAND")" lms.extra.env)"
args=(); keys=()
[[ "$RESOLVE" == "never" ]] && args+=(--no-resolve-image)
for k in ${prev_keys//,/ }; do args+=(--env-rm "$k"); done
# The extra keys are removed at the next release of the slot, so they cannot replace a variable of stack.yml
base_env="$(docker service inspect --format '{{range .Spec.TaskTemplate.ContainerSpec.Env}}{{println .}}{{end}}' \
  "$(svc command "$CAND")" "$(svc query "$CAND")")"
for kv in ${CANARY_ENV:-}; do
  k="${kv%%=*}"
  if grep -q "^$k=" <<<"$base_env" && [[ ",$prev_keys," != *",$k,"* ]]; then
    die "CANARY_ENV cannot override $k, a variable of stack.yml"
  fi
  args+=(--env-add "$kv"); keys+=("$k")
done
keys_label="$(IFS=,; echo "${keys[*]:-}")"
[[ -n "${CANARY_ENV:-}" ]] && log "Extra environment of the candidate: ${keys_label}"
DEPLOYED=1
for role in "${ROLES[@]}"; do
  docker service update --detach --quiet "${args[@]}" --image "$CANDIDATE_IMAGE" \
    --env-add "INFO_LMS_RELEASE=$RELEASE" --label-add "lms.release=$RELEASE" --label-add lms.slot.state=candidate \
    --label-add "lms.extra.env=$keys_label" --replicas "$CANARY_REPLICAS" "$(svc "$role" "$CAND")" >/dev/null
done
log "Waiting for $CANARY_REPLICAS ready replicas per role of the candidate (no exposure yet)"
if ! wait_slot_ready "$CAND" "$CANARY_REPLICAS" "$READY_TIMEOUT"; then
  event candidate_not_ready "no exposure: not ready in $READY_TIMEOUT s"
  log "The candidate did not become ready in $READY_TIMEOUT s: aborted before any exposure"
  scale_slot "$CAND" 0; set_slot_labels "$CAND" lms.slot.state=idle
  log "Candidate scaled back to 0 (slot $CAND idle); $LIVE still serves 100 %"
  DONE=1
  exit 1
fi
event candidate_ready "$CANARY_REPLICAS replicas per role UP in Traefik"

for step in "${STEP_LIST[@]}"; do
  log "Step $step %: $LIVE $((100 - step)) % / $CAND $step %"
  apply_weights "$LIVE" "$CAND" "$step"
  EXPOSED="$step"
  if [[ -z "$T_FIRST_EXPOSURE" ]]; then
    T_FIRST_EXPOSURE="$(now_s)"
    # With an induced fault, the first exposure is the instant the fault reaches users (TTD/TTR of the protocol)
    if [[ -n "${CANARY_ENV:-}" ]]; then event fault_injected "candidate with $keys_label exposed to $step %"; fi
  fi
  event "step_$step" "$step % of the requests on $CAND"
  log "Validating the candidate at $step %"
  run_validation "step-$step" canary || { revoke "release validation failed at $step %"; exit 1; }
  observe "$step" || { revoke "guardrail at $step %: $GUARDRAIL_REASON"; exit 1; }
done

promote
EXPOSED=0; DONE=1
