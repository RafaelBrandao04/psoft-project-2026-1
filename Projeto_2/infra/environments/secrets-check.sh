#!/usr/bin/env bash
# Looks for secrets where they must not be. Read-only, and never writes a value: only counts and places.
# Usage: secrets-check.sh [development|staging|production]
#   Without an environment: the versioned files of Projeto_2 (keys, tokens, API keys).
#   With one: also the real passwords and private key of that environment, read from its containers and searched in
#   the versioned files, the service and container definitions and the logs. Exit code 0 only when nothing is found.
set -euo pipefail
source "$(dirname "$0")/lib.sh"
(( $# <= 1 )) || { echo "Usage: $0 [development|staging|production]" >&2; exit 2; }
root="$(cd "$ENV_DIR/../.." && pwd)"
failures=0
check() {                                                  # check <description> <places found, one per line>
  local found; found="$(grep -c . <<< "$2" || true)"
  if (( found == 0 )); then printf 'PASS  %s\n' "$1"
  else printf 'FAIL  %s: %s\n' "$1" "$found"; sed 's/^/        /' <<< "$2" | head -10; failures=$((failures + 1)); fi
}
# git grep exits with 1 when it finds nothing; any other failure must not look like "no secrets"
search() { local rc=0; git -C "$root" grep -I "$@" || rc=$?; (( rc <= 1 )) || die "git grep failed"; }

in_repository=no
if git -C "$root" rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  in_repository=yes
  changed="$(git -C "$root" status --porcelain --untracked-files=no -- . | wc -l | tr -d ' ')"
  echo "## Versioned files, commit $(git -C "$root" rev-parse --short HEAD), $changed files changed since then"
  # The development key of the services, public since the first project: verify.sh proves that no environment accepts it
  DEVELOPMENT_KEY=10be3ddb6130895421882001757c9025355193b1
  keys="$(search -lE -e '-----BEGIN ([A-Z]+ )?PRIVATE KEY-----' -- . ':!*secrets-check.sh' | while read -r f; do
    [[ "$(git -C "$root" hash-object -- "$root/$f")" == "$DEVELOPMENT_KEY" ]] || echo "$f"; done)"
  check "private keys, other than the development one" "$keys"
  check "tokens of GitHub, AWS, Google or Slack" \
    "$(search -lE -e '(gh[pousr]_[A-Za-z0-9]{36}|github_pat_[A-Za-z0-9_]{50}|AKIA[0-9A-Z]{16}|AIza[A-Za-z0-9_-]{35}|xox[abpr]-[0-9A-Za-z-]{10})' -- .)"
  check "API keys with a value" \
    "$(search -niE -e '(api[-_.]?key|ninjas[-_.]?key)"?[[:space:]]*[=:][[:space:]]*"?[A-Za-z0-9+/_-]{24,}' -- . | cut -d: -f1,2)"
else echo "SKIP  versioned files: not a Git repository"; fi

if (( $# == 1 )); then
  load_environment "$1"
  stack_exists || die "not deployed"
  echo; echo "## $STACK in execution, $(date -u +%Y-%m-%dT%H:%M:%SZ)"
  work="$(mktemp -d)"; trap 'rm -rf "$work"' EXIT; chmod 700 "$work"
  # One search pattern per line: passwords, and one line of the private key. Empty optional secrets are left out
  for s in "${APP_SERVICES[@]}"; do
    c="$(docker ps -q --filter "label=com.docker.swarm.service.name=${STACK}_$s" | head -1)"
    [[ -n "$c" ]] || { echo "SKIP  $s: no replica" >&2; continue; }
    docker exec "$c" sh -c 'for f in /run/lms/*; do cat "$f"; echo; done; sed -n 2p /run/keys/jwt.private.pem 2>/dev/null || true'
  done | tr -d '\r' | sed -E 's#^mongodb://[^:]*:([^@]*)@.*#\1#' | grep -E '^.{12,}$' | sort -u > "$work/patterns" || true
  total="$(wc -l < "$work/patterns" | tr -d ' ')"
  (( total > 0 )) || die "no secret could be read from the containers"
  echo "Values searched: $total"

  if [[ "$in_repository" == yes ]]; then
    check "in the versioned files" "$(search -lF -f "$(host_path "$work/patterns")" -- .)"
  fi
  docker service ls --filter "label=com.docker.stack.namespace=$STACK" --format '{{.Name}}' > "$work/services"
  docker ps -aq --filter "label=com.docker.stack.namespace=$STACK" > "$work/containers"
  xargs docker service inspect < "$work/services" > "$work/definitions"
  xargs docker inspect < "$work/containers" >> "$work/definitions"
  check "in the definitions of services and containers" "$(grep -nF -f "$work/patterns" "$work/definitions" | cut -d: -f1 | sed 's/^/line /' || true)"

  # Logs of every container that still exists, also the ones that were replaced
  while read -r c; do
    docker logs "$c" > "$work/log" 2>&1 || die "logs of $c not available"
    lines=$(( ${lines:-0} + $(wc -l < "$work/log") ))
    name="$(docker inspect --format '{{index .Config.Labels "com.docker.swarm.task.name"}}' "$c" | cut -d. -f1,2)"
    if grep -qF -f "$work/patterns" "$work/log"; then echo "$name" >> "$work/logs-secrets"; fi
    # Three parts in base64: a signed token, valid for whoever reads the log
    if grep -qE 'eyJ[A-Za-z0-9_-]{8,}\.eyJ[A-Za-z0-9_-]{8,}\.[A-Za-z0-9_-]{20,}' "$work/log"; then echo "$name" >> "$work/logs-tokens"; fi
  done < "$work/containers"
  touch "$work/logs-secrets" "$work/logs-tokens"
  echo "Logs read: ${lines:-0} lines of $(wc -l < "$work/containers" | tr -d ' ') containers"
  check "in the logs" "$(cat "$work/logs-secrets")"
  check "access tokens in the logs" "$(cat "$work/logs-tokens")"
fi

echo; if (( failures > 0 )); then echo "RESULT: $failures checks failed"; exit 1; fi; echo "RESULT: no secrets found"
