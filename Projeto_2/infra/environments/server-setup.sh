#!/usr/bin/env bash
# Prepares an Ubuntu server to run the environments (ISSUE-16 / #45). Run once as root; it can be repeated.
#   server-setup.sh <public-key-file>      key of the pipeline (Jenkins), the only way in for the user "deploy"
# Installs Docker from its official repository, creates the user, starts a single-node Swarm and limits the logs.
set -euo pipefail
[[ "$(id -u)" == 0 ]] || { echo "Run as root" >&2; exit 1; }
[[ -f "${1:-}" ]] || { echo "Usage: $0 <public-key-file>" >&2; exit 2; }
key="$(tr -d '\r' < "$1")"
[[ "$key" =~ ^(ssh-ed25519|ssh-rsa|ecdsa-) ]] || { echo "$1 is not a public key" >&2; exit 1; }

if ! command -v docker >/dev/null; then
  echo ">>> Installing Docker"
  export DEBIAN_FRONTEND=noninteractive
  apt-get update -q >/dev/null && apt-get install -qy ca-certificates curl >/dev/null
  install -m 0755 -d /etc/apt/keyrings
  curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
  # shellcheck disable=SC1091
  echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo "$VERSION_CODENAME") stable" \
    > /etc/apt/sources.list.d/docker.list
  apt-get update -q >/dev/null && apt-get install -qy docker-ce docker-ce-cli containerd.io >/dev/null
fi

# Without a limit the logs of the containers grow until the disk is full. An existing configuration is not touched
if [[ ! -f /etc/docker/daemon.json ]]; then
  echo ">>> Limiting the logs to 3 x 10 MB per container"
  mkdir -p /etc/docker
  printf '{ "log-driver": "json-file", "log-opts": { "max-size": "10m", "max-file": "3" } }\n' > /etc/docker/daemon.json
  if [[ -d /run/systemd/system ]]; then systemctl restart docker; fi
fi
if [[ -d /run/systemd/system ]]; then systemctl enable --now docker >/dev/null 2>&1; fi
until docker info >/dev/null 2>&1; do
  (( ${tries:=0} < 60 )) || { echo "The Docker engine did not start" >&2; exit 1; }
  tries=$((tries + 1)); sleep 1
done

# "deploy" has no password and no sudo. Being in the group docker is still equivalent to root in this server: its key
# must be kept as such (Jenkins credential).
echo ">>> User deploy"
id deploy >/dev/null 2>&1 || useradd --create-home --shell /bin/bash deploy
usermod -aG docker deploy
install -d -m 700 -o deploy -g deploy /home/deploy/.ssh
# The key only opens tunnels: no shell, no commands, no agent. (permitopen would not add protection to a key that
# reaches the Docker socket, and it blocks the sockets)
printf 'restrict,port-forwarding,command="/usr/sbin/nologin" %s\n' "$key" > /home/deploy/.ssh/authorized_keys
chown deploy:deploy /home/deploy/.ssh/authorized_keys; chmod 600 /home/deploy/.ssh/authorized_keys

if [[ "$(docker info --format '{{.Swarm.LocalNodeState}}')" != active ]]; then
  echo ">>> Starting a single-node Swarm"
  docker swarm init --advertise-addr 127.0.0.1 >/dev/null
fi

echo ">>> Ready: $(docker version --format 'Docker {{.Server.Version}}'), $(nproc) CPUs, $(awk '/MemTotal/ { printf "%.1f GB", $2 / 1048576 }' /proc/meminfo)"
echo ">>> A complete environment needs about 4.5 GB, and 2 GB more while all its services are updated. Public key of this server, for REMOTE_KNOWN_HOSTS:"
awk '{ print "<host> " $1 " " $2 }' /etc/ssh/ssh_host_ed25519_key.pub
