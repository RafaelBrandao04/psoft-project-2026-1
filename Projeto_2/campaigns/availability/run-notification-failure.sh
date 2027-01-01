#!/usr/bin/env bash
# One measured run of QA-AVAIL-03 (ISSUE-27 / #56): an external notification channel of lms-readers fails while lendings
# go on. The SMTP server first refuses the connections and then accepts them without answering; the SMS gateway and the
# webhook keep working. About 5 minutes. What is measured is in notification_failure.py.
#   run-notification-failure.sh <environment> [repetition]
# The environment is one of infra/environments (STACK and GATEWAY_PORT in the shell select another copy of it). Its
# lms-readers keeps the addresses of the sink: use an environment that can be thrown away, never production.
# Exit 0 when the run was measured, whether or not the criteria were met (result.json).
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"; infra="$here/../../infra/environments"
source "$infra/lib.sh"
(( $# >= 1 )) || { sed -n '5p' "$0" | sed 's/^# *//' >&2; exit 2; }
environment="$1"; rep="${2:-1}"
[[ "$environment" != production ]] || die "this test changes the configuration of lms-readers: not in production"
load_environment "$environment"
RUN_DIR="$here/results/$(date -u +%Y%m%d-%H%M%S)_${LABEL:-notification-failure}_r$rep"; mkdir -p "$RUN_DIR"
source "$here/../rollout-release/lending-lib.sh"
SINK_PORT="${SINK_PORT:-18099}"
trap 'docker rm -f "$STACK-k6" "$STACK-sink" >/dev/null 2>&1 || true' EXIT

docker rm -f "$STACK-sink" >/dev/null 2>&1 || true
docker run -d --name "$STACK-sink" --network "${STACK}_edge" --network-alias notification-sink \
  -p "127.0.0.1:$SINK_PORT:8080" -v "$(host_path "$here"):/app:ro" python:3.12.8-alpine python -u /app/notification_sink.py >/dev/null
# Always restarted: the HTTP client of the SMS and webhook channels keeps the address of an earlier sink for 10 minutes
log "lms-readers restarts and sends its notifications to the sink"
note_updates
docker service update --quiet --force --env-add SPRING_MAIL_HOST=notification-sink --env-add SPRING_MAIL_PORT=2525 \
  --env-add SPRING_MAIL_SMTP_AUTH=false --env-add SPRING_MAIL_SMTP_STARTTLS=false \
  --env-add NOTIFICATION_SMS_GATEWAY_URL=http://notification-sink:8080/sms \
  --env-add NOTIFICATION_WEBHOOK_URL=http://notification-sink:8080/webhook "${STACK}_readers" >/dev/null
wait_ready 900 || die "the environment is not ready"
broker="$(docker ps -q --filter "label=com.docker.swarm.service.name=${STACK}_rabbitmq")"
for (( i = 0; ; i++ )); do                                 # what an earlier run left in the queue would delay this one
  [[ "$(docker exec "$broker" rabbitmqctl -q list_queues name messages --no-table-headers | awk '$1 == "lms.readers.lendings.queue" {print $2}' | tr -d '\r')" != 0 ]] || break
  (( i < 60 )) || die "lms.readers.lendings.queue does not empty"; sleep 2
done
prepare_copies
"$CAMPAIGNS/common/collect-meta.sh" --campaign availability --scenario "${LABEL:-notification-failure}" --env "$environment" \
  --repetition "$rep" --orchestrator swarm --filter "$STACK" --author "${AUTHOR:-Rafael Brandão}" \
  --output "$RUN_DIR/run-meta.json" >/dev/null

results="/scripts/${RUN_DIR#"$CAMPAIGNS"/}"
docker rm -f "$STACK-k6" >/dev/null 2>&1 || true
docker run -d --name "$STACK-k6" --network "${STACK}_edge" -v "$(host_path "$CAMPAIGNS"):/scripts" \
  -e K6_CSV_TIME_FORMAT=unix_milli "$K6_IMAGE" run --quiet --summary-export="$results/k6-summary.json" \
  --out "csv=$results/k6-timeseries.csv" /scripts/rollout-release/lending-traffic.js >/dev/null
args=(--run-dir "$(host_path "$RUN_DIR")" --stack "$STACK" --sink "http://127.0.0.1:$SINK_PORT")
"$PY" "$(host_path "$here/notification_failure.py")" inject "${args[@]}"
docker stop -t 60 "$STACK-k6" >/dev/null; docker logs "$STACK-k6" > "$RUN_DIR/k6.log" 2>&1 || true
"$PY" "$(host_path "$here/notification_failure.py")" analyze "${args[@]}" | tee "$RUN_DIR/scenario.log"
# The tokens of setup() never go to Git; of the time series only the durations of the measured requests are kept
sed -i -E 's/eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+/[redacted]/g' "$RUN_DIR/k6-summary.json" "$RUN_DIR/k6.log"
awk -F, 'NR == 1 || $1 == "http_req_duration"' "$RUN_DIR/k6-timeseries.csv" > "$RUN_DIR/k6.tmp"
mv "$RUN_DIR/k6.tmp" "$RUN_DIR/k6-timeseries.csv"
log "Measured; evidence in $RUN_DIR"
