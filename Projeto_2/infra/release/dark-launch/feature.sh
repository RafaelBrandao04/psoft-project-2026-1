#!/usr/bin/env bash
# Dark launch and kill switch of a feature of lms-lendings (ISSUE-21 / #50, ODSOFT 4.3), at runtime: no deployment, no
# restart. Every change is versioned in the database of the service, with who made it and why.
#   feature.sh <environment> status  [feature]            state now
#   feature.sh <environment> history [feature]            every change
#   feature.sh <environment> kill    "<reason>" [feature] off for everyone, the staff included. The exposure stays
#   feature.sh <environment> on      "<reason>" [feature] on again, with the exposure it had
#   feature.sh <environment> dark    "<reason>" [feature] only the staff, with the preview header; runs in shadow
#   feature.sh <environment> public  "<reason>" [feature] everyone. Does not turn on a feature that was killed
# Env: LMS_LIBRARIAN_USER / LMS_LIBRARIAN_PASSWORD (or LMS_TOKEN), GATEWAY_URL
set -euo pipefail
source "$(dirname "$0")/../../environments/lib.sh"
usage() { sed -n '4,10p' "$0" | sed 's/^# \{0,1\}//' >&2; exit 2; }
(( $# >= 2 )) || usage
load_environment "$1"; command="$2"; shift 2
case "$command" in
  status | history) reason=""; feature="${1:-lending-eligibility}" ;;
  kill | on | dark | public) (( $# >= 1 )) && [[ -n "$1" ]] || usage; reason="$1"; feature="${2:-lending-eligibility}" ;;
  *) usage ;;
esac
case "$command" in kill) change='"enabled":false' ;; on) change='"enabled":true' ;;
  dark) change='"exposure":"DARK"' ;; public) change='"exposure":"PUBLIC"' ;; esac

token="${LMS_TOKEN:-$(curl -s -m 15 -D - -o /dev/null -H 'Content-Type: application/json' "$GATEWAY_URL/api/public/login" \
  -d "{\"username\":\"${LMS_LIBRARIAN_USER:-maria@gmail.com}\",\"password\":\"${LMS_LIBRARIAN_PASSWORD:-Mariaroberta!123}\"}" \
  | tr -d '\r' | sed -n 's/^[Aa]uthorization: *\(Bearer \)\{0,1\}//p')}"
[[ -n "$token" ]] || die "login failed"
url="$GATEWAY_URL/api/lendings/features/$feature"
call() { curl -s -m 10 -w '\n%{http_code}' -H "Authorization: Bearer $token" "$@" || true; }
case "$command" in
  status) answer="$(call "$url")" ;;
  history) answer="$(call "$url/history")" ;;
  *) reason="${reason//\\/\\\\}"; reason="${reason//\"/\\\"}"
    # 409: someone else changed it at the same moment. The change only has the fields it wants, so it can be repeated
    for _ in 1 2 3 4 5; do
      # The body goes by stdin: Git Bash would change the accents of an argument
      answer="$(call -X PATCH -H 'Content-Type: application/json' --data-binary @- "$url" <<< "{$change,\"reason\":\"$reason\"}")"
      [[ "${answer##*$'\n'}" == 409 ]] || break
    done ;;
esac
printf '%s\n' "${answer%$'\n'*}"
[[ "${answer##*$'\n'}" == 200 ]] || die "HTTP ${answer##*$'\n'}"
