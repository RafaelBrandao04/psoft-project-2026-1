# Shared by the campaigns of ISSUE-21 (#50). Sourced after infra/environments/lib.sh and load_environment.
# Needs RUN_DIR (inside campaigns/rollout-release/*/results).
CAMPAIGNS="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
K6_IMAGE="${K6_IMAGE:-grafana/k6:0.54.0}"
PY="$(for c in python3 python; do "$c" -c 'import sys; sys.exit(sys.version_info < (3, 8))' >/dev/null 2>&1 && echo "$c" && break; done || true)"
[[ -n "$PY" ]] || die "Python 3.8+ not found"
export PYTHONIOENCODING=utf-8
event() { log "event $1${2:+: $2}"; "$CAMPAIGNS/common/mark-event.sh" "$RUN_DIR" "$1" "${2:-}" >/dev/null; }

lendings_sql() {
  docker exec "$(docker ps -q --filter "label=com.docker.swarm.service.name=${STACK}_postgres-lendings")" \
    psql -U lms -d lendings_1 -Atc "$1" | tr -d '\r'
}
# To check that no confirmed lending was lost
lendings_in_database() { lendings_sql 'select count(*) from lendings'; }

# login <user> <password>: prints the token
login() {
  curl -s -m 15 -D - -o /dev/null -H 'Content-Type: application/json' "$GATEWAY_URL/api/public/login" \
    -d "{\"username\":\"$1\",\"password\":\"$2\"}" | tr -d '\r' | sed -n 's/^[Aa]uthorization: *\(Bearer \)\{0,1\}//p'
}

# return_lendings: what an earlier run left lent (its returns were lost) would refuse the lendings of this one
return_lendings() {
  local user password token reader number
  while read -r user password; do
    token="$(login "$user" "$password")"
    reader="$(curl -s -m 10 -H "Authorization: Bearer $token" "$GATEWAY_URL/api/readers" | sed -n 's/.*"readerNumber":"\([^"]*\)".*/\1/p')"
    for number in $(lendings_sql "select lending_number from lendings where returned_date is null and lost_date is null and reader_number = '$reader'"); do
      curl -sf -m 10 -o /dev/null -X PATCH -H "Authorization: Bearer $token" "$GATEWAY_URL/api/lendings/$number"
    done
  done <<< "$(sed -n "s/.*\['\([^']*@[^']*\)', '\([^']*\)'\].*/\1 \2/p" <(sed "s/\], \[/],\n[/g" "$CAMPAIGNS/rollout-release/lending-traffic.js"))"
  (( $(lendings_sql "select count(*) from lendings where returned_date is null and lost_date is null") == 0 )) || die "there are lendings still active"
}

# prepare_copies: the seed data has no copies to lend. Two of each of the 10 books of the traffic
prepare_copies() {
  local token isbn i
  return_lendings
  (( $(lendings_sql "select count(*) from book_copy_replicas where status <> 'LOST'") < 20 )) || return 0
  token="$(login "${LMS_LIBRARIAN_USER:-maria@gmail.com}" "${LMS_LIBRARIAN_PASSWORD:-Mariaroberta!123}")"
  for isbn in $(grep -oE "'97[0-9]{11}'" "$CAMPAIGNS/common/k6-helpers.js" | tr -d "'" | sort -u); do
    for i in 1 2; do curl -sf -m 10 -o /dev/null -X POST -H "Authorization: Bearer $token" "$GATEWAY_URL/api/books/$isbn/copies"; done
  done
  for (( i = 0; i < 30; i++ )); do
    (( $(lendings_sql 'select count(*) from book_copy_replicas') < 20 )) || return 0; sleep 1
  done
  die "the copies did not reach lms-lendings"
}

# start_traffic: k6 in the network of the gateway, so that the port forwarding of Docker Desktop is not measured
start_traffic() {
  local results="/scripts/${RUN_DIR#"$CAMPAIGNS"/}"
  docker rm -f "$STACK-k6" >/dev/null 2>&1 || true
  docker run -d --name "$STACK-k6" --network "${STACK}_edge" -v "$(host_path "$CAMPAIGNS"):/scripts" "$K6_IMAGE" \
    run --quiet --summary-trend-stats="avg,min,med,max,p(90),p(95),p(99)" --summary-export="$results/k6-summary.json" \
    --out "csv=$results/k6-timeseries.csv" /scripts/rollout-release/lending-traffic.js >/dev/null
}

# stop_traffic: the tokens of setup() never go to Git; of the time series only the requests are kept
stop_traffic() {
  docker stop -t 60 "$STACK-k6" >/dev/null; docker logs "$STACK-k6" > "$RUN_DIR/k6.log" 2>&1 || true
  docker rm "$STACK-k6" >/dev/null
  sed -i -E 's/eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+/[redacted]/g' "$RUN_DIR/k6-summary.json"
  awk -F, 'NR == 1 || $1 == "http_reqs"' "$RUN_DIR/k6-timeseries.csv" > "$RUN_DIR/k6.tmp"
  mv "$RUN_DIR/k6.tmp" "$RUN_DIR/k6-timeseries.csv"
}
