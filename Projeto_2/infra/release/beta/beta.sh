#!/usr/bin/env bash
# Beta release of a feature of lms-books by audience (ISSUE-22 / #51, ODSOFT 4.4): OFF -> INTERNAL -> BETA ->
# GENERAL, through the admin API of the command side, without a redeploy. After each change it waits until every
# query replica applies it, checks every user of every cohort (who must see the feature and who must not), observes
# the traffic for a window and evaluates the progression criteria (criteria.env) on the metrics of every replica:
#   met -> next stage · sample or usefulness not reached -> hold · guardrail broken or leak -> previous stage
#
# Usage: beta.sh run                 the whole progression, from OFF
#        beta.sh set <STAGE> [why]   one change (OFF is the kill switch), applied and checked
#        beta.sh status              the release as each query replica applies it
#        beta.sh users               registers the users of audience.env that do not exist yet (role READER)
# Env:   RUN_DIR (evidence: events.csv, stages.csv, criteria.csv, audience-check.csv, metrics/), the variables of
#        criteria.env (and <NAME>_<STAGE> to override one in one stage, e.g. MAX_P95_MS_BETA),
#        LMS_LIBRARIAN_USER/PASSWORD, TEST_USER_PASSWORD, CHECK_ISBN, and CANARY_STACK / CANARY_GATEWAY_PORT
#        to choose the stack (the canary stack of infra/rollout/canary).
# Exit:  0 released to everyone, or the change applied · 1 reduced to the previous stage · 3 held · 2 error
set -euo pipefail

BETA_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$BETA_DIR/../../rollout/canary/lib.sh"
source "$BETA_DIR/audience.env"
source "$BETA_DIR/criteria.env"

log() { printf '[beta] %s %s\n' "$(date -u +%Y-%m-%dT%H:%M:%SZ)" "$*"; }
now_ms() { date +%s%3N; }

LIBRARIAN="${LMS_LIBRARIAN_USER:-maria@gmail.com}"
LIBRARIAN_PASSWORD="${LMS_LIBRARIAN_PASSWORD:-Mariaroberta!123}"
TEST_PASSWORD="${TEST_USER_PASSWORD:-Beta-Release!2026}"
CHECK_ISBN="${CHECK_ISBN:-9789720706386}"
RUN_DIR="${RUN_DIR:-}"
MARK_EVENT="$BETA_DIR/../../../campaigns/common/mark-event.sh"
COHORTS=(internal beta public)

event() { if [[ -n "$RUN_DIR" ]]; then "$MARK_EVENT" "$RUN_DIR" "$1" "${2:-}" >/dev/null; fi; log "event $1${2:+: $2}"; }
csv() { if [[ -n "$RUN_DIR" ]]; then local f="$RUN_DIR/$1"; shift; [[ -f "$f" ]] || echo "$1" > "$f"; shift; echo "$*" >> "$f"; fi; }

users_of() { case "$1" in internal) echo "$INTERNAL_USERS" ;; beta) echo "$BETA_USERS" ;; *) echo "$PUBLIC_USERS" ;; esac; }
password_of() { [[ "$1" == "$LIBRARIAN" ]] && echo "$LIBRARIAN_PASSWORD" || echo "$TEST_PASSWORD"; }

# Who sees the feature in each stage: the same matrix as ReleaseStage.exposes in lms-books
exposes() {                                                # exposes <STAGE> <cohort>
  case "$1:$2" in GENERAL:*|BETA:internal|BETA:beta|INTERNAL:internal) return 0 ;; *) return 1 ;; esac
}
newest_cohort() { case "$1" in INTERNAL) echo internal ;; BETA) echo beta ;; *) echo public ;; esac; }
previous_stage() { case "$1" in GENERAL) echo BETA ;; BETA) echo INTERNAL ;; *) echo OFF ;; esac; }
# Criterion of a stage: <NAME>_<STAGE> when set, otherwise <NAME>
limit() { local v="$1_$2"; echo "${!v:-${!1}}"; }

declare -A TOKENS=()
token_of() {                                               # token_of <user>
  if [[ -z "${TOKENS[$1]:-}" ]]; then
    TOKENS[$1]="$(curl -s -D - -o /dev/null --max-time 10 -X POST "$GATEWAY_URL/api/public/login" \
      -H 'Content-Type: application/json' -d "{\"username\":\"$1\",\"password\":\"$(password_of "$1")\"}" \
      | tr -d '\r' | sed -n 's/^[Aa]uthorization: *\(Bearer \)\{0,1\}//p')"
    [[ -n "${TOKENS[$1]}" ]] || die "login of $1 failed (run: beta.sh users)"
  fi
  echo "${TOKENS[$1]}"
}

register_users() {
  local u code created=0
  for u in $INTERNAL_USERS $BETA_USERS $PUBLIC_USERS; do
    [[ "$u" == "$LIBRARIAN" ]] && continue
    code="$(curl -s -o /dev/null -w '%{http_code}' --max-time 10 -X POST "$GATEWAY_URL/api/public/register" \
      -H 'Content-Type: application/json' \
      -d "{\"username\":\"$u\",\"password\":\"$TEST_PASSWORD\",\"name\":\"Leitor Teste\",\"role\":\"READER\"}")"
    [[ "$code" == 2* ]] && created=$((created + 1))
    token_of "$u" >/dev/null
  done
  log "Users of audience.env ready ($created registered now)"
}

json_list() { local out="" u; for u in $1; do out+="${out:+,}\"$u\""; done; echo "[$out]"; }

query_containers() {
  local slot; slot="$(live_slot)"; [[ -n "$slot" ]] || die "no live slot in stack $STACK"
  docker ps -q --filter "label=com.docker.swarm.service.name=$(svc query "$slot")"
}
slot_containers() {
  local slot role; slot="$(live_slot)"
  for role in "${ROLES[@]}"; do docker ps -q --filter "label=com.docker.swarm.service.name=$(svc "$role" "$slot")"; done
}

# The release as one query replica applies it (its cache included): "<STAGE> <version>"
applied_on() {                                             # applied_on <container>
  local json
  json="$(docker exec "$1" wget -qO- --header "Authorization: Bearer $(token_of "$LIBRARIAN")" \
    "http://localhost:8080/api/admin/features/$FEATURE" 2>/dev/null || true)"
  printf '%s %s\n' "$(sed -n 's/.*"stage":"\([A-Z]*\)".*/\1/p' <<<"$json")" \
    "$(sed -n 's/.*"version":\([0-9]*\).*/\1/p' <<<"$json")"
}

# Changes the stage and waits until every query replica applies it. Sets APPLIED_VERSION and PROPAGATION_MS.
set_stage() {                                              # set_stage <STAGE> <reason>
  local stage="$1" reason="$2" body resp code t0 c applied pending
  body="{\"stage\":\"$stage\",\"internalUsers\":$(json_list "$INTERNAL_USERS"),"
  body+="\"betaUsers\":$(json_list "$BETA_USERS"),\"reason\":\"${reason//\"/\'}\"}"
  t0="$(now_ms)"
  resp="$(curl -s --max-time 15 -w '\n%{http_code}' -X PUT "$GATEWAY_URL/api/admin/features/$FEATURE" \
    -H "Authorization: Bearer $(token_of "$LIBRARIAN")" -H 'Content-Type: application/json' -d "$body")"
  code="${resp##*$'\n'}"
  [[ "$code" != "404" ]] || die "the live release has no admin API for $FEATURE (HTTP 404): it is an image from before the feature; run lms-books-ci or choose another image"
  [[ "$code" == "202" ]] || die "stage change to $stage refused: HTTP $code ${resp%$'\n'*}"
  APPLIED_VERSION="$(sed -n 's/.*"version":\([0-9]*\).*/\1/p' <<<"${resp%$'\n'*}")"
  event stage_set "$stage v$APPLIED_VERSION: $reason"
  while true; do
    pending=0
    for c in $(query_containers); do
      read -r applied_stage applied <<<"$(applied_on "$c")"
      [[ -n "$applied" && "$applied" -ge "$APPLIED_VERSION" ]] || pending=$((pending + 1))
    done
    (( pending == 0 )) && break
    (( $(now_ms) - t0 < PROPAGATION_TIMEOUT * 1000 )) || die "$stage v$APPLIED_VERSION not applied by $pending replica(s) in $PROPAGATION_TIMEOUT s"
    sleep 0.25
  done
  PROPAGATION_MS=$(( $(now_ms) - t0 ))
  event stage_applied "$stage v$APPLIED_VERSION on $(query_containers | wc -l | tr -d ' ') query replicas in ${PROPAGATION_MS} ms"
}

# Every user of every cohort asks for the related books twice (so both query replicas answer): 200 where the stage
# exposes the cohort, 404 elsewhere. Returns the number of wrong answers.
check_audience() {                                         # check_audience <STAGE>
  local stage="$1" cohort u i expected actual wrong=0 total=0
  for cohort in "${COHORTS[@]}"; do
    for u in $(users_of "$cohort"); do
      exposes "$stage" "$cohort" && expected=200 || expected=404
      for i in 1 2; do
        actual="$(curl -s -o /dev/null -w '%{http_code}' --max-time 10 \
          -H "Authorization: Bearer $(token_of "$u")" "$GATEWAY_URL/api/books/$CHECK_ISBN/related")"
        total=$((total + 1))
        [[ "$actual" == "$expected" ]] || wrong=$((wrong + 1))
        csv audience-check.csv "timestamp_utc,stage,cohort,user,expected,actual" \
          "$(date -u +%Y-%m-%dT%H:%M:%SZ),$stage,$cohort,$u,$expected,$actual"
      done
    done
  done
  if (( wrong == 0 )); then
    event audience_checked "$stage: $total answers as expected (inclusion and exclusion)"
  else
    event audience_mismatch "$stage: $wrong of $total answers not as expected"
  fi
  return "$wrong"
}

# --- Server metrics of every replica of the live slot (lms_feature_* of /actuator/prometheus) -------------------

# /actuator/prometheus needs a token (only health and info are public)
scrape() {                                                 # scrape <file>
  local c token
  token="$(token_of "$LIBRARIAN")"
  : > "$1"
  for c in $(slot_containers); do
    docker exec "$c" wget -qO- --header "Authorization: Bearer $token" http://localhost:8080/actuator/prometheus \
      2>/dev/null | grep '^lms_feature_' | sed "s/^/$c /" >> "$1" || true
  done
  [[ -s "$1" ]] || log "WARNING: no lms_feature_* metrics scraped from the replicas"
}

# Sum over replicas and series of (after - before) of one metric, for the lines with every given label
mdelta() {                                                 # mdelta <before> <after> <metric> [label="value"]...
  local before="$1" after="$2" name="$3"; shift 3
  awk -v name="$name" -v filters="$*" '
    BEGIN { n = split(filters, f, " ") }
    function keep(line,   i) {
      if (index(line, " " name "{") == 0) return 0
      for (i = 1; i <= n; i++) if (index(line, f[i]) == 0) return 0
      return 1
    }
    FNR == NR { if (keep($0)) b[$1 " " $2] = $3; next }
    keep($0) { d = $3 - b[$1 " " $2]; if (d < 0) d = $3; t += d }
    END { printf "%.0f", t + 0 }' "$before" "$after"
}

# Upper bound (ms) of the 95th percentile of the feature's successful requests in the window, from the buckets
p95_ms() {                                                 # p95_ms <before> <after>
  awk '
    function keep(line) { return index(line, " lms_feature_requests_seconds_bucket{") && index(line, "outcome=\"ok\"") }
    FNR == NR { if (keep($0)) b[$1 " " $2] = $3; next }
    keep($0) {
      d = $3 - b[$1 " " $2]; if (d < 0) d = $3
      match($2, /le="[^"]+"/); le = substr($2, RSTART + 4, RLENGTH - 5); s[le] += d
    }
    END {
      total = s["+Inf"]; if (total <= 0) { print "NA"; exit }
      n = 0; for (le in s) if (le != "+Inf") { n++; L[n] = le }
      for (i = 2; i <= n; i++) { v = L[i]; j = i - 1; while (j > 0 && L[j] + 0 > v + 0) { L[j + 1] = L[j]; j-- } L[j + 1] = v }
      for (i = 1; i <= n; i++) if (s[L[i]] >= 0.95 * total) { printf "%g", L[i] * 1000; exit }
      print "inf"
    }' "$1" "$2"
}

# Evaluates the window of a stage. Sets DECISION (progress | hold | reduce) and REASON; writes criteria.csv and
# stages.csv.
evaluate() {                                               # evaluate <STAGE> <before> <after>
  local stage="$1" b="$2" a="$3" new c leaks=0 missed=0 req_new fb_new useful ratio errors all p95
  local max_err max_p95 min_req min_fb min_useful holds=() breaks=()
  new="$(newest_cohort "$stage")"
  max_err="$(limit MAX_ERROR_RATE "$stage")"; max_p95="$(limit MAX_P95_MS "$stage")"
  min_req="$(limit MIN_REQUESTS "$stage")"; min_fb="$(limit MIN_FEEDBACK "$stage")"
  min_useful="$(limit MIN_USEFUL_RATIO "$stage")"

  for c in "${COHORTS[@]}"; do
    if exposes "$stage" "$c"; then
      missed=$(( missed + $(mdelta "$b" "$a" lms_feature_decisions_total "cohort=\"$c\"" 'decision="hidden"') ))
    else
      leaks=$(( leaks + $(mdelta "$b" "$a" lms_feature_decisions_total "cohort=\"$c\"" 'decision="exposed"') ))
    fi
  done
  req_new="$(mdelta "$b" "$a" lms_feature_requests_seconds_count "cohort=\"$new\"")"
  all="$(mdelta "$b" "$a" lms_feature_requests_seconds_count)"
  errors="$(mdelta "$b" "$a" lms_feature_requests_seconds_count 'outcome="error"')"
  fb_new="$(mdelta "$b" "$a" lms_feature_feedback_total "cohort=\"$new\"")"
  useful="$(mdelta "$b" "$a" lms_feature_feedback_total "cohort=\"$new\"" 'useful="true"')"
  p95="$(p95_ms "$b" "$a")"
  ratio="$(awk -v u="$useful" -v t="$fb_new" 'BEGIN { if (t > 0) printf "%.2f", u / t; else print "NA" }')"
  local err_rate; err_rate="$(awk -v e="$errors" -v t="$all" 'BEGIN { if (t > 0) printf "%.4f", e / t; else print "0" }')"

  # Leaks and guardrails: reduce. Sample and usefulness: hold (the evidence is not there yet).
  (( leaks == 0 )) || breaks+=("$leaks exposed decisions outside the audience")
  (( missed == 0 )) || breaks+=("$missed hidden decisions inside the audience")
  awk -v r="$err_rate" -v m="$max_err" 'BEGIN { exit !(r <= m) }' || breaks+=("error rate $err_rate > $max_err")
  if [[ "$p95" != "NA" ]] && ! awk -v p="$p95" -v m="$max_p95" 'BEGIN { exit !(p != "inf" && p + 0 <= m + 0) }'; then
    breaks+=("p95 ${p95} ms > $max_p95 ms")
  fi
  if [[ "$stage" != "GENERAL" ]]; then
    (( req_new >= min_req )) || holds+=("$req_new requests of the $new cohort < $min_req")
    (( fb_new >= min_fb )) || holds+=("$fb_new feedback answers of the $new cohort < $min_fb")
    if [[ "$ratio" != "NA" ]] && ! awk -v r="$ratio" -v m="$min_useful" 'BEGIN { exit !(r >= m) }'; then
      holds+=("useful ratio $ratio < $min_useful")
    fi
  fi

  local ts; ts="$(date -u +%Y-%m-%dT%H:%M:%SZ)"
  local h="timestamp_utc,stage,criterion,value,limit,kind,met"
  csv criteria.csv "$h" "$ts,$stage,leaks (exposed outside the audience),$leaks,0,guardrail,$([[ $leaks -eq 0 ]] && echo yes || echo no)"
  csv criteria.csv "$h" "$ts,$stage,misses (hidden inside the audience),$missed,0,guardrail,$([[ $missed -eq 0 ]] && echo yes || echo no)"
  csv criteria.csv "$h" "$ts,$stage,error rate,$err_rate,$max_err,guardrail,$(awk -v r="$err_rate" -v m="$max_err" 'BEGIN { print (r <= m) ? "yes" : "no" }')"
  csv criteria.csv "$h" "$ts,$stage,p95 ms (bucket bound),$p95,$max_p95,guardrail,$([[ " ${breaks[*]-} " == *"p95"* ]] && echo no || echo yes)"
  if [[ "$stage" != "GENERAL" ]]; then
    csv criteria.csv "$h" "$ts,$stage,requests of the $new cohort,$req_new,$min_req,sample,$([[ $req_new -ge $min_req ]] && echo yes || echo no)"
    csv criteria.csv "$h" "$ts,$stage,feedback of the $new cohort,$fb_new,$min_fb,sample,$([[ $fb_new -ge $min_fb ]] && echo yes || echo no)"
    csv criteria.csv "$h" "$ts,$stage,useful ratio of the $new cohort,$ratio,$min_useful,usefulness,$([[ " ${holds[*]-} " == *"useful"* ]] && echo no || echo yes)"
  fi

  if (( ${#breaks[@]} > 0 )); then
    DECISION=reduce; REASON="$(IFS=';'; echo "${breaks[*]}")"
  elif (( ${#holds[@]} > 0 )); then
    DECISION=hold; REASON="$(IFS=';'; echo "${holds[*]}")"
  else
    DECISION=progress; REASON="$req_new requests and $fb_new answers ($ratio useful) of the $new cohort, p95 ${p95} ms, error rate $err_rate, no leaks"
  fi
  local per=()
  for c in "${COHORTS[@]}"; do per+=("$(mdelta "$b" "$a" lms_feature_requests_seconds_count "cohort=\"$c\"")"); done
  csv stages.csv "timestamp_utc,stage,version,propagation_ms,requests_internal,requests_beta,requests_public,errors,p95_ms,feedback_new,useful_ratio_new,leaks,misses,decision" \
    "$ts,$stage,$APPLIED_VERSION,$PROPAGATION_MS,${per[0]},${per[1]},${per[2]},$errors,$p95,$fb_new,$ratio,$leaks,$missed,$DECISION"
}

observe() {                                                # observe <STAGE> -> DECISION, REASON
  local stage="$1" window mdir
  window="$(limit OBSERVE "$stage")"
  mdir="${RUN_DIR:-$(mktemp -d)}/metrics"; mkdir -p "$mdir"
  scrape "$mdir/$stage-before.prom"
  event observation_started "$stage: ${window} s"
  sleep "$window"
  scrape "$mdir/$stage-after.prom"
  evaluate "$stage" "$mdir/$stage-before.prom" "$mdir/$stage-after.prom"
}

reduce_to() {                                              # reduce_to <STAGE> <reason>
  local t0; t0="$(now_ms)"
  set_stage "$1" "reduced: $2"
  check_audience "$1" || true
  event stage_reduced "back to $1 in $(( $(now_ms) - t0 )) ms (all query replicas)"
}

run() {
  local prev=OFF stage
  register_users
  set_stage OFF "start of the progression"
  check_audience OFF || die "the feature is visible with the release OFF"
  for stage in INTERNAL BETA GENERAL; do
    set_stage "$stage" "progression $prev -> $stage (criteria.env)"
    if ! check_audience "$stage"; then
      reduce_to "$prev" "audience of $stage not as expected"
      exit 1
    fi
    observe "$stage"
    case "$DECISION" in
      progress) event criteria_met "$stage: $REASON" ;;
      hold)
        event held "$stage kept: $REASON"
        exit 3 ;;
      reduce)
        event guardrail_broken "$stage: $REASON"
        reduce_to "$prev" "$REASON"
        exit 1 ;;
    esac
    prev="$stage"
  done
  event released "GENERAL: every user sees $FEATURE"
}

case "${1:-}" in
  run) run ;;
  set)
    [[ "${2:-}" =~ ^(OFF|INTERNAL|BETA|GENERAL)$ ]] || { echo "Usage: $0 set <OFF|INTERNAL|BETA|GENERAL> [reason]" >&2; exit 2; }
    set_stage "$2" "${3:-manual change}"
    check_audience "$2" || exit 1 ;;
  status)
    for c in $(query_containers); do log "replica $c: $(applied_on "$c")"; done ;;
  users) register_users ;;
  *) sed -n '2,17p' "$0" >&2; exit 2 ;;
esac
