#!/usr/bin/env bash
# Release validation of lms-books through the gateway: the essential reads of the catalogue (query side), one write
# of the command side and the security of both. canary.sh can run it after every exposure step, with the canary header
# so that every request reaches the candidate; without the header it checks whatever the public route serves.
# canary.sh uses the post-deploy suite of ISSUE-17 (#46) by default (ci/validation/canary-validation.sh); this one runs
# in stack-up.sh, on machines without Python and with VALIDATION_CMD.
#
# Usage: validate-release.sh            env: TARGET_URL, CANARY_HEADER ("Name: value"), EXPECTED_RELEASE,
#                                            PROBE_ISBN, LMS_READER_USER/PASSWORD, LMS_LIBRARIAN_USER/PASSWORD
# Exit:  0 all checks passed · 1 a check of the release failed · 2 the suite could not run (login failed)
set -uo pipefail

TARGET_URL="${TARGET_URL:-${CANARY_GATEWAY_URL:-http://localhost:${CANARY_GATEWAY_PORT:-8100}}}"
CANARY_HEADER="${CANARY_HEADER:-}"
EXPECTED_RELEASE="${EXPECTED_RELEASE:-}"
# Book reserved for the write check (created by stack-up.sh), so the bootstrap dataset is not changed
PROBE_ISBN="${PROBE_ISBN:-9780306406157}"
# Test users of the bootstrap profile of lms-authnusers (no real accounts); override them outside the test stacks
READER_USER="${LMS_READER_USER:-manuel@gmail.com}"
READER_PASSWORD="${LMS_READER_PASSWORD:-Manuelino123!}"
LIBRARIAN_USER="${LMS_LIBRARIAN_USER:-maria@gmail.com}"
LIBRARIAN_PASSWORD="${LMS_LIBRARIAN_PASSWORD:-Mariaroberta!123}"

failures=0
extra=()
[[ -n "$CANARY_HEADER" ]] && extra=(-H "$CANARY_HEADER")

say() { printf '[validate] %s\n' "$*"; }

login() {                                                  # login <user> <password> -> token
  curl -s --max-time 10 -D - -o /dev/null -X POST "$TARGET_URL/api/public/login" \
    -H 'Content-Type: application/json' -d "{\"username\":\"$1\",\"password\":\"$2\"}" \
    | tr -d '\r' | sed -n 's/^[Aa]uthorization: *\(Bearer \)\{0,1\}//p' | head -1
}

# check <name> <expected-codes-regex> <body-regex|-> <curl args...>
check() {
  local name="$1" codes="$2" body_re="$3"; shift 3
  local out code ms body
  out="$(curl -s --max-time 10 -w '\n%{http_code} %{time_total}' "${extra[@]}" "$@")"
  code="$(tail -1 <<<"$out" | cut -d' ' -f1)"
  ms="$(tail -1 <<<"$out" | awk '{ printf "%d", $2 * 1000 }')"
  body="$(sed '$d' <<<"$out")"
  if [[ "$code" =~ ^($codes)$ ]] && { [[ "$body_re" == "-" ]] || grep -qE "$body_re" <<<"$body"; }; then
    say "PASS $name ($code, ${ms} ms)"
  else
    say "FAIL $name (HTTP $code, ${ms} ms, expected $codes${body_re:+ and body /$body_re/}): $(head -c 160 <<<"$body" | tr '\n' ' ')"
    failures=$((failures + 1))
  fi
}

say "target $TARGET_URL${CANARY_HEADER:+ with header '$CANARY_HEADER'}${EXPECTED_RELEASE:+, expected release $EXPECTED_RELEASE}"
reader="$(login "$READER_USER" "$READER_PASSWORD")"
librarian="$(login "$LIBRARIAN_USER" "$LIBRARIAN_PASSWORD")"
if [[ -z "$reader" || -z "$librarian" ]]; then
  say "ERROR the test users could not log in at $TARGET_URL/api/public/login: the suite did not run"
  exit 2
fi

# The candidate answers the requests with the canary header (proves the routing before trusting the results)
if [[ -n "$EXPECTED_RELEASE" && -n "$CANARY_HEADER" ]]; then
  for role in query command; do
    check "release of the $role side" 200 "\"release\":\"$EXPECTED_RELEASE\"" -H "X-LMS-Role: $role" \
      "$TARGET_URL/actuator/info"
  done
fi

# Query side: reads of the bootstrap catalogue (READER)
for isbn in 9789720706386 9789723716160 9789895612864; do
  check "book $isbn" 200 "\"isbn\":\"$isbn\"" -H "Authorization: Bearer $reader" "$TARGET_URL/api/books/$isbn"
done
check "search by title" 200 '"items":\[\{' -H "Authorization: Bearer $reader" -H 'Content-Type: application/json' \
  -X POST -d '{"page":{"number":1,"limit":5},"query":{"title":"O"}}' "$TARGET_URL/api/books/search"
check "authors by name" 200 '"authorNumber"' -H "Authorization: Bearer $reader" "$TARGET_URL/api/authors?name=Manuel"
check "unknown book" 404 - -H "Authorization: Bearer $reader" "$TARGET_URL/api/books/9780000000002"

# Command side: one copy added to the probe book (LIBRARIAN): database, Outbox and controller of the release
check "add a copy to the probe book" 201 '"copyId"' -H "Authorization: Bearer $librarian" -X POST \
  "$TARGET_URL/api/books/$PROBE_ISBN/copies"

# Security of both sides: no token, no access; a READER cannot write
check "read without a token" 401 - "$TARGET_URL/api/books/9789720706386"
check "write as READER" 403 - -H "Authorization: Bearer $reader" -X POST "$TARGET_URL/api/books/$PROBE_ISBN/copies"

if (( failures > 0 )); then
  say "RESULT: $failures check(s) failed"
  exit 1
fi
say "RESULT: all checks passed"
