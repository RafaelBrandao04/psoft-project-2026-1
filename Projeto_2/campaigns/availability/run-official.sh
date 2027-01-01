#!/usr/bin/env bash
# The official availability campaign (ISSUE-27 / #56, C-AVAIL, protocol v1.0-frozen): a disposable copy of the Staging of
# infra/environments, with the four microservices, and the same scenarios, traffic and analysis of run-availability.sh.
#
# Usage: run-official.sh up                      creates the environment (images: BOOKS_IMAGE, AUTHNUSERS_IMAGE,
#                                                READERS_IMAGE, LENDINGS_IMAGE, as in environment.sh)
#        run-official.sh all [filter-regex]      every scenario, REPETITIONS (2) times; the ones already measured are skipped
#        run-official.sh <scenario> [repetition] one measured run; TARGET chooses the service of replica-kill
#        run-official.sh catalogue              fills the catalogue up to BOOKS (6000) books; "all" does it before mongo-down
#        run-official.sh down                    removes the environment, its data and its secrets
# Scenarios: the ones of run-availability.sh and
#   lendings-down       every replica of lms-lendings down for FAULT_SECONDS, in the middle of an RF2 and of an RF3
#   postgres-down       the PostgreSQL of lms-books down for FAULT_SECONDS (each service has its own)
# It needs about 4.5 GB of memory in Docker: with 6.7 GB, no other environment can be up.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"; infra="$here/../../infra/environments"
# Exported before the file of the environment is read: this copy and never the real Staging
export STACK="${STACK:-lms-avail}" GATEWAY_PORT="${GATEWAY_PORT:-8310}"
source "$infra/lib.sh"
[[ "$STACK" != lms-staging && "$STACK" != lms-production ]] || die "mongo-empty deletes data: not in $STACK"
load_environment staging
source "$here/../rollout-release/lending-lib.sh"
usage() { sed -n '5,15p' "$0" | sed 's/^# \{0,1\}//' >&2; exit 2; }
(( $# >= 1 )) || usage
REPLICAS="${REPLICAS:-2}"                                   # of each microservice; "up" takes them from staging.env
VIEW_PORT="${VIEW_PORT:-18098}"; FAULT_SECONDS="${FAULT_SECONDS:-40}"
SCENARIO="$1"; TARGET="${TARGET:-books-query}"

wait_view() { "$PY" "$(host_path "$here/scenario.py")" ready --layout environment --traefik-api "http://127.0.0.1:$VIEW_PORT" --stack "$STACK" \
  --replicas "$REPLICAS"; }
start_view() {
  docker rm -f "$STACK-view" >/dev/null 2>&1 || true
  docker run -d --name "$STACK-view" --restart unless-stopped --network "${STACK}_edge" -p "127.0.0.1:$VIEW_PORT:8080" \
    -v "$(host_path "$here"):/app:ro" python:3.12.8-alpine python -u /app/gateway_view.py >/dev/null
}
count_books() {
  docker exec "$(docker ps -q --filter "label=com.docker.swarm.service.name=${STACK}_postgres-books")" \
    psql -U lms -d books_1 -Atc 'select count(*) from book' | tr -d '\r'
}
# fill_catalogue: with the 10 books of the seed data, rebuilding the read model would say nothing about its duration
fill_catalogue() {
  local books projected i
  # Only once: the service refuses an existing book with 400, and the load would retry all of them for over 2 hours
  if (( $(count_books) < ${BOOKS:-6000} )); then
    LMS_USERNAME="${LMS_LIBRARIAN_USER:-maria@gmail.com}" LMS_PASSWORD="${LMS_LIBRARIAN_PASSWORD:-Mariaroberta!123}" \
      "$PY" "$(host_path "$CAMPAIGNS/load/catalog_search.py")" seed --base-url "$GATEWAY_URL" --books "${BOOKS:-6000}"
  fi
  books="$(count_books)"
  for (( i = 0; i < 120; i++ )); do
    # shellcheck disable=SC2016
    projected="$(docker exec "$(docker ps -q --filter "label=com.docker.swarm.service.name=${STACK}_mongo-books")" sh -c \
      'mongosh --quiet -u lms -p "$(cat /run/secrets/mongo_password)" --authenticationDatabase admin books_query --eval "db.book_views.countDocuments({})"' | tr -d '\r')"
    if [[ "$projected" == "$books" ]]; then log "$books books in PostgreSQL and in MongoDB"; return 0; fi
    sleep 5
  done
  die "MongoDB has $projected books and PostgreSQL has $books"
}

case "$SCENARIO" in
  catalogue) fill_catalogue; exit 0 ;;
  up) "$infra/environment.sh" up staging; start_view; exit 0 ;;
  down) docker rm -f "$STACK-view" "$STACK-k6" >/dev/null 2>&1 || true; "$infra/environment.sh" destroy staging; exit 0 ;;
  all)
    failed=0
    # In this order: an update takes 10 minutes, and notification-failure leaves lms-readers with other addresses
    for item in replica-kill:{books-query,books-command,readers,lendings} gateway-kill broker-down auth-down lendings-down postgres-down \
                mongo-down mongo-empty service-update health-rollback undetected-release notification-failure; do
      scenario="${item%%:*}"; target="${item#*:}"; label="staging-${item/:/-}"
      [[ "$label" =~ ${2:-.} ]] || continue
      for r in $(seq 1 "${REPETITIONS:-2}"); do
        compgen -G "$here/results/*_${label}_r$r/result.json" >/dev/null && continue
        [[ "$scenario" != mongo-* ]] || "$0" catalogue || { log "FAILED catalogue"; failed=1; continue; }
        if [[ "$scenario" == notification-failure ]]; then LABEL="$label" "$here/run-notification-failure.sh" staging "$r"
        else TARGET="$target" "$0" "$scenario" "$r"; fi || { log "FAILED $label r$r"; failed=1; }
      done
    done
    "$PY" "$(host_path "$here/aggregate.py")" || failed=1
    exit "$failed" ;;
esac

REP="${2:-1}"; label="staging-$SCENARIO"
if [[ "$SCENARIO" == replica-kill ]]; then label="$label-$TARGET"; else TARGET=books-query; fi
RUN_ID="$(date -u +%Y%m%d-%H%M%S)_${label}_r${REP}"; RUN_DIR="$here/results/$RUN_ID"
stack_exists || die "$STACK is not up: $0 up"
# After notification-failure, lms-readers calls a sink that is gone and its queue grows: the lendings would never agree
! docker service inspect --format '{{.Spec.TaskTemplate.ContainerSpec.Env}}' "${STACK}_readers" | grep -q notification-sink \
  || die "lms-readers still has the addresses of notification-failure: $0 up puts the ones of the environment back"
K6="$STACK-k6"
cleanup() {
  [[ ! -d "$RUN_DIR" ]] || touch "$RUN_DIR/.stop"
  docker rm -f "$K6" >/dev/null 2>&1 || true
  sleep 1; rm -f "$RUN_DIR/.stop"
}

log "Run $RUN_ID"
note_updates                                               # the rollback that the previous run provoked is not a fault
wait_ready 900 || die "the environment is not whole"
[[ -n "$(docker ps -q --filter "name=^$STACK-view$")" ]] || start_view
wait_view
docker exec "$(docker ps -q --filter "label=com.docker.swarm.service.name=${STACK}_rabbitmq")" bash -c \
  'for q in $(rabbitmqctl -q list_queues name --no-table-headers | grep "\.dlq$"); do rabbitmqctl -q purge_queue "$q"; done' >/dev/null
prepare_copies
mkdir -p "$RUN_DIR"; trap cleanup EXIT
export K6_VERSION_USED="${K6_IMAGE##*:}"
"$CAMPAIGNS/common/collect-meta.sh" --campaign availability --scenario "$label" --env staging --repetition "$REP" \
  --orchestrator swarm --filter "$STACK" --author "${AUTHOR:-Rafael Brandão}" \
  --notes "Disposable copy of the Staging of infra/environments ($STACK)" --output "$RUN_DIR/run-meta.json" >/dev/null

SEED="$(printf '%05d' $(( $(date +%s) / 10 % 100000 )))"
k6() {                                                     # k6 <docker args> -- <k6 args>: inside the network of the gateway
  local args=(); while [[ "$1" != "--" ]]; do args+=("$1"); shift; done; shift
  docker run "${args[@]}" --name "$K6" --network "${STACK}_edge" -v "$(host_path "$CAMPAIGNS"):/scripts" -e BASE_URL=http://gateway \
    -e LENDINGS=true -e K6_CSV_TIME_FORMAT=unix_milli "$K6_IMAGE" run --quiet "$@" /scripts/availability/availability-traffic.js
}
# Warm-up in its own process, so that its requests stay out of the results (protocol, section 4.3)
k6 --rm -e DURATION=30s -e "RUN_SEED=$(printf '%05d' $(( (10#$SEED + 50000) % 100000 )))" -- >/dev/null 2>&1 \
  || die "the warm-up failed: the environment does not serve the requests of the test"

"$CAMPAIGNS/common/collect-metrics.sh" --output "$RUN_DIR/container-metrics.csv" --interval 1 --mode swarm --filter "^${STACK}_" \
  --stop-file "$RUN_DIR/.stop" > "$RUN_DIR/collect-metrics.log" 2>&1 &
METRICS_PID=$!
results="/scripts/availability/results/$RUN_ID"
k6 -d -e "RUN_SEED=$SEED" -- --summary-trend-stats="avg,min,med,max,p(90),p(95),p(99)" \
  --summary-export="$results/k6-summary.json" --out "csv=$results/k6-timeseries.csv" >/dev/null

args=("$SCENARIO" --layout environment --run-dir "$(host_path "$RUN_DIR")" --stack "$STACK" --gateway "$GATEWAY_URL"
  --traefik-api "http://127.0.0.1:$VIEW_PORT" --target "$TARGET" --replicas "$REPLICAS" --repetition "$REP" --seed "$SEED" --fault-seconds "$FAULT_SECONDS"
  --update-image "${UPDATE_IMAGE:-$(docker service inspect --format '{{.Spec.TaskTemplate.ContainerSpec.Image}}' "${STACK}_books-query")}"
  --pre "${PRE_SECONDS:-30}" --post "${POST_SECONDS:-30}")
"$PY" "$(host_path "$here/scenario.py")" inject "${args[@]}" 2>&1 | tee "$RUN_DIR/scenario.log"

docker stop -t 30 "$K6" >/dev/null
docker logs "$K6" > "$RUN_DIR/k6.log" 2>&1 || true
docker rm "$K6" >/dev/null
touch "$RUN_DIR/.stop"; wait "$METRICS_PID" || true; rm -f "$RUN_DIR/.stop"
# k6 exports what setup() returned, which includes the JWTs of the test users: they never go to Git
sed -i -E 's/eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+/[redacted]/g' "$RUN_DIR/k6-summary.json" "$RUN_DIR/k6.log"
"$PY" "$(host_path "$here/scenario.py")" analyze "${args[@]}" 2>&1 | tee -a "$RUN_DIR/scenario.log"
"$PY" "$(host_path "$CAMPAIGNS/common/summarize-run.py")" --run-dir "$(host_path "$RUN_DIR")" >/dev/null || log "WARNING: summarize-run.py failed"
log "Measured; evidence in $RUN_DIR"
sleep "${COOL_DOWN_SECONDS:-30}"                             # protocol, section 4.3
