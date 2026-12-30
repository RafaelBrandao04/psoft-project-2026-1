#!/usr/bin/env bash
# One measured run of the A/B experiment of lms-lendings, with new synthetic readers (ISSUE-24 / #53, ODSOFT 4.4):
# register -> start -> readers see and borrow -> checks -> stop -> statistics -> decision -> checks. Ends with everyone
# in A, so that every run starts from the same state. What is checked is in ab_checks.py, the statistics in ab_stats.py.
#   run-ab-test.sh <environment> <ab|aa> [repetition]
# Env: READERS (600), PARTICIPATION (80), MDE (0.15), AUTHOR, LMS_LIBRARIAN_USER / LMS_LIBRARIAN_PASSWORD
# Exit 0 when every check passes; the verdict does not change it.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"; infra="$here/../../../infra"
source "$infra/environments/lib.sh"
(( $# >= 2 )) && [[ "$2" =~ ^(ab|aa)$ ]] || { sed -n '5,7p' "$0" | sed 's/^# *//' >&2; exit 2; }
environment="$1"; mode="$2"; rep="${3:-1}"; load_environment "$environment"
READERS="${READERS:-600}"; PARTICIPATION="${PARTICIPATION:-80}"; export MDE="${MDE:-0.15}"
stamp="$(date -u +%Y%m%d-%H%M%S)"; prefix="ab-$stamp"
export PASSWORD="Ab-Testing!2026"    # of accounts created for this run, only in this environment
RUN_DIR="$here/results/${stamp}_${mode}-test_r$rep"; mkdir -p "$RUN_DIR"
source "$here/../lending-lib.sh"
experiment() { "$infra/release/ab-testing/experiment.sh" "$environment" "$@"; }
ended=yes
trap '[[ "$ended" == yes ]] || experiment decide A "ensaio interrompido" >/dev/null || true
  "$infra/environments/replica-probe.sh" down "$environment"; docker rm -f "$STACK-k6" >/dev/null 2>&1 || true' EXIT

# Enough copies for the stock not to change the recommendations (the readers borrow and return)
isbns="$(lendings_sql 'select isbn from book_replicas order by isbn')"
token="$(login "${LMS_LIBRARIAN_USER:-maria@gmail.com}" "${LMS_LIBRARIAN_PASSWORD:-Mariaroberta!123}")"
for isbn in $isbns; do
  have="$(lendings_sql "select count(*) from book_copy_replicas where isbn = '$isbn' and status <> 'LOST'")"
  for (( ; have < 8; have++ )); do
    curl -sf -m 10 -o /dev/null -X POST -H "Authorization: Bearer $token" "$GATEWAY_URL/api/books/$isbn/copies"
  done
done
BOOKS="$(lendings_sql "select string_agg(isbn || '|' || genre, ';' order by isbn) from book_replicas")"
"$CAMPAIGNS/common/collect-meta.sh" --campaign rollout-release --scenario "$mode-test" --env "$environment" \
  --repetition "$rep" --orchestrator swarm --filter "$STACK" --author "${AUTHOR:-Gonçalo Neto}" \
  --output "$RUN_DIR/run-meta.json" >/dev/null

# k6_step <step> <file for what the readers print>. In the network of the gateway, as in lending-lib.sh
k6_step() {
  local results="/scripts/${RUN_DIR#"$CAMPAIGNS"/}" code=0
  docker run --rm --name "$STACK-k6" --network "${STACK}_edge" -v "$(host_path "$CAMPAIGNS"):/scripts" \
    -e STEP="$1" -e PREFIX="$prefix" -e READERS="$READERS" -e PASSWORD -e BOOKS="$BOOKS" "$K6_IMAGE" run --quiet \
    --log-format raw --summary-export="$results/k6-$1.json" /scripts/rollout-release/ab-testing/readers.js \
    > "$RUN_DIR/k6-$1.log" 2>&1 || code=$?
  sed -i -E 's/eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+/[redacted]/g' "$RUN_DIR/k6-$1.json" "$RUN_DIR/k6-$1.log"
  { grep '^{"i":' "$RUN_DIR/k6-$1.log" || true; } > "$2"
  sed -i '/^{"i":/d' "$RUN_DIR/k6-$1.log"
  # An iteration that fails does not make k6 fail
  ! grep -q "^Error" "$RUN_DIR/k6-$1.log" || code=1
  (( code == 0 )) || die "k6 $1 failed: $(grep '^Error' "$RUN_DIR/k6-$1.log" | sort | uniq -c | head -3)"
}
popularity() { lendings_sql "select isbn, genre, (select count(*) from lendings l where l.isbn = b.isbn) n from book_replicas b order by n desc, isbn" | tr '|' ','; }
result=0
checks() {
  "$PY" "$here/ab_checks.py" "$@" --run-dir "$(host_path "$RUN_DIR")" --gateway-url "${GATEWAY_URL/localhost/127.0.0.1}" \
    --stack "$STACK" $(sed 's/^lms-lendings=/--replica /' <<< "$replicas") | tr -d '\r' | tee -a "$RUN_DIR/checks.log" || result=1
}

event prepare_started "$READERS new readers"
k6_step prepare /dev/null
popularity > "$RUN_DIR/popularity-before.csv"
replicas="$("$infra/environments/replica-probe.sh" up "$environment" lms-lendings)"
if [[ "$mode" == aa ]]; then command=start-aa; else command=start; fi
started="$(experiment "$command" "$PARTICIPATION" "ensaio $mode $rep")"
ended=no
event experiment_started "participation $PARTICIPATION %, $mode"
"$PY" - "$started" "$READERS" "$prefix" > "$RUN_DIR/run.json" <<'PYTHON'
import json, sys
print(json.dumps({**json.loads(sys.argv[1]), "readers": int(sys.argv[2]), "prefix": sys.argv[3]}, indent=2))
PYTHON
k6_step use "$RUN_DIR/readers.jsonl"
event traffic_ended
popularity > "$RUN_DIR/popularity-after.csv"
# Before the checks, which also see the recommendations
url="$GATEWAY_URL/api/lendings/experiments/lending-recommendations/runs"
run="$("$PY" -c 'import json,sys; print(json.load(open(sys.argv[1], encoding="utf-8"))["run"])' "$(host_path "$RUN_DIR/run.json")" | tr -d '\r')"
curl -sf -m 10 -H "Authorization: Bearer $token" "$url/$run/results" > "$RUN_DIR/results.json"
checks segments
event stopped "everyone in A while the results are read"
experiment decide A "fim do ensaio, em análise" >/dev/null; ended=yes
checks decided A
stats="$infra/release/ab-testing/ab_stats.py"
"$PY" "$stats" --mde "$MDE" --input "$(host_path "$RUN_DIR/results.json")" --json | tr -d '\r' > "$RUN_DIR/statistics.json"
"$PY" "$stats" --mde "$MDE" --input "$(host_path "$RUN_DIR/results.json")" | tr -d '\r' | tee "$RUN_DIR/statistics.txt"
# The decision applies to everyone at once. If it is B, it is checked and taken back, for the next run
if grep -q '^=> B:' "$RUN_DIR/statistics.txt"; then
  experiment decide B "$(sed -n 's/^=> B: //p' "$RUN_DIR/statistics.txt")" >/dev/null; event decided B
  checks decided B
  experiment decide A "fim do ensaio" >/dev/null; event decided "A, for the next run"
fi
experiment status > "$RUN_DIR/runs.json"
rm "$RUN_DIR/readers.jsonl"
log "$(grep -c PASS "$RUN_DIR/checks.log") checks passed, $(grep -c '^FAIL' "$RUN_DIR/checks.log" || true) failed: $RUN_DIR"
exit "$result"
