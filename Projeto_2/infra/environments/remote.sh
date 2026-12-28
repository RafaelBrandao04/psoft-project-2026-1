#!/usr/bin/env bash
# Runs a command against the Docker engine of a remote server, over SSH (ISSUE-16 / #45, ODSOFT 3.3).
#
#   remote.sh <command> [arguments]        e.g.  REMOTE_HOST=... ./remote.sh ./environment.sh up production
#
# One SSH connection, opened again if it drops, carries everything while the command runs: a local port to the Docker socket of the server
# (DOCKER_HOST) and another to its gateway (GATEWAY_URL). Nothing is copied to the server, and its Docker API is
# never open to the network. The images come from the registry with the login of this machine.
#
# REMOTE_HOST         server (required)                     REMOTE_USER  user (deploy)
# REMOTE_SSH_PORT     SSH port (22)                         REMOTE_KEY   private key file (default: the SSH agent)
# REMOTE_KNOWN_HOSTS  file with the public key of the server (~/.ssh/known_hosts). An unknown or changed server is
#                     refused: there is no option to skip the check.
# REMOTE_GATEWAY_PORT port of the gateway in the server (8400, production)
set -euo pipefail
(( $# >= 1 )) || { sed -n '2,18p' "$0" | sed 's/^# \{0,1\}//'; exit 2; }
: "${REMOTE_HOST:?set REMOTE_HOST to the server}"

work="$(mktemp -d)"; tunnel=""
cleanup() { [[ -z "$tunnel" ]] || kill "$tunnel" 2>/dev/null || true; wait 2>/dev/null; rm -rf "$work"; }
trap cleanup EXIT

options=(-N -T -p "${REMOTE_SSH_PORT:-22}" -o BatchMode=yes -o StrictHostKeyChecking=yes -o ExitOnForwardFailure=yes
         -o ConnectTimeout=15 -o ServerAliveInterval=15 -o ServerAliveCountMax=4)
if [[ -n "${REMOTE_KNOWN_HOSTS:-}" ]]; then               # copied: ssh takes a space in the path as a separator
  tr -d '\r' < "$REMOTE_KNOWN_HOSTS" > "$work/known_hosts"; options+=(-o "UserKnownHostsFile=$work/known_hosts")
fi
if [[ -n "${REMOTE_KEY:-}" ]]; then
  # A private copy: SSH refuses keys that others can read, as the ones Jenkins writes may be
  (umask 077; tr -d '\r' < "$REMOTE_KEY" > "$work/key"); chmod 600 "$work/key"
  options+=(-i "$work/key" -o IdentitiesOnly=yes)
fi

# Runs in the background. A connection that never worked is not repeated: the key, the server or a port is wrong
keep_tunnel() {
  local connection
  trap 'kill "$connection" 2>/dev/null; exit 0' TERM
  while true; do
    ssh "${options[@]}" -L "127.0.0.1:$docker_port:/var/run/docker.sock" \
      -L "127.0.0.1:$gateway_port:127.0.0.1:${REMOTE_GATEWAY_PORT:-8400}" \
      "${REMOTE_USER:-deploy}@$REMOTE_HOST" 2>> "$work/ssh.log" & connection=$!
    wait "$connection" || true
    [[ -f "$work/worked" ]] || exit 1
    echo "remote.sh: connection lost, connecting again" >&2
    sleep 2
  done
}

# Free local ports, random to let two deployments run on the same machine
for _ in 1 2 3 4 5; do
  docker_port=$(( 20000 + RANDOM % 20000 )); gateway_port=$(( docker_port + 1 ))
  : > "$work/ssh.log"; keep_tunnel & tunnel=$!
  for _ in $(seq 40); do
    kill -0 "$tunnel" 2>/dev/null || break
    if curl -s -m 5 -o /dev/null "http://127.0.0.1:$docker_port/_ping"; then touch "$work/worked"; break 2; fi
    sleep 0.5
  done
  kill "$tunnel" 2>/dev/null || true; tunnel=""
  grep -qiE 'address already in use|cannot listen' "$work/ssh.log" || break
done
if [[ -z "$tunnel" ]]; then
  echo "remote.sh: no connection to the Docker engine of $REMOTE_HOST:" >&2; sort -u "$work/ssh.log" | tail -5 >&2; exit 1
fi

export DOCKER_HOST="tcp://127.0.0.1:$docker_port" GATEWAY_URL="http://127.0.0.1:$gateway_port"
# A Docker context would win over DOCKER_HOST and the command would run on the local engine
unset DOCKER_CONTEXT
echo "remote.sh: Docker engine of $(command docker info --format '{{.Name}} ({{.ServerVersion}}, {{.NCPU}} CPUs, {{.MemTotal}} bytes)')" >&2
status=0; "$@" || status=$?
exit "$status"
