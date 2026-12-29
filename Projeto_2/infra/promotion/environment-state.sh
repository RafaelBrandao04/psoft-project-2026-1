#!/usr/bin/env bash
# What runs in an environment, as key=value lines for the promotion pipelines (ISSUE-15 / #44). Read-only.
#   environment-state.sh <development|staging|production>
#     up=yes|no
#     <service>.image, <service>.commit (label of the CI; empty in images built by hand), <service>.replicas
#     memory_mb=<memory available in the Docker engine>
set -euo pipefail
source "$(dirname "$0")/../environments/lib.sh"
(( $# == 1 )) || { sed -n '2,6p' "$0" | sed 's/^# \{0,1\}//' >&2; exit 2; }
load_environment "$1"
# Without this, an engine that does not answer would look like an environment that is down
docker info --format '{{.ServerVersion}}' >/dev/null || die "Docker does not answer"

memory_kb="$(docker run --rm --entrypoint cat traefik:v3.6.2 /proc/meminfo | awk '$1 == "MemAvailable:" { print $2 }')"
echo "memory_mb=$(( memory_kb / 1024 ))"
if ! stack_exists; then echo "up=no"; exit 0; fi
echo "up=yes"
for service in lms-books lms-authnusers lms-readers lms-lendings; do
  image=""
  for s in $(swarm_services_of "$service"); do
    current="$(docker service inspect --format '{{.Spec.TaskTemplate.ContainerSpec.Image}}' "${STACK}_$s")"
    [[ -z "$image" || "$image" == "$current" ]] || die "$service is half updated: $image and $current"
    image="$current"
    replicas="$(docker service inspect --format '{{.Spec.Mode.Replicated.Replicas}}' "${STACK}_$s")"
  done
  commit="$(docker image inspect --format '{{index .Config.Labels "org.opencontainers.image.revision"}}' "$image" 2>/dev/null || true)"
  printf '%s.image=%s\n%s.commit=%s\n%s.replicas=%s\n' "$service" "$image" "$service" "$commit" "$service" "$replicas"
done
