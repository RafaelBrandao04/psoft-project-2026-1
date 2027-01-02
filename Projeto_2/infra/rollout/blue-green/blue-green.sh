#!/usr/bin/env bash
# Blue/Green Deployment orchestrator for lms-authnusers (ISSUE-19 / #48, ODSOFT 3.8 + complementary 4.1).
#
# Subcommands:
#   blue-green.sh status                  Show live/standby/idle slots, replicas, Traefik health and request totals
#   blue-green.sh deploy <image>          Full Blue/Green cycle:
#                                           1. Deploy <image> to the inactive (dark) slot with BG_REPLICAS replicas
#                                           2. Wait for Swarm + Traefik readiness (abort with 0 impact if timeout)
#                                           3. Run post-deploy validation (#46) against the dark slot (X-LMS-Slot)
#                                              (abort with 0 user impact if dark validation fails)
#                                           4. Atomic Traefik cutover (active-slot.yml rename); previous slot stays warm
#                                           5. Verify traffic cutover via Traefik metrics + post-switch validation (#46)
#                                              (automatic immediate switch-back to warm previous slot if check fails)
#                                           6. Keep warm standby for STANDBY_SECONDS (or indefinitely with KEEP_STANDBY=1),
#                                              then drain (DRAIN_SECONDS) and scale previous slot to 0
#   blue-green.sh rollback [reason]       Immediate switch-back from live slot to the warm standby slot
#   blue-green.sh drain                   Drain and scale the standby slot to 0 after manual verification
#
# Env: BG_REPLICAS (2), READY_TIMEOUT (240), STANDBY_SECONDS (15), DRAIN_SECONDS (10), KEEP_STANDBY (0|1),
#      VERIFY_QUIET_SECONDS (5), VALIDATION_CMD (ci/validation/blue-green-validation.sh),
#      CANDIDATE_ENV ("KEY=val ..."), POST_SWITCH_INJECT_FAILURE (none|latency-breach|functional-mismatch),
#      POST_SWITCH_DELAY_SECONDS (5), RUN_DIR (optional evidence folder), RESOLVE_IMAGE (never|always).
# Exit: 0 on expected promotion/rollback/status; 1 when a deploy is aborted or rolled back; 2 on usage/setup error.
set -euo pipefail
source "$(dirname "$0")/lib.sh"

BG_REPLICAS="${BG_REPLICAS:-2}"
READY_TIMEOUT="${READY_TIMEOUT:-240}"
STANDBY_SECONDS="${STANDBY_SECONDS:-15}"
DRAIN_SECONDS="${DRAIN_SECONDS:-10}"
KEEP_STANDBY="${KEEP_STANDBY:-0}"
VERIFY_QUIET_SECONDS="${VERIFY_QUIET_SECONDS:-5}"
VALIDATION_CMD="${VALIDATION_CMD:-$BG_DIR/../../../ci/validation/blue-green-validation.sh}"
RESOLVE="${RESOLVE_IMAGE:-never}"
RUN_DIR="${RUN_DIR:-}"
POST_SWITCH_INJECT_FAILURE="${POST_SWITCH_INJECT_FAILURE:-none}"
POST_SWITCH_DELAY_SECONDS="${POST_SWITCH_DELAY_SECONDS:-5}"
MARK_EVENT="$BG_DIR/../../../campaigns/common/mark-event.sh"

event() {
  if [[ -n "$RUN_DIR" && -x "$MARK_EVENT" ]]; then
    "$MARK_EVENT" "$RUN_DIR" "$1" "${2:-}" >/dev/null
  fi
  log "event $1${2:+: $2}"
}

run_validation() {                                         # run_validation <label> <slot-or-public> [expected-release] [inject]
  local label="$1" target="$2" expected_rel="${3:-}" inject="${4:-none}"
  local rc=0 logf junit_path="" json_path=""
  if [[ -n "$RUN_DIR" ]]; then
    mkdir -p "$RUN_DIR"
    logf="$RUN_DIR/validation-${label}.log"
    junit_path="$RUN_DIR/validation-${label}.junit.xml"
    json_path="$RUN_DIR/validation-${label}.json"
  else
    logf="$(mktemp)"
  fi

  local hdr=""
  [[ "$target" != "public" ]] && hdr="${SLOT_HEADER_NAME}: ${target}"

  local inject_env=""
  [[ "$inject" != "none" ]] && inject_env="$inject"

  TARGET_URL="$GATEWAY_URL" \
  SLOT_HEADER="$hdr" \
  EXPECTED_RELEASE="$expected_rel" \
  PROBE_COUNT="${BG_REPLICAS}" \
  INJECT_FAILURE="$inject_env" \
  JUNIT_XML="$junit_path" \
  JSON_REPORT="$json_path" \
    "$VALIDATION_CMD" > "$logf" 2>&1 && rc=0 || rc=$?

  sed 's/^/    /' "$logf"
  [[ -z "$RUN_DIR" ]] && rm -f "$logf"
  return $(( rc == 0 ? 0 : 1 ))
}

cmd_status() {
  local snap; snap="$(mktemp)"
  metrics_snapshot "$snap"
  local s
  printf '%-7s %-10s %-10s %-10s %-10s %s\n' "SLOT" "STATE" "REPLICAS" "TRAEFIK_UP" "REQUESTS" "RELEASE"
  for s in blue green; do
    printf '%-7s %-10s %-10s %-10s %-10s %s\n' \
      "$s" \
      "$(label_of "$(svc "$s")" lms.slot.state)" \
      "$(replicas_of "$s")" \
      "$(servers_up "$s")" \
      "$(slot_requests "$snap" "$s")" \
      "$(label_of "$(svc "$s")" lms.release)"
  done
  rm -f "$snap"
}

perform_switchback() {                                     # perform_switchback <faulty-slot> <warm-slot> <reason>
  local faulty="$1" warm="$2" reason="$3"
  local warm_rel faulty_rel t_detect t_switched t_verified
  warm_rel="$(label_of "$(svc "$warm")" lms.release)"
  faulty_rel="$(label_of "$(svc "$faulty")" lms.release)"
  t_detect="$(now_s)"

  event fault_detected "$reason"
  log "SWITCH-BACK initiated: $faulty ($faulty_rel) -> warm $warm ($warm_rel) | reason: $reason"

  if (( $(servers_up "$warm") < 1 )); then
    die "Cannot switch-back: warm standby slot $warm has 0 healthy servers in Traefik"
  fi

  apply_active_slot "$warm"
  set_slot_labels "$warm" lms.slot.state=live
  set_slot_labels "$faulty" lms.slot.state=draining
  t_switched="$(now_s)"
  event switchback_completed "traffic switched atomically back to $warm ($warm_rel) in $(( t_switched - t_detect )) s"

  wait_slot_quiet "$faulty" "$warm" "$VERIFY_QUIET_SECONDS" 45
  case "$QUIET_RESULT" in
    traffic)
      log "Switch-back verified: last request on $faulty at +$(( QUIET_LAST_REQ_TS - t_detect )) s; ${VERIFY_QUIET_SECONDS}s quiet while $warm served $QUIET_NEW_SERVED reqs"
      ;;
    no-traffic)
      log "WARNING: no active user traffic; switch-back confirmed via Traefik API only"
      ;;
    *)
      log "WARNING: $faulty continued receiving requests during quiet window"
      ;;
  esac

  local restored_ok=1
  run_validation "rollback-public" public "$warm_rel" || {
    restored_ok=0
    log "WARNING: restored slot $warm failed post-rollback validation"
  }
  t_verified="$(now_s)"

  if [[ "$restored_ok" == "1" && "$QUIET_RESULT" != "timeout" ]]; then
    event recovered "100% on $warm ($warm_rel); switch=$(( t_switched - t_detect ))s; verified=$(( t_verified - t_detect ))s"
  else
    event rollback_unverified "quiet=$QUIET_RESULT validation=$restored_ok"
  fi

  log "Draining faulty slot $faulty for $DRAIN_SECONDS s before scaling to 0"
  sleep "$DRAIN_SECONDS"
  scale_slot "$faulty" 0
  set_slot_labels "$faulty" lms.slot.state=idle
  log "Switch-back finished: live=$warm ($warm_rel); $faulty scaled to 0"
}

cmd_rollback() {
  local reason="${1:-manual switch-back}"
  local live standby
  live="$(live_slot)"
  standby="$(standby_slot)"
  [[ -n "$live" ]] || die "stack $STACK has no live slot"
  [[ -n "$standby" ]] || die "no warm standby slot available for immediate switch-back"
  perform_switchback "$live" "$standby" "$reason"
}

cmd_drain() {
  local live standby
  live="$(live_slot)"
  standby="$(standby_slot)"
  [[ -n "$live" ]] || die "stack $STACK has no live slot"
  [[ -n "$standby" ]] || { log "No standby slot to drain"; return 0; }
  apply_active_slot "$live"
  log "Draining standby slot $standby for $DRAIN_SECONDS s"
  sleep "$DRAIN_SECONDS"
  scale_slot "$standby" 0
  set_slot_labels "$standby" lms.slot.state=idle
  event standby_drained "$standby scaled to 0; live remains $live"
}

cmd_deploy() {
  local candidate_image="${1:-}"
  [[ -n "$candidate_image" ]] || die "Usage: $0 deploy <candidate-image>"

  local live cand release live_rel
  live="$(live_slot)"
  [[ -n "$live" ]] || die "stack $STACK has no live slot: run stack-up.sh first"
  cand="$(other_slot "$live")"
  release="$(release_of "$candidate_image")"
  live_rel="$(label_of "$(svc "$live")" lms.release)"

  # Not local: the EXIT trap also runs after this function returned, when its locals no longer exist (set -u)
  deployed=0 switched=0 done_flag=0

  cleanup_deploy() {
    local rc=$?
    trap - EXIT
    if (( switched == 1 && done_flag == 0 )); then
      perform_switchback "$cand" "$live" "unexpected interruption (exit $rc) after cutover"
      rc=1
    elif (( deployed == 1 && switched == 0 && done_flag == 0 )); then
      log "Stopped before cutover (exit $rc): scaling dark slot $cand back to 0"
      apply_active_slot "$live" || true
      scale_slot "$cand" 0 || true
      set_slot_labels "$cand" lms.slot.state=idle || true
    fi
    exit "$rc"
  }
  trap cleanup_deploy EXIT
  trap 'exit 130' INT TERM

  log "Blue/Green deploy: candidate=$release -> dark slot=$cand | live=$live ($live_rel)"
  event blue_green_started "candidate=$release dark=$cand live=$live ($live_rel)"

  # Reset any extra env vars from a previous run of this slot before applying CANDIDATE_ENV
  local prev_keys args=() keys=() k kv base_env keys_label
  prev_keys="$(label_of "$(svc "$cand")" lms.extra.env)"
  [[ "$RESOLVE" == "never" ]] && args+=(--no-resolve-image)
  for k in ${prev_keys//,/ }; do
    [[ -n "$k" ]] && args+=(--env-rm "$k")
  done
  base_env="$(docker service inspect --format '{{range .Spec.TaskTemplate.ContainerSpec.Env}}{{println .}}{{end}}' "$(svc "$cand")")"
  for kv in ${CANDIDATE_ENV:-}; do
    k="${kv%%=*}"
    if grep -q "^$k=" <<<"$base_env" && [[ ",$prev_keys," != *",$k,"* ]]; then
      die "CANDIDATE_ENV cannot override base stack.yml variable $k"
    fi
    args+=(--env-add "$kv")
    keys+=("$k")
  done
  keys_label="$(IFS=,; echo "${keys[*]:-}")"
  [[ -n "${CANDIDATE_ENV:-}" ]] && log "Extra env on dark slot $cand: ${keys_label}"

  deployed=1
  docker service update --detach --quiet "${args[@]}" \
    --image "$candidate_image" \
    --env-add "INFO_LMS_RELEASE=$release" \
    --label-add "lms.release=$release" \
    --label-add lms.slot.state=dark \
    --label-add "lms.extra.env=$keys_label" \
    --replicas "$BG_REPLICAS" "$(svc "$cand")" >/dev/null

  log "Waiting for $BG_REPLICAS healthy replicas on dark slot $cand (0% public exposure)"
  if ! wait_slot_ready "$cand" "$BG_REPLICAS" "$READY_TIMEOUT"; then
    done_flag=1
    event dark_not_ready "slot $cand ($release) did not reach $BG_REPLICAS healthy replicas in ${READY_TIMEOUT}s"
    log "ABORTING before cutover: dark slot $cand not ready (0 user requests affected)"
    apply_active_slot "$live"
    scale_slot "$cand" 0
    set_slot_labels "$cand" lms.slot.state=idle
    return 1
  fi
  event dark_ready "slot $cand ($release) healthy with $BG_REPLICAS/$BG_REPLICAS replicas"

  # Expose dark router only to X-LMS-Slot: <cand> while public traffic stays 100% on <live>
  apply_active_slot "$live" "$cand"
  log "Running post-deploy validation (#46) against dark slot $cand (header ${SLOT_HEADER_NAME}: $cand)"
  if ! run_validation "dark-$cand" "$cand" "$release"; then
    done_flag=1
    event dark_validation_failed "post-deploy validation (#46) rejected $release on dark slot $cand"
    log "ABORTING before cutover: dark validation failed (0 user requests affected)"
    apply_active_slot "$live"
    scale_slot "$cand" 0
    set_slot_labels "$cand" lms.slot.state=idle
    return 1
  fi
  event dark_validation_passed "post-deploy validation (#46) passed on dark slot $cand ($release)"

  # Atomic Blue -> Green (or Green -> Blue) cutover; old live stays warm as standby
  local t_cutover; t_cutover="$(now_s)"
  event switch_started "atomic cutover $live ($live_rel) -> $cand ($release)"
  apply_active_slot "$cand" "$live"
  set_slot_labels "$cand" lms.slot.state=live
  set_slot_labels "$live" lms.slot.state=standby
  switched=1
  event switched_to_candidate "100% public traffic routed to $cand ($release) in $(( $(now_s) - t_cutover ))s; $live warm in standby"

  # Confirm traffic actually moved off the previous slot while the new slot serves requests
  wait_slot_quiet "$live" "$cand" "$VERIFY_QUIET_SECONDS" 45
  case "$QUIET_RESULT" in
    traffic)
      log "Cutover verified: last request on $live at +$(( QUIET_LAST_REQ_TS - t_cutover )) s; ${VERIFY_QUIET_SECONDS}s quiet while $cand served $QUIET_NEW_SERVED reqs"
      ;;
    no-traffic)
      log "WARNING: no active user traffic during cutover verification (confirmed via Traefik API)"
      ;;
    *)
      done_flag=1
      perform_switchback "$cand" "$live" "previous slot $live kept receiving traffic after cutover"
      return 1
      ;;
  esac

  if [[ "$POST_SWITCH_INJECT_FAILURE" != "none" ]]; then
    log "Post-switch observation window (${POST_SWITCH_DELAY_SECONDS}s) before induced post-switch check ($POST_SWITCH_INJECT_FAILURE)"
    sleep "$POST_SWITCH_DELAY_SECONDS"
    event fault_injected "induced post-switch fault ($POST_SWITCH_INJECT_FAILURE) on $cand ($release)"
  fi

  log "Running post-switch public validation (#46) on active slot $cand ($release)"
  if ! run_validation "post-switch-public" public "$release" "$POST_SWITCH_INJECT_FAILURE"; then
    done_flag=1
    perform_switchback "$cand" "$live" "post-switch validation failed on $cand ($release)"
    return 1
  fi
  event post_switch_validated "public route validated on $cand ($release)"

  # Keep previous slot warm in standby (indefinitely with KEEP_STANDBY=1), then remove its router, drain and scale to 0
  if [[ "$KEEP_STANDBY" == "1" ]]; then
    done_flag=1
    event promoted_keep_standby "$release live on $cand; $live ($live_rel) kept warm in standby"
    log "Release $release live on $cand ($live kept warm in standby; run '$0 rollback' or '$0 drain')"
    return 0
  fi

  log "Keeping previous slot $live warm in standby for $STANDBY_SECONDS s"
  sleep "$STANDBY_SECONDS"
  apply_active_slot "$cand"
  log "Draining previous slot $live for $DRAIN_SECONDS s before scaling to 0"
  sleep "$DRAIN_SECONDS"
  scale_slot "$live" 0
  set_slot_labels "$live" lms.slot.state=idle
  done_flag=1
  event promoted "$release live on $cand; previous slot $live ($live_rel) drained and scaled to 0"
  log "Blue/Green promotion complete: live=$cand ($release)"
}

case "${1:-}" in
  status)   cmd_status ;;
  deploy)   shift; cmd_deploy "${1:-}" ;;
  rollback) shift; cmd_rollback "${1:-}" ;;
  drain)    cmd_drain ;;
  *)
    echo "Usage: $0 <status|deploy <image>|rollback [reason]|drain>" >&2
    exit 2
    ;;
esac
