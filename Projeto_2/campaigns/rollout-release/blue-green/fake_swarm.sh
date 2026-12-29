#!/usr/bin/env bash
# Docker and Traefik simulated for test_blue_green_scripts.py: enough of `docker` and `curl` for blue-green.sh to run a
# whole deploy with no Swarm. State in $FAKE_STATE: <slot>.replicas, <slot>.<label>, active-slot.yml and requests.<slot>.
# Usage: fake_swarm.sh docker|curl|validation <arguments of the real command>
set -uo pipefail
S="$FAKE_STATE"
tool="$1"; shift
last="${*: -1}"
replicas() { cat "$S/$1.replicas"; }

fake_docker() {
  local slot="${last%%=*}"; slot="${slot##*-}"
  case "$1 ${2:-}" in
    "ps "*) echo traefik ;;
    "exec "*) cat > "$S/active-slot.yml" ;;
    "service inspect")
      if [[ "$*" == *"range .Spec"* ]]; then echo "SPRING_PROFILES_ACTIVE=bootstrap"
      else local label="${4#*\"}"; cat "$S/$slot.${label%%\"*}" 2>/dev/null; echo; fi ;;
    "service ls")
      local s n ready
      for s in blue green; do
        n="$(replicas "$s")"; ready="$n"
        [[ "${FAKE_NOT_READY:-}" == "$s" ]] && ready=0
        echo "${BG_STACK}_authnusers-$s $ready/$n"
      done ;;
    "service scale") echo "${last##*=}" > "$S/$slot.replicas" ;;
    "service update")
      while (( $# > 1 )); do
        case "$1" in
          --label-add) printf %s "${2#*=}" > "$S/$slot.${2%%=*}"; shift ;;
          --replicas) echo "$2" > "$S/$slot.replicas"; shift ;;
        esac
        shift
      done ;;
    *) echo "fake docker: unexpected command: $*" >&2; exit 64 ;;
  esac
}

fake_curl() {
  local live slot n i
  live="$(grep -o 'name: authnusers-[a-z]*' "$S/active-slot.yml" | sed 's/.*-//')"
  case "$last" in
    */services/authnusers-active@file) echo "{\"weighted\":{\"services\":[{\"name\":\"authnusers-$live@swarm\"}]}}" ;;
    */services/authnusers-*@swarm)
      slot="${last##*authnusers-}"; slot="${slot%@*}"
      [[ "${FAKE_NOT_READY:-}" == "$slot" ]] && return 0
      for (( i = 0; i < $(replicas "$slot"); i++ )); do printf '"http://10.0.0.%s:8084":"UP",' "$i"; done ;;
    */routers/dark-*)
      n="${last##*/}"; slot="$(grep -A4 "${n%@file}:" "$S/active-slot.yml" | sed -n 's/.*service: //p')"
      # Like the real API, the 404 repeats the router name
      if [[ -n "$slot" ]]; then echo "{\"service\":\"$slot\",\"name\":\"$n\"}"
      else echo "{\"message\":\"router not found: $n\"}"; fi ;;
    */metrics)                                             # every scrape finds 5 more requests on the live slot
      echo $(( $(cat "$S/requests.$live" 2>/dev/null || echo 0) + 5 )) > "$S/requests.$live"
      for slot in blue green; do
        echo "traefik_service_requests_total{code=\"200\",service=\"authnusers-$slot@swarm\"} $(cat "$S/requests.$slot" 2>/dev/null || echo 0)"
      done ;;
  esac
}

case "$tool" in
  docker) fake_docker "$@" ;;
  curl) fake_curl ;;
  validation) [[ -z "${INJECT_FAILURE:-}" && ( -z "${FAKE_DARK_FAILS:-}" || -z "${SLOT_HEADER:-}" ) ]] ;;
esac
