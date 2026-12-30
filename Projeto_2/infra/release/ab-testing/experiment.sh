#!/usr/bin/env bash
# A/B experiment of lms-lendings (ISSUE-24 / #53, ODSOFT 4.4), controlled at runtime: no deployment, no restart.
#   experiment.sh <environment> status                            every run, from the most recent
#   experiment.sh <environment> start <participation> "<reason>"  new run with this % of the eligible readers, half in A
#                                                                 and half in B
#   experiment.sh <environment> start-aa <participation> "<reason>"  A/A test: both groups get A
#   experiment.sh <environment> results [run]                     counts, statistics and recommendation (ab_stats.py)
#   experiment.sh <environment> decide <A|B> "<reason>"           ends the last run; from now on everyone gets this
#                                                                 variant. "decide A" is the emergency stop
# Env: LMS_LIBRARIAN_USER / LMS_LIBRARIAN_PASSWORD (or LMS_TOKEN), GATEWAY_URL, MDE (smallest difference that matters)
set -euo pipefail
here="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$here/../../environments/lib.sh"
usage() { sed -n '3,11p' "$0" | sed 's/^# \{0,1\}//' >&2; exit 2; }
(( $# >= 2 )) || usage
load_environment "$1"; command="$2"; shift 2
case "$command" in
  status) ;;
  start | start-aa) [[ "${1:-}" =~ ^[0-9]+$ && -n "${2:-}" ]] || usage ;;
  results) [[ "${1:-1}" =~ ^[0-9]+$ ]] || usage ;;
  decide) [[ "${1:-}" =~ ^[AB]$ && -n "${2:-}" ]] || usage ;;
  *) usage ;;
esac
token="${LMS_TOKEN:-$(curl -s -m 15 -D - -o /dev/null -H 'Content-Type: application/json' "$GATEWAY_URL/api/public/login" \
  -d "{\"username\":\"${LMS_LIBRARIAN_USER:-maria@gmail.com}\",\"password\":\"${LMS_LIBRARIAN_PASSWORD:-Mariaroberta!123}\"}" \
  | tr -d '\r' | sed -n 's/^[Aa]uthorization: *\(Bearer \)\{0,1\}//p')}"
[[ -n "$token" ]] || die "login failed"
url="$GATEWAY_URL/api/lendings/experiments/lending-recommendations/runs"
# The body goes by stdin: Git Bash would change the accents of an argument.
# call <expected status> <curl arguments>: prints the body
call() {
  local expected="$1" answer; shift
  answer="$(curl -s -m 10 -w '\n%{http_code}' -H "Authorization: Bearer $token" "$@" || true)"
  [[ "${answer##*$'\n'}" == "$expected" ]] || die "HTTP ${answer##*$'\n'} ${answer%$'\n'*}"
  printf '%s\n' "${answer%$'\n'*}"
}
json() { local text="${1//\\/\\\\}"; printf '"%s"' "${text//\"/\\\"}"; }
last_run() {
  local runs; runs="$(call 200 "$url")"
  [[ "$runs" =~ \"run\":([0-9]+) ]] || die "the experiment never ran"
  echo "${BASH_REMATCH[1]}"
}
case "$command" in
  status) call 200 "$url" ;;
  start | start-aa)
    [[ "$command" == start ]] && aa=false || aa=true
    call 201 -H 'Content-Type: application/json' --data-binary @- "$url" \
      <<< "{\"participation\":$1,\"aaTest\":$aa,\"reason\":$(json "$2")}" ;;
  decide)
    run="$(last_run)"
    call 200 -X PATCH -H 'Content-Type: application/json' --data-binary @- "$url/$run" \
      <<< "{\"decision\":\"$1\",\"reason\":$(json "$2")}" ;;
  results)
    run="${1:-$(last_run)}"; python="$(command -v python3 || command -v python)"
    # On Windows "python3" may be the shortcut to the store, which does not run anything
    "$python" -c '' >/dev/null 2>&1 || python=python
    call 200 "$url/$run/results" | PYTHONIOENCODING=utf-8 "$python" "$here/ab_stats.py" --mde "${MDE:-0.15}" ;;
esac
