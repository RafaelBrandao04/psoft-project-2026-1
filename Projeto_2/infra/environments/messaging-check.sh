#!/usr/bin/env bash
# Tells when domain events are stuck, which nothing else shows: requests keep answering 200 while a Saga is never
# compensated or a copy of the data stays old. Read-only: queues from RabbitMQ, Outbox from the database of each service.
#
#   messaging-check.sh <development|staging|production>                 checks once
#   messaging-check.sh <development|staging|production> --watch <s>     repeats, and only writes when something changes
#
# It alerts on: messages in a dead letter queue, messages waiting in a queue without consumers, events in FAILED, and
# events waiting in the Outbox for MAX_PENDING_S (60 s, the limit at which the services write it in the log).
# Exit code: 0 nothing stuck, 1 alerts, 2 something could not be read (a check that did not run is not a pass).
# ALERT_WEBHOOK_URL, optional: receives each change as {"text": "..."} (the format of Slack).
set -euo pipefail
source "$(dirname "$0")/lib.sh"
usage() { sed -n '2,12p' "$0" | sed 's/^# \{0,1\}//' >&2; exit 2; }
(( $# == 1 )) || { (( $# == 3 )) && [[ "$2" == --watch && "$3" =~ ^[1-9][0-9]*$ ]]; } || usage
[[ "$1" =~ ^(development|staging|production)$ ]] || usage
load_environment "$1"; every="${3:-0}"
MAX_PENDING_S="${MAX_PENDING_S:-60}"
[[ "$MAX_PENDING_S" =~ ^[0-9]+$ ]] || usage

container_of() { docker ps -q --filter "label=com.docker.swarm.service.name=${STACK}_$1" --filter health=healthy | head -1; }

# Each line found: "<ALERT|UNKNOWN> <what> | <detail>". The part before "|" identifies it from one round to the next
queues() {
  local c out; c="$(container_of rabbitmq)"
  if [[ -z "$c" ]] || ! out="$(docker exec "$c" rabbitmqctl -q --no-table-headers list_queues name messages consumers 2>/dev/null)"; then
    echo "UNKNOWN RabbitMQ | no answer: the queues were not read"; return
  fi
  tr -d '\r' <<< "$out" | awk -F'\t' '
    $1 !~ /^lms\./ { next }                                # temporary queues of the feature flags
    { queue[$1] = 1 }
    $1 ~ /\.dlq$/ { if ($2 > 0) print "ALERT " $1 " | " $2 " messages rejected by the consumer"; next }
    { main++; if ($2 > 0 && $3 == 0) print "ALERT " $1 " | " $2 " messages and no consumer" }
    END {
      if (!main) print "UNKNOWN RabbitMQ | no queue of the LMS found"
      for (q in queue) if (q !~ /\.dlq$/ && !((q ".dlq") in queue)) print "ALERT " q " | has no dead letter queue"
    }'
}
outbox() {                                                 # outbox <database service> <database>
  local c out failed pending age; c="$(container_of "postgres-$1")"
  if [[ -z "$c" ]] || ! out="$(docker exec "$c" psql -U lms -d "$2" -v ON_ERROR_STOP=1 -AtF' ' -c "
      SELECT count(*) FILTER (WHERE status = 'FAILED'), count(*) FILTER (WHERE status = 'PENDING'),
             coalesce(floor(extract(epoch FROM now() - min(created_at) FILTER (WHERE status = 'PENDING'))), 0)
      FROM outbox_events WHERE status <> 'PUBLISHED'" 2>/dev/null)"; then
    echo "UNKNOWN Outbox of $2 | the database did not answer"; return
  fi
  read -r failed pending age <<< "${out//$'\r'/}"
  if (( failed > 0 )); then echo "ALERT Outbox of $2, FAILED | $failed events refused by the broker"; fi
  if (( pending > 0 && age >= MAX_PENDING_S )); then
    echo "ALERT Outbox of $2, PENDING | $pending events, the oldest for $age s"
  fi
}
round() {
  if ! stack_exists; then echo "UNKNOWN $STACK | not deployed, or Docker does not answer"; return; fi
  queues; outbox books books_1; outbox users users_1; outbox readers readers_1; outbox lendings lendings_1
}
notify() {                                                 # a webhook that fails must not stop the checks
  [[ -n "${ALERT_WEBHOOK_URL:-}" ]] || return 0
  local text; text="$(sed 's/\\/\\\\/g; s/"/\\"/g' <<< "$1" | awk '{ printf "%s%s", (NR > 1 ? "\\n" : ""), $0 }')"
  curl -sf -m 10 -o /dev/null -H 'Content-Type: application/json' -d "{\"text\":\"$text\"}" "$ALERT_WEBHOOK_URL" \
    || log "the webhook did not accept the alert" >&2
}

previous=""
while true; do
  found="$(round | sort)"
  current="$(sed 's/ | .*//' <<< "$found")"
  if [[ "$current" != "$previous" || "$every" == 0 ]]; then
    if [[ -n "$found" ]]; then message="$found"; else message="OK nothing stuck"; fi
    while IFS= read -r line; do log "$line"; done <<< "$message"
    # The first round only notifies problems; afterwards, also that they are over
    if [[ "$current" != "$previous" ]]; then notify "[$STACK] $message"; fi
    previous="$current"
  fi
  (( every > 0 )) || break
  sleep "$every"
done
if grep -q '^UNKNOWN' <<< "$found"; then exit 2; fi
if [[ -n "$found" ]]; then exit 1; fi
